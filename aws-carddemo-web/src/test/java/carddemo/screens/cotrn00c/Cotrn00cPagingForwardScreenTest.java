package carddemo.screens.cotrn00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the transaction file answers when the list is read forward (COTRN00C
 * PROCESS-PAGE-FORWARD, STARTBR-TRANSACT-FILE, READNEXT-TRANSACT-FILE): nothing found, the end
 * of the file inside a page and behind a full page, a file that cannot be read, and a file
 * that changed after the page on screen was shown.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cPagingForwardScreenTest extends Cotrn00cConversation {

    /**
     * A search id above the highest id on file finds nothing: 'You are at the top of the
     * page...' over the page as it was received, the rows and the number of the second page
     * and the sixteen nines still in the search field. Nothing is read.
     */
    @TestTemplate
    void aSearchAboveTheHighestIdFindsNothing(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        search(screen, "9999999999999999");

        assertList(screen, "00000002", "9999999999999999", NOTHING_FOUND);
        assertSampleRecords(screen, 11, 20);
        assertNoMarks(screen);
    }

    /**
     * A transaction file with no record: option 6 of the menu shows the list page with 'You
     * are at the top of the page...', ten blank rows, an empty search field and no page number.
     */
    @TestTemplate
    void aFileWithNoRecordShowsNothingFound(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 0));

        openList(screen);

        assertList(screen, "", "", NOTHING_FOUND);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * Arriving with F5 from the transaction view on a file with no record: the browse finds
     * nothing, the read that follows it has no browse to read from, and the message shown is
     * 'Unable to lookup transaction...' over ten blank rows, with no page number and no response
     * number.
     */
    @TestTemplate
    void arrivingWithF5OnAFileWithNoRecordCannotLookUp(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 0));
        signOn(screen, "USER0001");
        screen.fillIn("OPTION", "07");
        screen.pressEnter();
        assertEmptyView(screen);

        screen.pressFunctionKey("F5");

        assertList(screen, "", "", UNABLE_TO_LOOKUP);
        assertIds(screen, List.of());
    }

    /**
     * F8 when the transaction of the last row and every later one are gone: the browse finds
     * nothing at or after the last id, and 'Unable to lookup transaction...' is shown over the
     * rows and the number of the page as it was, the deleted last row included.
     */
    @TestTemplate
    void f8WhenNothingIsLeftAtOrAfterTheLastRowCannotLookUp(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 11, 20);
        deleteTransactions(ids(20, 25));

        screen.pressFunctionKey("F8");

        assertList(screen, "00000002", "", UNABLE_TO_LOOKUP);
        assertTransactions(screen, 11, 20);
    }

    /**
     * 'Tran ID must be Numeric ...' on a file that has lost every record: the browse that
     * still follows the refusal finds nothing, and its 'You are at the top of the page...' is
     * the message shown, with 'ABC' still in the search field and the rows and page number as
     * before the key.
     */
    @TestTemplate
    void aRefusedSearchOnAFileWithNoRecordShowsNothingFound(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        deleteTransactions(ids(1, 3));

        search(screen, "ABC");

        assertList(screen, "00000001", "ABC", NOTHING_FOUND);
        assertTransactions(screen, 1, 3);
    }

    /**
     * Enter on a shown page after the file lost every record: 'You are at the top of the
     * page...' over the page as it was received, its three rows and its page number still
     * shown, the search field empty.
     */
    @TestTemplate
    void enterOnAFileEmptiedMeanwhileShowsNothingFoundOverThePage(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        deleteTransactions(ids(1, 3));

        screen.pressEnter();

        assertList(screen, "00000001", "", NOTHING_FOUND);
        assertTransactions(screen, 1, 3);
        assertNoMarks(screen);
    }

    /**
     * F8 when nothing is left at or after the last row, with a search id typed before the key:
     * 'Unable to lookup transaction...' over the page as it was, and the typed 'ABC' is still in
     * the search field, because the answer is sent before the field would be emptied.
     */
    @TestTemplate
    void f8WhenNothingIsLeftKeepsATypedSearchId(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        deleteTransactions(ids(20, 25));
        screen.fillIn("TRNIDIN", "ABC");
        mark(screen, 4, "S");

        screen.pressFunctionKey("F8");

        assertList(screen, "00000002", "ABC", UNABLE_TO_LOOKUP);
        assertTransactions(screen, 11, 20);
        assertMarks(screen, "   S      ");
    }

    /**
     * The conversation ends where the start of a browse finds no record, and it leaves every
     * file as it was. On the first page a search id above the highest id on file shows 'You are
     * at the top of the page...' over the first ten transactions, page '00000001' and the
     * sixteen nines; that is the last page of the conversation, and no record of any data file
     * has changed.
     */
    @TestTemplate
    void theConversationEndsWhereABrowseFindsNoRecordAndNoRecordHasChanged(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = DataDump.of(dataDir());
        openList(screen);
        assertFirstSamplePage(screen);

        search(screen, "9999999999999999");

        assertList(screen, "00000001", "9999999999999999", NOTHING_FOUND);
        assertSampleRecords(screen, 1, 10);
        assertNoMarks(screen);
        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * The list from the menu when the transaction file cannot be read: the list page with
     * 'Unable to lookup transaction...', no page number, ten blank rows and an empty search
     * field; no response number is shown. F8 on it is refused with 'You are already at the
     * bottom of the page...' and F7 with 'You are already at the top of the page...'.
     */
    @TestTemplate
    void theListFromTheMenuWhenTheFileCannotBeRead(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        removeTransactionFile();

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertList(screen, "", "", UNABLE_TO_LOOKUP);
        assertIds(screen, List.of());
        assertNoMarks(screen);

        screen.pressFunctionKey("F8");
        assertList(screen, "", "", ALREADY_AT_BOTTOM);
        assertIds(screen, List.of());

        screen.pressFunctionKey("F7");
        assertList(screen, "", "", ALREADY_AT_TOP);
        assertIds(screen, List.of());
    }

    /**
     * A search when the transaction file cannot be read: 'Unable to lookup transaction...' with
     * the sixteen digits still in the search field and the rows and number of the page as
     * before the key. The page counter was set back all the same: F7 is then refused on what
     * still shows as the second page.
     */
    @TestTemplate
    void aSearchWhenTheFileCannotBeRead(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        removeTransactionFile();

        search(screen, "0000000025430891");
        assertList(screen, "00000002", "0000000025430891", UNABLE_TO_LOOKUP);
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "0000000025430891", ALREADY_AT_TOP);
        assertSampleRecords(screen, 11, 20);
    }

    /**
     * F7 from the second page when the transaction file cannot be read: 'Unable to lookup
     * transaction...' over the page as it was, rows, page number, search field and mark.
     */
    @TestTemplate
    void f7WhenTheFileCannotBeRead(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "ABC");
        mark(screen, 6, "S");
        removeTransactionFile();

        screen.pressFunctionKey("F7");

        assertList(screen, "00000002", "ABC", UNABLE_TO_LOOKUP);
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, "     S    ");
    }

    /**
     * F8 from the first page when the transaction file cannot be read: 'Unable to lookup
     * transaction...' with the rows and the number of the first page; the page number is not
     * raised and 'ABC' is still in the search field. Paging forward stays on: once the file is
     * back, F8 shows the second page with the search field emptied.
     */
    @TestTemplate
    void f8WhenTheFileCannotBeRead(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("TRNIDIN", "ABC");
        byte[] intact = transactionFile();
        removeTransactionFile();
        try {
            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "ABC", UNABLE_TO_LOOKUP);
            assertSampleRecords(screen, 1, 10);
        } finally {
            restoreTransactionFile(intact);
        }

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
    }

    /**
     * A full page with one more record behind it: a file of eleven shows its first ten
     * transactions in key order with no message, and the eleventh is not on the page. F8 is
     * allowed and shows the eleventh alone in the first row on page '00000002' with 'You have
     * reached the bottom of the page...'.
     */
    @TestTemplate
    void aFullPageWithOneMoreRecordBehindIt(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 11));

        openList(screen);
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertTransactions(screen, 11, 11);
    }

    /**
     * A list shorter than a page: a file of three shows its three transactions, seven blank
     * rows, page '00000001' and 'You have reached the bottom of the page...'. F8 is refused and
     * F7 is refused, each over the page as it is.
     */
    @TestTemplate
    void aListShorterThanAPage(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));

        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        assertNoMarks(screen);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 1, 3);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertTransactions(screen, 1, 3);
    }

    /**
     * Exactly one page: a file of ten shows its ten transactions with 'You have reached the
     * bottom of the page...' on first sight, and F8 is refused. After a refused F7, F8 is let
     * through and finds nothing behind the tenth row: ten blank rows, the same page number, the
     * bottom message. From that empty page F8 is refused and Enter lists the ten again.
     */
    @TestTemplate
    void exactlyOnePage(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));

        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, List.of());

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertIds(screen, List.of());

        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 10);
    }

    /**
     * F8 when the records behind the page are gone: on the second page of a file of 25, with
     * the last five deleted after the page was shown, F8 shows ten blank rows, the same page
     * number '00000002' and 'You have reached the bottom of the page...'. F7 from the empty
     * page shows the ten transactions before the page that was left.
     */
    @TestTemplate
    void f8WhenTheRecordsBehindThePageAreGone(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 11, 20);
        deleteTransactions(ids(21, 25));

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertIds(screen, List.of());

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertTransactions(screen, 1, 10);
    }

    /**
     * The id F8 starts from is that of the last tenth row that was filled, not of the last row
     * on the page. After the first page, a search for the 296th transaction shows the last five
     * with the bottom message; F7 is refused; F8 is then let through and continues behind the
     * tenth row of the first page: the eleventh to the twentieth transaction on page
     * '00000002', with no message.
     */
    @TestTemplate
    void f8ContinuesBehindTheLastTenthRowThatWasFilled(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);
        search(screen, "0000000974167587");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN.subList(5, 10));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertIds(screen, SAMPLE_LAST_TEN.subList(5, 10));

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
    }

    /**
     * The place in the list comes back from the transaction view as the list handed it over.
     * On a file of ten, the list from the menu, a transaction opened and F5: the second to the
     * tenth transaction in nine rows. After a refused F7, F8 starts behind the tenth row of the
     * page shown before the view was opened and finds nothing: ten blank rows, page
     * '00000001', 'You have reached the bottom of the page...'.
     */
    @TestTemplate
    void thePlaceInTheListComesBackFromTheView(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openList(screen);
        assertTransactions(screen, 1, 10);
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 1);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 2, 10);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertTransactions(screen, 2, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertIds(screen, List.of());
    }

    /**
     * Paging forward to a last page that is not full, back, and forward again. A file of 25:
     * the third page shows the last five transactions, five blank rows and 'You have reached the
     * bottom of the page...'; F8 is refused over that page; F7 shows the second page with ten
     * rows and no message; F8 shows the third page again with its message.
     */
    @TestTemplate
    void aLastPageThatIsNotFull(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        assertList(screen, "00000001", "", "");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 21, 25);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);
    }

    /**
     * Paging forward to a last page that is exactly full: a file of twenty shows its second ten
     * on page '00000002' with 'You have reached the bottom of the page...', and F8 is refused:
     * no empty third page is offered.
     */
    @TestTemplate
    void aLastPageThatIsExactlyFull(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 20));
        openList(screen);
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertTransactions(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 11, 20);
    }

    /**
     * The sample file of 300 transactions has thirty pages: twenty-nine times F8 from the first
     * page, each page numbered one higher with no message, ends on page '00000030' with the last
     * ten transactions and 'You have reached the bottom of the page...'; F8 there is refused.
     */
    @TestTemplate
    void theSampleFileHasThirtyPages(ScreenTestContext screen) {
        openList(screen);

        for (int page = 2; page <= 29; page++) {
            screen.pressFunctionKey("F8");
            assertList(screen, String.format("%08d", page), "", "");
        }
        screen.pressFunctionKey("F8");
        assertList(screen, "00000030", "", REACHED_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);
        assertRow(screen, 10, "0000000996722787", "06/10/22", "Purchase at Kilback LLC", "+00000603.22");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000030", "", ALREADY_AT_BOTTOM);
        assertIds(screen, SAMPLE_LAST_TEN);
    }

    /**
     * F8 when the transaction of the last row is gone but later ones exist: the browse starts
     * at the next higher record and the read meant for the row already shown takes it, so it
     * appears on no page. A file of 25 with the tenth deleted: F8 shows the twelfth to the
     * twenty-first on page '00000002'; the eleventh is not shown. F7 from there shows the first
     * nine and the eleventh with 'You have reached the top of the page...'.
     */
    @TestTemplate
    void f8WhenTheTransactionOfTheLastRowIsGone(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        assertTransactions(screen, 1, 10);
        deleteTransactions(ids(10, 10));

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 12, 21);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        List<String> expected = new java.util.ArrayList<>(ids(1, 9));
        expected.add(id(11));
        assertIds(screen, expected);
    }

    /**
     * Ids that hold letters are read as the characters they are, in the key sequence of the
     * file. Twelve transactions: two ids of digits beginning with 4, eight ids beginning with
     * 5 that go on in lower-case and upper-case letters, and two ids of digits beginning with
     * 6. The list from the menu shows the two lower ids and the eight ids with letters; F8
     * continues behind the last id with letters and shows the two higher ids with 'You have
     * reached the bottom of the page...'; F7 shows the first ten again with 'You have reached
     * the top of the page...'; a search for 4999999999999999 starts at the first id with
     * letters, the first that is not lower, and fills the ten rows.
     */
    @TestTemplate
    void idsThatHoldLettersAreListedAndPagedInTheKeySequenceOfTheFile(ScreenTestContext screen) {
        String origin = "2023-11-01 09:00:00.000000";
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT,
                    transaction("4000000000000001", "Digits below 1", "11.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    transaction("4000000000000002", "Digits below 2", "12.00", origin));
            for (int k = 1; k <= 8; k++) {
                data.add(ScreenData.File.TRANSACT,
                        transaction("5tRaN0000000000" + k, "Letters " + k, k + ".00", origin));
            }
            data.add(ScreenData.File.TRANSACT,
                    transaction("6000000000000001", "Digits above 1", "21.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    transaction("6000000000000002", "Digits above 2", "22.00", origin));
        });

        openList(screen);
        assertList(screen, "00000001", "", "");
        assertRow(screen, 1, "4000000000000001", "11/01/23", "Digits below 1", "+00000011.00");
        assertRow(screen, 2, "4000000000000002", "11/01/23", "Digits below 2", "+00000012.00");
        assertRow(screen, 3, "5tRaN00000000001", "11/01/23", "Letters 1", "+00000001.00");
        assertRow(screen, 4, "5tRaN00000000002", "11/01/23", "Letters 2", "+00000002.00");
        assertRow(screen, 5, "5tRaN00000000003", "11/01/23", "Letters 3", "+00000003.00");
        assertRow(screen, 6, "5tRaN00000000004", "11/01/23", "Letters 4", "+00000004.00");
        assertRow(screen, 7, "5tRaN00000000005", "11/01/23", "Letters 5", "+00000005.00");
        assertRow(screen, 8, "5tRaN00000000006", "11/01/23", "Letters 6", "+00000006.00");
        assertRow(screen, 9, "5tRaN00000000007", "11/01/23", "Letters 7", "+00000007.00");
        assertRow(screen, 10, "5tRaN00000000008", "11/01/23", "Letters 8", "+00000008.00");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertRow(screen, 1, "6000000000000001", "11/01/23", "Digits above 1", "+00000021.00");
        assertRow(screen, 2, "6000000000000002", "11/01/23", "Digits above 2", "+00000022.00");
        assertIds(screen, List.of("6000000000000001", "6000000000000002"));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertRow(screen, 1, "4000000000000001", "11/01/23", "Digits below 1", "+00000011.00");
        assertRow(screen, 2, "4000000000000002", "11/01/23", "Digits below 2", "+00000012.00");
        assertRow(screen, 3, "5tRaN00000000001", "11/01/23", "Letters 1", "+00000001.00");
        assertRow(screen, 10, "5tRaN00000000008", "11/01/23", "Letters 8", "+00000008.00");
        assertIds(screen, List.of("4000000000000001", "4000000000000002", "5tRaN00000000001", "5tRaN00000000002",
                "5tRaN00000000003", "5tRaN00000000004", "5tRaN00000000005", "5tRaN00000000006", "5tRaN00000000007",
                "5tRaN00000000008"));

        search(screen, "4999999999999999");
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertRow(screen, 1, "5tRaN00000000001", "11/01/23", "Letters 1", "+00000001.00");
        assertRow(screen, 8, "5tRaN00000000008", "11/01/23", "Letters 8", "+00000008.00");
        assertRow(screen, 9, "6000000000000001", "11/01/23", "Digits above 1", "+00000021.00");
        assertRow(screen, 10, "6000000000000002", "11/01/23", "Digits above 2", "+00000022.00");
        assertIds(screen, List.of("5tRaN00000000001", "5tRaN00000000002", "5tRaN00000000003", "5tRaN00000000004",
                "5tRaN00000000005", "5tRaN00000000006", "5tRaN00000000007", "5tRaN00000000008", "6000000000000001",
                "6000000000000002"));
    }
}
