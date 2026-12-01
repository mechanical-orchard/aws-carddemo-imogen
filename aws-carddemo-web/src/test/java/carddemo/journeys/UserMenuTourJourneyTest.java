package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * A regular user signs on (COSGN00C), opens every option of the main menu (COMEN01C) in turn,
 * comes back with F3 each time, and signs off. Every screen opened from the menu returns to
 * the menu with F3, and the menu is shown anew each time: nothing typed, no message.
 */
@ScreenTest(config = HarnessConfig.class)
class UserMenuTourJourneyTest extends Journey {

    /** Opens an option, asserts the screen it leads to, and comes back to the menu with F3. */
    private static void openAndReturn(ScreenTestContext screen, String option, String program, String transaction) {
        open(screen, option, program, transaction);
        press(screen, "F3", "COMEN01C", "CM00");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    /**
     * The ten options that are installed lead to their screens, each with its transaction in
     * the header; option 11 names a program that is not installed and is answered on the menu.
     * F3 on the menu leads to the sign-on screen, and F3 there leaves the sign-off text.
     */
    @TestTemplate
    void everyOptionOfTheMainMenuAndBack(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        show(screen, "OPTN001", "01. Account View");
        show(screen, "OPTN002", "02. Account Update");
        show(screen, "OPTN003", "03. Credit Card List");
        show(screen, "OPTN004", "04. Credit Card View");
        show(screen, "OPTN005", "05. Credit Card Update");
        show(screen, "OPTN006", "06. Transaction List");
        show(screen, "OPTN007", "07. Transaction View");
        show(screen, "OPTN008", "08. Transaction Add");
        show(screen, "OPTN009", "09. Transaction Reports");
        show(screen, "OPTN010", "10. Bill Payment");
        show(screen, "OPTN011", "11. Pending Authorization View");
        show(screen, "OPTN012", "");

        openAndReturn(screen, "01", "COACTVWC", "CAVW");
        openAndReturn(screen, "02", "COACTUPC", "CAUP");
        openAndReturn(screen, "03", "COCRDLIC", "CCLI");
        openAndReturn(screen, "04", "COCRDSLC", "CCDL");
        openAndReturn(screen, "05", "COCRDUPC", "CCUP");
        openAndReturn(screen, "06", "COTRN00C", "CT00");
        openAndReturn(screen, "07", "COTRN01C", "CT01");
        openAndReturn(screen, "08", "COTRN02C", "CT02");
        openAndReturn(screen, "09", "CORPT00C", "CR00");
        openAndReturn(screen, "10", "COBIL00C", "CB00");

        screen.fillIn("OPTION", "11");
        screen.pressEnter();
        assertArrival(screen, "COMEN01C", "CM00");
        message(screen, "This option Pending Authorization View is not installed...");

        press(screen, "F3", "COSGN00C", "CC00");
        show(screen, "USERID", "");
        message(screen, "");

        screen.pressFunctionKey("F3");
        assertSignOffText(screen);
    }
}
