package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The key a start with no communication area is made with is never looked at (COSGN00C
 * MAIN-PARA, EIBCALEN = 0, before EVALUATE EIBAID). The sign-on transaction CC00 started with
 * F3, another function key, Clear, PA1 or PA2 shows its first screen with no message; so do the
 * two menus' transactions CM00 and CA00, which transfer to COSGN00C without a communication
 * area whatever key started them. The next key pressed on that screen belongs to the sign-on
 * conversation and gets its usual answer.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cStartKeyScreenTest extends Cosgn00cConversation {

    /**
     * The sign-on transaction started with Enter from a clear screen shows the first screen as
     * a terminal that connects sees it, and Enter with nothing typed then asks for the user id.
     */
    @StartAt(value = "CC00", key = "ENTER")
    @TestTemplate
    void theSignOnTransactionStartedWithEnterShowsTheFirstScreen(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The sign-on transaction started with F3 shows the first screen with no message, not the
     * sign-off text. F3 pressed again, now on a screen the program has sent, ends the
     * conversation with the sign-off text.
     */
    @StartAt(value = "CC00", key = "F3")
    @TestTemplate
    void theSignOnTransactionStartedWithF3ShowsTheFirstScreenNotTheSignOffText(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The sign-on transaction started with F5 shows the first screen with no message, not the
     * invalid-key message. F5 pressed again on that screen is an invalid key.
     */
    @StartAt(value = "CC00", key = "F5")
    @TestTemplate
    void theSignOnTransactionStartedWithF5ShowsTheFirstScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F5");

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The sign-on transaction started with Clear shows the first screen with no message. Clear
     * pressed again on that screen is an invalid key.
     */
    @StartAt(value = "CC00", key = "CLEAR")
    @TestTemplate
    void theSignOnTransactionStartedWithClearShowsTheFirstScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        Keys.clear(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The sign-on transaction started with PA1 shows the first screen with no message. PA1
     * pressed again on that screen is an invalid key.
     */
    @StartAt(value = "CC00", key = "PA1")
    @TestTemplate
    void theSignOnTransactionStartedWithPa1ShowsTheFirstScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        Keys.pa1(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The sign-on transaction started with PA2 shows the first screen with no message. PA2
     * pressed again on that screen is an invalid key.
     */
    @StartAt(value = "CC00", key = "PA2")
    @TestTemplate
    void theSignOnTransactionStartedWithPa2ShowsTheFirstScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        Keys.pa2(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The main menu's transaction (CM00) started with F3 and nobody signed on: the first sign-on
     * screen under CC00 and COSGN00C with no message, not the sign-off text one of the nine
     * other programs started with F3 leads to. F3 on that screen then gives the sign-off text.
     */
    @StartAt(value = "CM00", key = "F3")
    @TestTemplate
    void theMainMenuStartedWithF3ShowsTheFirstSignOnScreenNotTheSignOffText(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The main menu's transaction started with F5: the first sign-on screen with no message,
     * not the invalid-key message. F5 on that screen is then an invalid key.
     */
    @StartAt(value = "CM00", key = "F5")
    @TestTemplate
    void theMainMenuStartedWithF5ShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F5");

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The main menu's transaction started with Clear: the first sign-on screen with no message.
     * Enter with nothing typed then asks for the user id.
     */
    @StartAt(value = "CM00", key = "CLEAR")
    @TestTemplate
    void theMainMenuStartedWithClearShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The main menu's transaction started with PA1: the first sign-on screen with no message.
     * Its password field holds the map's underscores, so a user id typed alone meets a wrong
     * password.
     */
    @StartAt(value = "CM00", key = "PA1")
    @TestTemplate
    void theMainMenuStartedWithPa1ShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * The main menu's transaction started with PA2: the first sign-on screen with no message,
     * from which a regular user signs on and reaches the main menu.
     */
    @StartAt(value = "CM00", key = "PA2")
    @TestTemplate
    void aUserSignsOnFromTheScreenTheMainMenuStartedWithPa2LedTo(ScreenTestContext screen) {
        assertFirstScreen(screen);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * The admin menu's transaction (CA00) started with F3 and nobody signed on: the first
     * sign-on screen under CC00 and COSGN00C with no message, not the sign-off text. F3 on that
     * screen then gives the sign-off text.
     */
    @StartAt(value = "CA00", key = "F3")
    @TestTemplate
    void theAdminMenuStartedWithF3ShowsTheFirstSignOnScreenNotTheSignOffText(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The admin menu's transaction started with F5: the first sign-on screen with no message,
     * not the invalid-key message. F5 on that screen is then an invalid key.
     */
    @StartAt(value = "CA00", key = "F5")
    @TestTemplate
    void theAdminMenuStartedWithF5ShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressFunctionKey("F5");

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The admin menu's transaction started with Clear: the first sign-on screen with no
     * message. Its password field holds the map's underscores, so the administrator's user id
     * typed alone meets a wrong password.
     */
    @StartAt(value = "CA00", key = "CLEAR")
    @TestTemplate
    void theAdminMenuStartedWithClearShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.fillIn("USERID", "ADMIN001");
        screen.pressEnter();

        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);
    }

    /**
     * The admin menu's transaction started with PA1: the first sign-on screen with no message.
     * Enter with nothing typed then asks for the user id.
     */
    @StartAt(value = "CA00", key = "PA1")
    @TestTemplate
    void theAdminMenuStartedWithPa1ShowsTheFirstSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The admin menu's transaction started with PA2: the first sign-on screen with no message,
     * from which an administrator signs on and reaches the admin menu.
     */
    @StartAt(value = "CA00", key = "PA2")
    @TestTemplate
    void anAdministratorSignsOnFromTheScreenTheAdminMenuStartedWithPa2LedTo(ScreenTestContext screen) {
        assertFirstScreen(screen);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }
}
