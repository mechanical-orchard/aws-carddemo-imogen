package carddemo.screens.coadm01c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time of day in the menu's header (COADM01C POPULATE-HEADER-INFO with
 * CSDAT01Y): CURDATE as MM/DD/YY and CURTIME as HH:MM:SS on the 24-hour clock, each part with
 * two digits, taken anew for every send.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cDateAndTimeScreenTest extends Coadm01cConversation {

    /**
     * On the last evening of a year: CURDATE '12/31/24', CURTIME '23:59:30', on the menu as it
     * arrives and on the menu sent again with a message.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastEveningOfTheYearIsShownAsTwelveThirtyOne(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertMenuAt(screen, "12/31/24", "23:59:30", "", "");

        choose(screen, "07");

        assertMenuAt(screen, "12/31/24", "23:59:30", "07", INVALID_OPTION);
    }

    /**
     * A month, a day, an hour, a minute and a second below ten each keep their leading zero,
     * and the month comes before the day: CURDATE '03/05/25' (not '3/5/25', not '05/03/25',
     * not '03/05/2025'), CURTIME '09:07:02'.
     */
    @ClockAt("2025-03-05T09:07:02Z")
    @TestTemplate
    void singleDigitPartsKeepTheirLeadingZero(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertMenuAt(screen, "03/05/25", "09:07:02", "", "");

        screen.pressFunctionKey("F5");

        assertMenuAt(screen, "03/05/25", "09:07:02", "", INVALID_KEY);
    }

    /**
     * The first seconds of the year 2000: the year is its last two digits, '01/01/00', and
     * midnight is hour 00, '00:00:05'; the same on the not-installed answer.
     */
    @ClockAt("2000-01-01T00:00:05Z")
    @TestTemplate
    void theYearTwoThousandIsShownAsZeroZeroAndMidnightAsHourZero(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertMenuAt(screen, "01/01/00", "00:00:05", "", "");

        choose(screen, "05");

        assertMenuAt(screen, "01/01/00", "00:00:05", "05", NOT_INSTALLED);
    }

    /**
     * An afternoon hour is shown on the 24-hour clock with no AM or PM: CURTIME '18:45:10' (not
     * '06:45:10'), CURDATE '12/25/24'.
     */
    @ClockAt("2024-12-25T18:45:10Z")
    @TestTemplate
    void anAfternoonHourIsShownOnTheTwentyFourHourClock(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertMenuAt(screen, "12/25/24", "18:45:10", "", "");

        screen.pressEnter();

        assertMenuAt(screen, "12/25/24", "18:45:10", "", INVALID_OPTION);
    }
}
