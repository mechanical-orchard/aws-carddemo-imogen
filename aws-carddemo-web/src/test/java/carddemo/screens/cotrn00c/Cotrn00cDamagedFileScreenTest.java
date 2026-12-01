package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * A read that fails in the middle of a browse (COTRN00C READNEXT-TRANSACT-FILE and
 * READPREV-TRANSACT-FILE, WHEN OTHER): the list says 'Unable to lookup transaction...' and
 * shows what it had read until then. The file holds sixty transactions; while a page is shown
 * the block that holds the twenty-first to the thirtieth becomes unreadable, so a browse reads
 * normally up to the twentieth, or down to the thirty-first, and fails at the next read.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cDamagedFileScreenTest extends Cotrn00cConversation {

    private static final int FIRST_UNREADABLE = 21;
    private static final int LAST_UNREADABLE = 30;

    /**
     * A read that fails inside the fill of a page: the search starts at the eighteenth
     * transaction, three are read, and the fourth read fails. The three rows are shown above
     * seven blank rows as page '00000001', with 'Unable to lookup transaction...' and an empty
     * search field; paging forward is off, so F8 is refused over that page. With the file
     * readable again Enter lists from the first transaction.
     */
    @TestTemplate
    void aReadThatFailsInsideTheFillShowsTheRowsReadSoFar(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 1, 10);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, id(18));
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertTransactions(screen, 18, 20);

            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
            assertTransactions(screen, 18, 20);
        } finally {
            restoreTransactionFile(intact);
        }
        screen.pressEnter();
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 1, 10);
    }

    /**
     * A read that fails behind a full page: the search starts at the eleventh transaction, ten
     * fill the rows, the page number becomes '00000001', and the read that looks for an
     * eleventh row fails. The ten rows are shown with 'Unable to lookup transaction...' and an
     * empty search field, and F8 is refused although transactions follow. F7 on that page is
     * refused too and lets F8 read on: with the file readable again it shows the ten
     * transactions behind the twentieth as page '00000002'.
     */
    @TestTemplate
    void aReadThatFailsBehindAFullPageShowsThePageAndTurnsPagingForwardOff(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, id(11));
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertTransactions(screen, 11, 20);

            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
            assertTransactions(screen, 11, 20);

            screen.pressFunctionKey("F7");
            assertList(screen, "00000001", "", ALREADY_AT_TOP);
            assertTransactions(screen, 11, 20);
        } finally {
            restoreTransactionFile(intact);
        }
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 21, 30);
    }

    /**
     * F8 whose first read of the fill fails: the transaction of the last row is read and not
     * shown, the rows are cleared, and the read of the next transaction fails. All ten rows are
     * blank, the page number stays '00000001' because no row was filled, the typed search id is
     * emptied, and the message is 'Unable to lookup transaction...'; F8 again is refused over
     * the blank rows. With the file readable again F7 and F8 show the page behind the row that
     * was last.
     */
    @TestTemplate
    void f8WhoseFirstReadOfTheFillFailsShowsAnEmptyPageWithItsNumberUnchanged(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        search(screen, id(11));
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 11, 20);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.fillIn("TRNIDIN", "ABC");
            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertIds(screen, List.of());

            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", ALREADY_AT_BOTTOM);
            assertIds(screen, List.of());
        } finally {
            restoreTransactionFile(intact);
        }
        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "", ALREADY_AT_TOP);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 21, 30);
    }

    /**
     * A browse that cannot start because the record it would start on cannot be read: the
     * search id names an unreadable transaction, the start answers with a response that is
     * neither normal nor "not found", and the list says 'Unable to lookup transaction...' over
     * the page as it came back, the search id kept and the page number not moved. The page
     * counter was set back all the same: F7 is refused. With the file readable again Enter
     * lists from that transaction.
     */
    @TestTemplate
    void aSearchThatCannotStartOnAnUnreadableTransactionKeepsThePageAndTheSearchId(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 11, 20);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, id(25));
            assertList(screen, "00000002", id(25), UNABLE_TO_LOOKUP);
            assertTransactions(screen, 11, 20);

            screen.pressFunctionKey("F7");
            assertList(screen, "00000002", id(25), ALREADY_AT_TOP);
            assertTransactions(screen, 11, 20);
        } finally {
            restoreTransactionFile(intact);
        }
        screen.pressEnter();
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 25, 34);
    }

    /**
     * F8 when the transaction of the last row is gone and the next one cannot be read: the
     * browse cannot start, 'Unable to lookup transaction...' is shown over the page as it was,
     * and paging forward stays on: a second F8 gets the same answer, not the refusal. With the
     * file readable again F8 starts at the twenty-first transaction, which the read meant for
     * the row already shown takes, and shows the ten behind it as page '00000002'.
     */
    @TestTemplate
    void f8ThatCannotStartOnAnUnreadableTransactionLeavesPagingForwardOn(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        search(screen, id(11));
        assertList(screen, "00000001", "", "");
        assertTransactions(screen, 11, 20);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            deleteTransactions(ids(20, 20));
            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertTransactions(screen, 11, 20);

            screen.pressFunctionKey("F8");
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertTransactions(screen, 11, 20);
        } finally {
            restoreTransactionFile(intact);
        }
        deleteTransactions(ids(20, 20));
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 22, 31);
    }

    /**
     * A read backward that fails inside the fill: the second page begins with the thirty-fourth
     * transaction, three are read backward into rows 10, 9 and 8, and the next read fails. Rows
     * 1 to 7 are blank, the page number is unchanged, the typed search id is kept, and the
     * message is 'Unable to lookup transaction...'. Row 10 was filled, so F8 reads on behind the
     * thirty-third and counts the page number up to '00000003' for the transactions of the
     * second page.
     */
    @TestTemplate
    void aReadBackwardThatFailsInsideTheFillShowsTheRowsReadFromTheBottomUp(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        search(screen, id(24));
        assertTransactions(screen, 24, 33);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 34, 43);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.fillIn("TRNIDIN", "ABC");
            screen.pressFunctionKey("F7");
            assertList(screen, "00000002", "ABC", UNABLE_TO_LOOKUP);
            assertTransactionsFromRow(screen, 8, 31, 33);

            screen.pressFunctionKey("F8");
            assertList(screen, "00000003", "", "");
            assertTransactions(screen, 34, 43);
        } finally {
            restoreTransactionFile(intact);
        }
    }

    /**
     * F7 whose first read of the fill fails: the transaction of the first row is read and not
     * shown, the rows are cleared, and the read of the one before it fails. All ten rows are
     * blank, the page number is unchanged and the message is 'Unable to lookup
     * transaction...'; F7 again gives the same answer, and F8 reads on behind the row that was
     * last and counts the page number up.
     */
    @TestTemplate
    void f7WhoseFirstReadOfTheFillFailsShowsAnEmptyPageWithItsNumberUnchanged(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        search(screen, id(21));
        assertTransactions(screen, 21, 30);
        screen.pressFunctionKey("F8");
        assertList(screen, "00000002", "", "");
        assertTransactions(screen, 31, 40);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.pressFunctionKey("F7");
            assertList(screen, "00000002", "", UNABLE_TO_LOOKUP);
            assertIds(screen, List.of());

            screen.pressFunctionKey("F7");
            assertList(screen, "00000002", "", UNABLE_TO_LOOKUP);
            assertIds(screen, List.of());

            screen.pressFunctionKey("F8");
            assertList(screen, "00000003", "", "");
            assertTransactions(screen, 41, 50);
        } finally {
            restoreTransactionFile(intact);
        }
    }

    /**
     * A read backward that fails behind ten filled rows: the third page begins with the
     * forty-first transaction, the ten before it fill the rows, and the read that looks for one
     * more fails. The ten rows are shown with 'Unable to lookup transaction...' and the page
     * number is set to '00000001', not lowered by one: F7 again is refused, and F8 shows the
     * transactions behind the fortieth as page '00000002'.
     */
    @TestTemplate
    void aReadBackwardThatFailsBehindTenRowsShowsThemAsPageOne(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 60));
        openList(screen);
        search(screen, id(21));
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, "00000003", "", "");
        assertTransactions(screen, 41, 50);
        byte[] intact = damageTransactions(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.pressFunctionKey("F7");
            assertList(screen, "00000001", "", UNABLE_TO_LOOKUP);
            assertTransactions(screen, 31, 40);

            screen.pressFunctionKey("F7");
            assertList(screen, "00000001", "", ALREADY_AT_TOP);
            assertTransactions(screen, 31, 40);

            screen.pressFunctionKey("F8");
            assertList(screen, "00000002", "", "");
            assertTransactions(screen, 41, 50);
        } finally {
            restoreTransactionFile(intact);
        }
    }
}
