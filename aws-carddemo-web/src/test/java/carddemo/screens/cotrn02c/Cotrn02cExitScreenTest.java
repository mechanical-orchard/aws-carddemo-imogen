package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How Transaction Add is left (COTRN02C MAIN-PARA, the F3 arm, and RETURN-TO-PREV-SCREEN): F3
 * transfers to the program that called it, the main menu, with the user as signed on and with
 * no field of the form; no other answer leaves the form.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cExitScreenTest extends Cotrn02cConversation {

    /**
     * F3 hands the user back to the main menu as signed on: the menu shows itself with no
     * message, opens the form again, and after another F3 opens the transaction list for the
     * same user.
     */
    @TestTemplate
    void f3HandsTheSignedOnUserBackToTheMainMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "08");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "06");
        screen.assertScreenId("COTRN00C");
        assertEquals("CT00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("0000000000683580", shown(screen, "TRNID01"), "TRNID01");
    }

    /**
     * F3 hands over no field of the form: from the page that asks for the confirmation of
     * account 00000000001, the account view and the transaction view opened from the menu
     * arrive empty; no account number, card number or transaction id came with the user.
     * Coming back to the form is an arrival: opened again from the menu it is empty, with no
     * message, and nothing was written.
     */
    @TestTemplate
    void f3HandsOverNoFieldOfTheForm(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openCheckPage(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "01");
        screen.assertScreenId("COACTVWC");
        assertEquals("", shown(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", shown(screen, "ACSTNUM"), "ACSTNUM");
        assertEquals("", shown(screen, "ACURBAL"), "ACURBAL");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "07");
        screen.assertScreenId("COTRN01C");
        assertEquals("", shown(screen, "TRNIDIN"), "TRNIDIN");
        assertEquals("", shown(screen, "TRNID"), "TRNID");
        assertEquals("", shown(screen, "CARDNUM"), "CARDNUM");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "08");
        emptyForm().on(screen);
        assertNothingWritten(before);
    }
}
