package carddemo.accountlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.records.Account;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * Lists the account file for the operator, account by account in account-number order, and writes
 * each account out three ways: as an extract, as a balance table, and as a status entry and a
 * summary. Replaces program CBACT01C, the second step of job READACCT.
 *
 * <p>A failure to open or write an output file is not reported: it fails the step.
 */
final class AccountFileListing implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    RecordsInKeyOrder<Account> accounts = AccountFile.open(context);
    var extracts = AccountExtractFile.open(context);
    var balanceTables = BalanceTableFile.open(context);
    var statusesAndSummaries = StatusAndSummaryFile.open(context);

    var cycleDebit = ExtractCycleDebit.NONE;
    for (Optional<Account> next = accounts.next(); next.isPresent(); next = accounts.next()) {
      Account account = next.orElseThrow();
      OperatorConsole.printFields(account);
      cycleDebit = cycleDebit.carriedIntoExtractOf(account);
      extracts.write(AccountExtract.of(account, cycleDebit));
      balanceTables.write(BalanceTable.of(account));
      var statusEntry = AccountStatusEntry.of(account);
      var summary = AccountSummary.of(account);
      OperatorConsole.printStatusAndSummary(statusEntry, summary);
      statusesAndSummaries.write(statusEntry, summary);
      OperatorConsole.printWholeRecord(account);
    }
    OperatorConsole.printEnd();
  }
}
