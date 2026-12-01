package carddemo.posting;

import static carddemo.batch.Abend.runOrAbend;

import carddemo.posting.OperatorConsole.StopReason;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigInteger;

/**
 * The day's rejects: each rejected transaction filed as it was received, followed by its reason's
 * code and description. It is the one place a reject becomes its record.
 */
final class RejectFile {

  static final NameRef<FlatFile> NAME = NameRef.of("DALYREJS", FlatFile.class);

  /** A reject record is this many bytes: the daily record, then why it was rejected. */
  static final int RECORD_LENGTH = 430;

  private static final int REASON_LENGTH = RECORD_LENGTH - Transaction.LENGTH;

  private final FlatFile file;

  private RejectFile(FlatFile file) {
    this.file = file;
  }

  static RejectFile open(ProgramContext context) {
    // This open is not guarded: a failure here ends the step as an unexpected error, without the
    // report the other opens print.
    return new RejectFile(context.resolve(NAME));
  }

  /** Files a rejected transaction, as received, with the reason it was rejected. */
  void write(Rejection rejection) throws AbendException {
    byte[] record = recordOf(rejection);
    runOrAbend(StopReason.REJECT_NOT_WRITTEN, () -> file.writeRecord(record));
  }

  /**
   * The daily record as received, then the reason: its code as four digits and its description
   * padded with spaces to 76 characters.
   */
  private static byte[] recordOf(Rejection rejection) {
    RejectReason reason = rejection.reason();
    var reasonLayout = new RejectReasonLayout();
    reasonLayout.code().set(BigInteger.valueOf(reason.code()));
    reasonLayout.description().set(reason.description());
    byte[] record = new byte[RECORD_LENGTH];
    System.arraycopy(rejection.transaction().toBytes(), 0, record, 0, Transaction.LENGTH);
    System.arraycopy(reasonLayout.getBytes(), 0, record, Transaction.LENGTH, REASON_LENGTH);
    return record;
  }
}
