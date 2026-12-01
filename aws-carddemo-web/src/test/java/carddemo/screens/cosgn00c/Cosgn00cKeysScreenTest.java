package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the sign-on screen (COSGN00C MAIN-PARA, EVALUATE EIBAID): Enter signs on, F3
 * sends the sign-off text and ends the conversation, every other key is an invalid key.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cKeysScreenTest extends Cosgn00cConversation {

    /**
     * Enter is the only key that reads what was typed. A right user id and password sent with F5
     * get the invalid-key message and sign nobody on; the same two values sent with Enter leave
     * the screen for the main menu.
     */
    @TestTemplate
    void onlyEnterSubmitsWhatWasTyped(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F5");
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * F3 on the first screen sends 'Thank you for using CardDemo application...' on an otherwise
     * empty screen and ends the conversation: no map, no program name, no message line.
     */
    @TestTemplate
    void f3OnTheFirstScreenShowsTheSignOffText(ScreenTestContext screen) {
        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * F3 receives nothing: a right user id and password typed before it are neither checked nor
     * looked up, and the sign-off text is shown instead of a menu.
     */
    @TestTemplate
    void f3WithARightUserIdAndPasswordTypedSignsNobodyOn(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /** F3 after an error message ends the conversation in the same way. */
    @TestTemplate
    void f3AfterAWrongPasswordShowsTheSignOffText(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "WRONGPWD");
        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /** F3 after an invalid key ends the conversation in the same way. */
    @TestTemplate
    void f3AfterAnInvalidKeyShowsTheSignOffText(ScreenTestContext screen) {
        screen.pressFunctionKey("F12");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * F1, F2 and F4 to F12 each get 'Invalid key pressed. Please see below...' on the sign-on
     * screen, also with nothing typed: the missing user id is not what is reported.
     */
    @TestTemplate
    void f1F2AndF4ToF12AreInvalidKeys(ScreenTestContext screen) {
        for (String key : new String[] {"F1", "F2", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12"}) {
            screen.pressFunctionKey(key);

            assertSignOnScreen(screen, "", INVALID_KEY);
        }
    }

    /** F13 to F24 each get the invalid-key message as well. */
    @TestTemplate
    void f13ToF24AreInvalidKeys(ScreenTestContext screen) {
        for (String key : new String[] {
            "F13", "F14", "F15", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24"
        }) {
            screen.pressFunctionKey(key);

            assertSignOnScreen(screen, "", INVALID_KEY);
        }
    }

    /**
     * An invalid key sends the screen from an area nothing was received into: the user id that
     * was typed is not shown again, and a following Enter finds no user id.
     */
    @TestTemplate
    void anInvalidKeyDoesNotShowTheTypedUserIdAgain(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F8");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The password typed before an invalid key is lost as well: the field holds the map's
     * underscores again, so the user id typed alone afterward meets a wrong password.
     */
    @TestTemplate
    void anInvalidKeyLosesTheTypedPassword(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F4");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * An invalid key after an error replaces the message and empties the user id the error had
     * kept on the screen.
     */
    @TestTemplate
    void anInvalidKeyReplacesAnEarlierMessageAndEmptiesTheUserId(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        screen.pressFunctionKey("F7");

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /** Enter on the screen an invalid key left behind works as on a fresh one. */
    @TestTemplate
    void enterAfterAnInvalidKeySignsOnAsFromAFreshScreen(ScreenTestContext screen) {
        screen.pressFunctionKey("F2");
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }
}
