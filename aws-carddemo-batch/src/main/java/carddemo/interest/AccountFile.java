package carddemo.interest;

import static carddemo.batch.Abend.callOrAbend;
import static carddemo.batch.Abend.runOrAbend;

import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.Account;
import carddemo.records.AccountNumber;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The account file, opened for update: accounts found by number and rewritten in place. */
final class AccountFile {

  static final NameRef<VsamFile> NAME = NameRef.of("ACCTFILE", VsamFile.class);

  private final VsamFile file;

  private AccountFile(VsamFile file) {
    this.file = file;
  }

  static AccountFile open(ProgramContext context) throws AbendException {
    return new AccountFile(
        callOrAbend(StopReason.ACCOUNTS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /** The account with the number, or empty when the file holds none. */
  Optional<Account> find(AccountNumber number) throws AbendException {
    byte[] key = number.toKey();
    byte[] record = callOrAbend(StopReason.ACCOUNT_NOT_READ, () -> file.readAt(key));
    return Optional.ofNullable(record).map(Account::from);
  }

  /** Replaces the record of the account with the same number by this one. */
  void rewrite(Account account) throws AbendException {
    byte[] record = account.toBytes();
    runOrAbend(StopReason.ACCOUNT_NOT_REWRITTEN, () -> file.rewrite(record));
  }
}
