package carddemo.harness;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What one side shows after one step of a test: which screen, and for every field of that
 * screen its value, whether it can be typed into, and whether its content is hidden.
 *
 * @param action the step that led here ({@code connect}, {@code ENTER}, {@code F3}, ...)
 * @param screen the program whose screen is showing, or empty when the page is not a mapped screen
 * @param fields the fields of that screen by name
 * @param text the visible text when the page is not a mapped screen (for example the sign-off
 *     message), otherwise empty
 */
public record Snapshot(String action, String screen, Map<String, FieldState> fields, String text) {

    /** One field as one side shows it. */
    public record FieldState(boolean present, String value, boolean editable, boolean hidden) {
        static FieldState missing() {
            return new FieldState(false, "", false, false);
        }
    }

    Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("action", action);
        m.put("screen", screen);
        m.put("text", text);
        Map<String, Object> fs = new LinkedHashMap<>();
        fields.forEach((name, f) -> fs.put(name, List.of(f.present(), f.value(), f.editable(), f.hidden())));
        m.put("fields", fs);
        return m;
    }

    @SuppressWarnings("unchecked")
    static Snapshot fromMap(Map<String, Object> m) {
        Map<String, FieldState> fs = new LinkedHashMap<>();
        ((Map<String, List<Object>>) m.get("fields")).forEach((name, v) -> fs.put(name, new FieldState(
                (Boolean) v.get(0), String.valueOf(v.get(1)), (Boolean) v.get(2), (Boolean) v.get(3))));
        return new Snapshot((String) m.get("action"), (String) m.get("screen"), fs, (String) m.get("text"));
    }
}
