package carddemo.web.reportrequest;

import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a typed date part (a month, day or year) as a number, the way the original does. The
 * text may hold, around its digits: spaces; one sign, {@code +} or {@code -} in front, or
 * {@code +}, {@code -}, {@code CR} or {@code DB} after; the currency sign {@code $} before the
 * digits, after a sign in front; commas among the digits before the decimal point; one decimal
 * point, with digits before it, after it or both.
 *
 * <p>Only the digits before the decimal point count: the sign and the decimals are dropped, with
 * no rounding.
 *
 * <p>For a text that is not such a number, the result is the number made of the digits of the text
 * in their order, and zero when the text holds no digit: {@code 20X4} is 204, {@code 2 24} is
 * 224, {@code AB} is 0. A request therefore never fails on what was typed.
 */
final class TypedNumber {

    private static final String DIGITS = "(?:(?<whole>\\d[\\d,]*)(?:\\.\\d*)?|\\.\\d+)";

    private static final Pattern SIGN_IN_FRONT = Pattern.compile(" *(?:[+-] *)?(?:\\$ *)?" + DIGITS + " *");

    private static final Pattern SIGN_AFTER =
            Pattern.compile(" *(?:\\$ *)?" + DIGITS + " *(?:[+-]|CR|DB) *", Pattern.CASE_INSENSITIVE);

    private TypedNumber() {}

    /** The number the text represents, without its sign and without what follows its decimal point. */
    static BigInteger wholePartOf(String text) {
        Matcher number = SIGN_IN_FRONT.matcher(text);
        if (!number.matches()) {
            number = SIGN_AFTER.matcher(text);
        }
        if (!number.matches()) {
            String digits = text.replaceAll("[^0-9]", "");
            return digits.isEmpty() ? BigInteger.ZERO : new BigInteger(digits);
        }
        String whole = number.group("whole");
        return whole == null ? BigInteger.ZERO : new BigInteger(whole.replace(",", ""));
    }
}
