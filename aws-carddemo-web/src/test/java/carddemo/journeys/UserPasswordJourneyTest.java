package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The password of a user is written into no page. On the terminal the password fields of the
 * sign-on screen (COSGN00C), the add form (COUSR01C) and the update form (COUSR02C) are dark;
 * a browser shows the source of a page to whoever asks, so the life of a user is walked once
 * more and every page along the way is searched for the passwords typed and stored: the menu
 * for administrators (COADM01C), the list (COUSR00C), the three forms (the delete form is
 * COUSR03C), and the main menu (COMEN01C) of the new user.
 */
class UserPasswordJourneyTest extends WebJourney {

    private static final String NEW_USER = "JOURNEY1";
    private static final String FIRST_PASSWORD = "XQ7#FRST";
    private static final String SECOND_PASSWORD = "ZK9#SCND";

    private final List<String> pages = new ArrayList<>();

    /** Keeps the source of the page showing and asserts the screen it shows. */
    private Browser on(Browser browser, String program) {
        assertEquals(program, browser.program());
        pages.add(browser.page().body());
        return browser;
    }

    /**
     * The user is added with a password, refused once for a missing last name with the password
     * typed, listed, fetched on the update form, saved there with a second password, signs on
     * with it, is refused with the first, and is fetched on the delete form and deleted. None of
     * the pages holds either password, nor the password of the administrator.
     */
    @Test
    void noPageOfTheLifeOfAUserHoldsAPassword() {
        Browser admin = on(signedOn(ADMIN, "COADM01C"), "COADM01C");
        on(admin.press("ENTER", "OPTION", "02"), "COUSR01C");
        on(admin.press("ENTER", "FNAME", "JOAN", "LNAME", "", "USERID", NEW_USER, "PASSWD", FIRST_PASSWORD,
                "USRTYPE", "U"), "COUSR01C");
        assertEquals("Last Name can NOT be empty...", admin.shown("ERRMSG"));
        on(admin.press("ENTER", "FNAME", "JOAN", "LNAME", "TRAVELLER", "USERID", NEW_USER, "PASSWD", FIRST_PASSWORD,
                "USRTYPE", "U"), "COUSR01C");
        assertEquals("User JOURNEY1 has been added ...", admin.shown("ERRMSG"));

        on(admin.press("F3"), "COADM01C");
        on(admin.press("ENTER", "OPTION", "01"), "COUSR00C");
        assertEquals(NEW_USER, admin.shown("USRID06"));
        on(admin.press("ENTER", "SEL0006", "U"), "COUSR02C");
        assertEquals(NEW_USER, admin.shown("USRIDIN"));
        assertEquals("TRAVELLER", admin.shown("LNAME"));
        on(admin.press("F5", "PASSWD", SECOND_PASSWORD), "COUSR02C");
        assertEquals("User JOURNEY1 has been updated ...", admin.shown("ERRMSG"));

        Browser user = on(browser().open(SIGN_ON), "COSGN00C");
        on(user.press("ENTER", "USERID", NEW_USER, "PASSWD", FIRST_PASSWORD), "COSGN00C");
        assertEquals("Wrong Password. Try again ...", user.shown("ERRMSG"));
        on(user.press("ENTER", "USERID", NEW_USER, "PASSWD", SECOND_PASSWORD), "COMEN01C");

        on(admin.press("F3"), "COUSR00C");
        on(admin.press("ENTER", "SEL0006", "D"), "COUSR03C");
        assertEquals(NEW_USER, admin.shown("USRIDIN"));
        on(admin.press("F5"), "COUSR03C");
        assertEquals("User JOURNEY1 has been deleted ...", admin.shown("ERRMSG"));

        assertEquals(14, pages.size());
        for (String page : pages) {
            assertFalse(page.contains(FIRST_PASSWORD), "a page holds the first password");
            assertFalse(page.contains(SECOND_PASSWORD), "a page holds the second password");
            assertFalse(page.contains("XQ7#"), "a page holds the start of the first password");
            assertFalse(page.contains(PASSWORD), "a page holds the password of the administrator");
        }
    }
}
