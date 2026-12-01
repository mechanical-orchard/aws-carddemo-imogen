package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The checks of the two dates of a custom report once all six fields are filled and converted
 * (CORPT00C PROCESS-ENTER-KEY): the start month above 12, the start day above 31, the end
 * month above 12, the end day above 31, then the start date and the end date as days of the
 * calendar, asked of the date routine CSUTLDTC. The first check that fails answers. A day
 * before 15 October 1582 is let through, while a date no calendar has is refused in those
 * years too; the year 0000 is let through with any month and day. Nothing ties the two dates
 * to each other or to today.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cDateChecksScreenTest extends Corpt00cConversation {

    private static Form from(String month, String day, String year) {
        return BLANK.custom("X").start(month, day, year).end("12", "31", "2024");
    }

    private static Form until(String month, String day, String year) {
        return BLANK.custom("X").start("01", "01", "2024").end(month, day, year);
    }

    /**
     * A start month of 13: 'Start Date - Not a valid Month...', the 13 and the Y kept, the
     * other dates as typed, nothing written.
     */
    @TestTemplate
    void aStartMonthOfThirteenIsRefused(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("13", "15", "2024").end("01", "31", "2024").confirm("Y");

        enter(screen, typed);

        assertForm(screen, typed, START_MONTH_INVALID);
        assertQueueHoldsNothing();
    }

    /** Start months of 20 and 99 are refused; the other five fields come back converted, 1 as 01. */
    @TestTemplate
    void startMonthsAboveTwelveAreRefusedAndTheOtherFieldsComeBackConverted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("20", "5", "24").end("1", "9", "2024"));
        assertForm(screen, BLANK.custom("X").start("20", "05", "0024").end("01", "09", "2024"), START_MONTH_INVALID);

        enter(screen, BLANK.start("99", "", ""));
        assertForm(screen, BLANK.custom("X").start("99", "05", "0024").end("01", "09", "2024"), START_MONTH_INVALID);
        assertQueueHoldsNothing();
    }

    /** Start months of 12, 01 and 1 pass. */
    @TestTemplate
    void startMonthsUpToTwelvePass(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, from("12", "15", "2024"));
        assertForm(screen, from("12", "15", "2024"), CONFIRM_CUSTOM);
        enter(screen, BLANK.start("01", "", ""));
        assertForm(screen, from("01", "15", "2024"), CONFIRM_CUSTOM);
        enter(screen, BLANK.start("1", "", ""));
        assertForm(screen, from("01", "15", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /** A start day of 32: 'Start Date - Not a valid Day...', the 32 kept, nothing written. */
    @TestTemplate
    void aStartDayOfThirtyTwoIsRefused(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("01", "32", "2024").end("01", "31", "2024");

        enter(screen, typed);

        assertForm(screen, typed, START_DAY_INVALID);
        assertQueueHoldsNothing();
    }

    /** Start days of 45 and 99 are refused; 31 and 1 pass in January. */
    @TestTemplate
    void startDaysAboveThirtyOneAreRefused(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, from("01", "45", "2024"));
        assertForm(screen, from("01", "45", "2024"), START_DAY_INVALID);
        enter(screen, BLANK.start("", "99", ""));
        assertForm(screen, from("01", "99", "2024"), START_DAY_INVALID);
        enter(screen, BLANK.start("", "31", ""));
        assertForm(screen, from("01", "31", "2024"), CONFIRM_CUSTOM);
        enter(screen, BLANK.start("", "1 ", ""));
        assertForm(screen, from("01", "01", "2024"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * A day of 31 passes the test of the day whatever the month and fails as a date: 02/31/2024
     * gets 'Start Date - Not a valid date...', not the message about the day.
     */
    @TestTemplate
    void thirtyOneInFebruaryFailsAsADateNotAsADay(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, from("02", "31", "2024"));

        assertForm(screen, from("02", "31", "2024"), START_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * A start month of 00 is not above 12: it is refused as a date, 'Start Date - Not a valid
     * date...', never as a month; typed as a single 0 it is shown as 00.
     */
    @TestTemplate
    void aStartMonthOfZeroIsRefusedAsADate(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("00", "15", "2024").end("01", "31", "2024"));
        assertForm(screen, BLANK.custom("X").start("00", "15", "2024").end("01", "31", "2024"), START_DATE_INVALID);

        enter(screen, BLANK.start("0", "", ""));
        assertForm(screen, BLANK.custom("X").start("00", "15", "2024").end("01", "31", "2024"), START_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /** A start day of 00 is refused as a date as well, with the same message. */
    @TestTemplate
    void aStartDayOfZeroIsRefusedAsADate(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("01", "00", "2024").end("01", "31", "2024");

        enter(screen, typed);

        assertForm(screen, typed, START_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /** An end month or an end day of 00: 'End Date - Not a valid date...'. */
    @TestTemplate
    void anEndMonthOrDayOfZeroIsRefusedAsADate(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, until("00", "15", "2024"));
        assertForm(screen, until("00", "15", "2024"), END_DATE_INVALID);

        enter(screen, BLANK.end("01", "00", ""));
        assertForm(screen, until("01", "00", "2024"), END_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * A start date that is no day of the calendar: 02/30/2024 with a Y gets 'Start Date - Not a
     * valid date...', the six fields and the Y kept, nothing written.
     */
    @TestTemplate
    void aStartDateThatIsNoDayOfTheCalendarIsRefused(ScreenTestContext screen) {
        openForm(screen);
        Form typed = BLANK.custom("X").start("02", "30", "2024").end("03", "31", "2024").confirm("Y");

        enter(screen, typed);

        assertForm(screen, typed, START_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /** The 31st of April, June, September and November are refused as start dates. */
    @TestTemplate
    void theThirtyFirstOfAMonthOfThirtyDaysIsRefused(ScreenTestContext screen) {
        openForm(screen);

        for (String month : List.of("04", "06", "09", "11")) {
            enter(screen, from(month, "31", "2024"));
            assertForm(screen, from(month, "31", "2024"), START_DATE_INVALID);
        }
        assertQueueHoldsNothing();
    }

    /** The 29th of February is refused in 2023, in 1900 and in 2100, which are no leap years. */
    @TestTemplate
    void theTwentyNinthOfFebruaryOutsideALeapYearIsRefused(ScreenTestContext screen) {
        openForm(screen);

        for (String year : List.of("2023", "1900", "2100")) {
            enter(screen, from("02", "29", year));
            assertForm(screen, from("02", "29", year), START_DATE_INVALID);
        }
        assertQueueHoldsNothing();
    }

    /** An end month of 13: 'End Date - Not a valid Month...', the 13 kept, nothing written. */
    @TestTemplate
    void anEndMonthOfThirteenIsRefused(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, until("13", "31", "2024"));
        assertForm(screen, until("13", "31", "2024"), END_MONTH_INVALID);

        enter(screen, BLANK.end("99", "", ""));
        assertForm(screen, until("99", "31", "2024"), END_MONTH_INVALID);
        assertQueueHoldsNothing();
    }

    /** An end day of 32: 'End Date - Not a valid Day...', the 32 kept, nothing written. */
    @TestTemplate
    void anEndDayOfThirtyTwoIsRefused(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, until("01", "32", "2024"));
        assertForm(screen, until("01", "32", "2024"), END_DAY_INVALID);

        enter(screen, BLANK.end("", "99", ""));
        assertForm(screen, until("01", "99", "2024"), END_DAY_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * A date before 15 October 1582 is accepted and goes into the deck as typed: a custom
     * report from 01/05/24 to 02/09/24, confirmed, is submitted for 0024-01-05 to 0024-02-09.
     */
    @TestTemplate
    void aRangeInTheYearTwentyFourIsSubmitted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("01", "05", "24").end("02", "09", "24").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0024-01-05", "0024-02-09"));
    }

    /**
     * Start dates on either side of 15 October 1582 are accepted: the day before it, a day in
     * 1500, in 999 and in the year 1, and that day itself.
     */
    @TestTemplate
    void startDatesBeforeAndOnTheFifteenthOfOctober1582AreAccepted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, from("10", "14", "1582"));
        assertForm(screen, from("10", "14", "1582"), CONFIRM_CUSTOM);
        enter(screen, from("06", "15", "1500"));
        assertForm(screen, from("06", "15", "1500"), CONFIRM_CUSTOM);
        enter(screen, from("01", "01", "0999"));
        assertForm(screen, from("01", "01", "0999"), CONFIRM_CUSTOM);
        enter(screen, from("01", "01", "0001"));
        assertForm(screen, from("01", "01", "0001"), CONFIRM_CUSTOM);
        enter(screen, from("10", "15", "1582"));
        assertForm(screen, from("10", "15", "1582"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /** An end date before 15 October 1582 is accepted in the same way. */
    @TestTemplate
    void anEndDateBeforeTheFifteenthOfOctober1582IsAccepted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, until("10", "14", "1582"));
        assertForm(screen, until("10", "14", "1582"), CONFIRM_CUSTOM);
        enter(screen, until("01", "01", "0001"));
        assertForm(screen, until("01", "01", "0001"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * The year 0000 is a year before 15 October 1582 like any other: a custom report from
     * 01/01/0000 to 12/31/0000, confirmed, is submitted, and the deck carries 0000-01-01 and
     * 0000-12-31.
     */
    @TestTemplate
    void aRangeInTheYearZeroIsSubmitted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("01", "01", "0000").end("12", "31", "0000").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0000-01-01", "0000-12-31"));
    }

    /**
     * A day of the year 0000 is accepted as start date and as end date: the middle of January,
     * the leap day, and the last day of the year with the year typed as a single 0, which
     * comes back as 0000. Each gets the prompt, and nothing is written.
     */
    @TestTemplate
    void aDayOfTheYearZeroIsAcceptedAsStartAndAsEnd(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, from("01", "15", "0000"));
        assertForm(screen, from("01", "15", "0000"), CONFIRM_CUSTOM);
        enter(screen, from("02", "29", "0000"));
        assertForm(screen, from("02", "29", "0000"), CONFIRM_CUSTOM);
        enterAnew(screen, from("12", "31", "0"));
        assertForm(screen, from("12", "31", "0000"), CONFIRM_CUSTOM);

        enterAnew(screen, until("01", "15", "0000"));
        assertForm(screen, until("01", "15", "0000"), CONFIRM_CUSTOM);
        enter(screen, until("02", "29", "0000"));
        assertForm(screen, until("02", "29", "0000"), CONFIRM_CUSTOM);
        enterAnew(screen, until("12", "31", "0"));
        assertForm(screen, until("12", "31", "0000"), CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * A date before 15 October 1582 is let through only when it is a day of the calendar. The
     * leap day of the year 24 gets the prompt. A day no month has is refused in such a year
     * too, with a Y in the confirmation: 02/30 and 04/31 of the year 24, 02/29 of the years 23,
     * 1400, 1500 and 1582, 02/30 of the years 1 and 1582 get 'Start Date - Not a valid
     * date...' as start date and 'End Date - Not a valid date...' as end date, the fields
     * kept, and nothing is written.
     */
    @TestTemplate
    void aDayNoMonthHasIsRefusedBeforeTheFifteenthOfOctober1582Too(ScreenTestContext screen) {
        String[][] noDays = {
            {"02", "30", "0024"}, {"04", "31", "0024"}, {"02", "29", "0023"}, {"02", "29", "1400"}, {"02", "29", "1500"},
            {"02", "29", "1582"}, {"02", "30", "1582"}, {"02", "30", "0001"},
        };
        openForm(screen);

        enter(screen, from("02", "29", "0024"));
        assertForm(screen, from("02", "29", "0024"), CONFIRM_CUSTOM);
        enter(screen, until("02", "29", "0024").start("02", "29", "0024"));
        assertForm(screen, until("02", "29", "0024").start("02", "29", "0024"), CONFIRM_CUSTOM);

        for (String[] noDay : noDays) {
            Form typed = from(noDay[0], noDay[1], noDay[2]).confirm("Y");
            enter(screen, typed);
            assertForm(screen, typed, START_DATE_INVALID);
        }
        for (String[] noDay : noDays) {
            Form typed = until(noDay[0], noDay[1], noDay[2]).confirm("Y");
            enter(screen, typed);
            assertForm(screen, typed, END_DATE_INVALID);
        }
        assertQueueHoldsNothing();
    }

    /**
     * A month or a day of 00 is refused as a date in a year before 15 October 1582 as in any
     * later year: 00/15 and 01/00 of the year 24, 00/15 and 00/00 of the year 1 and 00/14 of
     * 1582, with a Y in the confirmation, get 'Start Date - Not a valid date...' as start date
     * and 'End Date - Not a valid date...' as end date, and nothing is written.
     */
    @TestTemplate
    void aMonthOrDayOfZeroIsRefusedBeforeTheFifteenthOfOctober1582Too(ScreenTestContext screen) {
        String[][] noDays = {
            {"00", "15", "0024"}, {"01", "00", "0024"}, {"00", "15", "0001"}, {"00", "00", "0001"}, {"00", "14", "1582"},
        };
        openForm(screen);

        for (String[] noDay : noDays) {
            Form typed = from(noDay[0], noDay[1], noDay[2]).confirm("Y");
            enter(screen, typed);
            assertForm(screen, typed, START_DATE_INVALID);
        }
        for (String[] noDay : noDays) {
            Form typed = until(noDay[0], noDay[1], noDay[2]).confirm("Y");
            enter(screen, typed);
            assertForm(screen, typed, END_DATE_INVALID);
        }
        assertQueueHoldsNothing();
    }

    /**
     * With the year 0000 the date routine answers for the year alone: the date is before 15
     * October 1582 whatever its month and day, and is let through. 00/15, 01/00, 00/00, 02/30
     * and 04/31 of the year 0000 get the prompt as start date and as end date, where each of
     * them is refused in the year 1. The program's own checks come first as in any year: a
     * month of 13 and a day of 32 are refused. A request from 02/30/0000 to 00/00/0000,
     * confirmed, is submitted, and the deck carries both dates as typed.
     */
    @TestTemplate
    void theYearZeroIsLetThroughWhateverItsMonthAndDay(ScreenTestContext screen) {
        String[][] noDays = {{"00", "15"}, {"01", "00"}, {"00", "00"}, {"02", "30"}, {"04", "31"}};
        openForm(screen);

        for (String[] noDay : noDays) {
            enter(screen, from(noDay[0], noDay[1], "0000"));
            assertForm(screen, from(noDay[0], noDay[1], "0000"), CONFIRM_CUSTOM);
        }
        enter(screen, from("13", "01", "0000"));
        assertForm(screen, from("13", "01", "0000"), START_MONTH_INVALID);
        enter(screen, from("01", "32", "0000"));
        assertForm(screen, from("01", "32", "0000"), START_DAY_INVALID);

        for (String[] noDay : noDays) {
            enter(screen, until(noDay[0], noDay[1], "0000"));
            assertForm(screen, until(noDay[0], noDay[1], "0000"), CONFIRM_CUSTOM);
        }
        enter(screen, until("13", "01", "0000"));
        assertForm(screen, until("13", "01", "0000"), END_MONTH_INVALID);
        enter(screen, until("01", "32", "0000"));
        assertForm(screen, until("01", "32", "0000"), END_DAY_INVALID);
        assertQueueHoldsNothing();

        enter(screen, BLANK.custom("X").start("02", "30", "0000").end("00", "00", "0000").confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("0000-02-30", "0000-00-00"));
    }

    /**
     * An end date that is no day of the calendar, the start date being one: 02/30/2024 with a Y
     * gets 'End Date - Not a valid date...', the fields kept, nothing written.
     */
    @TestTemplate
    void anEndDateThatIsNoDayOfTheCalendarIsRefused(ScreenTestContext screen) {
        openForm(screen);
        Form typed = until("02", "30", "2024").confirm("Y");

        enter(screen, typed);

        assertForm(screen, typed, END_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /** The 31st of April and the 29th of February 2023 are refused as end dates. */
    @TestTemplate
    void endDatesNoCalendarHasAreRefused(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, until("04", "31", "2024"));
        assertForm(screen, until("04", "31", "2024"), END_DATE_INVALID);
        enter(screen, until("02", "29", "2023"));
        assertForm(screen, until("02", "29", "2023"), END_DATE_INVALID);
        enter(screen, until("02", "29", "1900"));
        assertForm(screen, until("02", "29", "1900"), END_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * The order of the checks: the start month before the start day; the start day before the
     * end month; the end month and the end day before the start date as a whole; the start date
     * as a whole before the end date. The first that fails answers alone.
     */
    @TestTemplate
    void theFirstFailingCheckAnswers(ScreenTestContext screen) {
        openForm(screen);

        Form allWrong = BLANK.custom("X").start("13", "32", "2024").end("13", "32", "2024");
        enter(screen, allWrong);
        assertForm(screen, allWrong, START_MONTH_INVALID);

        Form dayAndEndMonth = BLANK.custom("X").start("01", "32", "2024").end("13", "01", "2024");
        enter(screen, dayAndEndMonth);
        assertForm(screen, dayAndEndMonth, START_DAY_INVALID);

        Form noSuchStartAndEndMonth = BLANK.custom("X").start("02", "30", "2024").end("13", "01", "2024");
        enter(screen, noSuchStartAndEndMonth);
        assertForm(screen, noSuchStartAndEndMonth, END_MONTH_INVALID);

        Form noSuchStartAndEndDay = BLANK.custom("X").start("02", "30", "2024").end("01", "32", "2024");
        enter(screen, noSuchStartAndEndDay);
        assertForm(screen, noSuchStartAndEndDay, END_DAY_INVALID);

        Form neitherIsADay = BLANK.custom("X").start("02", "30", "2024").end("02", "30", "2024");
        enter(screen, neitherIsADay);
        assertForm(screen, neitherIsADay, START_DATE_INVALID);
        assertQueueHoldsNothing();
    }

    /**
     * The leap day is a day of the calendar: a custom report from 02/29/2024 to 02/29/2024,
     * confirmed, is submitted for that one day.
     */
    @TestTemplate
    void theLeapDayIsAcceptedAsStartAndEnd(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("02", "29", "2024").end("02", "29", "2024").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-02-29", "2024-02-29"));
    }

    /**
     * Days at the edges of the calendar are accepted as start dates: 02/29/2000, 02/28/2023,
     * 04/30/2024, 01/31/2024 and 12/31/9999.
     */
    @TestTemplate
    void daysAtTheEdgesOfTheCalendarAreAccepted(ScreenTestContext screen) {
        openForm(screen);

        for (String[] date : List.of(new String[] {"02", "29", "2000"}, new String[] {"02", "28", "2023"},
                new String[] {"04", "30", "2024"}, new String[] {"01", "31", "2024"},
                new String[] {"12", "31", "9999"})) {
            enter(screen, from(date[0], date[1], date[2]));
            assertForm(screen, from(date[0], date[1], date[2]), CONFIRM_CUSTOM);
        }
        assertQueueHoldsNothing();
    }

    /**
     * No rule ties the two dates together: an end before the start is submitted, and the deck
     * carries the start date first, 2024-12-31 to 2024-01-01.
     */
    @TestTemplate
    void anEndBeforeTheStartIsSubmitted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("12", "31", "2024").end("01", "01", "2024").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-12-31", "2024-01-01"));
    }

    /** No rule ties the dates to today: a range that lies after the day of the clock is submitted. */
    @TestTemplate
    void aRangeAfterTodayIsSubmitted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("01", "01", "2030").end("12", "31", "2035").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2030-01-01", "2035-12-31"));
    }

    /** A range from 1990 to the last day of the year 9999 is submitted. */
    @TestTemplate
    void aRangeUntilTheLastDayOfTheYear9999IsSubmitted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("01", "01", "1990").end("12", "31", "9999").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("1990-01-01", "9999-12-31"));
    }
}
