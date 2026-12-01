package carddemo.screens.cocrdslc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page of Credit Card View after each answer (COCRDSLC 1200-SETUP-SCREEN-VARS
 * and 1300-SETUP-SCREEN-ATTRS): which fields can be typed into, what the two numbers show, when
 * the '*' appears, what the information line and the message line hold, when the four fields
 * of the card are filled, and how a card record is shown.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcPageScreenTest extends CocrdslcConversation {

    /**
     * Entered from the menu, the account number and the card number can be typed into after
     * every answer, and nothing else ever can: on the first display, with a card shown, after a
     * refusal, after a card not found and after nothing was supplied. Showing a card opens none
     * of its fields.
     */
    @TestTemplate
    void enteredFromTheMenuOnlyTheTwoNumbersCanBeTypedIntoAfterEveryAnswer(ScreenTestContext screen) {
        openCardView(screen);
        prompt().on(screen);
        screen.assertEditable("ACCTSID");
        screen.assertEditable("CARDSID");

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.assertEditable("ACCTSID");
        screen.assertEditable("CARDSID");
        for (String field : DETAIL_FIELDS) {
            screen.assertNotEditable(field);
        }

        lookUp(screen, "ABC", "XYZ");
        prompt().message(ACCOUNT_REFUSED).on(screen);
        screen.assertEditable("ACCTSID");
        screen.assertEditable("CARDSID");

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);
        screen.assertEditable("ACCTSID");
        screen.assertEditable("CARDSID");

        Keys.clear(screen);
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
        screen.assertEditable("ACCTSID");
        screen.assertEditable("CARDSID");
    }

    /**
     * Entered from the card list, no field of the page can be typed into after any answer: with
     * the card shown on arrival, with the card shown again, and with 'No input received' after
     * Clear, the account number and the card number are protected like the other thirteen
     * fields.
     */
    @TestTemplate
    void enteredFromTheListNoFieldCanBeTypedIntoAfterAnyAnswer(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);
        screen.assertNotEditable("ACCTSID");
        screen.assertNotEditable("CARDSID");
        for (String field : DETAIL_FIELDS) {
            screen.assertNotEditable(field);
        }

        screen.pressEnter();
        showing(ROW_2).fromTheList().on(screen);
        screen.assertNotEditable("ACCTSID");
        screen.assertNotEditable("CARDSID");

        Keys.clear(screen);
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);
        screen.assertNotEditable("ACCTSID");
        screen.assertNotEditable("CARDSID");
    }

    /**
     * Where the next typing goes: after a missing or refused card number beside a valid
     * account number, only the card number needs typing to show the card; after a refused
     * account number, only the account number; with a card shown, typing another pair of
     * numbers shows that card.
     */
    @TestTemplate
    void eachRefusalIsMendedByTypingTheNumberInError(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        prompt().account("00000000001").card("*").message(NO_CARD).on(screen);
        screen.fillIn("CARDSID", "9680294154603697");
        screen.pressEnter();
        showing(CARD_A).on(screen);

        screen.fillIn("CARDSID", "968029415460369X");
        screen.pressEnter();
        prompt().account("00000000001").message(CARD_REFUSED).on(screen);
        screen.fillIn("CARDSID", "9680294154603697");
        screen.pressEnter();
        showing(CARD_A).on(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.pressEnter();
        prompt().card("9680294154603697").message(ACCOUNT_REFUSED).on(screen);
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }

    /**
     * Each number is answered for its own fault: a valid account number beside a refused card
     * number is shown again while the card number is emptied, and the reverse; a card that is
     * not found leaves both numbers shown; with a card shown both are shown and nothing is in
     * error.
     */
    @TestTemplate
    void eachNumberIsAnsweredForItsOwnFault(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "ABC");
        prompt().account("00000000001").card("").message(CARD_REFUSED).on(screen);

        lookUp(screen, "35", "9680294154603697");
        prompt().account("").card("9680294154603697").message(ACCOUNT_REFUSED).on(screen);

        lookUp(screen, "00000000001", "1111111111111111");
        prompt().account("00000000001").card("1111111111111111").message(NOT_FOUND).on(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
    }

    /**
     * What the two numbers show after an answer: a number that passed its edit shows exactly
     * the digits received, whether the card was found or not; a refused number shows nothing,
     * the user's '-1' or '1' is gone; a number not supplied shows '*'. Nothing is filled,
     * justified or replaced by a number of the record read.
     */
    @TestTemplate
    void theTwoNumbersShowWhatPassedTheEdit(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "-1", "1");
        prompt().message(ACCOUNT_REFUSED).on(screen);
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", typed(screen, "CARDSID"), "CARDSID");

        lookUp(screen, "00000000099", "0923877193247330");
        showing(CARD_B).account("00000000099").on(screen);
        assertEquals("00000000099", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("0923877193247330", typed(screen, "CARDSID"), "CARDSID");

        screen.clearField("CARDSID");
        screen.pressEnter();
        prompt().account("00000000099").card("*").message(NO_CARD).on(screen);
    }

    /**
     * The '*' in an empty number appears only once the conversation has begun: the first
     * display from the menu shows both numbers empty; Enter with nothing typed then shows '*' in
     * both.
     */
    @TestTemplate
    void theAsteriskAppearsOnlyOnceTheConversationHasBegun(ScreenTestContext screen) {
        openCardView(screen);
        prompt().on(screen);
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", typed(screen, "CARDSID"), "CARDSID");

        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
        assertEquals("*", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("*", typed(screen, "CARDSID"), "CARDSID");
    }

    /**
     * The information line shows one of two texts on every send and is never empty:
     * 'Displaying requested details' when the card was read for this answer, 'Please enter
     * Account and Card Number' in every other case: first display, refusal, card not found and
     * again after a card was shown.
     */
    @TestTemplate
    void theInformationLineSaysWhetherACardWasRead(ScreenTestContext screen) {
        openCardView(screen);
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");

        lookUp(screen, CARD_A);
        assertEquals("Displaying requested details", shown(screen, "INFOMSG"), "INFOMSG");
        showing(CARD_A).on(screen);

        lookUp(screen, "ABC", CARD_A.number());
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");

        lookUp(screen, CARD_B);
        assertEquals("Displaying requested details", shown(screen, "INFOMSG"), "INFOMSG");
        screen.assertNotEditable("INFOMSG");
    }

    /**
     * A message lasts for one answer: after 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT
     * NUMBER' the account number is typed and Enter shows the card with the message line empty;
     * after 'Did not find cards for this search condition' and after 'No input received'
     * likewise.
     */
    @TestTemplate
    void aMessageLastsForOneAnswer(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "ABC", CARD_A.number());
        screen.assertMessage("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER");
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        screen.assertNoMessage();
        showing(CARD_A).on(screen);

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        screen.assertMessage("Did not find cards for this search condition");
        lookUp(screen, CARD_A);
        screen.assertNoMessage();
        showing(CARD_A).on(screen);

        screen.clearField("ACCTSID");
        screen.clearField("CARDSID");
        screen.pressEnter();
        screen.assertMessage("No input received");
        lookUp(screen, CARD_B);
        screen.assertNoMessage();
        showing(CARD_B).on(screen);
    }

    /**
     * The four fields of the card show a value only in the answer that read the card: card A
     * shown, then the card number overtyped with 'ABC' gives the card message and all four
     * empty; card A shown again, then both numbers blanked gives 'No input received' and all
     * four empty.
     */
    @TestTemplate
    void theFourFieldsOfTheCardAreEmptyUnlessThisAnswerReadTheCard(ScreenTestContext screen) {
        openCardView(screen);
        for (String field : DETAIL_FIELDS) {
            assertEquals("", shown(screen, field), field);
        }
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.fillIn("CARDSID", "ABC");
        screen.pressEnter();
        prompt().account(CARD_A.account()).message(CARD_REFUSED).on(screen);
        for (String field : DETAIL_FIELDS) {
            assertEquals("", shown(screen, field), field);
        }

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.clearField("ACCTSID");
        screen.clearField("CARDSID");
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);
        for (String field : DETAIL_FIELDS) {
            assertEquals("", shown(screen, field), field);
        }
    }

    /**
     * The header and the key line are the same on every send: 'AWS Mainframe Modernization',
     * 'CardDemo', transaction CCDL, program COCRDSLC, the date and time of the send, and
     * 'ENTER=Search Cards  F3=Exit', also when the screen was entered from the list.
     */
    @TestTemplate
    void theHeaderAndTheKeyLineAreTheSameOnEverySend(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 1);
        showing(ROW_1).fromTheList().on(screen);
        assertEquals("ENTER=Search Cards  F3=Exit", shown(screen, "FKEYS"), "FKEYS");
        assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
        assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
        assertEquals("CCDL", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COCRDSLC", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("01/15/24", shown(screen, "CURDATE"), "CURDATE");
        assertEquals("08:30:00", shown(screen, "CURTIME"), "CURTIME");

        Keys.pa2(screen);
        assertEquals("ENTER=Search Cards  F3=Exit", shown(screen, "FKEYS"), "FKEYS");
        assertEquals("CCDL", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("01/15/24", shown(screen, "CURDATE"), "CURDATE");
        assertEquals("08:30:00", shown(screen, "CURTIME"), "CURTIME");
    }

    /**
     * The name is shown as stored, case and marks kept, and the status whatever it holds: a
     * card named 'mary-Ann O'Neil jr.' with status 'N' and expiry 2023-12-31 shows that name,
     * 'N', '12' and '2023'; the day is not shown.
     */
    @TestTemplate
    void theNameIsShownAsStoredAndAnInactiveCardShowsItsStatus(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000060", "4000000000000060");

        showing(CARD_MARKS).on(screen);
        assertEquals("mary-Ann O'Neil jr.", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("N", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("12", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2023", shown(screen, "EXPYEAR"), "EXPYEAR");
    }

    /**
     * A name that fills all fifty positions is shown in full; a status that is neither Y nor N
     * is shown as it is; an expiry of '0000-00-00' shows month '00' and year '0000'.
     */
    @TestTemplate
    void aNameOfFiftyCharactersAndADateOfZerosAreShownAsStored(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000061", "4000000000000061");

        showing(CARD_FULL_NAME).on(screen);
        assertEquals("Maximiliana-Alexandrina Featherstonehaugh-Cholmond", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Q", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("00", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("0000", shown(screen, "EXPYEAR"), "EXPYEAR");
    }

    /**
     * The month and the year are the sixth and seventh and the first four characters of the
     * stored date, a date or not: '2024/1/5  ' shows month '1/' and year '2024'; a status that
     * is a blank shows nothing.
     */
    @TestTemplate
    void anExpiryThatIsNoDateShowsTheCharactersAtTheMonthAndYearPositions(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000062", "4000000000000062");

        showing(CARD_SLASH_DATE).on(screen);
        assertEquals("SLASH DATE", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("1/", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2024", shown(screen, "EXPYEAR"), "EXPYEAR");
    }

    /**
     * A card with no name and an expiry of ten blanks is shown with the name, the month and
     * the year empty and its status, and still as a card that was read: 'Displaying requested
     * details', no message.
     */
    @TestTemplate
    void aCardWithNoNameAndNoDateIsStillShownAsRead(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000063", "4000000000000063");

        showing(CARD_NO_DATE).on(screen);
        assertEquals("", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Y", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("", shown(screen, "EXPYEAR"), "EXPYEAR");
        assertEquals("Displaying requested details", shown(screen, "INFOMSG"), "INFOMSG");
    }

    /**
     * Nothing is written: after cards shown, refusals, a card not found, Clear and F3, from the
     * menu and from the list, every record of every file is what it was before.
     */
    @TestTemplate
    void noRecordChangesWhateverIsDoneOnTheScreen(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        lookUp(screen, "ABC", "XYZ");
        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        Keys.clear(screen);
        lookUp(screen, CARD_MARKS);
        showing(CARD_MARKS).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);
        screen.pressEnter();
        showing(ROW_2).fromTheList().on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
        selectRow(screen, 1);
        showing(ROW_1).fromTheList().on(screen);
    }
}
