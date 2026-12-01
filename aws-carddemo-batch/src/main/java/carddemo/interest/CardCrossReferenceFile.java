package carddemo.interest;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.AccountNumber;
import carddemo.records.CardCrossReference;
import carddemo.records.CardNumber;
import carddemo.records.CustomerNumber;
import com.mechanicalorchard.imogen.data.representations.vsam.AlternateIndex;
import com.mechanicalorchard.imogen.data.representations.vsam.KeyOp;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Arrays;
import java.util.Optional;

/**
 * The card cross-reference file, read by account number through its index: the card issued to
 * an account, and whether the account has a second one.
 */
final class CardCrossReferenceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("XREFFILE", VsamFile.class);

  // A cross-reference record holds the card number, the customer number, then the account number.
  // The second-card check compares these bytes directly, not through the record type, so that a
  // record too short to hold an account number fails the read.
  static final int ACCOUNT_NUMBER_START = CardNumber.LENGTH + CustomerNumber.LENGTH;

  private final VsamFile file;
  private final AlternateIndex byAccount;

  private CardCrossReferenceFile(VsamFile file, AlternateIndex byAccount) {
    this.file = file;
    this.byAccount = byAccount;
  }

  /** Opens the file and finds its index by account number. */
  static CardCrossReferenceFile open(ProgramContext context) throws AbendException {
    VsamFile file =
        callOrAbend(StopReason.CARD_CROSS_REFERENCE_NOT_OPENED, () -> context.resolve(NAME));
    AlternateIndex byAccount = callOrAbend(
        StopReason.ACCOUNT_INDEX_NOT_FOUND, () -> file.alternateKeys().getFirst().index());
    return new CardCrossReferenceFile(file, byAccount);
  }

  /** The number of the card issued to the account, or empty when no card is. */
  Optional<CardNumber> cardNumberOf(AccountNumber accountNumber) throws AbendException {
    byte[] key = accountNumber.toKey();
    byte[] record = callOrAbend(StopReason.CARD_NOT_READ, () -> file.readAt(byAccount, key));
    return Optional.ofNullable(record).map(CardCrossReference::from)
        .map(CardCrossReference::cardNumber);
  }

  /**
   * Whether a second card is issued to the account. It positions the file at the account's first
   * card in the index and reads on: the account has a second card when the record after its first
   * one carries the same account number.
   */
  boolean hasSecondCard(AccountNumber accountNumber) throws AbendException {
    byte[] key = accountNumber.toKey();
    return callOrAbend(StopReason.CARD_NOT_READ, () -> {
      file.startAlt(byAccount, KeyOp.GE, key);
      file.read(ReadDirection.NEXT);
      byte[] following = file.read(ReadDirection.NEXT);
      return following != null && carriesAccount(following, key);
    });
  }

  private static boolean carriesAccount(byte[] record, byte[] accountKey) {
    return Arrays.equals(record, ACCOUNT_NUMBER_START, ACCOUNT_NUMBER_START + accountKey.length,
        accountKey, 0, accountKey.length);
  }
}
