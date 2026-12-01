package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the main menu (COMEN01C MAIN-PARA): started with no communication area
 * it transfers to the sign-on program whatever key started it; handed one by the sign-on
 * program it shows the menu, for a user of any type; and once the menu is shown every key is
 * answered by the menu itself, each answer on its own.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cEntryScreenTest extends Comen01cConversation {

    /**
     * A regular user who signs on arrives on the menu: transaction CM00, program COMEN01C, the
     * two titles, date and time, the eleven option lines with their two-digit numbers, an empty
     * twelfth line, nothing in OPTION and no message. The Enter that signed the user on is not
     * an Enter on the menu: no 'Please enter a valid option number...'.
     */
    @TestTemplate
    void aRegularUserWhoSignsOnArrivesOnTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");

        assertFreshMenu(screen);
    }

    /**
     * The menu's transaction started with nothing carried over and nobody signed on never shows
     * the menu: the first sign-on screen appears, under CC00 and COSGN00C, with no message. The
     * next key belongs to the sign-on conversation: a user who signs on there reaches the menu.
     */
    @StartAt("CM00")
    @TestTemplate
    void theMenuStartedWithNothingCarriedOverShowsTheSignOnScreen(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");

        assertFreshMenu(screen);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the first
     * sign-on screen, then the menu for the user who signs on.
     */
    @StartAt(value = "CM00", key = "ENTER")
    @TestTemplate
    void theMenuStartedWithEnterFromAClearScreenShowsTheSignOnScreen(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");

        assertFreshMenu(screen);
    }

    /**
     * Started with F3 and nothing carried over, the menu does not look at the key: the first
     * sign-on screen with no message, not the sign-off text. A user signs on from it and reaches
     * the menu, where F3 is then the menu's own key.
     */
    @StartAt(value = "CM00", key = "F3")
    @TestTemplate
    void theMenuStartedWithF3ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * Started with F5 and nothing carried over: the first sign-on screen with no message, not
     * 'Invalid key pressed. Please see below...'. On the menu the user then reaches, F5 is an
     * invalid key.
     */
    @StartAt(value = "CM00", key = "F5")
    @TestTemplate
    void theMenuStartedWithF5ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with Clear and nothing carried over: the first sign-on screen with no message. On
     * the menu the user then reaches, Clear is an invalid key.
     */
    @StartAt(value = "CM00", key = "CLEAR")
    @TestTemplate
    void theMenuStartedWithClearShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA1 and nothing carried over: the first sign-on screen with no message. On
     * the menu the user then reaches, PA1 is an invalid key.
     */
    @StartAt(value = "CM00", key = "PA1")
    @TestTemplate
    void theMenuStartedWithPa1ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        Keys.pa1(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA2 and nothing carried over: the first sign-on screen with no message, from
     * which a user signs on and reaches the menu.
     */
    @StartAt(value = "CM00", key = "PA2")
    @TestTemplate
    void theMenuStartedWithPa2ShowsTheSignOnScreenWithNoMessage(ScreenTestContext screen) {
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");

        assertFreshMenu(screen);
    }

    /**
     * A user whose stored type is 'X' gets the same menu with the same eleven lines, and the
     * options open to it: 6 leads to the transaction list and, back on the menu, 8 to
     * Transaction Add.
     */
    @TestTemplate
    void aUserOfTypeXGetsTheSameMenuAndItsOptions(ScreenTestContext screen) {
        signOn(screen, "TYPEX001");
        assertFreshMenu(screen);

        choose(screen, "06");
        assertTransactionList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "08");
        assertTransactionAdd(screen);
    }

    /** A user whose stored type is a space gets the same menu, and option 6 the transaction list. */
    @TestTemplate
    void aUserWithABlankTypeGetsTheSameMenuAndItsOptions(ScreenTestContext screen) {
        signOn(screen, "TYPEBLNK");
        assertFreshMenu(screen);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /**
     * The type is taken as stored: a lower-case 'u' is not the regular user's 'U', and the menu
     * is the same all the same; option 6 leads to the transaction list.
     */
    @TestTemplate
    void aUserOfTypeLowerCaseUGetsTheSameMenuAndItsOptions(ScreenTestContext screen) {
        signOn(screen, "TYPELOWU");
        assertFreshMenu(screen);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /**
     * For a user of another type the menu checks an option number exactly as for a regular
     * user: 12 and 00 are refused with 'Please enter a valid option number...' and 11 is
     * answered with 'This option Pending Authorization View is not installed...'.
     */
    @TestTemplate
    void aUserOfAnotherTypeGetsTheSameAnswersToTheSameNumbers(ScreenTestContext screen) {
        signOn(screen, "TYPEX001");
        assertFreshMenu(screen);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * Once the menu is shown every key comes back to it and is answered for itself: 12 is
     * refused, 00 is refused, F5 is an invalid key, 99 is refused, and option 6 then leads to
     * the transaction list exactly as a first choice does. Nothing is counted and nobody is
     * locked out.
     */
    @TestTemplate
    void afterAnyNumberOfRefusalsAValidOptionIsTaken(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "00", INVALID_KEY);

        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);

        choose(screen, "06");
        assertTransactionList(screen);
    }

    /**
     * Each answer carries only its own message: after a refused number, an invalid key and
     * another refused number, option 11 gets its own message and F3 still leaves for the
     * sign-on screen.
     */
    @TestTemplate
    void everyKeyIsAnsweredForItselfWhateverWentBefore(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "12", INVALID_KEY);

        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }
}
