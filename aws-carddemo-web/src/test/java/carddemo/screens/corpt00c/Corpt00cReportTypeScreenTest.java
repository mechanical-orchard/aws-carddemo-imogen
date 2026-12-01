package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the report is chosen (CORPT00C PROCESS-ENTER-KEY, the EVALUATE at its head): the first of
 * MONTHLY, YEARLY and CUSTOM that is not blank decides, whatever character it holds; a blank
 * field in any form chooses nothing; and neither the dates nor the confirmation are read
 * before the type they belong to is chosen.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cReportTypeScreenTest extends Corpt00cConversation {

    /**
     * Any character but a blank in MONTHLY chooses the monthly report: N, 1, x, ?, 0 and / each
     * get 'Please confirm to print the Monthly report...' with the character still in the field,
     * and nothing is written.
     */
    @TestTemplate
    void anyCharacterInMonthlyChoosesTheMonthlyReport(ScreenTestContext screen) {
        openForm(screen);

        for (String character : List.of("N", "1", "x", "?", "0", "/")) {
            enter(screen, BLANK.monthly(character));
            assertForm(screen, BLANK.monthly(character), CONFIRM_MONTHLY);
        }
        assertQueueHoldsNothing();
    }

    /**
     * Any character but a blank in YEARLY, with MONTHLY blank, chooses the yearly report: X, n
     * and 9 each get 'Please confirm to print the Yearly report...'.
     */
    @TestTemplate
    void anyCharacterInYearlyChoosesTheYearlyReport(ScreenTestContext screen) {
        openForm(screen);

        for (String character : List.of("X", "n", "9")) {
            enter(screen, BLANK.yearly(character));
            assertForm(screen, BLANK.yearly(character), CONFIRM_YEARLY);
        }
        assertQueueHoldsNothing();
    }

    /**
     * Any character but a blank in CUSTOM, with MONTHLY and YEARLY blank, chooses the report
     * for the typed range: with 01/01/2024 to 01/31/2024 an X and a y each get 'Please confirm
     * to print the Custom report...' with the dates as typed.
     */
    @TestTemplate
    void anyCharacterInCustomChoosesTheCustomReport(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY);
        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);

        enter(screen, BLANK.custom("y"));
        assertForm(screen, CUSTOM_JANUARY.custom("y"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /** MONTHLY and YEARLY both filled: the monthly report is the one asked about; YEARLY stays on the screen. */
    @TestTemplate
    void monthlyWinsOverYearly(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").yearly("X"));

        assertForm(screen, BLANK.monthly("X").yearly("X"), CONFIRM_MONTHLY);
    }

    /**
     * MONTHLY and CUSTOM filled with all six date fields blank: the monthly prompt, not 'Start
     * Date - Month can NOT be empty...'.
     */
    @TestTemplate
    void monthlyWinsOverCustomWithBlankDates(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").custom("X"));

        assertForm(screen, BLANK.monthly("X").custom("X"), CONFIRM_MONTHLY);
    }

    /** YEARLY and CUSTOM filled with a start month of 13: the yearly prompt, not a date message. */
    @TestTemplate
    void yearlyWinsOverCustomWithAWrongMonth(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.yearly("X").custom("X").start("13", "", "");

        enter(screen, typed);

        assertForm(screen, typed, CONFIRM_YEARLY);
    }

    /** All three type fields filled: the monthly prompt, the other two ignored and kept. */
    @TestTemplate
    void withAllThreeTypesFilledTheMonthlyReportIsAskedAbout(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.monthly("M").yearly("Y").custom("C");

        enter(screen, typed);

        assertForm(screen, typed, CONFIRM_MONTHLY);
    }

    /**
     * MONTHLY and YEARLY filled and confirmed: the monthly deck is written and nothing else,
     * and the answer names the monthly report.
     */
    @TestTemplate
    void monthlyAndYearlyConfirmedWriteTheMonthlyDeckOnly(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").yearly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * MONTHLY blank in any form is no choice: a typed space, an X overtyped with a space and an
     * X typed and erased each get 'Select a report type to print report...' with the field
     * blank, and nothing is written.
     */
    @TestTemplate
    void monthlyBlankInAnyFormIsNoChoice(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("MONTHLY", " ");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("MONTHLY", "X");
        screen.clearField("MONTHLY");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("MONTHLY", "X");
        Keys.eraseEof(screen, "MONTHLY");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * YEARLY blank in any form is no choice: a typed space, an X overtyped with a space and an X
     * typed and erased each get 'Select a report type to print report...'.
     */
    @TestTemplate
    void yearlyBlankInAnyFormIsNoChoice(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("YEARLY", " ");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("YEARLY", "X");
        screen.clearField("YEARLY");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("YEARLY", "X");
        Keys.eraseEof(screen, "YEARLY");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * With YEARLY overtyped with a space and CUSTOM filled the custom report is the one chosen:
     * with the dates blank the answer is 'Start Date - Month can NOT be empty...'.
     */
    @TestTemplate
    void aBlankedYearlyLetsCustomDecide(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("YEARLY", "X");
        screen.clearField("YEARLY");

        enter(screen, BLANK.custom("X"));

        assertForm(screen, BLANK.custom("X"), START_MONTH_EMPTY);
        assertQueueHoldsNothing();
    }

    /**
     * CUSTOM blank in any form is no choice: a typed space, an X overtyped with a space and an X
     * typed and erased each get 'Select a report type to print report...'.
     */
    @TestTemplate
    void customBlankInAnyFormIsNoChoice(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("CUSTOM", " ");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("CUSTOM", "X");
        screen.clearField("CUSTOM");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.fillIn("CUSTOM", "X");
        Keys.eraseEof(screen, "CUSTOM");
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * The dates alone choose nothing: a valid range and a Y with all three type fields blank
     * get 'Select a report type to print report...', the range and the Y kept, nothing written.
     */
    @TestTemplate
    void aValidRangeAndAConfirmationWithoutATypeChooseNothing(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.start("01", "01", "2024").end("01", "31", "2024").confirm("Y");

        enter(screen, typed);

        assertForm(screen, typed, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * The six date fields are not read for a monthly report: 99, AB, a one-digit year, a blank
     * end month, a one-digit day and ZZZZ come back as typed under the monthly prompt, with no
     * zero filled in and no date message; confirmed, the deck carries the dates of the clock.
     */
    @TestTemplate
    void theDateFieldsAreNotReadForAMonthlyReport(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.monthly("X").start("99", "AB", "1").end("", "5", "ZZZZ");

        enter(screen, typed);
        assertForm(screen, typed, CONFIRM_MONTHLY);
        assertQueueHoldsNothing();

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * The six date fields are not read for a yearly report either: the same values come back as
     * typed under the yearly prompt, and the confirmed deck runs from 1 January to 31 December
     * of the clock's year.
     */
    @TestTemplate
    void theDateFieldsAreNotReadForAYearlyReport(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.yearly("X").start("99", "AB", "1").end("", "5", "ZZZZ");

        enter(screen, typed);
        assertForm(screen, typed, CONFIRM_YEARLY);
        assertQueueHoldsNothing();

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(YEARLY_DECK);
    }

    /**
     * The confirmation is not read before a type is chosen: a Q with no type gets 'Select a
     * report type to print report...', not the message about Q, and stays in its field.
     */
    @TestTemplate
    void aConfirmationWithoutATypeIsNotJudged(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.confirm("Q"));

        assertForm(screen, BLANK.confirm("Q"), SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * The confirmation of a custom report is not read before the dates pass: with the start
     * month blank a Q gets 'Start Date - Month can NOT be empty...'; with 02/30/2024 a Y gets
     * 'Start Date - Not a valid date...' and writes nothing; with a start month of 13 an N gets
     * 'Start Date - Not a valid Month...' and the form is not cleared.
     */
    @TestTemplate
    void theConfirmationOfACustomReportIsNotReadBeforeTheDatesPass(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").confirm("Q"));
        assertForm(screen, BLANK.custom("X").confirm("Q"), START_MONTH_EMPTY);

        Form noSuchDay = BLANK.custom("X").start("02", "30", "2024").end("03", "01", "2024").confirm("Y");
        enterAnew(screen, noSuchDay);
        assertForm(screen, noSuchDay, START_DATE_INVALID);
        assertQueueHoldsNothing();

        Form noSuchMonth = BLANK.custom("X").start("13", "01", "2024").end("01", "31", "2024").confirm("N");
        enterAnew(screen, noSuchMonth);
        assertForm(screen, noSuchMonth, START_MONTH_INVALID);
        assertQueueHoldsNothing();
    }
}
