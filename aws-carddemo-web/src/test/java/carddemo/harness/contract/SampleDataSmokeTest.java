package carddemo.harness.contract;

import carddemo.harness.DualLegTest;
import carddemo.harness.HarnessConfig;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Opens every screen from its menu on the CardDemo sample data, on both sides, and returns to
 * the menu. The comparison of the two sides covers everything each screen shows on arrival.
 */
@ScreenTest(config = HarnessConfig.class)
class SampleDataSmokeTest extends DualLegTest {

    private static final String[] MAIN_MENU = {
        "COACTVWC", "COACTUPC", "COCRDLIC", "COCRDSLC", "COCRDUPC", "COTRN00C", "COTRN01C", "COTRN02C",
        "CORPT00C", "COBIL00C"
    };
    private static final String[] ADMIN_MENU = {"COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C"};

    @Override
    protected void seed(ScreenData data) {
        SampleData.load(data);
    }

    private static void walk(ScreenTestContext screen, String user, String menu, String[] options) {
        screen.fillIn("USERID", user);
        screen.fillIn("PASSWD", SampleData.PASSWORD);
        screen.pressEnter();
        screen.assertScreenId(menu);
        for (int i = 0; i < options.length; i++) {
            screen.fillIn("OPTION", String.valueOf(i + 1));
            screen.pressEnter();
            screen.assertScreenId(options[i]);
            screen.pressFunctionKey("F3");
            screen.assertScreenId(menu);
        }
    }

    @TestTemplate
    void everyMainMenuOption(ScreenTestContext screen) {
        walk(screen, SampleData.USER, "COMEN01C", MAIN_MENU);
    }

    @TestTemplate
    void everyAdminMenuOption(ScreenTestContext screen) {
        walk(screen, SampleData.ADMIN, "COADM01C", ADMIN_MENU);
    }
}
