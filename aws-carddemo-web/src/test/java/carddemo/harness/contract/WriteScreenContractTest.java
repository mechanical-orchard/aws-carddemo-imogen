package carddemo.harness.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.yaml.snakeyaml.Yaml;

/**
 * Screens that add, change or remove records. On a terminal one user edits one record at a time
 * and cannot alter what the screen protects; a browser has several tabs and can post anything.
 * Each such screen describes itself in {@code harness/contract/<PROGRAM>.yaml} on the test class
 * path, run on the CardDemo sample data:
 *
 * <pre>
 * record_file: USRSEC            # data file the screen writes
 * record_a: "USER0002"           # key (as text) of the record the save below writes
 * record_b: "USER0003"           # another existing record; leave out for screens that only add
 * key_fields: [USRIDIN]          # fields that identify the record being edited; leave out when none
 * key_value_b: "USER0003"        # what key_fields would hold for record_b (default: record_b)
 * load_a: [{USRIDIN: USER0002, key: ENTER}]    # posts that bring record_a up (empty when adding)
 * load_b: [{USRIDIN: USER0003, key: ENTER}]    # the same for record_b
 * save:   [{FNAME: Changed, key: F5}]          # posts that save, continuing from load_a; fields
 *                                              # not named are sent as the page shows them
 * success: "has been updated"                  # text of the message after the save
 * error: {post: {USRIDIN: "", key: ENTER}, message: "can NOT be empty"}   # a refused request
 * </pre>
 *
 * Checked: the save changes record_a and its message is marked {@code
 * data-message-kind="success"}; the refused request's message is marked {@code "error"}; with
 * record_a open in one tab and record_b opened afterwards in another, saving the first tab does
 * not touch record_b; a save whose key fields were altered to record_b's does not touch record_b.
 */
