package carddemo.screens.cotrn01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the transaction view (COTRN01C MAIN-PARA, EVALUATE EIBAID): Enter fetches the
 * transaction whose id the id field holds, F3 goes back to the program that opened the view,
 * F4 clears the screen, F5 opens the transaction list, and every other key, Clear and the PA
 * keys included, gets 'Invalid key pressed. Please see below...'. Only an Enter that finds a
 * record fills the thirteen detail fields; every other answer shows them blank.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cKeysScreenTest extends Cotrn01cConversation {

    /**
     * Enter with the id of the first record on the empty view fetches it: the id stays in the
     * id field, the thirteen detail fields show the record, and there is no message, because
     * the program has no text for a transaction that was found.
     */
    @TestTemplate
    void enterWithATransactionIdShowsTheTransaction(ScreenTestContext screen) {
        openView(screen);
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());

        assertShows(screen, RECORD_1);
    }

    /**
     * Enter with another id while a transaction is shown replaces every detail field: after
     * the third record, the first record shows 'North Enoshaven' and '72112' with nothing left
     * of the longer 'North Makenziemouth' and '78487-7965'.
     */
    @TestTemplate
    void enterWithAnotherIdReplacesEveryDetailField(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_3.id());
        assertShows(screen, RECORD_3);

        fetch(screen, RECORD_1.id());

        assertShows(screen, RECORD_1);
    }

    /**
     * Enter with nothing changed reads the record again and shows what the file holds at that
     * moment. Unchanged, the first record is shown again. Rewritten by someone else in the
     * meantime, it is shown with the new description and the new amount, -1.50, and no word
     * about the change. Deleted in the meantime, it is 'Transaction ID NOT found...' with the
     * id kept and the detail fields blank. The record is held by nobody while it is on the
     * screen: both changes go through at once.
     */
    @TestTemplate
    void enterWithNothingChangedReadsTheRecordAgain(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressEnter();
        assertShows(screen, RECORD_1);

        rewriteTransaction(purchase(RECORD_1.id(), "Changed while it was shown", "-1.50"));
        screen.pressEnter();
        assertShows(screen, purchaseShown(RECORD_1.id(), "Changed while it was shown", "-00000001.50"));

        deleteTransaction(RECORD_1.id());
        screen.pressEnter();
        assertRefused(screen, RECORD_1.id(), NOT_FOUND);
    }

    /**
     * Enter with the id field empty is refused with 'Tran ID can NOT be empty...' and nothing
     * is looked up: on the empty view, and while the first record is shown and its id has been
     * overtyped with spaces. There the transaction that was on the screen is gone as well: all
     * thirteen detail fields are blank although no other record was read.
     */
    @TestTemplate
    void enterWithAnEmptyIdIsRefusedAndShowsNoTransaction(ScreenTestContext screen) {
        openView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * Enter with an id no record has gets 'Transaction ID NOT found...' with the id kept: on
     * the empty view, and while the first record is shown, whose thirteen fields are then
     * blank. An Enter with the first record's id after either refusal shows that record with no
     * message.
     */
    @TestTemplate
    void enterWithAnIdNoRecordHasIsNotFound(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
    }

    /**
     * F3 on a view opened from the main menu shows the main menu as an arrival does, with
     * nothing in the option field and no message, whatever the view showed: nothing, a fetched
     * transaction, an id typed and not sent, or a refusal. The id field is not judged and the
     * menu does not take the F3 as its own key: the user stays signed on and option 7 opens
     * the empty view again.
     */
    @TestTemplate
    void f3OnAViewOpenedFromTheMenuShowsTheMainMenu(ScreenTestContext screen) {
        openView(screen);
        assertEmptyView(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        screen.fillIn("TRNIDIN", "ABC");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);
    }

    /**
     * F3 on a view opened from the list goes back to the list, which arrives as on a first
     * entry and skips no record: page '00000001' with the first ten transactions, no message,
     * no row marked and an empty search field. That is so right after the selection, after
     * another transaction was fetched on the view, whose id is not used as a search id, and
     * after an invalid key.
     */
    @TestTemplate
    void f3OnAViewOpenedFromTheListShowsTheListFromItsFirstRecord(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        select(screen, 3);
        fetch(screen, RECORD_300.id());
        assertShows(screen, RECORD_300);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        select(screen, 3);
        screen.pressFunctionKey("F6");
        assertRefused(screen, RECORD_3.id(), INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }

    /**
     * F4 while a transaction is shown clears the screen: the id field and all thirteen detail
     * fields are blank and there is no message, F4 having none of its own. Nothing was looked
     * up or judged: an Enter with nothing typed then gets 'Tran ID can NOT be empty...', and
     * the id typed again fetches the record again.
     */
    @TestTemplate
    void f4ClearsTheTransactionAndItsId(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
    }

    /**
     * F4 clears the id and the message in every other state too: on the empty view, over an id
     * typed and not sent, after 'Transaction ID NOT found...', after 'Tran ID can NOT be
     * empty...' and after 'Invalid key pressed. Please see below...'. Each time the empty view
     * is shown: the typed 'ABC' and the refused id are gone and no message is left. F3 then
     * leads to the main menu as before.
     */
    @TestTemplate
    void f4ClearsTheIdAndTheMessageInEveryState(ScreenTestContext screen) {
        openView(screen);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.fillIn("TRNIDIN", "ABC");
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * F4 does not change where F3 leads: a view opened from the list and cleared with F4 shows
     * the empty view, and F3 from there goes back to the list, not to the menu. The cleared
     * view is not opened anew either: the transaction selected on the list does not come back.
     */
    @TestTemplate
    void f4OnAViewOpenedFromTheListKeepsTheWayBackToTheList(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }

    /**
     * F5 on a view opened from the list transfers to the list, which starts anew with F5 as
     * the key of the task: page '00000001', no message, no row marked, and the second to the
     * eleventh transaction in its rows, the first one read and not shown. The list does not
     * answer the F5 as an invalid key of its own and does not come back to the row the view was
     * opened from.
     */
    @TestTemplate
    void f5OnAViewOpenedFromTheListShowsTheListWithoutItsFirstRecord(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        screen.pressFunctionKey("F5");

        assertListFromTheSecondRecord(screen);
    }

    /**
     * F5 on a view opened from the main menu makes the same transfer in every state: on the
     * empty view, with a transaction shown, with an id typed and not sent, and after 'Tran ID
     * can NOT be empty...'. Each time the list shows page '00000001' from the second
     * transaction with an empty search field: the id typed or shown on the view is no search
     * id, so the list does not start at '0000000032979555'. F3 on that list leads to the main
     * menu.
     */
    @TestTemplate
    void f5OnAViewOpenedFromTheMenuShowsTheListInEveryState(ScreenTestContext screen) {
        openView(screen);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        screen.fillIn("TRNIDIN", RECORD_14.id());
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
    }

    /**
     * Presses each key while the first record is shown: the answer is 'Invalid key pressed.
     * Please see below...' with the id still in the id field and all thirteen detail fields
     * blank, and Enter then fetches the record again with no message.
     */
    private static void assertInvalidKeysWhileATransactionIsShown(ScreenTestContext screen, List<String> keys) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        for (String key : keys) {
            screen.pressFunctionKey(key);
            assertRefused(screen, RECORD_1.id(), INVALID_KEY);

            screen.pressEnter();
            assertShows(screen, RECORD_1);
        }
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * F1, F2 and F6 to F12 while a transaction is shown are invalid keys: each gets 'Invalid
     * key pressed. Please see below...' with the id kept and the thirteen detail fields blank,
     * because the screen comes back as it was received and the detail fields are not received.
     * Enter then shows the record again; F7 and F8 page nothing and F12 does not leave the
     * screen. F3 at the end still leads to the main menu.
     */
    @TestTemplate
    void theOtherFunctionKeysUpToF12AreInvalidKeys(ScreenTestContext screen) {
        assertInvalidKeysWhileATransactionIsShown(screen,
                List.of("F1", "F2", "F6", "F7", "F8", "F9", "F10", "F11", "F12"));
    }

    /**
     * F13 to F24 while a transaction is shown are invalid keys as well: F15, F16 and F17 are
     * not taken for F3, F4 and F5, so nothing is left, cleared or browsed.
     */
    @TestTemplate
    void theFunctionKeysFromF13ToF24AreInvalidKeys(ScreenTestContext screen) {
        assertInvalidKeysWhileATransactionIsShown(screen, List.of(
                "F13", "F14", "F15", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24"));
    }

    /**
     * An invalid key in the other states replaces whatever message was shown and gives the id
     * field back exactly as the terminal sent it, typed or not, valid or not, and looks
     * nothing up: on the empty view; with 'abc 12' typed and not sent, lower case and inner
     * space kept; after 'Transaction ID NOT found...'; after 'Tran ID can NOT be empty...';
     * twice in a row; and with the first record's id typed and not sent, which is not fetched.
     */
    @TestTemplate
    void anInvalidKeyGivesTheIdFieldBackAsItWasSent(ScreenTestContext screen) {
        openView(screen);
        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);

        screen.fillIn("TRNIDIN", "abc 12");
        screen.pressFunctionKey("F6");
        assertRefused(screen, "abc 12", INVALID_KEY);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);
        screen.pressFunctionKey("F7");
        assertRefused(screen, NO_SUCH_ID, INVALID_KEY);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
        screen.pressFunctionKey("F8");
        assertRefused(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);

        screen.fillIn("TRNIDIN", RECORD_1.id());
        screen.pressFunctionKey("F12");
        assertRefused(screen, RECORD_1.id(), INVALID_KEY);
    }

    /**
     * Clear while a transaction is shown: the terminal sends no field, so the view comes back
     * with 'Invalid key pressed. Please see below...', the id field empty and the thirteen
     * detail fields blank. The conversation is untouched: an Enter with nothing typed gets
     * 'Tran ID can NOT be empty...' and F3 leads to the main menu as before.
     */
    @TestTemplate
    void clearEmptiesTheScreenAndIsAnInvalidKey(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * PA1 and PA2 on a view opened from the list are answered as Clear is: 'Invalid key
     * pressed. Please see below...', the selected id gone from the id field and no detail. F3
     * afterward still goes back to the list.
     */
    @TestTemplate
    void pa1AndPa2EmptyTheScreenAndAreInvalidKeys(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        Keys.pa1(screen);
        assertRefused(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        select(screen, 3);
        assertShows(screen, RECORD_3);

        Keys.pa2(screen);
        assertRefused(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }
}
