package carddemo.screens.coactvwc;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The header of Account View (COACTVWC 1100-SCREEN-INIT): the two titles, the transaction and
 * the program, and the current date as MM/DD/YY and time as HH:MM:SS, read anew for every
 * send.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcDateAndTimeScreenTest extends CoactvwcConversation {

    /**
     * At the usual moment the header shows '01/15/24' and '08:30:00' on every send: the first
     * display, a refusal and an account shown.
     */
    @TestTemplate
    void theHeaderShowsDateAndTimeOnEverySend(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().at("01/15/24", "08:30:00").on(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).at("01/15/24", "08:30:00").on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).at("01/15/24", "08:30:00").on(screen);
    }

    /**
     * In the last second of 1999 the header shows '12/31/99' and '23:59:59': the year with its
     * last two digits, the hour of a 24-hour clock.
     */
    @ClockAt("1999-12-31T23:59:59Z")
    @TestTemplate
    void theLastSecondOfACenturyIsShownWithATwoDigitYear(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().at("12/31/99", "23:59:59").on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).at("12/31/99", "23:59:59").on(screen);
    }

    /**
     * At midnight on the first day of 2000 the header shows '01/01/00' and '00:00:00', also
     * when the program is started with nothing carried over.
     */
    @ClockAt("2000-01-01T00:00:00Z")
    @StartAt("CAVW")
    @TestTemplate
    void midnightOnTheFirstDayOfAYearIsShownWithZeros(ScreenTestContext screen) {
        prompt().at("01/01/00", "00:00:00").on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).at("01/01/00", "00:00:00").on(screen);
    }

    /**
     * A single-digit month, day, hour, minute and second are shown with their leading zeros:
     * '03/04/26' and '05:06:07'.
     */
    @ClockAt("2026-03-04T05:06:07Z")
    @TestTemplate
    void singleDigitsAreShownWithLeadingZeros(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().at("03/04/26", "05:06:07").on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).at("03/04/26", "05:06:07").on(screen);
    }
}
