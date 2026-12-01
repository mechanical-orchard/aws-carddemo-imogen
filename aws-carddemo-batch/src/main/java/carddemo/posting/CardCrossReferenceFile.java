package carddemo.posting;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.posting.OperatorConsole.StopReason;
import carddemo.records.AccountNumber;
import carddemo.records.CardCrossReference;
import carddemo.records.CardNumber;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The card cross-reference file, read by card number: the account each card is issued to. */
final class CardCrossReferenceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("XREFFILE", VsamFile.class);

  private final VsamFile file;

  private CardCrossReferenceFile(VsamFile file) {
    this.file = file;
  }

  static CardCrossReferenceFile open(ProgramContext context) throws AbendException {
    return new CardCrossReferenceFile(
        callOrAbend(StopReason.CARD_CROSS_REFERENCE_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /** The number of the account the card is issued to, or empty when the card is not on file. */
  Optional<AccountNumber> accountNumberOf(CardNumber cardNumber) throws AbendException {
    byte[] key = cardNumber.toKey();
    byte[] record = callOrAbend(StopReason.CARD_NOT_READ, () -> file.readAt(key));
    return Optional.ofNullable(record).map(CardCrossReference::from)
        .map(CardCrossReference::accountNumber);
  }
}
