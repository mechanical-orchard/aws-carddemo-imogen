package carddemo.screens.cobil00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page of Bill Payment from one answer to the next (COBIL00C
 * SEND-BILLPAY-SCREEN, RECEIVE-BILLPAY-SCREEN, INITIALIZE-ALL-FIELDS and map COBIL0A): which
 * fields can be typed into, what each answer leaves in the account number, the balance and the
 * confirmation, that one message is shown per answer, and the header.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cPageScreenTest extends Cobil00cConversation {

    /**
     * Protection never changes and the header is built anew on every send: on the form as it
     * arrived, on the page that asks for the confirmation, after 'Account ID NOT found...', on
     * the paid page, after 'You have nothing to pay...', after an invalid key, after F4 and
     * after Clear the account number and the confirmation can be typed into, the other eight
     * fields cannot, and the header shows CB00, COBIL00C, the two titles, the date and the time.
     */
    @TestTemplate
    void headerAndProtectionAreTheSameOnEveryAnswer(ScreenTestContext screen) {
        openBillPayment(screen);
        emptyForm().on(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        new Shown().number(NO_SUCH_ACCOUNT).balance(BALANCE_1).message(NOT_FOUND).on(screen);

        send(screen, ACCOUNT_1, "Y");
        paidPage(PAID_FIRST).on(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").message(NOTHING_TO_PAY).on(screen);

        screen.pressFunctionKey("F5");
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").message(INVALID_KEY).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        Keys.clear(screen);
        new Shown().message(INVALID_KEY).on(screen);
    }

    /**
     * The confirmation is open on the form before any lookup, and the account number stays open
     * after one: a Y typed on the form as it arrived is received, and a number typed over a
     * looked-up one is the number that is read.
     */
    @TestTemplate
    void bothInputsAreOpenBeforeAndAfterALookup(ScreenTestContext screen) {
        openBillPayment(screen);
        screen.assertEditable("CONFIRM");
        screen.assertEditable("ACTIDIN");

        answer(screen, "Y");
        new Shown().confirmation("Y").message(EMPTY_ACCOUNT).on(screen);

        screen.clearField("CONFIRM");
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);

        lookUp(screen, ACCOUNT_2);
        lookupPage(ACCOUNT_2, BALANCE_2).on(screen);
    }

    /**
     * What each answer leaves in the three fields. Blanked by F4, by N and by a payment; the
     * balance filled from the account and the other two as received by a lookup; all three as
     * received by a refusal that reads nothing, so a refused y, an n beside an empty number and
     * a number in lower case come back as typed, not in upper case.
     */
    @TestTemplate
    void whatEachAnswerLeavesInTheThreeFields(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "abc", "y");
        new Shown().number("abc").confirmation("y").message(NOT_FOUND).on(screen);

        screen.clearField("ACTIDIN");
        answer(screen, "n");
        new Shown().confirmation("n").message(EMPTY_ACCOUNT).on(screen);

        send(screen, ACCOUNT_1, "n");
        emptyForm().on(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);

        answer(screen, "y");
        paidPage(PAID_FIRST).on(screen);
    }

    /**
     * The balance on the page can belong to another account than the number beside it: it
     * comes back with every key and is sent again unless the program reads an account. After
     * the lookup of account 1 it stays under 'Account ID NOT found...', under 'Invalid value.
     * Valid values are (Y/N)...', under the invalid-key message and under 'Acct ID can NOT be
     * empty...', and is replaced by the next successful read.
     */
    @TestTemplate
    void theBalanceStaysUnderEveryRefusalThatReadsNothing(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        lookUp(screen, "99999999999");
        new Shown().number("99999999999").balance("+0000000194.00").message("Account ID NOT found...").on(screen);

        answer(screen, "X");
        new Shown().number("99999999999").balance("+0000000194.00").confirmation("X")
                .message("Invalid value. Valid values are (Y/N)...").on(screen);

        screen.pressFunctionKey("F5");
        new Shown().number("99999999999").balance("+0000000194.00").confirmation("X")
                .message("Invalid key pressed. Please see below...").on(screen);

        screen.clearField("ACTIDIN");
        screen.pressEnter();
        new Shown().balance("+0000000194.00").confirmation("X").message("Acct ID can NOT be empty...").on(screen);

        screen.clearField("CONFIRM");
        lookUp(screen, ACCOUNT_2);
        lookupPage(ACCOUNT_2, "+0000000158.00").on(screen);
    }

    /**
     * One message per answer: the request for the confirmation, then nothing after F4, then
     * 'Acct ID can NOT be empty...', then the request again and alone; no message survives the
     * next key.
     */
    @TestTemplate
    void oneMessagePerAnswerAndNoneSurvivesTheNextKey(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressEnter();
        new Shown().message("Acct ID can NOT be empty...").on(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance(BALANCE_1).message("Confirm to make a bill payment...").on(screen);

        answer(screen, "N");
        emptyForm().on(screen);
    }

    /**
     * The paid page tells the transaction id and nothing else: the account number, the balance
     * that was paid and the Y are blank. To see the new balance the account is looked up
     * again: 'You have nothing to pay...' with '+0000000000.00'.
     */
    @TestTemplate
    void thePaidPageNamesOnlyTheTransaction(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);

        answer(screen, "Y");
        new Shown().number("").balance("").confirmation("")
                .message("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance("+0000000000.00").message("You have nothing to pay...").on(screen);
    }

    /**
     * The balance is shown whole at both ends of what the record can hold: 9999999999.99 as
     * '+9999999999.99' with the request for the confirmation, and -9999999999.99 as
     * '-9999999999.99' with 'You have nothing to pay...'.
     */
    @TestTemplate
    void theLargestAndTheSmallestBalanceAreShownWhole(ScreenTestContext screen) throws Exception {
        setBalance(ACCOUNT_1, "9999999999.99");
        setBalance(ACCOUNT_2, "-9999999999.99");
        openBillPayment(screen);

        lookUp(screen, ACCOUNT_1);
        new Shown().number(ACCOUNT_1).balance("+9999999999.99").message("Confirm to make a bill payment...").on(screen);

        lookUp(screen, ACCOUNT_2);
        new Shown().number(ACCOUNT_2).balance("-9999999999.99").message("You have nothing to pay...").on(screen);
    }
}
