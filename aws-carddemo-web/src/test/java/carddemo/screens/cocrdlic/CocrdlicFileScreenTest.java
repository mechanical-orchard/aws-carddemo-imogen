package carddemo.screens.cocrdlic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the card file gives the credit card list (CARDDAT browsed by 9000-READ-FORWARD and
 * 9100-READ-BACKWARDS, filtered by 9500-FILTER-RECORDS): files shorter than a page, of exactly
 * one and two pages and of more than nine, an account with several cards, a search that starts
 * at the first card shown, reading backwards into the start of the file, and cards changed,
 * added or deleted between two keys.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicFileScreenTest extends CocrdlicConversation {

    /** Cards numbered 4000000000000001 and up, each on an account of its own, for files of a chosen size. */
    private static List<Card> numbered(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            cards.add(card(String.format("40000000000000%02d", i), String.format("000000001%02d", i)));
        }
        return cards;
    }

    /** Cards of account 00000000035 numbered 2000000000000001 and up, which sort between the ninth and tenth card of the fixture. */
    private static List<Card> ofAccount35(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            cards.add(card(String.format("20000000000000%02d", i), "00000000035"));
        }
        return cards;
    }

    private void cardFileOf(List<Card> cards) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, cards);
        });
    }

    /** The fifty cards of the fixture and more cards of account 00000000035. */
    private void fiftyCardsAnd(List<Card> more) {
        List<Card> all = new ArrayList<>(CARDS);
        all.addAll(more);
        cardFileOf(all);
    }

    /**
     * A file of three cards: the three are listed in rows 1 to 3 with their selection fields
     * open, rows 4 to 7 are empty with theirs closed, and the read ran into the end of the
     * file: 'NO MORE RECORDS TO SHOW' with the information line.
     */
    @TestTemplate
    void aFileShorterThanAPageIsListedWithTheNoMoreRecordsMessage(ScreenTestContext screen) {
        List<Card> three = numbered(3);
        cardFileOf(three);

        openTheList(screen);

        page("1").rows(three).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * On a list of one page F8 stays on it: the first F8 says 'NO MORE RECORDS TO SHOW' with
     * the information line, the second 'NO MORE PAGES TO DISPLAY' without it; the page number
     * stays 1. F7 then says 'NO PREVIOUS PAGES TO DISPLAY' in place of the end-of-file message.
     */
    @TestTemplate
    void onAListOfOnePageF8AndF7StayOnIt(ScreenTestContext screen) {
        List<Card> three = numbered(3);
        cardFileOf(three);
        openTheList(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(three).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(three).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(three).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();
        page("1").rows(three).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A file of exactly seven cards: all seven rows are filled and open, and the look-ahead
     * behind the seventh finds the end of the file, so the first display already says 'NO MORE
     * RECORDS TO SHOW'. F8 repeats it, F8 again says 'NO MORE PAGES TO DISPLAY', F7 says 'NO
     * PREVIOUS PAGES TO DISPLAY'.
     */
    @TestTemplate
    void aFileOfExactlyOnePage(ScreenTestContext screen) {
        List<Card> seven = numbered(7);
        cardFileOf(seven);

        openTheList(screen);
        page("1").rows(seven).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(seven).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(seven).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(seven).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A file of eight cards: page 1 shows seven with no message; F8 shows the eighth alone as
     * page 2 with 'NO MORE RECORDS TO SHOW'; F7 leads back to the seven with 'NO PREVIOUS PAGES
     * TO DISPLAY'.
     */
    @TestTemplate
    void aFileOfEightCards(ScreenTestContext screen) {
        List<Card> eight = numbered(8);
        cardFileOf(eight);

        openTheList(screen);
        page("1").rows(eight.subList(0, 7)).on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(eight.subList(7, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(eight.subList(0, 7)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A file of fourteen cards, exactly two pages: F8 shows page 2 with seven rows and 'NO MORE
     * RECORDS TO SHOW', because the look-ahead found the end; a further F8 stays on page 2 with
     * 'NO MORE PAGES TO DISPLAY'; F7 leads back to page 1.
     */
    @TestTemplate
    void aFileOfExactlyTwoPages(ScreenTestContext screen) {
        List<Card> fourteen = numbered(14);
        cardFileOf(fourteen);

        openTheList(screen);
        page("1").rows(fourteen.subList(0, 7)).on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(fourteen.subList(7, 14)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(fourteen.subList(7, 14)).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(fourteen.subList(0, 7)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * The page number has one digit. On a file of seventy-one cards the ninth F8 shows cards
     * 64 to 70 as page 1 and the program takes it for the first page: F7 there shows the same
     * cards with 'NO PREVIOUS PAGES TO DISPLAY', and F8 goes on to the seventy-first card as
     * page 2.
     */
    @TestTemplate
    void afterPageNineThePageNumberIsOneAgain(ScreenTestContext screen) {
        List<Card> many = numbered(71);
        cardFileOf(many);
        openTheList(screen);
        pageForward(screen, 8);
        page("9").rows(many.subList(56, 63)).on(screen);

        screen.pressFunctionKey("F8");
        page("1").rows(many.subList(63, 70)).on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(many.subList(63, 70)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F8");
        page("2").rows(many.subList(70, 71)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * An account filter reads the whole file from the start key on and lists the account's
     * cards in the order of their card numbers, wherever they lie: three cards of account
     * 00000000035, one before every other card, one in the middle and one behind all others,
     * are listed in rows 1 to 3.
     */
    @TestTemplate
    void theCardsOfOneAccountAreListedInCardNumberOrder(ScreenTestContext screen) {
        Card first = card("0000000000000035", "00000000035");
        Card last = card("9999999999999935", "00000000035");
        fiftyCardsAnd(List.of(first, last));
        openTheList(screen);
        page("1").row(1, first).row(2, cardAt(1)).row(3, cardAt(2)).row(4, cardAt(3)).row(5, cardAt(4))
                .row(6, cardAt(5)).row(7, cardAt(6)).on(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();

        page("1").account("00000000035").rows(List.of(first, cardAt(8), last)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * The look-ahead behind a full page does not apply the filter. An account with exactly
     * seven cards and other cards behind the seventh: the seven are listed with no message, as
     * if a page followed. F8 then shows page 2 with no row, 'NO MORE RECORDS TO SHOW' and the
     * information line. F7 from there finds no card of the account before the first one shown
     * and shows page 1 with no row and 'NO PREVIOUS PAGES TO DISPLAY'; Enter lists the seven
     * cards again.
     */
    @TestTemplate
    void aFilterWithExactlySevenCardsSeemsToHaveANextPage(ScreenTestContext screen) {
        List<Card> six = ofAccount35(6);
        fiftyCardsAnd(six);
        List<Card> seven = new ArrayList<>(List.of(cardAt(8)));
        seven.addAll(six);
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(seven).on(screen);

        screen.pressFunctionKey("F8");
        page("2").account("00000000035").message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F7");
        page("1").account("00000000035").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);

        screen.pressEnter();
        page("1").account("00000000035").rows(seven).on(screen);
    }

    /**
     * An account with eight cards: page 1 lists seven, F8 lists the eighth alone as page 2 with
     * 'NO MORE RECORDS TO SHOW'.
     */
    @TestTemplate
    void aFilterWithEightCardsShowsTheEighthOnPageTwo(ScreenTestContext screen) {
        List<Card> more = ofAccount35(7);
        fiftyCardsAnd(more);
        List<Card> eight = new ArrayList<>(List.of(cardAt(8)));
        eight.addAll(more);
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(eight.subList(0, 7)).on(screen);

        screen.pressFunctionKey("F8");
        page("2").account("00000000035").rows(eight.subList(7, 8)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A filter stays in force while paging, forward and back: an account with fifteen cards
     * among the fifty others is listed seven to a page, F8 twice reaches its fifteenth card on
     * page 3, and F7 reads its cards 8 to 14 backwards onto page 2, the filter shown on every
     * page.
     */
    @TestTemplate
    void aFilterStaysInForceWhilePagingForwardAndBack(ScreenTestContext screen) {
        List<Card> more = ofAccount35(14);
        fiftyCardsAnd(more);
        List<Card> fifteen = new ArrayList<>(List.of(cardAt(8)));
        fifteen.addAll(more);
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(fifteen.subList(0, 7)).on(screen);

        screen.pressFunctionKey("F8");
        page("2").account("00000000035").rows(fifteen.subList(7, 14)).on(screen);

        screen.pressFunctionKey("F8");
        page("3").account("00000000035").rows(fifteen.subList(14, 15)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F7");
        page("2").account("00000000035").rows(fifteen.subList(7, 14)).on(screen);

        screen.pressFunctionKey("F7");
        page("1").account("00000000035").rows(fifteen.subList(0, 7))
                .message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * Enter searches from the first card shown, not from the start of the file. A filter for
     * the third card lists it; a filter for the first card of the file then finds nothing,
     * 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.', although the card exists; a filter for
     * the eighth card finds it; with the filter blanked the list goes on from that card as
     * page 1, and F7 says there is no previous page.
     */
    @TestTemplate
    void enterSearchesFromTheFirstCardShown(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000002");
        screen.pressEnter();
        page("1").account("00000000002").rows(cards(3, 3)).message(NO_MORE_RECORDS).on(screen);

        screen.fillIn("ACCTSID", "00000000050");
        screen.pressEnter();
        page("1").account("00000000050").message(NO_RECORDS_FOUND).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        page("1").rows(cards(8, 14)).on(screen);

        screen.pressFunctionKey("F7");
        page("1").rows(cards(8, 14)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A card filter typed on page 3 for a card of that page: the card is listed alone and the
     * page number stays 3.
     */
    @TestTemplate
    void aFilterTypedOnALaterPageKeepsThePageNumber(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);

        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();

        page("3").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A card filter typed on page 3 for a card that lies before that page finds nothing, and
     * because the page number is not 1 the message is 'NO MORE RECORDS TO SHOW' with the
     * information line, not 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.'; no row, every
     * selection field closed.
     */
    @TestTemplate
    void aFilterTypedOnALaterPageForAnEarlierCardShowsNoMoreRecords(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);

        screen.fillIn("CARDSID", "0500024453765740");
        screen.pressEnter();

        page("3").card("0500024453765740").message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * Reading backwards with a filter that leaves fewer than seven cards before the page runs
     * into the start of the file, for which the program has no arm of its own: the message of
     * a failed read with RESP 000000020, the one card found standing in the last row, the rows
     * above it empty and closed, the page number one less and the information line.
     */
    @TestTemplate
    void readingBackwardsIntoTheStartOfTheFileShowsTheFileErrorMessage(ScreenTestContext screen) {
        openTheList(screen);
        pageForward(screen, 2);
        page("3").rows(cards(15, 21)).on(screen);

        screen.fillIn("ACCTSID", "00000000027");
        screen.pressFunctionKey("F7");

        page("2").account("00000000027").row(7, cardAt(2)).fileError("000000020", "000000090").on(screen);
    }

    /**
     * The same end of the file while paging back onto page 1: 'NO PREVIOUS PAGES TO DISPLAY'
     * replaces the message of the failed read, there is no information line, and the card
     * found stands in the last row.
     */
    @TestTemplate
    void readingBackwardsIntoTheStartOfTheFileOntoPageOne(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");

        screen.fillIn("ACCTSID", "00000000002");
        screen.pressFunctionKey("F7");

        page("1").account("00000000002").row(7, cardAt(3)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * Paging back onto page 1 with a filter no card before the page matches: no row at all and
     * 'NO PREVIOUS PAGES TO DISPLAY'.
     */
    @TestTemplate
    void readingBackwardsWithAFilterNothingBeforeThePageMatches(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");

        screen.fillIn("ACCTSID", "00000000040");
        screen.pressFunctionKey("F7");

        page("1").account("00000000040").message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }

    /**
     * A read that fails while the page is being filled: part of the card file has become
     * unreadable behind the third card of the page. The three cards read so far are listed,
     * their selection fields open, the rows below empty, with the message of the failed read
     * and the information line. Once the file can be read again, Enter lists the full page.
     */
    @TestTemplate
    void aReadThatFailsBeforeThePageIsFullShowsTheCardsReadSoFar(ScreenTestContext screen) throws Exception {
        Path file = ScreenData.File.CARDDAT.in(dataDir());
        byte[] intact = Files.readAllBytes(file);
        byte[] damaged = unreadableAround(intact, cardAt(30));
        int readable = readableWith(file, damaged, intact);
        openTheList(screen);
        screen.fillIn("CARDSID", cardAt(readable - 2).number());
        screen.pressEnter();
        page("1").card(cardAt(readable - 2).number()).rows(cards(readable - 2, readable - 2))
                .message(NO_MORE_RECORDS).on(screen);

        Files.write(file, damaged);
        try {
            screen.clearField("CARDSID");
            screen.pressEnter();
            page("1").rows(cards(readable - 2, readable)).fileError("000000017", "000000120").on(screen);
        } finally {
            Files.write(file, intact);
        }

        screen.pressEnter();
        page("1").rows(cards(readable - 2, readable + 4)).on(screen);
    }

    /**
     * A look-ahead that fails: the seven cards of the page are read and the read behind the
     * seventh fails. The seven are listed with the message of the failed read and the
     * information line; the start of the next page stays the seventh card and a next page
     * still counts as there, so F8, once the file can be read again, shows page 2 beginning
     * with that seventh card.
     */
    @TestTemplate
    void aLookAheadThatFailsLeavesTheSeventhCardAsTheStartOfTheNextPage(ScreenTestContext screen) throws Exception {
        Path file = ScreenData.File.CARDDAT.in(dataDir());
        byte[] intact = Files.readAllBytes(file);
        byte[] damaged = unreadableAround(intact, cardAt(30));
        int readable = readableWith(file, damaged, intact);
        openTheList(screen);
        screen.fillIn("CARDSID", cardAt(readable - 6).number());
        screen.pressEnter();
        page("1").card(cardAt(readable - 6).number()).rows(cards(readable - 6, readable - 6))
                .message(NO_MORE_RECORDS).on(screen);

        Files.write(file, damaged);
        try {
            screen.clearField("CARDSID");
            screen.pressEnter();
            page("1").rows(cards(readable - 6, readable)).fileError("000000017", "000000120").on(screen);
        } finally {
            Files.write(file, intact);
        }

        screen.pressFunctionKey("F8");
        page("2").rows(cards(readable, readable + 6)).on(screen);
    }

    /**
     * How many cards can be read from the start of the card file once it is damaged; the file
     * is left intact. The tests need at least seven readable cards and seven cards behind them.
     */
    private static int readableWith(Path file, byte[] damaged, byte[] intact) throws Exception {
        Files.write(file, damaged);
        int readable;
        try {
            readable = cardsReadableFromTheStartOf(file);
        } finally {
            Files.write(file, intact);
        }
        assertTrue(readable >= 7 && readable <= CARDS.size() - 7,
                readable + " cards can be read from the damaged file; the test needs between 7 and " + (CARDS.size() - 7));
        return readable;
    }

    /**
     * The file is read anew for every page shown. After the status of the second card was set
     * to N by someone else, Enter shows N in its row.
     */
    @TestTemplate
    void aCardChangedBySomeoneElseShowsOnTheNextKey(ScreenTestContext screen) throws Exception {
        openTheList(screen);
        firstPage().on(screen);
        setStatus(cardAt(2).number(), "N");

        screen.pressEnter();

        firstPage().row(2, cardAt(2).withStatus("N")).on(screen);
    }

    /**
     * After the first card shown was deleted by someone else, Enter starts at the next card:
     * cards 2 to 8 as page 1.
     */
    @TestTemplate
    void aCardDeletedBySomeoneElseIsGoneOnTheNextKey(ScreenTestContext screen) throws Exception {
        openTheList(screen);
        firstPage().on(screen);
        deleteCard(cardAt(1).number());

        screen.pressEnter();

        page("1").rows(cards(2, 8)).on(screen);
    }

    /**
     * A card added before the first card shown is not listed by Enter, which starts at the
     * first card shown; a card added within the page is.
     */
    @TestTemplate
    void aCardAddedBySomeoneElseShowsOnlyBehindTheFirstCardShown(ScreenTestContext screen) throws Exception {
        openTheList(screen);
        firstPage().on(screen);
        Card before = card("0000000000000001", "00000000061");
        Card within = card("0600000000000000", "00000000062");
        addCard(before);
        addCard(within);

        screen.pressEnter();

        page("1").row(1, cardAt(1)).row(2, within).row(3, cardAt(2)).row(4, cardAt(3)).row(5, cardAt(4))
                .row(6, cardAt(5)).row(7, cardAt(6)).on(screen);
    }

    /**
     * A card whose status is N and one whose status is a blank are listed with what the record
     * holds: N in the one row, nothing in the other.
     */
    @TestTemplate
    void theStatusIsShownAsTheRecordHoldsIt(ScreenTestContext screen) {
        List<Card> cards = new ArrayList<>(CARDS);
        cards.set(1, cardAt(2).withStatus("N"));
        cards.set(3, cardAt(4).withStatus(" "));
        cardFileOf(cards);

        openTheList(screen);

        page("1").rows(cards.subList(0, 7)).on(screen);
    }

    /**
     * Nothing on this screen writes: after paging both ways, filters that were accepted and
     * refused, and selection errors, every record of every file is as it was.
     */
    @TestTemplate
    void noRecordIsWrittenByTheList(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = DataDump.of(dataDir());
        openTheList(screen);
        pageForward(screen, 2);
        screen.pressFunctionKey("F7");
        screen.fillIn("ACCTSID", "1");
        screen.pressEnter();
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        select(screen, 1, "X");
        screen.pressEnter();
        page("2").account("00000000035").rows(cards(8, 8)).code(1, "X").message(INVALID_ACTION_CODE).on(screen);

        screen.clearField("CRDSEL1");
        screen.clearField("ACCTSID");
        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
        assertEquals(before, DataDump.of(dataDir()), "every record of every file is unchanged");
    }
}
