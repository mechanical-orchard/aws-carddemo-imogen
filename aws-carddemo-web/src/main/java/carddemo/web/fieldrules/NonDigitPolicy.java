package carddemo.web.fieldrules;

import carddemo.web.records.RecordCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * What a character that is not a digit does where a screen compares a typed number with zero, or
 * with a range, before it has checked that it holds only digits. The original's source does not
 * decide this; the options it is compiled with do. So the application is started for one way or
 * the other with {@code carddemo.numeric.invalid-digit}.
 *
 * <p>By default the characters are compared as they are: the number is not zero and in no
 * range, and the screen goes on to its check for digits. With {@code program-check} the number
 * is compared as a decimal, and a point, a comma, a dollar sign, a plus sign or an asterisk in
 * it ends the request abnormally (the characters whose {@link RecordCodec#digitHalf} is above
 * 9). Letters, a hyphen and a space count as digits there and end nothing either way.
 */
@Component
public class NonDigitPolicy {

    private static final String FAIL_ON_NON_DIGIT = "program-check";

    private final boolean failsOnNonDigit;

    public NonDigitPolicy(@Value("${carddemo.numeric.invalid-digit:}") String option) {
        this.failsOnNonDigit = FAIL_ON_NON_DIGIT.equals(option);
    }

    /** True when the application was started so that a character that is not a digit can end a request abnormally. */
    public boolean failsOnNonDigit() {
        return failsOnNonDigit;
    }

    /**
     * True when comparing these characters as a number ends the request abnormally: the
     * application was started for it, and one of the characters has a digit half above 9.
     */
    public boolean endsTheRequest(String characters) {
        return failsOnNonDigit && characters.chars().anyMatch(c -> RecordCodec.digitHalf((char) c) > 9);
    }
}
