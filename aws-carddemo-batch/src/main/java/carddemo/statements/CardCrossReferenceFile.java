package carddemo.statements;

import carddemo.records.CardCrossReference;
import carddemo.statements.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * The card cross-reference file, read from its first card in card number order.
 */
final class CardCrossReferenceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("XREFFILE", VsamFile.class);

  private final IndexedFile file;

  private CardCrossReferenceFile(IndexedFile file) {
    this.file = file;
  }

  static CardCrossReferenceFile open(ProgramContext context) throws AbendException {
    return new CardCrossReferenceFile(
        IndexedFile.open(context, NAME, StopReason.CARD_CROSS_REFERENCE_NOT_OPENED));
  }

  /** The cross-reference of the first card; empty when the file holds none. */
  Optional<CardCrossReference> first() {
    return file.first().map(CardCrossReference::from);
  }

  /** The cross-reference of the card after the one last read; empty after the last card. */
  Optional<CardCrossReference> next() {
    return file.next().map(CardCrossReference::from);
  }
}
