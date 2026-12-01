package carddemo.screens.cousr01c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time of day in the header of the form (COUSR01C POPULATE-HEADER-INFO): the
 * current date as MM/DD/YY and the current time as HH:MM:SS on the 24-hour clock, taken anew
 * for every send.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cDateAndTimeScreenTest extends Cousr01cConversation {

    /**
     * At 08:30:00 on 15 January 2024 the form shows 01/15/24 and 08:30:00, on arrival, under a
     * refusal and under the success message.
     */
    @TestTemplate
    void theHeaderShowsTheDateAndTheTimeOfEverySend(ScreenTestContext screen) {
        openForm(screen);
        assertFormAt(screen, "01/15/24", "08:30:00", BLANK, NO_MESSAGE);

        screen.pressEnter();
        assertFormAt(screen, "01/15/24", "08:30:00", BLANK, FIRST_NAME_EMPTY);

        typeCompleteForm(screen);
        screen.pressEnter();
        assertFormAt(screen, "01/15/24", "08:30:00", BLANK, NEWUSR01_ADDED);
    }

    /**
     * Half a minute before the end of the year the form shows 12/31/24 and 23:59:30: the month
     * and the day with two digits, the year without its century, the hour on the 24-hour
     * clock. The same on arrival, under a refusal, after F4 and under the success message.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastMinuteOfTheYearIsShownAsItsDateAndTime(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "02");
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, NO_MESSAGE);

        screen.pressEnter();
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, FIRST_NAME_EMPTY);

        screen.pressFunctionKey("F4");
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, NO_MESSAGE);

        typeCompleteForm(screen);
        screen.pressEnter();
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, NEWUSR01_ADDED);
    }

    /**
     * At midnight on 7 March 2025 the form shows 03/07/25 and 00:00:00: leading zeros in the
     * month, the day and every part of the time.
     */
    @ClockAt("2025-03-07T00:00:00Z")
    @TestTemplate
    void midnightIsShownWithLeadingZeros(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "02");
        assertFormAt(screen, "03/07/25", "00:00:00", BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F5");
        assertFormAt(screen, "03/07/25", "00:00:00", BLANK, INVALID_KEY);
    }

    /**
     * In the afternoon the hour is not counted from one again: at 13:05:09 on 1 June 2024 the
     * form shows 06/01/24 and 13:05:09, on arrival and under 'User ID already exist...'.
     */
    @ClockAt("2024-06-01T13:05:09Z")
    @TestTemplate
    void anAfternoonHourIsShownOnTheTwentyFourHourClock(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "02");
        assertFormAt(screen, "06/01/24", "13:05:09", BLANK, NO_MESSAGE);

        type(screen, "JOHN", "SMITH", "USER0001", "SECRET01", "U");
        screen.pressEnter();
        assertFormAt(screen, "06/01/24", "13:05:09", new Shown("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
    }
}
