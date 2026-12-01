package carddemo.screens.corpt00c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the report form takes from the clock (CORPT00C POPULATE-HEADER-INFO and the monthly and
 * yearly arms of PROCESS-ENTER-KEY): the date and time of day in the header of every send, and
 * the dates of a monthly and a yearly report. The last day of the month is computed: the first
 * day of the following month, less one day.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cDateAndTimeScreenTest extends Corpt00cConversation {

    /** Signs USER0001 on and takes option 9, at a moment whose date and time the form's header must show. */
    private static void openFormAt(ScreenTestContext screen, String date, String time) {
        signOn(screen, "USER0001");
        choose(screen, "09");
        assertFormAt(screen, date, time, BLANK, NO_MESSAGE);
    }

    /**
     * In the last minute of 2024 the header shows 12/31/24 and 23:59:30, and the monthly report
     * runs from 2024-12-01 to 2024-12-31: the month after December is January of the next year,
     * and the day before that is still in 2024.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void inDecemberTheMonthlyReportEndsOnTheThirtyFirst(ScreenTestContext screen) {
        openFormAt(screen, "12/31/24", "23:59:30");

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2024-12-01", "2024-12-31"));
    }

    /** In the last minute of 2024 the yearly report is still that of 2024: 2024-01-01 to 2024-12-31. */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void inTheLastMinuteOfTheYearTheYearlyReportIsThatOfTheYear(ScreenTestContext screen) {
        openFormAt(screen, "12/31/24", "23:59:30");

        enter(screen, BLANK.yearly("X").confirm("Y"));

        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-12-31"));
    }

    /** In a month of thirty days the monthly report ends on the 30th: 2024-04-01 to 2024-04-30. */
    @ClockAt("2024-04-10T12:00:00Z")
    @TestTemplate
    void inAprilTheMonthlyReportEndsOnTheThirtieth(ScreenTestContext screen) {
        openFormAt(screen, "04/10/24", "12:00:00");

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertFormAt(screen, "04/10/24", "12:00:00", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2024-04-01", "2024-04-30"));
    }

    /** In February of a leap year the monthly report ends on the 29th: 2024-02-01 to 2024-02-29. */
    @ClockAt("2024-02-10T09:05:07Z")
    @TestTemplate
    void inFebruaryOfALeapYearTheMonthlyReportEndsOnTheTwentyNinth(ScreenTestContext screen) {
        openFormAt(screen, "02/10/24", "09:05:07");

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertFormAt(screen, "02/10/24", "09:05:07", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2024-02-01", "2024-02-29"));
    }

    /**
     * In February 2023, at midnight, the header shows 02/10/23 and 00:00:00, the monthly report
     * ends on the 28th and the yearly report is that of 2023.
     */
    @ClockAt("2023-02-10T00:00:00Z")
    @TestTemplate
    void inFebruaryOfAnotherYearTheMonthlyReportEndsOnTheTwentyEighth(ScreenTestContext screen) {
        openFormAt(screen, "02/10/23", "00:00:00");

        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertFormAt(screen, "02/10/23", "00:00:00", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2023-02-01", "2023-02-28"));

        enter(screen, BLANK.yearly("X").confirm("Y"));
        assertFormAt(screen, "02/10/23", "00:00:00", BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(deck("2023-02-01", "2023-02-28"), deck("2023-01-01", "2023-12-31"));
    }

    /** On the first day of a month the monthly report is that of the month: 2024-01-01 to 2024-01-31. */
    @ClockAt("2024-01-01T00:00:01Z")
    @TestTemplate
    void onTheFirstDayOfTheMonthTheMonthlyReportIsThatOfTheMonth(ScreenTestContext screen) {
        openFormAt(screen, "01/01/24", "00:00:01");

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertFormAt(screen, "01/01/24", "00:00:01", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-01-31"));
    }

    /** On the last day of a month the monthly report is the same one: 2024-01-01 to 2024-01-31. */
    @ClockAt("2024-01-31T23:59:59Z")
    @TestTemplate
    void onTheLastDayOfTheMonthTheMonthlyReportIsThatOfTheMonth(ScreenTestContext screen) {
        openFormAt(screen, "01/31/24", "23:59:59");

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertFormAt(screen, "01/31/24", "23:59:59", BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-01-31"));
    }

    /**
     * The dates of a custom report are the typed ones whatever the clock says, and the header of
     * each answer still shows the clock.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void aCustomReportTakesNothingFromTheClock(ScreenTestContext screen) {
        openFormAt(screen, "12/31/24", "23:59:30");

        enter(screen, CUSTOM_JANUARY.confirm("Y"));

        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-01-31"));
    }
}
