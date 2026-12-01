package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The confirmation and the balance rule of Bill Payment (COBIL00C PROCESS-ENTER-KEY, lines 173
 * to 206): Y and y pay, N and n clear the form, nothing or a space look the account up, any
 * other character is 'Invalid value. Valid values are (Y/N)...'; and an account whose balance is
 * not above zero has nothing to pay. One refusal is given per Enter, in the order of the
 * checks: empty number, confirmation, account read, balance.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cConfirmationScreenTest extends Cobil00cConversation {

    /**
     * An account with a balance of zero: 'You have nothing to pay...', the balance shown as
     * '+0000000000.00', no request for a confirmation; nothing is written.
     */
    @TestTemplate
    void anAccountWithABalanceOfZeroHasNothingToPay(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "0.00");
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);

        new Shown().number("00000000001").balance("+0000000000.00").message("You have nothing to pay...").on(screen);
        assertNoTransactionWritten();
    }

    /**
     * An account with a negative balance cannot be paid either: -50.00 is shown as
     * '-0000000050.00' and -0.01 as '-0000000000.01', the sign first, each with 'You have
     * nothing to pay...'.
     */
    @TestTemplate
    void anAccountWithANegativeBalanceHasNothingToPay(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "-50.00");
        setBalance(ACCOUNT_2, "-0.01");
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance("-0000000050.00").message("You have nothing to pay...").on(screen);

        lookUp(screen, ACCOUNT_2);
        new Shown().number(ACCOUNT_2).balance("-0000000000.01").message("You have nothing to pay...").on(screen);
        assertNoTransactionWritten();
    }

    /**
     * Y for an account with a balance of zero is refused and writes nothing; the Y stays in the
     * field, and Enter again gives the same answer. Every file is as it was.
     */
    @TestTemplate
    void yForAnAccountThatOwesNothingWritesNothing(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "0.00");
        Map<String, Map<String, String>> before = allRecords();
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").confirmation("Y").message("You have nothing to pay...")
                .on(screen);

        screen.pressEnter();
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").confirmation("Y").message("You have nothing to pay...")
                .on(screen);
        assertEquals(before, allRecords(), "a record changed");
    }

    /** Y for an account with a negative balance: refused, the Y kept, no transaction with a negative amount. */
    @TestTemplate
    void yForAnAccountThatIsOwedWritesNothing(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "-50.00");
        Map<String, Map<String, String>> before = allRecords();
        openBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        new Shown().number(ACCOUNT_1).balance("-0000000050.00").confirmation("Y").message("You have nothing to pay...")
                .on(screen);
        assertEquals(before, allRecords(), "a record changed");
    }

    /**
     * The smallest balance that can be paid is one cent: 0.01 is shown as '+0000000000.01' with
     * the request for the confirmation, and Y pays it: a transaction of 0.01, the balance 0.00.
     */
    @TestTemplate
    void theSmallestBalanceThatCanBePaidIsOneCent(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "0.01");
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000000.01").on(screen);

        answer(screen, "Y");
        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "0.01", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /** A lower-case y confirms like Y: the payment is made. */
    @TestTemplate
    void lowerCaseYPays(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        answer(screen, "y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", CARD_1);
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /** A lower-case n declines like N: the form is cleared with no message, and nothing is written. */
    @TestTemplate
    void lowerCaseNClearsTheForm(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        answer(screen, "n");

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * A confirmation of one space beside an account number is the lookup: the page that asks
     * for the confirmation, not 'Invalid value. Valid values are (Y/N)...'.
     */
    @TestTemplate
    void aConfirmationOfOneSpaceIsALookup(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, ACCOUNT_1, " ");

        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
        assertAccount1Unpaid();
    }

    /** A Y typed and overtyped with a space on the page that asks for the confirmation: a lookup, no payment. */
    @TestTemplate
    void aYTypedAndBlankedIsALookup(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");
        screen.clearField("CONFIRM");

        screen.pressEnter();

        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
        assertAccount1Unpaid();
    }

    /** A Y typed and erased on the page that asks for the confirmation: the field holds nothing, a lookup, no payment. */
    @TestTemplate
    void aYTypedAndErasedIsALookup(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.fillIn("CONFIRM", "Y");
        Keys.eraseEof(screen, "CONFIRM");

        screen.pressEnter();

        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
        assertAccount1Unpaid();
    }

    /**
     * A refused confirmation overtyped with a space: after 'Invalid value. Valid values are
     * (Y/N)...' with the X shown, the blanked field is no confirmation and the answer is the
     * lookup.
     */
    @TestTemplate
    void aRefusedConfirmationBlankedIsALookup(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        answer(screen, "X");
        new Shown().number(ACCOUNT_1).balance(BALANCE_1).confirmation("X").message(INVALID_CONFIRMATION).on(screen);
        screen.clearField("CONFIRM");

        screen.pressEnter();

        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
    }

    /**
     * Any other character as confirmation: X, 1, 0, J, a question mark, a hyphen and S are each
     * 'Invalid value. Valid values are (Y/N)...' with the number and the balance as received and
     * the character as typed; nothing is read or written. Corrected to Y, the payment is made.
     */
    @TestTemplate
    void anyOtherConfirmationIsRefusedUntilItIsCorrectedToY(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        for (String other : new String[] {"X", "1", "0", "J", "?", "-", "S"}) {
            answer(screen, other);
            new Shown().number("00000000001").balance("+0000000194.00").confirmation(other)
                    .message("Invalid value. Valid values are (Y/N)...").on(screen);
        }
        assertAccount1Unpaid();

        answer(screen, "Y");
        paidPage(PAID_FIRST).on(screen);
    }

    /** A refused confirmation corrected to N clears the form. */
    @TestTemplate
    void aRefusedConfirmationCorrectedToNClearsTheForm(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        answer(screen, "X");
        new Shown().number(ACCOUNT_1).balance(BALANCE_1).confirmation("X").message(INVALID_CONFIRMATION).on(screen);

        answer(screen, "N");

        emptyForm().on(screen);
        assertAccount1Unpaid();
    }

    /**
     * The confirmation is judged before the account is read: an X beside a number no account
     * has is 'Invalid value. Valid values are (Y/N)...', not 'Account ID NOT found...'; with the
     * X blanked the same number is then not found.
     */
    @TestTemplate
    void theConfirmationIsJudgedBeforeTheAccountIsRead(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "99999999999", "X");
        new Shown().number("99999999999").confirmation("X").message("Invalid value. Valid values are (Y/N)...")
                .on(screen);

        screen.clearField("CONFIRM");
        screen.pressEnter();
        new Shown().number("99999999999").message("Account ID NOT found...").on(screen);
    }

    /**
     * One refusal per Enter, the earlier check first: a number no account has with Y is not
     * found and nothing is paid; an account that owes nothing asked with X is the invalid value,
     * not 'You have nothing to pay...', and its balance is not shown.
     */
    @TestTemplate
    void theAccountIsReadAfterTheConfirmationAndTheBalanceIsJudgedLast(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_2, "0.00");
        openBillPayment(screen);

        send(screen, "99999999999", "Y");
        new Shown().number("99999999999").confirmation("Y").message("Account ID NOT found...").on(screen);

        screen.pressFunctionKey("F4");
        send(screen, ACCOUNT_2, "X");
        new Shown().number(ACCOUNT_2).confirmation("X").message("Invalid value. Valid values are (Y/N)...").on(screen);

        screen.clearField("CONFIRM");
        screen.pressEnter();
        new Shown().number(ACCOUNT_2).balance("+0000000000.00").message("You have nothing to pay...").on(screen);
        assertNoTransactionWritten();
    }

    /**
     * The form looks at neither the status nor the expiry date of the account: an account with
     * status N that expired in 2020 is looked up and paid like any other, and status and dates
     * are unchanged in the record.
     */
    @TestTemplate
    void anInactiveAndExpiredAccountIsPaidLikeAnyOther(ScreenTestContext screen) throws Exception {
        setStatusAndExpiry(ACCOUNT_1, "N", "2020-01-01");
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

        answer(screen, "Y");
        paidPage(PAID_FIRST).on(screen);
        assertPayment(FIRST_NEW_ID, "194.00", CARD_1);
        assertAccount(ACCOUNT_1, "N", "0.00", "00000020200{" + "00000010200{" + "2014-11-20" + "2020-01-01" + "2025-05-20"
                + "00000000000{" + "00000000000{" + "A000000000" + " ".repeat(10) + " ".repeat(178));
        assertEquals(301, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }
}
