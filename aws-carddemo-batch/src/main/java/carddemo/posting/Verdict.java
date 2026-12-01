package carddemo.posting;

import carddemo.records.Account;
import carddemo.records.Transaction;
import java.math.BigDecimal;

/**
 * What becomes of a daily transaction once it has been checked: an {@link AcceptedTransaction},
 * to be posted to the account its card is issued to, or a {@link Rejection} with the reason.
 */
sealed interface Verdict permits AcceptedTransaction, Rejection {

  /**
   * The account's verdict on a transaction whose card and account are both on file. The account
   * refuses a transaction that would take it over its credit limit, and one that arose after the
   * account expired; whether the account is active is not looked at. When both checks fail, the
   * rejection gives the expiry, as the original keeps the last reason it finds. If the amount or
   * one of the account's credit figures is not a number, the run stops here, even when the
   * account has expired.
   */
  static Verdict of(Transaction transaction, Account account) {
    // The credit check is made first, for every transaction: it reads the amount and the figures,
    // so one that is not a number stops the run, which an early return on expiry would skip.
    boolean overLimit = wouldExceedCreditLimit(account, transaction.amount());
    boolean afterExpiry = aroseAfterExpiry(account, transaction.originDate());
    if (afterExpiry) {
      return new Rejection(transaction, RejectReason.AROSE_AFTER_EXPIRY);
    }
    if (overLimit) {
      return new Rejection(transaction, RejectReason.OVER_CREDIT_LIMIT);
    }
    return new AcceptedTransaction(transaction, account);
  }

  /**
   * Whether posting the amount would take the account over its credit limit: the cycle's credits,
   * less its debits, plus the amount, must not be more than the limit. Debits are held as negative
   * amounts, so subtracting them adds them; the original checks the limit this way. For example,
   * with cycle credits of 100.00, cycle debits of -150.00 and a limit of 300.00, an amount of
   * 50.00 comes to 300.00 and is accepted, and an amount of 100.00 comes to 350.00 and is refused.
   */
  private static boolean wouldExceedCreditLimit(Account account, BigDecimal amount) {
    BigDecimal cycleTotal = account.cycleCredit().subtract(account.cycleDebit()).add(amount);
    return account.creditLimit().compareTo(cycleTotal) < 0;
  }

  /**
   * Whether the transaction arose after the account expired: the day it arose comes after the
   * account's expiration date, the two compared as text, character by character, not as dates. A
   * transaction on the expiration date itself is accepted.
   */
  private static boolean aroseAfterExpiry(Account account, String originDate) {
    return account.expirationDate().compareTo(originDate) < 0;
  }
}
