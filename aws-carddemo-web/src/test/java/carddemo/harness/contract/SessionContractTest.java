package carddemo.harness.contract;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Sessions. On the mainframe the terminal is the session; on the web a cookie stands for it, so
 * it must be issued afresh at sign-on, travel only as a cookie, and stop working after exit.
 */
class SessionContractTest extends ContractSupport {

    /** A screen that a regular user reaches only after signing on. */
    private static Route anySignedOnRoute() {
        return routes().stream().filter(r -> !r.open() && !r.admin()).findFirst().orElseThrow();
    }

    @Test
    void signOnIssuesANewSessionId() {
        WebClient c = client();
        Route signOn = route("COSGN00C");
        c.get(signOn.url());
        c.post(signOn.url(), Map.of("key", "ENTER", "USERID", USER, "PASSWD", "WRONG"));
        Map<String, String> before = Map.copyOf(c.cookies());
        c.follow(c.post(signOn.url(), Map.of("key", "ENTER", "USERID", USER, "PASSWD", PASSWORD)));
        assertFalse(c.cookies().isEmpty(), "signing on sets a session cookie");
        for (Map.Entry<String, String> e : before.entrySet()) {
            if (e.getKey().toUpperCase().contains("SESSION")) {
                assertNotEquals(e.getValue(), c.cookies().get(e.getKey()),
                        "the session id from before sign-on is still in use after it");
            }
        }
    }

    @Test
    void theSessionIdNeverAppearsInAUrl() {
        WebClient c = client();
        Route signOn = route("COSGN00C");
        WebClient.Response first = c.get(signOn.url());
        WebClient.Response posted = c.post(signOn.url(), Map.of("key", "ENTER", "USERID", USER, "PASSWD", PASSWORD));
        WebClient.Response landed = c.follow(posted);
        for (WebClient.Response r : List.of(first, posted, landed)) {
            assertFalse(r.location().toLowerCase().contains("jsessionid"), "session id in a redirect: " + r.location());
            assertFalse(r.body().toLowerCase().contains(";jsessionid="), "session id in a link or form action");
        }
    }

    @Test
    void theSessionCookieIsNotReadableByScripts() {
        WebClient c = client();
        Route signOn = route("COSGN00C");
        WebClient.Response r = c.post(signOn.url(), Map.of("key", "ENTER", "USERID", USER, "PASSWD", PASSWORD));
        List<String> set = r.headers().getOrDefault("set-cookie", List.of());
        for (String cookie : set) {
            if (cookie.toUpperCase().contains("SESSION")) {
                assertTrue(cookie.toLowerCase().contains("httponly"), "session cookie without HttpOnly: " + cookie);
            }
        }
    }

    @Test
    void exitEndsTheSession() {
        Route inside = anySignedOnRoute();
        WebClient c = signedOn(USER);
        assertNotNull(c, "the regular user could not sign on");
        assertNotNull(c.follow(c.get(inside.url())).program(), "signed on, the screen is shown");
        // Leave with F3 on the menu, then F3 on the sign-on screen.
        c.follow(c.post(route("COMEN01C").url(), Map.of("key", "F3")));
        c.follow(c.post(route("COSGN00C").url(), Map.of("key", "F3")));
        WebClient.Response after = c.get(inside.url());
        assertTrue(leadsToSignOn(after), "after exit the old session still opens " + inside.url() + " (" + after.status() + ")");
    }

    @Test
    void aFailedSignOnGrantsNothing() {
        Route inside = anySignedOnRoute();
        WebClient c = client();
        c.post(route("COSGN00C").url(), Map.of("key", "ENTER", "USERID", USER, "PASSWD", "WRONG"));
        assertTrue(leadsToSignOn(c.get(inside.url())), "a failed sign-on opened " + inside.url());
    }
}
