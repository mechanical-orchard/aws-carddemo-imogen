package carddemo.posting;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.posting.OperatorConsole.StopReason;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The day's card transactions, read once from the first to the last. */
final class DailyTransactionFile {

  static final NameRef<FlatFile> NAME = NameRef.of("DALYTRAN", FlatFile.class);

  private final FlatFile file;

  private DailyTransactionFile(FlatFile file) {
    this.file = file;
  }

  static DailyTransactionFile open(ProgramContext context) throws AbendException {
    return new DailyTransactionFile(
        callOrAbend(StopReason.DAILY_TRANSACTIONS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /** The transaction after the last one read, or empty once every transaction has been read. */
  Optional<Transaction> next() throws AbendException {
    byte[] record = callOrAbend(StopReason.DAILY_TRANSACTION_NOT_READ, file::readRecord);
    return Optional.ofNullable(record).map(Transaction::from);
  }
}
