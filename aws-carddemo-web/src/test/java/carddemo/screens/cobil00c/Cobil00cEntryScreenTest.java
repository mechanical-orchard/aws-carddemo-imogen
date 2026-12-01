package carddemo.screens.cobil00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to Bill Payment (COBIL00C MAIN-PARA): started with no communication area it
 * hands the terminal to the sign-on program before it looks at the key; handed one by the main
 * menu it shows the empty form and reads nothing of what was typed there; and once the form is
 * shown every key starts the program again with the content of the page and nothing else.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cEntryScreenTest extends Cobil00cConversation {

    /** Signs on from the sign-on screen a start of CB00 led to, and takes option 10: the form arrives empty. */
    private static void signOnAndOpenTheForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);
    }

    /**
     * Transaction CB00 started with nothing carried over and nobody signed on: the payment form
     * never appears; the sign-on screen answers with 'Please enter User ID ...'. A sign-on from
     * there leads to the main menu, not to the form, and the form taken from the menu is empty.
     */
    @StartAt("CB00")
    @TestTemplate
    void startedWithNothingCarriedOverTheSignOnScreenAsksForAUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOnAndOpenTheForm(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen with 'Please enter User ID ...', and nothing was looked up or paid.
     */
    @StartAt(value = "CB00", key = "ENTER")
    @TestTemplate
    void startedWithEnterFromAClearScreenTheSignOnScreenAsksForAUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOnAndOpenTheForm(screen);

        assertAccount1Unpaid();
    }

    /**
     * Started with F3 and nobody signed on: the program hands over before it looks at the key,
     * so its own F3, back to the menu, is not what answers. The sign-on program answers F3 with
     * 'Thank you for using CardDemo application...' on an otherwise empty screen: no sign-on
     * screen, no payment form, no menu.
     */
    @StartAt(value = "CB00", key = "F3")
    @TestTemplate
    void startedWithF3TheSignOffTextIsShown(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
    }

    /**
     * Started with F4 and nobody signed on: nothing is cleared and no payment form answers with
     * its invalid-key message; the sign-on screen shows 'Invalid key pressed. Please see
     * below...'.
     */
    @StartAt(value = "CB00", key = "F4")
    @TestTemplate
    void startedWithF4TheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /** Started with F5 and nobody signed on: the sign-on screen with 'Invalid key pressed. Please see below...'. */
    @StartAt(value = "CB00", key = "F5")
    @TestTemplate
    void startedWithF5TheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /** Started with F12 and nobody signed on: the sign-on screen with 'Invalid key pressed. Please see below...'. */
    @StartAt(value = "CB00", key = "F12")
    @TestTemplate
    void startedWithF12TheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /** Started with Clear and nobody signed on: the sign-on screen with 'Invalid key pressed. Please see below...'. */
    @StartAt(value = "CB00", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /** Started with PA1 and nobody signed on: the sign-on screen with 'Invalid key pressed. Please see below...'. */
    @StartAt(value = "CB00", key = "PA1")
    @TestTemplate
    void startedWithPa1TheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /** Started with PA2 and nobody signed on: the sign-on screen with 'Invalid key pressed. Please see below...'. */
    @StartAt(value = "CB00", key = "PA2")
    @TestTemplate
    void startedWithPa2TheSignOnScreenShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Invalid key pressed. Please see below...");

        signOnAndOpenTheForm(screen);
    }

    /**
     * Option 10 of the main menu: the form under CB00 and COBIL00C with the titles, date and
     * time, the account number, the balance and the confirmation empty, the two inputs open,
     * and no message; in particular not 'Acct ID can NOT be empty...': nothing is received and
     * nothing is judged on arrival.
     */
    @TestTemplate
    void optionTenOfTheMainMenuOpensTheEmptyForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);

        chooseBillPayment(screen);

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * The program does not ask who is signed on, and the account typed is not tied to the user:
     * USER0002 gets the same empty form, looks up account 00000000001 and pays it.
     */
    @TestTemplate
    void anotherUserGetsTheSameFormAndMayPayAnyAccount(ScreenTestContext screen) {
        signOn(screen, "USER0002");
        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

        answer(screen, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", "9680294154603697");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * Between two keys the program keeps nothing of the page: each key is answered from what
     * the page holds and what the files hold at that moment. On the page that asks for the
     * confirmation F5 is answered with the invalid-key message over the page as received, Enter
     * with the lookup again, and Enter with Y with the payment.
     */
    @TestTemplate
    void everyKeyIsAnsweredFromThePageAndTheFilesAsTheyAre(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        screen.pressFunctionKey("F5");
        new Shown().number(ACCOUNT_1).balance("+0000000194.00").message(INVALID_KEY).on(screen);

        screen.pressEnter();
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

        answer(screen, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * Coming back is an arrival: after F3 with a looked-up account and a typed Y, option 10
     * shows the empty form with no message, and the account is unpaid.
     */
    @TestTemplate
    void comingBackFromTheMenuAfterALookupIsAnArrival(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseBillPayment(screen);
        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * The same after a payment, after a refusal and after F4: the form taken again from the
     * menu shows no number, no balance and no message of the visit before, and the user who
     * signed on is still the one at the terminal.
     */
    @TestTemplate
    void comingBackFromTheMenuAfterAPaymentARefusalOrF4IsAnArrival(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_2, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        new Shown().number(NO_SUCH_ACCOUNT).message(NOT_FOUND).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);

        lookUp(screen, ACCOUNT_1);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);
    }
}
