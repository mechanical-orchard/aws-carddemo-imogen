package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Every key of the credit card list, on the fifty cards of the fixture: Enter, F8 and F7 at
 * both ends of the list and back and forth, F3, the keys the program takes for Enter, the keys
 * F13 to F24 that stand for F1 to F12, and Clear, PA1 and PA2 (COCRDLIC 0000-MAIN 370-582,
 * 1400-SETUP-MESSAGE, CSSTRPFY).
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicKeysScreenTest extends CocrdlicConversation {

    /**
     * Enter with nothing typed shows the page again, read anew from its first card: on page 1
     * and on page 3 the same seven cards, the same page number, the information line and no
     * message.
     */
    @TestTemplate
    void enterWithNothingTypedShowsThePageAgain(ScreenTestContext screen) {
        openTheList(screen);

        screen.pressEnter();
        firstPage().on(screen);

        pageForward(screen, 2);
        page("3").rows(cards(15, 21)).on(screen);

        screen.pressEnter();
        page("3").rows(cards(15, 21)).on(screen);
    }

    /**
     * F8 turns to the next page: the seven cards behind the last one shown, the page number one
     * higher, the selection fields blank and open, no message. Twice from the first page: cards
     * 8 to 14 as page 2, cards 15 to 21 as page 3.
     */
    @TestTemplate
    void f8ShowsTheNextSevenCards(ScreenTestContext screen) {
        openTheList(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F8");
        page("3").rows(cards(15, 21)).on(screen);
    }

    /**
     * F8 onto the last page: the fiftieth card alone as page 8, the six rows below it empty
     * with their selection fields closed, 'NO MORE RECORDS TO SHOW' and the information line.
     */
    @TestTemplate
    void f8OntoTheLastPageSaysThereAreNoMoreRecords(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 6);
        page("7").rows(cards(43, 49)).on(screen);

        screen.pressFunctionKey("F8");

        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * F8 again on the last page stays there and answers 'NO MORE PAGES TO DISPLAY', without the
     * information line; so does every further F8.
     */
    @TestTemplate
    void f8OnTheLastPageSaysThereAreNoMorePages(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(screen);
    }

    /**
     * Enter on the last page shows it again with 'NO MORE RECORDS TO SHOW' and forgets that the
     * last page had been announced: the F8 after it says 'NO MORE RECORDS TO SHOW' once more,
     * with the information line, and only the F8 after that 'NO MORE PAGES TO DISPLAY'.
     */
    @TestTemplate
    void anyKeyButF8ForgetsThatTheLastPageWasAnnounced(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 8);
        page("8").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressEnter();
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(screen);
    }

    /**
     * F7 on the first page shows it again with 'NO PREVIOUS PAGES TO DISPLAY' and without the
     * information line; the selection fields stay open.
     */
    @TestTemplate
    void f7OnTheFirstPageSaysThereIsNoPreviousPage(ScreenTestContext screen) {
        openTheList(screen);

        screen.pressFunctionKey("F7");

        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * F7 on page 3 shows page 2: the seven cards before the first one shown, in ascending
     * order, with the information line and no message.
     */
    @TestTemplate
    void f7ShowsTheSevenCardsBefore(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        page("3").rows(cards(15, 21)).on(screen);

        screen.pressFunctionKey("F7");

        page("2").rows(cards(8, 14)).on(screen);
    }

    /**
     * F7 from page 2 arrives on page 1 already saying 'NO PREVIOUS PAGES TO DISPLAY', without
     * the information line: the message is chosen once the page number is 1 again.
     */
    @TestTemplate
    void f7OntoTheFirstPageArrivesWithTheNoPreviousPageMessage(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F7");

        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * Back and then forward again shows the page that was left: page 3, F7 to page 2, F8 to
     * page 3 again; then two pages back and one forward ends on page 2.
     */
    @TestTemplate
    void backThenForwardShowsThePageThatWasLeft(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        screen.pressFunctionKey("F7");
        page("2").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F8");
        page("3").rows(cards(15, 21)).on(screen);

        screen.pressFunctionKey("F7");
        screen.pressFunctionKey("F7");
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).on(screen);
    }

    /**
     * At the far end: from the last page F7 shows page 7 with no message, and F8 from there
     * shows the last page with 'NO MORE RECORDS TO SHOW' again.
     */
    @TestTemplate
    void backFromTheLastPageAndForwardAgain(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F7");
        page("7").rows(cards(43, 49)).on(screen);

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * F3 leaves for the main menu whatever was typed: a filter that would be refused and two
     * selections that would be refused do not keep the user on the list, and none of their
     * messages is shown. The menu arrives with no message.
     */
    @TestTemplate
    void f3LeavesForTheMainMenuWhateverWasTyped(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        select(screen, 1, "S");
        select(screen, 2, "S");

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * Every key the program has no use for is taken for Enter: F1, F2, F4, F5, F6, F9, F10,
     * F11 and F12, and F13, F14, F16, F17, F18, F21, F22, F23 and F24, which stand for them,
     * each show the page again with the information line and no message. No such key has a
     * message of its own.
     */
    @TestTemplate
    void everyOtherKeyShowsThePageAgainAsEnterDoes(ScreenTestContext screen) {
        openTheList(screen);

        for (String key : List.of("F1", "F2", "F4", "F5", "F6", "F9", "F10", "F11", "F12",
                "F13", "F14", "F16", "F17", "F18", "F21", "F22", "F23", "F24")) {
            screen.pressFunctionKey(key);
            firstPage().on(screen);
        }
    }

    /** On page 2 a key taken for Enter shows page 2 again: F9 neither turns the page nor leaves. */
    @TestTemplate
    void anotherKeyOnALaterPageShowsThatPageAgain(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");

        screen.pressFunctionKey("F9");

        page("2").rows(cards(8, 14)).on(screen);
    }

    /** F5 with S on one row transfers to the card view of that row, as Enter does. */
    @TestTemplate
    void anotherKeyWithSOnARowOpensTheCardView(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");

        screen.pressFunctionKey("F5");

        assertCardView(screen, cardAt(2));
    }

    /** F9 with U on one row transfers to the card update of that row, as Enter does. */
    @TestTemplate
    void anotherKeyWithUOnARowOpensTheCardUpdate(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 1, "U");

        screen.pressFunctionKey("F9");

        assertCardUpdate(screen, cardAt(1));
    }

    /**
     * The edits answer a key taken for Enter as they answer Enter: F2 with a one-digit account
     * filter is refused with 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'; F4 with a
     * valid account filter lists that account's card; F6 with S on two rows is refused with
     * 'PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE'.
     */
    @TestTemplate
    void anotherKeyActsOnWhatWasTypedAsEnterDoes(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "1");
        screen.pressFunctionKey("F2");
        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000050");
        screen.pressFunctionKey("F4");
        page("1").account("00000000050").rows(cards(1, 1)).message(NO_MORE_RECORDS).on(screen);

        screen.clearField("ACCTSID");
        screen.pressFunctionKey("F10");
        firstPage().on(screen);

        select(screen, 2, "S");
        select(screen, 6, "S");
        screen.pressFunctionKey("F6");
        firstPage().code(2, "S").code(6, "S").message(ONLY_ONE_RECORD).on(screen);
    }

    /**
     * Clear sends no field: both filters count as not supplied and nothing is selected. A list
     * filtered to one account and showing its one card is shown again from that card on with
     * every card behind it, the filter gone, the page number unchanged and no message. PA1 and
     * PA2 do the same.
     */
    @TestTemplate
    void clearAndThePaKeysShowTheListWithoutItsFilters(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        Keys.clear(screen);
        page("1").rows(cards(8, 14)).on(screen);

        screen.fillIn("CARDSID", cardAt(10).number());
        screen.pressEnter();
        page("1").card(cardAt(10).number()).rows(cards(10, 10)).message(NO_MORE_RECORDS).on(screen);

        Keys.pa1(screen);
        page("1").rows(cards(10, 16)).on(screen);

        screen.fillIn("ACCTSID", cardAt(12).account());
        screen.pressEnter();
        page("1").account(cardAt(12).account()).rows(cards(12, 12)).message(NO_MORE_RECORDS).on(screen);

        Keys.pa2(screen);
        page("1").rows(cards(12, 18)).on(screen);
    }

    /** On the list as it arrived Clear, PA1 and PA2 each show the first page again, with no message. */
    @TestTemplate
    void clearAndThePaKeysOnTheFreshListShowItAgain(ScreenTestContext screen) {
        openTheList(screen);

        Keys.clear(screen);
        firstPage().on(screen);

        Keys.pa1(screen);
        firstPage().on(screen);

        Keys.pa2(screen);
        firstPage().on(screen);
    }

    /**
     * A selection code typed before Clear is not sent and is gone: S on row 2 and Clear show
     * the page again with the selection field blank, and no card view.
     */
    @TestTemplate
    void aCodeTypedBeforeClearIsNotSent(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");

        Keys.clear(screen);

        firstPage().on(screen);
    }

    /**
     * F20 stands for F8, F19 for F7 and F15 for F3: F20 shows page 2, F19 leads back to page 1
     * with 'NO PREVIOUS PAGES TO DISPLAY', F15 leaves for the main menu.
     */
    @TestTemplate
    void f20F19AndF15StandForF8F7AndF3(ScreenTestContext screen) {
        openTheList(screen);

        screen.pressFunctionKey("F20");
        page("2").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F19");
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * A selection code sent with F8 does not transfer: the page is turned and the code is
     * shown again in the same row of the new page, from where the next Enter acts on it. S on
     * row 3 and F8 show page 2 with S on its row 3; Enter then opens the card view of the tenth
     * card.
     */
    @TestTemplate
    void aCodeSentWithF8MovesToTheSameRowOfTheNextPage(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 3, "S");

        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).code(3, "S").on(screen);

        screen.pressEnter();
        assertCardView(screen, cardAt(10));
    }

    /**
     * A selection code sent with F7 on the first page does not transfer either: the page is
     * shown again with 'NO PREVIOUS PAGES TO DISPLAY' and the code still in its row.
     */
    @TestTemplate
    void aCodeSentWithF7OnTheFirstPageStaysInItsRow(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "U");

        screen.pressFunctionKey("F7");

        firstPage().code(2, "U").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A selection code sent with F7 from a later page moves to the same row of the page before:
     * U on row 5 of page 2 and F7 show page 1 with U on its row 5 and 'NO PREVIOUS PAGES TO
     * DISPLAY'; Enter then opens the card update of the fifth card.
     */
    @TestTemplate
    void aCodeSentWithF7MovesToTheSameRowOfThePageBefore(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        select(screen, 5, "U");

        screen.pressFunctionKey("F7");
        firstPage().code(5, "U").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();
        assertCardUpdate(screen, cardAt(5));
    }

    /**
     * A code on a row that has no card on the page turned to is lost: S on row 3 of page 7 and
     * F8 show the last page, whose row 3 is empty and closed; the Enter after it shows the
     * last page again and opens nothing.
     */
    @TestTemplate
    void aCodeOnARowThatIsEmptyOnTheNextPageIsLost(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 6);
        select(screen, 3, "S");

        screen.pressFunctionKey("F8");
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressEnter();
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);
    }
}
