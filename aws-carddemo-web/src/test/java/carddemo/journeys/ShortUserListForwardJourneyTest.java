package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * F8 after F7 on a list of users shorter than a page (COUSR00C) still shows the rows. The
 * sample data has ten users, a full page, so the administrator first deletes USER0005 on the
 * delete form (COUSR03C, option 4 of COADM01C). ShortUserListJourneyTest walks the same on the
 * original too.
 *
 * <p>Here the message of the F8 is asserted as the source gives it, and the F8 after it. No
 * tenth row was ever filled, so the F8 starts its browse from HIGH-VALUES and reads forward
 * (PROCESS-PF8-KEY, PROCESS-PAGE-FORWARD): CICS answers such a read with NOTFND, for which
 * READNEXT-USER-SEC-FILE has no arm of its own, and the message is 'Unable to lookup User...'.
 */
class ShortUserListForwardJourneyTest extends WebJourney {

    /** The nine users in rows 1 to 9 and an empty tenth row. */
    private static void assertNineRows(Browser browser) {
        assertEquals("COUSR00C", browser.program());
        assertEquals("00000001", browser.shown("PAGENUM"));
        String[] ids = {"ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002",
            "USER0003", "USER0004"};
        for (int row = 1; row <= 9; row++) {
            assertEquals(ids[row - 1], browser.shown("USRID0" + row), "row " + row);
        }
        assertEquals("MARGARET", browser.shown("FNAME01"));
        assertEquals("MAZZI", browser.shown("LNAME09"));
        assertEquals("", browser.shown("USRID10"));
        assertEquals("", browser.shown("FNAME10"));
    }

    /**
     * The list of nine arrives with 'You have reached the bottom of the page...'; F7 answers
     * 'You are already at the top of the page...'; F8 answers 'Unable to lookup User...'. The
     * nine rows are shown each time, and F8 once more is refused with 'You are already at the
     * bottom of the page...' over the same rows.
     */
    @Test
    void f7ThenF8KeepTheNineRows() {
        Browser browser = signedOn(ADMIN, "COADM01C");
        browser.press("ENTER", "OPTION", "04");
        assertEquals("COUSR03C", browser.program());
        browser.press("ENTER", "USRIDIN", "USER0005");
        assertEquals("Press PF5 key to delete this user ...", browser.shown("ERRMSG"));
        browser.press("F5");
        assertEquals("User USER0005 has been deleted ...", browser.shown("ERRMSG"));

        browser.press("F3");
        assertEquals("COADM01C", browser.program());
        browser.press("ENTER", "OPTION", "01");
        assertNineRows(browser);
        assertEquals("You have reached the bottom of the page...", browser.shown("ERRMSG"));

        browser.press("F7");
        assertNineRows(browser);
        assertEquals("You are already at the top of the page...", browser.shown("ERRMSG"));

        browser.press("F8");
        assertNineRows(browser);
        assertEquals("Unable to lookup User...", browser.shown("ERRMSG"));

        browser.press("F8");
        assertNineRows(browser);
        assertEquals("You are already at the bottom of the page...", browser.shown("ERRMSG"));
    }
}
