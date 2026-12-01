package carddemo.interest;

import carddemo.batch.RecordTimestamp;
import carddemo.records.AccountNumber;
import carddemo.records.CardNumber;
import carddemo.records.TransactionCategory;
import java.math.BigDecimal;

/**
 * The transaction that charges one month's interest on a category balance to the account's card.
 * Every interest transaction is booked as category 0005, interest amount, under purchases (type
 * 01). It comes from the system and has no merchant. It carries the time it was written as both
 * the time it arose and the time it was processed, and it is described as "Int. for a/c " followed
 * by the account number.
 */
record InterestTransaction(String id, AccountNumber accountNumber, CardNumber cardNumber,
    BigDecimal amount, RecordTimestamp timestamp) {

  private static final TransactionCategory INTEREST_AMOUNT = new TransactionCategory("01", 5);
  private static final String SOURCE = "System";
  private static final String DESCRIPTION_PREFIX = "Int. for a/c ";

  TransactionCategory category() {
    return INTEREST_AMOUNT;
  }

  String source() {
    return SOURCE;
  }

  String description() {
    return DESCRIPTION_PREFIX + accountNumber.value();
  }
}
