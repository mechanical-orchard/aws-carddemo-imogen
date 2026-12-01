package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The balance of an account paid on Bill Payment (COBIL00C), and the payment seen on the
 * other screens: as a transaction on the Transaction List (COTRN00C) and the Transaction View
 * (COTRN01C), and as a balance of zero on the Account View (COACTVWC). Account 00000000001 of
 * the sample data owes 194.00; its card is 9680294154603697. The payment is the first
 * transaction added to the sample file, so its id is 0000000996722788.
 * BillPaymentSaveJourneyTest asserts the two records the payment writes.
 */
@ScreenTest(config = HarnessConfig.class)
class BillPaymentJourneyTest extends Journey {

    private static final String ACCOUNT = "00000000001";
    private static final String PAYMENT = "0000000996722788";

    /**
     * Enter with the account number shows the balance and asks for the confirmation; Y pays:
     * the message names the new transaction. The list, searched from that id, shows the
     * payment with its amount, and the view shows it as PROCESS-ENTER-KEY of COBIL00C builds
     * it: type 02, category 0002, 'BILL PAYMENT - ONLINE', the card of the account, merchant
     * 999999999 'BILL PAYMENT', and the day of the payment in both dates. The account view
     * then shows a balance of zero, and a second payment for the account is refused with 'You
     * have nothing to pay...'.
     */
    @TestTemplate
    void aBalanceIsPaidAndThePaymentIsSeenEverywhere(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "10", "COBIL00C", "CB00");

        screen.fillIn("ACTIDIN", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "ACTIDIN", ACCOUNT);
        show(screen, "CURBAL", "+0000000194.00");
        message(screen, "Confirm to make a bill payment...");

        screen.fillIn("CONFIRM", "Y");
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        message(screen, "Payment successful.  Your Transaction ID is " + PAYMENT + ".");

        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "06", "COTRN00C", "CT00");
        screen.fillIn("TRNIDIN", PAYMENT);
        screen.pressEnter();
        screen.assertScreenId("COTRN00C");
        show(screen, "TRNID01", PAYMENT);
        show(screen, "TDATE01", "01/15/24");
        show(screen, "TDESC01", "BILL PAYMENT - ONLINE");
        show(screen, "TAMT001", "+00000194.00");
        show(screen, "TRNID02", "");
        message(screen, "You have reached the bottom of the page...");

        screen.fillIn("SEL0001", "S");
        screen.pressEnter();
        assertArrival(screen, "COTRN01C", "CT01");
        show(screen, "TRNID", PAYMENT);
        show(screen, "CARDNUM", "9680294154603697");
        show(screen, "TTYPCD", "02");
        show(screen, "TCATCD", "0002");
        show(screen, "TRNSRC", "POS TERM");
        show(screen, "TDESC", "BILL PAYMENT - ONLINE");
        show(screen, "TRNAMT", "+00000194.00");
        show(screen, "TORIGDT", "2024-01-15");
        show(screen, "TPROCDT", "2024-01-15");
        show(screen, "MID", "999999999");
        show(screen, "MNAME", "BILL PAYMENT");
        show(screen, "MCITY", "N/A");
        show(screen, "MZIP", "N/A");
        message(screen, "");

        press(screen, "F3", "COTRN00C", "CT00");
        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "01", "COACTVWC", "CAVW");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "ACURBAL", "+           .00");
        show(screen, "ACRDLIM", "+      2,020.00");
        show(screen, "ACSHLIM", "+      1,020.00");
        show(screen, "ACSTNUM", "000000001");
        show(screen, "ACSLNAM", "Kessler");
        message(screen, "");

        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "10", "COBIL00C", "CB00");
        screen.fillIn("ACTIDIN", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "ACTIDIN", ACCOUNT);
        show(screen, "CURBAL", "+0000000000.00");
        message(screen, "You have nothing to pay...");
    }

    /**
     * Enter with an account number shows the balance and asks 'Confirm to make a bill
     * payment...'. N answers the question: the screen is emptied and nothing is paid. The same
     * for the second account, left with F3. The account view then shows the balance the first
     * account had, and the list starts with the first transaction of the sample data.
     */
    @TestTemplate
    void aBalanceIsShownAndThePaymentIsNotConfirmed(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "10", "COBIL00C", "CB00");

        screen.fillIn("ACTIDIN", "00000000001");
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "ACTIDIN", "00000000001");
        show(screen, "CURBAL", "+0000000194.00");
        show(screen, "CONFIRM", "");
        message(screen, "Confirm to make a bill payment...");

        screen.fillIn("CONFIRM", "N");
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "ACTIDIN", "");
        show(screen, "CURBAL", "");
        show(screen, "CONFIRM", "");
        message(screen, "");

        screen.fillIn("ACTIDIN", "00000000002");
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "CURBAL", "+0000000158.00");
        message(screen, "Confirm to make a bill payment...");

        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "01", "COACTVWC", "CAVW");
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        show(screen, "ACURBAL", "+        194.00");
        show(screen, "ACRDLIM", "+      2,020.00");
        show(screen, "ACSLNAM", "Kessler");
        message(screen, "");

        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "06", "COTRN00C", "CT00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "TRNID01", "0000000000683580");
        show(screen, "TAMT001", "+00000504.77");
        message(screen, "");
        press(screen, "F3", "COMEN01C", "CM00");
    }
}
