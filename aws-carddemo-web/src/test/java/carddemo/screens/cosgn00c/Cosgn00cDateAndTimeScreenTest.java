package carddemo.screens.cosgn00c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time of day in the header of the sign-on screen at other moments than the
 * usual one (COSGN00C POPULATE-HEADER-INFO with CSDAT01Y): the date as MM/DD/YY, month and day
 * with a leading zero and the year without its century; the time as HH:MM:SS on the 24-hour
 * clock with leading zeros. Both are taken anew on every send of the screen.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cDateAndTimeScreenTest extends Cosgn00cConversation {

    /**
     * On the last evening of 2024 the header shows 12/31/24 and 23:59:30: two-digit month and
     * day, the year's last two digits, the hour on the 24-hour clock. The screen sent again
     * after a wrong password shows the same date and time.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void onTheLastEveningOfTheYearTheHeaderShowsDecemberThirtyFirstAndTheHourOfTwentyThree(
            ScreenTestContext screen) {
        assertSignOnScreenAt(screen, "12/31/24", "23:59:30", "", "");

        signOn(screen, "USER0001", "WRONGPWD");

        assertSignOnScreenAt(screen, "12/31/24", "23:59:30", "USER0001", WRONG_PASSWORD);
    }

    /**
     * On 5 March 2025 at 09:07:02 the header shows 03/05/25 and 09:07:02: the month comes first
     * and every part keeps its leading zero. The same after an invalid key.
     */
    @ClockAt("2025-03-05T09:07:02Z")
    @TestTemplate
    void aSingleDigitMonthDayHourMinuteAndSecondEachKeepTheirLeadingZero(ScreenTestContext screen) {
        assertSignOnScreenAt(screen, "03/05/25", "09:07:02", "", "");

        screen.pressFunctionKey("F5");

        assertSignOnScreenAt(screen, "03/05/25", "09:07:02", "", INVALID_KEY);
    }

    /**
     * Five seconds into the year 2000 the header shows 01/01/00 and 00:00:05: the year is its
     * last two digits and midnight is hour 00. The same when the user id is asked for.
     */
    @ClockAt("2000-01-01T00:00:05Z")
    @TestTemplate
    void justAfterMidnightOfTheYearTwoThousandTheHeaderShowsYearZeroZeroAndHourZeroZero(ScreenTestContext screen) {
        assertSignOnScreenAt(screen, "01/01/00", "00:00:05", "", "");

        screen.pressEnter();

        assertSignOnScreenAt(screen, "01/01/00", "00:00:05", "", ENTER_USER_ID);
    }

    /**
     * At a quarter to seven in the evening the time is 18:45:10, not 06:45:10: there is no AM
     * or PM. The date of that day is 12/25/24, also after an unknown user.
     */
    @ClockAt("2024-12-25T18:45:10Z")
    @TestTemplate
    void anEveningHourIsShownOnTheTwentyFourHourClock(ScreenTestContext screen) {
        assertSignOnScreenAt(screen, "12/25/24", "18:45:10", "", "");

        signOn(screen, "NOSUCHID", "PASSWORD");

        assertSignOnScreenAt(screen, "12/25/24", "18:45:10", "NOSUCHID", USER_NOT_FOUND);
    }
}
