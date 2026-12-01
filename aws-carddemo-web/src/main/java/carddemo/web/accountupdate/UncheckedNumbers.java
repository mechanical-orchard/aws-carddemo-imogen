package carddemo.web.accountupdate;

import carddemo.web.fieldrules.NonDigitPolicy;
import carddemo.web.records.RecordCodec;
import java.util.OptionalLong;

/**
 * Reads typed characters as a number in the few places where the screen compares a month, a day,
 * a year or the account number before it has checked that they are digits. Each character counts
 * as the digit its character code ends in, so a letter reads as a digit and a space or an empty
 * (never filled in) position as zero. As in the original; see docs/programs/COACTUPC/README.md.
 *
 * <p>A point, a comma, a dollar sign, a plus sign or an asterisk has no such digit. By default
 * characters like these are simply not a number. When the application is started with {@code
 * carddemo.numeric.invalid-digit=program-check}, reading them ends the request abnormally
 * instead: this object remembers that, the checks go on, and the screen looks at {@link
 * #endedTheRequest} when they are done.
 */
final class UncheckedNumbers {

    private final NonDigitPolicy policy;
    private boolean endedTheRequest;

    UncheckedNumbers(NonDigitPolicy policy) {
        this.policy = policy;
    }

    /**
     * The number the characters read as; empty when one of them has no digit. The longest
     * field read this way is the account number, eleven characters, which a {@code long} holds.
     */
    OptionalLong read(String characters) {
        long value = 0;
        for (int i = 0; i < characters.length(); i++) {
            int digit = RecordCodec.digitHalf(characters.charAt(i));
            if (digit > 9) {
                endedTheRequest |= policy.failsOnNonDigit();
                return OptionalLong.empty();
            }
            value = value * 10 + digit;
        }
        return OptionalLong.of(value);
    }

    /** True for zeros, and also for blanks and for a number that never came back, which read as zero. */
    boolean isZero(String characters) {
        OptionalLong read = read(characters);
        return read.isPresent() && read.getAsLong() == 0;
    }

    /** Ends the request abnormally for a number that cannot be shown. */
    void endTheRequest() {
        endedTheRequest = true;
    }

    boolean endedTheRequest() {
        return endedTheRequest;
    }
}
