package carddemo.screens.cotrn01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the transaction view hands control to (COTRN01C RETURN-TO-PREV-SCREEN and the RETURN at
 * the end of MAIN-PARA): F3 to the program that opened it, F5 to the transaction list, and back
 * to itself after every answer that shows the view. The program that opened the view and the
 * list's own position travel through the conversation untouched; the user is neither signed on
 * nor off by anything the view does.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cExitScreenTest extends Cotrn01cConversation {

    /** Signs on, opens the list and turns to its second page: the eleventh to the twentieth transaction. */
    private static void openSecondPageOfTheList(ScreenTestContext screen) {
        openList(screen);
        assertListFromTheFirstRecord(screen);
        screen.pressFunctionKey("F8");
        screen.assertScreenId("COTRN00C");
        assertEquals("00000002", shown(screen, "PAGENUM"), "PAGENUM");
        assertEquals(RECORD_14.id(), shown(screen, "TRNID04"), "id of row 4");
    }

    /**
     * F3 hands back to the main menu, which shows itself fresh and takes the next option for
     * the same signed-on user: after a fetch on the view and F3, option 01 opens Account View
     * with no sign-on asked again and nothing of the transaction carried along. The view signs
     * nobody off: the F3 that leaves the application is the menu's.
     */
    @TestTemplate
    void f3HandsBackToTheMainMenuWhichTakesTheNextOption(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        assertEquals("", shown(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        chooseView(screen);
        assertEmptyView(screen);
    }

    /**
     * F3 on a view opened from the list's second page hands the list back what it handed
     * over, and the list starts anew: with the fourteenth record selected on page 2 and the
     * first record fetched on the view since, F3 shows page '00000001' with the first ten
     * transactions, no message and no mark: neither page 2, nor the row selected, nor the
     * record viewed last.
     */
    @TestTemplate
    void f3OnAViewOpenedFromTheSecondPageShowsTheFirstPageOfTheList(ScreenTestContext screen) {
        openSecondPageOfTheList(screen);
        select(screen, 4);
        assertShows(screen, RECORD_14);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }

    /**
     * F5 on a view opened from the list's second page transfers to the list with F5 as the key
     * of the task: page '00000001' from the second transaction, no message. F3 on that list
     * leads to the main menu: the list does not return to the view.
     */
    @TestTemplate
    void f5OnAViewOpenedFromTheSecondPageShowsTheListFromItsSecondRecord(ScreenTestContext screen) {
        openSecondPageOfTheList(screen);
        select(screen, 4);
        assertShows(screen, RECORD_14);

        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Every answer that shows the view comes back to the view: opened from the menu, it stays
     * COTRN01C after an empty id, an id no record has, F4, an invalid key, Clear and a fetch,
     * each key answered as a key of the view and never as a first entry; the final F3 shows the
     * main menu.
     */
    @TestTemplate
    void everyAnswerComesBackToTheViewOpenedFromTheMenu(ScreenTestContext screen) {
        openView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);

        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The same for a view opened from the list: after the selection each key is a key of the
     * view. An emptied id is refused and the selected id is not put back; an id no record has
     * is not found and the selected record is not shown again; F4, an invalid key, Clear and a
     * fetch follow; the final F3 goes back to the list.
     */
    @TestTemplate
    void everyAnswerComesBackToTheViewOpenedFromTheList(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);

        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }

    /**
     * The view returns to whoever opened it last. Opened from the menu, left for the list with
     * F5 and opened again from the list by a selection, F3 goes back to the list, not to the
     * menu. Opened from the list and left for the list with F5, the list's own F3 leads to the
     * main menu.
     */
    @TestTemplate
    void theViewReturnsToWhoeverOpenedItLast(ScreenTestContext screen) {
        openView(screen);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        select(screen, 1);
        assertShows(screen, RECORD_2);

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        select(screen, 1);
        assertShows(screen, RECORD_1);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The list's position comes back to the list unchanged. On a file of exactly ten the list
     * shows all ten; the first is opened on the view and F5 leads back to the list, which
     * starts anew and shows the second to the tenth. Its F7 is refused, and its F8 is answered
     * from the last id the list held before the view was opened, the tenth: nothing follows
     * it, so the page is empty, page '00000001', with 'You have reached the bottom of the
     * page...'.
     */
    @TestTemplate
    void theListGetsItsPositionBackUnchanged(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openList(screen);
        assertList(screen, "00000001", "You have reached the bottom of the page...", List.of(
                id(1), id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9), id(10)));

        select(screen, 1);
        assertShows(screen, purchaseShown(id(1), "Transaction number 1", "+00000001.00"));

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "You have reached the bottom of the page...", List.of(
                id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9), id(10)));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "You are already at the top of the page...", List.of(
                id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9), id(10)));

        screen.pressFunctionKey("F8");
        assertList(screen, "00000001", "You have reached the bottom of the page...", List.of());
    }

    /**
     * F5 on a view the menu opened shows the list from the top of the file, whatever the file
     * holds: on a file of exactly ten the list shows the second to the tenth in nine rows with
     * 'You have reached the bottom of the page...', page '00000001', and its F7 is refused with
     * 'You are already at the top of the page...' over the same nine rows.
     */
    @TestTemplate
    void f5OnAViewOpenedFromTheMenuShowsAFileOfTenFromItsSecondRecord(ScreenTestContext screen) {
        reseed(data -> fileOf(data, 10));
        openView(screen);
        assertEmptyView(screen);

        screen.pressFunctionKey("F5");
        assertList(screen, "00000001", "You have reached the bottom of the page...", List.of(
                id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9), id(10)));

        screen.pressFunctionKey("F7");
        assertList(screen, "00000001", "You are already at the top of the page...", List.of(
                id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9), id(10)));
    }

    /**
     * The view neither signs a user on nor off: through a fetch, an id no record has, an
     * invalid key, Clear, F5 to the list, a selection back to the view, F3 to the list and F3
     * to the menu the same user stays signed on, and the menu at the end is the fresh main menu
     * and opens the view once more.
     */
    @TestTemplate
    void theUserStaysSignedOnThroughTheViewAndTheList(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);
        screen.pressFunctionKey("F6");
        assertRefused(screen, NO_SUCH_ID, INVALID_KEY);
        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        select(screen, 2);
        assertShows(screen, RECORD_3);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }
}
