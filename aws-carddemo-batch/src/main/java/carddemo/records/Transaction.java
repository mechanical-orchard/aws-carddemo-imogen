package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;

/**
 * A card transaction as the transaction file holds it: its id, its category, what it was for,
 * its amount, the merchant, the card it was made with, and when it arose and was processed. The
 * package description says how its fields are read and written.
 */
public final class Transaction {

  /** A transaction record is this many bytes long. */
  public static final int LENGTH = 350;

  /** A transaction's id, which the transaction file is keyed by, is sixteen characters. */
  public static final int ID_LENGTH = 16;

  // Where the description's 100 characters lie, and where the 20 bytes after the last field
  // begin: the two places a new record holds zero bytes where the layout writes spaces.
  private static final int DESCRIPTION_START = 32;
  private static final int DESCRIPTION_END = 132;
  private static final int UNUSED_TAIL_START = 330;

  private final byte[] record;

  private Transaction(byte[] record) {
    this.record = record;
  }

  public static Transaction from(byte[] record) {
    return new Transaction(record.clone());
  }

  /** A transaction record with no field set, as a newly made record holds it. */
  public static Transaction empty() {
    return new Transaction(new TransactionLayout().getBytes());
  }

  /** Starts a new transaction record, to be filled in field by field. */
  public static Builder builder() {
    return new Builder();
  }

  public String id() {
    return layout().id().get();
  }

  /** The transaction's type code, such as 01 for purchases. */
  public String typeCode() {
    return layout().typeCode().get();
  }

  /**
   * Its category: the type code as written and the category code within it read as a figure, as
   * a category balance holds them.
   */
  public TransactionCategory category() {
    TransactionLayout layout = layout();
    return new TransactionCategory(
        layout.typeCode().get(), layout.categoryCode().get().intValueExact());
  }

  public String source() {
    return layout().source().get();
  }

  public String description() {
    return layout().description().get();
  }

  public BigDecimal amount() {
    return layout().amount().get();
  }

  public String amountAsStored() {
    return Ebcdic.decode(layout().amount().getBytes());
  }

  public BigInteger merchantId() {
    return layout().merchantId().get();
  }

  public String merchantName() {
    return layout().merchantName().get();
  }

  public String merchantCity() {
    return layout().merchantCity().get();
  }

  public String merchantZip() {
    return layout().merchantZip().get();
  }

  public CardNumber cardNumber() {
    return CardNumber.fromField(layout().cardNumber().getBytes());
  }

  public String originTimestamp() {
    return layout().originTimestamp().get();
  }

  /** The day the transaction arose: the first ten characters of its origin timestamp, as text. */
  public String originDate() {
    return originTimestamp().substring(0, 10);
  }

  public String processingTimestamp() {
    return layout().processingTimestamp().get();
  }

  /**
   * The date the transaction was processed: the first ten characters of its processing timestamp,
   * such as 2022-07-06, as text.
   */
  public String processingDate() {
    return processingTimestamp().substring(0, 10);
  }

  /**
   * The whole record as text at its full length: its 350 characters as the layout reads them. So,
   * unlike the other records' {@code recordText()}, a record of another length is padded with
   * spaces or cut.
   */
  public String fullLengthRecordText() {
    return Ebcdic.decode(layout().getBytes());
  }

  public byte[] toBytes() {
    return record.clone();
  }

  private TransactionLayout layout() {
    TransactionLayout layout = new TransactionLayout();
    layout.set(record);
    return layout;
  }

  /**
   * Fills in a new transaction record field by field, by the rules the package description gives.
   */
  public static final class Builder {

    private final TransactionLayout layout = new TransactionLayout();
    private int descriptionTextEnd = DESCRIPTION_END;

    private Builder() {}

    public Builder id(String id) {
      layout.id().set(id);
      return this;
    }

    public Builder category(TransactionCategory category) {
      layout.typeCode().set(category.typeCode());
      layout.categoryCode().set(BigInteger.valueOf(category.categoryCode()));
      return this;
    }

    public Builder source(String source) {
      layout.source().set(source);
      return this;
    }

    public Builder description(String description) {
      layout.description().set(description);
      descriptionTextEnd = DESCRIPTION_END;
      return this;
    }

    /**
     * The description's text alone: the rest of its 100 characters are zero bytes, where
     * {@link #description} pads with spaces. The original leaves them so when it puts a
     * description together itself.
     */
    public Builder descriptionEndedByZeroBytes(String text) {
      layout.description().set(text);
      descriptionTextEnd = DESCRIPTION_START + text.length();
      return this;
    }

    public Builder amount(BigDecimal amount) {
      layout.amount().set(amount);
      return this;
    }

    public Builder merchantId(BigInteger merchantId) {
      layout.merchantId().set(merchantId);
      return this;
    }

    public Builder merchantName(String merchantName) {
      layout.merchantName().set(merchantName);
      return this;
    }

    public Builder merchantCity(String merchantCity) {
      layout.merchantCity().set(merchantCity);
      return this;
    }

    public Builder merchantZip(String merchantZip) {
      layout.merchantZip().set(merchantZip);
      return this;
    }

    public Builder cardNumber(CardNumber cardNumber) {
      layout.cardNumber().set(cardNumber.value());
      return this;
    }

    public Builder originTimestamp(String originTimestamp) {
      layout.originTimestamp().set(originTimestamp);
      return this;
    }

    public Builder processingTimestamp(String processingTimestamp) {
      layout.processingTimestamp().set(processingTimestamp);
      return this;
    }

    public Transaction build() {
      byte[] record = layout.getBytes();
      Arrays.fill(record, descriptionTextEnd, DESCRIPTION_END, (byte) 0);
      Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
      return new Transaction(record);
    }
  }
}
