package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page of the credit card list from one answer to the next: which fields can
 * be typed into (COCRDLIC 1250-SETUP-ARRAY-ATTRIBS), what the filters and the selection fields
 * show again (1200-SCREEN-ARRAY-INIT, 1300-SETUP-SCREEN-ATTRS), and which message and
 * information line each answer carries (1400-SETUP-MESSAGE).
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicPageScreenTest extends CocrdlicConversation {

    /**
     * A selection field can be typed into when its row shows a card and no filter is in error.
     * On the list as it arrives all seven are open; with a filter in error all seven are
     * closed although seven cards are shown; with the filter blanked they are open again; when
     * no card is found all seven are closed; on the last page only the first is open. Both
     * filters can be typed into in every one of these states and nothing else ever can.
     */
    @TestTemplate
    void theSelectionFieldsAreOpenForRowsWithACardUnlessAFilterIsInError(ScreenTestContext screen) {
        openTheList(screen);
        firstPage().on(screen);

        screen.fillIn("ACCTSID", "1");
        screen.pressEnter();
        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        firstPage().on(screen);

        screen.fillIn("CARDSID", "4111111111111111");
        screen.pressEnter();
        page("1").card("4111111111111111").message(NO_RECORDS_FOUND).noInfoLine().on(screen);

        screen.clearField("CARDSID");
        screen.pressEnter();
        firstPage().on(screen);

        pageForward(screen, 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A selection error closes nothing: after 'INVALID ACTION CODE' and after 'PLEASE SELECT
     * ONLY ONE RECORD TO VIEW OR UPDATE' every selection field of a row with a card can still
     * be typed into, the fields in error included, and both filters stay open.
     */
    @TestTemplate
    void aSelectionErrorClosesNoField(ScreenTestContext screen) {
        openTheList(screen);

        select(screen, 1, "X");
        screen.pressEnter();
        firstPage().code(1, "X").message(INVALID_ACTION_CODE).on(screen);

        select(screen, 1, "S");
        select(screen, 7, "S");
        screen.pressEnter();
        firstPage().code(1, "S").code(7, "S").message(ONLY_ONE_RECORD).on(screen);
    }

    /**
     * A card filter in error closes the selection fields as an account filter in error does,
     * and the fields that are never filled, the status marks beside rows 2 to 7, stay empty in
     * every answer.
     */
    @TestTemplate
    void aCardFilterInErrorClosesEverySelectionField(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");

        screen.fillIn("CARDSID", "XYZ");
        screen.pressEnter();

        page("2").rows(cards(8, 14)).card("XYZ").filterInError()
                .message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * The information line 'TYPE S FOR DETAIL, U TO UPDATE ANY RECORD' is on every answer but
     * four. It is missing with a filter in error, with F7 on the first page, with F8 once the
     * last page was announced, and with 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.'; it is
     * there with no message, with 'NO MORE RECORDS TO SHOW' and with a selection message.
     */
    @TestTemplate
    void theInformationLineIsMissingInFourAnswers(ScreenTestContext screen) {
        openTheList(screen);
        firstPage().on(screen);

        screen.fillIn("CARDSID", "4");
        screen.pressEnter();
        firstPage().card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("CARDSID");
        screen.pressFunctionKey("F7");
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "99999999999");
        screen.pressEnter();
        page("1").account("99999999999").message(NO_RECORDS_FOUND).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000040");
        screen.pressEnter();
        page("1").account("00000000040").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").account("00000000040").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").account("00000000040").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(screen);

        select(screen, 1, "X");
        screen.pressEnter();
        page("1").account("00000000040").rows(cards(50, 50)).code(1, "X").message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * Nothing replaces the message of a filter in error. Sent with F7 on the first page, a
     * refused account filter is answered with its own message, not with 'NO PREVIOUS PAGES TO
     * DISPLAY'; sent with F8, the page is not turned and the message is the filter's.
     */
    @TestTemplate
    void theMessageOfAFilterInErrorIsNotReplacedByAPagingMessage(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.pressFunctionKey("F7");
        firstPage().account("ABC").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.pressFunctionKey("F8");
        firstPage().account("ABC").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * A filter that finds no card, sent with F7 on the first page, is answered with 'NO
     * PREVIOUS PAGES TO DISPLAY' in place of 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.': no
     * row, every selection field closed, no information line.
     */
    @TestTemplate
    void aFilterThatFindsNothingSentWithAPagingKey(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "99999999999");
        screen.pressFunctionKey("F7");
        page("1").account("99999999999").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * The filters show what was received when they were edited, valid or not, and nothing when
     * they were not supplied: a valid account filter beside an invalid card filter are both
     * shown as typed; eleven zeros beside a valid card filter come back as an empty account
     * filter and the card number.
     */
    @TestTemplate
    void theFiltersShowWhatWasReceivedOrNothing(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.fillIn("CARDSID", "12ab");
        screen.pressEnter();
        firstPage().account("00000000035").card("12ab").filterInError()
                .message(CARD_FILTER_REFUSED).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000000");
        screen.fillIn("CARDSID", "0500024453765740");
        screen.pressEnter();
        page("1").card("0500024453765740").rows(cards(1, 1)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A filter stays on the page across paging and Enter because the page sends it back, and
     * is lost only when the list is entered anew: the card filter typed on page 1 is still in
     * its field after F8, F7 and Enter.
     */
    @TestTemplate
    void aCardFilterStaysOnThePageFromKeyToKey(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("CARDSID", "0683586198171516");
        screen.pressEnter();
        page("1").card("0683586198171516").rows(cards(2, 2)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").card("0683586198171516").rows(cards(2, 2)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F7");
        page("1").card("0683586198171516").rows(cards(2, 2)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();
        page("1").card("0683586198171516").rows(cards(2, 2)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * What is kept and what is cleared on a redisplay: the codes of rows that still show a
     * card are shown again in their rows, the message is built anew for every answer, and the
     * code of a row that shows no card after the redisplay is gone. S on row 2 beside an
     * invalid code on row 4 keeps both; a filter that leaves one card then keeps only what is
     * in row 1.
     */
    @TestTemplate
    void codesAreKeptOnlyForRowsThatStillShowACard(ScreenTestContext screen) {
        openTheList(screen);
        select(screen, 2, "S");
        select(screen, 4, "X");
        screen.pressEnter();
        firstPage().code(2, "S").code(4, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.fillIn("ACCTSID", "00000000050");
        screen.pressEnter();

        page("1").account("00000000050").rows(cards(1, 1)).message(INVALID_ACTION_CODE).on(screen);
    }

    /**
     * The cursor and the fields marked in error follow the edits: a card filter alone in error
     * marks that field; both filters in error mark both; a selection error marks the rows in
     * error. The terminal shows these as color and cursor; the rest of each answer is the
     * same as without them.
     */
    @TestTemplate
    void theAnswersThatMarkFieldsInError(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("CARDSID", "4");
        screen.pressEnter();
        firstPage().card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.pressEnter();
        firstPage().account("ABC").card("4").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .on(screen);

        screen.clearField("ACCTSID");
        screen.clearField("CARDSID");
        screen.pressEnter();
        firstPage().on(screen);

        select(screen, 1, "S");
        select(screen, 4, "S");
        screen.pressEnter();
        firstPage().code(1, "S").code(4, "S").message(ONLY_ONE_RECORD).on(screen);
    }
}
