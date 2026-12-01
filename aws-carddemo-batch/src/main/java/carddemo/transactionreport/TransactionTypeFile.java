package carddemo.transactionreport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.batch.Stop;
import carddemo.transactionreport.OperatorConsole.StopReason;
import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The transaction types, read by type code: what each type of transaction is called. */
final class TransactionTypeFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TRANTYPE", VsamFile.class);

  private final VsamFile file;

  private TransactionTypeFile(VsamFile file) {
    this.file = file;
  }

  static TransactionTypeFile open(ProgramContext context) throws AbendException {
    return new TransactionTypeFile(
        callOrAbend(StopReason.TRANSACTION_TYPES_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /**
   * The description of the transaction type. A type that is not on file, or a read that fails,
   * stops the run.
   */
  String descriptionOf(String typeCode) throws AbendException {
    byte[] key = keyOf(typeCode);
    Stop reason = StopReason.transactionTypeNotOnFile(typeCode);
    return Optional.ofNullable(callOrAbend(reason, () -> file.readAt(key)))
        .map(TransactionTypeFile::descriptionIn)
        .orElseThrow(reason::reportAndAbend);
  }

  private static byte[] keyOf(String typeCode) {
    AlphaNumeric typeCodeField = new TransactionTypeLayout().typeCode();
    typeCodeField.set(typeCode);
    return typeCodeField.getBytes();
  }

  private static String descriptionIn(byte[] record) {
    var layout = new TransactionTypeLayout();
    layout.set(record);
    return layout.description().get();
  }
}
