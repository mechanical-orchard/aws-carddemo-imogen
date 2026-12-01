package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Two transactions added on Transaction Add (COTRN02C), one with a negative and one with a
 * positive amount, then found on the Transaction List (COTRN00C) and opened on the Transaction
 * View (COTRN01C): the amount and its sign are the same on all three screens.
 * TransactionAddSaveJourneyTest asserts the amounts as the records store them.
 *
 * <p>The highest transaction id of the sample data is 0000000996722787, so the two additions
 * get 0000000996722788 and 0000000996722789 (COTRN02C ADD-TRANSACTION adds one to the id of
 * the last record of the file).
 */
@ScreenTest(config = HarnessConfig.class)
class TransactionAddJourneyTest extends Journey {

    private static final String REFUND = "0000000996722788";
    private static final String PURCHASE = "0000000996722789";

    /** Types a complete transaction for an account, has it checked with Enter and confirms it with Y. */
    private static void add(ScreenTestContext screen, String account, String card, String type, String description,
            String amount, String newId) {
        screen.fillIn("ACTIDIN", account);
        screen.fillIn("TTYPCD", type);
        screen.fillIn("TCATCD", "0001");
        screen.fillIn("TRNSRC", "POS TERM");
        screen.fillIn("TDESC", description);
        screen.fillIn("TRNAMT", amount);
        screen.fillIn("TORIGDT", "2024-01-15");
        screen.fillIn("TPROCDT", "2024-01-16");
        screen.fillIn("MID", "123456789");
        screen.fillIn("MNAME", "Journey Merchant");
        screen.fillIn("MCITY", "Seattle");
        screen.fillIn("MZIP", "98101");
        screen.pressEnter();
        screen.assertScreenId("COTRN02C");
        show(screen, "ACTIDIN", account);
        show(screen, "CARDNIN", card);
        show(screen, "TRNAMT", amount);
        message(screen, "Confirm to add this transaction...");

        screen.fillIn("CONFIRM", "Y");
        screen.pressEnter();
        screen.assertScreenId("COTRN02C");
        show(screen, "ACTIDIN", "");
        show(screen, "TRNAMT", "");
        message(screen, "Transaction added successfully.  Your Tran ID is " + newId + ".");
    }

    /** The list started at the first of the two additions: both in rows 1 and 2, nothing behind them. */
    private static void assertBothListed(ScreenTestContext screen) {
        screen.assertScreenId("COTRN00C");
        show(screen, "TRNID01", REFUND);
        show(screen, "TDATE01", "01/15/24");
        show(screen, "TDESC01", "Journey refund");
        show(screen, "TAMT001", "-00000045.67");
        show(screen, "TRNID02", PURCHASE);
        show(screen, "TDATE02", "01/15/24");
        show(screen, "TDESC02", "Journey purchase");
        show(screen, "TAMT002", "+00000123.45");
        show(screen, "TRNID03", "");
        show(screen, "TAMT003", "");
        message(screen, "You have reached the bottom of the page...");
    }

