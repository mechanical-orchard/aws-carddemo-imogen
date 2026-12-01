package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What Enter makes of the details as a whole (COACTUPC 1100-RECEIVE-MAP, 1200-EDIT-MAP-INPUTS,
 * 1205-COMPARE-OLD-NEW and 2000-DECIDE-ACTION): a field that is blank on file counts as
 * changed, '*' alone and spaces are "not supplied", every edit runs and the first message in
 * the order of the edits is shown, and a screen that passes every edit asks for F5.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcChangeScreenTest extends CoactupcConversation {

    /**
     * An account as the sample files have it, nothing typed, Enter: the group is blank on file,
     * so the screen counts as changed and every edit runs. The stored FICO score of 274 is
     * refused, 'FICO Score: should be between 300 and 850'; the values stay as fetched, the legend
     * of F12 is shown.
     */
    @TestTemplate
    void anUntouchedSampleAccountIsEditedBecauseItsGroupIsBlank(ScreenTestContext screen) {
        reseed(CoactupcConversation::sample);
        open(screen);
        fetch(screen, SAMPLE_ACCOUNT_1.id);
        Shown fetched = showing(SAMPLE_ACCOUNT_1, SAMPLE_CUSTOMER_1);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        screen.pressEnter();

        assertPage(screen, Page.REFUSED, fetched, "FICO Score: should be between 300 and 850");
    }

    /**
     * The sample account corrected field by field: with the FICO score made 700 the area code 373
     * of the second phone is refused; with 212 there, the state NC with the zip 12546; with NY
     * every edit passes and the page asks for F5.
     */
    @TestTemplate
    void theSampleAccountPassesOnceItsThreeRefusedValuesAreCorrected(ScreenTestContext screen) {
        reseed(CoactupcConversation::sample);
        open(screen);
        fetch(screen, SAMPLE_ACCOUNT_1.id);
        Shown fetched = showing(SAMPLE_ACCOUNT_1, SAMPLE_CUSTOMER_1);

        enter(screen, "ACSTFCO", "700");
        assertPage(screen, Page.REFUSED, fetched.with("ACSTFCO", "700"),
                "Phone Number 2: Not valid North America general purpose area code");

        enter(screen, "ACSPH2A", "212");
        assertPage(screen, Page.REFUSED, fetched.with("ACSTFCO", "700", "ACSPH2A", "212"),
                "Invalid zip code for state");

        enter(screen, "ACSSTTE", "NY");
        assertPage(screen, Page.VALIDATED, fetched.with("ACSTFCO", "700", "ACSPH2A", "212", "ACSSTTE", "NY"),
                NO_MESSAGE);
    }

    /**
     * A record that passes every edit but has blank fields on file: group, middle name, address
     * line 2, government id and the second phone. Nothing typed, Enter: the blank fields count as
     * changed, every edit passes, and the page asks for F5 showing them empty.
     */
    @TestTemplate
    void anUntouchedAccountWithBlankOptionalFieldsIsValidated(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_82.id);
        Shown fetched = showing(ACCOUNT_82, CUSTOMER_82);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        screen.pressEnter();

        assertPage(screen, Page.VALIDATED, fetched, NO_MESSAGE);
    }

    /**
     * '*' alone is "not supplied" in a detail field: Enter on a refusal page with the '*' of an
     * emptied last name left in place repeats 'Last Name must be supplied.'; '*' typed into the
     * middle name empties it, which is accepted; '*' inside other text is content, and 'A*' is no
     * name.
     */
    @TestTemplate
    void anAsteriskAloneInADetailFieldIsNothingSupplied(ScreenTestContext screen) {
        openAccount1(screen);
        blankOut(screen, "ACSLNAM");
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSLNAM", "*"), "Last Name must be supplied.");

        screen.pressEnter();
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSLNAM", "*"), "Last Name must be supplied.");

        enter(screen, "ACSLNAM", "Kessler", "ACSFNAM", "A*");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSFNAM", "A*"),
                "First Name can have alphabets only.");

        enter(screen, "ACSFNAM", "Immanuel", "ACSMNAM", "*");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSMNAM", ""), NO_MESSAGE);
    }

    /**
     * Every open field overtyped with spaces at once: each is received as not supplied. The fields
     * that must be supplied show '*', the first message is that of the account status, the second
     * and third part of the SSN show 99 and 9999 because the first part failed, and the fields that
     * may be empty (group, middle name, address line 2, both phones, government id) are empty and
     * unmarked. The account number, the customer id and the country, which are protected, keep
     * their values.
     */
    @TestTemplate
    void everyOpenFieldOvertypedWithSpacesIsNotSupplied(ScreenTestContext screen) {
        openAccount1(screen);
        for (String field : DETAIL_FIELDS) {
            if (!NEVER_OPEN.contains(field)) {
                screen.clearField(field);
            }
        }

        screen.pressEnter();

        assertPage(screen, Page.REFUSED,
                CoactupcKeysScreenTest.NOTHING_RECEIVED.with("ACCTSID", ACCOUNT_1.id, "ACSTNUM", CUSTOMER_1.id,
                        "ACSCTRY", "USA"),
                "Account Status must be supplied.");
    }

    /**
     * A field shown empty, typed into and then erased with Erase EOF is received as not supplied:
     * in the account with blank optional fields, text typed into the group, the middle name,
     * address line 2, the government id and the three parts of the second phone and erased again
     * leaves them empty; with the city changed the page asks for F5. A part of a phone number that
     * holds nothing is not filled with zeros.
     */
    @TestTemplate
    void aFieldTypedIntoAndErasedIsNotSupplied(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_82.id);
        Shown fetched = showing(ACCOUNT_82, CUSTOMER_82);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        type(screen, "AADDGRP", "GOLD", "ACSMNAM", "Middle", "ACSADL2", "Floor 2", "ACSGOVT", "ID-1",
                "ACSPH2A", "212", "ACSPH2B", "555", "ACSPH2C", "0100", "ACSCITY", "Elsewhere");
        for (String field : new String[] {"AADDGRP", "ACSMNAM", "ACSADL2", "ACSGOVT", "ACSPH2A", "ACSPH2B", "ACSPH2C"}) {
            Keys.eraseEof(screen, field);
        }
        screen.pressEnter();

        assertPage(screen, Page.VALIDATED, fetched.with("ACSCITY", "Elsewhere"), NO_MESSAGE);
    }

    /**
     * A change that passes every edit asks for F5 and writes nothing yet: 'Changes validated.Press
     * F5 to save', no message, every field protected and showing what was received, the amounts
     * in the format of the screen, 'F5=Save' and 'F12=Cancel' shown.
     */
    @TestTemplate
    void aChangeThatPassesEveryEditAsksForF5(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);

        enter(screen, "ACSFNAM", "IMMANUELLE", "ACRDLIM", "2500");

        assertPage(screen, Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE", "ACRDLIM", "+      2,500.00"), NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * Several fields wrong at once: every one is edited, the message is that of the first in the
     * order of the edits, and every refused field shows what was received, an emptied one '*'.
     * With the status X, the credit limit ABC and the last name emptied the message is 'Account
     * Status must be Y or N.'; once the status is Y again, 'Credit Limit is not valid'.
     */
    @TestTemplate
    void theFirstRefusedFieldGivesTheMessage(ScreenTestContext screen) {
        openAccount1(screen);
        type(screen, "ACSTTUS", "X", "ACRDLIM", "ABC");
        blankOut(screen, "ACSLNAM");
        screen.pressEnter();
        Shown refused = ACCOUNT_1_SHOWN.with("ACSTTUS", "X", "ACRDLIM", "ABC", "ACSLNAM", "*");
        assertPage(screen, Page.REFUSED, refused, "Account Status must be Y or N.");

        enter(screen, "ACSTTUS", "Y");
        assertPage(screen, Page.REFUSED, refused.with("ACSTTUS", "Y"), "Credit Limit is not valid");

        enter(screen, "ACRDLIM", "2020");
        assertPage(screen, Page.REFUSED, refused.with("ACSTTUS", "Y", "ACRDLIM", "+      2,020.00"),
                "Last Name must be supplied.");
    }

    /**
     * The order of the edits, with one value wrong in each group of fields: corrected one after
     * the other, the message is in turn that of the account status, the open date, the credit
     * limit, the expiry date, the cash credit limit, the reissue date, the current balance, the
     * cycle credit, the cycle debit, the SSN, the date of birth, the FICO score, the first, middle
     * and last name, address line 1, the state, the zip, the city, the first phone, the second
     * phone, the EFT account id and the primary card holder; then the page asks for F5.
     *
     * <p>Each value is put back to the one that was fetched, so with the last of them the screen
     * equals what was fetched: the answer is 'No change detected with respect to values fetched.'
     * on the page of a refusal, the values as fetched, the fields open, 'F12=Cancel' still shown
     * and 'F5=Save' dark, and no record is written. The page asks for F5 once a field differs
     * again: the group typed as GOLD. The account holds its amounts as plain digits, so that the
     * comparison with what was fetched has the same outcome on the original.
     */
    @TestTemplate
    void theMessageFollowsTheOrderOfTheEdits(ScreenTestContext screen) {
        reseed(CoactupcNoChangeScreenTest::account1WithAmountsAsPlainDigits);
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        String[][] wrongThenRightAndMessage = {
            {"ACSTTUS", "X", "Y", "Account Status must be Y or N."},
            {"OPNMON", "13", "11", "Open Date: Month must be a number between 1 and 12."},
            {"ACRDLIM", "ABC", "+      2,020.00", "Credit Limit is not valid"},
            {"EXPDAY", "32", "20", "Expiry Date:day must be a number between 1 and 31."},
            {"ACSHLIM", "1.2.3", "+      1,020.00", "Cash Credit Limit is not valid"},
            {"RISYEAR", "1899", "2025", "Reissue Date : Century is not valid."},
            {"ACURBAL", "--5", "+        194.00", "Current Balance is not valid"},
            {"ACRCYCR", "12AB", "+           .00", "Current Cycle Credit Limi is not valid"},
            {"ACRCYDB", "$", "+           .00", "Current Cycle Debit Limit is not valid"},
            {"ACTSSN2", "00", "97", "SSN 4th & 5th chars must not be zero."},
            {"DOBYEAR", "ABCD", "1961", "Date of Birth must be 4 digit number."},
            {"ACSTFCO", "851", "700", "FICO Score: should be between 300 and 850"},
            {"ACSFNAM", "Immanuel2", "Immanuel", "First Name can have alphabets only."},
            {"ACSMNAM", "J.", "Madeline", "Middle Name can have alphabets only."},
            {"ACSLNAM", "O'Connell", "Kessler", "Last Name can have alphabets only."},
            {"ACSSTTE", "N1", "NY", "State can have alphabets only."},
            {"ACSZIPC", "1254A", "12546", "Zip must be all numeric."},
            {"ACSCITY", "Area 51", "Altenwerthshire", "City can have alphabets only."},
            {"ACSPH1B", "000", "119", "Phone Number 1: Prefix code cannot be zero"},
            {"ACSPH2C", "83A0", "8684", "Phone Number 2: Line number code must be A 4 digit number."},
            {"ACSEFTC", "0000000000", "0053581756", "EFT Account Id must not be zero."},
            {"ACSPFLG", "n", "Y", "Primary Card Holder must be Y or N."},
        };
        Shown now = ACCOUNT_1_SHOWN;
        for (String[] each : wrongThenRightAndMessage) {
            screen.fillIn(each[0], each[1]);
            now = now.with(each[0], each[1]);
        }
        blankOut(screen, "ACSADL1");
        now = now.with("ACSADL1", "*");
        screen.pressEnter();

        for (int i = 0; i < wrongThenRightAndMessage.length; i++) {
            String[] each = wrongThenRightAndMessage[i];
            assertPage(screen, Page.REFUSED, now, each[3]);
            if (each[0].equals("ACSLNAM")) {
                enter(screen, each[0], each[2]);
                now = now.with(each[0], each[2]);
                assertPage(screen, Page.REFUSED, now, "Address Line 1 must be supplied.");
                enter(screen, "ACSADL1", "618 Deshaun Route");
                now = now.with("ACSADL1", "618 Deshaun Route");
            } else {
                enter(screen, each[0], each[2]);
                now = now.with(each[0], each[2]);
            }
        }
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN, NO_CHANGE);
        assertEquals(before, everyRecord(), "every record of every file after no change");

        enter(screen, "AADDGRP", "GOLD");
        now = now.with("AADDGRP", "GOLD");
        assertPage(screen, Page.VALIDATED, now, NO_MESSAGE);
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * How the amounts are shown again after a refusal: one that passed its edit in the format of
     * the screen whatever was typed, one that failed exactly as typed, an empty one as '*'. With
     * the credit limit 2500, the cash credit limit ABC and the balance emptied: '+      2,500.00',
     * 'ABC' and '*' under 'Cash Credit Limit is not valid'.
     */
    @TestTemplate
    void afterARefusalAValidAmountIsFormattedAndARefusedOneIsShownAsTyped(ScreenTestContext screen) {
        openAccount1(screen);
        type(screen, "ACRDLIM", "2500", "ACSHLIM", "ABC");
        blankOut(screen, "ACURBAL", "ACSLNAM");

        screen.pressEnter();

        assertPage(screen, Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACRDLIM", "+      2,500.00", "ACSHLIM", "ABC", "ACURBAL", "*", "ACSLNAM", "*"),
                "Cash Credit Limit is not valid");
    }
}
