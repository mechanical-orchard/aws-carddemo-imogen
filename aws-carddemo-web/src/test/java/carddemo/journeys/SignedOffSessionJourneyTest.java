package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.contract.WebClient;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * After signing off, the cookie of the session that ended opens nothing. At a terminal the
 * session is the terminal; in a browser it is a cookie, and a copy of it kept from before the
 * sign-off must be as good as none: the menus answer it as they answer a request with nobody
 * signed on, by leading to the sign-on screen (COSGN00C).
 *
 * <p>F3 on a menu (COMEN01C, COADM01C) transfers to the sign-on program with nothing carried
 * over, which shows its screen anew; F3 there sends 'Thank you for using CardDemo
 * application...' and ends the conversation.
 */
class SignedOffSessionJourneyTest extends WebJourney {

    /** Signs a user on, leaves through the menu and the sign-on screen, and asks for the menu with the cookie kept. */
    private static void signOffAndComeBack(String userId, String menu, String menuAddress) {
        Browser browser = signedOn(userId, menu);
        Map<String, String> kept = browser.cookies();
        assertFalse(kept.isEmpty(), "signing on gave the browser a cookie");
        assertEquals(menu, browserWith(kept).open(menuAddress).program(), "while signed on, the cookie opens the menu");

        browser.press("F3");
        assertEquals("COSGN00C", browser.program(), "F3 on the menu leads to the sign-on screen");
        assertEquals("", browser.shown("USERID"));
        assertEquals("", browser.shown("ERRMSG"));

        browser.press("F3");
        assertNull(browser.program(), "F3 on the sign-on screen leaves no screen");
        assertTrue(browser.page().body().contains("Thank you for using CardDemo application..."),
                "the sign-off text is shown");

        WebClient.Response answer = browserWith(kept).ask(menuAddress);
        assertEquals(303, answer.status(), "the menu asked for with the cookie of the session that ended");
        assertEquals(SIGN_ON, Browser.address(answer.location()));
        assertEquals("COSGN00C", browserWith(kept).open(menuAddress).program());
    }

    /** A regular user signs on, signs off, and the old cookie no longer opens the main menu. */
    @Test
    void theCookieOfARegularUserWhoSignedOffOpensNothing() {
        signOffAndComeBack(USER, "COMEN01C", "/menu");
    }

    /** An administrator signs on, signs off, and the old cookie no longer opens the menu for administrators. */
    @Test
    void theCookieOfAnAdministratorWhoSignedOffOpensNothing() {
        signOffAndComeBack(ADMIN, "COADM01C", "/admin");
    }
}
