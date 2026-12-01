package carddemo.web.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The key sequence of the record files is that of the original's files: the EBCDIC codes of code page 037. */
class KeySequenceTest {

    /** The characters of a key in the order of their codes in code page 037, X'40' (space) to X'F9' (9). */
    private static final String ASCENDING = " .<(+|&!$*);-/,%_>?`:#@'=\"abcdefghijklmnopqr~stuvwxyz^[]{ABCDEFGHI}JKLMNOPQR\\STUVWXYZ0123456789";

    private static byte[] key(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Punctuation, lower-case letters, upper-case letters and digits follow each other as their EBCDIC codes do. */
    @Test
    void charactersCompareByTheirEbcdicCodes() {
        for (int i = 1; i < ASCENDING.length(); i++) {
            String lower = ASCENDING.substring(i - 1, i);
            String higher = ASCENDING.substring(i, i + 1);
            assertTrue(KeySequence.compare(key(lower), key(higher)) < 0, "'" + lower + "' before '" + higher + "'");
            assertTrue(KeySequence.compare(key(higher), key(lower)) > 0, "'" + higher + "' after '" + lower + "'");
        }
    }

    /** Keys compare character by character from the left; the first difference decides. */
    @Test
    void theFirstDifferenceDecides() {
        assertTrue(KeySequence.compare(key("user0001"), key("ADMIN001")) < 0);
        assertTrue(KeySequence.compare(key("ADMIN001"), key("12345678")) < 0);
        assertTrue(KeySequence.compare(key("USER000a"), key("USER0001")) < 0);
        assertTrue(KeySequence.compare(key("USER0002"), key("USER0001")) > 0);
        assertTrue(KeySequence.compare(key("A       "), key("Aa      ")) < 0);
        assertEquals(0, KeySequence.compare(key("USER0001"), key("USER0001")));
    }

    /** LOW-VALUES lies before every other key and HIGH-VALUES behind every other key. */
    @Test
    void lowValuesAreFirstAndHighValuesLast() {
        byte[] low = {0};
        byte[] high = {(byte) 0xFF};
        for (int b = 1; b < 0xFF; b++) {
            byte[] other = {(byte) b};
            assertTrue(KeySequence.compare(low, other) < 0, "LOW-VALUES before byte " + b);
            assertTrue(KeySequence.compare(other, high) < 0, "HIGH-VALUES after byte " + b);
        }
    }

    /** Every byte has a place of its own, so only the same key compares as equal. */
    @Test
    void noTwoBytesShareAPlace() {
        List<byte[]> all = new ArrayList<>();
        for (int b = 0; b <= 0xFF; b++) {
            all.add(new byte[] {(byte) b});
        }
        all.sort(KeySequence::compare);
        for (int i = 1; i < all.size(); i++) {
            assertTrue(KeySequence.compare(all.get(i - 1), all.get(i)) < 0);
        }
    }
}
