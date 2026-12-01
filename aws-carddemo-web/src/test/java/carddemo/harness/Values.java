package carddemo.harness;

/** One rule for how a field's content is compared between the two sides. */
final class Values {

    private Values() {}

    /**
     * NUL bytes read as blanks. Trailing blanks never count. Leading blanks count only in a
     * field that can be typed into: in a display-only field they are positioning, which a web
     * page does with layout.
     */
    static String normalize(String raw, boolean editable) {
        String v = raw == null ? "" : raw.replace('\0', ' ').replace(' ', ' ');
        return editable ? v.stripTrailing() : v.strip();
    }
}