    /** The list as an arrival from another program shows it: the first page of the file. */
    private static void assertFirstPage(ScreenTestContext screen) {
        assertArrival(screen, "COTRN00C", "CT00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "TRNID01", "0000000000683580");
        show(screen, "TAMT001", "+00000504.77");
        show(screen, "TRNID02", "0000000001774260");
        show(screen, "TAMT002", "-00000919.00");
        message(screen, "");
    }

    private static void assertView(ScreenTestContext screen, String id, String card, String type, String description,
            String amount) {
        assertArrival(screen, "COTRN01C", "CT01");
        show(screen, "TRNIDIN", id);
        show(screen, "TRNID", id);
        show(screen, "CARDNUM", card);
        show(screen, "TTYPCD", type);
        show(screen, "TCATCD", "0001");
        show(screen, "TRNSRC", "POS TERM");
        show(screen, "TDESC", description);
        show(screen, "TRNAMT", amount);
        show(screen, "TORIGDT", "2024-01-15");
        show(screen, "TPROCDT", "2024-01-16");
        show(screen, "MID", "123456789");
        show(screen, "MNAME", "Journey Merchant");
        show(screen, "MCITY", "Seattle");
        show(screen, "MZIP", "98101");
        message(screen, "");
    }

    /**
     * A refund of -45.67 on account 00000000001 and a purchase of +123.45 on account
     * 00000000002 are added; each account brings its card from the cross-reference. The list,
     * searched from the first new id, shows both with '-00000045.67' and '+00000123.45'; S on
     * each row opens the view with the same amount and every field as typed, and F3 on the
     * view returns to the list, which starts at its first page again.
     */
    @TestTemplate
    void aNegativeAndAPositiveAmountOnAllThreeScreens(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "08", "COTRN02C", "CT02");
        add(screen, "00000000001", "9680294154603697", "03", "Journey refund", "-00000045.67", REFUND);
        add(screen, "00000000002", "0923877193247330", "01", "Journey purchase", "+00000123.45", PURCHASE);

        press(screen, "F3", "COMEN01C", "CM00");
        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstPage(screen);
        screen.fillIn("TRNIDIN", REFUND);
        screen.pressEnter();
        assertBothListed(screen);

        screen.fillIn("SEL0001", "S");
        screen.pressEnter();
        assertView(screen, REFUND, "9680294154603697", "03", "Journey refund", "-00000045.67");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);
        screen.fillIn("TRNIDIN", REFUND);
        screen.pressEnter();
        assertBothListed(screen);

        screen.fillIn("SEL0002", "S");
        screen.pressEnter();
        assertView(screen, PURCHASE, "0923877193247330", "01", "Journey purchase", "+00000123.45");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);
    }

    /** Types a complete transaction for an account and has it checked with Enter; F4 then empties the form. */
    private static void check(ScreenTestContext screen, String account, String card, String type, String description,
            String amount) {
        screen.fillIn("ACTIDIN", account);
        screen.fillIn("TTYPCD", type);
        screen.fillIn("TCATCD", "0001");
        screen.fillIn("TRNSRC", "POS TERM");
        screen.fillIn("TDESC", description);
        screen.fillIn("TRNAMT", amount);
        screen.fillIn("TORIGDT", "2024-01-15");
        screen.fillIn("TPROCDT", "2024-01-16");
        screen.fillIn("MID", "123456789");
        screen.fillIn("MNAME", "Journey Merchant");
        screen.fillIn("MCITY", "Seattle");
        screen.fillIn("MZIP", "98101");
        screen.pressEnter();
        screen.assertScreenId("COTRN02C");
        show(screen, "ACTIDIN", account);
        show(screen, "CARDNIN", card);
        show(screen, "TTYPCD", type);
        show(screen, "TDESC", description);
        show(screen, "TRNAMT", amount);
        show(screen, "CONFIRM", "");
        message(screen, "Confirm to add this transaction...");

        screen.pressFunctionKey("F4");
        screen.assertScreenId("COTRN02C");
        show(screen, "ACTIDIN", "");
        show(screen, "CARDNIN", "");
        show(screen, "TRNAMT", "");
        message(screen, "");
    }

    /**
     * A transaction that is checked and not confirmed is not added: the refund and the purchase
     * are typed and sent with Enter, each account brings its card, the amount is shown as typed
     * and the screen asks 'Confirm to add this transaction...'; F4 empties the form. The list
     * then starts with the first transaction of the sample data, and no record was written.
     */
    @TestTemplate
    void aTransactionCheckedAndNotConfirmedIsNotAdded(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "08", "COTRN02C", "CT02");
        check(screen, "00000000001", "9680294154603697", "03", "Journey refund", "-00000045.67");
        check(screen, "00000000002", "0923877193247330", "01", "Journey purchase", "+00000123.45");

        press(screen, "F3", "COMEN01C", "CM00");
        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstPage(screen);
        press(screen, "F3", "COMEN01C", "CM00");
    }
}
