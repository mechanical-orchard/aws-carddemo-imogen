package carddemo.accountlisting;

import carddemo.records.Account;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * An account's summary in the status and summary file, a record of 39 bytes: its number, current
 * balance and credit limit, and the year of its reissue date.
 */
record AccountSummary(
    BigInteger accountNumber,
    BigDecimal currentBalance,
    BigDecimal creditLimit,
    String reissueYear) {

  static AccountSummary of(Account account) {
    return new AccountSummary(
        account.number().numericValue(),
        account.currentBalance(),
        account.creditLimit(),
        yearOf(account.reissueDate()));
  }

  /**
   * The year of a YYYY-MM-DD date: its first four characters, never checked. 2023-06-15 gives
   * 2023, and a blank date four blanks.
   */
  private static String yearOf(String date) {
    return date.substring(0, 4);
  }

  /** The summary as its file holds it. */
  byte[] toBytes() {
    var layout = new AccountSummaryLayout();
    layout.accountNumber().set(accountNumber);
    layout.currentBalance().set(currentBalance);
    layout.creditLimit().set(creditLimit);
    layout.reissueYear().set(reissueYear);
    return layout.getBytes();
  }

  /** The summary as written, decoded as text. */
  String recordText() {
    return Ebcdic.decode(toBytes());
  }
}
