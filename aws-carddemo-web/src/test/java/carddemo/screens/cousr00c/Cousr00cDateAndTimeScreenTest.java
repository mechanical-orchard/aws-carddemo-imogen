package carddemo.screens.cousr00c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time of day in the header of the list (COUSR00C POPULATE-HEADER-INFO with
 * CSDAT01Y): CURDATE as MM/DD/YY and CURTIME as HH:MM:SS on the 24-hour clock, two digits each
 * with leading zeros, taken anew at every send.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cDateAndTimeScreenTest extends Cousr00cConversation {

    /**
     * The last minute of a year: 12/31/24 and 23:59:30, on arrival and again on the answer to
     * the next key.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastMinuteOfAYear(ScreenTestContext screen) {
        openList(screen);
        assertListAt(screen, "12/31/24", "23:59:30", page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertListAt(screen, "12/31/24", "23:59:30", page("00000001", SAMPLE_USERS), ALREADY_AT_TOP);
    }

    /**
     * A month, a day, an hour, a minute and a second of one digit are shown with two: 03/05/25
     * and 09:07:02, month before day, the year as its last two digits.
     */
    @ClockAt("2025-03-05T09:07:02Z")
    @TestTemplate
    void singleDigitsAreShownWithALeadingZero(ScreenTestContext screen) {
        openList(screen);
        assertListAt(screen, "03/05/25", "09:07:02", page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F5");
        assertListAt(screen, "03/05/25", "09:07:02", page("00000001", SAMPLE_USERS), INVALID_KEY);
    }

    /** The first seconds of the year 2000: 01/01/00 and 00:00:05, midnight as hour 00. */
    @ClockAt("2000-01-01T00:00:05Z")
    @TestTemplate
    void theFirstSecondsOfTheYear2000(ScreenTestContext screen) {
        openList(screen);
        assertListAt(screen, "01/01/00", "00:00:05", page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "USER0004");
        assertListAt(screen, "01/01/00", "00:00:05", page("00000001", users(4, 5)), REACHED_BOTTOM);
    }

    /** An afternoon hour is shown on the 24-hour clock: 12/25/24 and 18:45:10, not 06:45:10 and no AM or PM. */
    @ClockAt("2024-12-25T18:45:10Z")
    @TestTemplate
    void anAfternoonHourIsShownOnThe24HourClock(ScreenTestContext screen) {
        openList(screen);
        assertListAt(screen, "12/25/24", "18:45:10", page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertListAt(screen, "12/25/24", "18:45:10", page("00000001", SAMPLE_USERS), ALREADY_AT_BOTTOM);
    }
}
