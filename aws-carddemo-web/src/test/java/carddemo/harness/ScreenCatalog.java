package carddemo.harness;

import com.mechanicalorchard.screentest.model.FieldSpec;
import com.mechanicalorchard.screentest.model.ScreenSpec;
import com.mechanicalorchard.screentest.registry.LayoutField;
import com.mechanicalorchard.screentest.registry.ScreenRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;

/**
 * The screens of the application as the BMS maps define them: every named field with its
 * position, length and attributes, and the transaction id of each program. Loaded from
 * {@code harness/registry.json} and {@code harness/routes.json} on the test classpath, which
 * hold what the BMS and COBOL source say.
 */
public final class ScreenCatalog {

    /** One named BMS field. Row and column are the 1-based position of the attribute byte. */
    public record Field(
            String name, int row, int col, int length, boolean protectedField, boolean dark, String initial) {

        /** True when the value is nothing but the map's underscore placeholder. */
        boolean isPlaceholder(String value) {
            return initial != null && !initial.isEmpty() && initial.chars().allMatch(c -> c == '_')
                    && value.equals(initial);
        }
    }

    /** One screen: a program and the fields of its map. */
    public record Screen(String program, List<Field> fields) {
        public Field field(String name) {
            return fields.stream().filter(f -> f.name().equals(name)).findFirst().orElse(null);
        }
    }

    public static final String SCREEN_ID_FIELD = "PGMNAME";
    public static final String MESSAGE_FIELD = "ERRMSG";

    private static ScreenCatalog instance;

    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private final Map<String, String> transactionIds = new LinkedHashMap<>();
    private final Map<String, String> urls = new LinkedHashMap<>();

    public static synchronized ScreenCatalog get() {
        if (instance == null) {
            instance = new ScreenCatalog();
        }
        return instance;
    }

    @SuppressWarnings("unchecked")
    private ScreenCatalog() {
        Map<String, Object> registry = readJson("/harness/registry.json");
        Map<String, Object> byProgram = (Map<String, Object>) registry.get("screens");
        for (Map.Entry<String, Object> e : byProgram.entrySet()) {
            Map<String, Object> screen = (Map<String, Object>) e.getValue();
            List<Field> fields = new ArrayList<>();
            for (Map<String, Object> f : (List<Map<String, Object>>) screen.get("fields")) {
                fields.add(new Field(
                        (String) f.get("name"),
                        (Integer) f.get("row"),
                        (Integer) f.get("col"),
                        (Integer) f.get("length"),
                        Boolean.TRUE.equals(f.get("protected")),
                        Boolean.TRUE.equals(f.get("dark")),
                        (String) f.get("initial")));
            }
            screens.put(e.getKey(), new Screen(e.getKey(), List.copyOf(fields)));
        }
        Map<String, Object> routes = readJson("/harness/routes.json");
        for (Map<String, Object> r : (List<Map<String, Object>>) routes.get("routes")) {
            transactionIds.put((String) r.get("program"), (String) r.get("transid"));
            urls.put((String) r.get("program"), (String) r.get("url"));
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readJson(String resource) {
        try (InputStream in = ScreenCatalog.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("missing test resource " + resource);
            }
            // JSON is a subset of YAML, so the YAML parser already on the classpath reads it.
            return (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Map<String, Screen> screens() {
        return screens;
    }

    public Screen screen(String program) {
        return screens.get(program);
    }

    /** URL of a program's screen in the web application. */
    public String url(String program) {
        return urls.get(program);
    }

    /** {@code PROGRAM:TRANSID,...} in the form the COBOL runtime's transaction map expects. */
    public String transactionMap() {
        StringBuilder sb = new StringBuilder();
        transactionIds.forEach((p, t) -> sb.append(sb.isEmpty() ? "" : ",").append(p).append(':').append(t));
        return sb.toString();
    }

    public String transactionId(String program) {
        return transactionIds.get(program);
    }

    /** The same screens in the form the screen-test library addresses fields by. */
    public ScreenRegistry toScreenRegistry() {
        ScreenRegistry.Builder builder = ScreenRegistry.builder();
        builder.layout(new ScreenSpec(Map.of(
                LayoutField.SCREEN_ID, new FieldSpec(2, 7, 8),
                LayoutField.MESSAGE_AREA, new FieldSpec(23, 1, 78))));
        for (Screen s : screens.values()) {
            Map<String, FieldSpec> specs = new LinkedHashMap<>();
            for (Field f : s.fields()) {
                FieldSpec spec = new FieldSpec(f.row(), f.col(), f.length());
                specs.put(f.name(), spec);
                if (f.name().equals(SCREEN_ID_FIELD)) {
                    specs.put(LayoutField.SCREEN_ID, spec);
                }
                if (f.name().equals(MESSAGE_FIELD)) {
                    specs.put(LayoutField.MESSAGE_AREA, spec);
                }
            }
            builder.register(s.program(), new ScreenSpec(specs));
        }
        return builder.build();
    }
}
