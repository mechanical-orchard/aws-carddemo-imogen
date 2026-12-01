package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;
import java.util.Arrays;

/**
 * A card as the card file holds it: its number, the account it belongs to, its verification code,
 * the name embossed on it, its expiry date and whether it is active. The package description says
 * how its fields are read and written.
 */
public final class Card {

  /** A card record is this many bytes long. */
  public static final int LENGTH = 150;

  // Where the 59 bytes after the last field begin: a record built field by field holds zero
  // bytes there, where the layout writes spaces.
  private static final int UNUSED_TAIL_START = 91;

  private final byte[] record;

  private Card(byte[] record) {
    this.record = record;
  }

  public static Card from(byte[] record) {
    return new Card(record.clone());
  }

  /** Starts a new card record, to be filled in field by field. */
  public static Builder builder() {
    return new Builder();
  }

  public CardNumber number() {
    return CardNumber.fromField(layout().cardNumber().getBytes());
  }

  public AccountNumber accountNumber() {
    return AccountNumber.fromField(layout().accountNumber().getBytes());
  }

  /** The card verification value (CVV), as a figure. */
  public BigInteger verificationCode() {
    return layout().verificationCode().get();
  }

  public String embossedName() {
    return layout().embossedName().get();
  }

  public String expirationDate() {
    return layout().expirationDate().get();
  }

  public String activeStatus() {
    return layout().activeStatus().get();
  }

  public byte[] toBytes() {
    return record.clone();
  }

  public String recordText() {
    return Ebcdic.decode(record);
  }

  private CardLayout layout() {
    CardLayout layout = new CardLayout();
    layout.set(record);
    return layout;
  }

  /**
   * Fills in a new card record field by field, by the rules the package description gives. The
   * account's number is given as a figure.
   */
  public static final class Builder {

    private final CardLayout layout = new CardLayout();

    private Builder() {}

    public Builder number(CardNumber number) {
      layout.cardNumber().set(number.value());
      return this;
    }

    public Builder accountNumber(BigInteger accountNumber) {
      layout.accountNumber().set(accountNumber);
      return this;
    }

    public Builder verificationCode(BigInteger verificationCode) {
      layout.verificationCode().set(verificationCode);
      return this;
    }

    public Builder embossedName(String embossedName) {
      layout.embossedName().set(embossedName);
      return this;
    }

    public Builder expirationDate(String expirationDate) {
      layout.expirationDate().set(expirationDate);
      return this;
    }

    public Builder activeStatus(String activeStatus) {
      layout.activeStatus().set(activeStatus);
      return this;
    }

    public Card build() {
      byte[] record = layout.getBytes();
      Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
      return new Card(record);
    }
  }
}
