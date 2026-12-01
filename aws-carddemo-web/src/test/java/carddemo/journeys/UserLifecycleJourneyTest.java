package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The life of a user across the four user screens and sign-on: an administrator adds the user
 * (COUSR01C), finds it on the list of users (COUSR00C), updates it (COUSR02C); the new user
 * signs on (COSGN00C) and gets the main menu (COMEN01C); the administrator signs on again
 * (COADM01C) and deletes the user (COUSR03C), after which the list no longer shows it and its
 * sign-on is refused.
 */
@ScreenTest(config = HarnessConfig.class)
class UserLifecycleJourneyTest extends Journey {

    private static final String NEW_USER = "JOURNEY1";
    private static final String NEW_PASSWORD = "FIRSTPW1";

    /**
     * The list with the new user: eleven users, of which the first page shows ten in the
     * order of their ids, the new one in row 6 between the administrators and USER0001.
     */
    private static void assertListedInRowSix(ScreenTestContext screen, String lastName) {
        assertArrival(screen, "COUSR00C", "CU00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "USRID01", "ADMIN001");
        show(screen, "USRID05", "ADMIN005");
        show(screen, "USRID06", NEW_USER);
        show(screen, "FNAME06", "JOAN");
        show(screen, "LNAME06", lastName);
        show(screen, "UTYPE06", "U");
        show(screen, "USRID07", "USER0001");
        show(screen, "USRID10", "USER0004");
    }

    /** Leaves the administration through the menu and arrives at the empty sign-on screen. */
    private static void signOff(ScreenTestContext screen, String menu, String menuTransaction) {
        press(screen, "F3", menu, menuTransaction);
        press(screen, "F3", "COSGN00C", "CC00");
        show(screen, "USERID", "");
        message(screen, "");
    }

    /**
     * Added with type U, the user is listed in row 6. U on that row opens the update form with
     * the user's names; a new last name is saved with F3, which returns to the list, and the
     * list shows it. The user signs on with the password given and reaches the main menu. The
     * administrator then selects the user with D, deletes it with F5 and returns to the list,
     * where USER0001 has moved up into row 6 and the ten users left fill the page exactly, so
     * the list says 'You have reached the bottom of the page...'; the deleted user's sign-on
     * answers 'User not found. Try again ...'.
     */
    @TestTemplate
    void aUserIsAddedListedUpdatedSignedOnAndDeleted(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        open(screen, "02", "COUSR01C", "CU01");
        screen.fillIn("FNAME", "JOAN");
        screen.fillIn("LNAME", "TRAVELLER");
        screen.fillIn("USERID", NEW_USER);
        screen.fillIn("PASSWD", NEW_PASSWORD);
        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        screen.assertScreenId("COUSR01C");
        show(screen, "USERID", "");
        show(screen, "FNAME", "");
        message(screen, "User JOURNEY1 has been added ...");

        press(screen, "F3", "COADM01C", "CA00");
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        assertListedInRowSix(screen, "TRAVELLER");
        message(screen, "");

        screen.fillIn("SEL0006", "U");
        screen.pressEnter();
        assertArrival(screen, "COUSR02C", "CU02");
        show(screen, "USRIDIN", NEW_USER);
        show(screen, "FNAME", "JOAN");
        show(screen, "LNAME", "TRAVELLER");
        show(screen, "USRTYPE", "U");
        message(screen, "Press PF5 key to save your updates ...");

        screen.fillIn("LNAME", "VOYAGER");
        screen.pressFunctionKey("F3");
        assertListedInRowSix(screen, "VOYAGER");
        message(screen, "");

        signOff(screen, "COADM01C", "CA00");
        signOn(screen, NEW_USER, NEW_PASSWORD);
        assertArrival(screen, "COMEN01C", "CM00");
        show(screen, "OPTN001", "01. Account View");
        message(screen, "");
        press(screen, "F3", "COSGN00C", "CC00");

        signOn(screen, ADMIN, "COADM01C", "CA00");
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        assertListedInRowSix(screen, "VOYAGER");
        screen.fillIn("SEL0006", "D");
        screen.pressEnter();
        assertArrival(screen, "COUSR03C", "CU03");
        show(screen, "USRIDIN", NEW_USER);
        show(screen, "FNAME", "JOAN");
        show(screen, "LNAME", "VOYAGER");
        show(screen, "USRTYPE", "U");
        message(screen, "Press PF5 key to delete this user ...");

        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        message(screen, "User JOURNEY1 has been deleted ...");

        press(screen, "F3", "COUSR00C", "CU00");
        show(screen, "USRID05", "ADMIN005");
        show(screen, "USRID06", "USER0001");
        show(screen, "USRID10", "USER0005");
        message(screen, "You have reached the bottom of the page...");

        signOff(screen, "COADM01C", "CA00");
        signOn(screen, NEW_USER, NEW_PASSWORD);
        screen.assertScreenId("COSGN00C");
        message(screen, "User not found. Try again ...");
    }
}
