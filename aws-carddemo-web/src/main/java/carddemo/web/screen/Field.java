package carddemo.web.screen;

import carddemo.web.records.RecordCodec;

/**
 * One field of a screen. A screen declares its fields once, in a form class of its own, each with the
 * name, length and attributes the original screen definition gives it:
 *
 * <pre>
 * final Field cardNumber = Field.input("CARDSID", 16);
 * final Field expiryMonth = Field.input("EXPMON", 2).rightJustified();
 * final Field startMonth = Field.input("SDTMM", 2).numeric().initial("  ");
 * final Field password = Field.input("PASSWD", 8).dark();
 * final Field info = Field.output("INFOMSG", 40);
 * </pre>
 *
 * For one request the field then holds what the user typed into it ({@link #typed()}) and what
 * the response page shows in it ({@link #show}, {@link #protect}, {@link #hidden}, {@link
 * #inError}). The shared field fragments in {@code fields.html} render it.
 */
public final class Field {

    private final String name;
    private final int length;
    private final boolean protectedAsDeclared;
    private boolean rightJustified;
    private boolean numeric;
    private boolean dark;
    private boolean initialCursor;
    private String initial = "";

    private ScreenPage page;
    private String received;
    private String value;
    private Boolean protectedNow;
    private Boolean hiddenNow;
    private boolean error;

    private Field(String name, int length, boolean protectedAsDeclared) {
        this.name = name;
        this.length = length;
        this.protectedAsDeclared = protectedAsDeclared;
        this.received = RecordCodec.neverFilled(length);
    }

    /** A field the user can type into, of the given length. */
    public static Field input(String name, int length) {
        return new Field(name, length, false);
    }

    /** A field the user cannot type into, of the given length. */
    public static Field output(String name, int length) {
        return new Field(name, length, true);
    }

    /** Short input arrives moved to the right and filled with zeros on the left. */
    public Field rightJustified() {
        this.rightJustified = true;
        return this;
    }

    /**
     * A field for digits that is not right-justified. Text typed into it arrives padded on the right
     * with spaces, like any other text. It is moved to the right and filled with zeros only when the
     * request marks positions as empty with NUL characters ({@link #typed()}), which is how a
     * terminal says that fewer characters were sent than the field takes.
     */
    public Field numeric() {
        this.numeric = true;
        return this;
    }

    /**
     * The content is not displayed, as for a password. Where the user can type into such a field, the
     * page never carries its content ({@link #typed()}).
     */
    public Field dark() {
        this.dark = true;
        return this;
    }

    /** The cursor starts here unless the screen places it elsewhere. */
    public Field initialCursor() {
        this.initialCursor = true;
        return this;
    }

    /** What the field shows when the screen puts nothing in it. */
    public Field initial(String text) {
        this.initial = text;
        return this;
    }

    /**
     * What the user typed into the field, always exactly as long as the field. The rules are those of
     * the terminal the original runs on, and the screens are compared with it.
     *
     * <ul>
     *   <li>Nothing typed is all NUL characters: empty (never filled in). So is a field the user
     *       could not type into on the page that came back, every field when the request brought
     *       back no page of this screen ({@link ScreenPage#isReceived()}), and every field when the
     *       page came back with Clear, PA1 or PA2 ({@link FunctionKey#bringsBackNoFields()}).
     *   <li>Shorter text is padded on the right with spaces. In a right-justified field it is moved
     *       to the right and filled with zeros instead: {@code 9} in a two-character month arrives
     *       as {@code 09}.
     *   <li>Longer text is cut. A character outside ISO 8859-1 arrives as {@code ?}.
     *   <li>In a {@link #numeric()} field a NUL character marks an empty position. Text
     *       with such a mark is read without the marked positions, and what remains, when shorter
     *       than the field, is moved to the right and filled with zeros: {@code 1} and a NUL in a
     *       two-character month arrive as {@code 01}. When nothing remains the field is empty.
     *   <li>A hidden field the user can type into keeps what the screen put there as long as it is
     *       not touched. The page does not carry that content: it travels in the page's sealed
     *       state, and the input holds a mark in its place ({@link #getValue()}). A field that comes
     *       back with the mark, or not at all, delivers what it held; one that comes back empty was
     *       erased; anything else was typed.
     *   <li>A right-justified field that comes back exactly as the page showed it was not touched
     *       and delivers what it held, trailing blanks included, with nothing moved or filled: an
     *       asterisk the screen put into a two-character month arrives as the asterisk and a space,
     *       where an asterisk typed arrives as {@code 0*}. Text typed that equals what the page
     *       showed cannot be told from the field left alone and is read as that.
     * </ul>
     */
    public String typed() {
        return received;
    }

    /** True when the text is all spaces or all NUL characters: nothing was supplied. */
    public static boolean isBlank(String text) {
        return text.isEmpty() || text.chars().allMatch(c -> c == ' ') || text.chars().allMatch(c -> c == 0);
    }

