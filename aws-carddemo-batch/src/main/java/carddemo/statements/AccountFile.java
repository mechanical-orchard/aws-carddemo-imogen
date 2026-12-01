package carddemo.statements;

import carddemo.records.Account;
import carddemo.records.AccountNumber;
import carddemo.statements.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The account file, read only: accounts found by number. */
final class AccountFile {

  static final NameRef<VsamFile> NAME = NameRef.of("ACCTFILE", VsamFile.class);

  private final IndexedFile file;

  private AccountFile(IndexedFile file) {
    this.file = file;
  }

  static AccountFile open(ProgramContext context) throws AbendException {
    return new AccountFile(IndexedFile.open(context, NAME, StopReason.ACCOUNTS_NOT_OPENED));
  }

  /** The account with the number, or empty when the file holds none. */
  Optional<Account> find(AccountNumber number) {
    return file.find(number.toKey()).map(Account::from);
  }
}
