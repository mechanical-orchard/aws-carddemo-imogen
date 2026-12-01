package carddemo.transactionreport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.batch.Stop;
import carddemo.records.CardCrossReference;
import carddemo.records.CardNumber;
import carddemo.transactionreport.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * The card cross-reference, read by card number: the account each card belongs to.
 */
final class CardCrossReferenceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("CARDXREF", VsamFile.class);

  private final VsamFile file;

  private CardCrossReferenceFile(VsamFile file) {
    this.file = file;
  }

  static CardCrossReferenceFile open(ProgramContext context) throws AbendException {
    return new CardCrossReferenceFile(
        callOrAbend(StopReason.CARD_CROSS_REFERENCE_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /**
   * The cross-reference of the card. A card that is not on file, or a read that fails, stops the
   * run.
   */
  CardCrossReference crossReferenceOf(CardNumber cardNumber) throws AbendException {
    byte[] key = cardNumber.toKey();
    Stop reason = StopReason.cardNotOnFile(cardNumber.value());
    return Optional.ofNullable(callOrAbend(reason, () -> file.readAt(key)))
        .map(CardCrossReference::from)
        .orElseThrow(reason::reportAndAbend);
  }
}
