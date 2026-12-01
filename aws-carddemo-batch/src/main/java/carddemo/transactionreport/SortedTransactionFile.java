package carddemo.transactionreport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.records.Transaction;
import carddemo.transactionreport.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * The daily transactions the report reads, once, from first to last, in the order the file holds
 * them.
 */
final class SortedTransactionFile {

  static final NameRef<FlatFile> NAME = NameRef.of("TRANFILE", FlatFile.class);

  private final FlatFile file;

  private SortedTransactionFile(FlatFile file) {
    this.file = file;
  }

  static SortedTransactionFile open(ProgramContext context) throws AbendException {
    return new SortedTransactionFile(
        callOrAbend(StopReason.TRANSACTIONS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /**
   * The transaction after the last one read, or empty once every transaction has been read. A read
   * that fails ends the step as an unexpected error, with no stop line.
   */
  Optional<Transaction> next() {
    return Optional.ofNullable(file.readRecord()).map(Transaction::from);
  }
}
