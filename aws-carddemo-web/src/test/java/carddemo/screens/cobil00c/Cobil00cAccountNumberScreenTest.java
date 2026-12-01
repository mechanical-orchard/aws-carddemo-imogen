package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The account number of Bill Payment (COBIL00C PROCESS-ENTER-KEY, lines 158 to 171). The one
 * check is that it is not empty; the map gives the field neither justification nor fill and the
 * program has no numeric test, so every other value is looked up as the key it makes, and a
 * value that no account has is 'Account ID NOT found...' and is shown again as typed. The key
 * is the eleven characters received, moved into a numeric field: the first ten stay what they
 * are, and the last is read as the digit its code ends in.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cAccountNumberScreenTest extends Cobil00cConversation {

    /** Types each value in turn with Enter; each is not found and is shown again exactly as typed, with no balance. */
    private static void notFoundAsTyped(ScreenTestContext screen, String... values) {
        for (String value : values) {
            lookUp(screen, value);
            new Shown().number(value).message("Account ID NOT found...").on(screen);
        }
    }

    /**
     * The account number untouched, Enter: 'Acct ID can NOT be empty...', the three fields
     * empty; no file is read.
     */
    @TestTemplate
    void anUntouchedAccountNumberIsRefused(ScreenTestContext screen) {
        openBillPayment(screen);

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
        assertAccount1Unpaid();
    }

    /**
     * An account number of spaces is refused like one that holds nothing: one space, and
     * eleven spaces, each 'Acct ID can NOT be empty...' with the field blank.
     */
    @TestTemplate
    void anAccountNumberOfSpacesIsRefused(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, " ");
        new Shown().message("Acct ID can NOT be empty...").on(screen);

        lookUp(screen, " ".repeat(11));
        new Shown().message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * An account number typed and then overtyped with spaces on a form that was sent with the
     * field empty: 'Acct ID can NOT be empty...', no lookup.
     */
    @TestTemplate
    void anAccountNumberTypedAndBlankedIsRefused(ScreenTestContext screen) {
        openBillPayment(screen);
        screen.fillIn("ACTIDIN", "00000000001");
        screen.clearField("ACTIDIN");

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * An account number typed and then erased on a form that was sent with the field empty:
     * the field holds nothing, 'Acct ID can NOT be empty...', no lookup.
     */
    @TestTemplate
    void anAccountNumberTypedAndErasedIsRefused(ScreenTestContext screen) {
        openBillPayment(screen);
        screen.fillIn("ACTIDIN", "00000000001");
        Keys.eraseEof(screen, "ACTIDIN");

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * The account number overtyped with spaces after a lookup: 'Acct ID can NOT be empty...',
     * and the balance read before stays on the page, as received.
     */
    @TestTemplate
    void anAccountNumberBlankedAfterALookupIsRefusedAndTheBalanceStays(ScreenTestContext screen) {
        openLookupPageOfAccount1(screen);
        screen.clearField("ACTIDIN");

        screen.pressEnter();

        new Shown().balance("+0000000194.00").message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * The account number overtyped with spaces after 'Account ID NOT found...': the answer is
     * 'Acct ID can NOT be empty...', not the not-found message again.
     */
    @TestTemplate
    void anAccountNumberBlankedAfterItWasNotFoundIsRefusedAsEmpty(ScreenTestContext screen) {
        openBillPayment(screen);
        lookUp(screen, "99999999999");
        new Shown().number("99999999999").message(NOT_FOUND).on(screen);
        screen.clearField("ACTIDIN");

        screen.pressEnter();

        new Shown().message("Acct ID can NOT be empty...").on(screen);
    }

    /**
     * The empty account number is judged before the confirmation: with Y nothing is paid, with
     * N the form is not cleared, with X there is no 'Invalid value. Valid values are
     * (Y/N)...'; each time 'Acct ID can NOT be empty...' with the confirmation kept as typed.
     */
    @TestTemplate
    void theEmptyAccountNumberIsJudgedBeforeTheConfirmation(ScreenTestContext screen) {
        openBillPayment(screen);

        answer(screen, "Y");
        new Shown().confirmation("Y").message("Acct ID can NOT be empty...").on(screen);

        answer(screen, "N");
        new Shown().confirmation("N").message("Acct ID can NOT be empty...").on(screen);

        answer(screen, "X");
        new Shown().confirmation("X").message("Acct ID can NOT be empty...").on(screen);
        assertAccount1Unpaid();
    }

    /**
     * Eleven digits an account has are the full key of the read: 00000000050, the last account
     * of the file, shows its balance of 492.00.
     */
    @TestTemplate
    void elevenDigitsOfAnAccountAreTheKey(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, "00000000050");

        new Shown().number("00000000050").balance("+0000000492.00").message("Confirm to make a bill payment...")
                .on(screen);
    }

    /**
     * A number shorter than eleven characters is not filled with zeros and not moved to the
     * right: '1', '50', '00001' and nine digits are each 'Account ID NOT found...' and are shown
     * again as typed, not as '00000000001'.
     */
    @TestTemplate
    void aShortAccountNumberIsNotFilledWithZeros(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, "1", "50", "00001", "000000001");
    }

    /** A short number with Y beside it: 'Account ID NOT found...', the Y kept, nothing paid. */
    @TestTemplate
    void aShortAccountNumberWithYPaysNothing(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "1", "Y");

        new Shown().number("1").confirmation("Y").message("Account ID NOT found...").on(screen);
        assertAccount1Unpaid();
    }

    /**
     * A leading or an inner space is part of the key: a space and ten digits, ten spaces and
     * '1', and '00000 00001' are not found and shown as typed; none is 'Acct ID can NOT be
     * empty...' and none is account 1.
     */
    @TestTemplate
    void spacesInTheAccountNumberArePartOfTheKey(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, " 0000000001", "          1", "00000 00001");
    }

    /**
     * A value that is not a number is looked up as typed: letters in upper and lower case,
     * signs, a decimal point, a currency sign and a comma are each 'Account ID NOT found...',
     * shown exactly as typed, with no balance; there is no message about digits.
     */
    @TestTemplate
    void anAccountNumberThatIsNoNumberIsLookedUpAsTyped(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, "ABCDEFGHIJ1", "abc", "A0000000001", "-1", "+1", "1.5", ".50", "$600", "1,000",
                "-0000000001");
        assertAccount1Unpaid();
    }

    /**
     * Eleven digits that no account has: 99999999999, 00000000000 and 00000000051, the number
     * behind the last account, are not found; the read is by the full key, so the next account
     * is never shown.
     */
    @TestTemplate
    void elevenDigitsNoAccountHasAreNotFound(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, "99999999999", "00000000000", "00000000051");
    }

    /**
     * Exactly ten digits are the account whose number is those ten digits followed by 0: the
     * field arrives as ten digits and a blank, and the blank in the last position of the key is
     * read as 0. '0000000006' is not found, there being no account 00000000060; '0000000001'
     * shows the balance of account 00000000010, 159.00, beside the ten digits as typed, not that
     * of account 00000000001.
     */
    @TestTemplate
    void tenDigitsAreTheAccountWhoseNumberEndsInZero(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, "0000000006");
        new Shown().number("0000000006").message("Account ID NOT found...").on(screen);

        lookUp(screen, "0000000001");
        new Shown().number("0000000001").balance("+0000000159.00").message("Confirm to make a bill payment...")
                .on(screen);
        assertAccount1Unpaid();
    }

    /**
     * Ten digits with Y pay the account whose number ends in 0: '0000000001' and Y pay account
     * 00000000010, 159.00 with its card 3260763612337560, and leave account 00000000001 with its
     * 194.00.
     */
    @TestTemplate
    void tenDigitsWithYPayTheAccountWhoseNumberEndsInZero(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "0000000001", "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "159.00", "3260763612337560");
        assertAccount("00000000010", "Y", "0.00", "00000054010{" + "00000044420{" + "2015-09-13" + "2023-01-27"
                + "2023-01-27" + "00000000000{" + "00000000000{" + "A000000000" + " ".repeat(10) + " ".repeat(178));
        assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);
        assertEquals(301, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }

    /**
     * A letter from A to I or from a to i in the last position is read as its digit, A as 1
     * and I as 9, and the field keeps the letter: '0000000000A' and '0000000000a' show the
     * balance of account 00000000001, '0000000000I' that of account 00000000009, 560.00;
     * '0000000006A' is not found, there being no account 00000000061.
     */
    @TestTemplate
    void aLetterFromAToIInTheLastPositionIsReadAsItsDigit(ScreenTestContext screen) {
        openBillPayment(screen);

        lookUp(screen, "0000000006A");
        new Shown().number("0000000006A").message("Account ID NOT found...").on(screen);

        lookUp(screen, "0000000000A");
        new Shown().number("0000000000A").balance("+0000000194.00").message("Confirm to make a bill payment...")
                .on(screen);

        lookUp(screen, "0000000000a");
        new Shown().number("0000000000a").balance("+0000000194.00").message("Confirm to make a bill payment...")
                .on(screen);

        lookUp(screen, "0000000000I");
        new Shown().number("0000000000I").balance("+0000000560.00").message("Confirm to make a bill payment...")
                .on(screen);
        assertAccount1Unpaid();
    }

    /**
     * A number that ends in the letter A with Y pays the account whose number ends in 1:
     * '0000000000A' and Y pay account 00000000001, 194.00 with its card.
     */
    @TestTemplate
    void aNumberEndingInALetterWithYPaysTheAccountOfItsDigit(ScreenTestContext screen) {
        openBillPayment(screen);

        send(screen, "0000000000A", "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").on(screen);
        assertPayment("0000000996722788", "194.00", "9680294154603697");
        assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);
    }

    /**
     * A mark in the last position whose code ends in no digit leaves a key no account has: a
     * period, a plus sign, a comma and an asterisk behind ten digits are each 'Account ID NOT
     * found...', shown as typed, with no balance; with Y nothing is paid. The mark is neither
     * dropped nor read as 0: it is not the page of account 00000000001 or 00000000010.
     */
    @TestTemplate
    void aMarkInTheLastPositionWhoseCodeEndsInNoDigitIsNotFound(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, "0000000000.", "0000000001+", "0000000001,", "0000000000*");

        send(screen, "0000000000.", "Y");
        new Shown().number("0000000000.").confirmation("Y").message("Account ID NOT found...").on(screen);
        assertAccount1Unpaid();
        assertAccount("00000000010", "Y", "159.00", "00000054010{" + "00000044420{" + "2015-09-13" + "2023-01-27"
                + "2023-01-27" + "00000000000{" + "00000000000{" + "A000000000" + " ".repeat(10) + " ".repeat(178));
    }

    /**
     * A hyphen or a closing brace behind ten zeros: whichever digit the mark is read as, the
     * key is no account's, and the answer is 'Account ID NOT found...' with the number as
     * typed.
     */
    @TestTemplate
    void aHyphenOrABraceBehindTenZerosIsNotFound(ScreenTestContext screen) {
        openBillPayment(screen);

        notFoundAsTyped(screen, "0000000000-", "0000000000}");
    }
}
