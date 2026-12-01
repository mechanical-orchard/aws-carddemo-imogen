package carddemo.screens.cocrdupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What each key does in each state of the conversation (COCRDUPC 0000-MAIN 413-542 and
 * 2000-DECIDE-ACTION): Enter, F5 and its double F17, F12 and its double F24, every other
 * function key, and Clear and the PA keys, which bring no field with them. The program has no
 * message for a key it does not use: such a key is answered as Enter.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcKeysScreenTest extends CocrdupcConversation {

    /** The function keys the program gives no meaning of their own, a choice of them. */
    private static final List<String> OTHER_KEYS = List.of("F1", "F2", "F4", "F6", "F7", "F8", "F9", "F10", "F11",
            "F13", "F14", "F16", "F18", "F19", "F20", "F21", "F22", "F23");

    private static void press(ScreenTestContext screen, String key) {
        switch (key) {
            case "ENTER" -> screen.pressEnter();
            case "CLEAR" -> Keys.clear(screen);
            case "PA1" -> Keys.pa1(screen);
            case "PA2" -> Keys.pa2(screen);
            default -> screen.pressFunctionKey(key);
        }
    }

    /**
     * Enter on the prompt with both numbers valid reads the card and shows it for editing: the
     * numbers become protected, the four fields of the card open.
     */
    @TestTemplate
    void enterOnThePromptWithBothNumbersShowsTheCard(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
        screen.assertField("CRDNAME", "IMMANUEL KESSLER");
        screen.assertField("CRDSTCD", "Y");
        screen.assertField("EXPMON", "05");
        screen.assertField("EXPYEAR", "2025");
    }

    /**
     * On the prompt F5, F12, F24 and keys the program does not use are an Enter with no message
     * of their own: with nothing typed each is answered 'No input received'.
     */
    @TestTemplate
    void onThePromptEveryOtherKeyIsAnEnter(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        for (String key : List.of("F5", "F12", "F1", "F7", "F24", "F17")) {
            screen.pressFunctionKey(key);
            asking(STAR, STAR).message(NO_INPUT).on(screen);
        }
    }

    /**
     * On the prompt the numbers of a card sent with F12, with F5 or with F2 look the card up as
     * Enter does.
     */
    @TestTemplate
    void onThePromptNumbersSentWithAnotherKeyLookTheCardUp(ScreenTestContext screen) {
        openCardUpdate(screen);

        for (String key : List.of("F12", "F5", "F2")) {
            prompt().on(screen);
            typeNumbers(screen, CARD_A.account(), CARD_A.number());
            screen.pressFunctionKey(key);
            showing(CARD_A).on(screen);
            screen.pressFunctionKey("F3");
            assertMainMenu(screen);
            choose(screen, "05");
        }
    }

    /**
     * Enter on a shown card: with nothing changed 'No change detected with respect to values
     * fetched.'; with a change that fails an edit the refusal; with a change that passes 'Changes
     * validated.Press F5 to save'. No Enter writes anything.
     */
    @TestTemplate
    void enterOnAShownCardComparesThenEdits(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);

        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);

        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).month("13").message(MONTH_REFUSED).on(screen);

        screen.pressEnter();
        refused(CARD_A).month("13").message(MONTH_REFUSED).on(screen);

        screen.fillIn("EXPMON", "11");
        screen.pressEnter();
        validated(CARD_A).month("11").on(screen);
        assertNothingWritten(asSeeded);
    }

    /**
     * F5 on a shown card is an Enter: a change is validated, not saved, and the record stays as
     * it was. Only the F5 pressed on the validated page saves.
     */
    @TestTemplate
    void f5OnAShownCardValidatesAndOnlyTheNextF5Saves(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDSTCD", "N");
        screen.pressFunctionKey("F5");
        validated(CARD_A).status("N").on(screen);
        assertOnFile(CARD_A);

        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");
    }

    /**
     * F5 and F17 with nothing changed are answered as Enter: 'No change detected'. On a refused
     * page F5 with nothing touched refuses again. Nothing is written.
     */
    @TestTemplate
    void f5WithNothingToSaveIsAnsweredAsEnter(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);

        screen.pressFunctionKey("F5");
        showing(CARD_A).message(NO_CHANGE).on(screen);
        screen.pressFunctionKey("F17");
        showing(CARD_A).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDSTCD", "X");
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).on(screen);
        screen.pressFunctionKey("F5");
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).on(screen);
        screen.pressFunctionKey("F17");
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).on(screen);
        assertNothingWritten(asSeeded);
    }

    /**
     * F12 on a shown card with nothing touched, entered from the menu: the fields are compared
     * first, so the card is shown again with 'No change detected with respect to values
     * fetched.'; the same for F24.
     */
    @TestTemplate
    void f12OnAShownCardUntouchedShowsItAgainWithTheNoChangeMessage(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.pressFunctionKey("F12");
        showing(CARD_A).message(NO_CHANGE).on(screen);
        screen.pressFunctionKey("F24");
        showing(CARD_A).message(NO_CHANGE).on(screen);
    }

    /**
     * F12 with changes typed that would pass every edit, entered from the menu: the typed
     * values are dropped, the card is shown as on file, no message, nothing written.
     */
    @TestTemplate
    void f12WithValidChangesTypedDropsThem(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "JOHN SMITH");
        screen.fillIn("EXPMON", "11");
        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);
        assertOnFile(CARD_A);

        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
    }

    /**
     * F12 with a change typed that fails an edit, entered from the menu: the card is shown as on
     * file, in the state of a shown card, but the message of the abandoned input stays: month 13
     * and F12 show month 05 with 'Card expiry month must be between 1 and 12'.
     */
    @TestTemplate
    void f12WithARefusedValueTypedShowsTheCardWithTheMessageOfTheEdit(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("EXPMON", "13");
        screen.pressFunctionKey("F12");
        showing(CARD_A).message(MONTH_REFUSED).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * F12 on a refused page, entered from the menu: the refused values come back with the key
     * and are edited again, then the card is read again: it is shown as on file, without '*',
     * with the message of the first failing edit. A blanked name: 'Card name not provided'; all
     * four wrong: the message of the name; status and month wrong: the message of the status.
     */
    @TestTemplate
    void f12OnARefusedPageShowsTheCardWithTheMessageOfTheFirstFailingEdit(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.clearField("CRDNAME");
        screen.pressEnter();
        refused(CARD_A).name(STAR).message(NO_NAME).on(screen);
        screen.pressFunctionKey("F12");
        showing(CARD_A).message(NO_NAME).on(screen);

        screen.fillIn("CRDNAME", "J0HN");
        screen.fillIn("CRDSTCD", "X");
        screen.fillIn("EXPMON", "13");
        screen.fillIn("EXPYEAR", "1900");
        screen.pressEnter();
        refused(CARD_A).name("J0HN").status("X").month("13").year("1900").message(NAME_REFUSED).on(screen);
        screen.pressFunctionKey("F24");
        showing(CARD_A).message(NAME_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "X");
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).on(screen);
        screen.pressFunctionKey("F12");
        showing(CARD_A).message(STATUS_REFUSED).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * Enter on a refused page edits again: the field in error corrected validates; another field
     * made wrong instead is refused with the message of the first failing edit in the order
     * name, status, month, year.
     */
    @TestTemplate
    void enterOnARefusedPageEditsAgain(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("EXPYEAR", "1900");
        screen.pressEnter();
        refused(CARD_A).year("1900").message(YEAR_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "X");
        screen.pressEnter();
        refused(CARD_A).status("X").year("1900").message(STATUS_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        refused(CARD_A).status("N").year("1900").message(YEAR_REFUSED).on(screen);

        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(CARD_A).status("N").year("2026").on(screen);
    }

    /**
     * F12 in a conversation entered from the card list receives nothing and edits nothing: the
     * card is read again by the numbers of the row. Pressed at once it shows the card with no
     * message (not 'No change detected'); with month 13 typed it shows the card with no message;
     * on a refused page (F24) the same.
     */
    @TestTemplate
    void f12EnteredFromTheListShowsTheCardAgainWithNoMessage(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        showing(ROW_2).on(screen);

        screen.pressFunctionKey("F12");
        showing(ROW_2).on(screen);

        screen.fillIn("EXPMON", "13");
        screen.pressFunctionKey("F12");
        showing(ROW_2).on(screen);

        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(ROW_2).month("13").message(MONTH_REFUSED).on(screen);
        screen.pressFunctionKey("F24");
        showing(ROW_2).on(screen);
        assertOnFile(ROW_2);
    }

    /**
     * F12 on a validated change entered from the card list: the change is abandoned, the card
     * of the row is shown as on file with its four fields open again, and nothing is written.
     */
    @TestTemplate
    void f12OnAValidatedChangeEnteredFromTheListAbandonsIt(ScreenTestContext screen) {
        openFromTheList(screen, 2);

        screen.fillIn("CRDNAME", "JOHN SMITH");
        screen.pressEnter();
        validated(ROW_2).name("JOHN SMITH").on(screen);
        screen.pressFunctionKey("F12");
        showing(ROW_2).on(screen);
        assertOnFile(ROW_2);
    }

    /**
     * F12 on a validated change entered from the menu cancels the save: the card is shown as on
     * file, its four fields open again, no message, the record unchanged. An F5 after that is an
     * Enter and saves nothing.
     */
    @TestTemplate
    void f12OnAValidatedChangeCancelsTheSave(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);

        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);
        assertOnFile(CARD_A);

        screen.pressFunctionKey("F5");
        showing(CARD_A).message(NO_CHANGE).on(screen);
        assertOnFile(CARD_A);
    }

    /** F24 on a validated change is F12: the save is canceled and the card shown as on file. */
    @TestTemplate
    void f24OnAValidatedChangeCancelsTheSave(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDNAME", "JOHN SMITH");
        screen.fillIn("CRDSTCD", "N");
        screen.fillIn("EXPMON", "12");
        screen.fillIn("EXPYEAR", "2099");
        screen.pressEnter();
        validated(CARD_A).name("JOHN SMITH").status("N").month("12").year("2099").on(screen);

        screen.pressFunctionKey("F24");
        showing(CARD_A).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * After a save, entered from the menu, the next key receives nothing and asks for the next
     * card: the prompt with both numbers empty and no message. The same for Enter, F5 (no second
     * save), F12, F24 and a key the program does not use.
     */
    @TestTemplate
    void afterASaveEveryKeyButF3AsksForTheNextCard(ScreenTestContext screen) {
        openCardUpdate(screen);
        String month = "05";
        for (String key : List.of("ENTER", "F5", "F12", "F24", "F2")) {
            prompt().on(screen);
            lookUp(screen, CARD_A);
            month = String.format("%02d", Integer.parseInt(month) + 1);
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            screen.pressFunctionKey("F5");
            saved(CARD_A).month(month).on(screen);
            String onFile = HexFormat.of().formatHex(recordOnFile(CARD_A.number()));

            press(screen, key);
            prompt().on(screen);
            assertEquals(onFile, HexFormat.of().formatHex(recordOnFile(CARD_A.number())),
                    "the record after " + key + " on the page of the save");
        }
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-10-20", "Y");

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /** After a save Clear, PA1 and PA2 ask for the next card like any other key. */
    @TestTemplate
    void afterASaveClearAndThePaKeysAskForTheNextCard(ScreenTestContext screen) {
        openCardUpdate(screen);
        String month = "05";
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            prompt().on(screen);
            lookUp(screen, CARD_A);
            month = String.format("%02d", Integer.parseInt(month) + 1);
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            screen.pressFunctionKey("F5");
            saved(CARD_A).month(month).on(screen);

            press(screen, key);
        }
        prompt().on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-08-20", "Y");
    }

    /**
     * After a save that failed, entered from the menu, the next key receives nothing: numbers
     * typed into the two open fields of that page are ignored and the prompt comes back empty;
     * typed again there they show the card.
     */
    @TestTemplate
    void afterAFailedSaveNumbersTypedOnThatPageAreIgnored(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        deleteCard(CARD_A.number());
        screen.pressFunctionKey("F5");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);

        typeNumbers(screen, "00000000002", "0923877193247330");
        screen.pressEnter();
        prompt().on(screen);

        lookUp(screen, "00000000002", "0923877193247330");
        showing(CARD_B).on(screen);
    }

    /**
     * After a save that failed every key but F3 asks for the next card: F5, F12, a key the
     * program does not use, Clear and PA1 each show the prompt.
     */
    @TestTemplate
    void afterAFailedSaveEveryKeyButF3AsksForTheNextCard(ScreenTestContext screen) throws Exception {
        openCardUpdate(screen);
        int next = 10;
        for (String key : List.of("F5", "F12", "F7", "CLEAR", "PA1")) {
            Card card = CARDS.get(next++);
            prompt().on(screen);
            lookUp(screen, card);
            screen.fillIn("CRDSTCD", "N");
            screen.pressEnter();
            deleteCard(card.number());
            screen.pressFunctionKey("F5");
            failed(card).status("N").message(NOT_LOCKED).on(screen);

            press(screen, key);
        }
        prompt().on(screen);
    }

    /**
     * On the validated page Enter and every key that is neither F3, F5 nor F12 show the same
     * page again: the validated values, every field protected, the second key line visible, no
     * message; nothing is edited again and nothing saved.
     */
    @TestTemplate
    void onTheValidatedPageEveryOtherKeyShowsItAgain(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);

        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        for (String key : List.of("F1", "F4", "F9", "F16", "F23")) {
            screen.pressFunctionKey(key);
            validated(CARD_A).status("N").on(screen);
        }
        assertOnFile(CARD_A);
    }

    /**
     * F5 on the validated page saves: 'Changes committed to database', no message, every field
     * protected, and the record holds the new month with the day it had.
     */
    @TestTemplate
    void f5OnTheValidatedPageSaves(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);

        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
    }

    /**
     * A key the program does not use is an Enter on a shown card too, and F17 is F5: status 'N'
     * sent with F7 is validated, F17 then saves it.
     */
    @TestTemplate
    void f7ValidatesLikeEnterAndF17SavesLikeF5(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDSTCD", "N");
        screen.pressFunctionKey("F7");
        validated(CARD_A).status("N").on(screen);
        assertOnFile(CARD_A);

        screen.pressFunctionKey("F17");
        saved(CARD_A).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");
    }

    /**
     * On a shown card every function key the program does not use is an Enter: with nothing
     * touched each is answered 'No change detected with respect to values fetched.'.
     */
    @TestTemplate
    void onAShownCardEveryOtherKeyIsAnEnter(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String key : OTHER_KEYS) {
            screen.pressFunctionKey(key);
            showing(CARD_A).message(NO_CHANGE).on(screen);
        }
    }

    /**
     * Clear, PA1 and PA2 on the prompt bring no field: whatever was typed, the program has
     * received nothing and answers 'No input received' with '*' in both numbers; no card is
     * looked up.
     */
    @TestTemplate
    void clearAndThePaKeysOnThePromptBringNoNumbers(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            typeNumbers(screen, CARD_A.account(), CARD_A.number());
            press(screen, key);
            asking(STAR, STAR).message(NO_INPUT).on(screen);
        }

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /**
     * Clear on a shown card brings no field: all four fields of the card count as not supplied
     * and are refused, the first message being that of the name, each shown as '*'; the two
     * numbers come back empty and stay protected. PA1 and PA2 on that page give the same again.
     */
    @TestTemplate
    void clearOnAShownCardRefusesAllFourFieldsAndEmptiesTheNumbers(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        Keys.clear(screen);
        Page nothingReceived = refused(CARD_A).account("").number("").name(STAR).status(STAR).month(STAR).year(STAR)
                .message(NO_NAME);
        nothingReceived.on(screen);
        Keys.pa1(screen);
        nothingReceived.on(screen);
        Keys.pa2(screen);
        nothingReceived.on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * After Clear emptied the numbers of a shown card, the fetched card is still remembered:
     * values typed into the four fields validate. But F5 then reads for update with the card
     * number the screen sends back, which is empty: 'Could not lock record for update', and the
     * record is unchanged. The next key asks for the next card.
     */
    @TestTemplate
    void aSaveAfterClearEmptiedTheNumbersCannotLockTheRecord(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        Keys.clear(screen);

        screen.fillIn("CRDNAME", "NEW NAME");
        screen.fillIn("CRDSTCD", "Y");
        screen.fillIn("EXPMON", "05");
        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(CARD_A).account("").number("").name("NEW NAME").year("2026").on(screen);

        screen.pressFunctionKey("F5");
        failed(CARD_A).account("").number("").name("NEW NAME").year("2026").message(NOT_LOCKED).on(screen);
        assertOnFile(CARD_A);

        screen.pressEnter();
        prompt().on(screen);
    }

    /**
     * Clear on a shown card entered from the card list is not F12: the four fields are refused
     * as not supplied and the numbers come back empty. F12 then reads the card of the row again
     * and shows it.
     */
    @TestTemplate
    void clearOnAShownCardEnteredFromTheListThenF12ShowsTheCardAgain(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        showing(ROW_2).on(screen);

        Keys.clear(screen);
        refused(ROW_2).account("").number("").name(STAR).status(STAR).month(STAR).year(STAR).message(NO_NAME)
                .on(screen);

        screen.pressFunctionKey("F12");
        showing(ROW_2).on(screen);
    }

    /**
     * Clear on the validated page brings no field and edits nothing: the page stays validated
     * but is built from what was received, which is nothing: all six fields empty and protected,
     * 'Changes validated.Press F5 to save', the second key line visible. F5 then reads for update
     * with an empty card number: 'Could not lock record for update', 'Changes unsuccessful.
     * Please try again', the record unchanged.
     */
    @TestTemplate
    void clearOnTheValidatedPageEmptiesItAndTheSaveThenFails(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);

        Keys.clear(screen);
        validated(CARD_A).account("").number("").noDetails().on(screen);

        screen.pressFunctionKey("F5");
        failed(CARD_A).account("").number("").noDetails().message(NOT_LOCKED).on(screen);
        assertOnFile(CARD_A);

        Keys.pa1(screen);
        prompt().on(screen);
    }

    /** PA1 and PA2 on the validated page empty it as Clear does, and it stays validated. */
    @TestTemplate
    void thePaKeysOnTheValidatedPageEmptyIt(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);

        Keys.pa1(screen);
        validated(CARD_A).account("").number("").noDetails().on(screen);
        Keys.pa2(screen);
        validated(CARD_A).account("").number("").noDetails().on(screen);
        assertOnFile(CARD_A);
    }
}
