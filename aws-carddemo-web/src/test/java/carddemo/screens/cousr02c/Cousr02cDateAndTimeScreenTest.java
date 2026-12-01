package carddemo.screens.cousr02c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time in the header of the form (COUSR02C POPULATE-HEADER-INFO): the current
 * date as MM/DD/YY, two digits each and the year without its century, and the current time as
 * HH:MM:SS on the 24-hour clock, built anew at every send.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cDateAndTimeScreenTest extends Cousr02cConversation {

    /**
     * On 15 January 2024 at 08:30:00 the form shows 01/15/24 and 08:30:00 on every send: as it
     * arrives, with a user fetched, under the success message and under a refusal.
     */
    @TestTemplate
    void theHeaderShowsTheDateAndTheTimeOfEverySend(ScreenTestContext screen) {
        openForm(screen);
        assertFormAt(screen, "01/15/24", "08:30:00", BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        assertFormAt(screen, "01/15/24", "08:30:00", AJITH_KUMAR, PRESS_F5);

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertFormAt(screen, "01/15/24", "08:30:00", AJITH_KUMAR.withFirstName("ARJUN"), USER0002_UPDATED);

        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertFormAt(screen, "01/15/24", "08:30:00", AJITH_KUMAR.withFirstName("ARJUN").withId(""), USER_ID_EMPTY);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * Half a minute before the end of the year the form shows 12/31/24 and 23:59:30: the month
     * and the day with two digits, the year without its century, the hour on the 24-hour clock.
     * The same on arrival, with a user fetched, after F4 and under the success message.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastMinuteOfTheYearIsShownAsItsDateAndTime(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        assertFormAt(screen, "12/31/24", "23:59:30", AJITH_KUMAR, PRESS_F5);

        screen.pressFunctionKey("F4");
        assertFormAt(screen, "12/31/24", "23:59:30", BLANK, NO_MESSAGE);

        type(screen, "USER0002", "ARJUN", "KUMAR", "PASSWORD", "U");
        screen.pressFunctionKey("F5");
        assertFormAt(screen, "12/31/24", "23:59:30", AJITH_KUMAR.withFirstName("ARJUN"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * At midnight on 7 March 2025 the form shows 03/07/25 and 00:00:00: leading zeros in the
     * month, the day and every part of the time, on arrival and under the invalid-key message.
     */
    @ClockAt("2025-03-07T00:00:00Z")
    @TestTemplate
    void midnightIsShownWithLeadingZeros(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        assertFormAt(screen, "03/07/25", "00:00:00", BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F1");
        assertFormAt(screen, "03/07/25", "00:00:00", BLANK, INVALID_KEY);

        screen.pressFunctionKey("F5");
        assertFormAt(screen, "03/07/25", "00:00:00", BLANK, USER_ID_EMPTY);
    }

    /**
     * In the afternoon the hour is not counted from one again: at 13:05:09 on 1 June 2024 the
     * form shows 06/01/24 and 13:05:09, on arrival, under 'User ID NOT found...' and under
     * 'Please modify to update ...'.
     */
    @ClockAt("2024-06-01T13:05:09Z")
    @TestTemplate
    void anAfternoonHourIsShownOnTheTwentyFourHourClock(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        assertFormAt(screen, "06/01/24", "13:05:09", BLANK, NO_MESSAGE);

        fetch(screen, "NOUSER01");
        assertFormAt(screen, "06/01/24", "13:05:09", idOnly("NOUSER01"), NOT_FOUND);

        fetch(screen, "USER0003");
        screen.pressFunctionKey("F5");
        assertFormAt(screen, "06/01/24", "13:05:09", LAURITZ_ALME, NOTHING_MODIFIED);
    }
}
