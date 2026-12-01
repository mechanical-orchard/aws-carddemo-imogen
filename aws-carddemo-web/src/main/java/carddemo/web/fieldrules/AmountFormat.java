package carddemo.web.fieldrules;

import carddemo.web.records.RecordCodec;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * The text the screens show for the signed amounts of the records, in the two forms the original
 * shows them in.
 */
public final class AmountFormat {

    private AmountFormat() {}

    /**
     * An amount with its leading zeros, such as {@code +00000123.45}: eight digits before the
     * point on the transaction screens, ten on the bill payment screen. The sign first, a minus
     * for a negative amount and a plus otherwise, then the digits, the point and two decimals.
     * Decimals beyond the second and digits beyond {@code integerDigits} are dropped; the sign
     * stays that of the amount, also over digits that are all zeros then.
     */
    public static String withLeadingZeros(BigDecimal amount, int integerDigits) {
        BigInteger hundredths = amount.abs().setScale(2, RoundingMode.DOWN).unscaledValue()
                .mod(BigInteger.TEN.pow(integerDigits + 2));
        String digits = RecordCodec.digits(hundredths.toString(), integerDigits + 2);
        return (amount.signum() < 0 ? "-" : "+") + digits.substring(0, integerDigits) + "."
                + digits.substring(integerDigits);
    }

    /**
     * An amount as the account screens show it, such as {@code +      1,234.56}: the sign first,
     * then nine digits before the point with their commas, leading zeros and the commas among
     * them blank, the point and two decimals. That is one digit less before the point than an
     * amount of the account record holds: the highest is dropped, and what is left decides the
     * sign, so if only zeros are left the amount is shown as positive. Null is shown as zero.
     */
    public static String withCommas(BigDecimal amount) {
        BigDecimal shown = amount == null ? BigDecimal.ZERO : amount;
        long hundredths = shown.abs().setScale(2, RoundingMode.DOWN).unscaledValue()
                .mod(BigInteger.TEN.pow(11)).longValueExact();
        char sign = shown.signum() < 0 && hundredths != 0 ? '-' : '+';
        String integer = hundredths < 100 ? "" : String.format(Locale.ROOT, "%,d", hundredths / 100);
        return String.format(Locale.ROOT, "%c%11s.%02d", sign, integer, hundredths % 100);
    }
}
