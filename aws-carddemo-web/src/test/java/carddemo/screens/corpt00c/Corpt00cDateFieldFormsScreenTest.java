package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The forms of a number in each of the six date fields on its own (CORPT00C PROCESS-ENTER-KEY,
 * one COMPUTE ... FUNCTION NUMVAL-C for each field): a sign before or behind the digits, the
 * marks of a credit and a debit, a currency sign, a decimal point, a comma among the digits and
 * spaces around them. Every field is converted by a statement of its own, so each form is typed
 * into one field while the five others hold an ordinary date, and the whole answer is asserted:
 * the two or four digits that come back, the five other fields as they were, the message, and
 * that nothing is written. The forms that are confirmed go into the deck as those digits.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cDateFieldFormsScreenTest extends Corpt00cConversation {

    /** A custom report from 7 March 2022 to 30 November 2023, not yet confirmed. */
    private static final Form RANGE = BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023");

    /**
     * What a month or a day is typed as, and the two digits it becomes: a sign before or behind
     * the digit, a currency sign before it, a decimal point behind it, a space on either side,
     * and the digit alone.
     */
    private static final String[][] NINE = {
        {"+9", "09"}, {"-9", "09"}, {"9+", "09"}, {"9-", "09"}, {"$9", "09"}, {"9.", "09"}, {" 9", "09"}, {"9", "09"},
    };

    /** A month or a day of which only a fraction is typed: the fraction is cut off and 00 is left. */
    private static final String[] FRACTIONS = {".5", ".9"};

    /**
     * What a year is typed as, and the four digits it becomes: a sign before or behind the
     * digits, CR and DB behind them, a currency sign before them, alone and with a sign before
     * it or behind the digits, a decimal point with and without a fraction, a comma among the
     * digits, and spaces around them.
     */
    private static final String[][] YEARS = {
        {"+024", "0024"}, {"-024", "0024"}, {"024+", "0024"}, {"024-", "0024"}, {"24CR", "0024"}, {"24DB", "0024"},
        {"$202", "0202"}, {"-$20", "0020"}, {"$20-", "0020"}, {"202.", "0202"}, {"20.5", "0020"}, {"1.5", "0001"},
        {"2,02", "0202"}, {"1,99", "0199"}, {" 24 ", "0024"}, {"24", "0024"},
    };

    /**
     * Types each form into one field of the range, the five other fields as they are, and
     * asserts the prompt with the digits the form becomes in that field and nothing written.
     */
    private static void assertEachFormBecomesItsDigits(ScreenTestContext screen, String field, String[][] forms) {
        for (String[] form : forms) {
            enterAnew(screen, RANGE.with(field, form[0]));
            assertForm(screen, RANGE.with(field, form[1]), CONFIRM_CUSTOM);
        }
        assertQueueHoldsNothing();
    }

    /**
     * Types each fraction into a month or a day of the range and asserts that 00 comes back in
     * that field under the message of a date that is no date, the five other fields as they
     * were and nothing written.
     */
    private static void assertEachFractionLeavesZero(ScreenTestContext screen, String field, String message) {
        for (String fraction : FRACTIONS) {
            enterAnew(screen, RANGE.with(field, fraction));
            assertForm(screen, RANGE.with(field, "00"), message);
        }
        assertQueueHoldsNothing();
    }

    /**
     * The start month: +9, -9, 9+, 9-, $9, 9., a space and 9, and 9 alone each come back as 09
     * under the prompt, the other five fields unchanged; .5 and .9 come back as 00 under 'Start
     * Date - Not a valid date...'.
     */
    @TestTemplate
    void everyFormOfANumberInTheStartMonth(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "SDTMM", NINE);
        assertEachFractionLeavesZero(screen, "SDTMM", START_DATE_INVALID);
    }

    /**
     * The start day: the same forms come back as 09 under the prompt; .5 and .9 come back as 00
     * under 'Start Date - Not a valid date...'.
     */
    @TestTemplate
    void everyFormOfANumberInTheStartDay(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "SDTDD", NINE);
        assertEachFractionLeavesZero(screen, "SDTDD", START_DATE_INVALID);
    }

    /**
     * The end month: the same forms come back as 09 under the prompt; .5 and .9 come back as 00
     * under 'End Date - Not a valid date...'.
     */
    @TestTemplate
    void everyFormOfANumberInTheEndMonth(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "EDTMM", NINE);
        assertEachFractionLeavesZero(screen, "EDTMM", END_DATE_INVALID);
    }

    /**
     * The end day: the same forms come back as 09 under the prompt; .5 and .9 come back as 00
     * under 'End Date - Not a valid date...'.
     */
    @TestTemplate
    void everyFormOfANumberInTheEndDay(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "EDTDD", NINE);
        assertEachFractionLeavesZero(screen, "EDTDD", END_DATE_INVALID);
    }

    /**
     * The start year: +024, -024, 024+, 024-, 24CR and 24DB come back as 0024; $202 as 0202;
     * -$20 and $20- as 0020; 202. as 0202, 20.5 as 0020 and 1.5 as 0001; 2,02 as 0202 and 1,99
     * as 0199; 24 between two spaces and 24 alone as 0024. Each is accepted as that year: the
     * prompt, the other five fields unchanged.
     */
    @TestTemplate
    void everyFormOfANumberInTheStartYear(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "SDTYYYY", YEARS);
    }

    /** The end year: the same forms come back as the same four digits under the prompt. */
    @TestTemplate
    void everyFormOfANumberInTheEndYear(ScreenTestContext screen) {
        openForm(screen);

        assertEachFormBecomesItsDigits(screen, "EDTYYYY", YEARS);
    }

    /**
     * Signs and marks typed with a confirmed request go into the deck as digits: a start of
     * -1/5-/024- and an end of $2/9./2,02 with Y write the deck for 0024-01-05 to 0202-02-09;
     * then a start of +9/$7/$202 and an end of 9+/7./20CR with y write the deck for 0202-09-07
     * to 0020-09-07 behind it.
     */
    @TestTemplate
    void signedAndMarkedDatesAreWrittenAsTheirDigits(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("-1", "5-", "024-").end("$2", "9.", "2,02").confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0024-01-05", "0202-02-09"));

        enter(screen, BLANK.custom("X").start("+9", "$7", "$202").end("9+", "7.", "20CR").confirm("y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0024-01-05", "0202-02-09"), deck("0202-09-07", "0020-09-07"));
    }

    /**
     * A fraction alone is refused although the request is confirmed, in whichever field it
     * stands: 00 comes back in the field with 'Start Date - Not a valid date...' or 'End Date -
     * Not a valid date...', the Y stays, and nothing is written.
     */
    @TestTemplate
    void aFractionAloneIsRefusedInAConfirmedRequestAndWritesNothing(ScreenTestContext screen) {
        openForm(screen);
        Form confirmed = RANGE.confirm("Y");

        enterAnew(screen, confirmed.with("SDTMM", ".5"));
        assertForm(screen, confirmed.with("SDTMM", "00"), START_DATE_INVALID);
        enterAnew(screen, confirmed.with("SDTDD", ".5"));
        assertForm(screen, confirmed.with("SDTDD", "00"), START_DATE_INVALID);
        enterAnew(screen, confirmed.with("EDTMM", ".5"));
        assertForm(screen, confirmed.with("EDTMM", "00"), END_DATE_INVALID);
        enterAnew(screen, confirmed.with("EDTDD", ".5"));
        assertForm(screen, confirmed.with("EDTDD", "00"), END_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * A date field filled with its digits is shown as typed while another field is refused as
     * empty, and after an invalid key: a start month of 01 and an end year of 0024 come back as
     * 01 and 0024 under 'Start Date - Day can NOT be empty...' and under 'Invalid key pressed.
     * Please see below...'. A day of a zero and a space is not blank: the six fields are
     * converted and the day is 00, 'Start Date - Not a valid date...'.
     */
    @TestTemplate
    void aDateFieldFilledWithItsDigitsIsShownAsTypedUntilAllSixAreFilled(ScreenTestContext screen) {
        openForm(screen);
        Form dayMissing = BLANK.custom("X").start("01", "", "2024").end("02", "09", "0024");

        enter(screen, dayMissing);
        assertForm(screen, dayMissing, START_DAY_EMPTY);

        screen.pressFunctionKey("F5");
        assertForm(screen, dayMissing, INVALID_KEY);

        enter(screen, BLANK.start("", "0 ", ""));
        assertForm(screen, dayMissing.start("01", "00", "2024"), START_DATE_INVALID);
        assertQueueHoldsNothing();
    }
}
