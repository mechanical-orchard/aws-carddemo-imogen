package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The four dates of the screen, each typed as a year, a month and a day: the open, expiry and
 * reissue date of the account and the customer's date of birth (COACTUPC 1200-EDIT-MAP-INPUTS
 * with the edits of copybook CSUTLDPY and the date service CSUTLDTC). Each rule is checked for
 * each of the four dates; the messages begin with the name of the date.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcDateScreenTest extends CoactupcConversation {

    /** One date of the screen: the name its messages begin with and its three fields. */
    record DateOnScreen(String name, String year, String month, String day) {}

    static final List<DateOnScreen> DATES = List.of(
            new DateOnScreen("Open Date", "OPNYEAR", "OPNMON", "OPNDAY"),
            new DateOnScreen("Expiry Date", "EXPYEAR", "EXPMON", "EXPDAY"),
            new DateOnScreen("Reissue Date", "RISYEAR", "RISMON", "RISDAY"),
            new DateOnScreen("Date of Birth", "DOBYEAR", "DOBMON", "DOBDAY"));

    /**
     * A year left empty is refused with '<date> : Year must be supplied.' (a blank before the
     * colon) and shows '*'; the month and the day are not marked. Overtyped with spaces, and with
     * '*' typed.
     *
     * <p>The '*' is typed with three blanks behind it, to the end of the field, and is received as
     * typed. Typed alone into the emptied field it arrives as '000*', which is no year
     * (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    @TestTemplate
    void aYearLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + " : Year must be supplied.", date.year(), "");
            refused(screen, date.name() + " : Year must be supplied.", date.year(), "*");
        }
    }

    /**
     * A year that is not four digits is refused with '<date> must be 4 digit number.' and shown as
     * typed: letters, a letter among digits, a space among digits, a sign.
     */
    @TestTemplate
    void aYearThatIsNotFourDigitsIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String year : List.of("ABCD", "20X4", "2 24", "-024")) {
                refused(screen, date.name() + " must be 4 digit number.", date.year(), year);
            }
        }
    }

    /**
     * A year of four digits whose first two are neither 19 nor 20 is refused with '<date> :
     * Century is not valid.': 1899, 2100, 0000 and 9999.
     */
    @TestTemplate
    void aYearOfAnotherCenturyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String year : List.of("1899", "2100", "0000", "9999")) {
                refused(screen, date.name() + " : Century is not valid.", date.year(), year);
            }
        }
    }

    /**
     * A month left empty is refused with '<date> : Month must be supplied.' and shows '*'.
     * Overtyped with spaces, and with '*' typed.
     *
     * <p>The '*' is typed with a blank behind it, to the end of the field, and is received as
     * typed. Typed alone into the emptied field it arrives as '0*', which is no month
     * (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    @TestTemplate
    void aMonthLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + " : Month must be supplied.", date.month(), "");
            refused(screen, date.name() + " : Month must be supplied.", date.month(), "*");
        }
    }

    /**
     * A month of two digits outside 01 to 12 is refused with '<date>: Month must be a number
     * between 1 and 12.' (no blank before the colon): 00, 13 and 99.
     */
    @TestTemplate
    void aMonthOutsideOneToTwelveIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String month : List.of("00", "13", "99")) {
                refused(screen, date.name() + ": Month must be a number between 1 and 12.", date.month(), month);
            }
        }
    }

    /**
     * A month that is no number is refused with the same message and shown as typed: two letters,
     * a digit and a letter either way round, one letter.
     *
     * <p>The one letter is typed with a blank behind it and shown as 'J'. Typed alone into the
     * emptied field it arrives and is shown as '0J', refused with the same message
     * (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    @TestTemplate
    void aMonthThatIsNoNumberIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String month : List.of("AB", "1A", "A1", "J")) {
                refused(screen, date.name() + ": Month must be a number between 1 and 12.", date.month(), month);
            }
        }
    }

    /**
     * A day left empty is refused with '<date> : Day must be supplied.' and shows '*'. Overtyped
     * with spaces, and with '*' typed.
     *
     * <p>The '*' is typed with a blank behind it, to the end of the field, and is received as
     * typed. Typed alone into the emptied field it arrives as '0*', which is no day
     * (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    @TestTemplate
    void aDayLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + " : Day must be supplied.", date.day(), "");
            refused(screen, date.name() + " : Day must be supplied.", date.day(), "*");
        }
    }

    /**
     * A day that is no number is refused with '<date>:day must be a number between 1 and 31.' (no
     * blank behind the colon, a small d) and shown as typed.
     */
    @TestTemplate
    void aDayThatIsNoNumberIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String day : List.of("AB", "1A", "X1")) {
                refused(screen, date.name() + ":day must be a number between 1 and 31.", date.day(), day);
            }
        }
    }

    /**
     * A day outside 1 to 31 is refused with the same message: 00, 32 and 99; and so are '.5' and
     * '0.', which are numbers below 1.
     */
    @TestTemplate
    void aDayOutsideOneToThirtyOneIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String day : List.of("00", "32", "99", ".5", "0.")) {
                refused(screen, date.name() + ":day must be a number between 1 and 31.", date.day(), day);
            }
        }
    }

    /**
     * The 31st of a month that has no 31 days is refused with '<date>:Cannot have 31 days in this
     * month.', month and day shown as typed: April, June, September, November and February.
     */
    @TestTemplate
    void theThirtyFirstOfAShortMonthIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String month : List.of("04", "06", "09", "11", "02")) {
                refused(screen, date.name() + ":Cannot have 31 days in this month.", date.month(), month,
                        date.day(), "31");
            }
        }
    }

    /**
     * The 31st of January, March, May, July, August, October and December is accepted, for the
     * open date; the 31st of one of them for each other date.
     */
    @TestTemplate
    void theThirtyFirstOfALongMonthIsAccepted(ScreenTestContext screen) {
        openAccount1(screen);
        for (String month : List.of("01", "03", "05", "07", "08", "10", "12")) {
            accepted(screen, "OPNMON", month, "OPNDAY", "31");
        }
        accepted(screen, "EXPMON", "03", "EXPDAY", "31");
        accepted(screen, "RISMON", "08", "RISDAY", "31");
        accepted(screen, "DOBMON", "12", "DOBDAY", "31");
    }

    /**
     * The 30th of February is refused with '<date>:Cannot have 30 days in this month.'.
     */
    @TestTemplate
    void theThirtiethOfFebruaryIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + ":Cannot have 30 days in this month.", date.month(), "02", date.day(),
                    "30");
        }
    }

    /**
     * The 29th of February of a year that is no leap year is refused with '<date>:Not a leap
     * year.Cannot have 29 days in this month.': 2023, and 1900, which is divided by 400 because it
     * ends in 00.
     */
    @TestTemplate
    void theTwentyNinthOfFebruaryOfAYearThatIsNoLeapYearIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String year : List.of("2023", "1900")) {
                refused(screen, date.name() + ":Not a leap year.Cannot have 29 days in this month.", date.year(),
                        year, date.month(), "02", date.day(), "29");
            }
        }
    }

    /**
     * The 29th of February of a leap year is accepted: 2024 and 2000 for the three dates of the
     * account, 2000 and 1996 for the date of birth.
     */
    @TestTemplate
    void theTwentyNinthOfFebruaryOfALeapYearIsAccepted(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES.subList(0, 3)) {
            accepted(screen, date.year(), "2024", date.month(), "02", date.day(), "29");
            accepted(screen, date.year(), "2000", date.month(), "02", date.day(), "29");
        }
        accepted(screen, "DOBYEAR", "2000", "DOBMON", "02", "DOBDAY", "29");
        accepted(screen, "DOBYEAR", "1996", "DOBMON", "02", "DOBDAY", "29");
    }

    /**
     * A calendar day of 1900 to 2099 passes the three edits and the date service for every date:
     * the first day of 1900 and the last of 2099 for the dates of the account, the first day of
     * 1900 and the day before the current date, 14 January 2024, for the date of birth. Month and
     * day are typed with two digits each.
     */
    @TestTemplate
    void aCalendarDayPassesForEveryDate(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES.subList(0, 3)) {
            accepted(screen, date.year(), "1900", date.month(), "01", date.day(), "01");
            accepted(screen, date.year(), "2099", date.month(), "12", date.day(), "31");
            accepted(screen, date.year(), "2020", date.month(), "02", date.day(), "29");
        }
        accepted(screen, "DOBYEAR", "1900", "DOBMON", "01", "DOBDAY", "01");
        accepted(screen, "DOBYEAR", "1999", "DOBMON", "02", "DOBDAY", "09");
        accepted(screen, "DOBYEAR", "2024", "DOBMON", "01", "DOBDAY", "14");
    }

    /**
     * No rule ties the dates of the account to each other or to the current date: an expiry date
     * before the open date, a reissue date in 1999 and an open date in 2099, all at once, pass.
     */
    @TestTemplate
    void theDatesOfTheAccountAreNotComparedWithEachOtherOrWithToday(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "EXPYEAR", "2010", "EXPMON", "01", "EXPDAY", "01", "RISYEAR", "1999", "RISMON", "12",
                "RISDAY", "31", "OPNYEAR", "2099", "OPNMON", "12", "OPNDAY", "31");
    }

    /**
     * The parts of a date are edited one after the other without stopping. A year of letters and
     * a day of 32: the message is the year's, and both are shown as typed.
     */
    @TestTemplate
    void aRefusedYearDoesNotStopTheEditOfTheDay(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + " must be 4 digit number.", date.year(), "ABCD", date.day(), "32");
        }
    }

    /**
     * A month left empty beside a day of 31: the message is '<date> : Month must be supplied.',
     * but the month shows no '*': the rule of 31 days finds the empty month to be no month of 31
     * days and marks month and day as wrong, which replaces the mark of an empty month. Beside a
     * day of 15 the empty month shows '*'.
     */
    @TestTemplate
    void anEmptyMonthBesideADayOfThirtyOneShowsNoAsterisk(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refusedShowing(screen, date.name() + " : Month must be supplied.",
                    ACCOUNT_1_SHOWN.with(date.month(), "", date.day(), "31"), date.month(), "", date.day(), "31");
            refused(screen, date.name() + " : Month must be supplied.", date.month(), "", date.day(), "15");
        }
    }

    /**
     * A year left empty beside the 30th of February: the message is '<date> : Year must be
     * supplied.', the year shows '*', month and day are shown as typed.
     */
    @TestTemplate
    void anEmptyYearDoesNotStopTheRulesOfDayAndMonth(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            refused(screen, date.name() + " : Year must be supplied.", date.year(), "", date.month(), "02",
                    date.day(), "30");
        }
    }

    /**
     * A day written with a space, a sign or a point that still reads as a number from 1 to 31 is
     * accepted, and the characters typed are what the page keeps: ' 5', '+5' and '5.'.
     */
    @TestTemplate
    void aDayWithASpaceASignOrAPointThatReadsAsANumberIsAccepted(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String day : List.of(" 5", "+5", "5.")) {
                accepted(screen, date.day(), day);
            }
        }
    }
}
