package carddemo.transactionreport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.batch.Stop;
import carddemo.records.TransactionCategory;
import carddemo.transactionreport.OperatorConsole.StopReason;
import carddemo.transactionreport.TransactionCategoryLayout.Key;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigInteger;
import java.util.Optional;

/**
 * The transaction categories, read by type code and category code: what each category of
 * transaction is called.
 */
final class TransactionCategoryFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TRANCATG", VsamFile.class);

  private final VsamFile file;

  private TransactionCategoryFile(VsamFile file) {
    this.file = file;
  }

  static TransactionCategoryFile open(ProgramContext context) throws AbendException {
    return new TransactionCategoryFile(
        callOrAbend(StopReason.TRANSACTION_CATEGORIES_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /**
   * The description of the category. A category that is not on file, or a read that fails, stops
   * the run with a line that names the six characters of the key looked up.
   */
  String descriptionOf(TransactionCategory category) throws AbendException {
    byte[] key = keyOf(category);
    Stop reason = StopReason.categoryNotOnFile(Ebcdic.decode(key));
    return Optional.ofNullable(callOrAbend(reason, () -> file.readAt(key)))
        .map(TransactionCategoryFile::descriptionIn)
        .orElseThrow(reason::reportAndAbend);
  }

  private static byte[] keyOf(TransactionCategory category) {
    Key key = new TransactionCategoryLayout().key();
    key.typeCode().set(category.typeCode());
    // The category code is re-encoded from its figure, so a blank one is looked up, and named in
    // the stop line, as 0000.
    key.categoryCode().set(BigInteger.valueOf(category.categoryCode()));
    return key.getBytes();
  }

  private static String descriptionIn(byte[] record) {
    var layout = new TransactionCategoryLayout();
    layout.set(record);
    return layout.description().get();
  }
}
