package carddemo.records;

import carddemo.records.CategoryBalanceLayout.Key;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;
import java.util.Arrays;

/**
 * What one account owes in one category of transactions, as the category balance file holds it.
 * The package description says how its fields are read and written. Because a field is read only
 * when asked, a balance whose amount is not a number can be printed all the same and, at a zero
 * rate, passed over.
 */
public final class CategoryBalance {

  /** A category balance record is this many bytes long. */
  public static final int LENGTH = 50;

  // Where the 22 bytes nothing reads begin.
  private static final int UNUSED_TAIL_START = 28;

  private final byte[] record;

  private CategoryBalance(byte[] record) {
    this.record = record;
  }

  public static CategoryBalance from(byte[] record) {
    return new CategoryBalance(record.clone());
  }

  /**
   * A new balance filed under the key, holding the amount. Its last 22 bytes, which nothing reads,
   * are zero bytes, not the spaces a fresh layout holds.
   */
  public static CategoryBalance of(CategoryBalanceKey key, BigDecimal amount) {
    CategoryBalanceLayout layout = new CategoryBalanceLayout();
    layout.set(key.toBytes());
    layout.amount().set(amount);
    byte[] record = layout.getBytes();
    Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
    return new CategoryBalance(record);
  }

  public AccountNumber accountNumber() {
    return AccountNumber.fromField(layout().key().accountNumber().getBytes());
  }

  public TransactionCategory category() {
    Key key = layout().key();
    return new TransactionCategory(
        key.typeCode().get(), key.categoryCode().get().intValueExact());
  }

  public BigDecimal amount() {
    return layout().amount().get();
  }

  public String recordText() {
    return Ebcdic.decode(record);
  }

  /**
   * This balance with its amount changed. The amount is written as the field holds it, nine
   * digits and cents; digits beyond those are lost.
   */
  public CategoryBalance withAmount(BigDecimal amount) {
    CategoryBalanceLayout layout = layout();
    layout.amount().set(amount);
    return new CategoryBalance(layout.getBytes());
  }

  public byte[] toBytes() {
    return record.clone();
  }

  private CategoryBalanceLayout layout() {
    CategoryBalanceLayout layout = new CategoryBalanceLayout();
    layout.set(record);
    return layout;
  }
}
