package carddemo.web.cardupdate;

import carddemo.web.fieldrules.NonDigitPolicy;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;

/**
 * The checks on the six typed fields, for one key press. Each says what it found in a field
 * and, when the field is not accepted, the message for it.
 *
 * <p>Three of the checks compare a number with zero, or ask whether it lies in a range, before
 * anything has made sure that it holds only digits. What a character that is not a digit does
 * there is not in the original's source: it depends on how the program was compiled, and the
 * application is started for one way or the other ({@link NonDigitPolicy}). Started one way,
 * such a character ends the request abnormally; the checks remember that it happened ({@link
 * #endedTheRequest}), and the screen then shows nothing but the report of the abnormal
 * end. See docs/programs/COCRDUPC/README.md.
 */
final class CardChecks {

    private static final Message ACCOUNT_NUMBER_NOT_PROVIDED = Message.error("Account number not provided");
    private static final Message ACCOUNT_NUMBER_NOT_ELEVEN_DIGITS =
            Message.error("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER");
    private static final Message CARD_NUMBER_NOT_PROVIDED = Message.error("Card number not provided");
    private static final Message CARD_NUMBER_NOT_SIXTEEN_DIGITS =
            Message.error("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER");
    private static final Message NAME_NOT_PROVIDED = Message.error("Card name not provided");
    private static final Message NAME_NOT_LETTERS_AND_SPACES =
            Message.error("Card name can only contain alphabets and spaces");
    private static final Message STATUS_NOT_YES_OR_NO = Message.error("Card Active Status must be Y or N");
    private static final Message EXPIRY_MONTH_NOT_VALID = Message.error("Card expiry month must be between 1 and 12");
    private static final Message EXPIRY_YEAR_NOT_VALID = Message.error("Invalid card expiry year");

    /**
     * What a check found in a field.
     *
     * @param message the message for a field that is not accepted; null for one that is
     */
    record Finding(Verdict verdict, Message message) {

        private static final Finding VALID = new Finding(Verdict.VALID, null);

        private static Finding missing(Message message) {
            return new Finding(Verdict.MISSING, message);
        }

        private static Finding invalid(Message message) {
            return new Finding(Verdict.INVALID, message);
        }

        boolean isValid() {
            return verdict == Verdict.VALID;
        }
    }

    private final NonDigitPolicy nonDigitPolicy;
    private boolean endedTheRequest;

    CardChecks(NonDigitPolicy nonDigitPolicy) {
        this.nonDigitPolicy = nonDigitPolicy;
    }

    /**
     * Nothing, spaces or zero is an account number not supplied; anything else must be eleven
     * digits. A number typed short arrives with spaces after it and is rejected: nothing is
     * filled in or moved to the right.
     */
    Finding accountNumber(String number) {
        if (Field.isBlank(number) || isZero(number)) {
            return Finding.missing(ACCOUNT_NUMBER_NOT_PROVIDED);
        }
        return Field.isNumeric(number) ? Finding.VALID : Finding.invalid(ACCOUNT_NUMBER_NOT_ELEVEN_DIGITS);
    }

    /** The same rule as for the account number, for sixteen digits. */
    Finding cardNumber(String number) {
        if (Field.isBlank(number) || isZero(number)) {
            return Finding.missing(CARD_NUMBER_NOT_PROVIDED);
        }
        return Field.isNumeric(number) ? Finding.VALID : Finding.invalid(CARD_NUMBER_NOT_SIXTEEN_DIGITS);
    }

    /** Nothing, spaces or fifty zeros is a name not supplied; anything else may hold only letters A to Z and spaces. */
    Finding name(String name) {
        if (Field.isBlank(name) || isAllZeros(name)) {
            return Finding.missing(NAME_NOT_PROVIDED);
        }
        boolean lettersAndSpaces = name.chars()
                .allMatch(c -> c == ' ' || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'));
        return lettersAndSpaces ? Finding.VALID : Finding.invalid(NAME_NOT_LETTERS_AND_SPACES);
    }

    /** Nothing, a space or a zero is a status not supplied; anything else must be Y or N in upper case. */
    Finding status(String status) {
        if (Field.isBlank(status) || isAllZeros(status)) {
            return Finding.missing(STATUS_NOT_YES_OR_NO);
        }
        return status.equals("Y") || status.equals("N") ? Finding.VALID : Finding.invalid(STATUS_NOT_YES_OR_NO);
    }

    /** Nothing, spaces or zeros is a month not supplied; anything else must be 1 to 12. */
    Finding expiryMonth(String month) {
        if (Field.isBlank(month) || isAllZeros(month)) {
            return Finding.missing(EXPIRY_MONTH_NOT_VALID);
        }
        return isBetween(month, 1, 12) ? Finding.VALID : Finding.invalid(EXPIRY_MONTH_NOT_VALID);
    }

    /** Nothing, spaces or zeros is a year not supplied; anything else must be 1950 to 2099. */
    Finding expiryYear(String year) {
        if (Field.isBlank(year) || isAllZeros(year)) {
            return Finding.missing(EXPIRY_YEAR_NOT_VALID);
        }
        return isBetween(year, 1950, 2099) ? Finding.VALID : Finding.invalid(EXPIRY_YEAR_NOT_VALID);
    }

    /**
     * True when an account or card number is zero. All zeros is zero, and so is a run of zeros
     * typed short: it arrives with spaces after it, and those spaces count as zeros. Anything
     * else is not zero, including zeros that follow a leading space.
     *
     * <p>Where a character that is not a digit ends the request ({@link NonDigitPolicy}), a number
     * holding one is not zero either, and {@link #endedTheRequest} is true from then on.
     */
    boolean isZero(String number) {
        if (nonDigitPolicy.endsTheRequest(number)) {
            endedTheRequest = true;
            return false;
        }
        int end = number.length();
        while (end > 0 && number.charAt(end - 1) == ' ') {
            end--;
        }
        return number.chars().limit(end).allMatch(c -> c == '0');
    }

    /**
     * True when a month or a year is a number in the range. Characters that are no number are
     * in no range, and may end the request as in {@link #isZero}.
     */
    private boolean isBetween(String characters, int lowest, int highest) {
        if (nonDigitPolicy.endsTheRequest(characters)) {
            endedTheRequest = true;
            return false;
        }
        if (!Field.isNumeric(characters)) {
            return false;
        }
        int number = Integer.parseInt(characters);
        return number >= lowest && number <= highest;
    }

    private static boolean isAllZeros(String text) {
        return text.chars().allMatch(c -> c == '0');
    }

    /**
     * True once a number that held a character that is not a digit was compared, in an application
     * started so that this ends the request abnormally. Whatever the checks found after that
     * is never shown: the screen shows the report of the abnormal end alone.
     */
    boolean endedTheRequest() {
        return endedTheRequest;
    }
}
