package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the conversation of Account Update begins (COACTUPC 0000-MAIN): started with nothing
 * carried over, with Enter or with any other key; entered from the main menu; and how each key
 * is answered from where the last answer left off.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcEntryScreenTest extends CoactupcConversation {

    /**
     * Transaction CAUP started with nothing carried over and nobody signed on shows the first page:
     * the account number empty and the one open field, every detail field empty and protected, the
     * SSN showing 999, 99 and 9999, 'Enter or update id of account to update' and no message; no
     * sign-on is asked for.
     */
    @StartAt("CAUP")
    @TestTemplate
    void startedWithNothingCarriedOverTheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * The whole conversation works for a terminal nobody signed on to: after a start with nothing
     * carried over, an account number is looked up and shown, a change is validated, F12 abandons
     * it, and no record is written.
     */
    @StartAt("CAUP")
    @TestTemplate
    void aConversationStartedWithNothingCarriedOverFetchesAndValidates(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        enter(screen, "ACSFNAM", "IMMANUELLE");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE"), NO_MESSAGE);

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /** Started with Enter on a clear screen, the answer is the first page. */
    @StartAt(value = "CAUP", key = "ENTER")
    @TestTemplate
    void startedWithEnterOnAClearScreenTheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * Started with F5, the save key, and nothing carried over: nothing is validated, so the key is
     * taken for Enter and the first page is shown with no message; the account number typed next is
     * looked up.
     */
    @StartAt(value = "CAUP", key = "F5")
    @TestTemplate
    void startedWithF5TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /** Started with F12, the cancel key: nothing is fetched, the first page is shown with no message. */
    @StartAt(value = "CAUP", key = "F12")
    @TestTemplate
    void startedWithF12TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with F1, a key the program does not use: the first page, and no message about the key. */
    @StartAt(value = "CAUP", key = "F1")
    @TestTemplate
    void startedWithF1TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with F17, which is F5: the first page. */
    @StartAt(value = "CAUP", key = "F17")
    @TestTemplate
    void startedWithF17TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with F24, which is F12: the first page. */
    @StartAt(value = "CAUP", key = "F24")
    @TestTemplate
    void startedWithF24TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with Clear: the first page, with no message and no mark in the account number. */
    @StartAt(value = "CAUP", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with PA1: the first page. */
    @StartAt(value = "CAUP", key = "PA1")
    @TestTemplate
    void startedWithPa1TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Started with PA2: the first page. */
    @StartAt(value = "CAUP", key = "PA2")
    @TestTemplate
    void startedWithPa2TheFirstPageIsShown(ScreenTestContext screen) {
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * Started with F3 and nothing carried over, the program shows no page of its own: it transfers to
     * the main menu, which is shown as on an arrival, for a terminal nobody signed on to.
     */
    @StartAt(value = "CAUP", key = "F3")
    @TestTemplate
    void startedWithF3TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);
    }

    /** Started with F15, which is F3: the main menu. */
    @StartAt(value = "CAUP", key = "F15")
    @TestTemplate
    void startedWithF15TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);
    }

    /**
     * F3 in a conversation that began with nothing carried over leads to the main menu, from which
     * option 02 opens the first page again.
     */
    @StartAt("CAUP")
    @TestTemplate
    void f3AfterAStartWithNothingCarriedOverLeadsToTheMainMenu(ScreenTestContext screen) {
        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * A signed-on regular user who takes option 02 of the main menu sees the first page exactly as a
     * start with nothing carried over shows it.
     */
    @TestTemplate
    void option02OfTheMainMenuOpensTheFirstPage(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);

        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * Nothing the menu carries pre-fills the screen: after account 2 was looked up on Account View
     * and left with F3, option 02 shows the first page with an empty account number and reads no
     * record. F3 then returns to the main menu with the user still signed on, and option 02 starts
     * anew.
     */
    @TestTemplate
    void anAccountLookedUpOnAccountViewIsNotCarriedIntoTheScreen(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        fetch(screen, ACCOUNT_2.id);
        screen.assertScreenId("COACTVWC");
        assertEquals(CUSTOMER_2.id, shown(screen, "ACSTNUM"), "ACSTNUM on Account View");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseAccountUpdate(screen);
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * Each key is answered from where the last answer left off, and a message lasts one answer: a
     * number typed on the first page is looked up; a FICO score of 900 typed on the details is
     * refused; corrected to 710 the change is validated and the message is gone; Enter again shows
     * the same page.
     */
    @TestTemplate
    void eachKeyContinuesWhereTheLastAnswerLeftOff(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");

        enter(screen, "ACSTFCO", "710");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);

        screen.pressEnter();
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);
    }
}
