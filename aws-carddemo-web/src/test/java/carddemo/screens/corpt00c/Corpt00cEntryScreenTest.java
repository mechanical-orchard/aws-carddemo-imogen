package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the report form is entered (CORPT00C MAIN-PARA): started with nothing carried over it
 * hands over to sign-on before it looks at the key; from the main menu it arrives empty and is
 * not judged; and every arrival and every Enter starts from nothing but what the screen holds.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cEntryScreenTest extends Corpt00cConversation {

    /**
     * What a start with nothing carried over leads to once sign-on has answered the key: the
     * sign-on screen with that whole message, nothing of the form, nothing written; and the
     * form is reached only by signing on and taking option 9, where it arrives empty.
     */
    private static void assertSignOnAnswersAndTheFormIsReachedBySigningOn(ScreenTestContext screen, String message) {
        assertSignOnScreen(screen, message);
        assertNotOnScreen(screen, "Transaction Reports");
        assertQueueHoldsNothing();

        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        choose(screen, "09");
        assertFreshForm(screen);
        assertQueueHoldsNothing();
    }

    /**
     * The form started with nothing carried over shows no form: sign-on answers the Enter of the
     * task with 'Please enter User ID ...' on its own screen, CC00, nobody signed on, nothing
     * written. A sign-on from there leads to the menu, not to the form.
     */
    @StartAt("CR00")
    @TestTemplate
    void theFormStartedWithNothingCarriedOverLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen asking for the user id.
     */
    @StartAt(value = "CR00", key = "ENTER")
    @TestTemplate
    void theFormStartedWithEnterFromAClearScreenLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The form started with F3 does not go back to the main menu: the program transfers to
     * sign-on before it looks at the key, and sign-on answers F3 with its sign-off text on an
     * otherwise empty screen. No form, no menu, no sign-on screen; nothing written.
     */
    @StartAt(value = "CR00", key = "F3")
    @TestTemplate
    void theFormStartedWithF3EndsOnTheSignOffText(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
        assertQueueHoldsNothing();
    }

    /**
     * The form started with F5 is not answered by the form's own invalid-key arm: the screen is
     * that of sign-on, COSGN00C, with sign-on's 'Invalid key pressed. Please see below...'.
     */
    @StartAt(value = "CR00", key = "F5")
    @TestTemplate
    void theFormStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with F12: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CR00", key = "F12")
    @TestTemplate
    void theFormStartedWithF12ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with Clear: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CR00", key = "CLEAR")
    @TestTemplate
    void theFormStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with PA1: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CR00", key = "PA1")
    @TestTemplate
    void theFormStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with PA2: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CR00", key = "PA2")
    @TestTemplate
    void theFormStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * Option 09 of the main menu arrives on the form as the map defines it: CR00 and CORPT00C in
     * the header, the ten fields blank and open for typing, no message, every text of the map.
     * Nothing typed on the menu reaches the form, nothing is written and no record is touched.
     */
    @TestTemplate
    void optionNineOfTheMainMenuArrivesOnTheBlankForm(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = recordFiles();
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "09");

        assertFreshForm(screen);
        assertLiterals(screen);
        assertQueueHoldsNothing();
        assertRecordFilesAre(before);
    }

    /** The option typed as one digit arrives on the same blank form. */
    @TestTemplate
    void optionNineTypedAsOneDigitArrivesOnTheBlankForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "9");

        assertFreshForm(screen);
    }

    /**
     * The empty form is not judged on arrival: no 'Select a report type to print report...'
     * until Enter is pressed on the form itself.
     */
    @TestTemplate
    void theEmptyFormIsJudgedOnlyWhenEnterIsPressedOnIt(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, SELECT_A_TYPE);
        assertQueueHoldsNothing();
    }

    /**
     * Nothing typed on an earlier visit is remembered: after a monthly report was asked for and
     * a start month typed, F3 and option 09 again show the blank form with no message.
     */
    @TestTemplate
    void aSecondArrivalRemembersNothingOfTheFirst(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").start("03", "", ""));
        assertForm(screen, BLANK.monthly("X").start("03", "", ""), CONFIRM_MONTHLY);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "09");

        assertFreshForm(screen);
        assertQueueHoldsNothing();
    }

    /**
     * The program reads neither the user id nor the user type: a user whose type is neither
     * that of an administrator nor that of a regular user arrives on the same blank form, the
     * monthly report writes the same deck, and F3 leads to the main menu.
     */
    @TestTemplate
    void aUserOfAnotherTypeGetsTheSameFormAndTheSameDeck(ScreenTestContext screen) {
        signOn(screen, "TYPEX001");
        assertFreshMenu(screen);
        choose(screen, "09");
        assertFreshForm(screen);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Each Enter is judged anew from the ten fields alone: no flag says a confirmation was asked
     * for or which report it was about. After the prompt for the monthly report, MONTHLY blanked,
     * YEARLY filled and Y typed submit the yearly report, and the yearly deck is the only one
     * written.
     */
    @TestTemplate
    void thePromptIsNotRememberedAndTheTypeMayChangeBeforeTheConfirmation(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertQueueHoldsNothing();

        screen.clearField("MONTHLY");
        enter(screen, BLANK.yearly("X").confirm("Y"));

        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(YEARLY_DECK);
    }

    /**
     * The form holds what the terminal sends back, so Enter with nothing touched repeats the
     * request as it stands: the prompt again, and again, and nothing is written.
     */
    @TestTemplate
    void enterWithNothingTouchedRepeatsTheRequestAsItStands(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.yearly("X"));
        assertForm(screen, BLANK.yearly("X"), CONFIRM_YEARLY);

        screen.pressEnter();
        assertForm(screen, BLANK.yearly("X"), CONFIRM_YEARLY);
        screen.pressEnter();

        assertForm(screen, BLANK.yearly("X"), CONFIRM_YEARLY);
        assertQueueHoldsNothing();
    }
}
