package carddemo.web.screen;

import jakarta.servlet.http.HttpServletRequest;

/**
 * The key a page was sent back with: Enter, one of the 24 function keys of the terminal the
 * original runs on, Clear, or one of its two attention keys (PA1, PA2).
 */
public enum FunctionKey {
    ENTER, F1, F2, F3, F4, F5, F6, F7, F8, F9, F10, F11, F12,
    F13, F14, F15, F16, F17, F18, F19, F20, F21, F22, F23, F24,
    /** Clear and the two attention keys: they send the key alone ({@link #bringsBackNoFields()}). */
    CLEAR, PA1, PA2,
    /** Anything else a request names as its key; every screen treats it as an invalid key. */
    UNKNOWN;

    /**
     * True for Clear, PA1 and PA2. On a terminal these keys send the key and nothing of the screen, so
     * every field of a page that comes back with one of them is empty ({@link Field#typed()}),
     * whatever the request carries. With every other key the fields come back.
     */
    public boolean bringsBackNoFields() {
        return this == CLEAR || this == PA1 || this == PA2;
    }

    /**
     * The key as the account and card screens read it: F13 to F24 count as F1 to F12, every other key
     * as itself. As in the original.
     */
    public FunctionKey asFirstTwelve() {
        return ordinal() >= F13.ordinal() && ordinal() <= F24.ordinal() ? values()[ordinal() - 12] : this;
    }

    /**
     * The key of a request. Only a page that is sent back presses a key: a POST names it in its
     * {@code key} form field, as every button of a page does, Enter included. Any other request opens
     * an address and counts as Enter.
     */
    public static FunctionKey of(HttpServletRequest request) {
        return "POST".equals(request.getMethod()) ? parse(request.getParameter("key")) : ENTER;
    }

    /**
     * The key named by the {@code key} form field, spelled exactly as the buttons spell it: {@code
     * ENTER}, {@code F1} to {@code F24}, {@code CLEAR}, {@code PA1}, {@code PA2}. Anything else is
     * {@link #UNKNOWN}, {@code enter} and {@code f3} among them, and so is a missing or blank value: a
     * request made without a key must not pass for Enter.
     */
    public static FunctionKey parse(String value) {
        for (FunctionKey key : values()) {
            if (key != UNKNOWN && key.name().equals(value)) {
                return key;
            }
        }
        return UNKNOWN;
    }
}
