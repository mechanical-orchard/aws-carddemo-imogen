package carddemo.web.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

/**
 * Checks a screen against its BMS map, for the tests of any screen. Two checks:
 *
 * <ul>
 *   <li>{@link #assertForm}: the fields a screen's form declares are the fields of the map, each
 *       with the map's length, protection, hidden attribute, initial cursor, initial content and
 *       justification: {@code JUSTIFY=(RIGHT)} is declared right-justified, {@code NUM} with no
 *       {@code JUSTIFY} is declared numeric. The header fields and the message line belong to
 *       the shared layout and are not declared.
 *   <li>{@link #assertPage}: a rendered page shows every field of the map exactly once and
 *       every literal of the map as text.
 * </ul>
 *
 * The map definitions are those the screen tests run on ({@code harness/registry.json}).
 */
public final class MapConformance {

    private static final Set<String> LAYOUT_FIELDS =
            Set.of("TRNNAME", "TITLE01", "TITLE02", "CURDATE", "CURTIME", "PGMNAME", "ERRMSG");

    private MapConformance() {}

    /** Fails with every difference between the form's fields and the fields of the program's map. */
    public static void assertForm(String program, List<Field> form) {
        assertEquals(List.of(), formProblems(program, form), program + " form against its BMS map");
    }

    /** Fails with every field or literal of the program's map that the rendered page does not show properly. */
    public static void assertPage(String program, String html) {
        assertEquals(List.of(), pageProblems(program, html), program + " page against its BMS map");
    }

    /** The differences between the form's fields and the fields of the program's map. */
    @SuppressWarnings("unchecked")
    public static List<String> formProblems(String program, List<Field> form) {
        List<String> problems = new ArrayList<>();
        Map<String, Field> declared = new LinkedHashMap<>();
        for (Field f : form) {
            if (declared.put(f.getName(), f) != null) {
                problems.add(f.getName() + " is declared twice");
            }
        }
        for (Map<String, Object> f : (List<Map<String, Object>>) map(program).get("fields")) {
            String name = (String) f.get("name");
            Field field = declared.remove(name);
            if (LAYOUT_FIELDS.contains(name)) {
                if (field != null) {
                    problems.add(name + " belongs to the shared layout and is not declared in a form");
                }
                continue;
            }
            if (field == null) {
                problems.add(name + " of the map is not declared");
                continue;
            }
            List<String> justify = f.get("justify") == null ? List.of() : (List<String>) f.get("justify");
            boolean right = justify.contains("RIGHT");
            boolean numeric = justify.isEmpty() && Boolean.TRUE.equals(f.get("numeric"));
            String initial = f.get("initial") == null ? "" : ((String) f.get("initial")).stripTrailing();
            differs(problems, name, "length", f.get("length"), field.getLength());
            differs(problems, name, "protected", f.get("protected"), field.isProtectedAsDeclared());
            differs(problems, name, "dark", f.get("dark"), field.isDark());
            differs(problems, name, "initial cursor", f.get("ic"), field.isInitialCursor());
            differs(problems, name, "right-justified", right, field.isRightJustified());
            differs(problems, name, "numeric without JUSTIFY", numeric, field.isNumericAsDeclared());
            differs(problems, name, "initial content", initial, field.initialContent().stripTrailing());
        }
        declared.keySet().forEach(name -> problems.add(name + " is declared but is not a field of the map"));
        return problems;
    }

    /** The fields and literals of the program's map that the rendered page does not show properly. */
    @SuppressWarnings("unchecked")
    public static List<String> pageProblems(String program, String html) {
        List<String> problems = new ArrayList<>();
        Map<String, Integer> onPage = new LinkedHashMap<>();
        Matcher tag = Pattern.compile("<\\w+\\b[^>]*\\bdata-field=\"([^\"]*)\"[^>]*>").matcher(html);
        while (tag.find()) {
            onPage.merge(tag.group(1), 1, Integer::sum);
        }
        for (Map<String, Object> f : (List<Map<String, Object>>) map(program).get("fields")) {
            Integer times = onPage.remove((String) f.get("name"));
            if (times == null) {
                problems.add("field " + f.get("name") + " is not on the page");
            } else if (times > 1) {
                problems.add("field " + f.get("name") + " is on the page " + times + " times");
            }
        }
        onPage.keySet().forEach(name -> problems.add("field " + name + " on the page is not a field of the map"));
        String text = collapse(html.replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " ")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&"));
        for (Map<String, Object> literal : (List<Map<String, Object>>) map(program).get("literals")) {
            String wanted = collapse((String) literal.get("text"));
            if (!wanted.isEmpty() && !text.contains(wanted)) {
                problems.add("literal '" + literal.get("text") + "' of the map is not on the page");
            }
        }
        return problems;
    }

    private static void differs(List<String> problems, String name, String what, Object map, Object form) {
        if (!String.valueOf(map).equals(String.valueOf(form))) {
            problems.add(name + ": " + what + " is " + map + " in the map, " + form + " in the form");
        }
    }

    private static String collapse(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(String program) {
        try (InputStream in = MapConformance.class.getResourceAsStream("/harness/registry.json")) {
            Map<String, Object> registry = (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Map<String, Object> screen = (Map<String, Object>) ((Map<String, Object>) registry.get("screens")).get(program);
            if (screen == null) {
                throw new IllegalArgumentException("no BMS map for program " + program);
            }
            return screen;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
