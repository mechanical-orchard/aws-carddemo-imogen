package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page from answer to answer (CORPT00C SEND-TRNRPT-SCREEN, INITIALIZE-ALL-FIELDS
 * and map CORPT0A): protection never changes and nothing is hidden, the header is built anew
 * on every send, each answer shows its own message or none, what is typed comes back as typed
 * or is cleared as a whole, and no answer signs anyone on or off.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cPageScreenTest extends Corpt00cConversation {

    /**
     * Header and protection are the same in every state: on the arrival, the prompt, a refused
     * confirmation, a submission, an invalid key and a refused date the ten fields can be typed
     * into, the header and the message line cannot, and the header shows CR00, CORPT00C, the
     * two titles and the clock.
     */
    @TestTemplate
    void headerAndProtectionAreTheSameInEveryState(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        enter(screen, BLANK.confirm("Q"));
        assertForm(screen, BLANK.monthly("X").confirm("Q"), notAValidConfirmation("Q"));
        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, INVALID_KEY);
        enter(screen, BLANK.custom("X"));
        assertForm(screen, BLANK.custom("X"), START_MONTH_EMPTY);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * No answer locks a field: after the prompt the type and the dates can still be changed, and
     * the changed request is the one confirmed. A custom range typed under the monthly prompt
     * with MONTHLY blanked is submitted as the custom report.
     */
    @TestTemplate
    void afterThePromptEveryFieldCanStillBeChanged(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        screen.clearField("MONTHLY");
        enter(screen, CUSTOM_JANUARY.confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-01-31"));
    }

    /**
     * A submission clears the whole form: type, the six dates and the confirmation of a custom
     * report are blank under 'Custom report submitted for printing ...', and the form can be
     * used again at once.
     */
    @TestTemplate
    void aSubmissionClearsEveryFieldAndTheFormIsReadyAgain(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);

        enter(screen, BLANK.yearly("X").confirm("Y"));
        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(deck("2022-03-07", "2023-11-30"), YEARLY_DECK);
    }

    /**
     * The submitted message does not stay: Enter on the cleared form is a new request with no
     * type, answered with 'Select a report type to print report...' alone, and nothing more is
     * written.
     */
    @TestTemplate
    void afterASubmissionTheNextEnterIsJudgedAnew(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);

        screen.pressEnter();

        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * The message says which field a refusal is about, one message per answer: a blank start
     * day, a start day of 32, a date no calendar has and a blank confirmation each get their
     * own text and no other.
     */
    @TestTemplate
    void eachRefusalNamesItsField(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.start("01", "", "2024"));
        assertForm(screen, CUSTOM_JANUARY.start("01", "", "2024"), START_DAY_EMPTY);
        enter(screen, BLANK.start("", "32", ""));
        assertForm(screen, CUSTOM_JANUARY.start("01", "32", "2024"), START_DAY_INVALID);
        enter(screen, BLANK.start("02", "30", ""));
        assertForm(screen, CUSTOM_JANUARY.start("02", "30", "2024"), START_DATE_INVALID);
        enter(screen, BLANK.start("", "28", ""));
        assertForm(screen, CUSTOM_JANUARY.start("02", "28", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * What is typed comes back as typed: small letters in the three type fields, a one-digit
     * month, letters in the end year and a small q in the confirmation are shown again exactly
     * so under '"q" is not a valid value to confirm...'; nothing is put in upper case, filled
     * or moved.
     */
    @TestTemplate
    void whatIsTypedComesBackAsTyped(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.monthly("x").yearly("y").custom("z").start("7", "", "").end("", "", "ab").confirm("q");

        enter(screen, typed);

        assertForm(screen, typed, "\"q\" is not a valid value to confirm...");
        assertQueueHoldsNothing();
    }

    /**
     * A message is shown once: after an invalid key the dropped request shows no message; after
     * a prompt an invalid key shows only its own.
     */
    @TestTemplate
    void aMessageIsShownOnce(ScreenTestContext screen) {
        openForm(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, INVALID_KEY);

        enter(screen, BLANK.monthly("X").confirm("N"));
        assertForm(screen, BLANK, NO_MESSAGE);

        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK.monthly("X"), INVALID_KEY);
        assertQueueHoldsNothing();
    }

    /**
     * Every answer is the whole form: the texts of the map are on the screen on arrival, after
     * a refusal, after Clear and after a submission.
     */
    @TestTemplate
    void everyAnswerShowsTheWholeForm(ScreenTestContext screen) {
        openForm(screen);
        assertLiterals(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertLiterals(screen);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertLiterals(screen);

        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertLiterals(screen);
    }

    /**
     * No answer of the form signs anyone on or off: after a submission F3 leads to the main
     * menu, and option 09 opens the blank form again without a new sign-on.
     */
    @TestTemplate
    void theUserStaysSignedOnThroughASubmissionAndTheReturnToTheMenu(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        choose(screen, "09");

        assertFreshForm(screen);
        assertQueueHolds(MONTHLY_DECK);
    }
}
