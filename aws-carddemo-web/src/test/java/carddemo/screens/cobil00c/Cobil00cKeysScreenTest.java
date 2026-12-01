package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of Bill Payment (COBIL00C MAIN-PARA, EVALUATE EIBAID): Enter looks an account up,
 * pays it or clears the form; F3 leaves for the calling program; F4 clears the form; every
 * other key, Clear and the PA keys included, is answered with 'Invalid key pressed. Please see
 * below...'. Only Enter reads what was typed, and only Enter with Y pays.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cKeysScreenTest extends Cobil00cConversation {

    /**
     * Enter with an account number and no confirmation: the number as typed, the balance of the
     * account as sign, ten digits, point and two decimals, CONFIRM empty and 'Confirm to make a
     * bill payment...'. Nothing is written.
     */
    @TestTemplate
    void enterWithAnAccountNumberShowsTheBalanceAndAsksForConfirmation(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, "00000000001");

        new Shown().number("00000000001").balance("+0000000194.00").message("Confirm to make a bill payment...")
                .on(screen);
        assertAccount1Unpaid();
    }

    /**
     * Enter with Y on the page that asks for the confirmation: the three fields blank and
     * 'Payment successful.  Your Transaction ID is 0000000996722788.'; the transaction is on
     * file with the amount 194.00 and the card of the account, and the account's balance is
     * 0.00 with every other byte as it was.
     */
    @TestTemplate
    void enterWithYOnTheLookupPagePaysTheBalance(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        answer(screen, "Y");

        new Shown().message("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", "9680294154603697");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * The account number and Y typed in the same Enter: the payment is made at once, although
     * the balance was never shown and no confirmation was asked for.
     */
    @TestTemplate
    void aNumberAndYTypedTogetherPayAtOnce(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "00000000002", "Y");

        new Shown().message("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "158.00", "0923877193247330");
        assertAccount(ACCOUNT_2, "Y", "0.00", REST_OF_ACCOUNT_2);
    }

    /**
     * Enter with N on the page that asks for the confirmation: the three fields blank and no
     * message; the account is unpaid.
     */
    @TestTemplate
    void enterWithNClearsTheForm(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        answer(screen, "N");

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * N beside a number that no account has clears the form too: nothing is read, so there is
     * no 'Account ID NOT found...'.
     */
    @TestTemplate
    void nBesideANumberThatIsNotOnFileClearsTheFormToo(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "99999999999", "N");

        emptyForm().on(screen);
    }

    /** Enter on the form as it arrived, with nothing typed: 'Acct ID can NOT be empty...'. */
    @TestTemplate
    void enterOnTheEmptyFormIsRefused(ScreenTestContext screen) {
        openBillPayment(screen);

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * Enter again on the page a payment answered with: the fields are blank, so the answer is
     * 'Acct ID can NOT be empty...' and the payment is not repeated.
     */
    @TestTemplate
    void enterOnThePaidPageDoesNotPayAgain(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        answer(screen, "Y");
        paidPage(PAID_FIRST).on(screen);

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
        assertPayment(FIRST_NEW_ID, "194.00", CARD_1);
        assertEquals(301, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /** Enter after F4 and after N: the form is empty, 'Acct ID can NOT be empty...'. */
    @TestTemplate
    void enterAfterF4AndAfterNIsRefused(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);

        lookUp(screen, ACCOUNT_1);
        answer(screen, "N");
        emptyForm().on(screen);

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);
    }

    /**
     * Enter again on the page that asks for the confirmation, nothing changed: the lookup is
     * made anew, each time the same page, and no record changes. Another number typed over the
     * first shows that account.
     */
    @TestTemplate
    void enterAgainOnTheLookupPageLooksUpAgain(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        screen.pressEnter();
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

        screen.pressEnter();
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
        assertAccount1Unpaid();

        lookUp(screen, "00000000002");
        lookupPage("00000000002", "+0000000158.00").on(screen);
    }

    /**
     * F3 on the empty form: the main menu as an arrival shows it, with no message; USER0001 is
     * still signed on and takes the form again.
     */
    @TestTemplate
    void f3OnTheEmptyFormLeadsBackToTheMainMenu(ScreenTestContext screen) {
        openBillPayment(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
        chooseBillPayment(screen);
        emptyForm().on(screen);
    }

    /**
     * F3 reads no field: with an account looked up and Y typed it leaves for the menu and pays
     * nothing.
     */
    @TestTemplate
    void f3WithYTypedLeavesAndPaysNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
        assertAccount1Unpaid();
    }

    /**
     * F3 validates nothing: with a number no account has and an X as confirmation it leaves for
     * the menu, which shows no message.
     */
    @TestTemplate
    void f3WithValuesEnterWouldRefuseLeavesWithoutAMessage(ScreenTestContext screen) {
        openBillPayment(screen);
        screen.fillIn("ACTIDIN", "99999999999");
        screen.fillIn("CONFIRM", "X");

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * F3 leaves from every page: after 'Account ID NOT found...', on the paid page and after
     * 'You have nothing to pay...' it leads to the main menu, which shows no message of the
     * form.
     */
    @TestTemplate
    void f3LeavesFromEveryPage(ScreenTestContext screen) {
        openBillPayment(screen);
        lookUp(screen, NO_SUCH_ACCOUNT);
        new Shown().number(NO_SUCH_ACCOUNT).message(NOT_FOUND).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseBillPayment(screen);
        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").message(NOTHING_TO_PAY).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F4 on the page that asks for the confirmation: the three fields blank, no message;
     * nothing is read or written.
     */
    @TestTemplate
    void f4OnTheLookupPageClearsTheForm(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        screen.pressFunctionKey("F4");

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * F4 on the empty form shows the same empty form; with an empty number and an X typed, which
     * Enter would refuse, it clears without a refusal.
     */
    @TestTemplate
    void f4OnTheEmptyFormShowsItAgainAndRefusesNothing(ScreenTestContext screen) {
        openBillPayment(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.fillIn("CONFIRM", "X");
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
    }

    /** F4 with an account looked up and Y typed clears the form and pays nothing. */
    @TestTemplate
    void f4WithYTypedClearsAndPaysNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        screen.pressFunctionKey("F4");

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * F4 after a refusal: after 'Account ID NOT found...' and after 'Invalid value. Valid values
     * are (Y/N)...' the three fields are blank and the message is gone.
     */
    @TestTemplate
    void f4AfterARefusalClearsTheFieldsAndTheMessage(ScreenTestContext screen) {
        openBillPayment(screen);
        lookUp(screen, "99999999999");
        new Shown().number("99999999999").message(NOT_FOUND).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        send(screen, ACCOUNT_1, "X");
        new Shown().number(ACCOUNT_1).confirmation("X").message(INVALID_CONFIRMATION).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
    }

    /**
     * F4 on the paid page and after 'You have nothing to pay...': the fields are blank and the
     * message is gone.
     */
    @TestTemplate
    void f4OnThePaidPageAndAfterNothingToPayRemovesTheMessage(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        send(screen, ACCOUNT_1, "Y");
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").confirmation("Y").message(NOTHING_TO_PAY).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
    }

    /**
     * F1, F2 and F5 to F12 on the empty form: each is answered with 'Invalid key pressed. Please
     * see below...' over the empty form; F12 cancels nothing and F7 and F8 page nothing. The
     * next Enter is answered as on the form that arrived.
     */
    @TestTemplate
    void f1F2AndF5ToF12AreInvalidKeysOnTheEmptyForm(ScreenTestContext screen) {
        openBillPayment(screen);

        for (String key : new String[] {"F1", "F2", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12"}) {
            screen.pressFunctionKey(key);
            new Shown().message("Invalid key pressed. Please see below...").on(screen);
        }

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);
    }

    /**
     * F13 to F24 are invalid keys as well, F15 and F16 included: on the page that asks for the
     * confirmation none of them leaves, clears or pays; the page comes back as received with
     * the invalid-key message.
     */
    @TestTemplate
    void f13ToF24AreInvalidKeysAndNoSecondF3OrF4(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        for (String key : new String[] {"F13", "F14", "F15", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23",
                "F24"}) {
            screen.pressFunctionKey(key);
            new Shown().number(ACCOUNT_1).balance("+0000000194.00").message(INVALID_KEY).on(screen);
        }
        assertAccount1Unpaid();
    }

    /**
     * An invalid key with Y typed: the page comes back as received, the Y included, and nothing
     * is paid; Enter after it with nothing touched sends the Y that is still in the field, and
     * the payment is made.
     */
    @TestTemplate
    void anInvalidKeyKeepsTheTypedYWhichThenPays(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        screen.pressFunctionKey("F5");
        new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                .message("Invalid key pressed. Please see below...").on(screen);
        assertAccount1Unpaid();

        screen.pressEnter();
        paidPage(PAID_FIRST).on(screen);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * An invalid key judges nothing: a number no account has and an X come back as typed with
     * the invalid-key message, neither 'Account ID NOT found...' nor 'Invalid value. Valid
     * values are (Y/N)...'.
     */
    @TestTemplate
    void anInvalidKeyJudgesNothingThatWasTyped(ScreenTestContext screen) {
        openBillPayment(screen);
        screen.fillIn("ACTIDIN", "99999999999");
        screen.fillIn("CONFIRM", "X");

        screen.pressFunctionKey("F6");

        new Shown().number("99999999999").confirmation("X").message(INVALID_KEY).on(screen);
    }

    /**
     * An invalid key on the paid page: the invalid-key message takes the place of the success
     * message and the fields stay blank; Enter is then refused for the empty number.
     */
    @TestTemplate
    void anInvalidKeyOnThePaidPageReplacesTheSuccessMessage(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);

        screen.pressFunctionKey("F5");
        new Shown().message(INVALID_KEY).on(screen);

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);
    }

    /**
     * Clear with an account looked up and Y typed: the terminal sends no field, so the form
     * comes back with the three fields empty and the invalid-key message; nothing is paid, and
     * Enter after it is refused for the empty number.
     */
    @TestTemplate
    void clearEmptiesThePageAndPaysNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        Keys.clear(screen);
        new Shown().message("Invalid key pressed. Please see below...").on(screen);
        assertAccount1Unpaid();

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);
    }

    /** PA1 with an account looked up and Y typed: as Clear, the empty form with the invalid-key message, nothing paid. */
    @TestTemplate
    void pa1EmptiesThePageAndPaysNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        Keys.pa1(screen);

        new Shown().message("Invalid key pressed. Please see below...").on(screen);
        assertAccount1Unpaid();
    }

    /** PA2 with an account looked up and Y typed: the empty form with the invalid-key message, nothing paid. */
    @TestTemplate
    void pa2EmptiesThePageAndPaysNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");

        Keys.pa2(screen);

        new Shown().message("Invalid key pressed. Please see below...").on(screen);
        assertAccount1Unpaid();

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);
    }
}
