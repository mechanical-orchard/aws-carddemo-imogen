package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the program makes of the forms a number can be typed in (CORPT00C PROCESS-ENTER-KEY,
 * the six COMPUTE ... FUNCTION NUMVAL-C statements): once all six date fields of a custom
 * report are filled, each is turned into a number and put back as two or four digits with
 * leading zeros. Signs, a currency sign, a decimal point and spaces are part of a number for
 * that function; the sign and the fraction are lost in the field.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cDateFormsScreenTest extends Corpt00cConversation {

    /**
     * One digit where two are expected becomes two: 1, 5, 2 and 9 come back as 01, 05, 02 and
     * 09 under the prompt, and the confirmed deck runs from 2024-01-05 to 2024-02-09.
     */
    @TestTemplate
    void oneDigitMonthsAndDaysGetALeadingZero(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("1", "5", "2024").end("2", "9", "2024"));
        assertForm(screen, BLANK.custom("X").start("01", "05", "2024").end("02", "09", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-01-05", "2024-02-09"));
    }

    /**
     * A year of fewer than four digits gets leading zeros and is then that year: 24 becomes
     * 0024, 999 becomes 0999 and 5 becomes 0005, each accepted.
     */
    @TestTemplate
    void aYearOfFewerThanFourDigitsGetsLeadingZeros(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.start("01", "15", "24"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0024"), CONFIRM_CUSTOM);

        enter(screen, BLANK.start("", "", "999"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0999"), CONFIRM_CUSTOM);

        enter(screen, BLANK.start("", "", "5"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0005"), CONFIRM_CUSTOM);

        enter(screen, BLANK.end("", "", "24"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0005").end("01", "31", "0024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /** Leading zeros that were typed stay: 01, 05 and 0024 come back as they are. */
    @TestTemplate
    void leadingZerosTypedStay(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("01", "05", "0024").end("02", "09", "0024");

        enter(screen, typed);

        assertForm(screen, typed, CONFIRM_CUSTOM);
    }

    /**
     * A sign before or behind the digits is dropped: a start of -1/+5/2024 and an end month of
     * 1- come back as 01, 05 and 01 under the prompt, a negative month is not refused, and the
     * confirmed deck runs from 2024-01-05 to 2024-01-31.
     */
    @TestTemplate
    void aSignInAMonthOrDayIsDropped(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("-1", "+5", "2024").end("1-", "31", "2024"));
        assertForm(screen, BLANK.custom("X").start("01", "05", "2024").end("01", "31", "2024"), CONFIRM_CUSTOM);

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-01-05", "2024-01-31"));
    }

    /** Every place a sign can stand in a month or a day: +1, -1, 1+ and 1- are each 01. */
    @TestTemplate
    void aSignBeforeOrBehindOneDigitGivesThatDigit(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, CUSTOM_JANUARY);
        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);

        for (String month : List.of("+1", "-1", "1+", "1-")) {
            enter(screen, BLANK.start(month, month, "").end(month, month, ""));
            assertForm(screen, BLANK.custom("X").start("01", "01", "2024").end("01", "01", "2024"), CONFIRM_CUSTOM);
        }
        assertQueueHoldsNothing();
    }

    /**
     * A sign in a year is dropped as well: +024, -024 and 024- are each 0024; CR and DB behind
     * the digits, the marks of a credit and a debit, leave 0020.
     */
    @TestTemplate
    void aSignInAYearIsDropped(ScreenTestContext screen) {
        openForm(screen);

        for (String year : List.of("+024", "-024", "024-")) {
            enter(screen, CUSTOM_JANUARY.start("01", "15", year));
            assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0024"), CONFIRM_CUSTOM);
        }
        for (String year : List.of("20CR", "20DB")) {
            enter(screen, CUSTOM_JANUARY.start("01", "15", year));
            assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0020"), CONFIRM_CUSTOM);
        }
        assertQueueHoldsNothing();
    }

    /** A currency sign before the digits is accepted: $1 is month 01, $5 day 05, $202 the year 0202. */
    @TestTemplate
    void aCurrencySignBeforeTheDigitsIsAccepted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.start("$1", "15", "2024"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "2024"), CONFIRM_CUSTOM);

        enter(screen, BLANK.start("", "$5", "$202"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "05", "0202"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * A decimal point is accepted and the fraction is cut off: a start month of .5 becomes 00
     * and has no message of its own, the answer is 'Start Date - Not a valid date...'; 1. is
     * month 01 and leads to the prompt.
     */
    @TestTemplate
    void aFractionInAMonthIsCutOff(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.start(".5", "15", "2024"));
        assertForm(screen, CUSTOM_JANUARY.start("00", "15", "2024"), START_DATE_INVALID);

        enter(screen, BLANK.start("1.", "", ""));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * In a year the fraction is cut off and a comma among the digits groups them: 1.5 is the
     * year 0001 and 2,02 the year 0202.
     */
    @TestTemplate
    void aFractionOrACommaInAYear(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.start("01", "15", "1.5"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0001"), CONFIRM_CUSTOM);

        enter(screen, BLANK.start("", "", "2,02"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "15", "0202"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * The converted form is what comes back and what is converted again: a custom request typed
     * as 1/5/24 to 2/9/24 with a Q is refused twice with 01/05/0024 and 02/09/0024 on the
     * screen, and Y then writes the deck for 0024-01-05 to 0024-02-09, the year as typed.
     */
    @TestTemplate
    void theConvertedDatesComeBackAndGoIntoTheDeck(ScreenTestContext screen) {
        openForm(screen);
        Form converted = BLANK.custom("X").start("01", "05", "0024").end("02", "09", "0024").confirm("Q");

        enter(screen, BLANK.custom("X").start("1", "5", "24").end("2", "9", "24").confirm("Q"));
        assertForm(screen, converted, notAValidConfirmation("Q"));

        screen.pressEnter();
        assertForm(screen, converted, notAValidConfirmation("Q"));
        assertQueueHoldsNothing();

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0024-01-05", "0024-02-09"));
    }

    /**
     * Spaces before or behind digits are part of the number: a month typed as a space and 1, a
     * day as 5 and a space and a year as 24 between two spaces come back as 01, 05 and 0024
     * under the prompt.
     */
    @TestTemplate
    void spacesBesideTheDigitsArePartOfTheNumber(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start(" 1", "5 ", " 24 ").end("02", "09", "2024"));

        assertForm(screen, BLANK.custom("X").start("01", "05", "0024").end("02", "09", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * A value shorter than its field is shown as typed until the six fields are converted: a
     * month typed as 1 comes back as 1 while the day is refused as empty and while the year is,
     * and as 01 once all six are filled.
     */
    @TestTemplate
    void aShortValueIsShownAsTypedUntilAllSixFieldsAreFilled(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("1", "", "").end("2", "9", "24"));
        assertForm(screen, BLANK.custom("X").start("1", "", "").end("2", "9", "24"), START_DAY_EMPTY);

        enter(screen, BLANK.start("", "5", ""));
        assertForm(screen, BLANK.custom("X").start("1", "5", "").end("2", "9", "24"), START_YEAR_EMPTY);

        enter(screen, BLANK.start("", "", "24"));
        assertForm(screen, BLANK.custom("X").start("01", "05", "0024").end("02", "09", "0024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * A leading space is kept as long as the field is shown unconverted: a month typed as a
     * space and 1 is still that while the year is refused as empty.
     */
    @TestTemplate
    void aLeadingSpaceStaysUntilTheFieldIsConverted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start(" 1", "5", ""));

        screen.assertScreenId("CORPT00C");
        shows(screen, "ERRMSG", START_YEAR_EMPTY);
        shows(screen, "SDTMM", "1");
        shows(screen, "SDTDD", "5");
        shows(screen, "SDTYYYY", "");
        assertQueueHoldsNothing();
    }
}
