package carddemo.screens.cotrn01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the transaction view (COTRN01C MAIN-PARA): started with no communication
 * area it hands over to the sign-on program before it looks at the key; handed one by the main
 * menu it shows an empty screen and judges nothing; handed one by the transaction list it
 * fetches the transaction selected there; and once the screen is shown every key is answered
 * from what the id field holds at that moment.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cEntryScreenTest extends Cotrn01cConversation {

    /**
     * The view's transaction started with nothing carried over never shows the view: the
     * sign-on screen appears with 'Please enter User ID ...', the sign-on program's answer to
     * Enter. Nobody is signed on. A user who signs on there is on the main menu, not on the
     * view, and reaches the view by option 7, where a transaction is then fetched.
     */
    @StartAt("CT01")
    @TestTemplate
    void startedWithNothingCarriedOverTheViewHandsOverToSignOn(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen with 'Please enter User ID ...' and no view; the Enter is not the view's
     * own, so no 'Tran ID can NOT be empty...' is shown. On the view the user then reaches,
     * Enter with nothing typed gets that refusal.
     */
    @StartAt(value = "CT01", key = "ENTER")
    @TestTemplate
    void startedWithEnterFromAClearScreenTheViewHandsOverToSignOn(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        openView(screen);
        assertEmptyView(screen);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * Started with F3 and nothing carried over, the view does not answer the key itself: its
     * F3 would show the main menu, but the transfer to the sign-on program is made before the
     * key is looked at, and the sign-on program answers the F3 of the task with 'Thank you for
     * using CardDemo application...' on an otherwise empty screen. No view, no menu and no
     * sign-on screen is shown.
     */
    @StartAt(value = "CT01", key = "F3")
    @TestTemplate
    void startedWithF3TheSignOffTextIsShown(ScreenTestContext screen) {
        assertSignOffText(screen);
    }

    /**
     * Started with F4 and nothing carried over, nothing is cleared and no view is shown: the
     * sign-on program answers the key with its own 'Invalid key pressed. Please see below...'.
     * On the view the user then reaches, F4 is the view's key and clears a fetched transaction.
     */
    @StartAt(value = "CT01", key = "F4")
    @TestTemplate
    void startedWithF4TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);
    }

    /**
     * Started with F5 and nothing carried over, the list is not opened: the sign-on screen
     * with 'Invalid key pressed. Please see below...'. On the view the user then reaches, F5 is
     * the view's key and opens the transaction list.
     */
    @StartAt(value = "CT01", key = "F5")
    @TestTemplate
    void startedWithF5TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        assertEmptyView(screen);

        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
    }

    /**
     * Started with F6 and nothing carried over: the invalid-key message is the sign-on
     * screen's, under CC00 and COSGN00C. On the view reached afterward F6 gets the view's own
     * invalid-key answer, under CT01 and COTRN01C.
     */
    @StartAt(value = "CT01", key = "F6")
    @TestTemplate
    void startedWithF6TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        assertEmptyView(screen);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);
    }

    /**
     * Started with Clear and nothing carried over: the sign-on screen with 'Invalid key
     * pressed. Please see below...'. On the view reached afterward Clear is the view's invalid
     * key and empties the screen of a fetched transaction and of its id.
     */
    @StartAt(value = "CT01", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);

        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA1 and nothing carried over: the sign-on screen with 'Invalid key pressed.
     * Please see below...'. On the view reached afterward PA1 is the view's invalid key: the
     * message, the id field empty and no transaction.
     */
    @StartAt(value = "CT01", key = "PA1")
    @TestTemplate
    void startedWithPa1TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        Keys.pa1(screen);
        assertRefused(screen, "", INVALID_KEY);
    }

    /**
     * Started with PA2 and nothing carried over: the sign-on screen with 'Invalid key pressed.
     * Please see below...'. On the view reached afterward PA2 is the view's invalid key: the
     * message, the id field empty and no transaction.
     */
    @StartAt(value = "CT01", key = "PA2")
    @TestTemplate
    void startedWithPa2TheSignOnScreenAnswersAnInvalidKey(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openView(screen);
        fetch(screen, RECORD_300.id());
        assertShows(screen, RECORD_300);

        Keys.pa2(screen);
        assertRefused(screen, "", INVALID_KEY);
    }

    /**
     * Option 7 of the main menu shows the empty view: transaction CT01, program COTRN01C, the
     * two titles, date and time, an empty id field that can be typed into, the thirteen detail
     * fields blank and protected, and no message. The Enter pressed on the menu is not an
     * Enter on the view: the empty id is not judged, so no 'Tran ID can NOT be empty...', and
     * the '07' typed there is not an id.
     */
    @TestTemplate
    void optionSevenOfTheMainMenuShowsTheEmptyView(ScreenTestContext screen) {
        openView(screen);

        assertEmptyView(screen);
    }

    /**
     * The menu hands over no transaction: after the first record was fetched and F3 led back
     * to the menu, option 7 shows the empty view again, with no id and nothing of that record.
     * F3 from there leads to the main menu.
     */
    @TestTemplate
    void theTransactionFetchedBeforeIsNotShownOnTheNextArrival(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * A transaction selected on the list is forgotten once the user has gone back to the menu:
     * the third record opened from the list, F3 to the list, F3 to the menu, option 7 shows the
     * empty view, not '0000000006292564' and none of its fields; F3 from there leads to the
     * main menu, not to the list.
     */
    @TestTemplate
    void theTransactionSelectedBeforeIsNotShownWhenTheMenuOpensTheView(ScreenTestContext screen) {
        openViewFromList(screen, 3);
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

    /**
     * The view is the same for every user the sign-on program sends to the main menu: a user
     * whose stored type is 'X' gets the empty view, a fetched transaction and the way back to
     * the menu exactly as USER0001 does.
     */
    @TestTemplate
    void theViewIsTheSameWhateverTheTypeOfTheUser(ScreenTestContext screen) {
        reseed(data -> {
            sampleFile(data);
            data.add(ScreenData.File.USRSEC, user("TYPEX001", "X"));
        });
        signOn(screen, "TYPEX001");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * 'S' beside the third row of the list opens the view with that transaction fetched: the
     * id in the id field, which can still be typed into, all thirteen detail fields and no
     * message. A lower-case 's' beside the second row opens the second record in the same way.
     */
    @TestTemplate
    void sBesideARowOfTheListOpensTheViewWithThatTransaction(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        screen.fillIn("SEL0002", "s");
        screen.pressEnter();
        assertShows(screen, RECORD_2);
    }

    /**
     * A transaction deleted while the list showed it is reported on the view, not on the list:
     * 'S' beside its row opens the view with 'Transaction ID NOT found...', the selected id in
     * the id field and no detail; the record that is third on file by then is not shown. F3
     * goes back to the list, which no longer has the record.
     */
    @TestTemplate
    void aTransactionDeletedBeforeItIsSelectedIsNotFoundOnTheView(ScreenTestContext screen) {
        openList(screen);
        assertListFromTheFirstRecord(screen);
        deleteTransaction(RECORD_3.id());

        select(screen, 3);
        assertRefused(screen, RECORD_3.id(), NOT_FOUND);

        screen.pressFunctionKey("F3");
        assertList(screen, "00000001", "", List.of(
                "0000000000683580", "0000000001774260", "0000000009101861", "0000000010142252", "0000000010229018",
                "0000000016259484", "0000000017874199", "0000000019065428", "0000000021711604", "0000000025430891"));
    }

    /**
     * Each Enter is a new lookup by what the id field holds then; the transaction on the
     * screen is not remembered. The first record fetched, its id overtyped with the second
     * record's, Enter shows the second record with nothing left of the first; Enter again shows
     * the second record again. No message at any step.
     */
    @TestTemplate
    void everyEnterIsANewLookupByWhatTheIdFieldHolds(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);

        screen.pressEnter();
        assertShows(screen, RECORD_2);
    }

    /**
     * The view opens for a terminal nobody signed on at, when a communication area comes with
     * the transfer: Account View started with F3 and nothing carried over ends on the main
     * menu, and option 7 there shows the empty view, not the sign-on screen. A transaction is
     * fetched, F3 shows the main menu again, and F5 on the view opens the list.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void theViewOpensForATerminalNobodySignedOnAt(ScreenTestContext screen) {
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        chooseView(screen);
        assertEmptyView(screen);
        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
    }

    /**
     * For a terminal nobody signed on at the view answers its keys as for any user: an empty
     * id is refused, an id no record has is not found, and F3 leads back to the main menu.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void theViewAnswersATerminalNobodySignedOnAtLikeAnyUser(ScreenTestContext screen) {
        assertFreshMenu(screen);
        chooseView(screen);
        assertEmptyView(screen);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }
}
