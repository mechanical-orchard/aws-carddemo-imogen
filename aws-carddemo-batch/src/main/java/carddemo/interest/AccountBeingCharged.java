package carddemo.interest;

import carddemo.batch.RecordTimestamp;
import carddemo.records.Account;
import carddemo.records.AccountNumber;
import carddemo.records.CardNumber;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * The account whose category balances the run is charging, with its card and the interest
 * charged to it so far. Whether the account is active is never looked at: an inactive account is
 * charged and posted like any other. The total is the sum of the monthly amounts as charged, each
 * already cut to the cent: $1.02 and $1.02 make $2.04, though the uncut amounts would make $2.05.
 */
final class AccountBeingCharged {

  // The original starts from a blank account number. So balances at the very start of the file
  // whose account number is blank count as this placeholder's: each is charged and written, with
  // the empty account's number and no card, but there is no account to post them to.
  private static final AccountNumber BLANK_ACCOUNT_NUMBER =
      new AccountNumber(" ".repeat(AccountNumber.LENGTH));
  private static final CardNumber NO_CARD = new CardNumber("");

  // The number the account's balances carry, which isFor compares. It equals account.number() for
  // every account read. Before the first account it is blank, while the empty account's own number
  // is eleven zero bytes, and that is the number an interest transaction carries.
  private final AccountNumber numberOnBalances;
  private final Account account;
  private final CardNumber cardNumber;
  private final BigDecimal total;
  private final boolean hasAccountToPost;

  private AccountBeingCharged(AccountNumber numberOnBalances, Account account,
      CardNumber cardNumber, BigDecimal total, boolean hasAccountToPost) {
    this.numberOnBalances = numberOnBalances;
    this.account = account;
    this.cardNumber = cardNumber;
    this.total = total;
    this.hasAccountToPost = hasAccountToPost;
  }

  /** Before the run reaches its first account: a blank number, the empty account and no card. */
  static AccountBeingCharged beforeFirstAccount() {
    return new AccountBeingCharged(
        BLANK_ACCOUNT_NUMBER, Account.empty(), NO_CARD, BigDecimal.ZERO, false);
  }

  /** An account just read, and its card, with no interest charged to it yet. */
  static AccountBeingCharged of(
      AccountNumber numberOnBalances, Account account, CardNumber cardNumber) {
    return new AccountBeingCharged(numberOnBalances, account, cardNumber, BigDecimal.ZERO, true);
  }

  /** Whether balances that carry this account number belong to this account. */
  boolean isFor(AccountNumber accountNumber) {
    return numberOnBalances.equals(accountNumber);
  }

  /** The disclosure group whose rates apply to this account. */
  String disclosureGroup() {
    return account.disclosureGroup();
  }

  /** This account with one category balance's monthly interest added to its total. */
  AccountBeingCharged charged(BigDecimal interest) {
    return new AccountBeingCharged(
        numberOnBalances, account, cardNumber, total.add(interest), hasAccountToPost);
  }

  /**
   * The transaction that charges this interest to the account's card. It is described with the
   * number on the account record, not the number the balances carry.
   */
  InterestTransaction interestTransaction(
      String id, BigDecimal interest, RecordTimestamp timestamp) {
    return new InterestTransaction(id, account.number(), cardNumber, interest, timestamp);
  }

  /**
   * The account with the run's interest posted: the total added to its current balance, and a
   * new cycle begun with no credit and no debit. Empty before the first account, which has
   * nothing to post.
   */
  Optional<Account> postedAccount() {
    if (!hasAccountToPost) {
      return Optional.empty();
    }
    return Optional.of(account.withCurrentBalance(account.currentBalance().add(total))
        .withCycleCredit(BigDecimal.ZERO)
        .withCycleDebit(BigDecimal.ZERO));
  }
}
