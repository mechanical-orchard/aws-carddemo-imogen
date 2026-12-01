package carddemo.screens.cotrn02c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time of the header of Transaction Add (COTRN02C POPULATE-HEADER-INFO) are
 * those of the moment of each send, as MM/DD/YY and HH:MM:SS; the record an add writes takes
 * nothing from the clock.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cDateAndTimeScreenTest extends Cotrn02cConversation {

    /**
     * Half a minute before the end of 2024 the header shows 12/31/24 and 23:59:30, on arrival
     * and on every answer. Neither date field of the form is filled from the clock, and the
     * record added at that moment carries the two dates typed, each with sixteen spaces behind
     * it and no time of day.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theHeaderShowsTheMomentAndTheRecordTheDatesTyped(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "08");
        emptyForm().at("12/31/24", "23:59:30").on(screen);

        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().at("12/31/24", "23:59:30").on(screen);

        confirm(screen);
        addedPage(FIRST_NEW_ID).at("12/31/24", "23:59:30").on(screen);
        written().with("TORIGDT", "2024-01-15").with("TPROCDT", "2024-01-16").under(FIRST_NEW_ID);
    }

    /**
     * Seven seconds after midnight on 5 March 2025 the header shows 03/05/25 and 00:00:07:
     * month, day and year of two digits, and the hours counted from 00.
     */
    @ClockAt("2025-03-05T00:00:07Z")
    @TestTemplate
    void theHeaderCountsTheHoursFromZeroAndShowsTheYearInTwoDigits(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "08");
        emptyForm().at("03/05/25", "00:00:07").on(screen);

        screen.pressEnter();
        emptyForm().at("03/05/25", "00:00:07").message(NO_ACCOUNT_AND_NO_CARD).on(screen);
    }
}
