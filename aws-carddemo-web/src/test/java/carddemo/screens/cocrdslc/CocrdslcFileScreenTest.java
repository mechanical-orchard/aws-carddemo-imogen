package carddemo.screens.cocrdslc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The one read of Credit Card View (COCRDSLC 9100-GETCARD-BYACCTCARD): the card file by the
 * whole sixteen-character card number, with its normal, not-found and any-other-response
 * outcome, on an Enter with two valid numbers and on arrival from the card list. Nothing is
 * kept between two keys: every answer reads the file anew. The account number is not part of
 * the key, and the index of cards by account is never read.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcFileScreenTest extends CocrdslcConversation {

    /**
     * The card is found by its whole number and by nothing else: a number that differs from
     * card A's in its last digit is not found although account 00000000001 has a card, and so
     * is a number that only begins like card A's; card A's own number is found.
     */
    @TestTemplate
    void aCardIsFoundByItsWholeNumberOnly(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "9680294154603690");
        prompt().account("00000000001").card("9680294154603690")
                .message("Did not find cards for this search condition").on(screen);

        lookUp(screen, "00000000001", "9680294154600000");
        prompt().account("00000000001").card("9680294154600000")
                .message("Did not find cards for this search condition").on(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
    }

    /**
     * The file is read only when both numbers passed the edit: with the card file taken away,
     * nothing supplied, a missing account number, a refused account number and a refused card
     * number each get their own message and no file error; two valid numbers get the file
     * error.
     */
    @TestTemplate
    void noCardIsReadWhileANumberIsMissingOrRefused(ScreenTestContext screen) throws Exception {
        openCardView(screen);
        takeAwayTheCardFile();

        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        screen.fillIn("CARDSID", CARD_A.number());
        screen.pressEnter();
        prompt().account("*").card(CARD_A.number()).message(NO_ACCOUNT).on(screen);

        lookUp(screen, "ABC", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        lookUp(screen, CARD_A.account(), "ABC");
        prompt().account(CARD_A.account()).message(CARD_REFUSED).on(screen);

        lookUp(screen, CARD_A);
        prompt().account(CARD_A.account()).card(CARD_A.number()).fileNotOpen().on(screen);
    }

    /**
     * A card found shows its four fields from the record: card A as 'Immanuel Kessler', 'Y',
     * '05' and '2025', with '   Displaying requested details', no message and both numbers as
     * typed.
     */
    @TestTemplate
    void aCardFoundShowsItsFourFields(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "9680294154603697");

        showing(CARD_A).on(screen);
        assertEquals("Immanuel Kessler", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Y", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("05", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2025", shown(screen, "EXPYEAR"), "EXPYEAR");
        assertEquals("Displaying requested details", shown(screen, "INFOMSG"), "INFOMSG");
    }

    /**
     * A card number no card has: 'Did not find cards for this search condition', both numbers
     * shown as typed, the four fields of the card empty, 'Please enter Account and Card Number'.
     */
    @TestTemplate
    void aCardNumberNoCardHasIsNotFound(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "1111111111111111");

        prompt().account("00000000001").card("1111111111111111")
                .message("Did not find cards for this search condition").on(screen);
    }

    /**
     * A card number that is not found after a card was shown: the not-found message, and the
     * four fields of the card shown before are empty.
     */
    @TestTemplate
    void aCardNotFoundAfterACardWasShownClearsTheCard(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.fillIn("CARDSID", NO_SUCH_CARD);
        screen.pressEnter();

        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);
    }

    /**
     * The card file cannot be opened: the read ends in the arm for any other response, 'File
     * Error: READ     on CARDDAT   returned RESP ... ,RESP2 ...', both numbers shown as typed,
     * no card. Enter with nothing touched tries the read again; with the file back it shows
     * card A, and the conversation goes on.
     */
    @TestTemplate
    void aCardFileThatCannotBeOpenedIsAFileError(ScreenTestContext screen) throws Exception {
        openCardView(screen);
        takeAwayTheCardFile();

        lookUp(screen, CARD_A);
        prompt().account(CARD_A.account()).card(CARD_A.number()).fileNotOpen().on(screen);

        screen.pressEnter();
        prompt().account(CARD_A.account()).card(CARD_A.number()).fileNotOpen().on(screen);

        putBackTheCardFile(CARDS);
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }

    /**
     * A file error after a card was shown: the message of the failed read, and the four fields
     * of the card shown before are empty.
     */
    @TestTemplate
    void aFileErrorAfterACardWasShownClearsTheCard(ScreenTestContext screen) throws Exception {
        openCardView(screen);
        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
        takeAwayTheCardFile();

        screen.pressEnter();

        prompt().account(CARD_B.account()).card(CARD_B.number()).fileNotOpen().on(screen);
    }

    /**
     * S on the row of a card that was deleted after the list page was shown: the list hands
     * the row over without reading it again, and the card is not found on arrival. 'Did not
     * find cards for this search condition', both numbers of the row shown and protected, the
     * four fields of the card empty. Enter gives the same answer again; F3 returns to the list,
     * which no longer shows the card.
     */
    @TestTemplate
    void aCardDeletedSinceTheListPageWasShownIsNotFoundOnArrival(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        assertFirstPageOfTheCardList(screen);
        deleteCard(ROW_2.number());

        selectRow(screen, 2);
        prompt().account("00000000027").card("0683586198171516")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000027").card("0683586198171516")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen, List.of(CARDS.get(0), CARDS.get(2), CARDS.get(3), CARDS.get(4),
                CARDS.get(5), CARDS.get(6), CARDS.get(7)));
    }

    /**
     * S on a row when the card file can no longer be opened: the file error on arrival, both
     * numbers of the row shown and protected, no card. With the file back, Enter shows the card
     * of the row.
     */
    @TestTemplate
    void aCardFileThatCannotBeOpenedOnArrivalFromTheListIsAFileError(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        assertFirstPageOfTheCardList(screen);
        takeAwayTheCardFile();

        selectRow(screen, 2);
        prompt().account(ROW_2.account()).card(ROW_2.number()).fileNotOpen().fromTheList().on(screen);

        screen.pressEnter();
        prompt().account(ROW_2.account()).card(ROW_2.number()).fileNotOpen().fromTheList().on(screen);

        putBackTheCardFile(CARDS);
        screen.pressEnter();
        showing(ROW_2).fromTheList().on(screen);
    }

    /**
     * The file is read anew for every answer: card A shown; its record rewritten with another
     * name, status 'N' and expiry 2031-12-01; Enter with nothing touched shows 'IMMANUEL K',
     * 'N', '12' and '2031' with no message. Nothing is compared with what was shown before.
     */
    @TestTemplate
    void aCardChangedBetweenTwoKeysShowsItsNewValues(ScreenTestContext screen) throws Exception {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        Card changed = CARD_A.changedTo("IMMANUEL K", "2031-12-01", "12", "2031", "N");
        rewriteCard(changed);

        screen.pressEnter();

        showing(changed).on(screen);
    }

    /**
     * A card deleted between two keys is not found on the next Enter, both numbers shown and
     * the four fields empty; written back, it is shown again on the Enter after.
     */
    @TestTemplate
    void aCardDeletedBetweenTwoKeysIsNotFoundAndShownAgainOnceItIsBack(ScreenTestContext screen) throws Exception {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        deleteCard(CARD_A.number());

        screen.pressEnter();
        prompt().account(CARD_A.account()).card(CARD_A.number()).message(NOT_FOUND).on(screen);

        addCard(CARD_A);
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }

    /**
     * With no card on file the first display is shown as usual, since nothing is read then,
     * and every pair of valid numbers is not found.
     */
    @TestTemplate
    void withAnEmptyCardFileEveryCardIsNotFound(ScreenTestContext screen) {
        reseed(CocrdslcConversation::users);
        openCardView(screen);
        prompt().on(screen);

        lookUp(screen, CARD_A);
        prompt().account(CARD_A.account()).card(CARD_A.number()).message(NOT_FOUND).on(screen);

        lookUp(screen, CARD_B);
        prompt().account(CARD_B.account()).card(CARD_B.number()).message(NOT_FOUND).on(screen);
    }

    /**
     * A card whose account number is zero, selected on the list: the card is read by its
     * number and shown, with the account number empty and protected. Any key but F3 then
     * receives an empty account number: 'Account number not provided' with '*', the card gone,
     * and the same on every further key; only F3 leads on, to the list.
     */
    @TestTemplate
    void aCardOfAccountZeroIsShownFromTheListOnceAndThenAskedForItsAccount(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, CARDS);
            cardsOnFile(data, List.of(CARD_OF_ACCOUNT_ZERO));
        });
        openCardList(screen);

        selectRow(screen, 1);
        showing(CARD_OF_ACCOUNT_ZERO).account("").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("*").card("0100000000000001").message("Account number not provided").fromTheList().on(screen);

        screen.pressFunctionKey("F8");
        prompt().account("*").card("0100000000000001").message("Account number not provided").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
    }

    /**
     * A card whose account number is zero, looked up by typing: it is shown with any account
     * number that is not zero, which stays in ACCTSID.
     */
    @TestTemplate
    void aCardOfAccountZeroIsShownWithAnyAccountNumberTyped(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, CARDS);
            cardsOnFile(data, List.of(CARD_OF_ACCOUNT_ZERO));
        });
        openCardView(screen);

        lookUp(screen, "00000000005", "0100000000000001");

        showing(CARD_OF_ACCOUNT_ZERO).account("00000000005").on(screen);
    }

    /**
     * A card whose number is sixteen zeros cannot be looked up by typing, sixteen zeros being
     * no card number. Selected on the list it is read and shown, with the card number empty and
     * protected and the account shown. Any key but F3 then receives an empty card number: 'Card
     * number not provided' with '*', the card gone.
     */
    @TestTemplate
    void aCardNumberedZeroIsShownFromTheListOnceAndThenAskedForItsNumber(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, CARDS);
            cardsOnFile(data, List.of(CARD_NUMBER_ZERO));
        });
        openCardList(screen);

        selectRow(screen, 1);
        showing(CARD_NUMBER_ZERO).card("").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000001").card("*").message("Card number not provided").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000001").card("*").message("Card number not provided").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
    }

    /**
     * A card numbered zero typed into the first display: 'Card number not provided'; the card
     * on file is not shown.
     */
    @TestTemplate
    void aCardNumberedZeroCannotBeLookedUpByTyping(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, CARDS);
            cardsOnFile(data, List.of(CARD_NUMBER_ZERO));
        });
        openCardView(screen);

        lookUp(screen, "00000000001", "0000000000000000");

        prompt().account("00000000001").card("*").message("Card number not provided").on(screen);
    }

    /**
     * A card whose number begins with a letter. Typed, the number fails the edit. Selected on
     * the list, the sixteen characters of the row are the key of the read: the card is found
     * and shown with CARDSID holding them, protected. The next key receives those characters,
     * which are not numeric: 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER', the card
     * number empty, the card gone. F3 returns to the list.
     */
    @TestTemplate
    void aCardNumberWithALetterIsShownFromTheListOnceAndRefusedOnTheNextKey(ScreenTestContext screen) {
        Card letterCard = new Card("J000000000000001", "00000000001", "333", "LETTER CARD", "2030-01-31", "01",
                "2030", "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(letterCard));
        });
        openCardList(screen);

        selectRow(screen, 1);
        showing(letterCard).fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER")
                .fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("J000000000000001", shown(screen, "CRDNUM1"), "CRDNUM1");
    }

    /**
     * The same card typed into the first display: the card number is refused and no card is
     * shown.
     */
    @TestTemplate
    void aCardNumberWithALetterCannotBeLookedUpByTyping(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(new Card("J000000000000001", "00000000001", "333", "LETTER CARD", "2030-01-31",
                    "01", "2030", "Y")));
        });
        openCardView(screen);

        lookUp(screen, "00000000001", "J000000000000001");

        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER").on(screen);
    }

    /**
     * A card whose account number on file begins with a letter, selected on the list: the
     * eleven characters of the row arrive as the account number, which is not zero, so the card
     * is shown with ACCTSID holding them, protected. The next key receives those characters,
     * which are not numeric: 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER', the account
     * number empty, the card gone. F3 returns to the list, which shows the row as before.
     */
    @TestTemplate
    void anAccountNumberWithALetterIsShownFromTheListOnceAndRefusedOnTheNextKey(ScreenTestContext screen) {
        Card letterAccount = new Card("4000000000000093", "J0000000001", "333", "LETTER ACCOUNT", "2030-01-31", "01",
                "2030", "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(letterAccount));
        });
        openCardList(screen);
        assertEquals("J0000000001", shown(screen, "ACCTNO1"), "ACCTNO1");

        selectRow(screen, 1);
        showing(letterAccount).fromTheList().on(screen);

        screen.pressEnter();
        prompt().card("4000000000000093").message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER")
                .fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("4000000000000093", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("J0000000001", shown(screen, "ACCTNO1"), "ACCTNO1");
    }

    /**
     * A card whose account number on file is no number at all, eleven asterisks, looked up by
     * typing: the account number of the record is never looked at, so the card is shown with the
     * account number that was typed. Its own eleven asterisks typed as the account number are
     * refused like any value that is not eleven digits, and no card is shown.
     */
    @TestTemplate
    void aCardWhoseAccountNumberOnFileIsNoNumberIsShownWithTheAccountNumberTyped(ScreenTestContext screen) {
        Card marks = new Card("4000000000000090", "***********", "333", "ACCOUNT OF MARKS", "2030-01-31", "01", "2030",
                "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(marks));
        });
        openCardView(screen);

        lookUp(screen, "00000000001", "4000000000000090");
        showing(marks).account("00000000001").on(screen);

        lookUp(screen, "***********", "4000000000000090");
        prompt().card("4000000000000090").message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER").on(screen);
    }

    /**
     * A card whose account number on file holds a mark, '0000*000001', selected on the list: as
     * with a letter, the eleven characters arrive as the account number, are found not to be
     * zero and are shown with the card, protected; the next key receives them and refuses them
     * with the account message, the account number empty, the card gone. F3 returns to the
     * list.
     */
    @TestTemplate
    void anAccountNumberWithAMarkIsShownFromTheListOnceAndRefusedOnTheNextKey(ScreenTestContext screen) {
        Card markedAccount = new Card("4000000000000091", "0000*000001", "333", "ONE MARK", "2030-01-31", "01", "2030",
                "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(markedAccount));
        });
        openCardList(screen);
        assertEquals("0000*000001", shown(screen, "ACCTNO1"), "ACCTNO1");

        selectRow(screen, 1);
        showing(markedAccount).fromTheList().on(screen);

        screen.pressEnter();
        prompt().card("4000000000000091").message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER")
                .fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("0000*000001", shown(screen, "ACCTNO1"), "ACCTNO1");
    }

    /**
     * A card whose number holds a mark, '4000.00000000001', selected on the list: as with a
     * letter, the sixteen characters of the row are the key of the read, the card is found and
     * shown with CARDSID holding them, protected; the next key receives them and refuses them
     * with the card message, the card number empty, the card gone. F3 returns to the list.
     */
    @TestTemplate
    void aCardNumberWithAMarkIsShownFromTheListOnceAndRefusedOnTheNextKey(ScreenTestContext screen) {
        Card markedCard = new Card("4000.00000000001", "00000000001", "333", "POINT CARD", "2030-01-31", "01", "2030",
                "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(markedCard));
        });
        openCardList(screen);
        assertEquals("4000.00000000001", shown(screen, "CRDNUM1"), "CRDNUM1");

        selectRow(screen, 1);
        showing(markedCard).fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER")
                .fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("4000.00000000001", shown(screen, "CRDNUM1"), "CRDNUM1");
    }
}
