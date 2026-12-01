package carddemo.harness;

import com.mechanicalorchard.screentest.engine.Engine;
import com.mechanicalorchard.screentest.engine.replica.ReplicaEngine;
import com.mechanicalorchard.screentest.error.EngineException;
import com.mechanicalorchard.screentest.model.FieldSpec;
import com.mechanicalorchard.screentest.model.TableSpec;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The browser side. A field is the element carrying {@code data-field="<BMS field name>"};
 * visible labels are free text. Every key press submits the page to the server, waits for the
 * new page, and is followed by a snapshot of all fields.
 *
 * <p>What a page must provide:
 * <ul>
 *   <li>one element with {@code data-field="NAME"} for every field of the screen's map: an
 *       {@code input}, {@code select} or {@code textarea} where the user may type, any element
 *       otherwise; a field that must not be typed into is {@code readonly} or {@code disabled}
 *       or not an input; a field whose content is hidden is {@code type="password"} (inputs) or
 *       {@code hidden} or not displayed (other elements);
 *   <li>the program name in {@code data-field="PGMNAME"} and the message in
 *       {@code data-field="ERRMSG"};
 *   <li>a page that is not a mapped screen (the sign-off message) puts its text in an element
 *       with {@code data-plain-text};
 *   <li>Enter and every function key cause a full page load, also for keys the screen does not
 *       use (the original answers those with a message).
 * </ul>
 */
final class ReplicaCapturingEngine implements Engine {

    private static final double ACTION_TIMEOUT_MS = 5_000;
    private static final double PAGE_TIMEOUT_MS = 15_000;

    private static final String SNAPSHOT_SCRIPT = """
            () => {
              const fields = {};
              const duplicates = [];
              document.querySelectorAll('[data-field]').forEach(el => {
                const name = el.getAttribute('data-field');
                const input = ['INPUT', 'SELECT', 'TEXTAREA'].includes(el.tagName);
                const style = getComputedStyle(el);
                if (fields[name]) { duplicates.push(name); }
                fields[name] = [
                  input ? el.value : el.textContent,
                  input && !el.readOnly && !el.disabled,
                  input ? el.type === 'password'
                        : (el.hidden || style.display === 'none' || style.visibility === 'hidden')
                ];
              });
              const plain = document.querySelector('[data-plain-text]');
              return JSON.stringify({ fields: fields, duplicates: duplicates,
                                      plain: plain ? plain.textContent : '' });
            }
            """;

    private final ReplicaEngine delegate;

    ReplicaCapturingEngine(ReplicaEngine delegate) {
        this.delegate = delegate;
        page().setDefaultTimeout(ACTION_TIMEOUT_MS);
    }

    private Page page() {
        return delegate.getPage();
    }

    private Locator field(String label) {
        return page().locator("[data-field='" + label + "']");
    }

    @SuppressWarnings("unchecked")
    Snapshot snapshot(String action) {
        Map<String, Object> dom = (Map<String, Object>) Json.read((String) page().evaluate(SNAPSHOT_SCRIPT));
        Map<String, List<Object>> onPage = (Map<String, List<Object>>) dom.get("fields");
        List<Object> pgm = onPage.get(ScreenCatalog.SCREEN_ID_FIELD);
        String program = pgm == null ? "" : String.valueOf(pgm.get(0)).strip();
        ScreenCatalog.Screen screen = ScreenCatalog.get().screen(program);
        if (screen == null) {
            String text = String.valueOf(dom.get("plain")).lines().map(String::strip).filter(l -> !l.isEmpty())
                    .reduce((a, b) -> a + "\n" + b).orElse("");
            return new Snapshot(action, program, Map.of(), text);
        }
        Map<String, Snapshot.FieldState> fields = new LinkedHashMap<>();
        for (ScreenCatalog.Field f : screen.fields()) {
            List<Object> v = onPage.get(f.name());
            if (v == null) {
                fields.put(f.name(), Snapshot.FieldState.missing());
                continue;
            }
            boolean editable = (Boolean) v.get(1);
            fields.put(f.name(), new Snapshot.FieldState(
                    true, Values.normalize(String.valueOf(v.get(0)), editable), editable, (Boolean) v.get(2)));
        }
        for (String name : onPage.keySet()) {
            if (screen.field(name) == null) {
                fields.put(name + " (not a field of " + program + ")",
                        new Snapshot.FieldState(true, "", false, false));
            }
        }
        for (Object dup : (List<Object>) dom.get("duplicates")) {
            fields.put(dup + " (appears more than once)", new Snapshot.FieldState(true, "", false, false));
        }
        return new Snapshot(action, program, fields, "");
    }

    /** Runs a key action, waits until the server's answer has replaced the page, and records the step. */
    private void submit(String key, Runnable action) {
        load(key, action);
        StepRecorder.record(key, this::snapshot);
    }

