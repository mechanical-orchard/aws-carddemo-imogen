package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where Bill Payment hands control on (COBIL00C MAIN-PARA 128 to 135 and 146 to 149,
 * RETURN-TO-PREV-SCREEN): F3 transfers to the calling program, the main menu, and carries no
 * field of the form; every other answer shows the form again and waits for the next key; and
 * what a payment wrote is what the other screens read.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cExitScreenTest extends Cobil00cConversation {

    /**
     * F3 hands the menu nothing of the form: after the lookup of account 1 the menu shows
     * itself as on a first entry, and Account View taken next asks for an account number and
     * shows no account.
     */
    @TestTemplate
    void f3CarriesNoFieldOfTheFormToTheMenuOrBeyond(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("", shown(screen, "ACSTNUM"), "ACSTNUM");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
    }

    /**
     * The caller is remembered across every answer of the form: after the arrival, a lookup,
     * an invalid key, a payment and F4, F3 leads to the main menu.
     */
    @TestTemplate
    void theCallerIsRememberedAcrossEveryAnswerOfTheForm(ScreenTestContext screen) {
        openBillPayment(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);
        screen.pressFunctionKey("F5");
        new Shown().number(ACCOUNT_1).balance(BALANCE_1).message(INVALID_KEY).on(screen);
        answer(screen, "Y");
        paidPage(PAID_FIRST).on(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * The form never transfers by itself: after a payment the user stays on the paid page, and
     * each further key is answered by COBIL00C under CB00 until F3.
     */
    @TestTemplate
    void afterAPaymentTheFormStaysUntilF3(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);

        screen.pressFunctionKey("F5");
        new Shown().message("Invalid key pressed. Please see below...").on(screen);

        screen.pressEnter();
        new Shown().message("Acct ID can NOT be empty...").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * The transaction a payment wrote is what Transaction View shows: card 9680294154603697,
     * type '02', category '0002', source 'POS TERM', description 'BILL PAYMENT - ONLINE',
     * amount '+00000194.00', both dates '2024-01-15', merchant id '999999999', name 'BILL
     * PAYMENT', city and ZIP 'N/A'.
     */
    @TestTemplate
    void transactionViewShowsThePayment(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "07");
        screen.pressEnter();
        screen.assertScreenId("COTRN01C");
        screen.fillIn("TRNIDIN", "0000000996722788");
        screen.pressEnter();

        screen.assertScreenId("COTRN01C");
        assertEquals("0000000996722788", shown(screen, "TRNID"), "TRNID");
        assertEquals("9680294154603697", shown(screen, "CARDNUM"), "CARDNUM");
        assertEquals("02", shown(screen, "TTYPCD"), "TTYPCD");
        assertEquals("0002", shown(screen, "TCATCD"), "TCATCD");
        assertEquals("POS TERM", shown(screen, "TRNSRC"), "TRNSRC");
        assertEquals("BILL PAYMENT - ONLINE", shown(screen, "TDESC"), "TDESC");
        assertEquals("+00000194.00", shown(screen, "TRNAMT"), "TRNAMT");
        assertEquals("2024-01-15", shown(screen, "TORIGDT"), "TORIGDT");
        assertEquals("2024-01-15", shown(screen, "TPROCDT"), "TPROCDT");
        assertEquals("999999999", shown(screen, "MID"), "MID");
        assertEquals("BILL PAYMENT", shown(screen, "MNAME"), "MNAME");
        assertEquals("N/A", shown(screen, "MCITY"), "MCITY");
        assertEquals("N/A", shown(screen, "MZIP"), "MZIP");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
    }

    /**
     * The transaction a payment wrote is the last row of the list of transactions: listed from
     * the sample's last id, the page shows that transaction and then the payment, dated
     * '01/15/24', 'BILL PAYMENT - ONLINE', '+00000194.00', and nothing behind it.
     */
    @TestTemplate
    void theTransactionListShowsThePaymentAsItsLastRow(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        screen.assertScreenId("COTRN00C");
        screen.fillIn("TRNIDIN", "0000000996722787");
        screen.pressEnter();

        screen.assertScreenId("COTRN00C");
        assertEquals("0000000996722787", shown(screen, "TRNID01"), "TRNID01");
        assertEquals("0000000996722788", shown(screen, "TRNID02"), "TRNID02");
        assertEquals("01/15/24", shown(screen, "TDATE02"), "TDATE02");
        assertEquals("BILL PAYMENT - ONLINE", shown(screen, "TDESC02"), "TDESC02");
        assertEquals("+00000194.00", shown(screen, "TAMT002"), "TAMT002");
        assertEquals("", shown(screen, "TRNID03"), "TRNID03");
        assertEquals("You have reached the bottom of the page...", shown(screen, "ERRMSG"), "ERRMSG");
    }

    /**
     * The account a payment rewrote is what Account View shows: account 00000000001 with a
     * current balance of zero, '+           .00', its limits as before and its cycle credit
     * still zero.
     */
    @TestTemplate
    void accountViewShowsTheBalancePaid(ScreenTestContext screen) {
        openBillPayment(screen);
        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();

        screen.assertScreenId("COACTVWC");
        assertEquals("+           .00", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("+      2,020.00", shown(screen, "ACRDLIM"), "ACRDLIM");
        assertEquals("+      1,020.00", shown(screen, "ACSHLIM"), "ACSHLIM");
        assertEquals("+           .00", shown(screen, "ACRCYCR"), "ACRCYCR");
        assertEquals("Y", shown(screen, "ACSTTUS"), "ACSTTUS");
    }
}
