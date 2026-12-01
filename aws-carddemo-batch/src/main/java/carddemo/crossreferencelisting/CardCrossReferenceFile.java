package carddemo.crossreferencelisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.crossreferencelisting.OperatorConsole.StopReason;
import carddemo.records.CardCrossReference;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The card cross-reference file, read once from its first record to its last, in card-number
 * order, where letters come before digits. A failure to open or read it stops the run.
 */
final class CardCrossReferenceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("XREFFILE", VsamFile.class);

  private CardCrossReferenceFile() {}

  /** Opens the file at its first record. */
  static RecordsInKeyOrder<CardCrossReference> open(ProgramContext context) throws AbendException {
    return RecordsInKeyOrder.open(
        context,
        NAME,
        CardCrossReference::from,
        StopReason.CROSS_REFERENCES_NOT_OPENED,
        StopReason.CROSS_REFERENCE_NOT_READ);
  }
}
