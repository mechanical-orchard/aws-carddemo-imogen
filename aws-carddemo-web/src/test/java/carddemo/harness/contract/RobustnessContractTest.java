package carddemo.harness.contract;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * No input may break a screen. A terminal could only send what the screen's fields allow; a
 * browser can send anything, so every route must answer every request with a page of its own:
 * never a server error, never the framework's default error page.
 */
class RobustnessContractTest extends ContractSupport {

    private static Map<String, Map<String, String>> payloads(Route route) {
        Map<String, Map<String, String>> p = new LinkedHashMap<>();
        p.put("empty body", Map.of());
        p.put("key only", Map.of("key", "ENTER"));
        p.put("unknown key", formWith(route, "F99", ""));
        p.put("key that is not a key", formWith(route, "<script>", "A"));
        p.put("no key", formWith(route, null, "A"));
        p.put("over-long values", formWith(route, "ENTER", "9".repeat(5000)));
        p.put("letters and symbols everywhere", formWith(route, "ENTER", "A!@#$%^&*()-+=<>\"'"));
        p.put("digits everywhere", formWith(route, "ENTER", "1"));
        p.put("negative and decimal", formWith(route, "ENTER", "-1.5"));
        p.put("characters outside Latin-1", formWith(route, "ENTER", "\u65e5\u672c\u8a9e \u03a9 \u20ac \ud83d\ude00"));
        p.put("accented characters", formWith(route, "ENTER", "\u00e9\u00fc\u00f1"));
        p.put("control characters", formWith(route, "ENTER", "a\u0000b\u0007\r\n"));
        p.put("blanks", formWith(route, "ENTER", "   "));
        for (String key : List.of("F3", "F4", "F5", "F7", "F8", "F12", "F24")) {
            p.put("valid-looking data with " + key, formWith(route, key, "1"));
        }
        p.put("unknown extra fields", Map.of("key", "ENTER", "NOSUCHFIELD", "x", "id", "1"));
        return p;
    }

    @TestFactory
    Stream<DynamicTest> everyRequestGetsAPageOfTheApplication() {
        List<DynamicTest> tests = new ArrayList<>();
        List<String> sessions = List.of("none", USER, ADMIN);
        for (Route route : routes()) {
            for (String who : sessions) {
                tests.add(DynamicTest.dynamicTest(route.url() + " as " + who, () -> {
                    List<String> broken = new ArrayList<>();
                    for (Map.Entry<String, Map<String, String>> p : payloads(route).entrySet()) {
                        WebClient c = who.equals("none") ? client() : signedOn(who);
                        assertTrue(c != null, "could not sign on as " + who);
                        check(broken, p.getKey(), c.send("POST", route.url(), WebClient.encode(p.getValue())));
                    }
                    WebClient c = who.equals("none") ? client() : signedOn(who);
                    check(broken, "GET with stray parameters", c.get(route.url() + "?x=%00&key=F5&page=-1&id=%27"));
                    assertTrue(broken.isEmpty(), route.url() + " as " + who + ": " + String.join("; ", broken));
                }));
            }
        }
        return tests.stream();
    }

    private static void check(List<String> broken, String what, WebClient.Response r) {
        if (r.status() >= 500) {
            broken.add(what + " -> " + r.status());
        } else if (r.body().contains("Whitelabel Error Page")) {
            broken.add(what + " -> default error page (" + r.status() + ")");
        }
    }

    @TestFactory
    Stream<DynamicTest> unknownPagesGetTheApplicationsErrorPage() {
        return Stream.of(DynamicTest.dynamicTest("GET /no-such-page", () -> {
            WebClient.Response r = client().get("/no-such-page-" + System.nanoTime());
            assertTrue(r.status() == 404 || r.isRedirect(), "answered " + r.status());
            assertFalse(r.body().contains("Whitelabel Error Page"), "the framework's default error page is shown");
            if (r.status() == 404) {
                assertTrue(r.body().toLowerCase().contains("<html"), "the error page is an HTML page");
            }
        }));
    }
}
