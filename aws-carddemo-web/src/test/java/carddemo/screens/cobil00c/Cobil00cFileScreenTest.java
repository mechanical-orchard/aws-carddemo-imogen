package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import carddemo.harness.HarnessConfig;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The file requests of Bill Payment and what the program makes of each answer: the account
 * read for update (READ-ACCTDAT-FILE), the card of the account read through the alternate
 * index (READ-CXACAIX-FILE), the highest transaction id read backward (STARTBR-, READPREV-,
 * ENDBR-TRANSACT-FILE) and the new transaction written (WRITE-TRANSACT-FILE). On the paying
 * path nothing tests the error flag: after a failed read of the cross-reference the payment is
 * completed, and after a refused write the account is still rewritten.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cFileScreenTest extends Cobil00cConversation {

    /**
     * The balance is edited through +9999999999.99: the sign always there, ten digits with
     * leading zeros, a point and two decimals. 843.00, 0.05, 1234.56, 999999999.99 and
     * 9999999999.99 are each shown that way with the request for the confirmation.
     */
    @TestTemplate
    void theBalanceIsShownWithItsSignTenDigitsAndTwoDecimals(ScreenTestContext screen) throws Exception {
        setBalance("00000000002", "0.05");
        setBalance("00000000003", "1234.56");
        setBalance("00000000004", "999999999.99");
        setBalance("00000000005", "9999999999.99");
        openBillPayment(screen);

        lookUp(screen, "00000000039");
        lookupPage("00000000039", "+0000000843.00").on(screen);

        lookUp(screen, "00000000002");
        lookupPage("00000000002", "+0000000000.05").on(screen);

        lookUp(screen, "00000000003");
        lookupPage("00000000003", "+0000001234.56").on(screen);

        lookUp(screen, "00000000004");
        lookupPage("00000000004", "+0999999999.99").on(screen);

        lookUp(screen, "00000000005");
        lookupPage("00000000005", "+9999999999.99").on(screen);
    }

    /**
     * A number no account has, on the form as it arrived: 'Account ID NOT found...', the number
     * as typed, no balance, no confirmation.
     */
    @TestTemplate
    void aNumberNoAccountHasIsNotFound(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, "99999999999");

        new Shown().number("99999999999").message("Account ID NOT found...").on(screen);
    }

    /**
     * A number not found after an account was looked up: the balance of the account before
     * stays on the page beside the number that was not found.
     */
    @TestTemplate
    void aNumberNotFoundAfterALookupKeepsTheBalanceOfTheAccountBefore(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        lookUp(screen, "99999999999");

        new Shown().number("99999999999").balance("+0000000194.00").message("Account ID NOT found...").on(screen);
    }

    /**
     * Y beside a number no account has: 'Account ID NOT found...', nothing paid, and the Y stays
     * in the field. The Y that stays is sent again: the number overtyped with that of account 1
     * and Enter pays account 1 at once, with no page asking for a confirmation.
     */
    @TestTemplate
    void yBesideANumberNotFoundStaysAndPaysTheNextAccountAtOnce(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "99999999999", "Y");
        new Shown().number("99999999999").confirmation("Y").message("Account ID NOT found...").on(screen);
        assertAccount1Unpaid();

        lookUp(screen, "00000000001");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * The account file cannot be opened: the read ends in the arm for any other response,
     * 'Unable to lookup Account...', with the number as typed and no balance; with Y the same,
     * the Y kept and nothing written. The message carries no response number. The conversation
     * goes on: F4 clears, and F3 leads to the menu.
     */
    @TestTemplate
    void anAccountFileThatCannotBeOpenedIsAnsweredWithItsMessage(ScreenTestContext screen) throws Exception {
        openBillPayment(screen);
        takeAway(ScreenData.File.ACCTDAT);

        lookUp(screen, "00000000001");
        new Shown().number("00000000001").message("Unable to lookup Account...").on(screen);

        answer(screen, "Y");
        new Shown().number("00000000001").confirmation("Y").message("Unable to lookup Account...").on(screen);
        assertNoTransactionWritten();

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * The account deleted between the lookup and the confirmation: the confirming Enter reads
     * the account again and does not find it. 'Account ID NOT found...' with the number, the
     * balance the page still carried and the Y; no transaction is written.
     */
    @TestTemplate
    void anAccountDeletedBeforeTheConfirmationIsNotFound(ScreenTestContext screen) throws Exception {
        openLookupPageOfAccount1(screen);
        deleteAccount(ACCOUNT_1);

        answer(screen, "Y");

        new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y").message("Account ID NOT found...")
                .on(screen);
        assertNoTransactionWritten();
        assertNull(stored(ScreenData.File.ACCTDAT, ACCOUNT_1), "the deleted account is on file again");
    }

    /** On an account file that holds no record every number is not found. */
    @TestTemplate
    void withAnEmptyAccountFileEveryNumberIsNotFound(ScreenTestContext screen) throws Exception {
        empty(ScreenData.File.ACCTDAT);
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).message("Account ID NOT found...").on(screen);

        send(screen, ACCOUNT_2, "Y");
        new Shown().number(ACCOUNT_2).confirmation("Y").message("Account ID NOT found...").on(screen);
        assertNoTransactionWritten();
    }

    /**
     * An account that has no card in the cross-reference is paid all the same: the read of the
     * cross-reference does not find it, and the program goes on. The answer is the paid page
     * with the success message, not 'Account ID NOT found...'; the transaction is written with
     * its amount and the account's balance is 0.00. The card number of the transaction is
     * whatever the program's storage held and is not asserted.
     */
    @TestTemplate
    void anAccountWithoutACardIsPaidAllTheSame(ScreenTestContext screen) throws Exception {
        deleteCrossReference(CARD_1, ACCOUNT_1);
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        String written = stored(ScreenData.File.TRANSACT, "0000000996722788");
        assertEquals("0000000996722788" + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE" + " ".repeat(79),
                written.substring(0, 132), "bytes 0 to 131 of the transaction");
        assertEquals("999999999" + "BILL PAYMENT" + " ".repeat(38) + "N/A" + " ".repeat(47) + "N/A" + " ".repeat(7),
                written.substring(143, 262), "bytes 143 to 261 of the transaction");
        assertEquals("2024-01-15 08:30:00.000000" + "2024-01-15 08:30:00.000000", written.substring(278, 330),
                "the two timestamps");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * The cross-reference is read on the paying path only: an account without a card is looked
     * up like any other and gets the request for the confirmation.
     */
    @TestTemplate
    void anAccountWithoutACardIsLookedUpLikeAnyOther(ScreenTestContext screen) throws Exception {
        deleteCrossReference(CARD_1, ACCOUNT_1);
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);

        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
    }

    /**
     * The cross-reference cannot be opened: 'Unable to lookup XREF AIX file...' is sent and
     * replaced within the same answer, because the program goes on: the page shown is the paid
     * page with the success message, the transaction is written and the account's balance is
     * 0.00.
     */
    @TestTemplate
    void aCrossReferenceFileThatCannotBeOpenedDoesNotStopThePayment(ScreenTestContext screen) throws Exception {
        openBillPayment(screen);
        takeAway(ScreenData.File.CCXREF);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        String written = stored(ScreenData.File.TRANSACT, "0000000996722788");
        assertEquals("0000000996722788" + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE" + " ".repeat(79),
                written.substring(0, 132), "bytes 0 to 131 of the transaction");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * An account with two cards is paid all the same, with the card of the first of its two
     * cross-references, the lower card number: with card 4000000000000001 added to account
     * 00000000001 beside its 9680294154603697, the answer is the paid page with the success
     * message, the balance is 0.00 and the transaction carries 4000000000000001.
     */
    @TestTemplate
    void anAccountWithTwoCardsIsPaidWithItsLowerCardNumber(ScreenTestContext screen) {
        reseed(data -> {
            SampleData.load(data);
            data.add(ScreenData.File.CCXREF, crossReference("4000000000000001", "000000001", ACCOUNT_1));
        });
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", "4000000000000001");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * The new id is the highest id on file plus one, whatever the other ids are: with a
     * transaction 0000001000000000 added behind the sample's last, the payment gets
     * 0000001000000001 and gaps below are not filled.
     */
    @TestTemplate
    void theNewIdIsTheHighestIdPlusOne(ScreenTestContext screen) throws Exception {
        addTransaction(purchase("0000001000000000"));
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000001000000001.").on(screen);
        assertPayment("0000001000000001", "194.00", CARD_1);
        assertNull(stored(ScreenData.File.TRANSACT, "0000000996722788"), "the id behind the sample's last was used");
        assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }

    /**
     * The transaction file cannot be opened. A lookup still works: the file is read on the
     * paying path only. With Y the browse does not start and the last page sent shows 'Unable to
     * lookup Transaction...' with the number, the balance and the Y; no transaction is written
     * and the account keeps its balance.
     */
    @TestTemplate
    void aTransactionFileThatCannotBeOpenedEndsThePaymentWithItsMessage(ScreenTestContext screen) throws Exception {
        openBillPayment(screen);
        takeAway(ScreenData.File.TRANSACT);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

        answer(screen, "Y");
        new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                .message("Unable to lookup Transaction...").on(screen);
        assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);
    }

    /**
     * A transaction file that holds no record: the backward read meets the end of the file,
     * and the first transaction gets the id 0000000000000001; a second payment in the same
     * conversation gets 0000000000000002.
     */
    @TestTemplate
    void theFirstTransactionOfAnEmptyFileGetsIdOne(ScreenTestContext screen) throws Exception {
        empty(ScreenData.File.TRANSACT);
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000000000001.").on(screen);
        assertPayment("0000000000000001", "194.00", CARD_1);
        assertEquals(1, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);

        send(screen, ACCOUNT_2, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000000000002.").on(screen);
        assertPayment("0000000000000002", "158.00", CARD_2);
        assertEquals(2, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }

    /**
     * The highest id is 9999999999999999: adding one to sixteen digits drops the seventeenth,
     * and the new id is 0000000000000000, the first record of the file in key order.
     */
    @TestTemplate
    void afterTheLargestIdTheNextIsAllZeros(ScreenTestContext screen) throws Exception {
        addTransaction(purchase("9999999999999999"));
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000000000000.").on(screen);
        assertPayment("0000000000000000", "194.00", CARD_1);
        assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * The highest id is fifteen digits and a last character that is no digit: that character
     * is read as the digit its code ends in before one is added, and the payment is made.
     * After '999999999999999A', A as 1, the new id is 9999999999999992; after
     * '999999999999999I', I as 9, sixteen nines and one more give 0000000000000000; after
     * fifteen nines and a blank, the blank as 0, it is 9999999999999991. Each payment writes
     * its transaction with its amount and card and leaves the balance at 0.00.
     */
    @TestTemplate
    void aLastCharacterThatIsNoDigitInTheHighestIdIsReadAsItsDigitBeforeOneIsAdded(ScreenTestContext screen)
            throws Exception {
        addTransaction(purchase("999999999999999A"));
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");
        paidPage("Payment successful.  Your Transaction ID is 9999999999999992.").on(screen);
        assertPayment("9999999999999992", "194.00", CARD_1);
        assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, "0000000996722788"), "the id behind the sample's last was used");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);

        deleteTransaction("999999999999999A");
        deleteTransaction("9999999999999992");
        addTransaction(purchase("999999999999999I"));
        send(screen, ACCOUNT_2, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000000000000.").on(screen);
        assertPayment("0000000000000000", "158.00", CARD_2);
        assertAccount(ACCOUNT_2, "Y", "0.00", REST_OF_ACCOUNT_2);

        deleteTransaction("999999999999999I");
        deleteTransaction("0000000000000000");
        addTransaction(purchase("999999999999999 "));
        send(screen, "00000000003", "Y");
        paidPage("Payment successful.  Your Transaction ID is 9999999999999991.").on(screen);
        assertPayment("9999999999999991", "147.00", "3999169246375885");
        assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }

    /**
     * The id worked out is on file already (the id after 9999999999999999 is 0000000000000000,
     * and both are there): 'Tran ID already exist...' with the number, the balance and the Y
     * kept. No transaction is written, yet the account is rewritten with the amount taken off:
     * its balance is 0.00. Enter again with nothing touched: 'You have nothing to pay...'.
     */
    @TestTemplate
    void anIdThatIsOnFileAlreadyIsRefusedAndTheDebtIsGoneAllTheSame(ScreenTestContext screen) {
        reseed(data -> {
            SampleData.load(data);
            data.add(ScreenData.File.TRANSACT, purchase("9999999999999999"));
            data.add(ScreenData.File.TRANSACT, purchase("0000000000000000"));
        });
        Map<String, String> transactionsBefore = allRecords().get("TRANSACT");
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");
        new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y").message("Tran ID already exist...")
                .on(screen);
        assertEquals(transactionsBefore, allRecords().get("TRANSACT"), "the transaction file changed");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);

        screen.pressEnter();
        new Shown().number("00000000001").balance("+0000000000.00").confirmation("Y")
                .message("You have nothing to pay...").on(screen);
        assertEquals(transactionsBefore, allRecords().get("TRANSACT"), "the transaction file changed");
    }
}
