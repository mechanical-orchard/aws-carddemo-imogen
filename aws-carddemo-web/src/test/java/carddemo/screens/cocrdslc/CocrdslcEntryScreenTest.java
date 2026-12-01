package carddemo.screens.cocrdslc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How Credit Card View is entered (COCRDSLC 0000-MAIN): started with nothing carried over, by
 * Enter or any other key; from the main menu, option 04; from the card list with a row
 * selected; and entered again by every key of the conversation. From the menu and from a start
 * with nothing carried over the screen asks for both numbers and reads no file. From the list it
 * reads the card of the row at once and protects both numbers.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcEntryScreenTest extends CocrdslcConversation {

    /**
     * Started with nothing carried over and nobody signed on, the screen asks for both numbers:
     * 'Please enter Account and Card Number', both numbers empty and open, no '*', no message, no
     * sign-on asked for. A card can be looked up from there.
     */
    @StartAt("CCDL")
    @TestTemplate
    void startedWithNothingCarriedOverItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, CARD_A);

        showing(CARD_A).on(screen);
    }

    /**
     * Started with nothing carried over, Enter with nothing typed is the first key of the
     * conversation: 'No input received' with '*' in both numbers, which the first display did
     * not show.
     */
    @StartAt("CCDL")
    @TestTemplate
    void afterAStartWithNothingCarriedOverEnterIsAnsweredByTheConversation(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressEnter();

        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * Started with the transaction id typed on a clear screen and sent with Enter: the same
     * first display.
     */
    @StartAt(value = "CCDL", key = "ENTER")
    @TestTemplate
    void startedWithEnterOnAClearScreenItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, CARD_B);

        showing(CARD_B).on(screen);
    }

    /** Started with F1, which the program takes for Enter: the first display, no message. */
    @StartAt(value = "CCDL", key = "F1")
    @TestTemplate
    void startedWithF1ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F2: the first display, no message. */
    @StartAt(value = "CCDL", key = "F2")
    @TestTemplate
    void startedWithF2ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F4, the neighbor of F3: the first display, not the main menu. */
    @StartAt(value = "CCDL", key = "F4")
    @TestTemplate
    void startedWithF4ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F5: the first display, no message. */
    @StartAt(value = "CCDL", key = "F5")
    @TestTemplate
    void startedWithF5ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F7: the first display, no message. */
    @StartAt(value = "CCDL", key = "F7")
    @TestTemplate
    void startedWithF7ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F8: the first display, no message. */
    @StartAt(value = "CCDL", key = "F8")
    @TestTemplate
    void startedWithF8ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F12: the first display, no message. */
    @StartAt(value = "CCDL", key = "F12")
    @TestTemplate
    void startedWithF12ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F13, which is stored as F1: the first display, no message. */
    @StartAt(value = "CCDL", key = "F13")
    @TestTemplate
    void startedWithF13ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F16, the neighbor of F15: the first display, not the main menu. */
    @StartAt(value = "CCDL", key = "F16")
    @TestTemplate
    void startedWithF16ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with F24: the first display, no message. */
    @StartAt(value = "CCDL", key = "F24")
    @TestTemplate
    void startedWithF24ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /**
     * Started with Clear: the first display with both numbers empty, not '*', and no message;
     * the next Enter with nothing typed is 'No input received'.
     */
    @StartAt(value = "CCDL", key = "CLEAR")
    @TestTemplate
    void startedWithClearItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /** Started with PA1: the first display with both numbers empty and no message. */
    @StartAt(value = "CCDL", key = "PA1")
    @TestTemplate
    void startedWithPa1ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with PA2: the first display with both numbers empty and no message. */
    @StartAt(value = "CCDL", key = "PA2")
    @TestTemplate
    void startedWithPa2ItAsksForBothNumbers(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /**
     * Option 04 of the main menu for a signed-on user: the screen asks for both numbers, both
     * empty and open, the four fields of the card empty, 'Please enter Account and Card Number'
     * and no message; no card is read.
     */
    @TestTemplate
    void takenFromTheMenuItAsksForBothNumbers(ScreenTestContext screen) {
        openCardView(screen);

        prompt().on(screen);
    }

    /**
     * Option 04 of a main menu nobody signed on at (the menu reached by starting this program
     * with F3): the same first display; a card can be looked up, and F3 leads to the menu
     * again. The program reads neither a user id nor a user type.
     */
    @StartAt(value = "CCDL", key = "F3")
    @TestTemplate
    void takenFromTheMenuWithNobodySignedOnItAsksForBothNumbers(ScreenTestContext screen) {
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * An account and a card that the menu carries from Account View are neither shown nor
     * looked up: after account 1 was viewed, option 04 shows both numbers empty and no card, and
     * Enter with nothing typed is 'No input received'.
     */
    @TestTemplate
    void numbersCarriedFromAccountViewAreNeitherShownNorLookedUp(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        assertEquals("Immanuel", shown(screen, "ACSFNAM"), "ACSFNAM");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);

        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * The numbers of a card viewed here are not shown on the next arrival from the menu either:
     * card A shown, F3, option 04: both numbers empty, no card.
     */
    @TestTemplate
    void aCardViewedBeforeIsNotShownOnTheNextArrivalFromTheMenu(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);

        prompt().on(screen);
    }

    /**
     * An arrival from the menu keeps what the menu handed over: after a visit and F3 the main
     * menu still serves the user who signed on. Its option 01 opens Account View, its option 04
     * this screen again.
     */
    @TestTemplate
    void afterAVisitTheMenuStillServesTheUserWhoSignedOn(ScreenTestContext screen) {
        openCardView(screen);
        prompt().on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);
        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        screen.fillIn("OPTION", "01");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        screen.assertNoMessage();
    }

    /**
     * S on row 2 of the first page of the card list: the card of that row is read at once and
     * shown, account 00000000027 and card 0683586198171516 of 'Ward Jones', active, expiring
     * 07/2025, with '   Displaying requested details' and no message; both numbers are protected
     * and no field of the screen can be typed into.
     */
    @TestTemplate
    void aRowSelectedOnTheCardListIsShownWithBothNumbersProtected(ScreenTestContext screen) {
        openCardList(screen);
        assertFirstPageOfTheCardList(screen);

        selectRow(screen, 2);

        showing(ROW_2).fromTheList().on(screen);
        assertEquals("00000000027", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("0683586198171516", typed(screen, "CARDSID"), "CARDSID");
        assertEquals("Ward Jones", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("07", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2025", shown(screen, "EXPYEAR"), "EXPYEAR");
    }

    /**
     * S on row 1: account 00000000050, card 0500024453765740, 'Aniya Von', expiring 03/2023,
     * both numbers protected.
     */
    @TestTemplate
    void theFirstRowOfTheCardListIsShownWithItsOwnNumbers(ScreenTestContext screen) {
        openCardList(screen);

        selectRow(screen, 1);

        showing(ROW_1).fromTheList().on(screen);
        assertEquals("00000000050", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("0500024453765740", typed(screen, "CARDSID"), "CARDSID");
        assertEquals("Aniya Von", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("03", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2023", shown(screen, "EXPYEAR"), "EXPYEAR");
    }

    /**
     * The list transfers on every key it takes for Enter, and that key is still the key of the
     * task here; none of them is F3, so each ends as Enter does: S on row 2 sent with F5, and S
     * on row 1 sent with F13, show the card of the row with both numbers protected.
     */
    @TestTemplate
    void aRowSelectedWithAKeyTheListTakesForEnterIsShownTheSame(ScreenTestContext screen) {
        openCardList(screen);
        screen.fillIn("CRDSEL2", "S");
        screen.pressFunctionKey("F5");
        showing(ROW_2).fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
        screen.fillIn("CRDSEL1", "S");
        screen.pressFunctionKey("F13");
        showing(ROW_1).fromTheList().on(screen);
    }

    /**
     * A row selected on a card list that was itself started with nothing carried over: the card
     * of row 1 is shown in the same way, both numbers protected, for a terminal nobody signed
     * on at; F3 returns to the list.
     */
    @StartAt("CCLI")
    @TestTemplate
    void aRowSelectedOnAListStartedWithNothingCarriedOverIsShown(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen);

        selectRow(screen, 1);
        showing(ROW_1).fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * Every key of the conversation starts the program again, which looks up what the two
     * numbers hold at that moment and keeps nothing else: 'ABC' with a valid card number is
     * refused; with 00000000001 typed in its place card A is shown, with no message and nothing
     * left of the refusal; Enter with nothing touched shows card A again.
     */
    @TestTemplate
    void everyKeyLooksUpWhatTheScreenHoldsAtThatMoment(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "ABC", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        showing(CARD_A).on(screen);

        screen.pressEnter();
        showing(CARD_A).on(screen);
    }
}
