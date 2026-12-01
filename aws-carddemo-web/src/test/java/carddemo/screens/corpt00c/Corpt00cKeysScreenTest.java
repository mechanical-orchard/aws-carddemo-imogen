package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the report form (CORPT00C MAIN-PARA, EVALUATE EIBAID): Enter judges the form, F3
 * leaves for the main menu without reading a field, and every other key, Clear and the PA
 * keys included, is answered with 'Invalid key pressed. Please see below...' on the form.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cKeysScreenTest extends Corpt00cConversation {

    /**
     * Enter with no report type chosen: 'Select a report type to print report...' on the form,
     * the ten fields still blank and open, nothing written.
     */
    @TestTemplate
    void enterWithNoReportTypeAsksForOne(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * With no type chosen neither the dates nor the confirmation are looked at: a start date, an
     * end month of 13 and a Y come back as typed under 'Select a report type to print
     * report...', and nothing is written.
     */
    @TestTemplate
    void enterWithNoTypeLooksAtNeitherTheDatesNorTheConfirmation(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.start("01", "15", "2024").end("13", "", "").confirm("Y");

        enter(screen, typed);

        assertForm(screen, typed, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * Enter takes the first type field that is filled and answers on the form: a monthly, a
     * yearly and a custom request each get their own prompt, and the form is never left.
     */
    @TestTemplate
    void enterAnswersEachTypeOnTheForm(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        enterAnew(screen, BLANK.yearly("X"));
        assertForm(screen, BLANK.yearly("X"), CONFIRM_YEARLY);

        enterAnew(screen, CUSTOM_JANUARY);
        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * F3 on the form as it arrived leads to the main menu as on a new arrival there: CM00,
     * COMEN01C, nothing in OPTION and no message. The user is still signed on: option 09 opens
     * the blank form again.
     */
    @TestTemplate
    void f3OnTheBlankFormLeadsToTheMainMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        choose(screen, "09");
        assertFreshForm(screen);
        assertQueueHoldsNothing();
    }

    /** F3 after a refusal leads to the main menu, and the refusal does not travel there. */
    @TestTemplate
    void f3AfterARefusalLeadsToTheMainMenuWithoutTheMessage(ScreenTestContext screen) {
        openForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 after a submission leads to the main menu without the green message, and the queue
     * still holds exactly the one deck.
     */
    @TestTemplate
    void f3AfterASubmissionLeadsToTheMainMenuAndTheDeckStays(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * F3 with a complete, confirmed form submits nothing: the key decides before any field is
     * read. The main menu is shown, nothing is written, and coming back shows the blank form.
     */
    @TestTemplate
    void f3WithACompleteConfirmedFormSubmitsNothing(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.monthly("X").confirm("Y"));

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertQueueHoldsNothing();
        choose(screen, "09");
        assertFreshForm(screen);
    }

    /** F3 with a start month Enter would refuse still leaves for the main menu with no message. */
    @TestTemplate
    void f3WithAMonthEnterWouldRefuseStillLeaves(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.custom("X").start("13", "", ""));

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertQueueHoldsNothing();
    }

    /** F5 on the form as it arrived: the invalid-key message on the blank form. */
    @TestTemplate
    void f5OnTheBlankFormIsAnInvalidKey(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, INVALID_KEY);
        assertQueueHoldsNothing();
    }

    /**
     * Only Enter submits. A complete, confirmed form sent with F4 gets the invalid-key message,
     * keeps X and Y in their fields and writes nothing; Enter with nothing touched then submits
     * what the screen still holds.
     */
    @TestTemplate
    void aConfirmedFormSentWithAnotherKeySubmitsNothingUntilEnter(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.monthly("X").confirm("Y"));

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK.monthly("X").confirm("Y"), INVALID_KEY);
        assertQueueHoldsNothing();

        screen.pressEnter();
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * An invalid key judges nothing: a custom request with a one-digit month, a day of 45,
     * letters in the year and a Q in the confirmation comes back exactly as typed, with no date
     * message, no leading zero and no confirmation message.
     */
    @TestTemplate
    void anInvalidKeyShowsEveryFieldAsReceivedAndUnconverted(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("1", "45", "AB").confirm("Q");
        type(screen, typed);

        screen.pressFunctionKey("F12");

        assertForm(screen, typed, INVALID_KEY);
        assertQueueHoldsNothing();
    }

    /** F15 is not F3 here: the invalid-key message on the form, no menu. */
    @TestTemplate
    void f15IsNotF3(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F15");

        assertForm(screen, BLANK, INVALID_KEY);
    }

    /**
     * F1, F2 and F4 to F12 are each an invalid key: the form again with 'Invalid key pressed.
     * Please see below...', the type typed still in its field, nothing judged and nothing
     * written.
     */
    @TestTemplate
    void f1F2AndF4ToF12AreInvalidKeys(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("YEARLY", "X");

        for (int key = 1; key <= 12; key++) {
            if (key == 3) {
                continue;
            }
            screen.pressFunctionKey("F" + key);
            assertForm(screen, BLANK.yearly("X"), INVALID_KEY);
        }
        assertQueueHoldsNothing();
    }

    /** F13 to F24 are each an invalid key as well: F24 does not exit and nothing is written. */
    @TestTemplate
    void f13ToF24AreInvalidKeys(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("YEARLY", "X");

        for (int key = 13; key <= 24; key++) {
            screen.pressFunctionKey("F" + key);
            assertForm(screen, BLANK.yearly("X"), INVALID_KEY);
        }
        assertQueueHoldsNothing();
    }

    /**
     * Clear with a confirmed monthly request typed: no field is sent, so the form comes back
     * complete with the invalid-key message and all ten fields blank; what was typed is gone
     * and nothing was written. Enter then finds no type.
     */
    @TestTemplate
    void clearIsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.monthly("X").start("03", "", "").confirm("Y"));

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertLiterals(screen);
        assertQueueHoldsNothing();

        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
    }

    /**
     * Clear after a prompt: the invalid-key message replaces the prompt and the type is gone,
     * so Y typed afterward confirms nothing.
     */
    @TestTemplate
    void clearAfterAPromptShowsNeitherTheTypeNorThePrompt(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK.confirm("Y"), SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * PA1 with a confirmed yearly request typed is answered as Clear is: the invalid-key message
     * and all ten fields blank, nothing written.
     */
    @TestTemplate
    void pa1IsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.yearly("X").confirm("Y"));

        Keys.pa1(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertQueueHoldsNothing();
    }

    /**
     * PA2 with a confirmed yearly request typed: the invalid-key message and all ten fields
     * blank, nothing written; the form can be used at once.
     */
    @TestTemplate
    void pa2IsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        type(screen, BLANK.yearly("X").confirm("Y"));

        Keys.pa2(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertQueueHoldsNothing();

        enter(screen, BLANK.yearly("X").confirm("Y"));
        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(YEARLY_DECK);
    }

    /**
     * Every answer that shows the form leaves the conversation on the form: after a refusal, an
     * invalid key, a prompt, a dropped request and a refusal again the screen is CORPT00C with
     * CR00, and nothing but F3 leaves it.
     */
    @TestTemplate
    void everyAnswerStaysOnTheFormUntilF3(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, INVALID_KEY);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        enter(screen, BLANK.confirm("N"));
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertQueueHoldsNothing();
    }
}
