package carddemo.screens.cocrdslc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of Credit Card View once its screen is shown (COCRDSLC 0000-MAIN with
 * YYYY-STORE-PFKEY of CSSTRPFY): Enter looks the card up; every function key but F3 and F15 is
 * taken as Enter, and so are Clear, PA1 and PA2, which send no field; there is no invalid-key
 * message. The same holds when the screen was entered from the card list, where both numbers
 * are protected and still come back with every key. F3 and F15 are in CocrdslcExitScreenTest.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcKeysScreenTest extends CocrdslcConversation {

    /**
     * Enter with an account number and a card number shows the card: the name, the active
     * status, the month and the year of expiry, '   Displaying requested details' and no
     * message; both numbers stay as typed and open.
     */
    @TestTemplate
    void enterWithBothNumbersShowsTheCard(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "9680294154603697");

        new Shown().account("00000000001").card("9680294154603697").details(CARD_A).on(screen);
    }

    /**
     * Other numbers typed over the ones shown replace every field: after a card whose name
     * fills the field, a card with no name and no date leaves nothing of the first on the
     * screen; then card B with all its values.
     */
    @TestTemplate
    void otherNumbersTypedOverTheOnesShownReplaceEveryField(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_FULL_NAME);
        showing(CARD_FULL_NAME).on(screen);

        lookUp(screen, CARD_NO_DATE);
        showing(CARD_NO_DATE).on(screen);

        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
    }

    /**
     * Every function key from F1 to F24 but F3 and F15 looks the card up exactly as Enter does:
     * each one in turn shows the card typed with it and no message. 'Invalid key pressed' is
     * never shown.
     */
    @TestTemplate
    void everyOtherFunctionKeyLooksTheCardUpAsEnterDoes(ScreenTestContext screen) {
        openCardView(screen);

        for (int key = 1; key <= 24; key++) {
            if (key == 3 || key == 15) {
                continue;
            }
            Card card = key % 2 == 1 ? CARD_A : CARD_B;
            screen.fillIn("ACCTSID", card.account());
            screen.fillIn("CARDSID", card.number());
            screen.pressFunctionKey("F" + key);
            showing(card).on(screen);
        }
    }

    /**
     * A function key with nothing typed is answered as Enter with nothing typed: F7 on the
     * first display gives 'No input received' with '*' in both numbers, and F19, F1 and F13
     * after it give the same.
     */
    @TestTemplate
    void aFunctionKeyWithNothingTypedIsAnsweredAsEnterWithNothingTyped(ScreenTestContext screen) {
        openCardView(screen);

        for (String key : new String[] {"F7", "F19", "F1", "F13"}) {
            screen.pressFunctionKey(key);
            prompt().account("*").card("*").message(NO_INPUT).on(screen);
        }
    }

    /**
     * A function key with a number that is refused is answered with the refusal of Enter: 'ABC'
     * with a valid card number sent with F12 gives 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11
     * DIGIT NUMBER' and the account number is not shown again; F2, F4 and F24 with nothing
     * touched then each give 'Account number not provided' with '*'.
     */
    @TestTemplate
    void aFunctionKeyWithARefusedNumberIsAnsweredWithTheRefusal(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.fillIn("CARDSID", CARD_A.number());
        screen.pressFunctionKey("F12");
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        for (String key : new String[] {"F2", "F4", "F24"}) {
            screen.pressFunctionKey(key);
            prompt().account("*").card(CARD_A.number()).message(NO_ACCOUNT).on(screen);
        }
    }

    /**
     * A function key on a card shown, with nothing touched, shows the card again: F8, F5, F10
     * and F20 on card A. A card number that no card has, sent with F9, gets the not-found
     * answer of Enter.
     */
    @TestTemplate
    void aFunctionKeyOnACardShownShowsItAgain(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        for (String key : new String[] {"F8", "F5", "F10", "F20"}) {
            screen.pressFunctionKey(key);
            showing(CARD_A).on(screen);
        }

        screen.fillIn("CARDSID", NO_SUCH_CARD);
        screen.pressFunctionKey("F9");
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);
    }

    /**
     * Clear sends no field. On the first display it is answered as two numbers nobody supplied:
     * 'No input received', '*' in both, no card. On a card shown it is answered the same,
     * whatever the screen showed: the card is gone. The conversation goes on from there.
     */
    @TestTemplate
    void clearIsAnsweredAsTwoNumbersNobodySupplied(ScreenTestContext screen) {
        openCardView(screen);

        Keys.clear(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        Keys.clear(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
    }

    /**
     * PA1 sends no field and is answered like Clear: 'No input received' with '*' in both
     * numbers on the first display, on a card shown and after a refused number.
     */
    @TestTemplate
    void pa1IsAnsweredAsTwoNumbersNobodySupplied(ScreenTestContext screen) {
        openCardView(screen);

        Keys.pa1(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);

        Keys.pa1(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_A.account(), "ABC");
        prompt().account(CARD_A.account()).message(CARD_REFUSED).on(screen);

        Keys.pa1(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * PA2 sends no field and is answered like Clear: 'No input received' with '*' in both
     * numbers on the first display, on a card shown and after a card that was not found.
     */
    @TestTemplate
    void pa2IsAnsweredAsTwoNumbersNobodySupplied(ScreenTestContext screen) {
        openCardView(screen);

        Keys.pa2(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_MARKS);
        showing(CARD_MARKS).on(screen);

        Keys.pa2(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);

        Keys.pa2(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * Enter with nothing touched repeats the answer of what the screen shows, because both
     * numbers come back as shown: a card shown is shown again; the not-found message is given
     * again with both numbers; after 'No input received' the two '*' come back and count as
     * nothing.
     */
    @TestTemplate
    void enterWithNothingTouchedRepeatsTheAnswerOfWhatTheScreenShows(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.pressEnter();
        showing(CARD_A).on(screen);

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);
        screen.pressEnter();
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);

        screen.clearField("ACCTSID");
        screen.clearField("CARDSID");
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * Enter with nothing touched after one number was not supplied: the '*' comes back and is
     * read as nothing, the other number comes back as shown, and the answer is the same again:
     * 'Account number not provided', and 'Card number not provided'.
     */
    @TestTemplate
    void enterWithNothingTouchedAfterAMissingNumberAsksForItAgain(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("CARDSID", CARD_A.number());
        screen.pressEnter();
        prompt().account("*").card(CARD_A.number()).message(NO_ACCOUNT).on(screen);
        screen.pressEnter();
        prompt().account("*").card(CARD_A.number()).message(NO_ACCOUNT).on(screen);

        screen.fillIn("ACCTSID", CARD_A.account());
        screen.clearField("CARDSID");
        screen.pressEnter();
        prompt().account(CARD_A.account()).card("*").message(NO_CARD).on(screen);
        screen.pressEnter();
        prompt().account(CARD_A.account()).card("*").message(NO_CARD).on(screen);
    }

    /**
     * Enter with nothing touched after a refusal changes the answer, because the refused number
     * was not sent back to the screen. 'ABC' with a valid card number: the account message with
     * the account number empty; then 'Account number not provided' with '*'. 00000000001 with
     * 'ABC': the card message with the card number empty; then 'Card number not provided' with
     * '*'. 'ABC' with 'XYZ': the account message with both empty; then 'No input received' with
     * '*' in both.
     */
    @TestTemplate
    void enterWithNothingTouchedAfterARefusalFindsTheRefusedNumberGone(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "ABC", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);
        screen.pressEnter();
        prompt().account("*").card(CARD_A.number()).message(NO_ACCOUNT).on(screen);

        lookUp(screen, "00000000001", "ABC");
        prompt().account("00000000001").message(CARD_REFUSED).on(screen);
        screen.pressEnter();
        prompt().account("00000000001").card("*").message(NO_CARD).on(screen);

        lookUp(screen, "ABC", "XYZ");
        prompt().message(ACCOUNT_REFUSED).on(screen);
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
    }

    /**
     * Enter in a conversation that came from the card list: the two protected numbers come
     * back with the key, pass the edit, and the card is read again by its number; the screen is
     * the same again, both numbers still protected. Every other function key does the same: F5,
     * F7, F8, F12.
     */
    @TestTemplate
    void enterInAConversationFromTheListReadsTheCardOfTheRowAgain(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);

        screen.pressEnter();
        showing(ROW_2).fromTheList().on(screen);

        for (String key : new String[] {"F5", "F7", "F8", "F12"}) {
            screen.pressFunctionKey(key);
            showing(ROW_2).fromTheList().on(screen);
        }
    }

    /**
     * A card deleted between two keys of a conversation from the list is not found on the next
     * key: 'Did not find cards for this search condition', both numbers still shown and
     * protected, the four fields of the card empty.
     */
    @TestTemplate
    void aCardDeletedBetweenTwoKeysOfAConversationFromTheListIsNotFound(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);
        deleteCard(ROW_2.number());

        screen.pressEnter();

        prompt().account(ROW_2.account()).card(ROW_2.number()).message(NOT_FOUND).fromTheList().on(screen);
    }

    /**
     * A card changed between two keys of a conversation from the list shows its new name,
     * status and expiry on the next key.
     */
    @TestTemplate
    void aCardChangedBetweenTwoKeysOfAConversationFromTheListShowsItsNewValues(ScreenTestContext screen)
            throws Exception {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);
        Card changed = ROW_2.changedTo("WARD J", "2031-12-01", "12", "2031", "N");
        rewriteCard(changed);

        screen.pressFunctionKey("F8");

        showing(changed).fromTheList().on(screen);
    }

    /**
     * Clear in a conversation from the list sends no field: 'No input received' with '*' in
     * both numbers, which stay protected, so no number can be typed; Enter sends the two '*'
     * back and gets the same answer; only F3 leads on, to the list.
     */
    @TestTemplate
    void clearInAConversationFromTheListLeavesTwoProtectedAsterisks(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);

        Keys.clear(screen);
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * PA1 and PA2 in a conversation from the list are answered like Clear: 'No input received'
     * with '*' in both protected numbers.
     */
    @TestTemplate
    void pa1AndPa2InAConversationFromTheListLeaveTwoProtectedAsterisks(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 1);
        showing(ROW_1).fromTheList().on(screen);

        Keys.pa1(screen);
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);

        Keys.pa2(screen);
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);
    }
}
