package carddemo.screens.coactvwc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to Account View (COACTVWC 0000-MAIN): started with no communication area
 * it shows its screen to a terminal nobody signed on at, whatever key started it but F3 and
 * F15; handed one by the main menu it shows the same screen and uses nothing of what arrives;
 * and once the screen is shown every key starts the program again with the screen's content.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcEntryScreenTest extends CoactvwcConversation {

    /**
     * Started with nothing carried over and nobody signed on, the program shows its screen:
     * transaction CAVW, program COACTVWC, the titles, date and time, an empty account number
     * without the '*', no detail, the prompt 'Enter or update id of account to display' and no
     * message. No sign-on is asked for: an account number entered there is looked up.
     */
    @StartAt("CAVW")
    @TestTemplate
    void startedWithNothingCarriedOverItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_1.id());

        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * screen asking for an account, and Enter with nothing typed is then answered with 'No
     * input received'.
     */
    @StartAt(value = "CAVW", key = "ENTER")
    @TestTemplate
    void startedWithEnterFromAClearScreenItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressEnter();

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * Started with F1 and nothing carried over: the key is taken as Enter, the screen asks for
     * an account and shows no message; there is no invalid-key message. An account is then
     * looked up.
     */
    @StartAt(value = "CAVW", key = "F1")
    @TestTemplate
    void startedWithF1ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_2.id());

        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /** Started with F2 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F2")
    @TestTemplate
    void startedWithF2ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, "ABC");

        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);
    }

    /** Started with F4 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F4")
    @TestTemplate
    void startedWithF4ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);

        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
    }

    /** Started with F5 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F5")
    @TestTemplate
    void startedWithF5ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressFunctionKey("F5");

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /** Started with F7 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F7")
    @TestTemplate
    void startedWithF7ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_3.id());

        showing(ACCOUNT_3, CUSTOMER_3).on(screen);
    }

    /** Started with F8 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F8")
    @TestTemplate
    void startedWithF8ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, "00000000000");

        prompt().number("00000000000").message(NOT_A_NUMBER).on(screen);
    }

    /** Started with F12 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "F12")
    @TestTemplate
    void startedWithF12ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_50.id());

        showing(ACCOUNT_50, CUSTOMER_50).on(screen);
    }

    /** Started with F13, which the program stores as F1, and nothing carried over: the screen asking for an account. */
    @StartAt(value = "CAVW", key = "F13")
    @TestTemplate
    void startedWithF13ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, "1");

        prompt().number("1").message(NOT_A_NUMBER).on(screen);
    }

    /** Started with F24, which the program stores as F12, and nothing carried over: the screen asking for an account. */
    @StartAt(value = "CAVW", key = "F24")
    @TestTemplate
    void startedWithF24ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_60.id());

        showing(ACCOUNT_60, CUSTOMER_60).on(screen);
    }

    /**
     * Started with Clear and nothing carried over: Clear is taken as Enter like any other key,
     * and the first display receives nothing anyway: the screen asking for an account, the
     * account number empty and not '*', no message. Clear pressed again is then answered in the
     * conversation with 'No input received'.
     */
    @StartAt(value = "CAVW", key = "CLEAR")
    @TestTemplate
    void startedWithClearItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        Keys.clear(screen);

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /** Started with PA1 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "PA1")
    @TestTemplate
    void startedWithPa1ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, ACCOUNT_1.id());

        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
    }

    /** Started with PA2 and nothing carried over: the screen asking for an account, no message. */
    @StartAt(value = "CAVW", key = "PA2")
    @TestTemplate
    void startedWithPa2ItAsksForAnAccount(ScreenTestContext screen) {
        prompt().on(screen);

        Keys.pa2(screen);

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * Option 01 of the main menu shows the screen asking for an account, field for field as a
     * start with nothing carried over does: the account number empty without the '*', all 28
     * detail fields empty, the prompt, no message, and only the account number open. The Enter
     * that chose the option is not an Enter on this screen: no 'No input received'.
     */
    @TestTemplate
    void takenFromTheMenuItAsksForAnAccount(ScreenTestContext screen) {
        openAccountView(screen);

        prompt().on(screen);
    }

    /**
     * From a main menu that nobody signed on at (reached by starting this program with F3),
     * option 01 shows the same screen: the program reads neither the user id nor the user type.
     * An account is looked up from it and F3 leads to the main menu again.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void takenFromAMenuNobodySignedOnAtItAsksForAnAccount(ScreenTestContext screen) {
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * An account number that comes back in the communication area is not used on arrival:
     * after account 1 was shown and F3 led to the menu, option 01 shows the screen asking for an
     * account, with nothing of account 1. F3 pressed at once on that screen leads to the menu
     * again, with no message, and option 01 asks for an account once more.
     */
    @TestTemplate
    void theAccountLookedUpBeforeIsNotShownOnTheNextArrival(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);
    }

    /**
     * An arrival from the menu keeps what the menu handed over: F3 straight away leads back to
     * the main menu, whose options still work for the user who signed on, and option 01 opens
     * this screen again.
     */
    @TestTemplate
    void anArrivalFromTheMenuGoesBackToTheMenuWithTheUserStillSignedOn(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);

        lookUp(screen, ACCOUNT_3.id());
        showing(ACCOUNT_3, CUSTOMER_3).on(screen);
    }

    /**
     * Every key after the first display starts the program anew with what the screen holds:
     * 'ABC' is refused, the account entered next is shown with no message left over, and Enter
     * with nothing touched looks the number on the screen up again. Nothing but the screen's own
     * content is remembered between two keys.
     */
    @TestTemplate
    void everyKeyIsAnsweredFromWhatTheScreenHolds(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.pressEnter();
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
    }
}
