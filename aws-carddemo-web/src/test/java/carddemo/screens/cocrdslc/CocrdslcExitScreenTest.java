package carddemo.screens.cocrdslc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Leaving Credit Card View (COCRDSLC 0000-MAIN, the arm of F3): F3, and F15 which the program
 * stores as F3, transfer to the program the screen was entered from, the main menu or the card
 * list, or to the main menu when the program was started with nothing carried over. The key is
 * acted on before anything is received: whatever stands in the two numbers is neither looked
 * up nor refused. No map of this program is sent and the target shows no message of this one.
 * Every other answer leaves the terminal on this screen.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcExitScreenTest extends CocrdslcConversation {

    /**
     * F3 on the first display leads to the main menu, with no message; the menu works for the
     * user who signed on and opens this screen again.
     */
    @TestTemplate
    void f3OnTheFirstDisplayLeadsToTheMainMenu(ScreenTestContext screen) {
        openCardView(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);
    }

    /**
     * F3 on a card shown leads to the main menu, with no message; option 04 then asks for both
     * numbers anew: the numbers handed to the menu are not shown.
     */
    @TestTemplate
    void f3OnACardShownLeadsToTheMainMenu(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);
    }

    /**
     * F3 after a refused number leads to the main menu: the refusal is not repeated and no
     * message goes with the user. The same after a card that was not found and after 'No input
     * received'.
     */
    @TestTemplate
    void f3AfterARefusalLeadsToTheMainMenu(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, "ABC", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F3 with numbers typed but not entered: they are neither looked up nor refused, be they
     * the numbers of another card over the one shown or text that is no number; the main menu
     * is shown with no message.
     */
    @TestTemplate
    void f3DoesNotLookAtWhatIsTyped(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.fillIn("ACCTSID", CARD_B.account());
        screen.fillIn("CARDSID", CARD_B.number());
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        screen.fillIn("ACCTSID", "ABC");
        screen.fillIn("CARDSID", "XYZ");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F15 is F3: on the first display and on a card shown it leads to the main menu with no
     * message.
     */
    @TestTemplate
    void f15LeadsToTheMainMenuAsF3Does(ScreenTestContext screen) {
        openCardView(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);

        chooseCardView(screen);
        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * F3 in a conversation that came from the card list returns to the list, which starts
     * afresh: from row 3 of page 2, F3 shows page 1 with its first seven cards, empty filters
     * and no message.
     */
    @TestTemplate
    void f3InAConversationFromTheListReturnsToItsFirstPage(ScreenTestContext screen) {
        openCardList(screen);
        screen.pressFunctionKey("F8");
        screen.assertScreenId("COCRDLIC");
        selectRow(screen, 3);
        showing(PAGE_2_ROW_3).fromTheList().on(screen);

        screen.pressFunctionKey("F3");

        assertFirstPageOfTheCardList(screen);
    }

    /**
     * F15 in a conversation that came from the card list returns to the list as F3 does.
     */
    @TestTemplate
    void f15InAConversationFromTheListReturnsToTheList(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);

        screen.pressFunctionKey("F15");

        assertFirstPageOfTheCardList(screen);
    }

    /**
     * The program that called stays the target of F3 however many keys were pressed in between:
     * from the list, after Enter, F5 and F7 on the card shown, F3 returns to the list; another
     * row selected there is shown, and F3 returns to the list again.
     */
    @TestTemplate
    void theListStaysTheTargetOfF3ThroughTheConversation(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        screen.pressFunctionKey("F7");
        showing(ROW_2).fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);

        selectRow(screen, 1);
        showing(ROW_1).fromTheList().on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * The menu stays the target of F3 through a conversation that came from it: after a card
     * shown, a refusal, a card not found and another card shown, F3 leads to the main menu.
     */
    @TestTemplate
    void theMenuStaysTheTargetOfF3ThroughTheConversation(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        lookUp(screen, CARD_A.account(), "ABC");
        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * Having been on the card list earlier does not make the list the caller: list, F3 to the
     * menu, option 04. The screen asks for both numbers with both open, a card typed is shown
     * with both numbers still open, and F3 leads to the main menu, not to the list.
     */
    @TestTemplate
    void havingBeenOnTheListEarlierDoesNotMakeTheListTheCaller(ScreenTestContext screen) {
        openCardList(screen);
        assertFirstPageOfTheCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * A card viewed from the list, then the menu's own entry: after list, row 2, F3, F3 to the
     * menu and option 04, the screen asks for both numbers with both open; the card of the row
     * is not shown.
     */
    @TestTemplate
    void afterACardViewedFromTheListTheMenuEntryAsksForBothNumbers(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);

        prompt().on(screen);
    }

    /**
     * Started with F3 and nothing carried over, the program shows no screen of its own and
     * transfers to the main menu, which is shown with no message to a terminal nobody signed on
     * at. Enter with nothing typed is then answered by the menu.
     */
    @StartAt(value = "CCDL", key = "F3")
    @TestTemplate
    void startedWithF3ItLeadsToTheMainMenu(ScreenTestContext screen) {
        assertMainMenu(screen);

        screen.pressEnter();

        screen.assertScreenId("COMEN01C");
        screen.assertMessage("Please enter a valid option number...");
    }

    /**
     * Started with F15 and nothing carried over: the main menu with no message, as with F3;
     * option 04 there opens this screen.
     */
    @StartAt(value = "CCDL", key = "F15")
    @TestTemplate
    void startedWithF15ItLeadsToTheMainMenu(ScreenTestContext screen) {
        assertMainMenu(screen);

        chooseCardView(screen);

        prompt().on(screen);
    }

    /**
     * Started with nothing carried over and then F3 on the first display: the main menu, not
     * the sign-on screen, although nobody signed on.
     */
    @StartAt("CCDL")
    @TestTemplate
    void f3AfterAStartWithNothingCarriedOverLeadsToTheMainMenu(ScreenTestContext screen) {
        prompt().on(screen);

        screen.pressFunctionKey("F3");

        assertMainMenu(screen);
    }

    /**
     * Started with nothing carried over, a card looked up, then F3: the main menu; from there
     * option 04 asks for both numbers anew and F15 leads to the menu again.
     */
    @StartAt("CCDL")
    @TestTemplate
    void f3AfterALookupWithNobodySignedOnLeadsToTheMainMenu(ScreenTestContext screen) {
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        chooseCardView(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * Every answer but that of F3 leaves the terminal on this screen under transaction CCDL,
     * and the next key is answered by this program: a first display, nothing supplied, a
     * refusal of each number, a card not found, a card shown, each followed by the next.
     */
    @TestTemplate
    void everyAnswerLeavesTheConversationOnThisScreen(ScreenTestContext screen) {
        openCardView(screen);
        prompt().on(screen);

        screen.pressEnter();
        prompt().account("*").card("*").message(NO_INPUT).on(screen);

        lookUp(screen, "35", CARD_A.number());
        prompt().card(CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);

        lookUp(screen, CARD_A.account(), "9680");
        prompt().account(CARD_A.account()).message(CARD_REFUSED).on(screen);

        lookUp(screen, CARD_A.account(), NO_SUCH_CARD);
        prompt().account(CARD_A.account()).card(NO_SUCH_CARD).message(NOT_FOUND).on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
    }

    /**
     * Every answer of a conversation from the list leaves the terminal on this screen too: the
     * card on arrival, the card again, 'No input received' after PA1, each under transaction
     * CCDL with both numbers protected.
     */
    @TestTemplate
    void everyAnswerOfAConversationFromTheListStaysOnThisScreen(ScreenTestContext screen) {
        openCardList(screen);
        selectRow(screen, 2);
        showing(ROW_2).fromTheList().on(screen);

        screen.pressEnter();
        showing(ROW_2).fromTheList().on(screen);

        Keys.pa1(screen);
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);

        screen.pressFunctionKey("F24");
        prompt().account("*").card("*").message(NO_INPUT).fromTheList().on(screen);
    }

    /**
     * The program reads neither the user id nor the user type: a signed-on regular user is
     * shown the same cards as a terminal nobody signed on at, whichever account they belong to,
     * and F3 leads to the main menu, whose options still work for that user.
     */
    @TestTemplate
    void anyUserMayLookUpAnyCard(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, CARD_MARKS);
        showing(CARD_MARKS).on(screen);
        lookUp(screen, ROW_1);
        showing(ROW_1).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseCardList(screen);
        assertFirstPageOfTheCardList(screen);
    }
}
