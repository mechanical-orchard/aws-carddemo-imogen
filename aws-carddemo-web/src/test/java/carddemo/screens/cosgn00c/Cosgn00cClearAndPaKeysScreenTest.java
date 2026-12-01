package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Clear, PA1 and PA2 on the sign-on screen (COSGN00C MAIN-PARA, EVALUATE EIBAID, WHEN OTHER).
 * A terminal sends these keys alone, without any field. None of them has an arm of its own: the
 * whole screen is sent again with 'Invalid key pressed. Please see below...', nothing typed is
 * received, looked up or shown again, and the password field holds the map's underscores.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cClearAndPaKeysScreenTest extends Cosgn00cConversation {

    /**
     * Clear on the first screen does not leave an empty screen behind: the sign-on screen is
     * sent again whole, header included, with the invalid-key message.
     */
    @TestTemplate
    void clearOnTheFirstScreenSendsTheWholeScreenAgainWithTheInvalidKeyMessage(ScreenTestContext screen) {
        Keys.clear(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * Clear with a right user id and password typed signs nobody on and shows nothing of what
     * was typed. The password is gone too: the user id typed alone afterward meets the map's
     * underscores, a wrong password.
     */
    @TestTemplate
    void clearWithARightUserIdAndPasswordTypedSignsNobodyOnAndLosesBoth(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        Keys.clear(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * Clear after a wrong password replaces that message with the invalid-key message and
     * empties the user id the refusal had kept on the screen.
     */
    @TestTemplate
    void clearAfterAWrongPasswordReplacesTheMessageAndEmptiesTheUserId(ScreenTestContext screen) {
        signOn(screen, "USER0001", "WRONGPWD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        Keys.clear(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * PA1 with a right user id and password typed gets the invalid-key message, signs nobody on
     * and shows nothing of what was typed: Enter pressed next finds no user id.
     */
    @TestTemplate
    void pa1WithARightUserIdAndPasswordTypedSignsNobodyOn(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        Keys.pa1(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * PA2 with a right user id and password typed gets the invalid-key message as well, and the
     * typed password is lost: the user id typed alone afterward meets a wrong password.
     */
    @TestTemplate
    void pa2WithARightUserIdAndPasswordTypedSignsNobodyOnAndLosesThePassword(ScreenTestContext screen) {
        screen.fillIn("USERID", "ADMIN001");
        screen.fillIn("PASSWD", "PASSWORD");
        Keys.pa2(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "ADMIN001");
        screen.pressEnter();

        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);
    }

    /**
     * PA1 and PA2 after an unknown user replace that message and empty the user id it had kept,
     * each of them, one after the other.
     */
    @TestTemplate
    void pa1AndPa2AfterAnUnknownUserReplaceTheMessageAndEmptyTheUserId(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        Keys.pa1(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        Keys.pa2(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /** F3 after PA1 ends the conversation with the sign-off text as from any other state. */
    @TestTemplate
    void f3AfterPa1ShowsTheSignOffText(ScreenTestContext screen) {
        Keys.pa1(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /** Enter on the screen PA2 left behind works as on a fresh one: a regular user signs on. */
    @TestTemplate
    void enterAfterPa2SignsOnAsFromAFreshScreen(ScreenTestContext screen) {
        Keys.pa2(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /** Enter on the screen Clear left behind works as on a fresh one: an administrator signs on. */
    @TestTemplate
    void enterAfterClearSignsOnAsFromAFreshScreen(ScreenTestContext screen) {
        Keys.clear(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }
}
