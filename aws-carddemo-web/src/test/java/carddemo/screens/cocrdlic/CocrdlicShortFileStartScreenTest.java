package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The credit card list started with no communication area on a card file of three cards, one
 * page that is also the last: what the first key shows, and what F8 and F7 then say.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicShortFileStartScreenTest extends CocrdlicConversation {

    private static final List<Card> THREE_CARDS = List.of(
            card("4000000000000001", "00000000001"),
            card("4000000000000002", "00000000002").withStatus("N"),
            card("4000000000000003", "00000000003"));

    @Override
    protected void seed(ScreenData data) {
        users(data);
        cardsOnFile(data, THREE_CARDS);
    }

    /**
     * Started with Enter: the three cards in rows 1 to 3, rows 4 to 7 empty and closed, 'NO
     * MORE RECORDS TO SHOW' with the information line.
     */
    @StartAt("CCLI")
    @TestTemplate
    void startedOnAShortFileTheListSaysThereAreNoMoreRecords(ScreenTestContext screen) {
        page("1").rows(THREE_CARDS).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * Started with F8: the same page, 'NO MORE RECORDS TO SHOW' with the information line, and
     * the last page counts as announced: the next F8 says 'NO MORE PAGES TO DISPLAY' without
     * the information line.
     */
    @StartAt(value = "CCLI", key = "F8")
    @TestTemplate
    void startedWithF8OnAShortFileTheNextF8SaysThereAreNoMorePages(ScreenTestContext screen) {
        page("1").rows(THREE_CARDS).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");

        page("1").rows(THREE_CARDS).message(NO_MORE_PAGES).noInfoLine().on(screen);
    }

    /**
     * Started with Enter, the first F8 only announces the last page: 'NO MORE RECORDS TO SHOW'
     * again; the second says 'NO MORE PAGES TO DISPLAY'.
     */
    @StartAt("CCLI")
    @TestTemplate
    void startedWithEnterOnAShortFileTheSecondF8SaysThereAreNoMorePages(ScreenTestContext screen) {
        screen.pressFunctionKey("F8");
        page("1").rows(THREE_CARDS).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(THREE_CARDS).message(NO_MORE_PAGES).noInfoLine().on(screen);
    }

    /**
     * Started with F7: 'NO PREVIOUS PAGES TO DISPLAY' replaces the end-of-file message of the
     * read, and there is no information line.
     */
    @StartAt(value = "CCLI", key = "F7")
    @TestTemplate
    void startedWithF7OnAShortFileTheMessageIsTheNoPreviousPageOne(ScreenTestContext screen) {
        page("1").rows(THREE_CARDS).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }
}
