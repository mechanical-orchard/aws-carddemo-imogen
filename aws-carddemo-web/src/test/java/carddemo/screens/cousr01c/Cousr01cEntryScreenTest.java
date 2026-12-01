package carddemo.screens.cousr01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the form that adds a user (COUSR01C MAIN-PARA): started with no
 * communication area it transfers to the sign-on program, which answers the key it was started
 * with; handed one by the menu for administrators it shows the empty form without receiving
 * anything; and once the form is shown, every key is answered by the form itself, with nothing
 * kept from the answer before and nothing from an earlier visit.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cEntryScreenTest extends Cousr01cConversation {

    /**
     * The form's transaction started with nothing carried over and nobody signed on never shows
     * the form: the sign-on program is handed a communication area and answers the Enter of the
     * task with 'Please enter User ID ...'. The administrator who signs on there arrives on the
     * menu, not on the form, and reaches the empty form by option 2. Nothing is written.
     */
    @StartAt("CU01")
    @TestTemplate
    void theFormStartedWithNothingCarriedOverLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, ENTER_USER_ID);
        assertNobodyAdded();

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen asking for the user id, then the menu, then the empty form.
     */
    @StartAt(value = "CU01", key = "ENTER")
    @TestTemplate
    void theFormStartedWithEnterFromAClearScreenLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, ENTER_USER_ID);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * Started with F3 and nothing carried over, the form does not go back to the menu for
     * administrators, as F3 does on a shown form: the program transfers to the sign-on program
     * before it looks at the key, and the sign-on program answers F3 with 'Thank you for using
     * CardDemo application...' on an otherwise empty screen. No sign-on screen, no menu and no
     * form is shown, and nothing is written.
     */
    @StartAt(value = "CU01", key = "F3")
    @TestTemplate
    void theFormStartedWithF3EndsOnTheSignOffText(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
        assertNobodyAdded();
    }

    /**
     * Started with F4 and nothing carried over, the form clears nothing and is not shown: the
     * sign-on program answers the key with its own 'Invalid key pressed. Please see below...'.
     * On the form the administrator then reaches, F4 is the form's key and blanks what was
     * typed.
     */
    @StartAt(value = "CU01", key = "F4")
    @TestTemplate
    void theFormStartedWithF4ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteForm(screen);
        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyAdded();
    }

    /**
     * Started with F12 and nothing carried over: the invalid-key message is the sign-on
     * screen's, under CC00 and COSGN00C. On the form reached afterward F12 gets the form's own
     * invalid-key answer, under CU01 and COUSR01C, with the typed values kept.
     */
    @StartAt(value = "CU01", key = "F12")
    @TestTemplate
    void theFormStartedWithF12ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteForm(screen);
        screen.pressFunctionKey("F12");

        assertForm(screen, JOHN_SMITH, INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Started with F5 and nothing carried over: the sign-on screen with the invalid-key
     * message, no form. On the form reached afterward F5 is the form's invalid key.
     */
    @StartAt(value = "CU01", key = "F5")
    @TestTemplate
    void theFormStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Started with Clear and nothing carried over: the sign-on screen with the invalid-key
     * message. On the form reached afterward Clear is the form's invalid key and empties the
     * five fields.
     */
    @StartAt(value = "CU01", key = "CLEAR")
    @TestTemplate
    void theFormStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteForm(screen);
        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Started with PA1 and nothing carried over: the sign-on screen with the invalid-key
     * message; on the form reached afterward PA1 is the form's invalid key.
     */
    @StartAt(value = "CU01", key = "PA1")
    @TestTemplate
    void theFormStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteForm(screen);
        Keys.pa1(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Started with PA2 and nothing carried over: the sign-on screen with the invalid-key
     * message; on the form reached afterward PA2 is the form's invalid key.
     */
    @StartAt(value = "CU01", key = "PA2")
    @TestTemplate
    void theFormStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteForm(screen);
        Keys.pa2(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Option 2 of the menu for administrators arrives on the empty form: CU01 and COUSR01C in
     * the header, the two titles, date and time, nothing in the first name, the last name, the
     * user id and the user type, no message, the five fields open for typing and the seven
     * others protected. Nothing is checked on arrival, so there is no 'First Name can NOT be
     * empty...', and nothing is written.
     */
    @TestTemplate
    void optionTwoOfTheAdminMenuArrivesOnTheEmptyForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "02");

        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * The form arrives empty whatever the menu showed before: after a refused option and an
     * invalid key on the menu, option 2 leads to the form with no message and nothing in its
     * fields.
     */
    @TestTemplate
    void nothingOfTheMenuReachesTheForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "09");
        shows(screen, "ERRMSG", "Please enter a valid option number...");
        screen.pressFunctionKey("F5");
        shows(screen, "ERRMSG", INVALID_KEY);

        choose(screen, "02");

        assertFreshForm(screen);
    }

    /**
     * The form does not ask who is signed on: another administrator of the file, ADMIN005,
     * arrives on the same empty form and adds a user from it.
     */
    @TestTemplate
    void anotherAdministratorArrivesOnTheSameFormAndAddsAUser(ScreenTestContext screen) {
        signOn(screen, "ADMIN005");
        assertFreshMenu(screen);
        choose(screen, "02");
        assertFreshForm(screen);

        typeCompleteForm(screen);
        screen.pressEnter();

        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * The form is reached through the menu for administrators alone: a regular user who signs
     * on arrives on the main menu, whose options lead to no user administration, and an
     * administrator who signs on afterward arrives on the menu for administrators and reaches
     * the form by option 2.
     */
    @TestTemplate
    void aRegularUserArrivesOnTheMainMenuAndAnAdministratorReachesTheForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMainMenu(screen);
        assertNotOnScreen(screen, "User Add");

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * Once the form is shown every key is answered for itself by the form: Enter with nothing
     * typed asks for the first name, F5 replaces that with the invalid-key message, F4 shows no
     * message at all, and the complete form sent with Enter then adds the user. No message of
     * an earlier answer is shown again, and the form is never sent as on arrival by itself.
     */
    @TestTemplate
    void everyKeyOnTheShownFormIsAnsweredForItself(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyAdded();

        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * Nothing of a visit is kept for the next one: the complete form typed and left with F3
     * without being sent is gone when option 2 is taken again, the form is empty with no
     * message, and nobody was added.
     */
    @TestTemplate
    void aFormTypedAndLeftIsEmptyOnTheNextVisit(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");

        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * A refusal is not shown on the next visit: after 'First Name can NOT be empty...' and F3,
     * option 2 leads to the empty form with no message.
     */
    @TestTemplate
    void aRefusalIsNotShownOnTheNextVisit(ScreenTestContext screen) {
        openForm(screen);
        type(screen, null, "SMITH", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");

        assertFreshForm(screen);
        assertNobodyAdded();
    }

    /**
     * The success message is not shown on the next visit either: after 'User NEWUSR01 has been
     * added ...' and F3, option 2 leads to the empty form with no message; the user stays
     * added and is not added a second time.
     */
    @TestTemplate
    void theSuccessMessageIsNotShownOnTheNextVisit(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");

        assertFreshForm(screen);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }
}
