package carddemo.statements;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * How a statement shows an amount of money: nine whole digits, a point, two decimals and a sign,
 * thirteen characters in all. Fractions of a cent are dropped, never rounded, and digits above
 * the ninth are lost, as the original's printed fields lose them. The sign is "-" for a negative
 * amount and a space otherwise, but an amount that shows as zero has no sign. For example,
 * -1,234.567 shows as "000001234.56-" with leading zeros and "     1234.56-" with leading spaces.
 * 2,345,678,901.23 shows as "345678901.23 ", and -0.004 as "000000000.00 ".
 */
enum AmountFormat {
  /** Leading zeros, as the current balance is shown: "000001234.56-". */
  LEADING_ZEROS,
  /** Leading zeros shown as spaces, as transactions and the total are shown: "     1234.56-". */
  LEADING_SPACES;

  private static final int WHOLE_DIGITS = 9;
  private static final int CENTS_DIGITS = 2;
  // Whole billions do not fit in nine whole digits, so they are not shown.
  private static final BigInteger ONE_BILLION_IN_CENTS =
      BigInteger.TEN.pow(WHOLE_DIGITS + CENTS_DIGITS);

  String format(BigDecimal amount) {
    BigInteger shownCents = amount.setScale(CENTS_DIGITS, RoundingMode.DOWN).unscaledValue()
        .abs().mod(ONE_BILLION_IN_CENTS);
    String digits = zeroPadded(shownCents, WHOLE_DIGITS + CENTS_DIGITS);
    String sign = amount.signum() < 0 && shownCents.signum() != 0 ? "-" : " ";
    return whole(digits.substring(0, WHOLE_DIGITS)) + "." + digits.substring(WHOLE_DIGITS) + sign;
  }

  private String whole(String digits) {
    return switch (this) {
      case LEADING_ZEROS -> digits;
      case LEADING_SPACES -> leadingZerosAsSpaces(digits);
    };
  }

  // BigInteger.toString writes ASCII digits whatever the locale, which String.format does not.
  private static String zeroPadded(BigInteger number, int width) {
    String digits = number.toString();
    return "0".repeat(width - digits.length()) + digits;
  }

  private static String leadingZerosAsSpaces(String digits) {
    String significant = digits.replaceFirst("^0+", "");
    return " ".repeat(digits.length() - significant.length()) + significant;
  }
}
