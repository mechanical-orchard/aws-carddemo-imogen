package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * An administrator signs on (COSGN00C), opens every option of the menu for administrators
 * (COADM01C) in turn, comes back with F3 each time, and signs off. Every user screen opened
 * from the menu returns to it with F3, and the menu is shown anew each time.
 */
@ScreenTest(config = HarnessConfig.class)
class AdminMenuTourJourneyTest extends Journey {

    /** Opens an option, asserts the screen it leads to, and comes back to the menu with F3. */
    private static void openAndReturn(ScreenTestContext screen, String option, String program, String transaction) {
        open(screen, option, program, transaction);
        press(screen, "F3", "COADM01C", "CA00");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    /**
     * The four user screens are opened and left. Options 5 and 6 name programs that are not
     * installed: each is answered on the menu with 'This option is not installed ...', and the
     * key that follows such an answer only shows the menu anew, because the menu returned the
     * communication area it had prepared for the transfer (PROCESS-ENTER-KEY). F3 on the menu
     * then leads to the sign-on screen, and F3 there leaves the sign-off text.
     */
    @TestTemplate
    void everyOptionOfTheAdminMenuAndBack(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        show(screen, "OPTN001", "01. User List (Security)");
        show(screen, "OPTN002", "02. User Add (Security)");
        show(screen, "OPTN003", "03. User Update (Security)");
        show(screen, "OPTN004", "04. User Delete (Security)");
        show(screen, "OPTN005", "05. Transaction Type List/Update (Db2)");
        show(screen, "OPTN006", "06. Transaction Type Maintenance (Db2)");
        show(screen, "OPTN007", "");

        openAndReturn(screen, "01", "COUSR00C", "CU00");
        openAndReturn(screen, "02", "COUSR01C", "CU01");
        openAndReturn(screen, "03", "COUSR02C", "CU02");
        openAndReturn(screen, "04", "COUSR03C", "CU03");

        screen.fillIn("OPTION", "05");
        screen.pressEnter();
        assertArrival(screen, "COADM01C", "CA00");
        show(screen, "OPTION", "05");
        message(screen, "This option is not installed ...");

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertArrival(screen, "COADM01C", "CA00");
        show(screen, "OPTION", "");
        message(screen, "");

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertArrival(screen, "COADM01C", "CA00");
        show(screen, "OPTION", "06");
        message(screen, "This option is not installed ...");

        press(screen, "F3", "COADM01C", "CA00");
        show(screen, "OPTION", "");
        message(screen, "");

        press(screen, "F3", "COSGN00C", "CC00");
        show(screen, "USERID", "");
        message(screen, "");

        screen.pressFunctionKey("F3");
        assertSignOffText(screen);
    }
}
