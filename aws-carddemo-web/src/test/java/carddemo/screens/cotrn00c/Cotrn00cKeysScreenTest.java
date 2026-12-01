package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the transaction list (COTRN00C MAIN-PARA, EVALUATE EIBAID): Enter lists from the
 * top, F3 leaves for the main menu, F7 and F8 turn a page or are refused over the page as it
 * is, and every other key, Clear and the PA keys included, is an invalid key.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cKeysScreenTest extends Cotrn00cConversation {

    /**
     * Enter with nothing typed and no row marked never turns a page: on the first page it
     * shows the first page again, and from the third page it leads back to page '00000001' and
     * the first ten transactions, each time with no message.
     */
    @TestTemplate
    void enterListsFromTheFirstRecordFromAnyPage(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * F3 leaves for the main menu whatever the page holds: after a refused search id still
     * shown in the search field and with a row marked 'S', F3 shows the fresh menu and opens no
     * transaction; the user is still signed on, option 6 opens the list anew, and F3 from the
     * third page leads to the menu as well.
     */
    @TestTemplate
    void f3LeavesForTheMainMenuWhateverThePageHolds(ScreenTestContext screen) {
        openList(screen);
        search(screen, "ABC");
        assertList(screen, "00000001", "ABC", NOT_NUMERIC);
        mark(screen, 2, "S");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstSamplePage(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * F7 on a page whose number is above 1 shows the ten transactions before it, in ascending
     * order, with the number one lower and no message: from the fourth page the third (records
     * 21 to 30), then the second (11 to 20); F8 from there shows the third again.
     */
    @TestTemplate
    void f7ShowsTheTenTransactionsBeforeThePage(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000004", "", "");
        assertSampleRecords(screen, 31, 40);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
    }

    /**
     * F7 on the first page reads nothing: 'You are already at the top of the page...' over the
     * page as it is. With 'ABC' typed in the search field and 'S' in the fourth row the same:
     * both are still there, the search id is not refused and the row is not opened.
     */
    @TestTemplate
    void f7OnTheFirstPageIsRefusedOverThePageAsItIs(ScreenTestContext screen) {
        openList(screen);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 1, 10);
        assertNoMarks(screen);

        screen.fillIn("TRNIDIN", "ABC");
        mark(screen, 4, "S");
        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "ABC", ALREADY_AT_TOP);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "   S      ");
    }

    /**
     * F8 on a page with more behind it shows the next ten transactions with the number one
     * higher, an empty search field and no message: the eleventh to the twentieth on page
     * '00000002'.
     */
    @TestTemplate
    void f8ShowsTheNextTenTransactions(ScreenTestContext screen) {
        openList(screen);

        screen.pressFunctionKey("F8");

        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
        assertRow(screen, 1, "0000000025430891", "06/10/22", "Purchase at Beatty-Hessel", "+00000094.33");
        assertRow(screen, 10, "0000000054727064", "06/10/22", "Purchase at McDermott, Loc", "+00000303.11");
        assertNoMarks(screen);
    }

    /**
     * F8 on the last page reads nothing: 'You are already at the bottom of the page...' over
     * the page as it is, replacing the notice the page came with. 'ABC' in the search field and
     * 'S' in the second row are still there, neither refused nor acted on; a second F8 gets the
     * same answer.
     */
    @TestTemplate
    void f8OnTheLastPageIsRefusedOverThePageAsItIs(ScreenTestContext screen) {
        openList(screen);
        search(screen, "0000000957864065");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);

        screen.fillIn("TRNIDIN", "ABC");
        mark(screen, 2, "S");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "ABC", ALREADY_AT_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);
        assertMarks(screen, " S        ");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "ABC", ALREADY_AT_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);
        assertMarks(screen, " S        ");
    }

    /**
     * F1, F2, F4, F5, F6, F9, F10, F11, F12 and F13 are invalid keys: each gets 'Invalid key
     * pressed. Please see below...' on the page as it was sent, the second page with '12AB' in
     * the search field and 'S' in the third row; the search id is not refused and the row is not
     * opened. The place in the list is as before: F7 then shows the first page.
     */
    @TestTemplate
    void theFirstTenOtherFunctionKeysAreInvalidKeys(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "12AB");
        mark(screen, 3, "S");

        for (String key : List.of("F1", "F2", "F4", "F5", "F6", "F9", "F10", "F11", "F12", "F13")) {
            screen.pressFunctionKey(key);
            assertList(screen, "00000002", "12AB", INVALID_KEY);
            assertSampleRecords(screen, 11, 20);
            assertMarks(screen, "  S       ");
        }

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "12AB", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "  S       ");
    }

    /**
     * F14 to F24 are invalid keys as well: each gets 'Invalid key pressed. Please see below...'
     * on the second page as it was sent, '12AB' and the 'S' included. The place in the list is
     * as before: F8 then shows the third page.
     */
    @TestTemplate
    void theOtherFunctionKeysUpToF24AreInvalidKeys(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "12AB");
        mark(screen, 3, "S");

        for (int key = 14; key <= 24; key++) {
            screen.pressFunctionKey("F" + key);
            assertList(screen, "00000002", "12AB", INVALID_KEY);
            assertSampleRecords(screen, 11, 20);
            assertMarks(screen, "  S       ");
        }

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
        assertMarks(screen, "  S       ");
    }

    /**
     * Clear sends no field: the list comes back with 'Invalid key pressed. Please see below...'
     * and nothing else but its header: no page number, an empty search field, ten blank rows,
     * no mark. The place in the list is untouched: F8 then shows the third page.
     */
    @TestTemplate
    void clearEmptiesThePageAndKeepsThePlaceInTheList(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "12AB");
        mark(screen, 3, "S");

        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
        assertNoMarks(screen);
    }

    /**
     * PA1 and PA2 are answered as Clear: 'Invalid key pressed. Please see below...' on a page
     * with no page number, no search id and ten blank rows. An invalid function key on that
     * emptied page shows it again with the same message, and F3 leaves for the main menu.
     */
    @TestTemplate
    void pa1AndPa2AreAnsweredAsClear(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "12AB");

        Keys.pa1(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);

        screen.pressFunctionKey("F5");
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        screen.fillIn("TRNIDIN", "12AB");

        Keys.pa2(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * F7 on the page Clear emptied steps back from the page the list was on: from the second
     * page the first ten transactions on page '00000001' with 'You have reached the top of the
     * page...'.
     */
    @TestTemplate
    void f7AfterClearStepsBackFromThePageTheListWasOn(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);
    }

    /**
     * Enter on the page Clear emptied lists from the first record with no message. An 'S'
     * typed beside a row of the emptied page selects nothing, because the row shows no
     * transaction: the list is read from the top with the 'S' still in its field and the view
     * is not opened.
     */
    @TestTemplate
    void enterAfterClearListsFromTheFirstRecordAndSelectsNothing(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);

        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);
        mark(screen, 3, "S");
        screen.pressEnter();
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "  S       ");
    }

    /**
     * A refused F7 opens a last page to F8. On the last ten transactions F8 is refused; after
     * one F7, itself refused, F8 is let through: nothing follows the last row, so the page comes
     * back with ten blank rows, the same page number and 'You have reached the bottom of the
     * page...'. A further F8 is refused again.
     */
    @TestTemplate
    void aRefusedF7OpensTheLastPageToF8(ScreenTestContext screen) {
        openList(screen);
        search(screen, "0000000957864065");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertIds(screen, SAMPLE_LAST_TEN);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, List.of());

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertIds(screen, List.of());
    }

    /**
     * After 'Tran ID must be Numeric ...' the page still shows its rows and its number, but F7
     * is refused on any page: on the third page, with two pages before it, 'You are already at
     * the top of the page...' over the rows of the third page and the refused 'ABC'.
     */
    @TestTemplate
    void afterARefusedSearchF7IsRefusedOnAnyPage(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        search(screen, "ABC");
        assertList(screen, "00000003", "ABC", NOT_NUMERIC);
        assertSampleRecords(screen, 21, 30);

        screen.pressFunctionKey("F7");

        assertList(screen, "00000003", "ABC", ALREADY_AT_TOP);
        assertSampleRecords(screen, 21, 30);
    }

    /**
     * After 'Tran ID must be Numeric ...' on the third page F8 shows the next ten transactions
     * (31 to 40) with the search field emptied and no message, numbered '00000001'; F7 from
     * there is refused.
     */
    @TestTemplate
    void afterARefusedSearchF8NumbersTheNextPageOne(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        search(screen, "ABC");
        assertList(screen, "00000003", "ABC", NOT_NUMERIC);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 31, 40);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 31, 40);
    }
}
