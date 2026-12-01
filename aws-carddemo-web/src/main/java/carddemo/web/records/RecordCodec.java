package carddemo.web.records;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * The one place where record bytes become Java values and back. The data files hold each record
 * as fixed-length character data, one byte per character (ISO 8859-1): text fields padded with
 * spaces, unsigned numbers as digits, and signed numbers as digits whose last character also
 * carries the sign.
 *
 * <p>The sign form is the mainframe's, on read and on write: the last digit 0 to 9 is stored as
 * <code>{</code>, {@code A} to {@code I} when the value is positive and as <code>}</code>,
 * {@code J} to {@code R} when it is negative. So +123.45 in a field of nine digits and two
 * decimals is {@code 0000001234E} and -123.45 is {@code 0000001234N}.
 *
 * <p>The original holds the same characters in EBCDIC, code page 037. Where its answer depends
 * on the code of a character, the code is asked here ({@link #code}): the order of the keys in
 * a file, and the digit a character counts as once it is in a numeric field ({@link
 * #digitHalf}, {@link #readAsDigits}).
 */
public final class RecordCodec {

    private static final String POSITIVE_LAST_DIGIT = "{ABCDEFGHI";
    private static final String NEGATIVE_LAST_DIGIT = "}JKLMNOPQR";

    /** The code in code page 037 of each ISO 8859-1 character, and the character of each code. */
    private static final int[] CODE = new int[256];
    private static final char[] CHARACTER = new char[256];

    static {
        byte[] characters = new byte[256];
        for (int i = 0; i < characters.length; i++) {
            characters[i] = (byte) i;
        }
        byte[] ebcdic = new String(characters, StandardCharsets.ISO_8859_1).getBytes(Charset.forName("IBM037"));
        for (int i = 0; i < CODE.length; i++) {
            CODE[i] = ebcdic[i] & 0xFF;
        }
        // Line feed is X'25' in code page 037; the converter gives it X'15', the code of the next-line character.
        CODE[0x0A] = 0x25;
        // Byte FF stands for the highest code, X'FF', and not for the letter ISO 8859-1 has there;
        // the control character that X'FF' is in code page 037 takes the code of that letter.
        CODE[0xFF] = 0xFF;
        CODE[0x9F] = 0xDF;
        for (int i = 0; i < CODE.length; i++) {
            CHARACTER[CODE[i]] = (char) i;
        }
    }

    private RecordCodec() {}

    /**
     * The code of a character in the original's character set, EBCDIC code page 037: a space is
     * X'40', the lower-case letters lie between X'81' and X'A9', the upper-case letters between
     * X'C1' and X'E9', the digits are X'F0' to X'F9'. The NUL character is X'00' and the
     * character of {@link #highestKey} X'FF'; no two characters share a code. A character
     * outside ISO 8859-1 has the code of {@code ?}, as which it is written to a record.
     */
    public static int code(char character) {
        return CODE[character > 0xFF ? '?' : character];
    }

    /**
     * The digit half of a character: the low four bits of its code in the original's character
     * set, 0 to 15. It is what a character counts as where the original reads it as a digit of
     * a number: {@code 0} to {@code 9} are 0 to 9, {@code A} to {@code I} and {@code J} to
     * {@code R} are 1 to 9, {@code S} to {@code Z} are 2 to 9, and the lower-case letters the
     * same; a space, {@code -}, <code>{</code>, <code>}</code> and the NUL character are 0. A
     * half above 9 is not a digit: {@code .}, {@code $} and {@code ,} have 11, {@code *} has 12,
     * {@code +} has 14.
     */
    public static int digitHalf(char character) {
        return code(character) & 0x0F;
    }

    /**
     * Characters as the original holds them once it has copied them from a text field into an
     * unsigned number field of the same length. Every character is kept but the last, which is
     * completed to a digit by its code: the digit half stays and the other half becomes that of
     * a digit, X'F'. So a digit stays what it is, {@code A} (X'C1') becomes {@code 1}, {@code J}
     * (X'D1') {@code 1}, {@code X} (X'E7') {@code 7}, and a space (X'40') or {@code -} (X'60')
     * becomes {@code 0}. A last character whose digit half is above 9 becomes the character that
     * has the completed code, which is not a digit: {@code *} (X'5C') becomes {@code Ü} (X'FC').
     * Null and the empty text are the empty text.
     */
    public static String readAsDigits(String characters) {
        if (characters == null || characters.isEmpty()) {
            return "";
        }
        int last = characters.length() - 1;
        return characters.substring(0, last) + CHARACTER[0xF0 | digitHalf(characters.charAt(last))];
    }

    /** A value as a text field holds it: cut to the length, or padded on the right with spaces. Null is all spaces. */
    public static String text(String value, int length) {
        String v = value == null ? "" : value;
        return v.length() >= length ? v.substring(0, length) : v + " ".repeat(length - v.length());
    }

    /**
     * A value as an unsigned number field holds it: the last {@code length} characters, padded on
     * the left with zeros. Null is all zeros.
     */
    public static String digits(String value, int length) {
        String v = value == null ? "" : value;
        return v.length() >= length ? v.substring(v.length() - length) : "0".repeat(length - v.length()) + v;
    }

    /** NUL characters for a field of {@code length} characters: what a field holds when it was never filled in. */
    public static String neverFilled(int length) {
        return "\u0000".repeat(length);
    }

    /** The highest possible key of {@code length} characters: beyond the last record of any file. */
    public static String highestKey(int length) {
        return "\u00FF".repeat(length);
    }

    /** Starts reading a record; a record shorter than {@code length} is read as padded with spaces. */
    public static Reader reader(byte[] record, int length) {
        byte[] full = new byte[length];
        Arrays.fill(full, (byte) ' ');
        System.arraycopy(record, 0, full, 0, Math.min(record.length, length));
        return new Reader(full);
    }

    /** Starts writing a record of {@code length} bytes. */
    public static Writer writer(int length) {
        return new Writer(length);
    }

    /** Reads the fields of one record, first to last. */
    public static final class Reader {
        private final byte[] record;
        private int at;
        private boolean signedFieldsAreNumbers = true;

        private Reader(byte[] record) {
            this.record = record;
        }

        /** The next {@code length} characters exactly as stored: a text field or an unsigned number. */
        public String text(int length) {
            String s = new String(record, at, length, StandardCharsets.ISO_8859_1);
            at += length;
            return s;
        }

        /**
         * The next signed number: {@code digits} characters, the last {@code scale} of them
         * decimals. A character that is neither a digit nor a digit with its sign counts by its
         * low four bits, as the mainframe reads it, so no content makes this fail. Whether the
         * field held a number is asked with {@link #signedFieldsAreNumbers()}.
         */
        public BigDecimal signed(int digits, int scale) {
            String s = text(digits);
            signedFieldsAreNumbers &= isSignedNumber(s);
            StringBuilder number = new StringBuilder(digits);
            for (int i = 0; i < digits - 1; i++) {
                number.append((char) ('0' + digitOf(s.charAt(i))));
            }
            char last = s.charAt(digits - 1);
            boolean negative = NEGATIVE_LAST_DIGIT.indexOf(last) >= 0;
            int lastDigit = negative ? NEGATIVE_LAST_DIGIT.indexOf(last)
                    : POSITIVE_LAST_DIGIT.indexOf(last) >= 0 ? POSITIVE_LAST_DIGIT.indexOf(last) : digitOf(last);
            number.append((char) ('0' + lastDigit));
            BigDecimal value = new BigDecimal(new BigInteger(number.toString()), scale);
            return negative ? value.negate() : value;
        }

        /**
         * The {@code length} characters read last, exactly as stored: the field just read, for a
         * record class that writes a field it was not given a new value for as the file held it.
         */
        public String stored(int length) {
            return new String(record, at - length, length, StandardCharsets.ISO_8859_1);
        }

        /**
         * Whether every signed field read so far held a number: a digit in every position, the
         * last one alone or with its sign (<code>{</code>, {@code A} to {@code I},
         * <code>}</code>, {@code J} to {@code R}). A record class asks this once its signed
         * fields are read, for the screens to which it matters: the original ends abnormally
         * when it formats a field that holds no number for display.
         */
        public boolean signedFieldsAreNumbers() {
            return signedFieldsAreNumbers;
        }

        private static boolean isSignedNumber(String stored) {
            int last = stored.length() - 1;
            for (int i = 0; i < last; i++) {
                if (!isDigit(stored.charAt(i))) {
                    return false;
                }
            }
            char sign = stored.charAt(last);
            return isDigit(sign) || POSITIVE_LAST_DIGIT.indexOf(sign) >= 0 || NEGATIVE_LAST_DIGIT.indexOf(sign) >= 0;
        }

        private static boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private static int digitOf(char c) {
            int low = c & 0x0F;
            return low > 9 ? 9 : low;
        }
    }

    /** Writes the fields of one record, first to last. */
    public static final class Writer {
        private final byte[] record;
        private int at;

        private Writer(int length) {
            record = new byte[length];
            Arrays.fill(record, (byte) ' ');
        }

        /**
         * A text field or an unsigned number: the value cut or padded with spaces to the length. A
         * character outside ISO 8859-1 is written as {@code ?}.
         */
        public Writer text(String value, int length) {
            byte[] bytes = RecordCodec.text(value, length).getBytes(StandardCharsets.ISO_8859_1);
            System.arraycopy(bytes, 0, record, at, length);
            at += length;
            return this;
        }

        /**
         * A signed number of {@code digits} characters, the last {@code scale} of them decimals,
         * in the mainframe sign form. Decimals beyond the scale and digits beyond the size are
         * dropped, not rounded, as the original drops them; a value that becomes zero that way
         * is written as positive zero. Null is written as zero.
         */
        public Writer signed(BigDecimal value, int digits, int scale) {
            BigDecimal v = value == null ? BigDecimal.ZERO : value;
            BigInteger unscaled = v.abs().setScale(scale, RoundingMode.DOWN).unscaledValue()
                    .mod(BigInteger.TEN.pow(digits));
            String number = digits(unscaled.toString(), digits);
            int lastDigit = number.charAt(digits - 1) - '0';
            boolean negative = v.signum() < 0 && unscaled.signum() != 0;
            String stored = number.substring(0, digits - 1)
                    + (negative ? NEGATIVE_LAST_DIGIT : POSITIVE_LAST_DIGIT).charAt(lastDigit);
            return text(stored, digits);
        }

        /** The finished record. */
        public byte[] bytes() {
            return record.clone();
        }
    }
}
