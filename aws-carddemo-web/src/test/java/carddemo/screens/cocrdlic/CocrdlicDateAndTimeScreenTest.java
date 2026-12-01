package carddemo.screens.cocrdlic;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and time in the header of the credit card list, taken anew on every send
 * (COCRDLIC 1100-SCREEN-INIT 652-664): the date as MM/DD/YY, the time as HH:MM:SS on a
 * 24-hour clock.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicDateAndTimeScreenTest extends CocrdlicConversation {

    /**
     * Half a minute before the year ends the header shows 12/31/24 and 23:59:30, on the first
     * page and on the page F8 turns to.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theLastMinuteOfAYear(ScreenTestContext screen) {
        openTheList(screen);
        firstPage().at("12/31/24", "23:59:30").on(screen);

        screen.pressFunctionKey("F8");

        page("2").rows(cards(8, 14)).at("12/31/24", "23:59:30").on(screen);
    }

    /**
     * On a leap day just after midnight the header shows 02/29/24 and 00:00:05: month, day and
     * every part of the time with two digits.
     */
    @ClockAt("2024-02-29T00:00:05Z")
    @TestTemplate
    void aLeapDayJustAfterMidnight(ScreenTestContext screen) {
        openTheList(screen);

        firstPage().at("02/29/24", "00:00:05").on(screen);
    }

    /**
     * In the afternoon of a day in another century's first year the hour is not turned into a
     * 12-hour one and the year shows its last two digits: 07/04/00 and 15:07:09. The list
     * started with nothing carried over shows the same header.
     */
    @ClockAt("2000-07-04T15:07:09Z")
    @StartAt("CCLI")
    @TestTemplate
    void anAfternoonInTheYear2000(ScreenTestContext screen) {
        firstPage().at("07/04/00", "15:07:09").on(screen);

        screen.fillIn("ACCTSID", "1");
        screen.pressEnter();

        firstPage().at("07/04/00", "15:07:09").account("1").filterInError()
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }
}
