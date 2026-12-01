package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The selection fields of the transaction list (COTRN00C PROCESS-ENTER-KEY, SEL0001 to
 * SEL0010): the first marked row decides; 'S' or 's' beside a transaction opens the transaction
 * view for the id that row shows; any other character beside a transaction gets 'Invalid
 * selection. Valid value is S' on the list read again; a mark beside a row that shows nothing
 * is ignored.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cSelectionScreenTest extends Cotrn00cConversation {

    /** Marks one row of the first page with 'S' and presses Enter: the view shows the transaction of that row. */
    private static void selectRowOfTheFirstPage(ScreenTestContext screen, int row) {
        openList(screen);
        assertFirstSamplePage(screen);
        mark(screen, row, "S");
        screen.pressEnter();
        assertViewShows(screen, SAMPLE.get(row - 1));
    }

    /**
     * 'S' beside the first row opens the transaction view for 0000000000683580 with that
     * record's card number, description and amount.
     */
    @TestTemplate
    void sBesideTheFirstRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 1);

        shows(screen, "TRNID", "0000000000683580");
        shows(screen, "TDESC", "Purchase at Abshire-Lowe");
        shows(screen, "TRNAMT", "+00000504.77");
    }

    /**
     * 'S' beside the second row opens the transaction view for 0000000001774260, a return with
     * a negative amount.
     */
    @TestTemplate
    void sBesideTheSecondRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 2);

        shows(screen, "TRNID", "0000000001774260");
        shows(screen, "TDESC", "Return item at Nitzsche, Nicolas and Lowe");
        shows(screen, "TRNAMT", "-00000919.00");
    }

    /** 'S' beside the third row opens the transaction view for 0000000006292564. */
    @TestTemplate
    void sBesideTheThirdRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 3);

        shows(screen, "TRNID", "0000000006292564");
    }

    /** 'S' beside the fourth row opens the transaction view for 0000000009101861. */
    @TestTemplate
    void sBesideTheFourthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 4);

        shows(screen, "TRNID", "0000000009101861");
    }

    /** 'S' beside the fifth row opens the transaction view for 0000000010142252. */
    @TestTemplate
    void sBesideTheFifthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 5);

        shows(screen, "TRNID", "0000000010142252");
    }

    /** 'S' beside the sixth row opens the transaction view for 0000000010229018. */
    @TestTemplate
    void sBesideTheSixthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 6);

        shows(screen, "TRNID", "0000000010229018");
    }

    /** 'S' beside the seventh row opens the transaction view for 0000000016259484. */
    @TestTemplate
    void sBesideTheSeventhRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 7);

        shows(screen, "TRNID", "0000000016259484");
    }

    /** 'S' beside the eighth row opens the transaction view for 0000000017874199. */
    @TestTemplate
    void sBesideTheEighthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 8);

        shows(screen, "TRNID", "0000000017874199");
    }

    /** 'S' beside the ninth row opens the transaction view for 0000000019065428. */
    @TestTemplate
    void sBesideTheNinthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 9);

        shows(screen, "TRNID", "0000000019065428");
    }

    /** 'S' beside the tenth row opens the transaction view for 0000000021711604. */
    @TestTemplate
    void sBesideTheTenthRowOpensItsTransaction(ScreenTestContext screen) {
        selectRowOfTheFirstPage(screen, 10);

        shows(screen, "TRNID", "0000000021711604");
    }

    /**
     * A mark beside a row that shows no transaction is ignored: on a list of three, 'S' in the
     * fifth row and Enter shows the list again with its three rows and the short list's 'You
     * have reached the bottom of the page...', the view is not opened and the mark is still
     * there; an 'X' in the same place gets the same answer and no 'Invalid selection. Valid
     * value is S'.
     */
    @TestTemplate
    void aMarkBesideARowThatShowsNothingIsIgnored(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);

        mark(screen, 5, "S");
        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        assertMarks(screen, "    S     ");

        mark(screen, 5, "X");
        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        assertMarks(screen, "    X     ");
    }

    /**
     * With 'S' beside a row that shows nothing and 'S' beside the second of three transactions,
     * the second row is the first marked one and its transaction is opened.
     */
    @TestTemplate
    void aMarkedRowWithATransactionAboveAMarkedBlankRowIsOpened(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        mark(screen, 10, "S");
        mark(screen, 2, "S");

        screen.pressEnter();

        assertViewShowsTransaction(screen, 2);
    }

    /**
     * A lower-case 's' selects like 'S': beside the second row it opens the view for
     * 0000000001774260.
     */
    @TestTemplate
    void aLowerCaseSSelects(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "s");

        screen.pressEnter();

        assertViewShows(screen, "0000000001774260");
        shows(screen, "TRNAMT", "-00000919.00");
    }

    /**
     * Any other character beside a transaction is refused on the list read again from the first
     * record: 'X' in the third row of the second page gets 'Invalid selection. Valid value is
     * S' on page '00000001', the 'X' still in the third row, now beside the third transaction,
     * and no view. Enter with nothing touched gets the same answer again. '1', 'D', 'U', '?',
     * '/' and a lower-case 'x', each typed there on the second page, are refused the same way.
     * The mark overtyped with a space gives the plain list.
     */
    @TestTemplate
    void anyOtherCharacterBesideATransactionIsAnInvalidSelection(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        mark(screen, 3, "X");
        screen.pressEnter();
        assertList(screen, "00000001", "", INVALID_SELECTION);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "  X       ");

        screen.pressEnter();
        assertList(screen, "00000001", "", INVALID_SELECTION);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "  X       ");

        for (String character : List.of("1", "D", "U", "?", "/", "x")) {
            screen.pressFunctionKey("F8");
            assertList(screen, "00000002", "", "");
            mark(screen, 3, character);
            screen.pressEnter();
            assertList(screen, "00000001", "", INVALID_SELECTION);
            assertSampleRecords(screen, 1, 10);
            assertMarks(screen, "  " + character + "       ");
        }

        mark(screen, 3, " ");
        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * On a list of three the invalid selection is not reported: the list read again meets the
     * end of the file, and 'You have reached the bottom of the page...' is the message shown,
     * with the three rows and the 'X' still in the second row.
     */
    @TestTemplate
    void onAShortListTheBottomMessageReplacesTheInvalidSelection(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        mark(screen, 2, "X");

        screen.pressEnter();

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);
        assertMarks(screen, " X        ");
    }

    /**
     * On a list of exactly ten the invalid selection is not reported either: the look-ahead
     * after the tenth row meets the end of the file and 'You have reached the bottom of the
     * page...' is shown, the 'X' still in the second row.
     */
    @TestTemplate
    void onAListOfExactlyTenTheBottomMessageReplacesTheInvalidSelection(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openList(screen);
        mark(screen, 2, "X");

        screen.pressEnter();

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 10);
        assertMarks(screen, " X        ");
    }

    /**
     * An invalid selection together with a search id above the highest on file: the message
     * shown is 'You are at the top of the page...', not the one about the selection; the 'X' is
     * still in the second row.
     */
    @TestTemplate
    void nothingFoundReplacesTheInvalidSelection(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "X");

        search(screen, "9999999999999999");

        screen.assertScreenId("COTRN00C");
        shows(screen, "ERRMSG", NOTHING_FOUND);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, " X        ");
    }

    /**
     * Of several marked rows the first from the top decides and the others are not looked at:
     * 'S' in the second and the fifth row opens the second row's transaction; 'S' in the fourth
     * row and 'X' in the ninth opens the fourth row's, and the 'X' is not refused.
     */
    @TestTemplate
    void ofSeveralMarkedRowsTheFirstDecides(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "S");
        mark(screen, 5, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000001774260");

        screen.pressFunctionKey("F3");
        assertFirstSamplePage(screen);
        mark(screen, 4, "S");
        mark(screen, 9, "X");
        screen.pressEnter();
        assertViewShows(screen, "0000000009101861");
    }

    /**
     * The first marked row decides also when its mark is invalid: 'X' in the second row and 'S'
     * in the fifth gets 'Invalid selection. Valid value is S' on the list read again; the fifth
     * row's transaction is not opened and both marks are still in their fields.
     */
    @TestTemplate
    void theFirstMarkedRowDecidesAlsoWhenItsMarkIsInvalid(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "X");
        mark(screen, 5, "S");

        screen.pressEnter();

        assertList(screen, "00000001", "", INVALID_SELECTION);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, " X  S     ");
    }

    /**
     * A valid selection is acted on before the search field is looked at: 'S' in the third row
     * with 'ABC' in the search field opens the third row's transaction and no 'Tran ID must be
     * Numeric ...' is given; with the id of another transaction in the search field it opens the
     * third row's transaction as well, and nothing is searched.
     */
    @TestTemplate
    void aValidSelectionIsActedOnBeforeTheSearchField(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 3, "S");
        screen.fillIn("TRNIDIN", "ABC");
        screen.pressEnter();
        assertViewShows(screen, "0000000006292564");

        screen.pressFunctionKey("F3");
        assertFirstSamplePage(screen);
        mark(screen, 3, "S");
        screen.fillIn("TRNIDIN", "0000000957864065");
        screen.pressEnter();
        assertViewShows(screen, "0000000006292564");
    }

    /**
     * An invalid selection together with a numeric search id: 'Invalid selection. Valid value
     * is S' on the list started at the search id, the search field emptied and the 'X' still in
     * the second row.
     */
    @TestTemplate
    void anInvalidSelectionWithANumericSearchIdListsFromThatId(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "X");

        search(screen, "0000000025430891");

        assertList(screen, "00000001", "", INVALID_SELECTION);
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, " X        ");
    }

    /**
     * An invalid selection together with a search id that is not numeric: the message shown is
     * 'Tran ID must be Numeric ...'; rows and page number are as before the key, the 'X' is
     * still in the second row and 'ABC' in the search field.
     */
    @TestTemplate
    void anInvalidSelectionWithANonNumericSearchIdGetsTheNumericMessage(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        mark(screen, 2, "X");

        search(screen, "ABC");

        assertList(screen, "00000002", "ABC", NOT_NUMERIC);
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, " X        ");
    }

    /**
     * The forms of a selection field that are no mark: untouched, a space typed into it, 'S'
     * typed and overtyped with a space, and 'S' typed and erased to the end of the field. Each
     * with Enter shows the plain list from the first record: no transfer, no message, the field
     * blank.
     */
    @TestTemplate
    void aSelectionFieldLeftBlankIsNoMark(ScreenTestContext screen) {
        openList(screen);

        screen.pressEnter();
        assertFirstSamplePage(screen);

        mark(screen, 3, " ");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        mark(screen, 3, "S");
        mark(screen, 3, " ");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        mark(screen, 3, "S");
        Keys.eraseEof(screen, "SEL0003");
        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * A mark outlives the paging keys and stays in its row position. 'S' in the third row and
     * F8: the second page with the 'S' still in the third row, now beside the thirteenth
     * transaction, and no transfer. Enter then opens the thirteenth transaction, the one the row
     * shows on the page the key was pressed on.
     */
    @TestTemplate
    void aMarkOutlivesF8AndTheNextEnterActsOnTheRowAsShown(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 3, "S");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, "  S       ");

        screen.pressEnter();
        assertViewShows(screen, "0000000030755266");
    }

    /**
     * A mark outlives F7 and the refusals as well: 'S' typed in the third row of the second
     * page and F7 shows the first page with the 'S' beside the third transaction; a second F7
     * is refused with the mark still there; Enter then opens the third transaction.
     */
    @TestTemplate
    void aMarkOutlivesF7AndARefusedF7(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        mark(screen, 3, "S");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "  S       ");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertMarks(screen, "  S       ");

        screen.pressEnter();
        assertViewShows(screen, "0000000006292564");
    }

    /**
     * The id handed over is the one the page shows in the marked row; the file is not read
     * again. With the third transaction deleted after the page was shown, 'S' in the third row
     * opens the view for the id the row showed, where the view answers 'Transaction ID NOT
     * found...'; it is not opened for the transaction that is third on file by then.
     */
    @TestTemplate
    void theIdHandedOverIsTheOneThePageShowsAlsoWhenTheRecordIsGone(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);
        deleteTransactions(List.of("0000000006292564"));
        mark(screen, 3, "S");

        screen.pressEnter();

        screen.assertScreenId("COTRN01C");
        shows(screen, "TRNIDIN", "0000000006292564");
        shows(screen, "TRNID", "");
        shows(screen, "ERRMSG", "Transaction ID NOT found...");
    }

    /**
     * With a transaction added below the first id after the page was shown, so that every row
     * of the file has moved down by one, 'S' in the third row still opens the transaction the
     * page shows there.
     */
    @TestTemplate
    void theIdHandedOverIsTheOneThePageShowsAlsoWhenTheFileHasGrown(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);
        addTransaction(transaction("0000000000000005", "Added below the first", "12.00",
                "2023-11-05 10:15:30.000000"));
        mark(screen, 3, "S");

        screen.pressEnter();

        assertViewShows(screen, "0000000006292564");
    }

    /**
     * A selection hands over the id of the marked row and leaves the place in the list as it
     * is: 'S' in the fourth row of the second page opens the view for 0000000032979555 with that
     * transaction's details.
     */
    @TestTemplate
    void aSelectionOnTheSecondPageHandsOverTheIdOfItsRow(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        mark(screen, 4, "S");

        screen.pressEnter();

        assertViewShows(screen, "0000000032979555");
        shows(screen, "TDESC", "Purchase at Treutel-Leffler");
        shows(screen, "TRNAMT", "+00000029.44");
        shows(screen, "CARDNUM", "6509230362553816");
    }

    /**
     * 'S' beside an id that begins with blanks opens the transaction view for exactly that id,
     * blanks included: the view shows the id with its blanks in its search field and the
     * record stored under it. On a file of 25 whose first twelve ids begin with blanks: the
     * first row, whose id begins with two blanks, opens transaction number 1; back on the list
     * and one page on, the second row, whose id begins with one blank, opens transaction
     * number 12.
     */
    @TestTemplate
    void sBesideAnIdThatBeginsWithABlankOpensThatTransaction(ScreenTestContext screen) {
        reseed(Cotrn00cConversation::fileWithBlanksInFrontOfIds);
        openList(screen);
        assertList(screen, "00000001", "", "");
        assertBlankLedTransactions(screen, 1, 10);
        mark(screen, 1, "S");

        screen.pressEnter();

        screen.assertScreenId("COTRN01C");
        showsAsTyped(screen, "TRNIDIN", "  00000000000001");
        shows(screen, "ERRMSG", "");
        shows(screen, "TDESC", "Transaction number 1");
        shows(screen, "TRNAMT", "+00000001.01");
        shows(screen, "CARDNUM", "4111000000000011");

        screen.pressFunctionKey("F3");
        assertList(screen, "00000001", "", "");
        assertBlankLedTransactions(screen, 1, 10);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertBlankLedTransactions(screen, 11, 20);
        mark(screen, 2, "S");

        screen.pressEnter();

        screen.assertScreenId("COTRN01C");
        showsAsTyped(screen, "TRNIDIN", " 000000000001200");
        shows(screen, "ERRMSG", "");
        shows(screen, "TDESC", "Transaction number 12");
        shows(screen, "TRNAMT", "-00000012.12");
    }
}
