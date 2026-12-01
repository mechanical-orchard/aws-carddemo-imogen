package carddemo.accountlisting;

import carddemo.records.Account;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;

/**
 * An account's status entry in the status and summary file, a record of 12 bytes: its number and
 * its active status.
 */
record AccountStatusEntry(BigInteger accountNumber, String activeStatus) {

  static AccountStatusEntry of(Account account) {
    return new AccountStatusEntry(account.number().numericValue(), account.activeStatus());
  }

  /** The entry as its file holds it. */
  byte[] toBytes() {
    var layout = new AccountStatusEntryLayout();
    layout.accountNumber().set(accountNumber);
    layout.activeStatus().set(activeStatus);
    return layout.getBytes();
  }

  /** The entry as written, decoded as text. */
  String recordText() {
    return Ebcdic.decode(toBytes());
  }
}
