package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The search field of the transaction list (COTRN00C PROCESS-ENTER-KEY, TRNIDIN): empty or
 * blank it is no search; sixteen digits start the list at the first id equal or greater; any
 * other content is refused with 'Tran ID must be Numeric ...' and shown again as typed. The
 * field has no justification in the map, so a short value is not filled with zeros.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cSearchScreenTest extends Cotrn00cConversation {

    /**
     * Spaces in the search field are no search and are not refused: one space typed on the
     * second page, Enter, shows page '00000001' from the first record with no message, and so
     * do sixteen spaces.
     */
    @TestTemplate
    void spacesInTheSearchFieldAreNoSearch(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        search(screen, " ");
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        search(screen, "                ");
        assertFirstSamplePage(screen);
    }

    /**
     * A search id typed and then blanked is no search: sixteen digits overtyped with spaces,
     * and sixteen digits erased to the end of the field, each list from the first record with
     * no message. After 'Tran ID must be Numeric ...' the refused text overtyped with spaces is
     * gone as well: the list from the first record, no message.
     */
    @TestTemplate
    void aSearchIdTypedAndBlankedIsNoSearch(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "0000000058866561");
        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        screen.fillIn("TRNIDIN", "0000000058866561");
        Keys.eraseEof(screen, "TRNIDIN");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        search(screen, "ABC");
        assertList(screen, "00000001", "ABC", NOT_NUMERIC);
        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertFirstSamplePage(screen);
    }

    /**
     * Sixteen digits that are the id of a transaction start the list at that transaction, on
     * page '00000001' wherever it lies in the file, and the search field is emptied: the id of
     * the eleventh transaction shows the eleventh to the twentieth.
     */
    @TestTemplate
    void sixteenDigitsOfATransactionStartTheListThere(ScreenTestContext screen) {
        openList(screen);

        search(screen, "0000000025430891");

        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 11, 20);
        assertNoMarks(screen);
    }

    /**
     * Sixteen digits that are no transaction's id start the list at the next higher id, with
     * no message: one below the eleventh id shows the eleventh to the twentieth transaction,
     * one above the first id the second to the eleventh.
     */
    @TestTemplate
    void sixteenDigitsOfNoTransactionStartAtTheNextHigherId(ScreenTestContext screen) {
        openList(screen);

        search(screen, "0000000025430890");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 11, 20);

        search(screen, "0000000000683581");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 2, 11);
    }

    /**
     * Sixteen zeros, and sixteen digits below the lowest id on file, are accepted and start
     * the list at the first transaction, as an empty field does.
     */
    @TestTemplate
    void sixteenDigitsBelowTheLowestIdStartAtTheFirstTransaction(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");

        search(screen, "0000000000000000");
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F8");
        search(screen, "0000000000000001");
        assertFirstSamplePage(screen);
    }

    /**
     * Fewer than sixteen digits are refused, not filled with zeros: '1', '683580' (the digits
     * of the first id without its leading zeros) and fifteen digits each get 'Tran ID must be
     * Numeric ...' with the field shown as typed and the rows and page number as before the key.
     */
    @TestTemplate
    void fewerThanSixteenDigitsAreRefused(ScreenTestContext screen) {
        openList(screen);

        for (String typed : List.of("1", "683580", "000000000068358", "000000002543089")) {
            search(screen, typed);
            assertList(screen, "00000001", typed, NOT_NUMERIC);
            assertSampleRecords(screen, 1, 10);
            assertNoMarks(screen);
        }
    }

    /**
     * A letter anywhere makes the search id not numeric: 'ABC', 'abc', sixteen characters of
     * text, and sixteen characters with one letter at the end, at the start or in the middle
     * are each refused with 'Tran ID must be Numeric ...' and shown exactly as typed, lower
     * case staying lower case.
     */
    @TestTemplate
    void aLetterInTheSearchIdIsRefused(ScreenTestContext screen) {
        openList(screen);

        for (String typed : List.of("ABC", "abc", "TRANSACTION00001", "000000000068358A", "A000000000683580",
                "00000000X0683580")) {
            search(screen, typed);
            assertList(screen, "00000001", typed, NOT_NUMERIC);
            assertSampleRecords(screen, 1, 10);
        }
    }

    /**
     * A sign, a mark or a space among the digits makes the search id not numeric: a leading or
     * trailing minus, a plus, a decimal point, '.50', '$600', '600', '-1', '1,000', a leading
     * space and a space inside are each refused with 'Tran ID must be Numeric ...' and shown as
     * typed, the leading space included.
     */
    @TestTemplate
    void aSignAMarkOrASpaceAmongTheDigitsIsRefused(ScreenTestContext screen) {
        openList(screen);

        for (String typed : List.of("-000000000683580", "+000000000683580", "000000000683580-", "0000000006835.80",
                ".50", "$600", "600", "-1", "1,000", " 000000000683580", "00000000 0683580", " 00000000068358")) {
            search(screen, typed);
            assertList(screen, "00000001", typed, NOT_NUMERIC);
            assertSampleRecords(screen, 1, 10);
        }
    }

    /**
     * What the refusal leaves behind: on the second page 'ABC' gets 'Tran ID must be Numeric
     * ...' with the rows and the number of the second page and the list not read again; Enter
     * with nothing touched gets the same answer again; the field replaced by the sixteen digits
     * of the first id lists from the first transaction on page '00000001' with no message.
     */
    @TestTemplate
    void aRefusedSearchLeavesThePageAndIsRefusedAgainUntilTheFieldChanges(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");

        search(screen, "ABC");
        assertList(screen, "00000002", "ABC", NOT_NUMERIC);
        assertSampleRecords(screen, 11, 20);
        assertNoMarks(screen);

        screen.pressEnter();
        assertList(screen, "00000002", "ABC", NOT_NUMERIC);
        assertSampleRecords(screen, 11, 20);

        search(screen, "0000000000683580");
        assertFirstSamplePage(screen);
    }

    /**
     * The search field is read with Enter only. On the second page 'ABC' with F8 shows the
     * third page and empties the field; 'ABC' with F7 shows the second page and keeps it; with
     * an invalid key it is kept beside the message; and the id of a transaction far down the
     * file typed before F8 is not searched: the third page follows the second.
     */
    @TestTemplate
    void theSearchFieldIsReadWithEnterOnly(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");

        screen.fillIn("TRNIDIN", "ABC");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);

        screen.fillIn("TRNIDIN", "ABC");
        screen.pressFunctionKey("F7");
        assertList(screen, "00000002", "ABC", "");
        assertSampleRecords(screen, 11, 20);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000002", "ABC", INVALID_KEY);
        assertSampleRecords(screen, 11, 20);

        screen.fillIn("TRNIDIN", "0000000957864065");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
    }
}
