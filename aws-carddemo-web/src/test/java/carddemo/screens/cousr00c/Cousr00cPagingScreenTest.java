package carddemo.screens.cousr00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Paging through the user file (COUSR00C PROCESS-PAGE-FORWARD and PROCESS-PAGE-BACKWARD): ten
 * users to a page, one read beyond the page to learn whether more follow, 'You have reached the
 * bottom of the page...' when the file ends within the page read and 'You have reached the top
 * of the page...' when its beginning is met, for files shorter than a page, of exactly one and
 * exactly two pages, and with a short last page, forward, back, and forward again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cPagingScreenTest extends Cousr00cConversation {

    /**
     * A list shorter than a page: three users in rows 1 to 3, rows 4 to 10 empty, page 1, and
     * 'You have reached the bottom of the page...'; F8 then has nowhere to go.
     */
    @TestTemplate
    void aListShorterThanAPageShowsItsRowsAndTheBottomMessage(ScreenTestContext screen) {
        reseed(usersOnFile(3));

        openList(screen);
        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", listOf(3)), ALREADY_AT_BOTTOM);
    }

    /** A file of a single user: one row, page 1, the bottom-of-list message. */
    @TestTemplate
    void aFileOfOneUserShowsOneRow(ScreenTestContext screen) {
        reseed(usersOnFile(1));

        openList(screen);

        assertList(screen, page("00000001", List.of("ADMIN001")), REACHED_BOTTOM);
    }

    /**
     * Exactly one page: ten users fill the rows and the read behind the tenth meets the end of
     * the file, so the full page carries 'You have reached the bottom of the page...'; F8 then
     * says 'You are already at the bottom of the page...' over the same ten rows.
     */
    @TestTemplate
    void exactlyOnePageShowsTheBottomMessageAlthoughThePageIsFull(ScreenTestContext screen) {
        reseed(usersOnFile(10));

        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_BOTTOM);
    }

    /**
     * One user more than a page: the first page has no message, F8 shows USER0010 alone as
     * page 2 with the bottom-of-list message, and F8 again says already at the bottom.
     */
    @TestTemplate
    void oneUserMoreThanAPageGivesASecondPageOfOneRow(ScreenTestContext screen) {
        reseed(usersOnFile(11));

        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), ALREADY_AT_BOTTOM);
    }

    /**
     * Exactly two pages: page 2 is full and carries the bottom-of-list message; F8 again stays
     * on page 2 and shows no empty third page.
     */
    @TestTemplate
    void exactlyTwoPagesEndOnAFullSecondPage(ScreenTestContext screen) {
        reseed(usersOnFile(20));

        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), ALREADY_AT_BOTTOM);
    }

    /**
     * Paging forward to a short last page clears the rows first: page 3 of 23 users shows
     * USER0020 to USER0022 and nothing in rows 4 to 10, not USER0013 to USER0019 left from
     * page 2.
     */
    @TestTemplate
    void aShortLastPageShowsNothingOfThePageBefore(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
    }

    /**
     * Four pages are counted one by one: 31 users end on page 00000004 with USER0030 alone.
     */
    @TestTemplate
    void fourPagesAreCountedOneByOne(ScreenTestContext screen) {
        reseed(usersOnFile(31));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 29)), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000004", users(30, 30)), REACHED_BOTTOM);
    }

    /**
     * Paging back to the first page meets the beginning of the file: the ten users in
     * ascending order from row 1, page 1, 'You have reached the top of the page...'; F7 again
     * says 'You are already at the top of the page...'.
     */
    @TestTemplate
    void pagingBackToTheFirstPageShowsTheTopMessage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_TOP);
    }

    /** The same from the full last page of exactly two pages: back on page 1 with the top-of-list message. */
    @TestTemplate
    void pagingBackFromTheSecondOfExactlyTwoPages(ScreenTestContext screen) {
        reseed(usersOnFile(20));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);
    }

    /**
     * Paging back to a page that is not the first: from page 3 the ten users of page 2, page
     * number 00000002, and no message; the bottom-of-list message of page 3 is gone.
     */
    @TestTemplate
    void pagingBackToAMiddlePageHasNoMessage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * Back, then forward again: from page 3, F7 and F7 lead to page 2 and page 1, F8 and F8 to
     * page 2 and page 3 again, each with the same users as before; nobody is repeated or left
     * out.
     */
    @TestTemplate
    void backAndForwardAgainShowTheSamePages(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
    }

    /**
     * Back from a last page of one row and forward to it again: page 2 comes back with all ten
     * rows filled and no message, and F8 shows USER0020 alone as page 3 once more.
     */
    @TestTemplate
    void backFromALastPageOfOneRowAndForwardAgain(ScreenTestContext screen) {
        reseed(usersOnFile(21));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 20)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 20)), REACHED_BOTTOM);
    }

    /**
     * On eleven users: back from the second page of one row to the first with the top-of-list
     * message, and forward to USER0010 alone again.
     */
    @TestTemplate
    void backFromASecondPageOfOneRowAndForwardAgain(ScreenTestContext screen) {
        reseed(usersOnFile(11));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), REACHED_BOTTOM);
    }

    /**
     * F7 at the top, then F8, on a list of exactly one page: F7 reads nothing but lets F8 read
     * on behind the last user shown, where nothing is. The ten rows are cleared and none is
     * filled, the page number stays 00000001, and the bottom-of-list message is shown; F8 again
     * says already at the bottom over the empty rows, and Enter lists the ten users again.
     */
    @TestTemplate
    void f7AtTheTopThenF8OnExactlyOnePageShowsAnEmptyPage(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), ALREADY_AT_BOTTOM);

        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * F7 at the top of a list shorter than a page reads nothing: the three rows and the page
     * number stay with 'You are already at the top of the page...', pressed once or twice, and
     * Enter then lists the three users again with the bottom-of-list message.
     */
    @TestTemplate
    void f7AtTheTopOfAShortListReadsNothing(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", listOf(3)), ALREADY_AT_TOP);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", listOf(3)), ALREADY_AT_TOP);

        screen.pressEnter();
        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);
    }

    /**
     * F7 at the top, then F8, on page 1 of a longer list: F8 shows page 2 as if F7 had not
     * been pressed.
     */
    @TestTemplate
    void f7AtTheTopThenF8OnALongerListShowsTheSecondPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * The last id is remembered only from a page whose tenth row was filled: after a search
     * that shows two users, F7 at the top and then F8 show the users behind USER0009, the last
     * row of the page before the search, as page 2, not anything behind USER0022.
     */
    @TestTemplate
    void afterAShortSearchPageF8ReadsOnBehindTheLastFullPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        search(screen, "USER0021");
        assertList(screen, page("00000001", users(21, 22)), REACHED_BOTTOM);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", users(21, 22)), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }
}
