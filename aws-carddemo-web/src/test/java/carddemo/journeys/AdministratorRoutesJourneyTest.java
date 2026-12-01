package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.contract.WebClient;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A regular user asks for each address of the administration directly. The original offers a
 * regular user no way to the menu for administrators or to the four user screens: sign-on
 * (COSGN00C) leads such a user to the main menu (COMEN01C), whose options name none of them.
 * A browser can ask for any address, so each of the five is refused: the answer leads to the
 * main menu, shows nothing of the screen asked for, and changes no record.
 */
class AdministratorRoutesJourneyTest extends WebJourney {

    /** The menu for administrators, the list of users, and the forms that add, update and delete a user. */
    private static final List<String> ADMINISTRATION =
            List.of("/admin", "/admin/users", "/admin/users/add", "/admin/users/update", "/admin/users/delete");

    /** Each address asked for with GET leads to the main menu. */
    @Test
    void aRegularUserWhoAsksForAnAdministrationScreenIsLedToTheMainMenu() {
        Browser browser = signedOn(USER, "COMEN01C");
        Map<String, Map<String, String>> before = records();
        for (String address : ADMINISTRATION) {
            WebClient.Response answer = browser.ask(address);
            assertEquals(303, answer.status(), address);
            assertEquals("/menu", Browser.address(answer.location()), address);
            assertEquals("COMEN01C", browser.open(address).program(), address);
            assertEquals("01. Account View", browser.shown("OPTN001"), address);
            assertEquals("", browser.shown("ERRMSG"), address);
        }
        assertEquals(before, records(), "no record changed");
    }

    /**
     * Each address posted to with Enter and with F5, the key that saves on the update form and
     * deletes on the delete form, leads to the main menu as well, and no user is added, changed
     * or deleted.
     */
    @Test
    void aRegularUserWhoPostsToAnAdministrationScreenChangesNothing() {
        Browser browser = signedOn(USER, "COMEN01C");
        Map<String, Map<String, String>> before = records();
        for (String address : ADMINISTRATION) {
            for (String key : List.of("ENTER", "F5")) {
                WebClient.Response answer = browser.post(address, Map.of("key", key, "OPTION", "01",
                        "USRIDIN", "USER0002", "USERID", "NEWUSER1", "FNAME", "NEW", "LNAME", "USER",
                        "PASSWD", "PASSWORD", "USRTYPE", "A"));
                assertEquals(303, answer.status(), key + " " + address);
                assertEquals("/menu", Browser.address(answer.location()), key + " " + address);
            }
        }
        assertEquals(before, records(), "no record changed");
        assertEquals("COMEN01C", browser.open("/menu").program(), "the user is still signed on as before");
    }
}
