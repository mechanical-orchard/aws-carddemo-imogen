package carddemo.accountlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.accountlisting.OperatorConsole.StopReason;
import carddemo.records.Account;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The account file, read once from its first account to its last, in account-number order. A
 * failure to open or read it stops the run.
 */
final class AccountFile {

  static final NameRef<VsamFile> NAME = NameRef.of("ACCTFILE", VsamFile.class);

  private AccountFile() {}

  /** Opens the file at its first account. */
  static RecordsInKeyOrder<Account> open(ProgramContext context) throws AbendException {
    return RecordsInKeyOrder.open(
        context,
        NAME,
        Account::from,
        StopReason.ACCOUNTS_NOT_OPENED,
        StopReason.ACCOUNT_NOT_READ);
  }
}
