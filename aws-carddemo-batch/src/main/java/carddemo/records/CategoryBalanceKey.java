package carddemo.records;

import carddemo.records.CategoryBalanceLayout.Key;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;

/**
 * Where a category balance is filed: an account and a category of transactions. As text it is
 * the account number, the type code and the four-digit category code run together:
 * 10000000001CR0001. The file holds the account number as a figure, so two keys that differ as
 * values can file the same balance when a number is not all digits: a blank number and eleven
 * zeros give the same key.
 */
public record CategoryBalanceKey(AccountNumber accountNumber, TransactionCategory category) {

  /** A key is this many bytes: the account number, the type code and the category code. */
  public static final int LENGTH = 17;

  /**
   * The key as the file holds it. The record keeps the account number in a number field, so the
   * number is written as its figure ({@link AccountNumber#numericValue()}) in eleven digits: an
   * all-digit number is written unchanged and a blank one as eleven zeros, while other characters
   * are read as the number field reads them, and some cannot be read at all and fail.
   */
  public byte[] toBytes() {
    Key key = new CategoryBalanceLayout().key();
    key.accountNumber().set(accountNumber.numericValue());
    key.typeCode().set(category.typeCode());
    key.categoryCode().set(BigInteger.valueOf(category.categoryCode()));
    return key.getBytes();
  }

  /** The key as text, character for character. */
  public String text() {
    return Ebcdic.decode(toBytes());
  }
}
