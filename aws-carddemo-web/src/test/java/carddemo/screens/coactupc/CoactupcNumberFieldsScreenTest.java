package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The two yes/no fields and the fields that must be all digits: the account status and the
 * primary card holder flag (COACTUPC 1220-EDIT-YESNO), the three parts of the SSN
 * (1265-EDIT-US-SSN), the FICO score (1275-EDIT-FICO-SCORE), the zip and the EFT account id
 * (1245-EDIT-NUM-REQD). None of these fields is justified by the map, so a value shorter than
 * its field arrives with spaces behind it and is not numeric.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcNumberFieldsScreenTest extends CoactupcConversation {

    /**
     * An account status left empty is refused with 'Account Status must be supplied.' and shows
     * '*'; a zero counts as not supplied and is shown as '*' too.
     */
    @TestTemplate
    void anAccountStatusLeftEmptyOrZeroIsRefused(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Account Status must be supplied.", "ACSTTUS", "");
        refused(screen, "Account Status must be supplied.", "ACSTTUS", "*");
        refusedShowing(screen, "Account Status must be supplied.", ACCOUNT_1_SHOWN.with("ACSTTUS", "*"), "ACSTTUS",
                "0");
    }

    /**
     * An account status that is neither Y nor N in upper case is refused with 'Account Status must
     * be Y or N.' and shown as typed: X, 1, a small n, and a small y beside another change. The
     * program does not put what it receives in upper case.
     */
    @TestTemplate
    void anAccountStatusThatIsNotYOrNIsRefused(ScreenTestContext screen) {
        openAccount1(screen);

        for (String typed : List.of("X", "1", "n")) {
            refused(screen, "Account Status must be Y or N.", "ACSTTUS", typed);
        }
        refused(screen, "Account Status must be Y or N.", "ACSTTUS", "y", "ACSFNAM", "IMMANUELLE");
    }

    /**
     * A primary card holder flag left empty is refused with 'Primary Card Holder must be
     * supplied.' and shows '*'; a zero counts as not supplied and is shown as '*' too.
     */
    @TestTemplate
    void aPrimaryCardHolderFlagLeftEmptyOrZeroIsRefused(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Primary Card Holder must be supplied.", "ACSPFLG", "");
        refused(screen, "Primary Card Holder must be supplied.", "ACSPFLG", "*");
        refusedShowing(screen, "Primary Card Holder must be supplied.", ACCOUNT_1_SHOWN.with("ACSPFLG", "*"),
                "ACSPFLG", "0");
    }

    /**
     * A primary card holder flag that is neither Y nor N in upper case is refused with 'Primary
     * Card Holder must be Y or N.' and shown as typed.
     */
    @TestTemplate
    void aPrimaryCardHolderFlagThatIsNotYOrNIsRefused(ScreenTestContext screen) {
        openAccount1(screen);

        for (String typed : List.of("X", "1", "n")) {
            refused(screen, "Primary Card Holder must be Y or N.", "ACSPFLG", typed);
        }
        refused(screen, "Primary Card Holder must be Y or N.", "ACSPFLG", "y", "ACSFNAM", "IMMANUELLE");
    }

    /** N in upper case is accepted in both yes/no fields, each on its own and both at once. */
    @TestTemplate
    void nIsAcceptedInBothYesNoFields(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSTTUS", "N");
        accepted(screen, "ACSPFLG", "N");
        accepted(screen, "ACSTTUS", "N", "ACSPFLG", "N");
    }

    /**
     * The first part of the SSN left empty is refused with 'SSN: First 3 chars must be supplied.'
     * and shows '*'.
     */
    @TestTemplate
    void theFirstPartOfTheSsnLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "SSN: First 3 chars must be supplied.", "ACTSSN1", "");
        refused(screen, "SSN: First 3 chars must be supplied.", "ACTSSN1", "*");
    }

    /**
     * The first part of the SSN that is not three digits is refused with 'SSN: First 3 chars must
     * be all numeric.' and shown as typed: a letter, a space among digits, and two digits, which
     * arrive with a space behind them. Three zeros are refused with 'SSN: First 3 chars must not
     * be zero.'.
     */
    @TestTemplate
    void theFirstPartOfTheSsnMustBeThreeDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        for (String typed : List.of("12A", "1 2", "12")) {
            refused(screen, "SSN: First 3 chars must be all numeric.", "ACTSSN1", typed);
        }
        refused(screen, "SSN: First 3 chars must not be zero.", "ACTSSN1", "000");
    }

    /**
     * The first part of the SSN may not be 666 or 900 to 999: 'SSN: First 3 chars: should not be
     * 000, 666, or between 900 and 999'. The numbers beside them, 665, 667, 899 and 001, are
     * accepted.
     */
    @TestTemplate
    void theFirstPartOfTheSsnMayNotBe666Or900To999(ScreenTestContext screen) {
        openAccount1(screen);

        for (String typed : List.of("666", "900", "950", "999")) {
            refused(screen, "SSN: First 3 chars: should not be 000, 666, or between 900 and 999", "ACTSSN1", typed);
        }
        for (String typed : List.of("665", "667", "899", "001")) {
            accepted(screen, "ACTSSN1", typed);
        }
    }

    /**
     * The second part of the SSN: empty 'SSN 4th & 5th chars must be supplied.' with '*'; not two
     * digits 'SSN 4th & 5th chars must be all numeric.' (a letter, a sign, one digit); two zeros
     * 'SSN 4th & 5th chars must not be zero.'; 01 and 99 are accepted.
     */
    @TestTemplate
    void theSecondPartOfTheSsnMustBeTwoDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "SSN 4th & 5th chars must be supplied.", "ACTSSN2", "");
        refused(screen, "SSN 4th & 5th chars must be supplied.", "ACTSSN2", "*");
        for (String typed : List.of("9A", "-1", "7")) {
            refused(screen, "SSN 4th & 5th chars must be all numeric.", "ACTSSN2", typed);
        }
        refused(screen, "SSN 4th & 5th chars must not be zero.", "ACTSSN2", "00");
        accepted(screen, "ACTSSN2", "01");
        accepted(screen, "ACTSSN2", "99");
    }

    /**
     * The third part of the SSN: empty 'SSN Last 4 chars must be supplied.' with '*'; not four
     * digits 'SSN Last 4 chars must be all numeric.' (a letter, a point, three digits); four zeros
     * 'SSN Last 4 chars must not be zero.'; 0001 and 9999 are accepted.
     */
    @TestTemplate
    void theThirdPartOfTheSsnMustBeFourDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "SSN Last 4 chars must be supplied.", "ACTSSN3", "");
        refused(screen, "SSN Last 4 chars must be supplied.", "ACTSSN3", "*");
        for (String typed : List.of("38A8", "1.5", "388")) {
            refused(screen, "SSN Last 4 chars must be all numeric.", "ACTSSN3", typed);
        }
        refused(screen, "SSN Last 4 chars must not be zero.", "ACTSSN3", "0000");
        accepted(screen, "ACTSSN3", "0001");
        accepted(screen, "ACTSSN3", "9999");
    }

    /**
     * The second and third part of the SSN are edited only when the first part is supplied,
     * numeric and not zero. With the first part emptied, the second AB and the third emptied, the
     * message is that of the first part; the second shows AB, and the third, which is not marked,
     * shows the 9999 of the map. With the first part 020 again the second part is refused; with
     * 97 there every edit passes, and the 9999 that came back with the screen is the third part.
     */
    @TestTemplate
    void theOtherPartsOfTheSsnAreNotEditedWhileTheFirstIsMissing(ScreenTestContext screen) {
        openAccount1(screen);
        blankOut(screen, "ACTSSN1", "ACTSSN3");
        enter(screen, "ACTSSN2", "AB");
        Shown now = ACCOUNT_1_SHOWN.with("ACTSSN1", "*", "ACTSSN2", "AB", "ACTSSN3", "9999");
        assertPage(screen, Page.REFUSED, now, "SSN: First 3 chars must be supplied.");

        enter(screen, "ACTSSN1", "020");
        now = now.with("ACTSSN1", "020");
        assertPage(screen, Page.REFUSED, now, "SSN 4th & 5th chars must be all numeric.");

        enter(screen, "ACTSSN2", "97");
        assertPage(screen, Page.VALIDATED, now.with("ACTSSN2", "97"), NO_MESSAGE);
    }

    /**
     * With a first part of 666, which is supplied, numeric and not zero, the other two parts are
     * edited in the same answer: the message is that of the first part, and an emptied third part
     * shows '*'.
     */
    @TestTemplate
    void theOtherPartsOfTheSsnAreEditedBesideAFirstPartOf666(ScreenTestContext screen) {
        openAccount1(screen);
        blankOut(screen, "ACTSSN3");

        enter(screen, "ACTSSN1", "666", "ACTSSN2", "AB");

        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACTSSN1", "666", "ACTSSN2", "AB", "ACTSSN3", "*"),
                "SSN: First 3 chars: should not be 000, 666, or between 900 and 999");
    }

    /** A whole SSN typed anew, 123, 45 and 6789, is accepted; the parts are not checked against each other. */
    @TestTemplate
    void aValidSsnIsAccepted(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACTSSN1", "123", "ACTSSN2", "45", "ACTSSN3", "6789");
    }

    /**
     * The FICO score: empty 'FICO Score must be supplied.' with '*'; not three digits 'FICO Score
     * must be all numeric.' (a letter, a sign, two digits); three zeros 'FICO Score must not be
     * zero.'.
     */
    @TestTemplate
    void theFicoScoreMustBeThreeDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "FICO Score must be supplied.", "ACSTFCO", "");
        refused(screen, "FICO Score must be supplied.", "ACSTFCO", "*");
        for (String typed : List.of("7A0", "+70", "70")) {
            refused(screen, "FICO Score must be all numeric.", "ACSTFCO", typed);
        }
        refused(screen, "FICO Score must not be zero.", "ACSTFCO", "000");
    }

    /**
     * A FICO score of three digits outside 300 to 850 is refused with 'FICO Score: should be
     * between 300 and 850': 299, 851, 001 and 999. 300 and 850 are accepted.
     */
    @TestTemplate
    void theFicoScoreMustBeBetween300And850(ScreenTestContext screen) {
        openAccount1(screen);

        for (String typed : List.of("299", "851", "001", "999")) {
            refused(screen, "FICO Score: should be between 300 and 850", "ACSTFCO", typed);
        }
        accepted(screen, "ACSTFCO", "300");
        accepted(screen, "ACSTFCO", "850");
    }

    /**
     * The zip: empty 'Zip must be supplied.' with '*'; not five digits 'Zip must be all numeric.'
     * (a letter, a hyphen, four digits); five zeros 'Zip must not be zero.'.
     */
    @TestTemplate
    void theZipMustBeFiveDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "Zip must be supplied.", "ACSZIPC", "");
        refused(screen, "Zip must be supplied.", "ACSZIPC", "*");
        for (String typed : List.of("1254A", "12-46", "1254")) {
            refused(screen, "Zip must be all numeric.", "ACSZIPC", typed);
        }
        refused(screen, "Zip must not be zero.", "ACSZIPC", "00000");
    }

    /**
     * The EFT account id: empty 'EFT Account Id must be supplied.' with '*'; not ten digits 'EFT
     * Account Id must be all numeric.' (letters, eight digits); ten zeros 'EFT Account Id must not
     * be zero.'; ten nines are accepted.
     */
    @TestTemplate
    void theEftAccountIdMustBeTenDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);

        refused(screen, "EFT Account Id must be supplied.", "ACSEFTC", "");
        refused(screen, "EFT Account Id must be supplied.", "ACSEFTC", "*");
        for (String typed : List.of("00535817AB", "53581756")) {
            refused(screen, "EFT Account Id must be all numeric.", "ACSEFTC", typed);
        }
        refused(screen, "EFT Account Id must not be zero.", "ACSEFTC", "0000000000");
        accepted(screen, "ACSEFTC", "9999999999");
    }
}
