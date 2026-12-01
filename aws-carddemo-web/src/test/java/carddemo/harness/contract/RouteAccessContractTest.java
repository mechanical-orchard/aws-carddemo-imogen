package carddemo.harness.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Who may reach which screen. The original programs decide this themselves: some run when
 * started with no context, the others send the user to the sign-on screen, and the
 * administration screens are offered to administrators only. The web application must hold
 * to the same rule for every HTTP method, not only for pages reached through the menu.
 */
class RouteAccessContractTest extends ContractSupport {

    @TestFactory
    Stream<DynamicTest> withoutSigningOn() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            for (String method : List.of("GET", "POST", "PUT", "DELETE", "PATCH")) {
                tests.add(DynamicTest.dynamicTest(method + " " + route.url() + " (" + route.access() + ")", () -> {
                    String body = method.equals("GET") ? null : WebClient.encode(formWith(route, "ENTER", ""));
                    WebClient.Response r = client().send(method, route.url(), body);
                    assertTrue(r.status() < 500, method + " " + route.url() + " answered " + r.status());
                    if (route.open()) {
                        if (method.equals("GET")) {
                            assertEquals(200, r.status(), "an open screen is shown without signing on");
                            assertEquals(route.program(), r.program());
                        }
                        return;
                    }
                    boolean refused = leadsToSignOn(r) || (r.status() == 405 && !List.of("GET", "POST").contains(method));
                    assertTrue(refused, method + " " + route.url() + " without signing on answered " + r.status()
                            + " " + r.location() + "; expected the sign-on screen");
                    assertNull(r.program(), "no screen may be shown without signing on");
                }));
            }
        }
        return tests.stream();
    }

    @TestFactory
    Stream<DynamicTest> administrationScreensRefuseRegularUsers() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            if (!route.admin()) {
                continue;
            }
            for (String method : List.of("GET", "POST")) {
                tests.add(DynamicTest.dynamicTest(method + " " + route.url() + " as a regular user", () -> {
                    WebClient c = signedOn(USER);
                    assertTrue(c != null, "the regular user could not sign on");
                    WebClient.Response r = method.equals("GET") ? c.get(route.url())
                            : c.send("POST", route.url(), WebClient.encode(formWith(route, "ENTER", "")));
                    assertTrue(r.status() < 500, "answered " + r.status());
                    assertNotEquals(route.program(), c.follow(r).program(),
                            "a regular user reached the administration screen " + route.program());
                }));
            }
        }
        return tests.stream();
    }

    @TestFactory
    Stream<DynamicTest> signedOnUsersReachTheirScreens() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Route route : routes()) {
            if (route.program().equals("COSGN00C")) {
                continue;
            }
            tests.add(DynamicTest.dynamicTest("GET " + route.url() + " signed on", () -> {
                WebClient c = signedOn(route.admin() ? ADMIN : USER);
                assertTrue(c != null, "could not sign on");
                WebClient.Response r = c.follow(c.get(route.url()));
                assertEquals(200, r.status());
                assertTrue(r.program() != null, "a screen is shown");
            }));
        }
        return tests.stream();
    }

    @TestFactory
    Stream<DynamicTest> rootLeadsToSignOn() {
        return Stream.of(DynamicTest.dynamicTest("GET /", () -> {
            WebClient c = client();
            assertEquals("COSGN00C", c.follow(c.get("/")).program());
        }));
    }
}
