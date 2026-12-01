package carddemo.screens.cocrdlic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the credit card list leads: the main menu with F3, the card view with S and the card
 * update with U (COCRDLIC 0000-MAIN 384-406 and 517-569), and what each of them is handed. The
 * card handed over is the one the selected row showed; the list reads no card again for it
 * and writes nothing.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicExitScreenTest extends CocrdlicConversation {

    /**
     * F3 leaves for the main menu, which is shown as on a first arrival: no message, nothing in
     * OPTION. The menu works on: option 03 opens the list again at its first page.
     */
    @TestTemplate
    void f3LeavesForTheMainMenu(ScreenTestContext screen) {
        openTheList(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "03");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * F3 from a later page with a filter in force leaves for the main menu just the same, and
     * the list opened again from the menu knows nothing of the page or the filter: page 1,
     * every card, both filters empty.
     */
    @TestTemplate
    void f3FromALaterPageWithAFilterLeavesForTheMainMenu(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();
        page("3").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "03");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * S on row 2 and Enter transfer to the card view, which receives the account and the card
     * number of that row and shows the card read with them. F3 there returns to the list.
     */
    @TestTemplate
    void sAndEnterHandTheRowsAccountAndCardToTheCardView(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");

        screen.pressEnter();
        assertCardView(screen, cardAt(2));

        screen.pressFunctionKey("F3");
        firstPage().on(screen);
    }

    /**
     * U on row 1 and Enter transfer to the card update, which receives the account and the
     * card number of that row and shows the card fetched for the update.
     */
    @TestTemplate
    void uAndEnterHandTheRowsAccountAndCardToTheCardUpdate(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 1, "U");

        screen.pressEnter();

        assertCardUpdate(screen, cardAt(1));
    }

    /**
     * A selection from the last page hands over the one card shown there, the fiftieth.
     */
    @TestTemplate
    void sOnTheLastPageOpensTheLastCard(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 7);
        select(screen, 1, "S");

        screen.pressEnter();

        assertCardView(screen, cardAt(50));
    }

    /**
     * A selection sent together with a changed filter transfers at once: the list is not read
     * again with the new filter, and the card handed over is the one in the selected row of
     * the page that was showing, not a card of the account typed.
     */
    @TestTemplate
    void aSelectionSentWithANewFilterOpensTheRowThatWasShowing(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        select(screen, 2, "S");

        screen.pressEnter();

        assertCardView(screen, cardAt(2));
    }

    /**
     * The same for the card update: a card filter typed beside U on row 6 does not change
     * which card is opened.
     */
    @TestTemplate
    void anUpdateSentWithANewFilterOpensTheRowThatWasShowing(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("CARDSID", "4859452612877065");
        select(screen, 6, "U");

        screen.pressEnter();

        assertCardUpdate(screen, cardAt(6));
    }

    /**
     * The card handed over is taken from the row as it was shown: the list does not read the
     * card again. S on the row of a card that was deleted after the page was shown still
     * transfers to the card view with that row's account and card number, and the card view
     * gives its own answer for a card it cannot find.
     */
    @TestTemplate
    void aCardDeletedSinceThePageWasShownIsStillHandedToTheCardView(ScreenTestContext screen) throws Exception {
        openTheList(screen);
        firstPage().on(screen);
        deleteCard(cardAt(2).number());
        select(screen, 2, "S");

        screen.pressEnter();

        screen.assertScreenId("COCRDSLC");
        assertEquals(cardAt(2).account(), typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals(cardAt(2).number(), typed(screen, "CARDSID"), "CARDSID");
        assertEquals("", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Did not find cards for this search condition", shown(screen, "ERRMSG"), "ERRMSG");
    }

    /**
     * U on the row of a card whose status was changed by someone else after the page was shown
     * hands over the row's numbers; the card update fetches the card as it is now.
     */
    @TestTemplate
    void aCardChangedSinceThePageWasShownIsHandedOverByItsNumbers(ScreenTestContext screen) throws Exception {
        openTheList(screen);
        firstPage().on(screen);
        setStatus(cardAt(3).number(), "N");
        select(screen, 3, "U");

        screen.pressEnter();

        assertCardUpdate(screen, cardAt(3).withStatus("N"));
    }

    /**
     * No record is written, rewritten or deleted by the list or by a transfer it starts: after
     * a conversation that pages, opens the card view, returns, opens the card update and
     * returns again, every record of every file is as the fixture wrote it.
     */
    @TestTemplate
    void transfersStartedFromTheListWriteNothing(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = DataDump.of(dataDir());
        openTheList(screen);
        screen.pressFunctionKey("F8");
        select(screen, 1, "S");
        screen.pressEnter();
        assertCardView(screen, cardAt(8));
        screen.pressFunctionKey("F3");
        firstPage().on(screen);
        select(screen, 7, "U");
        screen.pressEnter();
        assertCardUpdate(screen, cardAt(7));
        screen.pressFunctionKey("F3");
        firstPage().on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
        assertEquals(before, DataDump.of(dataDir()), "every record of every file is unchanged");
    }

    /**
     * After a return from the card view the communication area holds no user id, and F3 still
     * leads to the main menu, which is shown with no message.
     */
    @TestTemplate
    void f3AfterAReturnFromTheCardViewLeadsToTheMainMenu(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 1, "S");
        screen.pressEnter();
        assertCardView(screen, cardAt(1));
        screen.pressFunctionKey("F3");
        firstPage().on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * What F3 hands the main menu is seen on no screen: after F3 with a valid account filter in
     * force, the card view opened from the menu right afterward asks for an account and a
     * card and shows neither the filter nor a card.
     */
    @TestTemplate
    void theFilterInForceAtF3IsNotShownByTheCardViewOpenedFromTheMenu(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "04");
        screen.pressEnter();
        screen.assertScreenId("COCRDSLC");
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", typed(screen, "CARDSID"), "CARDSID");
        assertEquals("", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");
        screen.assertNoMessage();
    }
}
