package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a payment writes (COBIL00C PROCESS-ENTER-KEY 210 to 235, WRITE-TRANSACT-FILE,
 * UPDATE-ACCTDAT-FILE): one transaction for the whole balance as the confirming Enter read it,
 * and the account with that amount taken off; and what it does not write.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cPaymentScreenTest extends Cobil00cConversation {

    private static String hex(String key) {
        return HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** A file's records without the one that has this key. */
    private static Map<String, String> without(Map<String, String> records, String key) {
        Map<String, String> rest = new TreeMap<>(records);
        rest.remove(hex(key));
        return rest;
    }

    /**
     * The transaction record of a payment, field by field: id 0000000996722788, type '02',
     * category '0002', source 'POS TERM', description 'BILL PAYMENT - ONLINE', amount 194.00,
     * merchant id '999999999', merchant name 'BILL PAYMENT', city and ZIP 'N/A', card
     * 9680294154603697 and both timestamps '2024-01-15 08:30:00.000000'; its unused end is
     * blank like that of the record read before it. The 300 records that were there are
     * unchanged.
     */
    @TestTemplate
    void theTransactionRecordOfAPayment(ScreenTestContext screen) {
        Map<String, String> before = allRecords().get("TRANSACT");
        openLookupPageOfAccount1(screen);

        answer(screen, "Y");

        paidPage(PAID_FIRST).on(screen);
        assertPayment("0000000996722788", "194.00", "9680294154603697", "2024-01-15 08:30:00.000000");
        assertEquals(" ".repeat(20), unusedEndOf("0000000996722788"), "bytes 330 to 349");
        Map<String, String> after = allRecords().get("TRANSACT");
        assertEquals(301, after.size(), "records on TRANSACT");
        assertEquals(before, without(after, "0000000996722788"), "a transaction that was there changed");
    }

    /**
     * The amount is the whole balance, always positive: balances of 1234.56, 500.05 and
     * 999999999.99 are each paid in full by one transaction of that amount, and each account's
     * balance is 0.00 afterward.
     */
    @TestTemplate
    void theAmountIsTheWholeBalance(ScreenTestContext screen) throws Exception {
        setBalance("00000000003", "1234.56");
        setBalance("00000000004", "500.05");
        setBalance("00000000005", "999999999.99");
        openBillPayment(screen);

        send(screen, "00000000003", "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "1234.56", "3999169246375885");
        assertEquals(new BigDecimal("0.00"), balanceOf("00000000003"), "balance of account 3");

        send(screen, "00000000004", "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722789.").on(screen);
        assertEquals(new BigDecimal("500.05"), amountOf("0000000996722789"), "amount of the second payment");
        assertEquals(new BigDecimal("0.00"), balanceOf("00000000004"), "balance of account 4");

        send(screen, "00000000005", "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722790.").on(screen);
        assertEquals(new BigDecimal("999999999.99"), amountOf("0000000996722790"),
                "amount of the third payment");
        assertEquals(new BigDecimal("0.00"), balanceOf("00000000005"), "balance of account 5");
    }

    /**
     * The amount paid is the balance on file at the confirming Enter, not the one the page
     * showed: with the balance changed from 194.00 to 250.75 between the two keys, the
     * transaction carries 250.75 and the balance is 0.00; no message says the balance had
     * changed.
     */
    @TestTemplate
    void theAmountIsTheBalanceOnFileAtTheConfirmingEnter(ScreenTestContext screen) throws Exception {
        openLookupPageOfAccount1(screen);
        setBalance(ACCOUNT_1, "250.75");

        answer(screen, "Y");

        paidPage(PAID_FIRST).on(screen);
        assertPayment("0000000996722788", "250.75", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * An account paid by someone else between the lookup and the confirmation: the confirming
     * Enter reads a balance of 0.00 and answers 'You have nothing to pay...' with that balance
     * and the Y; no transaction is written.
     */
    @TestTemplate
    void aBalanceSettledBeforeTheConfirmationIsNothingToPay(ScreenTestContext screen) throws Exception {
        openLookupPageOfAccount1(screen);
        setBalance(ACCOUNT_1, "0.00");

        answer(screen, "Y");

        new Shown().number(ACCOUNT_1).balance("+0000000000.00").confirmation("Y").message("You have nothing to pay...")
                .on(screen);
        assertNoTransactionWritten();
    }

    /**
     * A balance of 1234567890.12 is not paid in full: the amount has nine digits before the
     * point, so the transaction carries 234567890.12 and the leading billion stays as
     * the balance. A further lookup shows '+1000000000.00', and a further payment writes a
     * transaction of 0.00 and leaves the balance where it is.
     */
    @TestTemplate
    void aBalanceOfTenDigitsLosesItsFirstDigitInTheAmount(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "1234567890.12");
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "234567890.12", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "1000000000.00", REST_OF_ACCOUNT_1);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+1000000000.00").on(screen);

        answer(screen, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722789.").on(screen);
        assertPayment("0000000996722789", "0.00", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "1000000000.00", REST_OF_ACCOUNT_1);
    }

    /** A balance of exactly 1000000000.00: the first payment already is a transaction of 0.00, and the balance stays. */
    @TestTemplate
    void aBalanceOfOneBillionWritesATransactionOfZero(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_2, "1000000000.00");
        openBillPayment(screen);

        send(screen, ACCOUNT_2, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "0.00", CARD_2);
        assertAccount(ACCOUNT_2, "Y", "1000000000.00", REST_OF_ACCOUNT_2);
    }

    /**
     * The largest balance the record can hold, 9999999999.99, is paid in part: the page that
     * answers is the paid page with its message and blank fields, the transaction carries
     * 999999999.99, the largest amount it can hold, and nine billion stay as the
     * balance.
     */
    @TestTemplate
    void theLargestBalanceIsPaidUpToTheLargestAmountAndTheRestStays(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "9999999999.99");
        openBillPayment(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+9999999999.99").on(screen);

        answer(screen, "Y");

        new Shown().number("").balance("").confirmation("")
                .message("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "999999999.99", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "9000000000.00", REST_OF_ACCOUNT_1);
        assertEquals(301, count(ScreenData.File.TRANSACT), "records on TRANSACT");

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+9000000000.00").on(screen);
    }

    /**
     * The unused twenty bytes at the end of the new record are those of the record that had
     * the highest id, which was read into the same area: with a last transaction that carries
     * 'KEPT-FROM-THE-LAST-1' there, the new record carries the same.
     */
    @TestTemplate
    void theUnusedEndOfTheNewRecordIsThatOfTheHighestRecord(ScreenTestContext screen) throws Exception {
        byte[] last = purchase("0000000999999999");
        System.arraycopy("KEPT-FROM-THE-LAST-1".getBytes(StandardCharsets.ISO_8859_1), 0, last, 330, 20);
        addTransaction(last);
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000001000000000.").on(screen);
        assertPayment("0000001000000000", "194.00", CARD_1);
        assertEquals("KEPT-FROM-THE-LAST-1", unusedEndOf("0000001000000000"), "bytes 330 to 349");
    }

    /**
     * The account record a payment rewrites: only the balance changes. Status, both limits, the
     * three dates, the cycle credit and debit, the ZIP, the group and the unused bytes of an
     * account that fills them are as before, the payment is not added to the cycle's credits,
     * and the other accounts are unchanged.
     */
    @TestTemplate
    void onlyTheBalanceOfTheAccountChanges(ScreenTestContext screen) {
        withAccount60("4321.09");
        Map<String, String> before = allRecords().get("ACCTDAT");
        openBillPayment(screen);

        send(screen, ACCOUNT_60, "Y");

        paidPage(PAID_FIRST).on(screen);
        assertPayment(FIRST_NEW_ID, "4321.09", CARD_60);
        assertAccount(ACCOUNT_60, "Y", "0.00", "00000075000{" + "00000007505{" + "2020-02-29" + "2027-12-31" + "2024-06-30"
                + "00000000123D" + "00000000567Q" + "98101-1234" + "GOLDMEMBER" + " ".repeat(178));
        assertEquals(without(before, ACCOUNT_60), without(allRecords().get("ACCTDAT"), ACCOUNT_60),
                "another account changed");
    }

    /**
     * What a payment does not write: the cross-reference, the card file, the customer file and
     * the user file are the same before and after; the transaction file differs by the one new
     * record and the account file by the one account.
     */
    @TestTemplate
    void aPaymentWritesNothingElse(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openLookupPageOfAccount1(screen);

        answer(screen, "Y");

        paidPage(PAID_FIRST).on(screen);
        Map<String, Map<String, String>> after = allRecords();
        for (String file : new String[] {"CCXREF", "CARDDAT", "CUSTDAT", "USRSEC"}) {
            assertEquals(before.get(file), after.get(file), file + " changed");
        }
        assertEquals(before.get("TRANSACT"), without(after.get("TRANSACT"), FIRST_NEW_ID), "TRANSACT beyond the new record");
        assertEquals(without(before.get("ACCTDAT"), ACCOUNT_1), without(after.get("ACCTDAT"), ACCOUNT_1),
                "ACCTDAT beyond account 1");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * No answer but a confirmed payment changes a record: an empty Enter, a number not found, a
     * lookup, an invalid confirmation, N, an invalid key with Y typed, F4, another lookup, Clear
     * and F3 leave every file as it was, although the account was read for update three times.
     */
    @TestTemplate
    void noAnswerButAPaymentChangesARecord(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openBillPayment(screen);

        screen.pressEnter();
        new Shown().message(EMPTY_ACCOUNT).on(screen);
        lookUp(screen, NO_SUCH_ACCOUNT);
        new Shown().number(NO_SUCH_ACCOUNT).message(NOT_FOUND).on(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);
        answer(screen, "X");
        new Shown().number(ACCOUNT_1).balance(BALANCE_1).confirmation("X").message(INVALID_CONFIRMATION).on(screen);
        answer(screen, "N");
        emptyForm().on(screen);
        screen.fillIn("ACTIDIN", ACCOUNT_1);
        screen.fillIn("CONFIRM", "Y");
        screen.pressFunctionKey("F5");
        new Shown().number(ACCOUNT_1).confirmation("Y").message(INVALID_KEY).on(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);
        Keys.clear(screen);
        new Shown().message(INVALID_KEY).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        assertEquals(before, allRecords(), "a record changed");
    }

    /**
     * A lookup holds nothing once it is answered and leaves the record as it was, byte for
     * byte: an account whose balance is on the page can be changed and then deleted from under
     * it, and the page neither prevents nor notices it until the next Enter reads the file.
     */
    @TestTemplate
    void aLookupHoldsNothingAndChangesNothing(ScreenTestContext screen) throws Exception {
        Map<String, Map<String, String>> before = allRecords();
        openLookupPageOfAccount1(screen);
        assertEquals(before, allRecords(), "the lookup changed a record");

        setBalance(ACCOUNT_1, "77.77");
        screen.pressEnter();
        lookupPage(ACCOUNT_1, "+0000000077.77").on(screen);

        deleteAccount(ACCOUNT_1);
        screen.pressEnter();
        new Shown().number(ACCOUNT_1).balance("+0000000077.77").message(NOT_FOUND).on(screen);
    }

    /**
     * Payments in a row, each with the id the file gives then: account 1 gets 0000000996722788,
     * account 2 gets 0000000996722789 with its 158.00 and its card, and account 1 once more is
     * 'You have nothing to pay...' with the Y kept. The file holds 302 transactions.
     */
    @TestTemplate
    void paymentsInARowEachGetTheNextId(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        answer(screen, "Y");
        new Shown().message("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);

        send(screen, "00000000002", "Y");
        new Shown().message("Payment successful.  Your Transaction ID is 0000000996722789.").on(screen);
        assertPayment("0000000996722789", "158.00", "0923877193247330");

        send(screen, "00000000001", "Y");
        new Shown().number("00000000001").balance("+0000000000.00").confirmation("Y")
                .message("You have nothing to pay...").on(screen);
        assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, "0000000996722790"), "a third transaction was written");
    }

    /**
     * What identifies the account that is paid is the number received with the Enter that
     * carries the Y, and nothing else: with account 1 looked up and its balance on the page,
     * the number overtyped with that of account 2 and Y pays account 2, 158.00 with its card,
     * and leaves account 1 unpaid.
     */
    @TestTemplate
    void theAccountPaidIsTheOneTypedWithTheY(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        send(screen, "00000000002", "Y");

        paidPage(PAID_FIRST).on(screen);
        assertPayment("0000000996722788", "158.00", "0923877193247330");
        assertAccount(ACCOUNT_2, "Y", "0.00", REST_OF_ACCOUNT_2);
        assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);
        assertEquals(301, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }
}
