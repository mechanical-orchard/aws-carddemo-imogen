package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The edits of the expiry month (COCRDUPC 1250-EDIT-EXPIRY-MON) and of the expiry year
 * (1260-EDIT-EXPIRY-YEAR), each typed at the full length of its field, and the absence of any
 * rule on the date as a whole.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcExpiryScreenTest extends CocrdupcConversation {

    /**
     * A month overtyped with spaces and a month of two zeros are not supplied: 'Card expiry
     * month must be between 1 and 12' with '*' in the month; the '*' comes back with an
     * untouched Enter and is refused again.
     */
    @TestTemplate
    void aMonthOfSpacesOrOfZerosIsNotProvided(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.clearField("EXPMON");
        screen.pressEnter();
        refused(CARD_A).month(STAR).message(MONTH_REFUSED).on(screen);
        screen.assertMessage("Card expiry month must be between 1 and 12");
        screen.pressEnter();
        refused(CARD_A).month(STAR).message(MONTH_REFUSED).on(screen);

        screen.fillIn("EXPMON", "00");
        screen.pressEnter();
        refused(CARD_A).month(STAR).message(MONTH_REFUSED).on(screen);
        assertOnFile(CARD_A);
    }

    /** A month above 12 is refused with the month message and shown again as typed: 13, 20, 99. */
    @TestTemplate
    void aMonthAboveTwelveIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String month : List.of("13", "20", "99")) {
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            refused(CARD_A).month(month).message(MONTH_REFUSED).on(screen);
        }
    }

    /** Months 01 and 12, the two ends of the range, are accepted. */
    @TestTemplate
    void monthsOneAndTwelveAreAccepted(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String month : List.of("01", "12")) {
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            validated(CARD_A).month(month).on(screen);
            screen.pressFunctionKey("F12");
            showing(CARD_A).on(screen);
        }
    }

    /**
     * A month with a letter in it is no month between 1 and 12: 'AB', '1A', 'A1', and a digit
     * followed by a typed blank, are refused with the month message and shown again as typed.
     */
    @TestTemplate
    void aMonthWithALetterOrABlankBehindADigitIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String month : List.of("AB", "1A", "A1", "5 ")) {
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            refused(CARD_A).month(month).message(MONTH_REFUSED).on(screen);
        }
        assertOnFile(CARD_A);
    }

    /**
     * A year overtyped with spaces and a year of four zeros are not supplied: 'Invalid card
     * expiry year' with '*' in the year; the '*' comes back with an untouched Enter and is
     * refused again.
     */
    @TestTemplate
    void aYearOfSpacesOrOfZerosIsNotProvided(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.clearField("EXPYEAR");
        screen.pressEnter();
        refused(CARD_A).year(STAR).message(YEAR_REFUSED).on(screen);
        screen.assertMessage("Invalid card expiry year");
        screen.pressEnter();
        refused(CARD_A).year(STAR).message(YEAR_REFUSED).on(screen);

        screen.fillIn("EXPYEAR", "0000");
        screen.pressEnter();
        refused(CARD_A).year(STAR).message(YEAR_REFUSED).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * A year outside 1950 to 2099 is refused with 'Invalid card expiry year' and shown again as
     * typed: 1949 and 2100 just outside, 9999, 0001 and 1900.
     */
    @TestTemplate
    void aYearOutsideTheRangeIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String year : List.of("1949", "2100", "9999", "0001", "1900")) {
            screen.fillIn("EXPYEAR", year);
            screen.pressEnter();
            refused(CARD_A).year(year).message(YEAR_REFUSED).on(screen);
        }
    }

    /** Years 1950 and 2099, the two ends of the range, and 2026 are accepted. */
    @TestTemplate
    void yearsAtBothEndsOfTheRangeAreAccepted(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String year : List.of("1950", "2099", "2026")) {
            screen.fillIn("EXPYEAR", year);
            screen.pressEnter();
            validated(CARD_A).year(year).on(screen);
            screen.pressFunctionKey("F12");
            showing(CARD_A).on(screen);
        }
    }

    /**
     * A year that is no number of four digits is refused with the year message and shown again
     * as typed: letters, a letter O for a zero, a blank in front, a sign in front.
     */
    @TestTemplate
    void aYearWithLettersABlankInFrontOrASignIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String year : List.of("ABCD", "2O25", " 202", "+202", "-202")) {
            screen.fillIn("EXPYEAR", year);
            screen.pressEnter();
            refused(CARD_A).year(year).message(YEAR_REFUSED).on(screen);
        }
        assertOnFile(CARD_A);
    }

    /**
     * No rule compares the expiry date with today: month 01 of 1950 is accepted and stored as
     * '1950-01-20', the day being the one on file.
     */
    @TestTemplate
    void aDateLongPastIsAcceptedAndStored(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("EXPMON", "01");
        screen.fillIn("EXPYEAR", "1950");
        screen.pressEnter();
        validated(CARD_A).month("01").year("1950").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("01").year("1950").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "1950-01-20", "Y");
    }

    /**
     * No rule checks the date against the calendar: a card that expires on the 29th of August
     * 2025 takes month 02 and is stored as '2025-02-29', a day February 2025 does not have.
     */
    @TestTemplate
    void aDateThatDoesNotExistIsAcceptedAndStored(ScreenTestContext screen) {
        openCard(screen, CARD_29TH);

        screen.fillIn("EXPMON", "02");
        screen.pressEnter();
        validated(CARD_29TH).month("02").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_29TH).month("02").on(screen);
        assertSaved(screen, "7058267261837752", "00000000043", "BRITNEY WATERS", "2025-02-29", "Y");
    }
}
