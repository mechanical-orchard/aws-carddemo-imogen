package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a send of Transaction Add shows besides the answer itself (COTRN02C SEND-TRNADD-SCREEN,
 * POPULATE-HEADER-INFO, INITIALIZE-ALL-FIELDS): the same header and the same protection in
 * every state, one message per answer, and a blank form after an add.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cPageScreenTest extends Cotrn02cConversation {

    /**
     * Protection never changes and the header is rebuilt for every send: on arrival, on the
     * page that asks for the confirmation, after a refusal, after an add, after F4 and after
     * an invalid key the fourteen fields can be typed into, the six fields of the header and
     * the message line cannot, and the header names CT02, COTRN02C, the titles, the date and
     * the time. The card the program filled in is typed over and the transaction is added for
     * the card of the account all the same. The form never leaves by itself: after the add,
     * the refusal, F4 and the invalid key it is still Transaction Add, and only F3 leads away,
     * to the main menu.
     */
    @TestTemplate
    void headerAndProtectionAreTheSameOnEveryAnswer(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);

        enter(screen, "CARDNIN", "0000000000000000", "CONFIRM", "X");
        lookedUp().with("CONFIRM", "X").message(INVALID_CONFIRMATION).on(screen);

        screen.pressFunctionKey("F12");
        lookedUp().with("CONFIRM", "X").message(INVALID_KEY).on(screen);

        confirm(screen);
        addedPage(FIRST_NEW_ID).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F12");
        emptyForm().message(INVALID_KEY).on(screen);
        written().under(FIRST_NEW_ID);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * One message per answer and none left over: the refusal of the numbers, then the request
     * for the type, then no message after F4. The longest message, that of an add, is shown
     * whole in its 66 characters over a form that is blank, the account number and the card
     * too: the page names the new id and nothing else of the transaction. Enter and F5 with
     * nothing typed then find neither an account nor a card number, and nothing more is added.
     */
    @TestTemplate
    void eachAnswerShowsItsOwnMessageAndAnAddLeavesABlankForm(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        emptyForm().message("Account or Card Number must be entered...").on(screen);

        enter(screen, "ACTIDIN", ACCOUNT_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message("Type CD can NOT be empty...")
                .on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        emptyForm().message("Transaction added successfully.  Your Tran ID is 0000000996722788.").on(screen);
        assertEquals(66, shown(screen, "ERRMSG").length(), "length of the message of an add");

        screen.pressEnter();
        emptyForm().message("Account or Card Number must be entered...").on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F5");
        emptyForm().message("Account or Card Number must be entered...").on(screen);
        assertEquals(301, transactions(), "records on TRANSACT");
    }
}