    /** True when the text is not empty and every character is a digit. */
    public static boolean isNumeric(String text) {
        return !text.isEmpty() && text.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    /**
     * Puts a value in the field for the response page. Null or a value of only NUL characters puts
     * nothing there: the field then shows its initial content.
     */
    public Field show(String value) {
        boolean nothing = value == null || (!value.isEmpty() && value.chars().allMatch(c -> c == 0));
        this.value = nothing ? null : value;
        return this;
    }

    /** Closes the field for typing on the response page. */
    public Field protect() {
        this.protectedNow = true;
        return this;
    }

    /** Opens the field for typing on the response page. */
    public Field unprotect() {
        this.protectedNow = false;
        return this;
    }

    /** Hides or displays the content on the response page, whatever the field was declared as. */
    public Field hidden(boolean hidden) {
        this.hiddenNow = hidden;
        return this;
    }

    /** Marks the field as in error; the page shows it in red. */
    public Field inError() {
        this.error = true;
        return this;
    }

    /** The field name of the original screen: the name of the input and the {@code data-field} attribute. */
    public String getName() {
        return name;
    }

    /** The element id a {@code <label for>} points to. */
    public String getId() {
        return "f-" + name;
    }

    public int getLength() {
        return length;
    }

    /**
     * The text the page puts in the field's element: at most the field's length, without trailing
     * blanks, unprintable characters as blanks. Never the content of a hidden field. A hidden field
     * the user can type into and that holds something gets a mark instead, the same for any content:
     * one underscore more than the field takes, so that nothing typed can equal it. Every other
     * hidden field gets nothing.
     */
    public String getValue() {
        if (isHidden()) {
            return isProtected() || held().isEmpty() ? "" : untouchedMark();
        }
        return text(value == null ? initial : value);
    }

    /** Content as the page shows it: cut to the field, unprintable characters as blanks, no trailing blanks. */
    private String text(String content) {
        String shown = cut(content);
        StringBuilder text = new StringBuilder(shown.length());
        for (int i = 0; i < shown.length(); i++) {
            char c = shown.charAt(i);
            text.append(c < ' ' || (c >= 0x7F && c <= 0x9F) ? ' ' : c);
        }
        return text.toString().stripTrailing();
    }

    /** True when the user cannot type into the field on the response page. */
    public boolean isProtected() {
        return protectedNow == null ? protectedAsDeclared : protectedNow;
    }

    /** True when the content is not displayed: a password input, or an element with {@code hidden}. */
    public boolean isHidden() {
        return hiddenNow == null ? dark : hiddenNow;
    }

    public boolean isError() {
        return error;
    }

    /** True when the cursor is in this field on the response page. */
    public boolean isFocus() {
        return page != null && page.cursorField() == this;
    }

    /**
     * What the field holds once the response page is shown: what the screen put there, padded to the
     * field's length, else its initial content; empty when neither.
     */
    String held() {
        if (value == null && initial.isEmpty()) {
            return "";
        }
        String content = cut(value == null ? initial : value);
        return content + " ".repeat(length - content.length());
    }

    /**
     * What this right-justified field delivers as long as nobody touches it, where the text the page
     * shows does not say it: the content with its trailing blanks. Empty when the field is not
     * right-justified, shows no text, shows all of its content, or has a NUL character before the end
     * of its text.
     */
    String sentUntouched() {
        String sent = held().replace("\0", "");
        String shown = text(held());
        return rightJustified && !shown.isEmpty() && !shown.equals(sent) && shown.equals(text(sent)) ? sent : "";
    }

    /** True when the text is what the page showed in a field that held this content. */
    boolean isTextOf(String text, String content) {
        return text(content).equals(text);
    }

    /** True when the text is the mark a page puts in a hidden field that holds something. */
    boolean isUntouchedMark(String text) {
        return untouchedMark().equals(text);
    }

    private String untouchedMark() {
        return "_".repeat(length + 1);
    }

    private String cut(String text) {
        return text.length() > length ? text.substring(0, length) : text;
    }

    /** Ties the field to the page of this request and gives it what was typed, or null for nothing. */
    void bind(ScreenPage page, String typed) {
        this.page = page;
        this.received = RecordCodec.neverFilled(length);
        String sent = typed == null ? "" : typed;
        boolean sentShort = numeric && sent.indexOf('\0') >= 0;
        if (sentShort) {
            sent = sent.replace("\0", "");
        }
        if (sent.isEmpty()) {
            return;
        }
        boolean right = rightJustified || sentShort;
        StringBuilder latin = new StringBuilder(length);
        sent.codePoints().limit(length).forEach(c -> latin.append(c > 0xFF ? '?' : (char) c));
        String fill = String.valueOf(right ? '0' : ' ').repeat(length - latin.length());
        this.received = right ? fill + latin : latin + fill;
    }

    boolean isProtectedAsDeclared() {
        return protectedAsDeclared;
    }

    boolean isRightJustified() {
        return rightJustified;
    }

    boolean isNumericAsDeclared() {
        return numeric;
    }

    boolean isDark() {
        return dark;
    }

    boolean isInitialCursor() {
        return initialCursor;
    }

    String initialContent() {
        return initial;
    }
}
