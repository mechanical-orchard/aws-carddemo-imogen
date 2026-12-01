package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the three files answer (COACTUPC 9000-READ-ACCT to 9500-STORE-FETCHED-DATA,
 * 9600-WRITE-PROCESSING and 9700-CHECK-CHANGE-IN-REC): the cross-reference read by account, the
 * account and the customer at a look-up, and at a save the two reads for update and the check
 * that nobody changed either record since it was fetched.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcFileScreenTest extends CoactupcConversation {

    /**
     * What the ten account fields show when the customer was read and the account was not: the
     * record area nothing was read into shows as an account holding nothing, no text and each
     * amount '+           .00'.
     */
    private static Account notRead(String id) {
        return new Account(id).with(a -> {
            a.status = "";
            a.balance = "0.00";
            a.balanceShown = "+           .00";
            a.limit = "0.00";
            a.limitShown = "+           .00";
            a.cashLimit = "0.00";
            a.cashLimitShown = "+           .00";
            a.opened = "";
            a.expiry = "";
            a.reissue = "";
        });
    }

    /**
     * ERRMSG of a read the program has no arm for, here of a file that is not there to be opened:
     * 'File Error: READ     on ', the file name in nine characters, ' returned RESP ', the response
     * as nine digits and a blank, ',RESP2 ' and the second response as nine digits. Each side
     * is asserted with its own two responses: CICS answers a file that is not open with 19 and
     * 60, and so does the Java.
     */
    private static String fileNotOpen(ScreenTestContext screen, String file) {
        String responses = onATerminal(screen) ? "RESP 000000017 ,RESP2 000000000" : "RESP 000000019 ,RESP2 000000060";
        return "File Error: READ     on " + (file + "         ").substring(0, 9) + " returned " + responses;
    }

    /**
     * Account 1 as the sample files have it is read through its cross-reference, its account
     * record and the customer record the cross-reference names, and shown: the number protected,
     * the 40 fields open, the group empty, no message. The look-up writes nothing.
     */
    @TestTemplate
    void anAccountOfTheSampleFilesIsShown(ScreenTestContext screen) {
        reseed(CoactupcConversation::sample);
        Map<String, Map<String, String>> before = everyRecord();
        open(screen);

        fetch(screen, SAMPLE_ACCOUNT_1.id);

        assertPage(screen, Page.SHOWN, showing(SAMPLE_ACCOUNT_1, SAMPLE_CUSTOMER_1), NO_MESSAGE);
        assertEquals("NC", shown(screen, "ACSSTTE"), "ACSSTTE");
        assertEquals("274", shown(screen, "ACSTFCO"), "ACSTFCO");
        assertEquals("", shown(screen, "AADDGRP"), "AADDGRP");
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * A number with no cross-reference is answered 'Account:nnnnnnnnnnn not found in Cross ref
     * file.  Resp:000000013  Reas:0000' on the first page, the number shown and open; neither the
     * account nor the customer is read, so an account record that no cross-reference names cannot
     * be updated.
     */
    @TestTemplate
    void aNumberWithNoCrossReferenceIsNotFound(ScreenTestContext screen) {
        open(screen);

        fetch(screen, NO_SUCH_ACCOUNT);
        assertPage(screen, Page.ASKING, number(NO_SUCH_ACCOUNT), notInCrossReference(NO_SUCH_ACCOUNT));

        fetch(screen, ACCOUNT_73.id);
        assertPage(screen, Page.ASKING, number(ACCOUNT_73.id), notInCrossReference(ACCOUNT_73.id));
    }

    /**
     * With the cross-reference file not there to be opened the look-up answers 'File Error: READ
     * on CXACAIX   returned RESP ... ,RESP2 ...' on the first page and reads nothing further.
     */
    @TestTemplate
    void aCrossReferenceFileThatCannotBeOpenedIsAFileError(ScreenTestContext screen) throws Exception {
        open(screen);
        takeAway(ScreenData.File.CCXREF);
        try {
            fetch(screen, ACCOUNT_1.id);

            assertPage(screen, Page.ASKING, number(ACCOUNT_1.id), fileNotOpen(screen, "CXACAIX"));
        } finally {
            putBackEmpty(ScreenData.File.CCXREF);
        }
    }

    /**
     * A number with a cross-reference and a customer but no account record: the account read
     * answers not found, the customer is read all the same and found, and the details are shown
     * with 'Account:nnnnnnnnnnn not found in Acct Master file.Resp:000000013  Reas:0000': the
     * customer's fields filled, the account's holding nothing. With a status and the three dates
     * typed the changes are validated; F5 then cannot lock the account record.
     */
    @TestTemplate
    void aCrossReferenceWithoutAnAccountRecordShowsTheCustomerUnderTheMessage(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_WITHOUT_RECORD);
        Shown fetched = showing(notRead(ACCOUNT_WITHOUT_RECORD), CUSTOMER_70);
        assertPage(screen, Page.SHOWN, fetched, notInAccountMaster(ACCOUNT_WITHOUT_RECORD));

        String[] typed = {"ACSTTUS", "Y", "OPNYEAR", "2020", "OPNMON", "01", "OPNDAY", "02", "EXPYEAR", "2030",
            "EXPMON", "03", "EXPDAY", "04", "RISYEAR", "2025", "RISMON", "05", "RISDAY", "06"};
        enter(screen, typed);
        assertPage(screen, Page.VALIDATED, fetched.with(typed), NO_MESSAGE);

        screen.pressFunctionKey("F5");
        assertPage(screen, Page.FAILED, fetched.with(typed), NO_ACCOUNT_LOCK);
    }

    /**
     * A number with a cross-reference but neither an account record nor the customer: the message
     * is the account's, the customer's is not set over it, and the first page stays.
     */
    @TestTemplate
    void aCrossReferenceWithoutAccountAndCustomerShowsTheMessageOfTheAccount(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER);

        assertPage(screen, Page.ASKING, number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER),
                notInAccountMaster(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER));
    }

    /**
     * With the account file not there to be opened the customer is still read: found, the details
     * are shown under 'File Error: READ     on ACCTDAT   returned RESP ... ,RESP2 ...', the
     * customer's fields filled and the account's holding nothing.
     */
    @TestTemplate
    void anAccountFileThatCannotBeOpenedShowsTheCustomerUnderTheFileError(ScreenTestContext screen) throws Exception {
        open(screen);
        takeAway(ScreenData.File.ACCTDAT);
        try {
            fetch(screen, ACCOUNT_1.id);

            assertPage(screen, Page.SHOWN, showing(notRead(ACCOUNT_1.id), CUSTOMER_1),
                    fileNotOpen(screen, "ACCTDAT"));
        } finally {
            putBackEmpty(ScreenData.File.ACCTDAT);
        }
    }

    /**
     * An account whose cross-reference names a customer that is not on file: 'CustId:nnnnnnnnn not
     * found in customer master.Resp: 000000013  REAS:0000000' on the first page, the number shown
     * and open, every detail field empty although the account was read.
     */
    @TestTemplate
    void anAccountWhoseCustomerIsNotOnFileIsNotShown(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_72.id);

        assertPage(screen, Page.ASKING, number(ACCOUNT_72.id), notInCustomerMaster(CUSTOMER_OF_72));
    }

    /**
     * With the customer file not there to be opened the look-up answers 'File Error: READ     on
     * CUSTDAT   returned RESP ... ,RESP2 ...' on the first page; with the account file gone as
     * well the text is still the customer file's, which is set over the account's.
     */
    @TestTemplate
    void aCustomerFileThatCannotBeOpenedIsAFileError(ScreenTestContext screen) throws Exception {
        open(screen);
        takeAway(ScreenData.File.CUSTDAT);
        try {
            fetch(screen, ACCOUNT_1.id);
            assertPage(screen, Page.ASKING, number(ACCOUNT_1.id), fileNotOpen(screen, "CUSTDAT"));

            takeAway(ScreenData.File.ACCTDAT);
            fetch(screen, ACCOUNT_2.id);
            assertPage(screen, Page.ASKING, number(ACCOUNT_2.id), fileNotOpen(screen, "CUSTDAT"));
        } finally {
            putBackEmpty(ScreenData.File.CUSTDAT);
            putBackEmpty(ScreenData.File.ACCTDAT);
        }
    }

    /**
     * Every look-up reads the files anew: a number answered as not found is found once its
     * cross-reference, account and customer are on file, with no key in between but the Enter that
     * looks it up again.
     */
    @TestTemplate
    void aNumberNotFoundIsFoundOnceItsRecordsAreOnFile(ScreenTestContext screen) throws Exception {
        open(screen);
        fetch(screen, NO_SUCH_ACCOUNT);
        assertPage(screen, Page.ASKING, number(NO_SUCH_ACCOUNT), notInCrossReference(NO_SUCH_ACCOUNT));

        addAccount(ACCOUNT_99);
        addCustomer(CUSTOMER_99);
        addCrossReference(CARD_99, CUSTOMER_99.id, ACCOUNT_99.id);
        screen.pressEnter();

        assertPage(screen, Page.SHOWN, showing(ACCOUNT_99, CUSTOMER_99), NO_MESSAGE);
    }

    /**
     * F12 on a shown account whose cross-reference was deleted in between: the read fails, and
     * the details page is shown all the same, in the shown state, under 'Account:nnnnnnnnnnn not
     * found in Cross ref file.  Resp:000000013  Reas:0000', with every text field blank, the SSN
     * included. The same from validated changes. Nothing is written.
     */
    @TestTemplate
    void f12AfterTheCrossReferenceWasDeletedShowsAnEmptyDetailsPage(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        deleteCrossReference(CARD_1, ACCOUNT_1.id);
        Map<String, Map<String, String>> before = everyRecord();

        screen.pressFunctionKey("F12");
        assertEmptyDetailsUnder(screen, ACCOUNT_1.id, notInCrossReference(ACCOUNT_1.id));

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_60.id);
        enter(screen, "ACSCITY", "Elsewhere");
        assertPage(screen, Page.VALIDATED, showing(ACCOUNT_60, CUSTOMER_60).with("ACSCITY", "Elsewhere"), NO_MESSAGE);
        deleteCrossReference(CARD_60, ACCOUNT_60.id);
        before.get("CCXREF").remove(hex(CARD_60));

        screen.pressFunctionKey("F12");
        assertEmptyDetailsUnder(screen, ACCOUNT_60.id, notInCrossReference(ACCOUNT_60.id));
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 on a shown account whose account record was deleted in between: the customer is still
     * read, and the details are shown under the message of the account read, the customer's
     * fields filled and the account's holding nothing.
     */
    @TestTemplate
    void f12AfterTheAccountRecordWasDeletedShowsTheCustomerUnderTheMessage(ScreenTestContext screen)
            throws Exception {
        openAccount1(screen);
        deleteAccount(ACCOUNT_1.id);

        screen.pressFunctionKey("F12");

        assertPage(screen, Page.SHOWN, showing(notRead(ACCOUNT_1.id), CUSTOMER_1), notInAccountMaster(ACCOUNT_1.id));
    }

    /**
     * F5 on validated changes after the account record was deleted: 'Could not lock account record
     * for update' with 'Changes unsuccessful. Please try again'; the values typed are shown, every
     * field protected but the account number, the legend of F12 shown; nothing is written, the
     * customer record is as it was.
     */
    @TestTemplate
    void aSaveThatFindsNoAccountRecordFails(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        enter(screen, "ACSFNAM", "IMMANUELLE", "ACRDLIM", "2500");
        Shown validated = ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE", "ACRDLIM", "+      2,500.00");
        assertPage(screen, Page.VALIDATED, validated, NO_MESSAGE);
        deleteAccount(ACCOUNT_1.id);
        Map<String, Map<String, String>> before = everyRecord();

        screen.pressFunctionKey("F5");

        assertPage(screen, Page.FAILED, validated, NO_ACCOUNT_LOCK);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F5 on validated changes after the customer record was deleted: the account is read for
     * update, the customer cannot be, and nothing is written; yet the page says 'Changes committed
     * to database' above 'Could not lock customer record for update', every field protected and
     * both legends dark. The account record is as it was.
     */
    @TestTemplate
    void aSaveThatFindsNoCustomerRecordWritesNothingAndSaysCommitted(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        enter(screen, "ACSFNAM", "IMMANUELLE", "ACRDLIM", "2500");
        Shown validated = ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE", "ACRDLIM", "+      2,500.00");
        assertPage(screen, Page.VALIDATED, validated, NO_MESSAGE);
        deleteCustomer(CUSTOMER_1.id);
        Map<String, Map<String, String>> before = everyRecord();

        screen.pressFunctionKey("F5");

        assertPage(screen, Page.SAVED, validated, NO_CUSTOMER_LOCK);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F5 on validated changes after someone else changed the account record: 'Record changed by
     * some one else. Please review'; the fields are open again and show the account as it was
     * first fetched, not the record as it now is and not what was typed; nothing is written and
     * the other change stands. One field of the record changed at a time: the status, each of the
     * five amounts, the year, the month and the day of each of the three dates, and the group.
     */
    @TestTemplate
    void aSaveAfterTheAccountRecordWasChangedBySomeoneElseIsRefused(ScreenTestContext screen) throws Exception {
        List<Consumer<Account>> changes = List.of(
                a -> a.status = "N", a -> a.balance = "194.01", a -> a.limit = "2020.01",
                a -> a.cashLimit = "1020.01", a -> a.cycleCredit = "0.01", a -> a.cycleDebit = "-0.01",
                a -> a.opened = "2015-11-20", a -> a.opened = "2014-12-20", a -> a.opened = "2014-11-21",
                a -> a.expiry = "2026-05-20", a -> a.expiry = "2025-06-20", a -> a.expiry = "2025-05-21",
                a -> a.reissue = "2024-05-20", a -> a.reissue = "2025-04-20", a -> a.reissue = "2025-05-19",
                a -> a.group = "GRP0000002");
        openAccount1(screen);
        for (Consumer<Account> change : changes) {
            enter(screen, "ACSFNAM", "IMMANUELLE");
            assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE"), NO_MESSAGE);
            rewriteAccount(ACCOUNT_1.with(change));
            Map<String, Map<String, String>> before = everyRecord();

            screen.pressFunctionKey("F5");

            assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);
            assertEquals(before, everyRecord(), "every record of every file");
            rewriteAccount(ACCOUNT_1);
        }
    }

    /**
     * The same after someone else changed the customer record; the account record is not written
     * either. One field changed at a time: the first, middle and last name, the three address
     * lines, the state, the country, the government id, the zip, each phone, the SSN, the FICO
     * score, the year, the month and the day of the date of birth, the EFT account id and the
     * primary card holder flag.
     */
    @TestTemplate
    void aSaveAfterTheCustomerRecordWasChangedBySomeoneElseIsRefused(ScreenTestContext screen) throws Exception {
        List<Consumer<Customer>> changes = List.of(
                c -> c.firstName = "Emmanuel", c -> c.middleName = "Madelyn", c -> c.lastName = "Kessel",
                c -> c.line1 = "619 Deshaun Route", c -> c.line2 = "Apt. 803", c -> c.line3 = "Altenwerth",
                c -> c.state = "NJ", c -> c.country = "CAN", c -> c.governmentId = "00000000000049368438",
                c -> c.zip = "12547", c -> c.phone1 = "(908)119-8311", c -> c.phone2 = "(212)693-8685",
                c -> c.ssn = "020973889", c -> c.fico = "701", c -> c.born = "1962-06-08",
                c -> c.born = "1961-07-08", c -> c.born = "1961-06-09", c -> c.eftAccount = "0053581757",
                c -> c.primaryHolder = "N");
        openAccount1(screen);
        for (Consumer<Customer> change : changes) {
            enter(screen, "ACRDLIM", "2500");
            assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACRDLIM", "+      2,500.00"), NO_MESSAGE);
            rewriteCustomer(CUSTOMER_1.with(change));
            Map<String, Map<String, String>> before = everyRecord();

            screen.pressFunctionKey("F5");

            assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);
            assertEquals(before, everyRecord(), "every record of every file");
            rewriteCustomer(CUSTOMER_1);
        }
    }

    /**
     * After 'Record changed by some one else. Please review' the program still holds the account
     * as first fetched: the change typed once more and validated, F5 is refused again. F12 reads
     * the record anew and shows the other user's credit limit.
     */
    @TestTemplate
    void afterARefusedSaveTheOldImageStaysUntilF12(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        enter(screen, "ACSFNAM", "IMMANUELLE");
        Account raised = ACCOUNT_1.with(a -> {
            a.limit = "3000.00";
            a.limitShown = "+      3,000.00";
        });
        rewriteAccount(raised);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);

        enter(screen, "ACSFNAM", "IMMANUELLE");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE"), NO_MESSAGE);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, showing(raised, CUSTOMER_1), NO_MESSAGE);
    }

    private static String hex(String key) {
        StringBuilder hex = new StringBuilder();
        for (char c : key.toCharArray()) {
            hex.append(String.format("%02x", (int) c));
        }
        return hex.toString();
    }

    /**
     * The details page in the shown state with nothing fetched into it: the message, the account
     * number, and every field that holds text blank. The five amounts are edited from an image
     * that holds no number and are not asserted here.
     */
    private static void assertEmptyDetailsUnder(ScreenTestContext screen, String account, String message) {
        screen.assertScreenId("COACTUPC");
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        assertEquals(UPDATE_DETAILS, shown(screen, "INFOMSG"), "INFOMSG");
        assertEquals(account, shown(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", shown(screen, "FKEY05"), "FKEY05");
        assertEquals("", shown(screen, "FKEY12"), "FKEY12");
        Map<String, String> amounts = new LinkedHashMap<>();
        for (String field : List.of("ACRDLIM", "ACSHLIM", "ACURBAL", "ACRCYCR", "ACRCYDB")) {
            amounts.put(field, "");
        }
        for (String field : DETAIL_FIELDS) {
            if (!amounts.containsKey(field)) {
                assertEquals("", shown(screen, field), field);
            }
            if (NEVER_OPEN.contains(field)) {
                screen.assertNotEditable(field);
            } else {
                screen.assertEditable(field);
            }
        }
        screen.assertNotEditable("ACCTSID");
    }
}
