package carddemo.web.accountupdate;

import carddemo.web.screen.Field;
import carddemo.web.screen.Message;

/**
 * The rules one typed value has to pass, each a function of the value alone. A rule returns its
 * verdict and, when it rejects the value, the message that names the field. The wording of the
 * messages, uneven as it is, is the original's.
 */
final class FieldChecks {

    /**
     * What a rule found in a value.
     *
     * @param verdict the verdict on the value
     * @param message the error message when the value was rejected, otherwise null
     */
    record Finding(Verdict verdict, Message message) {

        static final Finding VALID = new Finding(Verdict.VALID, null);

        private static Finding missing(String... messageParts) {
            return new Finding(Verdict.MISSING, MessageText.of(messageParts));
        }

        private static Finding invalid(String... messageParts) {
            return new Finding(Verdict.INVALID, MessageText.of(messageParts));
        }

        boolean isValid() {
            return verdict == Verdict.VALID;
        }
    }

    private FieldChecks() {}

    /**
     * An account number: eleven digits that are not all zero. A missing number has no message
     * here; the screen has its own for it.
     */
    static Finding accountNumber(String value) {
        if (Field.isBlank(value)) {
            return new Finding(Verdict.MISSING, null);
        }
        if (!Field.isNumeric(value) || isAllZeros(value)) {
            return Finding.invalid("Account Number if supplied must be a 11 digit", " Non-Zero Number");
        }
        return Finding.VALID;
    }

    /** Something must have been typed. */
    static Finding required(String name, String value) {
        return Field.isBlank(value) ? Finding.missing(MessageText.fieldName(name), " must be supplied.")
                : Finding.VALID;
    }

    /** An upper-case Y or N. A blank or a zero counts as nothing typed. */
    static Finding yesOrNo(String name, String value) {
        if (Field.isBlank(value) || value.equals("0")) {
            return Finding.missing(MessageText.fieldName(name), " must be supplied.");
        }
        if (!value.equals("Y") && !value.equals("N")) {
            return Finding.invalid(MessageText.fieldName(name), " must be Y or N.");
        }
        return Finding.VALID;
    }

    /** Letters and spaces, and something must have been typed. */
    static Finding lettersRequired(String name, String value) {
        return Field.isBlank(value) ? required(name, value) : lettersOptional(name, value);
    }

    /** Nothing, or letters and spaces. */
    static Finding lettersOptional(String name, String value) {
        if (Field.isBlank(value) || isLettersAndSpaces(value)) {
            return Finding.VALID;
        }
        return Finding.invalid(MessageText.fieldName(name), " can have alphabets only.");
    }

    /** A digit in every position, and not all of them zero. */
    static Finding digitsNotZero(String name, String value) {
        if (Field.isBlank(value)) {
            return required(name, value);
        }
        if (!Field.isNumeric(value)) {
            return Finding.invalid(MessageText.fieldName(name), " must be all numeric.");
        }
        if (isAllZeros(value)) {
            return Finding.invalid(MessageText.fieldName(name), " must not be zero.");
        }
        return Finding.VALID;
    }

    /** An amount must be typed and must read as a number ({@link NumericText#amount}). */
    static Finding amount(String name, String value) {
        if (Field.isBlank(value)) {
            return required(name, value);
        }
        if (NumericText.amount(value).isEmpty()) {
            return Finding.invalid(MessageText.fieldName(name), " is not valid");
        }
        return Finding.VALID;
    }

    /** A credit score: three digits, from 300 to 850. */
    static Finding creditScore(String value) {
        Finding digits = digitsNotZero("FICO Score", value);
        if (!digits.isValid()) {
            return digits;
        }
        int score = Integer.parseInt(value);
        if (score < 300 || score > 850) {
            return Finding.invalid(MessageText.fieldName("FICO Score"), ": should be between 300 and 850");
        }
        return Finding.VALID;
    }

    /** A state: two letters that are the code of a state or territory of the United States, in upper case. */
    static Finding stateCode(String value) {
        Finding letters = lettersRequired("State", value);
        if (letters.isValid() && !UsCodes.isStateCode(value)) {
            return Finding.invalid(MessageText.fieldName("State"), ": is not a valid state code");
        }
        return letters;
    }

    /** The first three digits of a social security number, once they are digits: not 666 and not 900 to 999. */
    static Finding socialSecurityAreaNumber(String name, String threeDigits) {
        int number = Integer.parseInt(threeDigits);
        if (number == 666 || number >= 900) {
            return Finding.invalid(MessageText.fieldName(name), ": should not be 000, 666, or between 900 and 999");
        }
        return Finding.VALID;
    }

    /** The area code of a phone number: three digits, not zero, and a general purpose code of North America. */
    static Finding areaCode(String phoneName, String value) {
        Finding digits = phonePart(phoneName, "Area code", "A 3 digit number", value);
        if (digits.isValid() && !UsCodes.isGeneralPurposeAreaCode(value)) {
            return Finding.invalid(MessageText.fieldName(phoneName),
                    ": Not valid North America general purpose area code");
        }
        return digits;
    }

    /** The three digits after the area code: typed, digits, and not zero. */
    static Finding phonePrefix(String phoneName, String value) {
        return phonePart(phoneName, "Prefix code", "A 3 digit number", value);
    }

    /** The last four digits of a phone number: typed, digits, and not zero. */
    static Finding phoneLineNumber(String phoneName, String value) {
        return phonePart(phoneName, "Line number code", "A 4 digit number", value);
    }

    private static Finding phonePart(String phoneName, String part, String shape, String value) {
        if (Field.isBlank(value)) {
            return Finding.missing(MessageText.fieldName(phoneName), ": ", part, " must be supplied.");
        }
        if (!Field.isNumeric(value)) {
            return Finding.invalid(MessageText.fieldName(phoneName), ": ", part, " must be ", shape, ".");
        }
        if (isAllZeros(value)) {
            return Finding.invalid(MessageText.fieldName(phoneName), ": ", part, " cannot be zero");
        }
        return Finding.VALID;
    }

    /** Only the 52 unaccented letters and the space count. */
    private static boolean isLettersAndSpaces(String text) {
        return text.chars().allMatch(c -> c == ' ' || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'));
    }

    private static boolean isAllZeros(String text) {
        return text.chars().allMatch(c -> c == '0');
    }
}
