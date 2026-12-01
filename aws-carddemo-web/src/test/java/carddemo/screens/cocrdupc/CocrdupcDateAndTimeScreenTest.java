package carddemo.screens.cocrdupc;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and the time in the header (COCRDUPC 3100-SCREEN-INIT 1062-1074), taken anew at
 * every send, at a moment that fills every position of both: the last day of a year, half a
 * minute before midnight.
 */
@ClockAt("2024-12-31T23:59:30Z")
@ScreenTest(config = HarnessConfig.class)
class CocrdupcDateAndTimeScreenTest extends CocrdupcConversation {

    /**
     * Every send shows the date as month, day and two-digit year, '12/31/24', and the time as
     * hours, minutes and seconds, '23:59:30': the prompt, a refusal, the card shown, the
     * validated change and the save.
     */
    @TestTemplate
    void everySendShowsTheDateAndTheTimeOfTheSend(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().at("12/31/24", "23:59:30").on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).at("12/31/24", "23:59:30").on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).at("12/31/24", "23:59:30").on(screen);

        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").at("12/31/24", "23:59:30").on(screen);

        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").at("12/31/24", "23:59:30").on(screen);
    }
}
