package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to Transaction Add (COTRN02C MAIN-PARA): started with no communication area
 * it hands the task to the sign-on program before it looks at the key; entered from the main
 * menu it shows the empty form without reading or judging anything; and once the form is shown
 * every key starts the program again with nothing remembered but the page that comes back.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cEntryScreenTest extends Cotrn02cConversation {

    /**
     * Started with nothing carried over and nobody signed on, the form never appears: the
     * sign-on program answers the Enter of the task with 'Please enter User ID ...' on its own
     * screen. Signing on there leads to the main menu, not to the form, which is then reached
     * by option 8, empty. Nothing is written.
     */
    @StartAt("CT02")
    @TestTemplate
    void startedWithNothingCarriedOverTheSignOnScreenAsksForAUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, ENTER_USER_ID);

        signOn(screen, "USER0001");
        assertMainMenu(screen);

        choose(screen, "08");
        emptyForm().on(screen);
        assertNothingAdded();
    }

    /**
     * Started with F3 and nothing carried over: the F3 arm of the form is not reached; the
     * sign-on program answers the key with its sign-off text on an otherwise empty screen.
     */
    @StartAt(value = "CT02", key = "F3")
    @TestTemplate
    void startedWithF3TheSignOffTextIsShown(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
    }

    /**
     * Started with F4, the key that clears the form, and nothing carried over: nothing is
     * cleared and no form is shown, the sign-on screen says 'Invalid key pressed. Please see
     * below...'. On the form the user then reaches, F4 is the form's key and blanks what was
     * typed.
     */
    @StartAt(value = "CT02", key = "F4")
    @TestTemplate
    void startedWithF4TheSignOnScreenCallsTheKeyInvalid(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        typeCompleteFormWithY(screen);
        screen.pressFunctionKey("F4");

        emptyForm().on(screen);
        assertNothingAdded();
    }

    /**
     * Started with F5, the key that copies the last transaction, and nothing carried over:
     * nothing is read or added, the sign-on screen says 'Invalid key pressed. Please see
     * below...'. On the form the user then reaches, F5 with an account number is the form's
     * key and copies the last transaction of the file.
     */
    @StartAt(value = "CT02", key = "F5")
    @TestTemplate
    void startedWithF5TheSignOnScreenCallsTheKeyInvalid(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);
        assertNothingAdded();

        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1);
        screen.pressFunctionKey("F5");

        lastSampleTransaction().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(PROC_DATE_EMPTY).on(screen);
        assertNothingAdded();
    }

    /**
     * Started with F12 and nothing carried over: the invalid-key message is the sign-on
     * screen's, under CC00 and COSGN00C. On the form reached afterward F12 gets the form's own
     * invalid-key answer, under CT02 and COTRN02C, with the typed values kept.
     */
    @StartAt(value = "CT02", key = "F12")
    @TestTemplate
    void startedWithF12TheSignOnScreenCallsTheKeyInvalid(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1, "TDESC", "Test purchase");
        screen.pressFunctionKey("F12");

        emptyForm().with("ACTIDIN", ACCOUNT_1).with("TDESC", "Test purchase").message(INVALID_KEY).on(screen);
    }

    /**
     * Started with Clear and nothing carried over: the sign-on screen with its invalid-key
     * message. On the form reached afterward Clear is the form's invalid key and brings no
     * field with it: the form comes back empty.
     */
    @StartAt(value = "CT02", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheSignOnScreenCallsTheKeyInvalid(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1, "TDESC", "Test purchase");
        Keys.clear(screen);

        emptyForm().message(INVALID_KEY).on(screen);
    }

    /**
     * Started with PA1 and nothing carried over: the sign-on screen with its invalid-key
     * message. On the form reached afterward PA1 is the form's invalid key and brings no field
     * with it: the form comes back empty.
     */
    @StartAt(value = "CT02", key = "PA1")
    @TestTemplate
    void startedWithPa1TheSignOnScreenCallsTheKeyInvalid(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1, "TDESC", "Test purchase");
        Keys.pa1(screen);

        emptyForm().message(INVALID_KEY).on(screen);
    }

    /**
     * Option 8 of the main menu opens the form: transaction CT02, program COTRN02C, the titles,
     * date and time, the fourteen fields empty and open for typing, no message. Nothing is
     * judged on arrival: the Enter that chose the option is not taken as an Enter of the form,
     * and no record of any file changes.
     */
    @TestTemplate
    void optionEightOfTheMainMenuOpensTheEmptyForm(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        signOn(screen, "USER0001");
        assertMainMenu(screen);

        choose(screen, "08");

        emptyForm().on(screen);
        assertNothingWritten(before);
    }

    /**
     * The program asks nobody who they are: another user gets the same form and adds the same
     * record, which carries no user id.
     */
    @TestTemplate
    void anotherUserGetsTheSameFormAndAddsTheSameRecord(ScreenTestContext screen) {
        signOn(screen, "USER0002");
        assertMainMenu(screen);
        choose(screen, "08");
        emptyForm().on(screen);

        typeCompleteFormWithY(screen);
        screen.pressEnter();

        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
    }

    /**
     * Nothing of the form is kept between two keys but the page itself: on the page that asks
     * for the confirmation of account 00000000001, the number of account 00000000002 typed over
     * it and Y add the transaction for the card of account 00000000002; what the Enter before
     * looked up does not count. The next answer carries its own message only.
     */
    @TestTemplate
    void theAccountOfTheTransactionIsTheOneOnThePageSentWithTheY(ScreenTestContext screen) {
        openCheckPage(screen);

        enter(screen, "ACTIDIN", ACCOUNT_2, "CONFIRM", "Y");

        addedPage(FIRST_NEW_ID).on(screen);
        written().with("CARDNIN", CARD_2).under(FIRST_NEW_ID);

        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);
    }

}
