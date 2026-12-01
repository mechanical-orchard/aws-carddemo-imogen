package carddemo.statements;

import carddemo.statements.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The work file of transactions by card, read whole, in key order, into the run's
 * {@link TransactionsByCard}.
 */
final class TransactionsByCardFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TRNXFILE", VsamFile.class);

  private final IndexedFile file;

  private TransactionsByCardFile(IndexedFile file) {
    this.file = file;
  }

  static TransactionsByCardFile open(ProgramContext context) throws AbendException {
    return new TransactionsByCardFile(
        IndexedFile.open(context, NAME, StopReason.TRANSACTIONS_NOT_OPENED));
  }

  /** Reads every transaction from the first record to the last, and groups them by card. */
  TransactionsByCard readAll() {
    List<CardTransaction> transactions = new ArrayList<>();
    for (Optional<byte[]> record = file.first(); record.isPresent(); record = file.next()) {
      transactions.add(CardTransaction.from(record.orElseThrow()));
    }
    return TransactionsByCard.inFileOrder(transactions);
  }
}
