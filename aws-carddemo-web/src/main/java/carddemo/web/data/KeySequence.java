package carddemo.web.data;

import carddemo.web.records.RecordCodec;

/**
 * The order of the keys in the record files. The original's files are in the order of the EBCDIC
 * codes of their keys (code page 037): a space comes first, then the lower-case letters, then the
 * upper-case letters, then the digits. The record files here hold one ISO 8859-1 byte per
 * character, whose own order is another (digits, upper case, lower case), so keys are compared by
 * the code each byte has in the original's files ({@link RecordCodec#code}).
 *
 * <p>Byte 00 is the lowest code in both and byte FF the highest: a key of FF bytes, the highest
 * possible key, lies beyond every other key.
 */
final class KeySequence {

    private KeySequence() {}

    /** Negative when {@code a} comes before {@code b} in the file, zero when they are the same key. */
    static int compare(byte[] a, byte[] b) {
        int length = Math.min(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int difference = RecordCodec.code((char) (a[i] & 0xFF)) - RecordCodec.code((char) (b[i] & 0xFF));
            if (difference != 0) {
                return difference;
            }
        }
        return a.length - b.length;
    }
}
