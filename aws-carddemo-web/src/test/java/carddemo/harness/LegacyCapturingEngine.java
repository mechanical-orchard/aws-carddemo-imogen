package carddemo.harness;

import com.bytezone.dm3270.display.Field;
import com.mechanicalorchard.screentest.engine.Engine;
import com.mechanicalorchard.screentest.engine.legacy.LegacyEngine;
import com.mechanicalorchard.screentest.model.FieldSpec;
import com.mechanicalorchard.screentest.model.TableSpec;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The 3270 side: every key press is followed by a snapshot of the terminal screen. */
final class LegacyCapturingEngine implements Engine {

    private static final int COLS = 80;

    private final LegacyEngine delegate;

    LegacyCapturingEngine(LegacyEngine delegate) {
        this.delegate = delegate;
    }

    Snapshot snapshot(String action) {
        List<String> lines = delegate.readScreenLines();
        ScreenCatalog.Screen screen = identify(lines);
        if (screen == null) {
            String text = lines.stream().map(l -> l.replace('\0', ' ').strip()).filter(l -> !l.isEmpty())
                    .collect(Collectors.joining("\n"));
            return new Snapshot(action, "", Map.of(), text);
        }
        List<Field> terminalFields = delegate.getTerminalClient().getFields();
        Map<String, Snapshot.FieldState> fields = new LinkedHashMap<>();
        for (ScreenCatalog.Field f : screen.fields()) {
            int dataPos = (f.row() - 1) * COLS + f.col();
            Field tf = terminalFields.stream().filter(x -> x.contains(dataPos)).findFirst().orElse(null);
            boolean editable = tf != null && tf.isUnprotected();
            boolean hidden = tf != null && tf.isHidden();
            String raw = cut(lines, f);
            String value = Values.normalize(raw, editable);
            if (f.isPlaceholder(value)) {
                value = "";
            }
            fields.put(f.name(), new Snapshot.FieldState(true, value, editable, hidden));
        }
        return new Snapshot(action, screen.program(), fields, "");
    }

    private static String cut(List<String> lines, ScreenCatalog.Field f) {
        String flat = String.join("", lines);
        int start = (f.row() - 1) * COLS + f.col();
        int end = Math.min(start + f.length(), flat.length());
        return start < flat.length() ? flat.substring(start, end) : "";
    }

    private static ScreenCatalog.Screen identify(List<String> lines) {
        for (ScreenCatalog.Screen s : ScreenCatalog.get().screens().values()) {
            ScreenCatalog.Field id = s.field(ScreenCatalog.SCREEN_ID_FIELD);
            if (id != null && cut(lines, id).replace('\0', ' ').strip().equals(s.program())) {
                return s;
            }
        }
        return null;
    }

    @Override
    public void pressEnter() {
        delegate.pressEnter();
        StepRecorder.record("ENTER", this::snapshot);
    }

    @Override
    public void pressFunctionKey(int keyNumber) {
        delegate.pressFunctionKey(keyNumber);
        StepRecorder.record("F" + keyNumber, this::snapshot);
    }

    /** Presses Clear, PA1 or PA2. */
    void pressAttentionKey(String key) {
        send(key);
        StepRecorder.record(key, this::snapshot);
    }

    /** Presses a key by name (ENTER, F1 to F24, CLEAR, PA1, PA2) without recording a step. */
    void send(String key) {
        switch (key) {
            case "ENTER" -> delegate.pressEnter();
            case "CLEAR" -> delegate.sendAIDAndWait((byte) 0x6D);
            case "PA1" -> delegate.sendAIDAndWait((byte) 0x6C);
            case "PA2" -> delegate.sendAIDAndWait((byte) 0x6E);
            default -> delegate.pressFunctionKey(Integer.parseInt(key.substring(1)));
        }
    }

    /**
     * Empties a field the way the Erase EOF key does at the start of the field: every position
     * becomes a null and the field counts as changed, so the program receives it with no content.
     */
    void eraseField(String name) {
        List<String> lines = delegate.readScreenLines();
        ScreenCatalog.Screen screen = identify(lines);
        ScreenCatalog.Field f = screen == null ? null : screen.field(name);
        if (f == null) {
            throw new IllegalArgumentException("no field " + name + " on the screen that is showing");
        }
        int dataPos = (f.row() - 1) * COLS + f.col();
        Field tf = delegate.getTerminalClient().getFields().stream()
                .filter(x -> x.contains(dataPos)).findFirst().orElse(null);
        if (tf == null || !tf.isUnprotected()) {
            throw new IllegalStateException("field " + name + " cannot be typed into");
        }
        tf.erase();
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
    public void fillField(FieldSpec spec, String label, String value) {
        delegate.fillField(spec, label, value);
    }

    @Override
    public String readField(FieldSpec spec, String label) {
        return delegate.readField(spec, label);
    }

    @Override
    public void clearField(FieldSpec spec, String label) {
        delegate.clearField(spec, label);
    }

    @Override
    public boolean isFieldEditable(FieldSpec spec, String label) {
        return delegate.isFieldEditable(spec, label);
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
    public void waitForFieldValue(FieldSpec spec, String label, String expected, Duration timeout) {
        delegate.waitForFieldValue(spec, label, expected, timeout);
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
