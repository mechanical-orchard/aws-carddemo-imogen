package carddemo.harness;

import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.engine.Engine;

/**
 * The terminal keys that are neither Enter nor a function key: Clear, PA1 and PA2, and Erase
 * EOF. A terminal sends nothing but the key itself with Clear, PA1 and PA2, no field of the
 * screen; Erase EOF sends nothing, it empties a field.
 *
 * <p>On the COBOL side the key is pressed on the terminal. The Java pages have no button for
 * these keys, so on the Java side the browser posts to the address of the page's form the form
 * field {@code key} ({@code CLEAR}, {@code PA1} or {@code PA2}) together with the form's hidden
 * inputs that are not fields of the screen (what the page carries for the server, such as a
 * request token), and no field of the screen. What each side shows afterwards is compared like
 * after any other key.
 */
public final class Keys {

    private Keys() {}

    public static void clear(ScreenTestContext screen) {
        press(screen, "CLEAR");
    }

    public static void pa1(ScreenTestContext screen) {
        press(screen, "PA1");
    }

    public static void pa2(ScreenTestContext screen) {
        press(screen, "PA2");
    }

    /**
     * Empties a field the way the Erase EOF key does with the cursor at the start of the field:
     * the terminal sends the field with no content, which the program receives as LOW-VALUES
     * ({@code clearField} instead overtypes the field with spaces). On the Java side the field is
     * emptied, so the page sends it back as the empty string.
     */
    public static void eraseEof(ScreenTestContext screen, String field) {
        Engine engine = screen.getEngine();
        if (engine instanceof LegacyCapturingEngine terminal) {
            terminal.eraseField(field);
        } else if (engine instanceof ReplicaCapturingEngine browser) {
            browser.eraseField(field);
        } else {
            throw new IllegalStateException("no way to erase a field on " + engine.getClass().getName());
        }
    }

    private static void press(ScreenTestContext screen, String key) {
        Engine engine = screen.getEngine();
        if (engine instanceof LegacyCapturingEngine terminal) {
            terminal.pressAttentionKey(key);
        } else if (engine instanceof ReplicaCapturingEngine browser) {
            browser.pressAttentionKey(key);
        } else {
            throw new IllegalStateException("no way to press " + key + " on " + engine.getClass().getName());
        }
    }
}
