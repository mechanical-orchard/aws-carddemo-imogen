package carddemo.accountlisting;

import carddemo.records.Account;
import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * An account's extract, a fixed-width record of 107 bytes: the account's fields without its
 * address zip, with the reissue date written without its dashes and a sample cycle debit in place
 * of the account's own (see {@link ExtractCycleDebit}). Like every record this job writes, it
 * carries the account number as a figure ({@link carddemo.records.AccountNumber#numericValue}), so
 * a blank number is written as zeros.
 */
record AccountExtract(
    BigInteger accountNumber,
    String activeStatus,
    BigDecimal currentBalance,
    BigDecimal creditLimit,
    BigDecimal cashCreditLimit,
    String openDate,
    String expirationDate,
    String reissueDateWithoutDashes,
    BigDecimal cycleCredit,
    ExtractCycleDebit cycleDebit,
    String disclosureGroup) {

  // The original writes the date's eight characters, then two zero bytes.
  private static final String ZERO_BYTES_AFTER_REISSUE_DATE = "\0\0";

  /** The extract of an account, carrying the cycle debit given. */
  static AccountExtract of(Account account, ExtractCycleDebit cycleDebit) {
    return new AccountExtract(
        account.number().numericValue(),
        account.activeStatus(),
        account.currentBalance(),
        account.creditLimit(),
        account.cashCreditLimit(),
        account.openDate(),
        account.expirationDate(),
        withoutDashes(account.reissueDate()),
        account.cycleCredit(),
        cycleDebit,
        account.disclosureGroup());
  }

  /**
   * A YYYY-MM-DD date written YYYYMMDD: its characters 1-4, 6-7 and 9-10, taken by position and
   * never checked. 2023-06-15 becomes 20230615, and a blank date eight blanks.
   */
  private static String withoutDashes(String date) {
    return date.substring(0, 4) + date.substring(5, 7) + date.substring(8, 10);
  }

  /**
   * The extract as its file holds it. Without a cycle debit figure the field holds seven zero
   * bytes, which are not a valid packed number; the original writes the same.
   */
  byte[] toBytes() {
    var layout = new AccountExtractLayout();
    layout.accountNumber().set(accountNumber);
    layout.activeStatus().set(activeStatus);
    layout.currentBalance().set(currentBalance);
    layout.creditLimit().set(creditLimit);
    layout.cashCreditLimit().set(cashCreditLimit);
    layout.openDate().set(openDate);
    layout.expirationDate().set(expirationDate);
    layout.reissueDate().set(reissueDateWithoutDashes + ZERO_BYTES_AFTER_REISSUE_DATE);
    layout.cycleCredit().set(cycleCredit);
    cycleDebit.amount().ifPresent(amount -> layout.cycleDebit().set(amount));
    layout.disclosureGroup().set(disclosureGroup);
    return layout.getBytes();
  }
}
