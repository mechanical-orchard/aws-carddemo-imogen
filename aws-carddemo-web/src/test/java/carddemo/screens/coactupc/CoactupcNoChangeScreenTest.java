package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The comparison of what comes back from the screen with what was fetched (COACTUPC
 * 1205-COMPARE-OLD-NEW): a screen that comes back as it was fetched is answered with 'No change
 * detected with respect to values fetched.' and no edit runs; letter case and the blanks around
 * a text do not count, and neither does the way an amount is written; a change of the account
 * alone or of the customer alone is a change.
 *
 * <p>The accounts of these tests hold their five amounts as plain digits, the last character a
 * digit with no sign in it, which the program reads as a positive number. The customer id of
 * two of them is a text the program takes for "not supplied" when the protected field comes
 * back: blanks, and an asterisk.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcNoChangeScreenTest extends CoactupcConversation {

    /** Account 5: as account 1 of the other tests, its amounts stored without a sign. */
    private static final Account ACCOUNT_5 = new Account("00000000005").with(a -> a.group = "GRP0000005");

    private static final Customer CUSTOMER_5 = new Customer("000000005");

    private static final Shown ACCOUNT_5_SHOWN = showing(ACCOUNT_5, CUSTOMER_5);

    /** Account 90: the customer of its cross-reference has an id of nine blanks. */
    private static final Account ACCOUNT_90 = new Account("00000000090").with(a -> a.group = "GRP0000090");

    private static final Customer CUSTOMER_WITH_A_BLANK_ID = new Customer("         ").with(c -> c.firstName = "Blanche");

    /** Account 91: the customer of its cross-reference has an asterisk and eight blanks as its id. */
    private static final Account ACCOUNT_91 = new Account("00000000091").with(a -> a.group = "GRP0000091");

    private static final Customer CUSTOMER_WITH_AN_ASTERISK = new Customer("*        ").with(c -> c.firstName = "Stella");

    /**
     * The record of an account with each of its five amounts (balance, credit limit, cash limit,
     * cycle credit, cycle debit: PIC S9(10)V99 at positions 12, 24, 36, 78 and 90) ending in the
     * digit alone, where the record classes write the digit with its sign.
     */
    private static byte[] withAmountsAsPlainDigits(Account account) {
        byte[] record = account.record();
        for (int last : new int[] {23, 35, 47, 89, 101}) {
            int digit = "{ABCDEFGHI".indexOf((char) record[last]);
            if (digit < 0) {
                throw new IllegalArgumentException("not a positive amount at position " + (last - 11));
            }
            record[last] = (byte) ('0' + digit);
        }
        return record;
    }

    /**
     * The users, and account 1 of the other classes with its customer and its card, the five
     * amounts of the account stored as plain digits: for a conversation on account 1 that comes
     * to a screen equal to what was fetched.
     */
    static void account1WithAmountsAsPlainDigits(ScreenData data) {
        users(data);
        data.add(ScreenData.File.ACCTDAT, withAmountsAsPlainDigits(ACCOUNT_1));
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_1.record());
        data.add(ScreenData.File.CCXREF, crossReference(CARD_1, CUSTOMER_1.id, ACCOUNT_1.id));
    }

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.ACCTDAT, withAmountsAsPlainDigits(ACCOUNT_5));
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_5.record());
        data.add(ScreenData.File.CCXREF, crossReference("4000000000000005", CUSTOMER_5.id, ACCOUNT_5.id));
        data.add(ScreenData.File.ACCTDAT, withAmountsAsPlainDigits(ACCOUNT_90));
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_WITH_A_BLANK_ID.record());
        data.add(ScreenData.File.CCXREF,
                crossReference("4000000000000090", CUSTOMER_WITH_A_BLANK_ID.id, ACCOUNT_90.id));
        data.add(ScreenData.File.ACCTDAT, withAmountsAsPlainDigits(ACCOUNT_91));
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_WITH_AN_ASTERISK.record());
        data.add(ScreenData.File.CCXREF,
                crossReference("4000000000000091", CUSTOMER_WITH_AN_ASTERISK.id, ACCOUNT_91.id));
    }

    private static void openAccount5(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_5.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_MESSAGE);
    }

    /**
     * An account shown and nothing typed, Enter: 'No change detected with respect to values
     * fetched.', the values as fetched, the 40 fields still open, neither legend shown. A key
     * that is no key of the screen is an Enter and gets the same answer. No record is written.
     */
    @TestTemplate
    void anUntouchedPageIsNoChange(ScreenTestContext screen) {
        openAccount5(screen);

        screen.pressEnter();
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);

        screen.pressFunctionKey("F1");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);
    }

    /**
     * A text typed again in another letter case, or with blanks in front of it, is no change:
     * 'No change detected with respect to values fetched.', and the page shows the stored
     * spelling again. A lower-case y in the two yes/no fields is not refused, because no edit
     * runs.
     */
    @TestTemplate
    void anotherLetterCaseAndBlanksAroundATextAreNoChange(ScreenTestContext screen) {
        openAccount5(screen);

        enter(screen, "ACSTTUS", "y", "ACSPFLG", "y");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);

        enter(screen, "AADDGRP", "grp0000005", "ACSFNAM", "IMMANUEL", "ACSMNAM", "madeline", "ACSLNAM", "kESSLER",
                "ACSADL1", "618 DESHAUN ROUTE", "ACSSTTE", "ny", "ACSADL2", "apt. 802", "ACSCITY",
                "ALTENWERTHSHIRE");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);

        enter(screen, "ACSFNAM", "  Immanuel", "ACSLNAM", " Kessler");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);
    }

    /**
     * An amount typed again in another form of the same value is no change: the credit limit of
     * 2,020.00 as 2020, 2020.00, 2,020.00, +2020.00, $2,020.00, with blanks around it, and with
     * a third decimal, which is cut. The page shows '+      2,020.00' again each time.
     */
    @TestTemplate
    void anAmountWrittenInAnotherFormOfTheSameValueIsNoChange(ScreenTestContext screen) {
        openAccount5(screen);

        for (String typed : List.of("2020", "2020.00", "2,020.00", "+2020.00", "$2,020.00", " 2020 ", "2020.001")) {
            enter(screen, "ACRDLIM", typed);
            assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_CHANGE);
        }
    }

    /**
     * After a refusal the fetched value typed back is no change: a FICO score of 900 is refused,
     * 700 typed again answers 'No change detected with respect to values fetched.' on the page of
     * a refusal, the legend of F12 still shown.
     */
    @TestTemplate
    void aFetchedValueTypedBackAfterARefusalIsNoChange(ScreenTestContext screen) {
        openAccount5(screen);

        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_5_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");

        enter(screen, "ACSTFCO", "700");
        assertPage(screen, Page.REFUSED, ACCOUNT_5_SHOWN, NO_CHANGE);
    }

    /**
     * A change of the customer alone is a change, and so is a change of the account alone: the
     * last name, then the status, each typed over an account that is otherwise as fetched, are
     * validated and the page asks for F5; F12 shows the account as fetched again.
     */
    @TestTemplate
    void aChangeOfTheCustomerAloneOrOfTheAccountAloneIsValidated(ScreenTestContext screen) {
        openAccount5(screen);

        enter(screen, "ACSLNAM", "Kessling");
        assertPage(screen, Page.VALIDATED, ACCOUNT_5_SHOWN.with("ACSLNAM", "Kessling"), NO_MESSAGE);
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_MESSAGE);

        enter(screen, "ACSTTUS", "N");
        assertPage(screen, Page.VALIDATED, ACCOUNT_5_SHOWN.with("ACSTTUS", "N"), NO_MESSAGE);
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_5_SHOWN, NO_MESSAGE);
    }

    /**
     * A customer whose id is blank on file: the customer id is shown empty, and the untouched
     * page counts as changed, because the blanks that come back in the protected field are taken
     * for "not supplied". Every edit passes and the page asks for F5, the customer id still empty.
     */
    @TestTemplate
    void aCustomerIdOfBlanksMakesTheUntouchedPageAChange(ScreenTestContext screen) {
        Shown fetched = showing(ACCOUNT_90, CUSTOMER_WITH_A_BLANK_ID).with("ACSTNUM", "");
        open(screen);
        fetch(screen, ACCOUNT_90.id);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        screen.pressEnter();

        assertPage(screen, Page.VALIDATED, fetched, NO_MESSAGE);
    }

    /**
     * A customer whose id is an asterisk on file: the asterisk is shown, comes back in the
     * protected field and is taken for "not supplied", so the untouched page counts as changed;
     * the page that asks for F5 shows the customer id empty. F12 shows the asterisk again.
     */
    @TestTemplate
    void aCustomerIdOfAnAsteriskIsTakenForNotSupplied(ScreenTestContext screen) {
        Shown fetched = showing(ACCOUNT_91, CUSTOMER_WITH_AN_ASTERISK).with("ACSTNUM", "*");
        open(screen);
        fetch(screen, ACCOUNT_91.id);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        screen.pressEnter();
        assertPage(screen, Page.VALIDATED, fetched.with("ACSTNUM", ""), NO_MESSAGE);

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);
    }
}
