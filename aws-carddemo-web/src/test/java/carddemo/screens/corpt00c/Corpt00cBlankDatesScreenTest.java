package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The six "can NOT be empty" checks of a custom report (CORPT00C PROCESS-ENTER-KEY, the inner
 * EVALUATE): each date field blank in any form gets its own message, the first blank field in
 * the order start month, start day, start year, end month, end day, end year answers, and a
 * blank field is reported before any wrong value. On these answers every field comes back as
 * it was received: nothing has been converted yet.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cBlankDatesScreenTest extends Corpt00cConversation {

    /** A custom report whose six date fields are all filled, month and day of the start with one digit each. */
    private static final Form FILLED = BLANK.custom("X").start("1", "5", "2024").end("01", "31", "2024");

    /**
     * Asserts that one date field of an otherwise filled custom report is refused with its
     * message in every blank form: untouched, a single typed space, as many spaces as the field
     * is long, a value overtyped with spaces, and a value typed and erased. Each time the other
     * fields come back as typed, the one-digit month and day without a leading zero, and
     * nothing is written.
     *
     * @param field the date field left blank
     * @param value a value the field would accept
     * @param message the whole message for that field
     */
    private static void assertRefusedInEveryBlankForm(ScreenTestContext screen, String field, String value,
            String message) {
        Form shown = FILLED.with(field, "");
        openForm(screen);

        enter(screen, shown);
        assertForm(screen, shown, message);

        screen.fillIn(field, " ");
        screen.pressEnter();
        assertForm(screen, shown, message);

        screen.fillIn(field, " ".repeat(value.length()));
        screen.pressEnter();
        assertForm(screen, shown, message);

        screen.fillIn(field, value);
        screen.clearField(field);
        screen.pressEnter();
        assertForm(screen, shown, message);

        screen.fillIn(field, value);
        Keys.eraseEof(screen, field);
        screen.pressEnter();
        assertForm(screen, shown, message);
        assertQueueHoldsNothing();
    }

    /** The start month blank in any form: 'Start Date - Month can NOT be empty...'. */
    @TestTemplate
    void aBlankStartMonthIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "SDTMM", "01", START_MONTH_EMPTY);
    }

    /**
     * The start day blank in any form: 'Start Date - Day can NOT be empty...'; the month typed
     * as 1 is shown as 1, not as 01.
     */
    @TestTemplate
    void aBlankStartDayIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "SDTDD", "15", START_DAY_EMPTY);
    }

    /** The start year blank in any form: 'Start Date - Year can NOT be empty...'. */
    @TestTemplate
    void aBlankStartYearIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "SDTYYYY", "2024", START_YEAR_EMPTY);
    }

    /** The end month blank in any form: 'End Date - Month can NOT be empty...'. */
    @TestTemplate
    void aBlankEndMonthIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "EDTMM", "01", END_MONTH_EMPTY);
    }

    /** The end day blank in any form: 'End Date - Day can NOT be empty...'. */
    @TestTemplate
    void aBlankEndDayIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "EDTDD", "31", END_DAY_EMPTY);
    }

    /** The end year blank in any form: 'End Date - Year can NOT be empty...'. */
    @TestTemplate
    void aBlankEndYearIsRefused(ScreenTestContext screen) {
        assertRefusedInEveryBlankForm(screen, "EDTYYYY", "2024", END_YEAR_EMPTY);
    }

    /**
     * A year field holding fewer spaces than it is long is blank all the same: two spaces typed
     * into the start year, and two into the end year, get the messages for an empty year.
     */
    @TestTemplate
    void aYearOfTwoSpacesIsBlank(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, FILLED.start("1", "5", "  "));
        assertForm(screen, FILLED.start("1", "5", ""), START_YEAR_EMPTY);

        enter(screen, BLANK.start("", "", "2024").end("", "", "  "));
        assertForm(screen, FILLED.end("01", "31", ""), END_YEAR_EMPTY);
        assertQueueHoldsNothing();
    }

    /** All six date fields blank: the start month is the one reported. */
    @TestTemplate
    void withAllSixDateFieldsBlankTheStartMonthIsReported(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X"));

        assertForm(screen, BLANK.custom("X"), START_MONTH_EMPTY);
        assertQueueHoldsNothing();
    }

    /**
     * The first blank field answers: with only the start month filled the start day; with the
     * start date filled and the end date blank the end month; with the start day and the end
     * day both blank the start day.
     */
    @TestTemplate
    void theFirstBlankDateFieldIsTheOneReported(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("01", "", ""));
        assertForm(screen, BLANK.custom("X").start("01", "", ""), START_DAY_EMPTY);

        enter(screen, BLANK.start("", "15", "2024"));
        assertForm(screen, BLANK.custom("X").start("01", "15", "2024"), END_MONTH_EMPTY);

        Form twoDaysBlank = BLANK.custom("X").start("01", "", "2024").end("01", "", "2024");
        enterAnew(screen, twoDaysBlank);
        assertForm(screen, twoDaysBlank, START_DAY_EMPTY);
        assertQueueHoldsNothing();
    }

    /**
     * A blank field is reported before any wrong value: a start date of 13/45/2024 with the end
     * month blank gets 'End Date - Month can NOT be empty...', the 13 and the 45 shown as typed.
     */
    @TestTemplate
    void aBlankEndMonthIsReportedBeforeAWrongStartDate(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("13", "45", "2024").end("", "31", "2024");

        enter(screen, typed);

        assertForm(screen, typed, END_MONTH_EMPTY);
        assertQueueHoldsNothing();
    }

    /**
     * With five wrong values and the end year blank the answer is 'End Date - Year can NOT be
     * empty...', and the five values are shown as typed: no value is checked or converted until
     * all six fields are filled.
     */
    @TestTemplate
    void aBlankEndYearIsReportedBeforeFiveWrongValues(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("13", "45", "2024").end("99", "99", "");

        enter(screen, typed);

        assertForm(screen, typed, END_YEAR_EMPTY);
        assertQueueHoldsNothing();
    }

    /**
     * A date field refused as empty and then filled lets the request go on: after 'Start Date -
     * Month can NOT be empty...' a month typed into the field leads to the prompt.
     */
    @TestTemplate
    void aFieldRefusedAsEmptyAndThenFilledIsAccepted(ScreenTestContext screen) {
        openForm(screen);
        Form typed = CUSTOM_JANUARY.start("", "01", "2024");
        enter(screen, typed);
        assertForm(screen, typed, START_MONTH_EMPTY);

        enter(screen, BLANK.start("01", "", ""));

        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }
}
