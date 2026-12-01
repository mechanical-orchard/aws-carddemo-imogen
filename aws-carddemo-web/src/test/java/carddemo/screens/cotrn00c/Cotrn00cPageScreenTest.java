package carddemo.screens.cotrn00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.ClockAt;
import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the transaction list looks like from one answer to the next (COTRN00C
 * SEND-TRNLST-SCREEN, POPULATE-HEADER-INFO, POPULATE-TRAN-DATA): protection and visibility
 * never change, a message belongs to one answer, each kind of answer keeps or clears its own
 * part of the page, a row shows id, date, description and amount in fixed forms, and the
 * program writes nothing.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cPageScreenTest extends Cotrn00cConversation {

    /**
     * Protection is the same in every state: the search field and the ten selection fields can
     * be typed into, the selection field of a blank row included, and no other field can; what
     * is typed stays visible. Walked through a short page, 'Tran ID must be Numeric ...', the
     * bottom message over an invalid mark, an invalid key, the two paging refusals and Clear.
     */
    @TestTemplate
    void protectionIsTheSameInEveryState(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 3));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertTransactions(screen, 1, 3);

        screen.fillIn("TRNIDIN", "ABC");
        mark(screen, 9, "Q");
        screen.pressEnter();
        assertList(screen, "00000001", "ABC", NOT_NUMERIC);
        assertMarks(screen, "        Q ");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "ABC", INVALID_KEY);
        assertMarks(screen, "        Q ");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "ABC", ALREADY_AT_TOP);
        assertMarks(screen, "        Q ");

        screen.clearField("TRNIDIN");
        mark(screen, 2, "X");
        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertMarks(screen, " X      Q ");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertMarks(screen, " X      Q ");

        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * A message is shown once and alone: 'Tran ID must be Numeric ...'; then nothing, once the
     * field is blanked; 'You are already at the top of the page...'; nothing on the second
     * page; 'Invalid key pressed. Please see below...'; nothing on the third page. Each answer
     * has the header of that moment.
     */
    @TestTemplate
    void aMessageIsShownOnceAndAlone(ScreenTestContext screen) {
        openList(screen);

        search(screen, "ABC");
        assertList(screen, "00000001", "ABC", NOT_NUMERIC);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertList(screen, "00000001", "", "");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000002", "", INVALID_KEY);

        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertSampleRecords(screen, 21, 30);
    }

    /**
     * What is kept and what is cleared when the page comes back. On the second page 'S' in the
     * seventh row and '12AB' in the search field: an invalid key keeps everything; F7 shows the
     * first page and keeps the mark and the search field; F8 shows the second page, keeps the
     * mark and empties the search field; with the mark blanked, a refused 'ZZ' keeps the rows of
     * the second page and the 'ZZ'; Clear empties everything.
     */
    @TestTemplate
    void eachAnswerKeepsOrClearsItsOwnPartOfThePage(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        mark(screen, 7, "S");
        screen.fillIn("TRNIDIN", "12AB");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000002", "12AB", INVALID_KEY);
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, "      S   ");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "12AB", REACHED_TOP);
        assertSampleRecords(screen, 1, 10);
        assertMarks(screen, "      S   ");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertSampleRecords(screen, 11, 20);
        assertMarks(screen, "      S   ");

        mark(screen, 7, " ");
        search(screen, "ZZ");
        assertList(screen, "00000002", "ZZ", NOT_NUMERIC);
        assertSampleRecords(screen, 11, 20);
        assertNoMarks(screen);

        Keys.clear(screen);
        assertList(screen, "", "", INVALID_KEY);
        assertIds(screen, List.of());
        assertNoMarks(screen);
    }

    /**
     * The two paging refusals are written over the page that is there. 'ABC' typed in the
     * search field and erased to the end of the field, then F7 on the first page: 'You are
     * already at the top of the page...', the rows and page number unchanged and the search
     * field empty; nothing brings the 'ABC' back. The same with F8 on the last page.
     */
    @TestTemplate
    void aRefusedPagingKeyLeavesAnErasedSearchFieldEmpty(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openList(screen);
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        screen.fillIn("TRNIDIN", "ABC");
        Keys.eraseEof(screen, "TRNIDIN");

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        assertTransactions(screen, 1, 10);

        screen.pressEnter();
        assertList(screen, "00000001", "", REACHED_BOTTOM);
        screen.fillIn("TRNIDIN", "ABC");
        Keys.eraseEof(screen, "TRNIDIN");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
        assertTransactions(screen, 1, 10);
    }

    /**
     * The header shows the moment of the answer: at 23:59:30 on 31 December 2024 the date is
     * '12/31/24' and the time '23:59:30', on the list as it arrives and on the answer to an
     * invalid key. The dates in the rows are those of the transactions and do not move with the
     * clock.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theHeaderShowsTheDateAndTimeOfTheAnswer(ScreenTestContext screen) {
        openList(screen);
        assertListAt(screen, "12/31/24", "23:59:30", "00000001", "", "");
        assertSampleRecords(screen, 1, 10);
        assertRow(screen, 1, "0000000000683580", "06/10/22", "Purchase at Abshire-Lowe", "+00000504.77");

        screen.pressFunctionKey("F5");
        assertListAt(screen, "12/31/24", "23:59:30", "00000001", "", INVALID_KEY);
        assertSampleRecords(screen, 1, 10);
    }

    /**
     * The amount is shown with its sign, eight digits before the point with leading zeros and
     * two after it: zero as '+00000000.00', one cent, minus one cent, 1234.50 and its negative,
     * and the largest and smallest amount of eight digits. A stored amount of nine digits before
     * the point loses its highest digit without notice; a negative one whose other digits are
     * all zero keeps its minus sign.
     */
    @TestTemplate
    void anAmountIsShownWithItsSignAndEightDigits(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT, amount(1, "0.00"));
            data.add(ScreenData.File.TRANSACT, amount(2, "0.01"));
            data.add(ScreenData.File.TRANSACT, amount(3, "-0.01"));
            data.add(ScreenData.File.TRANSACT, amount(4, "1234.50"));
            data.add(ScreenData.File.TRANSACT, amount(5, "-1234.50"));
            data.add(ScreenData.File.TRANSACT, amount(6, "99999999.99"));
            data.add(ScreenData.File.TRANSACT, amount(7, "-99999999.99"));
            data.add(ScreenData.File.TRANSACT, amount(8, "123456789.12"));
            data.add(ScreenData.File.TRANSACT, amount(9, "999999999.99"));
            data.add(ScreenData.File.TRANSACT, amount(10, "-123456789.12"));
            data.add(ScreenData.File.TRANSACT, amount(11, "-100000000.00"));
            data.add(ScreenData.File.TRANSACT, amount(12, "100000000.00"));
        });

        openList(screen);

        assertList(screen, "00000001", "", "");
        assertIds(screen, ids(1, 10));
        shows(screen, "TAMT001", "+00000000.00");
        shows(screen, "TAMT002", "+00000000.01");
        shows(screen, "TAMT003", "-00000000.01");
        shows(screen, "TAMT004", "+00001234.50");
        shows(screen, "TAMT005", "-00001234.50");
        shows(screen, "TAMT006", "+99999999.99");
        shows(screen, "TAMT007", "-99999999.99");
        shows(screen, "TAMT008", "+23456789.12");
        shows(screen, "TAMT009", "+99999999.99");
        shows(screen, "TAMT010", "-23456789.12");

        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", REACHED_BOTTOM);
        assertIds(screen, ids(11, 12));
        shows(screen, "TAMT001", "-00000000.00");
        shows(screen, "TAMT002", "+00000000.00");
    }

    private static byte[] amount(int k, String amount) {
        return transaction(id(k), "Amount " + amount, amount, "2023-11-01 10:15:30.000000");
    }

    /**
     * The date of a row is made of the year's last two digits, the month and the day of the
     * origin timestamp, as MM/DD/YY, and nothing checks that they form a date: the last second
     * of 1999, the first of 2000, a timestamp that holds a date and no time, and a month 13 with
     * a day 45. The description is cut to its first 26 characters without a mark: one of
     * exactly 26 is shown whole, one of 27 loses its last character, one of 100 shows its first
     * 26; lower case and punctuation are shown as stored, and a blank description shows a blank
     * field.
     */
    @TestTemplate
    void datesAndDescriptionsAreShownInTheirStoredForms(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT, transaction(id(1), "Return item at Nitzsche, Nicolas and Lowe",
                    "1.00", "2022-06-10 19:27:53.000000"));
            data.add(ScreenData.File.TRANSACT, transaction(id(2), "Exactly twenty-six letters",
                    "1.00", "1999-12-31 23:59:59.999999"));
            data.add(ScreenData.File.TRANSACT, transaction(id(3), "Exactly twenty-seven letter",
                    "1.00", "2000-01-01 00:00:00.000000"));
            data.add(ScreenData.File.TRANSACT, transaction(id(4), "A description that fills all one hundred "
                    + "characters of the field, up to the very last position: X", "1.00", "2024-01-15"));
            data.add(ScreenData.File.TRANSACT, transaction(id(5), "lower case & marks: #1!",
                    "1.00", "2024-13-45 00:00:00.000000"));
            data.add(ScreenData.File.TRANSACT, transaction(id(6), "", "1.00", "2023-02-28 12:00:00.000000"));
        });

        openList(screen);

        assertList(screen, "00000001", "", REACHED_BOTTOM);
        assertRow(screen, 1, id(1), "06/10/22", "Return item at Nitzsche, N", "+00000001.00");
        assertRow(screen, 2, id(2), "12/31/99", "Exactly twenty-six letters", "+00000001.00");
        assertRow(screen, 3, id(3), "01/01/00", "Exactly twenty-seven lette", "+00000001.00");
        assertRow(screen, 4, id(4), "01/15/24", "A description that fills a", "+00000001.00");
        assertRow(screen, 5, id(5), "13/45/24", "lower case & marks: #1!", "+00000001.00");
        assertRow(screen, 6, id(6), "02/28/23", "", "+00000001.00");
        assertBlankRow(screen, 7);
    }

    /**
     * The list writes nothing: after paging to the end of a file and back, a search, the two
     * refusals, an invalid selection, an invalid key, a transaction opened and the return from
     * it, Clear and F3, every record of every data file is byte for byte what it was.
     */
    @TestTemplate
    void aConversationOnTheListChangesNoRecord(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 25));
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", REACHED_BOTTOM);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F7");
        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", REACHED_TOP);
        screen.pressFunctionKey("F7");
        search(screen, id(14));
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 14, 23);
        search(screen, "ABC");
        screen.clearField("TRNIDIN");
        mark(screen, 2, "X");
        screen.pressEnter();
        assertList(screen, "00000001", "", INVALID_SELECTION);
        screen.pressFunctionKey("F5");
        mark(screen, 2, "S");
        screen.pressEnter();
        assertViewShowsTransaction(screen, 2);
        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 2, 11);
        Keys.clear(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * The list neither signs a user on nor off: through paging, a transaction opened, the
     * return with F5, F3 to the menu, the list opened again and F3 once more, the user stays
     * signed on; the menu at the end is the fresh main menu and takes an option.
     */
    @TestTemplate
    void theUserStaysSignedOnThroughTheListTheViewAndTheMenu(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        mark(screen, 1, "S");
        screen.pressEnter();
        assertViewShows(screen, "0000000025430891");

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 2, 11);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "06");
        screen.pressEnter();
        assertFirstSamplePage(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "07");
        screen.pressEnter();
        assertEmptyView(screen);
    }
}
