package carddemo.screens.coactvwc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Leaving Account View (COACTVWC 0000-MAIN, the arm of F3): F3, and F15 which the program
 * stores as F3, transfer to the program the screen was entered from, or to the main menu when
 * it was started with nothing carried over; both are COMEN01C. The key is acted on before
 * anything is received: whatever stands in the account number is neither looked up nor
 * refused. No map of this program is sent and the menu shows no message.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcExitScreenTest extends CoactvwcConversation {

    /**
     * F3 on the first display leads to the main menu, with no message; the menu works for the
     * user who signed on and opens this screen again.
     */
    @TestTemplate
    void f3OnTheFirstDisplayLeadsToTheMainMenu(ScreenTestContext screen) {
        openAccountView(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);
    }

    /**
     * F3 on an account shown leads to the main menu, with no message; option 01 then asks for
     * an account anew.
     */
    @TestTemplate
    void f3OnAnAccountShownLeadsToTheMainMenu(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);
    }

    /**
     * F3 after a refused number leads to the main menu: the refusal is not repeated and no
     * message goes with the user. The same after a number that was not found and after 'No
     * input received'.
     */
    @TestTemplate
    void f3AfterARefusalLeadsToTheMainMenu(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F3 with a number typed but not entered: the number is neither looked up nor refused, be
     * it another account over the one shown or text that is no number; the main menu is shown
     * with no message.
     */
    @TestTemplate
    void f3DoesNotLookAtWhatIsTyped(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.fillIn("ACCTSID", ACCOUNT_2.id());
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        screen.fillIn("ACCTSID", "ABC");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F15 is F3: on the first display and on an account shown it leads to the main menu with no
     * message.
     */
    @TestTemplate
    void f15LeadsToTheMainMenuAsF3Does(ScreenTestContext screen) {
        openAccountView(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);

        chooseAccountView(screen);
        lookUp(screen, ACCOUNT_3.id());
        showing(ACCOUNT_3, CUSTOMER_3).on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * Started with F3 and nothing carried over, the program shows no screen of its own and
     * transfers to the main menu, which is shown with no message to a terminal nobody signed on
     * at. Enter with nothing typed is then answered by the menu.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void startedWithF3ItLeadsToTheMainMenu(ScreenTestContext screen) {
        assertMainMenu(screen);

        screen.pressEnter();

        screen.assertScreenId("COMEN01C");
        screen.assertMessage("Please enter a valid option number...");
    }

    /**
     * Started with F15 and nothing carried over: the main menu with no message, as with F3;
     * option 01 there opens this screen.
     */
    @StartAt(value = "CAVW", key = "F15")
    @TestTemplate
    void startedWithF15ItLeadsToTheMainMenu(ScreenTestContext screen) {
        assertMainMenu(screen);

        chooseAccountView(screen);

        prompt().on(screen);
    }

    /**
     * Started with nothing carried over and then F3 on the first display: the main menu, not
     * the sign-on screen, although nobody signed on.
     */
    @StartAt("CAVW")
    @TestTemplate
    void f3AfterAStartWithNothingCarriedOverLeadsToTheMainMenu(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * Started with nothing carried over, an account looked up, then F3: the main menu; from
     * there option 01 asks for an account anew and F15 leads to the menu again.
     */
    @StartAt("CAVW")
    @TestTemplate
    void f3AfterALookupWithNobodySignedOnLeadsToTheMainMenu(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountView(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * The program reads neither the user id nor the user type: a signed-on regular user is
     * shown the same accounts as a terminal nobody signed on at, the largest account number
     * included, and F3 leads to the main menu.
     */
    @TestTemplate
    void anyUserMayLookUpAnyAccount(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_99999999999.id());
        showing(ACCOUNT_99999999999, CUSTOMER_999999999).on(screen);
        lookUp(screen, ACCOUNT_60.id());
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }
}
