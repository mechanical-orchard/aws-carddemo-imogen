package carddemo.screens.cocrdslc;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and time in the header of Credit Card View (COCRDSLC 1100-SCREEN-INIT): the current
 * date as MM/DD/YY with a two-digit year and the current time as HH:MM:SS, read at the moment
 * of every send.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcDateAndTimeScreenTest extends CocrdslcConversation {

    /**
     * In the last second of 1999 the header shows '12/31/99' and '23:59:59', on the first
     * display, with a card shown and with a refusal.
     */
    @ClockAt("1999-12-31T23:59:59Z")
    @TestTemplate
    void theLastSecondOfTheCenturyIsShownWithATwoDigitYear(ScreenTestContext screen) {
        openCardView(screen);
        prompt().at("12/31/99", "23:59:59").on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).at("12/31/99", "23:59:59").on(screen);

        lookUp(screen, "ABC", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).at("12/31/99", "23:59:59").on(screen);
    }

    /**
     * At midnight of 1 January 2000 the header shows '01/01/00' and '00:00:00', also when the
     * screen was entered from the card list.
     */
    @ClockAt("2000-01-01T00:00:00Z")
    @TestTemplate
    void midnightOfTheYear2000IsShownAsZeros(ScreenTestContext screen) {
        openCardView(screen);
        prompt().at("01/01/00", "00:00:00").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().at("01/01/00", "00:00:00").on(screen);
    }

    /**
     * On a leap day in the afternoon the header shows '02/29/24' and '13:05:09': months, days,
     * hours, minutes and seconds each with two digits.
     */
    @ClockAt("2024-02-29T13:05:09Z")
    @TestTemplate
    void aLeapDayInTheAfternoonIsShownWithTwoDigitsEach(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, CARD_B);

        showing(CARD_B).at("02/29/24", "13:05:09").on(screen);
    }
}