    /** Runs a key action and waits until the server's answer has replaced the page. */
    private void load(String key, Runnable action) {
        try {
            page().evaluate("() => { window.__awaitingNewPage = true; }");
            action.run();
            long deadline = System.currentTimeMillis() + (long) PAGE_TIMEOUT_MS;
            while (true) {
                try {
                    Object stale = page().evaluate(
                            "() => window.__awaitingNewPage === true || document.readyState !== 'complete'");
                    if (Boolean.FALSE.equals(stale)) {
                        break;
                    }
                } catch (PlaywrightException navigating) {
                    // the old document is going away; ask again
                }
                if (System.currentTimeMillis() > deadline) {
                    throw new EngineException(
                            key + " did not load a new page within " + (long) PAGE_TIMEOUT_MS
                                    + " ms. Every key must be sent to the server, including keys the screen"
                                    + " does not use.",
                            null);
                }
                page().waitForTimeout(25);
            }
        } catch (PlaywrightException e) {
            throw new EngineException("Failed to press " + key + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void pressEnter() {
        submit("ENTER", () -> {
            Locator button = page().locator("button[data-key='ENTER'], button[type='submit'], input[type='submit']");
            if (button.count() > 0) {
                button.first().click();
            } else {
                page().keyboard().press("Enter");
            }
        });
    }

    @Override
    public void pressFunctionKey(int keyNumber) {
        submit("F" + keyNumber, () -> {
            if (keyNumber <= 12) {
                page().keyboard().press("F" + keyNumber);
            } else {
                page().evaluate("n => document.dispatchEvent(new KeyboardEvent('keydown',"
                        + " { key: 'F' + n, code: 'F' + n, bubbles: true, cancelable: true }))", keyNumber);
            }
        });
    }

    /**
     * Sends Clear, PA1 or PA2: posts the key to the address of the page's form with the form's
     * hidden inputs that are not fields of the screen, and no field of the screen.
     */
    void pressAttentionKey(String key) {
        submit(key, () -> page().evaluate("""
                key => {
                  const keyInput = document.querySelector("form input[name='key']");
                  const shown = keyInput ? keyInput.form : document.querySelector('form');
                  const form = document.createElement('form');
                  form.method = 'post';
                  form.action = shown ? shown.action : location.href;
                  const carry = (name, value) => {
                    const input = document.createElement('input');
                    input.type = 'hidden';
                    input.name = name;
                    input.value = value;
                    form.appendChild(input);
                  };
                  if (shown) {
                    shown.querySelectorAll("input[type='hidden'][name]:not([data-field])").forEach(h => {
                      if (h.name !== 'key') { carry(h.name, h.value); }
                    });
                  }
                  carry('key', key);
                  document.body.appendChild(form);
                  form.submit();
                }
                """, key));
    }

    /**
     * The first request of a test that starts a program with a key: the browser, holding no
     * session and showing no page, posts the form field {@code key} and nothing else to the
     * given address.
     */
    void post(String address, String key) {
        load(key, () -> page().evaluate("""
                ([address, key]) => {
                  const form = document.createElement('form');
                  form.method = 'post';
                  form.action = address;
                  const input = document.createElement('input');
                  input.type = 'hidden';
                  input.name = 'key';
                  input.value = key;
                  form.appendChild(input);
                  document.body.appendChild(form);
                  form.submit();
                }
                """, List.of(address, key)));
    }

    /** Empties a field: the page sends it back as the empty string. */
    void eraseField(String name) {
        fillField(null, name, "");
    }

    @Override
    public void fillField(FieldSpec spec, String label, String value) {
        try {
            field(label).fill(value);
        } catch (PlaywrightException e) {
            throw new EngineException("Failed to fill field '" + label + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void clearField(FieldSpec spec, String label) {
        fillField(spec, label, "");
    }

    @Override
    public String readField(FieldSpec spec, String label) {
        try {
            Locator f = field(label);
            Object v = f.evaluate(
                    "el => ['INPUT','SELECT','TEXTAREA'].includes(el.tagName) ? el.value : el.textContent");
            return v == null ? "" : String.valueOf(v).strip();
        } catch (PlaywrightException e) {
            throw new EngineException("Failed to read field '" + label + "': " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isFieldEditable(FieldSpec spec, String label) {
        try {
            return Boolean.TRUE.equals(field(label).evaluate(
                    "el => ['INPUT','SELECT','TEXTAREA'].includes(el.tagName) && !el.readOnly && !el.disabled"));
        } catch (PlaywrightException e) {
            throw new EngineException("Failed to check field '" + label + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void waitForFieldValue(FieldSpec spec, String label, String expected, Duration timeout) {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            try {
                if (readField(spec, label).equals(expected)) {
                    return;
                }
            } catch (EngineException notThereYet) {
                // keep waiting; the assertion that follows reports the final state
            }
            page().waitForTimeout(50);
        }
    }

    @Override
    public void connect() {
        delegate.connect();
    }

    @Override
    public void disconnect() {
        delegate.disconnect();
    }

    @Override
    public String readScreenId(FieldSpec screenIdField) {
        return delegate.readScreenId(screenIdField);
    }

    @Override
    public String readMessageArea(FieldSpec messageAreaField) {
        return delegate.readMessageArea(messageAreaField);
    }

    @Override
    public void waitForScreenId(FieldSpec screenIdField, String expected, Duration timeout) {
        delegate.waitForScreenId(screenIdField, expected, timeout);
    }

    @Override
    public void waitForMessageArea(FieldSpec messageAreaField, String expected, Duration timeout) {
        delegate.waitForMessageArea(messageAreaField, expected, timeout);
    }

    @Override
    public List<String> readScreenLines() {
        return delegate.readScreenLines();
    }

    @Override
    public List<Map<String, String>> parseTable(TableSpec spec) {
        return delegate.parseTable(spec);
    }

    @Override
    public void fillTableCell(TableSpec spec, int rowIndex, String column, String value) {
        delegate.fillTableCell(spec, rowIndex, column, value);
    }

    @Override
    public String normalizeValue(String value, int length) {
        return delegate.normalizeValue(value, length);
    }
}
