package carddemo.web.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.CapturingEngineProvider;
import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import com.mechanicalorchard.screentest.api.Target;
import com.mechanicalorchard.screentest.engine.Engine;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Keys in a real browser, driven the way the screen tests drive it: a key is pressed and the
 * very next thing is a read of the page. Every key must have loaded a new page from the server
 * by then, whether the screen handles the key or not, so the read sees the answer and never the
 * page before, and no key is sent by anything but the form. The demonstration page counts the
 * pages it has shown and names the key.
 */
class KeyPressTest {

    static {
        System.setProperty("carddemo.harness.application", DemoApplication.class.getName());
    }

    private static WebApp app;
    private Engine browser;

    @BeforeAll
    static void start() throws Exception {
        Path dir = Files.createTempDirectory(Path.of("target"), "keys-data");
        ScreenData data = new ScreenData(dir);
        for (String number : new String[] {"4000000000000001", "4000000000000002"}) {
            CardRecord card = new CardRecord();
            card.setNumber(number);
            card.setAccountId("00000000011");
            card.setEmbossedName("A CARD");
            card.setExpirationDate(new StoredDate("2026-07-31"));
            data.add(ScreenData.File.CARDDAT, card.encode());
        }
        data.write();
        app = WebApp.start(dir);
        System.setProperty("carddemo.harness.replica.url", app.baseUrl() + "/cards/update");
    }

    @AfterAll
    static void stop() {
        app.close();
    }

    @BeforeEach
    void open() {
        browser = new CapturingEngineProvider().create(Target.REPLICA, new HarnessConfig().getConfiguration());
        browser.connect();
    }

    @AfterEach
    void close() {
        browser.disconnect();
    }

    private String info() {
        return browser.readField(null, "INFOMSG");
    }

    private String message() {
        return browser.readField(null, "ERRMSG");
    }

    /** The page opens with the cursor in the first field that can be typed into. */
    @Test
    void thePageOpens() {
        assertEquals("PAGE 1 NO CONTEXT", info());
        assertEquals("COCRDUPC", browser.readField(null, "PGMNAME"));
        assertTrue(browser.isFieldEditable(null, "CARDSID"));
        assertFalse(browser.isFieldEditable(null, "ACCTSID"));
        assertFalse(browser.isFieldEditable(null, "INFOMSG"));
    }

    /** Enter posts the form: the read that follows sees the new page with what was typed. */
    @Test
    void enterLoadsANewPage() {
        browser.fillField(null, "EXPMON", "9");
        browser.pressEnter();
        assertEquals("PAGE 2 KEY ENTER CARD", info());
        assertEquals("Details shown", message());
        assertEquals("09", browser.readField(null, "EXPMON"));
        browser.fillField(null, "CARDSID", "4000000000000002");
        browser.pressEnter();
        assertEquals("PAGE 3 KEY ENTER CARD 4000000000000002", info());
        assertEquals("A CARD", browser.readField(null, "CRDNAME"));
    }

    /** A key the screen handles, pressed on the keyboard, goes through its button and loads a new page. */
    @Test
    void aHandledFunctionKeyLoadsANewPage() {
        browser.fillField(null, "CARDSID", "4000000000000001");
        browser.pressEnter();
        browser.fillField(null, "CRDNAME", "New name");
        browser.pressFunctionKey(5);
        assertEquals("PAGE 3 KEY F5 CARD 4000000000000001", info());
        assertEquals("Changes committed to database", message());
        assertFalse(browser.isFieldEditable(null, "CRDNAME"));
        browser.pressFunctionKey(12);
        assertEquals("PAGE 4 KEY F12 CARD", info());
        assertEquals("Canceled", message());
        assertTrue(browser.isFieldEditable(null, "ACCTSID"));
    }

    /** A key the screen does not handle is sent to the server all the same and gets the invalid-key answer. */
    @Test
    void anUnhandledFunctionKeyLoadsANewPage() {
        browser.pressFunctionKey(9);
        assertEquals("PAGE 2 KEY F9 CARD", info());
        assertEquals("Invalid key pressed. Please see below...", message());
        browser.pressFunctionKey(1);
        assertEquals("PAGE 3 KEY F1 CARD", info());
        browser.pressFunctionKey(11);
        assertEquals("PAGE 4 KEY F11 CARD", info());
        browser.pressFunctionKey(24);
        assertEquals("PAGE 5 KEY F24 CARD", info());
        assertEquals("Invalid key pressed. Please see below...", message());
    }

    /** Many keys in a row, each read straight after the press, never show the page before. */
    @Test
    void everyReadAfterAKeySeesTheNewPage() {
        browser.fillField(null, "CARDSID", "4000000000000002");
        int page = 1;
        for (int round = 0; round < 5; round++) {
            browser.pressEnter();
            assertEquals("PAGE " + ++page + " KEY ENTER CARD 4000000000000002", info());
            browser.pressFunctionKey(9);
            assertEquals("PAGE " + ++page + " KEY F9 CARD 4000000000000002", info());
            browser.pressFunctionKey(12);
            assertEquals("PAGE " + ++page + " KEY F12 CARD 4000000000000002", info());
            browser.pressFunctionKey(13 + round);
            assertEquals("PAGE " + ++page + " KEY F" + (13 + round) + " CARD 4000000000000002", info());
        }
    }

    /**
     * F3 leaves the screen for the main menu, as Card Update does for a terminal nobody signed on
     * at: the browser follows the redirect to the menu's address and is let through to it, not
     * sent on to the sign-on screen. The demonstration has no menu, so what the browser then
     * shows is the application's page for an address where nothing stands.
     */
    @Test
    void aKeyThatTransfersFollowsTheRedirect() {
        browser.pressFunctionKey(3);
        assertEquals("", browser.readScreenId(null).strip(), "no screen is shown, the sign-on screen neither");
        assertEquals(List.of("AWS Mainframe Modernization CardDemo", "404 Page not found",
                "There is no page at this address.", "Go to the sign-on screen"),
                browser.readScreenLines().stream().map(String::strip).filter(line -> !line.isEmpty()).toList());
    }
}
