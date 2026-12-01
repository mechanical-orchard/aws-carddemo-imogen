package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;
import java.util.Arrays;

/**
 * A card cross-reference as its file holds it: the link from a card's number to the customer who
 * holds the card and the account it draws on. The package description says how its fields are
 * read and written.
 */
public final class CardCrossReference {

  /** A card cross-reference record is this many bytes long. */
  public static final int LENGTH = 50;

  // Where the 14 bytes after the last field begin: a record built field by field holds zero
  // bytes there, where the layout writes spaces.
  private static final int UNUSED_TAIL_START = 36;

  private final byte[] record;

  private CardCrossReference(byte[] record) {
    this.record = record;
  }

  public static CardCrossReference from(byte[] record) {
    return new CardCrossReference(record.clone());
  }

  /** A cross-reference record with no field set, as a newly made record holds it. */
  public static CardCrossReference empty() {
    return new CardCrossReference(new CardCrossReferenceLayout().getBytes());
  }

  /** Starts a new card cross-reference record, to be filled in field by field. */
  public static Builder builder() {
    return new Builder();
  }

  public CardNumber cardNumber() {
    return CardNumber.fromField(layout().cardNumber().getBytes());
  }

  public CustomerNumber customerNumber() {
    return CustomerNumber.fromField(layout().customerNumber().getBytes());
  }

  public AccountNumber accountNumber() {
    return AccountNumber.fromField(layout().accountNumber().getBytes());
  }

  public byte[] toBytes() {
    return record.clone();
  }

  public String recordText() {
    return Ebcdic.decode(record);
  }

  private CardCrossReferenceLayout layout() {
    CardCrossReferenceLayout layout = new CardCrossReferenceLayout();
    layout.set(record);
    return layout;
  }

  /**
   * Fills in a new card cross-reference record field by field, by the rules the package
   * description gives. The customer's and the account's numbers are given as figures.
   */
  public static final class Builder {

    private final CardCrossReferenceLayout layout = new CardCrossReferenceLayout();

    private Builder() {}

    public Builder cardNumber(CardNumber cardNumber) {
      layout.cardNumber().set(cardNumber.value());
      return this;
    }

    public Builder customerNumber(BigInteger customerNumber) {
      layout.customerNumber().set(customerNumber);
      return this;
    }

    public Builder accountNumber(BigInteger accountNumber) {
      layout.accountNumber().set(accountNumber);
      return this;
    }

    public CardCrossReference build() {
      byte[] record = layout.getBytes();
      Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
      return new CardCrossReference(record);
    }
  }
}
