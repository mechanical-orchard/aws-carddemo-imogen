package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * Every key in every state of the screen (COACTUPC 0000-MAIN, 2000-DECIDE-ACTION and copybook
 * CSSTRPFY): Enter; F3 and F15, which leave; F5 and F17, which save once the changes are
 * validated and are Enter everywhere else; F12 and F24, which read the account again once one
 * was fetched and are Enter before; every other function key, which is Enter; and Clear, PA1 and
 * PA2, which are Enter with no field received. The program has no message about a key.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcKeysScreenTest extends CoactupcConversation {

    /** F1, F2, F4, F6 to F11, F13, F14, F16 and F18 to F23: the keys no state of the screen gives a meaning of their own. */
    static final List<String> OTHER_KEYS = List.of("F1", "F2", "F4", "F6", "F7", "F8", "F9", "F10", "F11", "F13",
            "F14", "F16", "F18", "F19", "F20", "F21", "F22", "F23");

    /**
     * What the page shows after an Enter that received no field while an account was shown: the
     * account number gone, '*' in every field whose own edit found it empty, the second and third
     * part of the SSN showing the INITIAL of the map because the first part failed, and nothing in
     * the fields that may be empty or have no edit.
     */
    static final Shown NOTHING_RECEIVED = NOTHING.with(
            "ACSTTUS", "*", "OPNYEAR", "*", "OPNMON", "*", "OPNDAY", "*", "ACRDLIM", "*", "EXPYEAR", "*",
            "EXPMON", "*", "EXPDAY", "*", "ACSHLIM", "*", "RISYEAR", "*", "RISMON", "*", "RISDAY", "*",
            "ACURBAL", "*", "ACRCYCR", "*", "ACRCYDB", "*", "ACTSSN1", "*", "DOBYEAR", "*", "DOBMON", "*",
            "DOBDAY", "*", "ACSTFCO", "*", "ACSFNAM", "*", "ACSLNAM", "*", "ACSADL1", "*", "ACSSTTE", "*",
            "ACSZIPC", "*", "ACSCITY", "*", "ACSCTRY", "*", "ACSEFTC", "*", "ACSPFLG", "*");

    private static final Shown IMMANUELLE = ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE");

    /** Brings account 1 to the page that asks for F5, with the first name changed to IMMANUELLE. */
    private static void validateAChange(ScreenTestContext screen) {
        enter(screen, "ACSFNAM", "IMMANUELLE");
        assertPage(screen, Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
    }

    /**
     * On the first page Enter takes the account number and nothing else: account 1 is read and
     * shown, its 40 fields open and the number protected.
     */
    @TestTemplate
    void enterOnTheFirstPageLooksTheAccountUp(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_1.id);

        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * On the first page every function key but F3 and F15 is Enter: with no number typed each of
     * F1, F2, F4 to F14 and F16 to F24 answers 'No input received', with '*' in the account
     * number, and no message about the key.
     */
    @TestTemplate
    void everyOtherKeyOnTheFirstPageIsEnter(ScreenTestContext screen) {
        open(screen);

        for (String key : List.of("F1", "F2", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12", "F13", "F14",
                "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24")) {
            blankOut(screen, "ACCTSID");
            screen.pressFunctionKey(key);
            assertPage(screen, Page.ASKING, number("*"), NO_INPUT);
        }
    }

    /**
     * F5 on the first page with an account number typed is Enter: nothing is validated yet, so it
     * does not save; the account is looked up and shown.
     */
    @TestTemplate
    void f5OnTheFirstPageLooksTheAccountUp(ScreenTestContext screen) {
        open(screen);
        screen.fillIn("ACCTSID", ACCOUNT_1.id);

        screen.pressFunctionKey("F5");

        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * F12 on the first page with an account number typed is Enter: nothing was fetched that could be
     * canceled; the account is looked up and shown.
     */
    @TestTemplate
    void f12OnTheFirstPageLooksTheAccountUp(ScreenTestContext screen) {
        open(screen);
        screen.fillIn("ACCTSID", ACCOUNT_1.id);

        screen.pressFunctionKey("F12");

        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * F7 and F13 on the first page with a number typed are Enter: a number on no file is answered
     * with the message of the cross-reference read, a number on file is shown.
     */
    @TestTemplate
    void f7AndF13OnTheFirstPageLookTheNumberUp(ScreenTestContext screen) {
        open(screen);

        screen.fillIn("ACCTSID", NO_SUCH_ACCOUNT);
        screen.pressFunctionKey("F7");
        assertPage(screen, Page.ASKING, number(NO_SUCH_ACCOUNT), notInCrossReference(NO_SUCH_ACCOUNT));

        screen.fillIn("ACCTSID", ACCOUNT_2.id);
        screen.pressFunctionKey("F13");
        assertPage(screen, Page.SHOWN, showing(ACCOUNT_2, CUSTOMER_2), NO_MESSAGE);
    }

    /**
     * Enter on a shown account with a change that passes every edit asks for F5: 'Changes
     * validated.Press F5 to save', every field protected, both legends shown.
     */
    @TestTemplate
    void enterOnAShownAccountValidatesAChange(ScreenTestContext screen) {
        openAccount1(screen);

        enter(screen, "ACSFNAM", "IMMANUELLE");

        assertPage(screen, Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
    }

    /**
     * F5 on a shown account does not save: the key is valid only once the changes are validated,
     * so it is Enter; with a change typed it validates and asks for F5 again, and neither record
     * is written.
     */
    @TestTemplate
    void f5OnAShownAccountValidatesAndDoesNotSave(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        screen.fillIn("ACSFNAM", "IMMANUELLE");

        screen.pressFunctionKey("F5");

        assertPage(screen, Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 on a shown account reads it again: what was typed is gone, the page shows the account as
     * on file with no message and both legends dark. F24 does the same. Nothing is written.
     */
    @TestTemplate
    void f12OnAShownAccountShowsItAsOnFileAgain(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);

        type(screen, "ACSFNAM", "IMMANUELLE", "ACRDLIM", "ABC", "ACSTTUS", "X");
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        type(screen, "ACSLNAM", "Other", "OPNYEAR", "1899");
        screen.pressFunctionKey("F24");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 shows what is on file at that moment: after the account and the customer were changed by
     * someone else since the fetch, F12 shows the new credit limit and the new first name.
     */
    @TestTemplate
    void f12ShowsARecordChangedSinceTheFetch(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        Account raised = ACCOUNT_1.with(a -> {
            a.limit = "3000.00";
            a.limitShown = "+      3,000.00";
        });
        Customer renamed = CUSTOMER_1.with(c -> c.firstName = "Emmanuel");
        rewriteAccount(raised);
        rewriteCustomer(renamed);

        screen.pressFunctionKey("F12");

        assertPage(screen, Page.SHOWN, showing(raised, renamed), NO_MESSAGE);
    }

    /**
     * On a shown account every other function key is Enter: with a FICO score of 900 typed, each of
     * F1, F2, F4, F6 to F11, F13, F14, F16 and F18 to F23 answers 'FICO Score: should be between
     * 300 and 850' as Enter does, with no message about the key.
     */
    @TestTemplate
    void everyOtherKeyOnAShownAccountIsEnter(ScreenTestContext screen) {
        openAccount1(screen);

        for (String key : OTHER_KEYS) {
            screen.fillIn("ACSTFCO", "900");
            screen.pressFunctionKey(key);
            assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                    "FICO Score: should be between 300 and 850");
            screen.pressFunctionKey("F12");
            assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        }
    }

    /**
     * Enter after a refusal edits the whole screen again: with the refused field corrected and
     * another one wrong the message is that of the other field; with everything right the change is
     * validated.
     */
    @TestTemplate
    void enterAfterARefusalEditsEverythingAgain(ScreenTestContext screen) {
        openAccount1(screen);
        enter(screen, "ACSTFCO", "900", "ACSLNAM", "Kessler3");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900", "ACSLNAM", "Kessler3"),
                "FICO Score: should be between 300 and 850");

        enter(screen, "ACSTFCO", "710");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710", "ACSLNAM", "Kessler3"),
                "Last Name can have alphabets only.");

        enter(screen, "ACSLNAM", "Kessel");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710", "ACSLNAM", "Kessel"), NO_MESSAGE);
    }

    /**
     * After a refusal F5, F17 and every other function key are Enter: each receives the screen and
     * edits it again, so what was typed before the key is what the answer is about: a FICO score
     * of 900, then the score put right and the status X, in turn; nothing is saved.
     */
    @TestTemplate
    void everyOtherKeyAfterARefusalIsEnter(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        enter(screen, "ACSTTUS", "X");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTTUS", "X"), "Account Status must be Y or N.");

        boolean score = true;
        for (String key : List.of("F5", "F17", "F1", "F2", "F4", "F6", "F7", "F8", "F9", "F10", "F11", "F13", "F14",
                "F16", "F18", "F19", "F20", "F21", "F22", "F23")) {
            type(screen, "ACSTFCO", score ? "900" : "700", "ACSTTUS", score ? "Y" : "X");
            screen.pressFunctionKey(key);
            if (score) {
                assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                        "FICO Score: should be between 300 and 850");
            } else {
                assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTTUS", "X"),
                        "Account Status must be Y or N.");
            }
            score = !score;
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 after a refusal reads the account again: the refused values, the '*' and the message are
     * gone, the legend of F12 is dark again, and nothing is written. F24 does the same.
     */
    @TestTemplate
    void f12AfterARefusalShowsTheAccountAsOnFile(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        type(screen, "ACSTFCO", "900", "ACRDLIM", "ABC");
        blankOut(screen, "ACSLNAM");
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900", "ACRDLIM", "ABC", "ACSLNAM", "*"),
                "Credit Limit is not valid");

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        enter(screen, "ACSTTUS", "X");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTTUS", "X"), "Account Status must be Y or N.");
        screen.pressFunctionKey("F24");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 does not clear the mark of an SSN part: with the first part emptied and refused, F12
     * shows the account as on file with no message, but the first part still shows '*' where the
     * stored 020 belongs; Enter with nothing typed then answers 'SSN: First 3 chars must be
     * supplied.' again.
     */
    @TestTemplate
    void f12LeavesTheMarkOfAnEmptySsnPart(ScreenTestContext screen) {
        openAccount1(screen);
        blankOut(screen, "ACTSSN1");
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN1", "*"),
                "SSN: First 3 chars must be supplied.");

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN.with("ACTSSN1", "*"), NO_MESSAGE);

        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN1", "*"),
                "SSN: First 3 chars must be supplied.");
    }

    /**
     * The same for the second part of the SSN and for F24: emptied and refused, the '*' stays in
     * the field after the cancel, and the next Enter repeats 'SSN 4th & 5th chars must be
     * supplied.'. An SSN part refused for its content shows the stored digits again after F12.
     */
    @TestTemplate
    void f24LeavesTheMarkOfAnEmptySecondSsnPart(ScreenTestContext screen) {
        openAccount1(screen);
        enter(screen, "ACTSSN3", "38A8");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN3", "38A8"),
                "SSN Last 4 chars must be all numeric.");
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        blankOut(screen, "ACTSSN2");
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN2", "*"),
                "SSN 4th & 5th chars must be supplied.");

        screen.pressFunctionKey("F24");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN.with("ACTSSN2", "*"), NO_MESSAGE);

        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN2", "*"),
                "SSN 4th & 5th chars must be supplied.");
    }

    /**
     * Once the changes are validated, Enter and a function key that is not F3, F5, F12, F15, F17 or
     * F24 show the same page again: every field protected, the values as validated, 'Changes
     * validated.Press F5 to save'; the edits are not run again and nothing is saved. Enter, F1, F4,
     * F9, F14 and F23.
     */
    @TestTemplate
    void enterAndOtherKeysOnValidatedChangesShowThePageAgain(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        validateAChange(screen);

        screen.pressEnter();
        assertPage(screen, Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        for (String key : List.of("F1", "F4", "F9", "F14", "F23")) {
            screen.pressFunctionKey(key);
            assertPage(screen, Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F12 on validated changes abandons them: the account is read again and shown as on file, its
     * fields open, both legends dark, no message; both files hold what they held. F24 does the
     * same.
     */
    @TestTemplate
    void f12OnValidatedChangesAbandonsThem(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        validateAChange(screen);

        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        validateAChange(screen);
        screen.pressFunctionKey("F24");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F17 is F5: on validated changes it saves. With the account record deleted since the fetch
     * the save cannot lock it and answers 'Could not lock account record for update' with 'Changes
     * unsuccessful. Please try again', as F5 does.
     */
    @TestTemplate
    void f17OnValidatedChangesIsTheSaveKey(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        validateAChange(screen);
        deleteAccount(ACCOUNT_1.id);

        screen.pressFunctionKey("F17");

        assertPage(screen, Page.FAILED, IMMANUELLE, NO_ACCOUNT_LOCK);
    }

    /**
     * After the page of a save, any key that is not F3 or F15 shows the first page: nothing is
     * received, the account number is empty, the details are gone. Enter, F5, F12, F7 and Clear,
     * each after a save that ended on 'Changes committed to database' with the customer record
     * gone.
     */
    @TestTemplate
    void anyKeyAfterTheSavedPageShowsTheFirstPage(ScreenTestContext screen) throws Exception {
        open(screen);
        List<Account> accounts = List.of(ACCOUNT_1, ACCOUNT_60, ACCOUNT_61, ACCOUNT_82, ACCOUNT_99999999999);
        List<Customer> customers = List.of(CUSTOMER_1, CUSTOMER_60, CUSTOMER_61, CUSTOMER_82, CUSTOMER_999999999);
        List<String> keys = List.of("ENTER", "F5", "F12", "F7", "CLEAR");
        for (int i = 0; i < keys.size(); i++) {
            Shown changed = showing(accounts.get(i), customers.get(i)).with("ACSCITY", "Elsewhere");
            fetch(screen, accounts.get(i).id);
            enter(screen, "ACSCITY", "Elsewhere");
            assertPage(screen, Page.VALIDATED, changed, NO_MESSAGE);
            deleteCustomer(customers.get(i).id);
            screen.pressFunctionKey("F5");
            assertPage(screen, Page.SAVED, changed, NO_CUSTOMER_LOCK);

            press(screen, keys.get(i));
            assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
        }
    }

    /** The same for PA1 and PA2 after the page of a save. */
    @TestTemplate
    void pa1AndPa2AfterTheSavedPageShowTheFirstPage(ScreenTestContext screen) throws Exception {
        open(screen);
        List<Account> accounts = List.of(ACCOUNT_1, ACCOUNT_60);
        List<Customer> customers = List.of(CUSTOMER_1, CUSTOMER_60);
        List<String> keys = List.of("PA1", "PA2");
        for (int i = 0; i < keys.size(); i++) {
            Shown changed = showing(accounts.get(i), customers.get(i)).with("ACSCITY", "Elsewhere");
            fetch(screen, accounts.get(i).id);
            enter(screen, "ACSCITY", "Elsewhere");
            deleteCustomer(customers.get(i).id);
            screen.pressFunctionKey("F5");
            assertPage(screen, Page.SAVED, changed, NO_CUSTOMER_LOCK);

            press(screen, keys.get(i));
            assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
        }
    }

    /**
     * After the page of a save that failed, any key that is not F3 or F15 shows the first page, and
     * an account number typed on the failed page is not read: Enter with account 2 typed, then F5,
     * F12, F7 and PA1, each after 'Could not lock account record for update'.
     */
    @TestTemplate
    void anyKeyAfterAFailedSaveShowsTheFirstPageAndReadsNothing(ScreenTestContext screen) throws Exception {
        open(screen);
        List<Account> accounts = List.of(ACCOUNT_1, ACCOUNT_60, ACCOUNT_61, ACCOUNT_82, ACCOUNT_99999999999);
        List<Customer> customers = List.of(CUSTOMER_1, CUSTOMER_60, CUSTOMER_61, CUSTOMER_82, CUSTOMER_999999999);
        List<String> keys = List.of("ENTER", "F5", "F12", "F7", "PA1");
        for (int i = 0; i < keys.size(); i++) {
            Shown changed = showing(accounts.get(i), customers.get(i)).with("ACSCITY", "Elsewhere");
            fetch(screen, accounts.get(i).id);
            enter(screen, "ACSCITY", "Elsewhere");
            assertPage(screen, Page.VALIDATED, changed, NO_MESSAGE);
            deleteAccount(accounts.get(i).id);
            screen.pressFunctionKey("F5");
            assertPage(screen, Page.FAILED, changed, NO_ACCOUNT_LOCK);

            screen.fillIn("ACCTSID", ACCOUNT_2.id);
            press(screen, keys.get(i));
            assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
        }
    }

    /**
     * F3 leaves from every state before anything is received: from the first page, from a shown
     * account with a change typed, after a refusal and from validated changes the main menu is
     * shown, and neither record is written.
     */
    @TestTemplate
    void f3LeavesFromEveryStateAndSavesNothing(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        open(screen);
        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_1.id);
        screen.fillIn("ACSFNAM", "IMMANUELLE");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_1.id);
        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_1.id);
        validateAChange(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * F15 is F3 in every state, and F3 leaves from the pages after a save too: F15 from a shown
     * account and from validated changes, F3 after 'Changes committed to database' and F15 after
     * 'Changes unsuccessful. Please try again' all show the main menu.
     */
    @TestTemplate
    void f15LeavesAsF3DoesAlsoAfterASave(ScreenTestContext screen) throws Exception {
        openAccount1(screen);
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_1.id);
        validateAChange(screen);
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_1.id);
        validateAChange(screen);
        deleteCustomer(CUSTOMER_1.id);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.SAVED, IMMANUELLE, NO_CUSTOMER_LOCK);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseAccountUpdate(screen);
        fetch(screen, ACCOUNT_60.id);
        enter(screen, "ACSCITY", "Elsewhere");
        deleteAccount(ACCOUNT_60.id);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.FAILED, showing(ACCOUNT_60, CUSTOMER_60).with("ACSCITY", "Elsewhere"),
                NO_ACCOUNT_LOCK);
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * Clear, PA1 and PA2 on the first page are Enter with no field received: each answers 'No
     * input received' with '*' in the account number; a number typed before the key is not
     * received.
     */
    @TestTemplate
    void clearAndThePaKeysOnTheFirstPageReceiveNothing(ScreenTestContext screen) {
        open(screen);

        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        Keys.clear(screen);
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        Keys.pa1(screen);
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        Keys.pa2(screen);
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * Clear on a shown account is Enter with no field received, the account number included:
     * every edit runs on empty fields and the answer is 'Account Status must be supplied.' with
     * '*' in every field that must be supplied and the account number gone. PA1 after that repeats
     * the refusal. F12 then has no number to read by: 'Account: not found in Cross ref file' with
     * the number blank in the text, every text field empty. Nothing is written.
     */
    @TestTemplate
    void clearOnAShownAccountReceivesNoFieldAndRefusesEveryMissingOne(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);

        Keys.clear(screen);
        assertPage(screen, Page.REFUSED, NOTHING_RECEIVED, "Account Status must be supplied.");

        Keys.pa1(screen);
        assertPage(screen, Page.REFUSED, NOTHING_RECEIVED, "Account Status must be supplied.");

        screen.pressFunctionKey("F12");
        screen.assertScreenId("COACTUPC");
        assertEquals(notInCrossReference("           "), shown(screen, "ERRMSG"), "ERRMSG");
        assertEquals(UPDATE_DETAILS, shown(screen, "INFOMSG"), "INFOMSG");
        for (String field : List.of("ACCTSID", "ACSTTUS", "OPNYEAR", "ACSTNUM", "ACSFNAM", "ACSLNAM", "ACSCTRY")) {
            assertEquals("", shown(screen, field), field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /** PA2 after a refusal receives no field: the same refusal of every missing field. */
    @TestTemplate
    void pa2AfterARefusalReceivesNoField(ScreenTestContext screen) {
        openAccount1(screen);
        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");

        Keys.pa2(screen);

        assertPage(screen, Page.REFUSED, NOTHING_RECEIVED, "Account Status must be supplied.");
    }

    /**
     * Clear on validated changes receives no field and runs no edit: the page that asks for F5 is
     * sent again with every field empty and the SSN showing 999, 99 and 9999. F5 then reads no
     * account and answers 'Could not lock account record for update'; the next key shows the first
     * page. Nothing is written.
     */
    @TestTemplate
    void clearOnValidatedChangesEmptiesThePageAndTheSaveFindsNoAccount(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        validateAChange(screen);

        Keys.clear(screen);
        assertPage(screen, Page.VALIDATED, NOTHING, NO_MESSAGE);

        screen.pressFunctionKey("F5");
        assertPage(screen, Page.FAILED, NOTHING, NO_ACCOUNT_LOCK);

        screen.pressEnter();
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    private static void press(ScreenTestContext screen, String key) {
        switch (key) {
            case "ENTER" -> screen.pressEnter();
            case "CLEAR" -> Keys.clear(screen);
            case "PA1" -> Keys.pa1(screen);
            case "PA2" -> Keys.pa2(screen);
            default -> screen.pressFunctionKey(key);
        }
    }
}
