package carddemo.web.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What the key script takes and what it leaves to the browser, in a real browser: a function
 * key pressed alone presses the screen's button for it; a function key with a modifier, any
 * other key, a key without a button and a key on a page that is not a screen are left alone.
 * With scripts switched off the buttons send every key all the same.
 */
class KeyScriptTest {

    static {
        System.setProperty("carddemo.harness.application", DemoApplication.class.getName());
    }

    /** Presses a key on the document and tells whether the page took it from the browser. */
    private static final String PRESS = """
            init => {
              const event = new KeyboardEvent('keydown', Object.assign({ bubbles: true, cancelable: true }, init));
              document.dispatchEvent(event);
              return event.defaultPrevented;
            }
            """;

    private static WebApp app;
    private static Playwright playwright;
    private static Browser browser;
    private BrowserContext context;

    @BeforeAll
    static void start() throws Exception {
        Path dir = Files.createTempDirectory(Path.of("target"), "script-data");
        new ScreenData(dir).write();
        app = WebApp.start(dir);
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    static void stop() {
        browser.close();
        playwright.close();
        app.close();
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    private Page open(String path, boolean scripts) {
        context = browser.newContext(new Browser.NewContextOptions().setJavaScriptEnabled(scripts));
        Page page = context.newPage();
        page.navigate(app.baseUrl() + path);
        return page;
    }

    private static boolean taken(Page page, String init) {
        return (Boolean) page.evaluate(PRESS, page.evaluate("text => JSON.parse(text)", init));
    }

    private static String info(Page page) {
        return page.locator("[data-field='INFOMSG']").textContent();
    }

    /** A function key pressed alone is taken from the browser and loads the next page. */
    @Test
    void aBareFunctionKeyIsTheApplications() {
        Page page = open("/cards/update", true);
        page.waitForNavigation(() -> assertTrue(taken(page, "{\"key\":\"F5\"}")));
        assertEquals("PAGE 2 KEY F5 CARD", info(page));
        page.waitForNavigation(() -> assertTrue(taken(page, "{\"key\":\"F9\"}"), "a key the screen does not handle has its button too"));
        assertEquals("PAGE 3 KEY F9 CARD", info(page));
        assertEquals("Invalid key pressed. Please see below...", page.locator("[data-field='ERRMSG']").textContent());
    }

    /** A function key with Ctrl, Alt, Meta or Shift is left to the browser: nothing is sent. */
    @Test
    void aFunctionKeyWithAModifierIsTheBrowsers() {
        Page page = open("/cards/update", true);
        for (String modifier : List.of("ctrlKey", "altKey", "metaKey", "shiftKey")) {
            assertFalse(taken(page, "{\"key\":\"F5\",\"" + modifier + "\":true}"), modifier);
            assertFalse(taken(page, "{\"key\":\"F9\",\"" + modifier + "\":true}"), modifier);
        }
        assertFalse(taken(page, "{\"key\":\"F3\",\"ctrlKey\":true,\"shiftKey\":true}"));
        page.waitForTimeout(300);
        assertEquals("PAGE 1 NO CONTEXT", info(page));
    }

    /** Every other key is left to the browser, also one that only looks like a function key. */
    @Test
    void otherKeysAreTheBrowsers() {
        Page page = open("/cards/update", true);
        for (String key : List.of("a", "Escape", "Tab", "F0", "F25", "F", "f5", "PageDown", "Enter")) {
            assertFalse(taken(page, "{\"key\":\"" + key + "\"}"), key);
        }
        assertFalse(taken(page, "{\"key\":\"F5\",\"repeat\":true}"), "a key held down is not sent again and again");
        page.waitForTimeout(300);
        assertEquals("PAGE 1 NO CONTEXT", info(page));
    }

    /** Where the screen has no button for a key, the key is left to the browser. */
    @Test
    void aKeyWithoutAButtonIsTheBrowsers() {
        Page page = open("/cards/update", true);
        page.evaluate("() => document.querySelector('button[data-key=\"F9\"]').remove()");
        assertFalse(taken(page, "{\"key\":\"F9\"}"));
        page.waitForTimeout(300);
        assertEquals("PAGE 1 NO CONTEXT", info(page));
        page.waitForNavigation(() -> assertTrue(taken(page, "{\"key\":\"F8\"}")));
        assertEquals("PAGE 2 KEY F8 CARD", info(page));
    }

    /** On a page that is not a screen there is no form and every key is the browser's. */
    @Test
    void onAPageWithoutAFormEveryKeyIsTheBrowsers() {
        for (String path : List.of("/demo/text", "/no-such-page")) {
            Page page = open(path, true);
            for (String key : List.of("F1", "F3", "F5", "F12", "F24")) {
                assertFalse(taken(page, "{\"key\":\"" + key + "\"}"), path + " " + key);
            }
            context.close();
        }
        open("/demo/text", true);
    }

    /** With scripts switched off, the buttons send every key and Enter in a field sends Enter. */
    @Test
    void withScriptsOffTheButtonsSendTheKeys() {
        Page page = open("/cards/update", false);
        page.locator("button[data-key='F5']").click();
        assertEquals("PAGE 2 KEY F5 CARD", info(page));
        page.locator("details.other-keys summary").click();
        page.locator("button[data-key='F9']").click();
        assertEquals("PAGE 3 KEY F9 CARD", info(page));
        assertEquals("Invalid key pressed. Please see below...", page.locator("[data-field='ERRMSG']").textContent());
        page.locator("[data-field='CARDSID']").press("Enter");
        assertEquals("PAGE 4 KEY ENTER CARD", info(page));
        page.locator("details.other-keys summary").click();
        page.locator("button[data-key='F24']").click();
        assertEquals("PAGE 5 KEY F24 CARD", info(page));
    }
}
