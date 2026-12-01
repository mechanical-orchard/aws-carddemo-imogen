package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import org.junit.jupiter.api.TestTemplate;

/**
 * A list of users shorter than a page still shows its rows after F7 and F8. The sample data
 * has ten users, which fill one page of the list exactly, so the administrator first deletes
 * USER0005 on the delete form (COUSR03C, option 4 of COADM01C) and then opens the list
 * (COUSR00C) of the nine that are left.
 */
@ScreenTest(config = HarnessConfig.class)
class ShortUserListJourneyTest extends Journey {

    /** The nine users in rows 1 to 9 and an empty tenth row. */
    private static void assertNineRows(ScreenTestContext screen) {
        screen.assertScreenId("COUSR00C");
        show(screen, "PAGENUM", "00000001");
        show(screen, "USRID01", "ADMIN001");
        show(screen, "FNAME01", "MARGARET");
        show(screen, "LNAME01", "GOLD");
        show(screen, "UTYPE01", "A");
        show(screen, "USRID02", "ADMIN002");
        show(screen, "USRID03", "ADMIN003");
        show(screen, "USRID04", "ADMIN004");
        show(screen, "USRID05", "ADMIN005");
        show(screen, "USRID06", "USER0001");
        show(screen, "USRID07", "USER0002");
        show(screen, "USRID08", "USER0003");
        show(screen, "USRID09", "USER0004");
        show(screen, "FNAME09", "AVERARDO");
        show(screen, "LNAME09", "MAZZI");
        show(screen, "UTYPE09", "U");
        show(screen, "USRID10", "");
        show(screen, "FNAME10", "");
    }

    /**
     * The list arrives with nine rows and 'You have reached the bottom of the page...'. F7
     * answers 'You are already at the top of the page...' and F8 after it keeps the nine rows.
     * No tenth row was ever filled, so that F8 starts its browse from HIGH-VALUES and reads
     * forward (COUSR00C PROCESS-PF8-KEY and PROCESS-PAGE-FORWARD): CICS answers such a read
     * with NOTFND, for which READNEXT-USER-SEC-FILE has no arm of its own, and the message is
     * 'Unable to lookup User...', which is what the Java shows; each side is asserted with
     * its message. See
     * ShortUserListForwardJourneyTest for the F8 that follows.
     */
    @TestTemplate
    void f7ThenF8StillShowsTheRows(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        open(screen, "04", "COUSR03C", "CU03");
        screen.fillIn("USRIDIN", "USER0005");
        screen.pressEnter();
        screen.assertScreenId("COUSR03C");
        show(screen, "FNAME", "LEE");
        show(screen, "LNAME", "TING");
        message(screen, "Press PF5 key to delete this user ...");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        message(screen, "User USER0005 has been deleted ...");

        press(screen, "F3", "COADM01C", "CA00");
        open(screen, "01", "COUSR00C", "CU00");
        assertNineRows(screen);
        message(screen, "You have reached the bottom of the page...");

        screen.pressFunctionKey("F7");
        assertNineRows(screen);
        message(screen, "You are already at the top of the page...");

        screen.pressFunctionKey("F8");
        assertNineRows(screen);
        message(screen, screen.getTarget() == Target.LEGACY
                ? "You have reached the bottom of the page..." : "Unable to lookup User...");
    }
}
