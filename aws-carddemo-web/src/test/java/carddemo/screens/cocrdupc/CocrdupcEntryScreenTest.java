package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How Credit Card Update is entered (COCRDUPC 0000-MAIN): started with nothing carried over,
 * with Enter and with other keys; from the main menu; from the card list with U on a row; and
 * what it keeps from one key to the next.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcEntryScreenTest extends CocrdupcConversation {

    /**
     * Started with nothing carried over, the program asks for the two numbers: both empty and
     * open, the four fields of the card empty and protected, 'Please enter Account and Card
     * Number', no message, no '*' in the empty numbers. Nothing was received and nothing read:
     * Enter with nothing typed is then answered 'No input received', now with '*' in both.
     */
    @StartAt("CCUP")
    @TestTemplate
    void startedWithNothingCarriedOverItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * Started with nothing carried over, a card can be looked up, changed and saved with nobody
     * signed on: the program reads neither a user id nor a user type.
     */
    @StartAt("CCUP")
    @TestTemplate
    void startedWithNothingCarriedOverACardCanBeSavedWithNobodySignedOn(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);

        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
        assertOtherCardsUnchanged(CARD_A);
    }

    /**
     * Started with F5 and nothing carried over: F5 saves only a validated change, so it is made
     * an Enter without a message and the prompt is shown as for Enter.
     */
    @StartAt(value = "CCUP", key = "F5")
    @TestTemplate
    void startedWithF5ItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);
    }

    /**
     * Started with F12 and nothing carried over: F12 counts only once a card was fetched, so it
     * is made an Enter without a message; Enter with nothing typed is then 'No input received'.
     */
    @StartAt(value = "CCUP", key = "F12")
    @TestTemplate
    void startedWithF12ItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /** Started with F7, a key the program never uses, and nothing carried over: the prompt, no message. */
    @StartAt(value = "CCUP", key = "F7")
    @TestTemplate
    void startedWithAKeyItDoesNotUseItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);
    }

    /** Started with F24, which is F12, and nothing carried over: the prompt, no message. */
    @StartAt(value = "CCUP", key = "F24")
    @TestTemplate
    void startedWithF24ItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);
    }

    /**
     * Started with Clear and nothing carried over: the prompt, no message; the numbers of card A
     * typed there and Enter show the card.
     */
    @StartAt(value = "CCUP", key = "CLEAR")
    @TestTemplate
    void startedWithClearItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /** Started with PA1 and nothing carried over: the prompt, no message. */
    @StartAt(value = "CCUP", key = "PA1")
    @TestTemplate
    void startedWithPa1ItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);
    }

    /** Started with PA2 and nothing carried over: the prompt, no message. */
    @StartAt(value = "CCUP", key = "PA2")
    @TestTemplate
    void startedWithPa2ItAsksForTheTwoNumbers(ScreenTestContext screen) {
        prompt().on(screen);
    }

    /**
     * Option 05 of the main menu shows the prompt exactly as a start with nothing carried over
     * does: nothing in any field, only the two numbers open, no message.
     */
    @TestTemplate
    void enteredFromTheMainMenuItAsksForTheTwoNumbers(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * The main menu reached with nobody signed on (the program started with F3) enters the
     * screen with option 05 all the same: the prompt, a card looked up, changed and saved, and F3
     * back to the main menu. Neither the user id nor the user type is read.
     */
    @StartAt(value = "CCUP", key = "F3")
    @TestTemplate
    void enteredFromTheMainMenuWithNobodySignedOnACardCanBeSaved(ScreenTestContext screen) {
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * An account and a card number the menu still carries from Account View are neither shown
     * nor looked up: after account 1 was viewed, option 05 shows the prompt with both numbers
     * empty, and Enter with nothing typed is 'No input received'.
     */
    @TestTemplate
    void numbersLeftByAccountViewAreNotShown(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        choose(screen, "01");
        screen.assertScreenId("COACTVWC");
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        screen.assertField("ACCTSID", "00000000001");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * An arrival from the menu keeps what the menu handed over: F3 on the prompt leads back to
     * the main menu, whose options go on working for the user who signed on, the card list and
     * this screen among them.
     */
    @TestTemplate
    void anArrivalFromTheMenuKeepsTheConversationOfTheMenu(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "03");
        assertFirstPageOfTheCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "05");
        prompt().on(screen);
    }

    /**
     * U on row 2 of the card list and Enter: the card of the row is read and shown for editing
     * without anything being typed here: account 00000000027 and card 0683586198171516, both
     * protected; 'WARD JONES' in upper case, 'Y', '07', '2025', all four open; 'Details of
     * selected card shown above'; no message.
     */
    @TestTemplate
    void enteredFromTheCardListTheCardOfTheRowIsShown(ScreenTestContext screen) {
        openFromTheList(screen, 2);

        showing(ROW_2).on(screen);
        screen.assertField("ACCTSID", "00000000027");
        screen.assertField("CARDSID", "0683586198171516");
        screen.assertField("CRDNAME", "WARD JONES");
    }

    /**
     * U on row 1: the first card of the file, whose numbers begin with zeros: account
     * 00000000050, card 0500024453765740, 'ANIYA VON', 'Y', '03', '2023'. Enter with nothing
     * touched finds no change: the fetched image came with the arrival.
     */
    @TestTemplate
    void enteredFromTheCardListWithTheFirstRowItsCardIsShown(ScreenTestContext screen) {
        openFromTheList(screen, 1);
        showing(ROW_1).on(screen);

        screen.pressEnter();
        showing(ROW_1).message(NO_CHANGE).on(screen);
    }

    /**
     * The card number of the row is handed over as its sixteen characters and the card is read
     * by them, whatever they are: a card whose number holds a letter, reached on the list through
     * the filter of its account, is shown for editing, found unchanged by Enter, changed and
     * saved under its own number, and F3 returns to the list.
     */
    @TestTemplate
    void aCardWhoseNumberHoldsALetterIsHandedOverAndSavedUnderThatNumber(ScreenTestContext screen) {
        Card lettered = new Card("4000000000J00001", "00000000090", "321", "Lettered Card", "2030-01-31", "Y");
        reseed(data -> {
            seed(data);
            data.add(ScreenData.File.CARDDAT, lettered.record());
        });
        openCardList(screen);
        screen.fillIn("ACCTSID", "00000000090");
        screen.pressEnter();
        screen.assertScreenId("COCRDLIC");
        screen.assertField("CRDNUM1", "4000000000J00001");

        selectForUpdate(screen, 1);
        showing(lettered).on(screen);
        screen.pressEnter();
        showing(lettered).message(NO_CHANGE).on(screen);

        screen.fillIn("EXPMON", "02");
        screen.pressEnter();
        validated(lettered).month("02").on(screen);
        screen.pressFunctionKey("F5");
        saved(lettered).month("02").on(screen);
        assertSaved(screen, "4000000000J00001", "00000000090", "LETTERED CARD", "2030-02-31", "Y");
        for (Card card : CARDS) {
            assertOnFile(card);
        }

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * A card list that was itself started with nothing carried over hands over the same: U on
     * row 1 shows card 0500024453765740 for editing, it is changed and saved with nobody signed
     * on, and F3 returns to the list.
     */
    @StartAt("CCLI")
    @TestTemplate
    void enteredFromACardListStartedWithNothingTheCardIsShownAndSaved(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen);
        selectForUpdate(screen, 1);
        showing(ROW_1).on(screen);

        screen.fillIn("EXPMON", "04");
        screen.pressEnter();
        validated(ROW_1).month("04").on(screen);
        screen.pressFunctionKey("F5");
        saved(ROW_1).month("04").on(screen);
        assertSaved(screen, "0500024453765740", "00000000050", "ANIYA VON", "2023-04-09", "Y");

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * The list transfers on every key it takes for Enter, and the key pressed there is still
     * the key of this program's first task. U on row 2 sent with F5 shows the card and saves
     * nothing; sent with F12 it shows the card; sent with F2 it shows the card. No record
     * changes.
     */
    @TestTemplate
    void enteredFromTheCardListWithAnotherKeyThanEnterTheCardIsShown(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCardList(screen);

        for (String key : new String[] {"F5", "F12", "F2"}) {
            markForUpdate(screen, 2);
            screen.pressFunctionKey(key);
            showing(ROW_2).on(screen);
            screen.pressFunctionKey("F3");
            assertFirstPageOfTheCardList(screen);
        }
        assertNothingWritten(asSeeded);
    }

    /**
     * Only what the program returns with and what the terminal sends back carries over from one
     * key to the next. The fetched card does: Enter with nothing touched finds no change. The
     * validated change does: Enter on the validated page shows the same page with the typed 'N'.
     * The message does not: the answer after 'No change detected' carries none.
     */
    @TestTemplate
    void theFetchedCardAndTheValidatedChangeAreKeptFromKeyToKey(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * After the card list was left with F3, option 05 of the menu shows the prompt as on any
     * arrival from the menu.
     */
    @TestTemplate
    void enteredFromTheMenuAfterTheCardListItAsksForTheTwoNumbers(ScreenTestContext screen) {
        openCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /**
     * The same with nobody signed on: the card list started with nothing carried over, F3 to the
     * menu, option 05: the prompt.
     */
    @StartAt("CCLI")
    @TestTemplate
    void enteredFromTheMenuAfterACardListStartedWithNothingItAsksForTheTwoNumbers(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
    }

    /**
     * Clear on the first page of an arrival from the menu is an Enter that brings nothing:
     * 'No input received'.
     */
    @TestTemplate
    void clearOnTheFirstPageOfAnArrivalBringsNothing(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        Keys.clear(screen);
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }
}
