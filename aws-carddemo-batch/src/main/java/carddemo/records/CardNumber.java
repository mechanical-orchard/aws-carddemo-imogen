package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.util.Arrays;

/**
 * The sixteen characters that number a card, exactly as its records hold them. Card numbers are
 * ordered as the files order them, by their EBCDIC bytes: letters come before digits, so a card
 * number starting "A" sorts before one starting "1". For numbers read from records, which hold
 * one byte per character, this order is consistent with equals.
 */
public record CardNumber(String value) implements Comparable<CardNumber> {

  /** A card number field holds sixteen characters. */
  public static final int LENGTH = 16;

  /** The number a record's card number field holds, decoded character for character. */
  public static CardNumber fromField(byte[] field) {
    return new CardNumber(Ebcdic.decode(field));
  }

  /**
   * The number as the files are keyed by it. Decoding is one-to-one, so these are the bytes the
   * record held.
   */
  public byte[] toKey() {
    return Ebcdic.of(value);
  }

  @Override
  public int compareTo(CardNumber other) {
    return Arrays.compareUnsigned(Ebcdic.of(value), Ebcdic.of(other.value));
  }
}
