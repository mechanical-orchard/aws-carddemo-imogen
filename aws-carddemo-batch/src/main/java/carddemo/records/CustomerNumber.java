package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;

/**
 * The nine characters that number a customer, exactly as its records hold them. The number is
 * looked up character for character, so it is used as written even when it is blank or not all
 * digits. A job that writes it into a number field of another record reads it as a figure with
 * {@link #numericValue()}.
 */
public record CustomerNumber(String value) {

  /** A customer number field holds nine characters. */
  public static final int LENGTH = 9;

  /** The number a record's customer number field holds, decoded character for character. */
  public static CustomerNumber fromField(byte[] field) {
    return new CustomerNumber(Ebcdic.decode(field));
  }

  /**
   * The number as the customer file is keyed by it. Decoding is one-to-one, so these are the
   * bytes the record held.
   */
  public byte[] toKey() {
    return Ebcdic.of(value);
  }

  /**
   * The number read as a figure, the way a record's nine-digit number field reads these
   * characters (the package description gives the rule): a blank reads 0, a letter reads as a
   * digit, and a character whose byte ends in A to F fails with IllegalArgumentException. A value
   * of another length reads as if cut, or padded with blanks, to nine characters.
   */
  public BigInteger numericValue() {
    // Read through a customer record's own number field: laying the characters over the start of
    // the record is what pads or cuts them, which the field alone would refuse to do.
    CustomerLayout layout = new CustomerLayout();
    layout.set(toKey());
    return layout.customerNumber().get();
  }
}
