package carddemo.screens.cotrn01c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The header of the transaction view (COTRN01C POPULATE-HEADER-INFO): the two titles, the
 * transaction and the program, and the current date as MM/DD/YY and time as HH:MM:SS, built
 * anew for every send.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cDateAndTimeScreenTest extends Cotrn01cConversation {

    /**
     * At the usual moment the header shows 'CT01', 'COTRN01C', the two titles, '01/15/24' and
     * '08:30:00' on every send: the empty view, a transaction shown, each refusal, after F4
     * and after Clear, where the terminal sent the header back with nothing in it.
     */
    @TestTemplate
    void theHeaderIsBuiltAnewOnEverySend(ScreenTestContext screen) {
        openView(screen);
        assertViewAt(screen, "01/15/24", "08:30:00", "", "");

        fetch(screen, RECORD_1.id());
        assertViewAt(screen, "01/15/24", "08:30:00", RECORD_1.id(), "");
        assertDetails(screen, RECORD_1);

        fetch(screen, NO_SUCH_ID);
        assertViewAt(screen, "01/15/24", "08:30:00", NO_SUCH_ID, NOT_FOUND);

        screen.pressFunctionKey("F9");
        assertViewAt(screen, "01/15/24", "08:30:00", NO_SUCH_ID, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertViewAt(screen, "01/15/24", "08:30:00", "", "");

        screen.pressEnter();
        assertViewAt(screen, "01/15/24", "08:30:00", "", EMPTY_ID);

        Keys.clear(screen);
        assertViewAt(screen, "01/15/24", "08:30:00", "", INVALID_KEY);
        assertNoDetails(screen);
    }

    /**
     * Half a minute before the end of 2024 the header shows '12/31/24' and '23:59:30': the
     * year with its last two digits and the hour of a 24-hour clock, on the empty view, with a
     * transaction shown and with a message.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastMinuteOfAYearIsShownWithATwoDigitYear(ScreenTestContext screen) {
        openView(screen);
        assertViewAt(screen, "12/31/24", "23:59:30", "", "");
        assertNoDetails(screen);

        fetch(screen, RECORD_2.id());
        assertViewAt(screen, "12/31/24", "23:59:30", RECORD_2.id(), "");
        assertDetails(screen, RECORD_2);

        screen.pressFunctionKey("F6");
        assertViewAt(screen, "12/31/24", "23:59:30", RECORD_2.id(), INVALID_KEY);
        assertNoDetails(screen);
    }

    /**
     * A single-digit month, day, hour, minute and second are shown with their leading zeros:
     * '03/04/26' and '05:06:07', on the empty view and with a refusal.
     */
    @ClockAt("2026-03-04T05:06:07Z")
    @TestTemplate
    void singleDigitsAreShownWithLeadingZeros(ScreenTestContext screen) {
        openView(screen);
        assertViewAt(screen, "03/04/26", "05:06:07", "", "");

        screen.pressEnter();
        assertViewAt(screen, "03/04/26", "05:06:07", "", EMPTY_ID);
        assertNoDetails(screen);

        fetch(screen, RECORD_1.id());
        assertViewAt(screen, "03/04/26", "05:06:07", RECORD_1.id(), "");
        assertDetails(screen, RECORD_1);
    }
}
