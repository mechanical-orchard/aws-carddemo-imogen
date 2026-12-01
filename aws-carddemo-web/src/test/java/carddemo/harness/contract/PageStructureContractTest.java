package carddemo.harness.contract;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * What every screen's page must have so that it is usable in a browser and comparable with
 * the original: all fields of the map, a real button for every key the program handles, hidden
 * content masked, labeled inputs, a viewport declaration, and nothing loaded from elsewhere.
 */
class PageStructureContractTest extends ContractSupport {

    private static final Pattern TAG = Pattern.compile("<(\\w+)\\b([^>]*)>");
    private static final Pattern ATTR = Pattern.compile("([\\w:-]+)\\s*=\\s*\"([^\"]*)\"");

    private static Map<String, String> attrs(String tagBody) {
        Map<String, String> a = new LinkedHashMap<>();
        Matcher m = ATTR.matcher(tagBody);
        while (m.find()) {
            a.put(m.group(1).toLowerCase(), m.group(2));
        }
        return a;
    }

    @TestFactory
    Stream<DynamicTest> everyScreenPage() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            tests.add(DynamicTest.dynamicTest(route.program() + " " + route.url(), () -> {
                WebClient c = route.open() ? client() : signedOn(route.admin() ? ADMIN : USER);
                assertTrue(c != null, "could not sign on to look at " + route.url());
                WebClient.Response r = c.follow(c.get(route.url()));
                List<String> problems = new ArrayList<>();
                if (!route.program().equals(r.program())) {
                    // some screens are entered only with a selection made elsewhere; then the page
                    // reached instead is checked by its own route
                    return;
                }
                String html = r.body();
                String lower = html.toLowerCase();
                if (!lower.contains("name=\"viewport\"")) {
                    problems.add("no viewport declaration");
                }
                if (!Pattern.compile("<html[^>]*\\blang=").matcher(lower).find()) {
                    problems.add("no lang attribute on <html>");
                }
                if (!Pattern.compile("<title>\\s*\\S").matcher(lower).find()) {
                    problems.add("empty <title>");
                }
                Matcher ext = Pattern.compile("(?:src|href|action)=\"((?:https?:)?//[^\"]+)\"").matcher(html);
                while (ext.find()) {
                    problems.add("loads or links to another site: " + ext.group(1));
                }
                if (Pattern.compile("<script(?![^>]*\\bsrc=)[^>]*>\\s*\\S", Pattern.CASE_INSENSITIVE).matcher(html).find()) {
                    problems.add("inline script");
                }
                if (Pattern.compile("\\son(click|keydown|keyup|submit|change|load)=", Pattern.CASE_INSENSITIVE).matcher(html).find()) {
                    problems.add("inline event handler");
                }
                Map<String, Map<String, String>> byField = new LinkedHashMap<>();
                Map<String, String> tagOf = new LinkedHashMap<>();
                List<String> labelFor = new ArrayList<>();
                List<String> keys = new ArrayList<>();
                List<String> focused = new ArrayList<>();
                boolean anyEditable = false;
                Matcher t = TAG.matcher(html);
                while (t.find()) {
                    Map<String, String> a = attrs(t.group(2));
                    boolean typeable = List.of("input", "select", "textarea").contains(t.group(1).toLowerCase())
                            && a.containsKey("data-field") && !"hidden".equals(a.get("type"))
                            && !t.group(2).matches("(?s).*\\b(readonly|disabled)\\b.*");
                    anyEditable |= typeable;
                    if (t.group(2).matches("(?s).*\\bautofocus\\b.*")) {
                        focused.add(typeable ? a.get("data-field") : "(an element that cannot be typed into)");
                    }
                    if (a.containsKey("data-field")) {
                        byField.put(a.get("data-field"), a);
                        tagOf.put(a.get("data-field"), t.group(1).toLowerCase());
                    }
                    if (t.group(1).equalsIgnoreCase("label") && a.containsKey("for")) {
                        labelFor.add(a.get("for"));
                    }
                    if (t.group(1).equalsIgnoreCase("button") && a.containsKey("data-key")) {
                        keys.add(a.get("data-key"));
                    }
                }
                for (Field f : route.fields()) {
                    Map<String, String> a = byField.get(f.name());
                    if (a == null) {
                        problems.add("field " + f.name() + " is not on the page");
                        continue;
                    }
                    boolean input = List.of("input", "select", "textarea").contains(tagOf.get(f.name()));
                    if (f.dark() && input && !"password".equals(a.get("type"))) {
                        problems.add("hidden field " + f.name() + " is not type=password");
                    }
                    if (input && !"hidden".equals(a.get("type"))) {
                        boolean labeled = (a.containsKey("id") && labelFor.contains(a.get("id")))
                                || a.containsKey("aria-labelledby");
                        if (!labeled) {
                            problems.add("input " + f.name() + " has no <label for> (or aria-labelledby)");
                        }
                        if (f.name().equals(a.get("aria-label"))) {
                            problems.add("input " + f.name() + " is labeled with its internal name");
                        }
                    }
                }
                if (anyEditable && (focused.size() != 1 || focused.get(0).startsWith("("))) {
                    problems.add("exactly one typeable field must carry autofocus (the original's cursor); found " + focused);
                }
                for (String key : route.keys()) {
                    if (!keys.contains(key)) {
                        problems.add("no button for " + key + " (expected <button data-key=\"" + key + "\">)");
                    }
                }
                assertTrue(problems.isEmpty(), route.program() + ": " + String.join("; ", problems));
            }));
        }
        return tests.stream();
    }

    /**
     * A field the page shows as protected must also be protected on the server: a request that
     * carries another value for it must not change what the screen shows for that field.
     */
    @TestFactory
    Stream<DynamicTest> protectedFieldsIgnoreValuesSentAnyway() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            tests.add(DynamicTest.dynamicTest(route.program() + " " + route.url(), () -> {
                WebClient c = route.open() ? client() : signedOn(route.admin() ? ADMIN : USER);
                assertTrue(c != null, "could not sign on to look at " + route.url());
                WebClient.Response page = c.follow(c.get(route.url()));
                if (!route.program().equals(page.program())) {
                    return;
                }
                Map<String, String> form = new LinkedHashMap<>();
                List<String> locked = new ArrayList<>();
                Matcher t = TAG.matcher(page.body());
                while (t.find()) {
                    Map<String, String> a = attrs(t.group(2));
                    String name = a.get("data-field");
                    if (name == null) {
                        continue;
                    }
                    boolean input = List.of("input", "select", "textarea").contains(t.group(1).toLowerCase());
                    boolean isLocked = !input || t.group(2).matches("(?s).*\\b(readonly|disabled)\\b.*");
                    if (isLocked && !name.equals("ERRMSG")) {
                        locked.add(name);
                        form.put(name, "ZZ9");
                    } else if (input) {
                        form.put(name, a.getOrDefault("value", ""));
                    }
                }
                form.put("key", "ENTER");
                WebClient.Response after = c.follow(c.post(route.url(), form));
                assertTrue(after.status() < 500, "answered " + after.status());
                if (!route.program().equals(after.program())) {
                    return;
                }
                List<String> taken = new ArrayList<>();
                for (String name : locked) {
                    if ("ZZ9".equals(after.field(name))) {
                        taken.add(name);
                    }
                }
                assertTrue(taken.isEmpty(), route.program() + " took values sent for protected fields: " + taken);
            }));
        }
        return tests.stream();
    }
}
