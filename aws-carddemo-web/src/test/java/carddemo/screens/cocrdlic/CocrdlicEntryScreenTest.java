package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the credit card list: transaction CCLI started with no communication
 * area and each first key, option 03 of the main menu, and the returns from the card view and
 * the card update. On every arrival the program makes its list state anew (COCRDLIC 0000-MAIN
 * 315-343), so each one ends on the first page with both filters empty.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicEntryScreenTest extends CocrdlicConversation {

    /**
     * Started with Enter and no communication area, with nobody signed on, the program lists
     * the first seven cards as page 1: filters empty, every selection field open, the
     * information line and no message. It asks for no sign-on. The conversation then goes on
     * as any other: Enter shows the page again.
     */
    @StartAt("CCLI")
    @TestTemplate
    void startedWithNothingCarriedOverTheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);

        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * Started with F7: the page number of a new list state is 1, so the first page is listed
     * with 'NO PREVIOUS PAGES TO DISPLAY' and without the information line. The Enter after it
     * shows the page with the information line and no message.
     */
    @StartAt(value = "CCLI", key = "F7")
    @TestTemplate
    void startedWithF7TheFirstPageSaysThereIsNoPreviousPage(ScreenTestContext screen) {
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();

        firstPage().on(screen);
    }

    /** Started with F19, which stands for F7: the same first page and message. */
    @StartAt(value = "CCLI", key = "F19")
    @TestTemplate
    void startedWithF19TheFirstPageSaysThereIsNoPreviousPage(ScreenTestContext screen) {
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * Started with F8: a new list state knows of no next page, so the key does not turn the
     * page. The first page is listed as page 1 with no message, and only the F8 after it shows
     * page 2.
     */
    @StartAt(value = "CCLI", key = "F8")
    @TestTemplate
    void startedWithF8TheFirstPageIsListedAsPageOne(ScreenTestContext screen) {
        firstPage().on(screen);

        screen.pressFunctionKey("F8");

        page("2").rows(cards(8, 14)).on(screen);
    }

    /** Started with F20, which stands for F8: the first page as page 1, no message. */
    @StartAt(value = "CCLI", key = "F20")
    @TestTemplate
    void startedWithF20TheFirstPageIsListedAsPageOne(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /**
     * Started with F5, a key the program has no use for: the key is taken for Enter and the
     * first page is listed with no message. There is no message for an invalid key.
     */
    @StartAt(value = "CCLI", key = "F5")
    @TestTemplate
    void startedWithF5TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);

        screen.pressFunctionKey("F8");

        page("2").rows(cards(8, 14)).on(screen);
    }

    /** Started with F1: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "F1")
    @TestTemplate
    void startedWithF1TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /** Started with F12: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "F12")
    @TestTemplate
    void startedWithF12TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /** Started with F24, which stands for F12: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "F24")
    @TestTemplate
    void startedWithF24TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /** Started with Clear: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "CLEAR")
    @TestTemplate
    void startedWithClearTheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);

        screen.pressFunctionKey("F7");

        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /** Started with PA1: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "PA1")
    @TestTemplate
    void startedWithPa1TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /** Started with PA2: taken for Enter, the first page with no message. */
    @StartAt(value = "CCLI", key = "PA2")
    @TestTemplate
    void startedWithPa2TheFirstPageIsListed(ScreenTestContext screen) {
        firstPage().on(screen);
    }

    /**
     * Started with F3: the communication area the program has just made names the program
     * itself as the caller, so F3 leaves at once for the main menu, which is shown with no
     * message to a terminal nobody signed on at. No card is listed first. Option 03 of that
     * menu then opens the list as for any user.
     */
    @StartAt(value = "CCLI", key = "F3")
    @TestTemplate
    void startedWithF3TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);

        screen.fillIn("OPTION", "03");
        screen.pressEnter();

        firstPage().on(screen);
    }

    /** Started with F15, which stands for F3: the main menu at once, with no message. */
    @StartAt(value = "CCLI", key = "F15")
    @TestTemplate
    void startedWithF15TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);
    }

    /**
     * F3 on the list that was started with nothing carried over leaves for the main menu as
     * well, whatever page is showing: the user id handed over is blank and the menu is shown
     * with no message.
     */
    @StartAt("CCLI")
    @TestTemplate
    void f3OnTheListStartedWithNothingCarriedOverLeavesForTheMainMenu(ScreenTestContext screen) {
        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * Option 03 of the main menu: the list arrives as page 1 with the first seven cards of the
     * file, whoever owns them; both filters empty and open, every selection field open, the
     * information line and no message. A regular user sees the cards of all accounts.
     */
    @TestTemplate
    void fromTheMainMenuTheFirstPageIsListed(ScreenTestContext screen) {
        openTheList(screen);

        firstPage().on(screen);
    }

    /**
     * An account and a card looked at before do not become filters. The user views a card from
     * the menu, returns to the menu and takes option 03: the list shows every card from the
     * first on, with both filters empty.
     */
    @TestTemplate
    void aCardViewedBeforeTheListIsNoFilter(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.fillIn("OPTION", "04");
        screen.pressEnter();
        screen.assertScreenId("COCRDSLC");
        screen.fillIn("ACCTSID", cardAt(21).account());
        screen.fillIn("CARDSID", cardAt(21).number());
        screen.pressEnter();
        assertCardView(screen, cardAt(21));
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "03");
        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * F3 on the card view that was opened from page 3 of the list: the list comes back as page
     * 1 with the first seven cards, not as the page it was left from.
     */
    @TestTemplate
    void backFromTheCardViewTheListStartsAtItsFirstPage(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        page("3").rows(cards(15, 21)).on(screen);
        select(screen, 2, "S");
        screen.pressEnter();
        assertCardView(screen, cardAt(16));

        screen.pressFunctionKey("F3");

        firstPage().on(screen);
    }

    /**
     * F15 on the card view that was opened from a filtered list: the list comes back without
     * the filter, as page 1 with all cards.
     */
    @TestTemplate
    void backFromTheCardViewTheFilterIsGone(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);
        select(screen, 1, "S");
        screen.pressEnter();
        assertCardView(screen, cardAt(8));

        screen.pressFunctionKey("F15");

        firstPage().on(screen);
    }

    /**
     * F3 on the card update that was opened from the list, nothing changed there: the list
     * comes back as page 1 with the first seven cards and both filters empty.
     */
    @TestTemplate
    void backFromTheCardUpdateTheListStartsAtItsFirstPage(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        select(screen, 4, "U");
        screen.pressEnter();
        assertCardUpdate(screen, cardAt(11));

        screen.pressFunctionKey("F3");

        firstPage().on(screen);
    }

    /**
     * Once the card update has saved a card it was given by the list, its next key leads back
     * here whatever it is. With Enter the list arrives as page 1, and the row of the card shows
     * the status that was saved.
     */
    @TestTemplate
    void afterASavedUpdateEnterLeadsBackToTheFirstPage(ScreenTestContext screen) {
        openTheList(screen);
        saveStatusNOfTheFirstCard(screen);

        screen.pressEnter();

        page("1").rows(cards(1, 7)).row(1, cardAt(1).withStatus("N")).on(screen);
    }

    /**
     * After a saved update a key the list has no use for, F2, leads back as Enter does: page 1,
     * no message, the saved status in the card's row.
     */
    @TestTemplate
    void afterASavedUpdateAnyOtherKeyLeadsBackToTheFirstPage(ScreenTestContext screen) {
        openTheList(screen);
        saveStatusNOfTheFirstCard(screen);

        screen.pressFunctionKey("F2");

        page("1").rows(cards(1, 7)).row(1, cardAt(1).withStatus("N")).on(screen);
    }

    /** After a saved update Clear leads back as Enter does: page 1, no message. */
    @TestTemplate
    void afterASavedUpdateClearLeadsBackToTheFirstPage(ScreenTestContext screen) {
        openTheList(screen);
        saveStatusNOfTheFirstCard(screen);

        Keys.clear(screen);

        page("1").rows(cards(1, 7)).row(1, cardAt(1).withStatus("N")).on(screen);
    }

    /**
     * After a saved update F7 keeps its meaning on arrival: the list state has just been made
     * anew with page number 1, so the first page arrives with 'NO PREVIOUS PAGES TO DISPLAY'
     * and without the information line.
     */
    @TestTemplate
    void afterASavedUpdateF7LeadsBackToTheFirstPageWithItsMessage(ScreenTestContext screen) {
        openTheList(screen);
        saveStatusNOfTheFirstCard(screen);

        screen.pressFunctionKey("F7");

        page("1").rows(cards(1, 7)).row(1, cardAt(1).withStatus("N"))
                .message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * After a saved update F8 does not turn a page on arrival: the new list state knows of no
     * next page, so the first page arrives as page 1 with no message, and the F8 after it
     * shows page 2.
     */
    @TestTemplate
    void afterASavedUpdateF8LeadsBackToTheFirstPageAsPageOne(ScreenTestContext screen) {
        openTheList(screen);
        saveStatusNOfTheFirstCard(screen);

        screen.pressFunctionKey("F8");

        page("1").rows(cards(1, 7)).row(1, cardAt(1).withStatus("N")).on(screen);

        screen.pressFunctionKey("F8");

        page("2").rows(cards(8, 14)).on(screen);
    }

    /**
     * Within the conversation nothing but the list state is kept from one key to the next: the
     * message of F7 on the first page is gone with the next Enter, and the information line is
     * back.
     */
    @TestTemplate
    void aMessageLastsForOneAnswer(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F7");
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();

        firstPage().on(screen);
    }

    /** From the list: U on the first row, the status changed to N on the card update, validated and saved. */
    private static void saveStatusNOfTheFirstCard(ScreenTestContext screen) {
        select(screen, 1, "U");
        screen.pressEnter();
        assertCardUpdate(screen, cardAt(1));
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.assertScreenId("COCRDUPC");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COCRDUPC");
    }
}
