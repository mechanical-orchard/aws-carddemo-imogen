package carddemo.web.accountupdate;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Reads typed text as a number the way Account Update reads an amount, a month or a day. The
 * result is the number, or nothing when the text is not one.
 *
 * <p>A number is digits with at most one decimal point and a digit on at least one side of it,
 * blanks before and after, and at most one sign: {@code +} or {@code -} in front, or {@code +},
 * {@code -}, {@code CR} or {@code DB} after. An amount may also have a {@code $} before the
 * digits and commas between the digits before the point. These are the forms the original
 * accepts.
 */
final class NumericText {

    private final String text;
    private final boolean currency;
    private int at;

    private NumericText(String text, boolean currency) {
        this.text = text;
        this.currency = currency;
    }

    /** The number a text reads as, without a currency sign or commas. */
    static Optional<BigDecimal> number(String text) {
        return new NumericText(text, false).parse();
    }

    /** The number a text reads as when a currency sign and commas are allowed. */
    static Optional<BigDecimal> amount(String text) {
        return new NumericText(text, true).parse();
    }

    private Optional<BigDecimal> parse() {
        blanks();
        Boolean negative = leadingSign();
        blanks();
        if (currency && at < text.length() && text.charAt(at) == '$') {
            at++;
            blanks();
        }
        String digits = digits();
        if (digits == null) {
            return Optional.empty();
        }
        blanks();
        if (negative == null) {
            negative = trailingSign();
            blanks();
        }
        if (at < text.length()) {
            return Optional.empty();
        }
        BigDecimal value = new BigDecimal(digits);
        return Optional.of(Boolean.TRUE.equals(negative) ? value.negate() : value);
    }

    private void blanks() {
        while (at < text.length() && text.charAt(at) == ' ') {
            at++;
        }
    }

    /** A sign in front: true for minus, false for plus, null for none. */
    private Boolean leadingSign() {
        if (at < text.length() && (text.charAt(at) == '+' || text.charAt(at) == '-')) {
            return text.charAt(at++) == '-';
        }
        return null;
    }

    /** A sign after the digits: minus, {@code CR} and {@code DB} make the number negative. */
    private Boolean trailingSign() {
        Boolean sign = leadingSign();
        if (sign == null && (text.regionMatches(true, at, "CR", 0, 2) || text.regionMatches(true, at, "DB", 0, 2))) {
            at += 2;
            return true;
        }
        return sign;
    }

    /** The digits with their point as a decimal number; null when there are none. */
    private String digits() {
        StringBuilder number = new StringBuilder();
        int whole = 0;
        while (at < text.length() && (isDigit(at) || (currency && isCommaBetweenDigits(at)))) {
            if (isDigit(at)) {
                number.append(text.charAt(at));
                whole++;
            }
            at++;
        }
        int decimals = 0;
        if (at < text.length() && text.charAt(at) == '.') {
            at++;
            while (at < text.length() && isDigit(at)) {
                decimals++;
                at++;
            }
        }
        if (whole + decimals == 0) {
            return null;
        }
        return (whole == 0 ? "0" : number) + "." + (decimals == 0 ? "0" : text.substring(at - decimals, at));
    }

    private boolean isDigit(int index) {
        return index >= 0 && index < text.length() && text.charAt(index) >= '0' && text.charAt(index) <= '9';
    }

    private boolean isCommaBetweenDigits(int index) {
        return text.charAt(index) == ',' && isDigit(index - 1) && isDigit(index + 1);
    }
}
