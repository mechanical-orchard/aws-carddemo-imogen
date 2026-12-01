package carddemo.web.fieldrules;

import carddemo.web.records.RecordCodec;

/**
 * Small rules for text fields that several screens share: the case of letters, the part of a
 * field up to a delimiter, and the test for a number that was not supplied. Each does exactly
 * what the original does, and the screens are compared with it.
 */
public final class Text {

    private Text() {}

    /**
     * The letters a to z become A to Z, one character for one; every other character stays as it
     * is, accented letters included.
     */
    public static String upperCase(String text) {
        StringBuilder upper = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            upper.append(c >= 'a' && c <= 'z' ? (char) (c - 'a' + 'A') : c);
        }
        return upper.toString();
    }

    /** The field up to the first occurrence of the delimiter, or all of it when the delimiter does not occur. */
    public static String upTo(String delimiter, String text) {
        int end = text.indexOf(delimiter);
        return end < 0 ? text : text.substring(0, end);
    }

    /** The field up to its first space, or all of it when it holds none. */
    public static String upToFirstSpace(String text) {
        return upTo(" ", text);
    }

    /**
     * The test of the account and card screens for a number that was not supplied: an asterisk
     * followed only by spaces, which is what those screens put in an empty field
     * themselves, or spaces only.
     */
    public static boolean isNotSupplied(String received) {
        return received.equals(RecordCodec.text("*", received.length()))
                || received.equals(RecordCodec.text("", received.length()));
    }
}
