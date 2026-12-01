package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The text fields of the customer: the names, the address, the state with its zip, and the
 * country (COACTUPC 1215-EDIT-MANDATORY, 1225-EDIT-ALPHA-REQD, 1235-EDIT-ALPHA-OPT,
 * 1270-EDIT-US-STATE-CD and 1280-EDIT-US-STATE-ZIP-CD with the tables of copybook CSLKPCDY).
 * Names, city, state and country take the 52 letters and the space; address line 1 takes
 * anything but nothing; address line 2, the government id and the account group have no edit.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcTextFieldsScreenTest extends CoactupcConversation {

    /** One field that must hold letters: the name its messages begin with and the field. */
    record Letters(String name, String field) {}

    private static final List<Letters> REQUIRED_LETTERS = List.of(
            new Letters("First Name", "ACSFNAM"), new Letters("Last Name", "ACSLNAM"),
            new Letters("State", "ACSSTTE"), new Letters("City", "ACSCITY"));

    /**
     * A first name, a last name, a state or a city left empty is refused with '<field> must be
     * supplied.' and shows '*'. Overtyped with spaces, and with '*' typed.
     */
    @TestTemplate
    void aNameAStateOrACityLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (Letters each : REQUIRED_LETTERS) {
            refused(screen, each.name() + " must be supplied.", each.field(), "");
            refused(screen, each.name() + " must be supplied.", each.field(), "*");
        }
    }

    /**
     * A first name with a character that is neither a letter nor a space is refused with 'First
     * Name can have alphabets only.' and shown as typed: a digit, an apostrophe, a hyphen, full
     * stops.
     */
    @TestTemplate
    void aFirstNameWithAnythingButLettersIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (String typed : List.of("Immanuel2", "D'Arcy", "Anne-Marie", "J.R.")) {
            refused(screen, "First Name can have alphabets only.", "ACSFNAM", typed);
        }
    }

    /**
     * A last name with a character that is neither a letter nor a space is refused with 'Last Name
     * can have alphabets only.': a digit, an apostrophe, a hyphen.
     */
    @TestTemplate
    void aLastNameWithAnythingButLettersIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (String typed : List.of("Kessler3", "O'Connell", "Smith-Jones")) {
            refused(screen, "Last Name can have alphabets only.", "ACSLNAM", typed);
        }
    }

    /**
     * A state with a character that is no letter is refused with 'State can have alphabets only.':
     * a digit behind or in front, a period.
     */
    @TestTemplate
    void aStateWithAnythingButLettersIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (String typed : List.of("N1", "1A", "N.")) {
            refused(screen, "State can have alphabets only.", "ACSSTTE", typed);
        }
    }

    /**
     * A city with a character that is neither a letter nor a space is refused with 'City can have
     * alphabets only.': a period, a hyphen, digits.
     */
    @TestTemplate
    void aCityWithAnythingButLettersIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (String typed : List.of("St. Louis", "Winston-Salem", "Area 51")) {
            refused(screen, "City can have alphabets only.", "ACSCITY", typed);
        }
    }

    /**
     * A customer with no country on file: the country is protected on this screen and still
     * edited, so any change to the account is refused with 'Country must be supplied.' and the
     * country shows '*'; the user cannot correct it here.
     */
    @TestTemplate
    void aCustomerWithNoCountryOnFileCannotBeChanged(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_80.id);
        Shown fetched = showing(ACCOUNT_80, CUSTOMER_80);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        enter(screen, "ACSCITY", "Elsewhere");

        assertPage(screen, Page.REFUSED, fetched.with("ACSCITY", "Elsewhere", "ACSCTRY", "*"),
                "Country must be supplied.");
    }

    /**
     * A customer whose country on file holds a digit: any change is refused with 'Country can have
     * alphabets only.', the country shown as stored and still protected.
     */
    @TestTemplate
    void aCustomerWhoseCountryOnFileIsNotLettersCannotBeChanged(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_81.id);
        Shown fetched = showing(ACCOUNT_81, CUSTOMER_81);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        enter(screen, "ACSCITY", "Elsewhere");

        assertPage(screen, Page.REFUSED, fetched.with("ACSCITY", "Elsewhere"), "Country can have alphabets only.");
    }

    /**
     * Names and a city of letters and spaces in any case are accepted as typed: lower case and
     * inner spaces are kept.
     */
    @TestTemplate
    void namesAndACityOfLettersAndSpacesAreAcceptedAsTyped(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSFNAM", "Mary Ann", "ACSLNAM", "de la Cruz", "ACSCITY", "West Bernita", "ACSMNAM",
                "van der");
    }

    /**
     * The middle name may be empty: overtyped with spaces it is accepted and shown empty. With a
     * character that is neither a letter nor a space it is refused with 'Middle Name can have
     * alphabets only.'.
     */
    @TestTemplate
    void theMiddleNameMayBeEmptyButNotAnythingButLetters(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSMNAM", "");
        for (String typed : List.of("Madeline2", "J.", "D'")) {
            refused(screen, "Middle Name can have alphabets only.", "ACSMNAM", typed);
        }
    }

    /**
     * Address line 1 left empty is refused with 'Address Line 1 must be supplied.' and shows '*';
     * any content that is not blank is accepted, digits, marks and lower case included, and all 50
     * positions.
     */
    @TestTemplate
    void addressLineOneMustBeSuppliedAndTakesAnything(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Address Line 1 must be supplied.", "ACSADL1", "");
        refused(screen, "Address Line 1 must be supplied.", "ACSADL1", "*");
        accepted(screen, "ACSADL1", "99 #7 Main St. / apt-2");
        accepted(screen, "ACSADL1", "12345678901234567890123456789012345678901234567890");
    }

    /**
     * Address line 2, the government id and the account group have no edit: each is accepted with
     * any content and when emptied, with spaces or with '*' alone, which empties the field.
     */
    @TestTemplate
    void addressLineTwoTheGovernmentIdAndTheGroupHaveNoEdit(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSADL2", "c/o #2 & more");
        accepted(screen, "ACSADL2", "");
        accepted(screen, "ACSGOVT", "AB-12/x");
        accepted(screen, "ACSGOVT", "");
        accepted(screen, "AADDGRP", "gold #1");
        accepted(screen, "AADDGRP", "");
        acceptedShowing(screen, ACCOUNT_1_SHOWN.with("ACSADL2", "", "ACSGOVT", "", "AADDGRP", ""), "ACSADL2", "*",
                "ACSGOVT", "*", "AADDGRP", "*");
    }

    /**
     * A state of two letters that is no code of the table is refused with 'State: is not a valid
     * state code': ZZ, XX, FM, AP, a code in lower case, and one letter.
     *
     * <p>The code in lower case is the one on file, NY, typed as 'ny'. Beside another change, a
     * city of Elsewhere, it is refused as no code of the table and shown as typed. Typed alone it
     * is no change, because letter case does not count in the comparison with what was fetched:
     * 'No change detected with respect to values fetched.', the state shown as NY again, the
     * fields open, both legends dark, no edit run. No record is written. The account holds its
     * amounts as plain digits, so that the comparison has the same outcome on the original.
     */
    @TestTemplate
    void aStateThatIsNoCodeOfTheTableIsRefused(ScreenTestContext screen) {
        reseed(CoactupcNoChangeScreenTest::account1WithAmountsAsPlainDigits);
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        for (String typed : List.of("ZZ", "XX", "FM", "AP", "ny", "N")) {
            if (typed.equals("ny")) {
                enter(screen, "ACSSTTE", typed);
                assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
                refused(screen, "State: is not a valid state code", "ACSSTTE", typed, "ACSCITY", "Elsewhere");
                continue;
            }
            refused(screen, "State: is not a valid state code", "ACSSTTE", typed);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * A state and a zip that are each valid but no pair of the table are refused with 'Invalid zip
     * code for state', both shown as typed: NC with the zip 12546, and NY with the zip 90210.
     */
    @TestTemplate
    void aStateAndAZipThatDoNotBelongTogetherAreRefused(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Invalid zip code for state", "ACSSTTE", "NC");
        refused(screen, "Invalid zip code for state", "ACSZIPC", "90210");
    }

    /**
     * A state and a zip that belong together pass: NY with 10001 and 14850, NC with 27601, and the
     * territory PR with 00601. Only the first two digits of the zip are looked at.
     */
    @TestTemplate
    void aStateAndAZipThatBelongTogetherAreAccepted(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSZIPC", "10001");
        accepted(screen, "ACSZIPC", "14850");
        accepted(screen, "ACSSTTE", "NC", "ACSZIPC", "27601");
        accepted(screen, "ACSSTTE", "NC", "ACSZIPC", "28999");
    }

    /**
     * The rule of state and zip runs only when both passed their own edits: with a state that is
     * no code and a zip with a letter the message is the state's, 'State: is not a valid state
     * code'; once the state is NY, the zip's, 'Zip must be all numeric.'.
     */
    @TestTemplate
    void theRuleOfStateAndZipWaitsForBothToBeValid(ScreenTestContext screen) {
        openAccount1(screen);
        enter(screen, "ACSSTTE", "ZZ", "ACSZIPC", "1254A");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSSTTE", "ZZ", "ACSZIPC", "1254A"),
                "State: is not a valid state code");

        enter(screen, "ACSSTTE", "NY");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSZIPC", "1254A"), "Zip must be all numeric.");
    }

    /**
     * Every field takes its whole length: a first, a middle and a last name of 25 letters, the two
     * address lines and a city of 50 characters, a government id of 20, a group of 10 and amounts
     * of 15 characters, all at once, pass every edit and are shown again to their last character.
     */
    @TestTemplate
    void everyFieldTakesItsWholeLength(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSFNAM", "FirstnameOfTwentyFiveChar", "ACSMNAM", "MiddlenameOfTwentyFiveChr", "ACSLNAM",
                "LastnameOfTwentyFiveChars", "ACSADL1", "Address line one of fifty characters, no. 12345678",
                "ACSADL2", "Address line two: fifty characters too, #987654321", "ACSCITY",
                "Llanfairpwllgwyngyllgogerychwyrndrobwllllantysilio", "ACSGOVT", "GOVT-ID-0123456789-Z", "AADDGRP",
                "GOLDMEMBER", "ACRDLIM", "+999,999,999.99", "ACURBAL", "-999,999,999.99");
    }

    /**
     * A text of full length that the edit of its field refuses is shown again whole: a last name
     * of 24 letters and a digit, a middle name of 24 letters and a period and a city of 49
     * letters and a digit, each refused with the message of its field and shown to its last
     * character.
     */
    @TestTemplate
    void aRefusedTextOfFullLengthIsShownAgainWhole(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Last Name can have alphabets only.", "ACSLNAM", "LastnameOfTwentyFiveChar9");
        refused(screen, "Middle Name can have alphabets only.", "ACSMNAM", "MiddlenameOfTwentyFiveCh.");
        refused(screen, "City can have alphabets only.", "ACSCITY",
                "Llanfairpwllgwyngyllgogerychwyrndrobwllllantysili9");
    }
}
