package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The selection fields of the credit card list (CRDSEL1 to CRDSEL7, COCRDLIC 2250-EDIT-ARRAY):
 * the two valid codes, every other character, several codes at once, a blank, and what becomes
 * of codes that are sent together with a filter in error.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicSelectionScreenTest extends CocrdlicConversation {

    private static final List<Card> THREE_CARDS = List.of(
            card("4000000000000001", "00000000001"),
            card("4000000000000002", "00000000002"),
            card("4000000000000003", "00000000003"));

    /**
     * S alone on the last row of page 2 opens the card view of that row's card, the fourteenth,
     * with its account and card number.
     */
    @TestTemplate
    void sOnOneRowOpensTheCardViewOfThatRow(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        select(screen, 7, "S");

        screen.pressEnter();

        assertCardView(screen, cardAt(14));
    }

    /** U alone on row 3 opens the card update of that row's card. */
    @TestTemplate
    void uOnOneRowOpensTheCardUpdateOfThatRow(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 3, "U");

        screen.pressEnter();

        assertCardUpdate(screen, cardAt(3));
    }

    /**
     * A selection sent together with a filter in error is not looked at: the codes typed, a
     * valid one, an invalid one and a second valid one, are shown again in their rows, every
     * selection field is closed, and the only message is the filter's. Nothing is opened.
     */
    @TestTemplate
    void codesSentWithAFilterInErrorAreShownAgainAndNotEdited(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        select(screen, 1, "S");
        select(screen, 3, "X");
        select(screen, 5, "U");

        screen.pressEnter();

        firstPage().account("ABC").filterInError().code(1, "S").code(3, "X").code(5, "U")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * After a filter error the code shown in row 1 is still sent with the next key, the codes
     * in the rows below it are not: the program closes row 1 with an attribute the terminal
     * returns and rows 2 to 7 with one it does not. With the filter blanked, Enter opens the
     * card view of the card in row 1; the U of row 5 and the X of row 3 are ignored.
     */
    @TestTemplate
    void afterAFilterErrorTheCodeOfRowOneStillActs(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        select(screen, 1, "S");
        select(screen, 3, "X");
        select(screen, 5, "U");
        screen.pressEnter();
        firstPage().account("ABC").filterInError().code(1, "S").code(3, "X").code(5, "U")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();

        assertCardView(screen, cardAt(1));
    }

    /**
     * After a filter error a code in a row below the first is not sent again: S on row 5 beside
     * a refused filter is shown, and once the filter is blanked Enter lists the cards again
     * with every selection field blank and open. Nothing is opened.
     */
    @TestTemplate
    void afterAFilterErrorACodeBelowRowOneIsDropped(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        select(screen, 5, "S");
        screen.pressEnter();
        firstPage().account("ABC").filterInError().code(5, "S")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * After a filter error the code of row 1 acts on the page that is showing even when the
     * filter is corrected to a valid number: Enter opens the card in row 1 of the page shown,
     * the first card, not a card of the account now in the filter.
     */
    @TestTemplate
    void afterAFilterErrorTheCodeOfRowOneActsOnTheRowShown(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "1");
        select(screen, 1, "S");
        screen.pressEnter();
        firstPage().account("1").filterInError().code(1, "S")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();

        assertCardView(screen, cardAt(1));
    }

    /**
     * A code that is neither S nor U is refused with 'INVALID ACTION CODE': the list is read
     * again and shown with the code still in its row, the selection fields open and the
     * information line. An untouched Enter repeats it, because the code comes back with the
     * page; blanking the code ends it.
     */
    @TestTemplate
    void anotherCharacterInASelectionFieldIsAnInvalidActionCode(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 3, "X");
        screen.pressEnter();
        firstPage().code(3, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.pressEnter();
        firstPage().code(3, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.clearField("CRDSEL3");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * Only upper-case S and U are codes. Lower-case 's' and 'u', another letter, a digit and
     * the marks '?', '*' and '/' are each refused with 'INVALID ACTION CODE' and shown again as
     * typed; nothing is put in upper case.
     */
    @TestTemplate
    void lowerCaseLettersDigitsAndMarksAreInvalidActionCodes(ScreenTestContext screen) {
        openTheList(screen);

        for (String code : List.of("s", "u", "D", "1", "?", "*", "/")) {
            select(screen, 2, code);
            screen.pressEnter();
            firstPage().code(2, code).message(INVALID_ACTION_CODE).on(screen);
        }
    }

    /**
     * An invalid code on row 1 alone is refused in the same way: the message, the code shown
     * again in row 1, the list read again, the information line.
     */
    @TestTemplate
    void anInvalidCodeOnTheFirstRowIsRefused(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 1, "X");

        screen.pressEnter();

        firstPage().code(1, "X").message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * S on one row and U on another: 'PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE'. Nothing
     * is opened; both codes are shown again in their rows; the list is read again and the
     * information line is shown.
     */
    @TestTemplate
    void aViewAndAnUpdateCodeTogetherAreRefused(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");
        select(screen, 5, "U");

        screen.pressEnter();

        firstPage().code(2, "S").code(5, "U").message(ONLY_ONE_RECORD).on(screen);
    }

    /**
     * Two codes of the same kind and three codes are refused alike: S on rows 1 and 4, then U
     * added on row 7, then the two S replaced by U, each answer 'PLEASE SELECT ONLY ONE RECORD
     * TO VIEW OR UPDATE' with every code shown again. Once all but one are blanked, Enter acts
     * on the one that is left.
     */
    @TestTemplate
    void severalCodesOfAnyKindAreRefusedUntilOneIsLeft(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 1, "S");
        select(screen, 4, "S");
        screen.pressEnter();
        firstPage().code(1, "S").code(4, "S").message(ONLY_ONE_RECORD).on(screen);

        select(screen, 7, "U");
        screen.pressEnter();
        firstPage().code(1, "S").code(4, "S").code(7, "U").message(ONLY_ONE_RECORD).on(screen);

        select(screen, 1, "U");
        select(screen, 4, "U");
        screen.pressEnter();
        firstPage().code(1, "U").code(4, "U").code(7, "U").message(ONLY_ONE_RECORD).on(screen);

        screen.clearField("CRDSEL1");
        screen.clearField("CRDSEL4");
        screen.pressEnter();
        assertCardUpdate(screen, cardAt(7));
    }

    /**
     * Several valid codes and an invalid one: the message stays 'PLEASE SELECT ONLY ONE RECORD
     * TO VIEW OR UPDATE', and all three codes are shown again.
     */
    @TestTemplate
    void severalCodesAndAnInvalidOneGiveTheSelectOnlyOneMessage(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");
        select(screen, 3, "X");
        select(screen, 6, "U");

        screen.pressEnter();

        firstPage().code(2, "S").code(3, "X").code(6, "U").message(ONLY_ONE_RECORD).on(screen);
    }

    /**
     * One valid code and one invalid code: 'INVALID ACTION CODE', and nothing is opened
     * although one row is validly selected. Both codes are shown again; once the invalid one
     * is blanked, Enter opens the card view of the row that kept its S.
     */
    @TestTemplate
    void aValidCodeBesideAnInvalidOneOpensNothing(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");
        select(screen, 4, "X");
        screen.pressEnter();
        firstPage().code(2, "S").code(4, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.clearField("CRDSEL4");
        screen.pressEnter();

        assertCardView(screen, cardAt(2));
    }

    /** Two invalid codes give the one message 'INVALID ACTION CODE'; both are shown again. */
    @TestTemplate
    void twoInvalidCodesGiveOneMessage(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 3, "X");
        select(screen, 6, "Y");

        screen.pressEnter();

        firstPage().code(3, "X").code(6, "Y").message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * A blank selection is no selection: a space typed into a selection field, a code typed
     * and overtyped with a space, and a code typed and erased each show the page again with no
     * message and open nothing.
     */
    @TestTemplate
    void aBlankSelectionIsNoSelection(ScreenTestContext screen) {
        openTheList(screen);

        select(screen, 4, " ");
        screen.pressEnter();
        firstPage().on(screen);

        select(screen, 2, "S");
        screen.clearField("CRDSEL2");
        screen.pressEnter();
        firstPage().on(screen);

        select(screen, 6, "U");
        Keys.eraseEof(screen, "CRDSEL6");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * A selection error on a later page shows the first cards of the file under the old page
     * number: the list is read from the first record, and the page number is not touched. An
     * invalid code on page 3 answers with cards 1 to 7 as page 3. From there F8 shows cards 8
     * to 14 as page 4 and F7 the first seven cards as page 3 again.
     */
    @TestTemplate
    void aSelectionErrorOnALaterPageShowsTheFirstCardsUnderTheOldPageNumber(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        page("3").rows(cards(15, 21)).on(screen);
        select(screen, 2, "X");

        screen.pressEnter();
        page("3").rows(cards(1, 7)).code(2, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.clearField("CRDSEL2");
        screen.pressFunctionKey("F8");
        page("4").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F7");
        page("3").rows(cards(1, 7)).on(screen);
    }

    /**
     * Paging back from there runs into the start of the file: nothing lies before the first
     * card, so F7 shows page 2 with no row and the message of a failed read, with the
     * information line; F7 again shows page 1 with no row and 'NO PREVIOUS PAGES TO DISPLAY';
     * F8 then lists the first seven cards as page 2.
     */
    @TestTemplate
    void pagingBackAfterASelectionErrorOnALaterPageRunsIntoTheStartOfTheFile(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        select(screen, 2, "S");
        select(screen, 3, "S");
        screen.pressEnter();
        page("3").rows(cards(1, 7)).code(2, "S").code(3, "S").message(ONLY_ONE_RECORD).on(screen);
        screen.clearField("CRDSEL2");
        screen.clearField("CRDSEL3");

        screen.pressFunctionKey("F7");
        page("2").fileError("000000020", "000000090").on(screen);

        screen.pressFunctionKey("F7");
        page("1").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(cards(1, 7)).on(screen);
    }

    /**
     * A selection error sent with F7 on the first page: the page is not turned, the codes are
     * shown again, and the message is 'NO PREVIOUS PAGES TO DISPLAY' in place of the selection
     * message, with no information line.
     */
    @TestTemplate
    void aSelectionErrorSentWithF7OnTheFirstPageShowsTheNoPreviousPageMessage(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");
        select(screen, 3, "S");

        screen.pressFunctionKey("F7");

        firstPage().code(2, "S").code(3, "S").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A selection error sent with F8 does not turn the page: page 1 again with its cards, the
     * code shown and 'INVALID ACTION CODE', with the information line.
     */
    @TestTemplate
    void aSelectionErrorSentWithF8DoesNotTurnThePage(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "X");

        screen.pressFunctionKey("F8");

        firstPage().code(2, "X").message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * A selection error sent with F7 from page 2 does not turn the page either, and the list
     * is read from the first record: cards 1 to 7 under page number 2 with the selection
     * message.
     */
    @TestTemplate
    void aSelectionErrorSentWithF7OnALaterPageDoesNotTurnThePage(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        select(screen, 4, "X");

        screen.pressFunctionKey("F7");

        page("2").rows(cards(1, 7)).code(4, "X").message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * On a list of one page the selection message wins over the end-of-file message of the
     * read: an invalid code on a file of three cards answers 'INVALID ACTION CODE', not 'NO
     * MORE RECORDS TO SHOW'. Sent with F8 once the last page has been announced, the same
     * error is answered with 'NO MORE PAGES TO DISPLAY' and no information line, the code
     * still shown.
     */
    @TestTemplate
    void onAShortListTheSelectionMessageReplacesTheEndOfFileMessage(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, THREE_CARDS);
        });
        openTheList(screen);
        page("1").rows(THREE_CARDS).message(NO_MORE_RECORDS).on(screen);

        select(screen, 2, "X");
        screen.pressEnter();
        page("1").rows(THREE_CARDS).code(2, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.clearField("CRDSEL2");
        screen.pressFunctionKey("F8");
        page("1").rows(THREE_CARDS).message(NO_MORE_RECORDS).on(screen);

        select(screen, 2, "X");
        screen.pressFunctionKey("F8");
        page("1").rows(THREE_CARDS).code(2, "X").message(NO_MORE_PAGES).noInfoLine().on(screen);
    }
}
