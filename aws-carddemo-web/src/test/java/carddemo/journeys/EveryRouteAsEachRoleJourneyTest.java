package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Every address of the application asked for directly by a signed-on regular user and by a
 * signed-on administrator, each screen then asked for the first record of the sample data
 * that suits it. At a terminal a user reaches only what the menu of the user's type offers;
 * a browser can ask for any address, and the answer depends on the role as the original's
 * menus make it: the five administration screens (COADM01C, COUSR00C, COUSR01C, COUSR02C,
 * COUSR03C) are shown to an administrator and lead a regular user to the main menu, and every
 * other screen is shown to both. No answer is an error page, and nothing is written.
 */
class EveryRouteAsEachRoleJourneyTest extends WebJourney {

    /** Asks for an address and asserts the screen it shows: a page of the application, no error page. */
    private static void arrive(Browser browser, String address, String program) {
        browser.open(address);
        assertEquals(200, browser.page().status(), address);
        assertEquals(program, browser.program(), address);
        assertFalse(browser.page().body().contains("data-plain-text"), address + " shows a page that is no screen");
        assertNotNull(browser.shown("ERRMSG"), address + " has a message line");
    }

    /** The twelve screens every signed-on user is shown, each with its first record of the sample data. */
    private static void walkTheScreensOpenToBoth(Browser browser) {
        arrive(browser, "/accounts/view", "COACTVWC");
        browser.press("ENTER", "ACCTSID", "00000000001");
        assertEquals("COACTVWC", browser.program());
        assertEquals("Immanuel", browser.shown("ACSFNAM"));
        assertEquals("+        194.00", browser.shown("ACURBAL"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/accounts/update", "COACTUPC");
        browser.press("ENTER", "ACCTSID", "00000000001");
        assertEquals("COACTUPC", browser.program());
        assertEquals("Immanuel", browser.shown("ACSFNAM"));
        assertEquals("Update account details presented above.", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/cards", "COCRDLIC");
        assertEquals("1", browser.shown("PAGENO"));
        assertEquals("0500024453765740", browser.shown("CRDNUM1"));
        assertEquals("00000000050", browser.shown("ACCTNO1"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/cards/view", "COCRDSLC");
        browser.press("ENTER", "ACCTSID", "00000000050", "CARDSID", "0500024453765740");
        assertEquals("COCRDSLC", browser.program());
        assertEquals("Aniya Von", browser.shown("CRDNAME"));
        assertEquals("Displaying requested details", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/cards/update", "COCRDUPC");
        browser.press("ENTER", "ACCTSID", "00000000050", "CARDSID", "0500024453765740");
        assertEquals("COCRDUPC", browser.program());
        assertEquals("ANIYA VON", browser.shown("CRDNAME"));
        assertEquals("Details of selected card shown above", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/transactions", "COTRN00C");
        assertEquals("00000001", browser.shown("PAGENUM"));
        assertEquals("0000000000683580", browser.shown("TRNID01"));
        assertEquals("+00000504.77", browser.shown("TAMT001"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/transactions/view", "COTRN01C");
        browser.press("ENTER", "TRNIDIN", "0000000000683580");
        assertEquals("COTRN01C", browser.program());
        assertEquals("Purchase at Abshire-Lowe", browser.shown("TDESC"));
        assertEquals("+00000504.77", browser.shown("TRNAMT"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/transactions/add", "COTRN02C");
        browser.press("ENTER", "ACTIDIN", "00000000001");
        assertEquals("COTRN02C", browser.program());
        assertEquals("9680294154603697", browser.shown("CARDNIN"));
        assertEquals("Type CD can NOT be empty...", browser.shown("ERRMSG"));

        arrive(browser, "/reports", "CORPT00C");
        browser.press("ENTER", "MONTHLY", "X");
        assertEquals("CORPT00C", browser.program());
        assertEquals("Please confirm to print the Monthly report...", browser.shown("ERRMSG"));

        arrive(browser, "/bill-payment", "COBIL00C");
        browser.press("ENTER", "ACTIDIN", "00000000001");
        assertEquals("COBIL00C", browser.program());
        assertEquals("+0000000194.00", browser.shown("CURBAL"));
        assertEquals("Confirm to make a bill payment...", browser.shown("ERRMSG"));

        arrive(browser, "/menu", "COMEN01C");
        assertEquals("01. Account View", browser.shown("OPTN001"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/signon", "COSGN00C");
        assertEquals("", browser.shown("USERID"));
        assertEquals("", browser.shown("ERRMSG"));
    }

    /**
     * USER0001 is shown the twelve screens that need no administrator, each with its first
     * record. Each of the five administration addresses leads to the main menu instead, which
     * shows its options and no message.
     */
    @Test
    void aRegularUserIsShownEveryScreenButTheAdministration() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");

        walkTheScreensOpenToBoth(browser);

        for (String address : new String[] {"/admin", "/admin/users", "/admin/users/add", "/admin/users/update",
            "/admin/users/delete"}) {
            arrive(browser, address, "COMEN01C");
            assertEquals("01. Account View", browser.shown("OPTN001"), address);
            assertEquals("", browser.shown("ERRMSG"), address);
        }
        assertEquals(before, records(), "no record changed");
    }

    /**
     * ADMIN001 is shown the same twelve screens with the same records, and the five of the
     * administration: the menu, the list of users from its first user, the add form, which
     * refuses the id of that user as existing, and the update and delete forms, which fetch
     * it.
     */
    @Test
    void anAdministratorIsShownEveryScreen() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(ADMIN, "COADM01C");

        walkTheScreensOpenToBoth(browser);

        arrive(browser, "/admin", "COADM01C");
        assertEquals("01. User List (Security)", browser.shown("OPTN001"));
        assertEquals("", browser.shown("ERRMSG"));

        arrive(browser, "/admin/users", "COUSR00C");
        assertEquals("ADMIN001", browser.shown("USRID01"));
        assertEquals("MARGARET", browser.shown("FNAME01"));
        assertEquals("USER0005", browser.shown("USRID10"));

        arrive(browser, "/admin/users/add", "COUSR01C");
        browser.press("ENTER", "FNAME", "MARGARET", "LNAME", "GOLD", "USERID", "ADMIN001", "PASSWD", "PASSWORD",
                "USRTYPE", "A");
        assertEquals("COUSR01C", browser.program());
        assertEquals("User ID already exist...", browser.shown("ERRMSG"));

        arrive(browser, "/admin/users/update", "COUSR02C");
        browser.press("ENTER", "USRIDIN", "ADMIN001");
        assertEquals("COUSR02C", browser.program());
        assertEquals("MARGARET", browser.shown("FNAME"));
        assertEquals("GOLD", browser.shown("LNAME"));
        assertEquals("Press PF5 key to save your updates ...", browser.shown("ERRMSG"));

        arrive(browser, "/admin/users/delete", "COUSR03C");
        browser.press("ENTER", "USRIDIN", "ADMIN001");
        assertEquals("COUSR03C", browser.program());
        assertEquals("MARGARET", browser.shown("FNAME"));
        assertEquals("GOLD", browser.shown("LNAME"));
        assertEquals("Press PF5 key to delete this user ...", browser.shown("ERRMSG"));

        assertEquals(before, records(), "no record changed");
    }
}
