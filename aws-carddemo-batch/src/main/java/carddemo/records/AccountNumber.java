package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;

/**
 * The eleven characters that number an account, exactly as its records hold them. Accounts are
 * compared and looked up by these characters, so a number is used as written even when it is
 * blank or not all digits. Where a record holds the number in a number field, as a category
 * balance key, an export record, a report line and the account listing's records do, it is read as
 * a figure with {@link #numericValue()}.
 */
public record AccountNumber(String value) {

  /** An account number field holds eleven characters. */
  public static final int LENGTH = 11;

  /** The number a record's account number field holds, decoded character for character. */
  public static AccountNumber fromField(byte[] field) {
    return new AccountNumber(Ebcdic.decode(field));
  }

  /**
   * The number as the files are keyed by it. Decoding is one-to-one, so these are the bytes the
   * record held, and two numbers are equal exactly when their bytes are.
   */
  public byte[] toKey() {
    return Ebcdic.of(value);
  }

  /**
   * The number read as a figure, the way a record's eleven-digit number field reads these
   * characters (the package description gives the rule). A blank number reads 0, and
   * "0000000000A" and "0000000000J" both read 1; a character whose byte ends in A to F, such as
   * "*" or "!", fails with IllegalArgumentException. A value of another length reads as if cut,
   * or padded with blanks, to eleven characters.
   */
  public BigInteger numericValue() {
    // Read through an account record's own number field: laying the characters over the start of
    // the record is what pads or cuts them, which the field alone would refuse to do.
    AccountLayout layout = new AccountLayout();
    layout.set(toKey());
    return layout.accountNumber().get();
  }
}
