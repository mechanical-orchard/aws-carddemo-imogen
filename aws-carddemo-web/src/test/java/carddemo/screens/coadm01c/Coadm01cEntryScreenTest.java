package carddemo.screens.coadm01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the menu for administrators (COADM01C MAIN-PARA): started with no
 * communication area it transfers to the sign-on program whatever key started it; handed one
 * by the sign-on program it shows the menu, the same for every administrator; and once the
 * menu is shown every key is answered by the menu itself, each answer on its own.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cEntryScreenTest extends Coadm01cConversation {

    /**
     * An administrator who signs on arrives on the menu: transaction CA00, program COADM01C,
     * the two titles, date and time, the six option lines with their two-digit numbers, six
     * empty lines below them, nothing in OPTION and no message. The Enter that signed the
     * administrator on is not an Enter on the menu: no 'Please enter a valid option
     * number...'.
     */
    @TestTemplate
    void anAdministratorWhoSignsOnArrivesOnTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");

        assertFreshMenu(screen);
    }

    /**
     * Only an administrator is sent here by the sign-on program: a regular user who signs on
     * arrives on the main menu (CM00, COMEN01C), and the administrator who signs on after that
     * user has left arrives on this menu.
     */
    @TestTemplate
    void aRegularUserIsTakenToTheMainMenuAndAnAdministratorHere(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "OPTN001", "01. Account View");
        screen.assertNoMessage();

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
    }

    /**
     * The menu's transaction started with nothing carried over and nobody signed on never shows
     * the menu: the first sign-on screen appears, under CC00 and COSGN00C, with no message. The
     * next key belongs to the sign-on conversation: an administrator who signs on there reaches
     * the menu.
     */
    @StartAt("CA00")
    @TestTemplate
    void theMenuStartedWithNothingCarriedOverShowsTheSignOnScreen(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");

        assertFreshMenu(screen);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the first
     * sign-on screen, then the menu for the administrator who signs on.
     */
    @StartAt(value = "CA00", key = "ENTER")
    @TestTemplate
    void theMenuStartedWithEnterFromAClearScreenShowsTheSignOnScreen(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");

        assertFreshMenu(screen);
    }

    /**
     * Started with F3 and nothing carried over, the menu does not look at the key: the first
     * sign-on screen with no message, not the sign-off text. An administrator signs on from it
     * and reaches the menu, where F3 is then the menu's own key.
     */
    @StartAt(value = "CA00", key = "F3")
    @TestTemplate
    void theMenuStartedWithF3ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * Started with F5 and nothing carried over: the first sign-on screen with no message, not
     * 'Invalid key pressed. Please see below...'. On the menu the administrator then reaches,
     * F5 is an invalid key.
     */
    @StartAt(value = "CA00", key = "F5")
    @TestTemplate
    void theMenuStartedWithF5ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with Clear and nothing carried over: the first sign-on screen with no message. On
     * the menu the administrator then reaches, Clear is an invalid key.
     */
    @StartAt(value = "CA00", key = "CLEAR")
    @TestTemplate
    void theMenuStartedWithClearShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA1 and nothing carried over: the first sign-on screen with no message. On
     * the menu the administrator then reaches, PA1 is an invalid key.
     */
    @StartAt(value = "CA00", key = "PA1")
    @TestTemplate
    void theMenuStartedWithPa1ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        Keys.pa1(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA2 and nothing carried over: the first sign-on screen with no message, from
     * which an administrator signs on and reaches the menu.
     */
    @StartAt(value = "CA00", key = "PA2")
    @TestTemplate
    void theMenuStartedWithPa2ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN001");

        assertFreshMenu(screen);
    }

    /**
     * The menu is the same for every administrator: the second one gets the same six lines,
     * and the same answers to the same numbers. 07 is refused with 'Please enter a valid option
     * number...' and 05 is answered with 'This option is not installed ...'.
     */
    @TestTemplate
    void anotherAdministratorGetsTheSameMenuAndTheSameAnswers(ScreenTestContext screen) {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * The options are open to every administrator alike: for the second one option 1 leads to
     * the user list and, back on the menu, option 2 to User Add.
     */
    @TestTemplate
    void anotherAdministratorGetsTheSameOptions(ScreenTestContext screen) {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertUserAdd(screen);
    }

    /**
     * Once the menu is shown every key comes back to it and is answered for itself: 07 is
     * refused, 00 is refused, F5 is an invalid key, 99 is refused, and option 1 then leads to
     * the user list exactly as a first choice does. Nothing is counted and nobody is locked
     * out.
     */
    @TestTemplate
    void afterAnyNumberOfRefusalsAValidOptionIsTaken(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "00", INVALID_KEY);

        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);

        choose(screen, "01");
        assertUserList(screen);
    }

    /**
     * Each answer carries only its own message, and after each of them the next key is again
     * the menu's: after a refused number, an invalid key and another refused number, Clear is
     * an invalid key, Enter with nothing in the field is refused for itself, and F3 still
     * leaves for the sign-on screen.
     */
    @TestTemplate
    void everyKeyIsAnsweredForItselfWhateverWentBefore(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }
}
