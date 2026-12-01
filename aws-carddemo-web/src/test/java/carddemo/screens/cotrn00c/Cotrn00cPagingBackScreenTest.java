package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the transaction file answers when the list is read backward (COTRN00C
 * PROCESS-PAGE-BACKWARD, READPREV-TRANSACT-FILE), how the pages are counted, and what a key
 * sees of a file that changed after the page on screen was shown.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cPagingBackScreenTest extends Cotrn00cConversation {

    /**
     * Paging back onto the first ten transactions of the file: page '00000001' with 'You have
     * reached the top of the page...'; a second F7 is refused with 'You are already at the top
     * of the page...'. Forward again the same pages return: the second page with no message,
     * the top message gone, then the third.
     */
    @TestTemplate
    void backOntoTheFirstTenAndForwardAgain(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
    }

    /**
     * Pages are counted from where the list was started, not from the top of the file. After a
     * search for the eleventh transaction its page is page '00000001'; F8 shows page
     * '00000002'; F7 goes back to page '00000001' with no message, because records precede it;
     * a second F7 is refused although the first ten transactions lie before the page. Enter
     * with an empty search field shows them.
     */
    @TestTemplate
    void pagesAreCountedFromWhereTheListWasStarted(ScreenTestContext screen) {
        openList(screen);
        search(screen, "0000000025430891");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 11, 20);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertSampleRecords(screen, 11, 20);

        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * Paging back when fewer than ten records lie before the page. A file of 25, the third
     * page on screen, and the first fifteen transactions deleted: F7 fills the page from the
     * tenth row upward and meets the start of the file, so rows 1 to 5 are blank, rows 6 to 10
     * hold the sixteenth to the twentieth, the page number stays '00000003' and 'You have
     * reached the top of the page...' is shown. F7 again gives the same page; F8 shows the last
     * five as page '00000004'.
     */
    @TestTemplate
    void pagingBackWhenFewerThanTenRecordsPrecedeThePage(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);
        deleteTransactions(ids(1, 15));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", REACHED_TOP);
        assertTransactionsFromRow(screen, 6, 16, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", REACHED_TOP);
        assertTransactionsFromRow(screen, 6, 16, 20);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000004", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);
    }

    /**
     * On a page whose upper rows are blank, the first marked row decides although it shows
     * nothing: with 'S' in the second row, which is blank, and 'S' in the seventh, which shows
     * a transaction, Enter opens no transaction and lists from the first record with both marks
     * still in their fields.
     */
    @TestTemplate
    void aMarkedBlankRowAboveAMarkedTransactionSelectsNothing(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        deleteTransactions(ids(1, 15));
        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", REACHED_TOP);
        assertTransactionsFromRow(screen, 6, 16, 20);
        mark(screen, 2, "S");
        mark(screen, 7, "S");

        screen.pressEnter();

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 16, 25);
        assertMarks(screen, " S    S   ");
    }

    /**
     * F7 when the transaction of the first row and every later one are gone: the browse finds
     * nothing, the read that follows it has no browse to read from, and 'Unable to lookup
     * transaction...' is shown over the rows and the number of the page as it was.
     */
    @TestTemplate
    void f7WhenNothingIsLeftAtOrAfterTheFirstRowCannotLookUp(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);
        deleteTransactions(ids(21, 25));

        screen.pressFunctionKey("F7");

        assertList(screen, "00000003", "", UNABLE_TO_LOOKUP);
        assertTransactions(screen, 21, 25);
    }

    /**
     * The same F7 with a search id typed before the key: 'Unable to lookup transaction...' over
     * the page as it was, and the typed 'ABC' is still in the search field.
     */
    @TestTemplate
    void f7WhenNothingIsLeftKeepsATypedSearchId(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        deleteTransactions(ids(21, 25));
        screen.fillIn("TRNIDIN", "ABC");

        screen.pressFunctionKey("F7");

        assertList(screen, "00000003", "ABC", UNABLE_TO_LOOKUP);
        assertTransactions(screen, 21, 25);
    }

    /**
     * Every key reads the file as it is at that moment, and F8 does not look again once a page
     * was the last. A file of ten is listed with the bottom message; a transaction with a higher
     * id is then added. F8 is still refused with 'You are already at the bottom of the page...'.
     * Enter lists the ten with no message, because the look-ahead now finds the eleventh, and
     * F8 shows it.
     */
    @TestTemplate
    void aTransactionAddedBehindTheLastPageIsSeenByEnterNotByF8(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 10);
        addTransaction(transaction(11));

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 1, 10);

        screen.pressEnter();
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertTransactions(screen, 11, 11);
    }

    /**
     * A transaction added with an id between those of the third and the fourth row of the page
     * on screen appears in the fourth row after Enter, and the rows below it move down.
     */
    @TestTemplate
    void aTransactionAddedBetweenTwoRowsAppearsAfterEnter(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 5));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 5);
        addTransaction(transaction("0000000000000350", "Added between two rows", "-7.50",
                "2023-10-31 23:59:59.000000"));

        screen.pressEnter();

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertRow(screen, 3, "0000000000000300", "11/03/23", "Transaction number 3", "+00000003.03");
        assertRow(screen, 4, "0000000000000350", "10/31/23", "Added between two rows", "-00000007.50");
        assertRow(screen, 5, "0000000000000400", "11/04/23", "Transaction number 4", "-00000004.04");
        assertRow(screen, 6, "0000000000000500", "11/05/23", "Transaction number 5", "+00000005.05");
        assertBlankRow(screen, 7);
    }

    /**
     * F7 with a blank first id starts its browse at the beginning of the file, not at the id
     * the first row shows. The state needs a transaction whose id is blank in the first row of a
     * page that is not the list's first: a file of 25 is paged to its third page, the first
     * fifteen transactions are deleted, F7 and F8 raise the page number to '00000004', and four
     * transactions, one with a blank id and one whose id holds no character at all are then
     * added. F7 shows the blank id in the first row above the twelfth to the twentieth
     * transaction as page '00000003', with no message. F7 again starts at the record with the
     * empty id, which is the first of the file, and finds nothing before it: ten blank rows,
     * the page number unchanged and 'You have reached the top of the page...'.
     */
    @TestTemplate
    void f7WithABlankFirstIdStartsAtTheBeginningOfTheFile(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        deleteTransactions(ids(1, 15));
        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", REACHED_TOP);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000004", "", REACHED_BOTTOM);
        assertTransactions(screen, 21, 25);
        for (int k = 12; k <= 15; k++) {
            addTransaction(transaction(k));
        }
        addTransaction(transaction("                ", "Blank id", "5.00", "2023-10-02 10:15:30.000000"));
        addTransaction(transaction("\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0", "Empty id", "6.00",
                "2023-10-01 10:15:30.000000"));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", "");
        assertRow(screen, 1, "", "10/02/23", "Blank id", "+00000005.00");
        for (int row = 2; row <= 10; row++) {
            int k = row + 10;
            assertRow(screen, row, id(k), dateShown(k), "Transaction number " + k, amountShown(k));
        }

        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", REACHED_TOP);
        assertIds(screen, List.of());
    }

    /**
     * F7 with a blank first id on a file that lost every record meanwhile: the browse starts at
     * the beginning of the file and finds nothing, the read that follows it has no browse to
     * read from, and 'Unable to lookup transaction...' is shown over the page as it was: the
     * blank id in the first row above the twelfth to the twentieth transaction, page
     * '00000003'. The state is reached as in the test before.
     */
    @TestTemplate
    void f7WithABlankFirstIdOnAFileEmptiedMeanwhileCannotLookUp(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        deleteTransactions(ids(1, 15));
        screen.pressFunctionKey("F7");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000004", "", REACHED_BOTTOM);
        for (int k = 12; k <= 15; k++) {
            addTransaction(transaction(k));
        }
        addTransaction(transaction("                ", "Blank id", "5.00", "2023-10-02 10:15:30.000000"));
        addTransaction(transaction("\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0", "Empty id", "6.00",
                "2023-10-01 10:15:30.000000"));
        screen.pressFunctionKey("F7");
        assertList(screen, "00000003", "", "");
        assertRow(screen, 1, "", "10/02/23", "Blank id", "+00000005.00");
        List<String> everyId = new ArrayList<>(ids(12, 25));
        everyId.add("                ");
        everyId.add("\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0");
        deleteTransactions(everyId);

        screen.pressFunctionKey("F7");

        assertList(screen, "00000003", "", UNABLE_TO_LOOKUP);
        assertRow(screen, 1, "", "10/02/23", "Blank id", "+00000005.00");
        for (int row = 2; row <= 10; row++) {
            int k = row + 10;
            assertRow(screen, row, id(k), dateShown(k), "Transaction number " + k, amountShown(k));
        }
    }

    /**
     * An id that begins with a blank is a key like any other, and the paging keys start from it
     * as it is stored. A file of 25 whose first twelve ids begin with blanks: the first page
     * ends on such an id and F8 continues behind it; the second page begins with such an id and
     * F7 goes back from it onto the first ten with 'You have reached the top of the page...';
     * forward again the second page returns, an invalid key shows it once more, and F7 from
     * that page finds the first ten again. No transaction is shown twice or left out.
     */
    @TestTemplate
    void idsThatBeginWithABlankAreTheKeysThePagingKeysStartFrom(ScreenTestContext screen) {
        reseed(Cotrn00cConversation::fileWithBlanksInFrontOfIds);
        openList(screen);
        assertList(screen, "00000001", "", "");
        assertBlankLedTransactions(screen, 1, 10);
        assertRow(screen, 1, "00000000000001", "11/01/23", "Transaction number 1", "+00000001.01");
        assertRow(screen, 10, "000000000001000", "11/10/23", "Transaction number 10", "-00000010.10");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertBlankLedTransactions(screen, 11, 20);
        assertRow(screen, 1, "000000000001100", "11/11/23", "Transaction number 11", "+00000011.11");
        assertRow(screen, 3, "0000000000001300", "11/13/23", "Transaction number 13", "+00000013.13");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        assertBlankLedTransactions(screen, 21, 25);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "", "");
        assertBlankLedTransactions(screen, 11, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertBlankLedTransactions(screen, 1, 10);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertBlankLedTransactions(screen, 11, 20);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000002", "", INVALID_KEY);
        assertBlankLedTransactions(screen, 11, 20);

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertBlankLedTransactions(screen, 1, 10);
    }
}
