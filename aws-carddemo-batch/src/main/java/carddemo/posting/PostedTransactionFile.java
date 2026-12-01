package carddemo.posting;

import static carddemo.batch.Abend.runOrAbend;

import carddemo.batch.RecordTimestamp;
import carddemo.posting.OperatorConsole.StopReason;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The transaction file, written afresh with the run's posted transactions, each under its id. It
 * is the one place a posted transaction becomes its record.
 */
final class PostedTransactionFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TRANFILE", VsamFile.class);

  private final VsamFile file;

  private PostedTransactionFile(VsamFile file) {
    this.file = file;
  }

  static PostedTransactionFile open(ProgramContext context) {
    // This open is not guarded: a failure here ends the step as an unexpected error, without the
    // report the other opens print.
    return new PostedTransactionFile(context.resolve(NAME));
  }

  /**
   * Files a posted transaction under its id: every detail as the daily file gave it, its numbers
   * written afresh so a blank one is filed as zero, and the given time as the time it was
   * processed. The time the daily record carries as its own processing time is not kept.
   */
  void write(Transaction transaction, RecordTimestamp processedAt) throws AbendException {
    // Made before the guard: a merchant id that is not a number must fail the run, not be
    // reported as a failed write.
    byte[] record = recordOf(transaction, processedAt).toBytes();
    runOrAbend(StopReason.POSTED_TRANSACTION_NOT_WRITTEN, () -> file.write(record));
  }

  private static Transaction recordOf(Transaction transaction, RecordTimestamp processedAt) {
    return Transaction.builder()
        .id(transaction.id())
        .category(transaction.category())
        .source(transaction.source())
        .description(transaction.description())
        .amount(transaction.amount())
        .merchantId(transaction.merchantId())
        .merchantName(transaction.merchantName())
        .merchantCity(transaction.merchantCity())
        .merchantZip(transaction.merchantZip())
        .cardNumber(transaction.cardNumber())
        .originTimestamp(transaction.originTimestamp())
        .processingTimestamp(processedAt.text())
        .build();
  }
}
