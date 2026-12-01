package carddemo.harness;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.yaml.snakeyaml.Yaml;

/**
 * Accepted differences between the two sides. One YAML file per program or per test class
 * ({@code <PGM>.yaml} or {@code <TestClass>.yaml}, applied to the test classes whose name starts
 * with the file's name) plus an optional {@code all.yaml}. Each file is a list of entries:
 *
 * <pre>
 * - test: wrongPassword     # test method, default any
 *   step: 1                 # see below; default any
 *   screen: COSGN00C        # default any
 *   field: PASSWD           # screen difference: field name ...
 *   aspect: value           # ... and value | editable | hidden | present | screen; default any
 *   legacy: "x"             # optional: applies only while the COBOL side shows exactly this
 *   replica: "y"            # optional: applies only while the Java side shows exactly this
 *   reason: why the two sides may differ here
 * - dataset: TRANSACT       # record difference: data file ...
 *   range: 330-349          # ... and the bytes (0-based, inclusive) left out of the comparison
 *   reason: ...
 * </pre>
 *
 * An entry that lacks a reason is ignored. For every key that says "default any", leaving the key
 * out and writing {@code "*"} mean the same.
 *
 * <p>{@code step} counts the screens a test has seen: 0 is the opening screen, 1 the screen after
 * the first key, and so on. In a screen difference the entry applies to that step only, or to
 * every step when {@code step} is left out or {@code "*"}. In a record difference {@code step} is
 * not read: the data files are compared once, as the test leaves them, and the entry applies to
 * that comparison whatever {@code step} says. Such entries carry {@code step: -1}, the step
 * number under which a record difference is reported, {@code step: "*"}, or the number of the
 * test's last step, only as a note to the reader.
 *
 * <p>A bare number or range in a reason, as in {@code COACTVWC.cbl 727-735} or
 * {@code CVACT01Y.cpy 7}, is a line number in AWS's CardDemo source.
 */
final class AllowList {

    record Entry(Map<String, Object> raw, String source) {
        String str(String key) {
            Object v = raw.get(key);
            return v == null ? null : String.valueOf(v);
        }

        boolean matches(String key, String actual) {
            String want = str(key);
            return want == null || want.equals("*") || want.equals(actual);
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final List<String> ignored = new ArrayList<>();

    static AllowList forTestClass(String simpleClassName) {
        AllowList list = new AllowList();
        Path dir = Path.of(System.getProperty("carddemo.harness.allow-dir", "src/test/resources/harness/allow"));
        if (!Files.isDirectory(dir)) {
            return list;
        }
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(f -> f.getFileName().toString().endsWith(".yaml")).sorted().forEach(f -> {
                String stem = f.getFileName().toString().replace(".yaml", "");
                if (stem.equals("all")
                        || simpleClassName.toLowerCase(Locale.ROOT).startsWith(stem.toLowerCase(Locale.ROOT))) {
                    list.load(f);
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private void load(Path file) {
        try {
            Object doc = new Yaml().load(Files.readString(file));
            if (doc instanceof Map<?, ?> m && m.get("entries") != null) {
                doc = m.get("entries");
            }
            if (!(doc instanceof List<?> items)) {
                return;
            }
            for (Object item : items) {
                Map<String, Object> raw = (Map<String, Object>) item;
                Entry e = new Entry(raw, file.getFileName().toString());
                if (blank(e.str("reason"))) {
                    ignored.add(file.getFileName() + ": entry without reason ignored: " + raw);
                } else {
                    entries.add(e);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    List<String> ignored() {
        return ignored;
    }

    /** The entry that covers a screen difference, or null. */
    Entry screenDifference(String test, int step, String screen, String field, String aspect, String legacy, String replica) {
        for (Entry e : entries) {
            if (e.str("dataset") == null && e.str("field") != null
                    && e.matches("test", test) && e.matches("step", String.valueOf(step))
                    && e.matches("screen", screen) && e.matches("field", field) && e.matches("aspect", aspect)
                    && e.matches("legacy", legacy) && e.matches("replica", replica)) {
                return e;
            }
        }
        return null;
    }

    /** Whether byte {@code offset} of a record of {@code dataset} is left out of the comparison. */
    Entry maskedByte(String test, String dataset, int offset) {
        for (Entry e : entries) {
            if (dataset.equalsIgnoreCase(e.str("dataset")) && e.matches("test", test) && e.str("range") != null) {
                String[] p = e.str("range").split("-");
                int from = Integer.parseInt(p[0].trim());
                int to = Integer.parseInt(p[p.length - 1].trim());
                if (offset >= from && offset <= to) {
                    return e;
                }
            }
        }
        return null;
    }
}
