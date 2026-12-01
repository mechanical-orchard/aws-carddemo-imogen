package carddemo.posting;

import carddemo.records.Account;
import carddemo.records.CategoryBalance;
import carddemo.records.CategoryBalanceKey;
import carddemo.records.Transaction;
import java.math.BigDecimal;

/**
 * A transaction that passed every check, with the account its card is issued to. Posting it adds
 * its amount to the account's balance in its category, to the account's current balance, and to
 * the cycle's credits or debits.
 */
record AcceptedTransaction(Transaction transaction, Account account) implements Verdict {

  /** The key the account's balance in the transaction's category is filed under. */
  CategoryBalanceKey categoryBalanceKey() {
    return new CategoryBalanceKey(account.number(), transaction.category());
  }

  /** The balance with the transaction's amount added. */
  CategoryBalance addedTo(CategoryBalance balance) {
    return balance.withAmount(balance.amount().add(transaction.amount()));
  }

  /** The balance the account's first transaction in a category opens: it holds just the amount. */
  CategoryBalance newCategoryBalance() {
    return CategoryBalance.of(categoryBalanceKey(), transaction.amount());
  }

  /**
   * The account with the transaction posted: the amount added to its current balance, and to the
   * cycle's credits when it is zero or more, or to the cycle's debits when it is less. Debits are
   * held as negative amounts, so a debit makes them more negative: with cycle debits of -150.00, a
   * transaction of -25.00 leaves them at -175.00 and the credits as they were.
   */
  Account postedAccount() {
    BigDecimal amount = transaction.amount();
    Account withBalance = account.withCurrentBalance(account.currentBalance().add(amount));
    // A zero amount counts as a credit.
    boolean isCredit = amount.compareTo(BigDecimal.ZERO) >= 0;
    return isCredit
        ? withBalance.withCycleCredit(account.cycleCredit().add(amount))
        : withBalance.withCycleDebit(account.cycleDebit().add(amount));
  }
}