class WriteScreenContractTest extends ContractSupport {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> declaration(String program) {
        try (InputStream in = WriteScreenContractTest.class.getResourceAsStream("/harness/contract/" + program + ".yaml")) {
            return in == null ? null
                    : (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> pageForm(WebClient.Response page) {
        Map<String, String> form = new LinkedHashMap<>();
        Matcher t = Pattern.compile("<(input|select|textarea)\\b([^>]*)>").matcher(page.body());
        while (t.find()) {
            Matcher n = Pattern.compile("\\bname=\"([^\"]*)\"").matcher(t.group(2));
            Matcher v = Pattern.compile("\\bvalue=\"([^\"]*)\"").matcher(t.group(2));
            if (n.find()) {
                form.put(n.group(1), v.find() ? v.group(1).replace("&amp;", "&").replace("&quot;", "\"")
                        .replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'") : "");
            }
        }
        return form;
    }

    @SuppressWarnings("unchecked")
    private static WebClient.Response play(WebClient c, Route route, WebClient.Response page, Object steps,
            Map<String, String> override) {
        if (steps == null) {
            return page;
        }
        for (Map<String, Object> step : (List<Map<String, Object>>) steps) {
            Map<String, String> form = pageForm(page);
            step.forEach((k, v) -> form.put(k, String.valueOf(v)));
            form.putAll(override);
            page = c.follow(c.send("POST", route.url(), WebClient.encode(form)));
            assertTrue(page.status() < 500, route.url() + " answered " + page.status());
        }
        return page;
    }

    private static String record(Map<String, Object> d, String keyText) {
        if (keyText == null) {
            return null;
        }
        Map<String, String> file = records().getOrDefault(String.valueOf(d.get("record_file")), Map.of());
        String prefix = HexFormat.of().formatHex(keyText.getBytes(StandardCharsets.ISO_8859_1));
        return file.entrySet().stream().filter(e -> e.getKey().startsWith(prefix)).map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }

    private static String messageKind(WebClient.Response page) {
        Matcher m = Pattern.compile("<\\w+\\b[^>]*data-field=\"ERRMSG\"[^>]*>").matcher(page.body());
        if (!m.find()) {
            return null;
        }
        Matcher k = Pattern.compile("data-message-kind=\"([^\"]*)\"").matcher(m.group());
        return k.find() ? k.group(1) : null;
    }

    private static WebClient open(Route route) {
        WebClient c = signedOn(route.admin() ? ADMIN : USER);
        assertTrue(c != null, "could not sign on");
        return c;
    }

    private static String str(Map<String, Object> d, String key) {
        return d.get(key) == null ? null : String.valueOf(d.get(key));
    }

    @TestFactory
    @SuppressWarnings("unchecked")
    Stream<DynamicTest> screensThatWriteRecords() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            if (!route.writesRecords()) {
                continue;
            }
            Map<String, Object> d = declaration(route.program());
            if (d == null) {
                tests.add(DynamicTest.dynamicTest(route.program() + " describes its save", () -> fail(
                        route.program() + " writes records but has no src/test/resources/harness/contract/"
                                + route.program() + ".yaml")));
                continue;
            }
            String a = str(d, "record_a");
            String b = str(d, "record_b");
            tests.add(DynamicTest.dynamicTest(route.program() + " saves and says so as a success", () -> {
                reseed();
                WebClient c = open(route);
                String before = record(d, a);
                WebClient.Response page = play(c, route, c.follow(c.get(route.url())), d.get("load_a"), Map.of());
                page = play(c, route, page, d.get("save"), Map.of());
                assertTrue(String.valueOf(page.field("ERRMSG")).contains(str(d, "success")),
                        "message after the save: " + page.field("ERRMSG"));
                assertEquals("success", messageKind(page), "the message after a save is marked as a success");
                assertNotEquals(before, record(d, a), "the save did not change record " + a);
            }));
            if (d.get("error") != null) {
                tests.add(DynamicTest.dynamicTest(route.program() + " marks a refusal as an error", () -> {
                    reseed();
                    WebClient c = open(route);
                    Map<String, Object> err = (Map<String, Object>) d.get("error");
                    WebClient.Response page = play(c, route, c.follow(c.get(route.url())), List.of(err.get("post")), Map.of());
                    assertTrue(String.valueOf(page.field("ERRMSG")).contains(String.valueOf(err.get("message"))),
                            "message: " + page.field("ERRMSG"));
                    assertEquals("error", messageKind(page), "a refusal is marked as an error");
                }));
            }
            if (b == null) {
                continue;
            }
            tests.add(DynamicTest.dynamicTest(route.program() + " with two tabs", () -> {
                reseed();
                WebClient c = open(route);
                WebClient.Response tabA = play(c, route, c.follow(c.get(route.url())), d.get("load_a"), Map.of());
                play(c, route, c.follow(c.get(route.url())), d.get("load_b"), Map.of());
                String beforeB = record(d, b);
                play(c, route, tabA, d.get("save"), Map.of());
                assertEquals(beforeB, record(d, b), "saving the tab that shows " + a + " changed record " + b);
            }));
            if (d.get("key_fields") != null) {
                tests.add(DynamicTest.dynamicTest(route.program() + " refuses a save for another key", () -> {
                    reseed();
                    WebClient c = open(route);
                    WebClient.Response page = play(c, route, c.follow(c.get(route.url())), d.get("load_a"), Map.of());
                    String beforeB = record(d, b);
                    Map<String, String> override = new LinkedHashMap<>();
                    String other = d.get("key_value_b") == null ? b : str(d, "key_value_b");
                    for (String f : (List<String>) d.get("key_fields")) {
                        override.put(f, other);
                    }
                    play(c, route, page, d.get("save"), override);
                    assertEquals(beforeB, record(d, b),
                            "a save posted with the key of " + b + " while " + a + " was open changed record " + b);
                }));
            }
        }
        return tests.stream();
    }
}
