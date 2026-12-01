package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the transaction list (COTRN00C MAIN-PARA): started with no communication
 * area it hands over to the sign-on program before it looks at the key; handed one by the main
 * menu or by the transaction view it lists from the first record, whatever page was shown
 * before; and once the list is shown every key is answered for the page state it finds.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cEntryScreenTest extends Cotrn00cConversation {

    /**
     * The list's transaction started with nothing carried over never shows the list: the
     * sign-on screen appears with 'Please enter User ID ...', the sign-on program's answer to
     * Enter. The next key belongs to the sign-on conversation: a user who signs on there is on
     * the main menu, not on the list, and reaches the list by option 6. There Enter is the
     * list's own key and shows its first page again.
     */
    @StartAt("CT00")
    @TestTemplate
    void startedWithNothingCarriedOverTheListHandsOverToSignOn(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen with 'Please enter User ID ...', and no list. On the list the user then
     * reaches through sign-on and menu, Enter is answered by the list: from its second page it
     * lists from the first record.
     */
    @StartAt(value = "CT00", key = "ENTER")
    @TestTemplate
    void startedWithEnterFromAClearScreenTheListHandsOverToSignOn(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        openList(screen);
        assertFirstSamplePage(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * Started with F3 and nothing carried over, the list does not answer the key itself: its
     * F3 would show the main menu, but the transfer to the sign-on program is made before the
     * key is looked at, and the sign-on program answers the F3 of the task with 'Thank you for
     * using CardDemo application...' on an otherwise empty screen. No list, no menu and no
     * sign-on screen is shown, and no record is read or changed.
     */
    @StartAt(value = "CT00", key = "F3")
    @TestTemplate
    void startedWithF3TheSignOffTextIsShown(ScreenTestContext screen) {
        assertSignOffText(screen);
    }

    /**
     * Started with F7 and nothing carried over, the list does not step back and shows nothing:
     * the sign-on program answers the key with its own 'Invalid key pressed. Please see
     * below...'. On the list the user then reaches, F7 is the list's key: on the second page it
     * shows the first ten transactions with 'You have reached the top of the page...'.
     */
    @StartAt(value = "CT00", key = "F7")
    @TestTemplate
    void startedWithF7TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertFirstSamplePage(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);
    }

    /**
     * Started with F8 and nothing carried over, no page is turned and no list is shown: the
     * sign-on screen with 'Invalid key pressed. Please see below...'. On the list the user then
     * reaches, F8 is the list's key and shows the second page.
     */
    @StartAt(value = "CT00", key = "F8")
    @TestTemplate
    void startedWithF8TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
    }

    /**
     * Started with F5 and nothing carried over: the invalid-key message is the sign-on
     * screen's, under CC00 and COSGN00C; a user who then signs on is on the main menu. On the
     * list reached from there F5 gets the list's own invalid-key answer, under CT00 and
     * COTRN00C, with the rows kept.
     */
    @StartAt(value = "CT00", key = "F5")
    @TestTemplate
    void startedWithF5TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", INVALID_KEY);
        assertSampleRecords(screen, 1, 10);
    }

    /**
     * Started with Clear and nothing carried over: the sign-on screen with 'Invalid key
     * pressed. Please see below...'. On the list reached afterward Clear is the list's invalid
     * key and empties the page.
     */
    @StartAt(value = "CT00", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertFirstSamplePage(screen);

        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * Started with PA1 and nothing carried over: the sign-on screen with 'Invalid key pressed.
     * Please see below...'. On the list reached afterward PA1 is the list's invalid key and
     * empties the page.
     */
    @StartAt(value = "CT00", key = "PA1")
    @TestTemplate
    void startedWithPa1TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertFirstSamplePage(screen);

        Keys.pa1(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * Started with PA2 and nothing carried over: the sign-on screen with 'Invalid key pressed.
     * Please see below...'. On the list reached afterward PA2 is the list's invalid key and
     * empties the page.
     */
    @StartAt(value = "CT00", key = "PA2")
    @TestTemplate
    void startedWithPa2TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertFirstSamplePage(screen);

        Keys.pa2(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * Option 6 of the main menu shows the first page of the list: transaction CT00, program
     * COTRN00C, the two titles, date and time, page '00000001', an empty search field, the
     * first ten transactions in key order each with its date, the first 26 characters of its
     * description and its signed amount, no row marked and no message. The Enter pressed on the
     * menu is not an Enter on the list, and the '06' typed there is not a search id.
     */
    @TestTemplate
    void optionSixOfTheMainMenuShowsTheFirstPage(ScreenTestContext screen) {
        openList(screen);

        assertList(screen, "00000001", "", "");
        assertRow(screen, 1, "0000000000683580", "06/10/22", "Purchase at Abshire-Lowe", "+00000504.77");
        assertRow(screen, 2, "0000000001774260", "06/10/22", "Return item at Nitzsche, N", "-00000919.00");
        assertRow(screen, 3, "0000000006292564", "06/10/22", "Purchase at Ernser, Roob a", "+00000067.88");
        assertRow(screen, 7, "0000000016259484", "06/10/22", "Return item at Sipes Inc", "-00000056.77");
        assertRow(screen, 10, "0000000021711604", "06/10/22", "Purchase at Gleason, Shana", "+00000416.11");
        assertSampleRecords(screen, 1, 10);
        assertNoMarks(screen);
    }

    /**
     * The list is the same for every user the sign-on program sends to the main menu: a user
     * whose stored type is 'X' and one whose type is blank each get the first page with no
     * message, and F3 takes each back to the menu.
     */
    @TestTemplate
    void theListIsTheSameWhateverTheTypeOfTheUser(ScreenTestContext screen) {
        openListAs(screen, "TYPEX001");
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, "");

        openListAs(screen, "TYPEBLNK");
        assertFirstSamplePage(screen);
    }

    /**
     * Every arrival from the menu starts a new list: after paging to the third page and
     * leaving with F3, option 6 shows page '00000001' with the first ten transactions again,
     * and F7 there is refused.
     */
    @TestTemplate
    void everyArrivalFromTheMenuStartsANewList(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 1, 10);
    }

    /**
     * F5 on the transaction view, opened from the list, comes back to the list with the first
     * record read and not shown: page '00000001' holds the second to the eleventh transaction,
     * no row is marked, the search field is empty and there is no message; the F5 is not
     * answered as an invalid key of the list. F7 there is refused although a record precedes
     * the page; only Enter brings the first record back.
     */
    @TestTemplate
    void f5OnTheViewComesBackToTheListWithoutItsFirstRecord(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 3, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000006292564");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 2, 11);
        assertNoMarks(screen);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 2, 11);

        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * F3 on the transaction view, opened from the list, comes back to the list and not to the
     * menu, and the list does not take that F3 as its own: it shows the first page from the
     * first record, with no message and no row marked.
     */
    @TestTemplate
    void f3OnTheViewOpenedFromTheListShowsTheFirstPage(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 3, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000006292564");

        screen.pressFunctionKey("F3");

        assertFirstSamplePage(screen);
    }

    /**
     * F5 on the transaction view opened from the main menu, with a transaction fetched there,
     * shows the list from the second record on page '00000001' with no message: the id shown on
     * the view is not used as a search id. F3 on that list leads to the menu.
     */
    @TestTemplate
    void f5OnTheViewOpenedFromTheMenuListsFromTheSecondRecord(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.fillIn("OPTION", "07");
        screen.pressEnter();
        assertEmptyView(screen);
        screen.fillIn("TRNIDIN", "0000000032979555");
        screen.pressEnter();
        assertViewShows(screen, "0000000032979555");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 2, 11);
        assertNoMarks(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * A return from the transaction view does not come back to the page that was left: from
     * the third page, a transaction opened and left with F3 shows page '00000001' with the first
     * ten transactions; opened again from the third page and left with F5, page '00000001' with
     * the second to the eleventh. Neither shows the third page or a marked row, and F7 is
     * refused.
     */
    @TestTemplate
    void aReturnFromTheViewDoesNotComeBackToThePageThatWasLeft(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        mark(screen, 2, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000060921254");

        screen.pressFunctionKey("F3");
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        mark(screen, 2, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000060921254");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 2, 11);
        assertNoMarks(screen);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 2, 11);
    }

    /**
     * Within the conversation only the place in the list is kept from one key to the next: on
     * the second page an invalid key gets its message, and the F8 after it shows the third page
     * with no message; the F7 after that the second page again.
     */
    @TestTemplate
    void thePlaceInTheListSurvivesAnInvalidKeyAndItsMessageDoesNot(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000002", "", INVALID_KEY);
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
    }

    /**
     * Arriving with F5 on a file of one transaction: the read that is not shown takes the only
     * record, so the list shows no row at all, page '00000000' and 'You have reached the bottom
     * of the page...'. Enter then lists the transaction on page '00000001'.
     */
    @TestTemplate
    void arrivingWithF5OnAFileOfOneShowsNoTransaction(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 1));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 1);
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 1);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000000", "", REACHED_BOTTOM);
        assertIds(screen, ids(1, 0));
        assertNoMarks(screen);

        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 1);
    }

    /**
     * Arriving with F5 on a file of five: rows 1 to 4 hold the second to the fifth transaction,
     * the rows below are blank, page '00000001', 'You have reached the bottom of the page...'.
     */
    @TestTemplate
    void arrivingWithF5OnAFileOfFiveShowsTheLastFour(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 5));
        openList(screen);
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 1);

        screen.pressFunctionKey("F5");

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 2, 5);
        assertNoMarks(screen);
    }

    /**
     * Arriving with F5 on a file of eleven: the ten rows hold the second to the eleventh
     * transaction and the look-ahead finds nothing, so 'You have reached the bottom of the
     * page...' is shown and F8 is refused.
     */
    @TestTemplate
    void arrivingWithF5OnAFileOfElevenShowsTheLastTenAndTheBottomMessage(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 11));
        openList(screen);
        assertList(screen, "00000001", "", "");
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 1);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 2, 11);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 2, 11);
    }

    /**
     * Arriving with F5 on a file of twelve: the second to the eleventh transaction with no
     * message, and F8 goes on to the twelfth alone on page '00000002'.
     */
    @TestTemplate
    void arrivingWithF5OnAFileOfTwelveShowsTenAndF8GoesOn(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 12));
        openList(screen);
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 1);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 2, 11);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertTransactions(screen, 12, 12);
    }
}
