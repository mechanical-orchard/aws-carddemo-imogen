package carddemo.cardlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.cardlisting.OperatorConsole.StopReason;
import carddemo.records.Card;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The card file, read once from its first card to its last, in card-number order, where letters
 * come before digits. A failure to open or read it stops the run.
 */
final class CardFile {

  static final NameRef<VsamFile> NAME = NameRef.of("CARDFILE", VsamFile.class);

  private CardFile() {}

  /** Opens the file at its first card. */
  static RecordsInKeyOrder<Card> open(ProgramContext context) throws AbendException {
    return RecordsInKeyOrder.open(
        context,
        NAME,
        Card::from,
        StopReason.CARDS_NOT_OPENED,
        StopReason.CARD_NOT_READ);
  }
}
