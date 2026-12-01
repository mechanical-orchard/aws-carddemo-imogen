package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of Transaction Add (COTRN02C MAIN-PARA, EVALUATE EIBAID): Enter judges the page and,
 * with Y, adds; F3 goes back to the menu; F4 blanks the form; F5 copies the last transaction of
 * the file over the page and then does what Enter does; every other key is answered with the
 * invalid-key message; Clear and the PA keys bring no field with them.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cKeysScreenTest extends Cotrn02cConversation {

    /**
     * Enter with every field valid and no confirmation: the card of the account is put beside
     * its number, every value stays as typed, and the page asks 'Confirm to add this
     * transaction...'; nothing is written. Y on that page adds the transaction: the form comes
     * back blank with 'Transaction added successfully.  Your Tran ID is 0000000996722788.', the
     * record is on file under the highest id plus one, and no other record of any file is
     * changed. The form stays.
     */
    @TestTemplate
    void enterAsksForTheConfirmationAndYAddsTheTransaction(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteForm(screen);

        screen.pressEnter();
        checkPage().on(screen);
        assertNothingWritten(before);

        confirm(screen);
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
        assertOnlyAdded(before, FIRST_NEW_ID);
    }

    /**
     * A Y typed with everything else adds on the first Enter: the page that asks for the
     * confirmation is never shown. The same with y in lower case and an amount of -50.00, which
     * gets the next id: each id is the highest on file plus one, no gap between the ids of the
     * file is filled, and the new record is the last of the file. An add writes its one record
     * and nothing else: the balance of the account stays 194.00, as its record holds it, and
     * every other record of the six files is byte for byte as it was.
     */
    @TestTemplate
    void aYTypedWithEverythingElseAddsAtOnce(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);

        typeCompleteForm(screen);
        enter(screen, "TRNAMT", "-00000050.00", "CONFIRM", "y");
        addedPage(SECOND_NEW_ID).on(screen);
        written().amountDigits("0000000500").under(SECOND_NEW_ID);
        assertOnlyAdded(before, FIRST_NEW_ID, SECOND_NEW_ID);
        String account = stored(ScreenData.File.ACCTDAT, ACCOUNT_1);
        assertNotNull(account, "account 00000000001 is not on file");
        assertEquals("00000001940{", account.substring(12, 24), "ACCT-CURR-BAL of account 00000000001");
        List<String> keys = new ArrayList<>(allRecords().get("TRANSACT").keySet());
        assertEquals("30303030303030393936373232373839", keys.get(keys.size() - 1),
                "the key of the last transaction of the file");
        assertEquals(302, keys.size(), "records on TRANSACT");
    }

    /**
     * Enter with an account number and nothing else: the card of the account is filled in and
     * the first empty field is asked for, 'Type CD can NOT be empty...'. The same with a card
     * number alone, which fills in the account number. The card is that of the account for the
     * first and for the last account of the file, whichever refusal follows.
     */
    @TestTemplate
    void aNumberAloneIsLookedUpAndTheTypeIsAskedFor(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, "ACTIDIN", ACCOUNT_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        enter(screen, "CARDNIN", CARD_2);
        emptyForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).message(TYPE_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", "00000000050");
        emptyForm().with("ACTIDIN", "00000000050").with("CARDNIN", "0500024453765740").message(TYPE_EMPTY).on(screen);

        typeTransaction(screen);
        enter(screen, "ACTIDIN", ACCOUNT_1, "MID", "ABC");
        lookedUp().with("MID", "ABC").message(MERCHANT_ID_NOT_NUMERIC).on(screen);
        assertNothingAdded();
    }

    /**
     * F3 judges nothing and writes nothing, whatever the page holds: a complete form with Y, a
     * form with an account number and an amount that would be refused, and the page that asks
     * for the confirmation each lead to the main menu with no message, and no record changes.
     * F3 never leads to the sign-on screen.
     */
    @TestTemplate
    void f3JudgesNothingAndWritesNothing(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "08");
        emptyForm().on(screen);
        type(screen, "ACTIDIN", "ABC", "TRNAMT", "1");
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "08");
        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertNothingWritten(before);
    }

    /**
     * F4 blanks the fourteen fields and the message, and judges and writes nothing, in every
     * state of the page: the empty form stays empty; with a complete form and Y nothing is
     * added; a refusal and the page that asks for the confirmation are cleared with their
     * messages, and Enter then finds neither an account nor a card number; after an add the
     * message of the add is gone and its record stays. F3 still leads to the menu.
     */
    @TestTemplate
    void f4BlanksTheFormAndJudgesNothing(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        typeCompleteFormWithY(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
        assertNothingWritten(before);

        enter(screen, "ACTIDIN", "ABC");
        emptyForm().with("ACTIDIN", "ABC").message(ACCOUNT_NOT_NUMERIC).on(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);
        assertNothingWritten(before);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage(FIRST_NEW_ID).on(screen);
        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
        written().under(FIRST_NEW_ID);
        assertOnlyAdded(before, FIRST_NEW_ID);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * F5 with an account number copies the last transaction of the file onto the page and
     * judges it as Enter does. The last sample transaction has no processing timestamp, so the
     * copy is refused with 'Proc Date can NOT be empty...'. The card shown is that of the
     * account typed, not the card of the transaction copied, 3260763612337560. The copy
     * replaces whatever the eleven fields held: a complete transaction typed for another
     * account comes back as the last record of the file all the same.
     */
    @TestTemplate
    void f5CopiesTheLastTransactionOfTheFileAndJudgesIt(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1);

        screen.pressFunctionKey("F5");

        lastSampleTransaction().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(PROC_DATE_EMPTY).on(screen);
        assertNothingWritten(before);

        screen.pressFunctionKey("F4");
        typeCompleteForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_2);
        screen.pressFunctionKey("F5");
        lastSampleTransaction().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).message(PROC_DATE_EMPTY).on(screen);
        assertNothingWritten(before);
    }

    /**
     * F5 when the last transaction passes every test. On the sample file alone F5 with a Y is
     * refused with 'Proc Date can NOT be empty...' and adds nothing. After an add through the
     * form the last transaction is complete: F5 with another account number shows its fields
     * with the request for the confirmation, beside that account and its card, and writes
     * nothing; Y then adds the copy under the next id for that card. And F5 with a Y in the
     * confirmation adds at once: the copy is written as a new transaction for the account typed
     * without having been shown.
     */
    @TestTemplate
    void f5ShowsACopyThatPassesEveryTestAndWithYAddsItUnseen(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_2, "CONFIRM", "Y");
        screen.pressFunctionKey("F5");
        lastSampleTransaction().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).with("CONFIRM", "Y")
                .message(PROC_DATE_EMPTY).on(screen);
        assertNothingWritten(before);

        screen.pressFunctionKey("F4");
        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage(FIRST_NEW_ID).on(screen);

        type(screen, "ACTIDIN", ACCOUNT_2);
        screen.pressFunctionKey("F5");
        completeForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).message(CONFIRM_REQUEST).on(screen);
        assertEquals(301, transactions(), "records on TRANSACT after F5");

        confirm(screen);
        addedPage(SECOND_NEW_ID).on(screen);
        written().with("CARDNIN", CARD_2).under(SECOND_NEW_ID);

        type(screen, "ACTIDIN", ACCOUNT_2, "CONFIRM", "Y");
        screen.pressFunctionKey("F5");
        addedPage("0000000996722790").on(screen);
        written().with("CARDNIN", CARD_2).under("0000000996722790");
        assertOnlyAdded(before, FIRST_NEW_ID, SECOND_NEW_ID, "0000000996722790");
    }

    /**
     * F5 with key fields that are refused copies nothing: the refusal of the key fields is the
     * answer, and the description typed stays beside ten empty fields. Neither number, an
     * account number that is no number, one that is not on file, a card number that is no
     * number and one that is not on file.
     */
    @TestTemplate
    void f5WithRefusedKeyFieldsCopiesNothing(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        type(screen, "TDESC", "kept");
        screen.pressFunctionKey("F5");
        emptyForm().with("TDESC", "kept").message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        type(screen, "ACTIDIN", "ABC");
        screen.pressFunctionKey("F5");
        emptyForm().with("ACTIDIN", "ABC").with("TDESC", "kept").message(ACCOUNT_NOT_NUMERIC).on(screen);

        type(screen, "ACTIDIN", NO_SUCH_ACCOUNT);
        screen.pressFunctionKey("F5");
        emptyForm().with("ACTIDIN", NO_SUCH_ACCOUNT).with("TDESC", "kept").message(ACCOUNT_NOT_FOUND).on(screen);

        screen.clearField("ACTIDIN");
        type(screen, "CARDNIN", "1234");
        screen.pressFunctionKey("F5");
        emptyForm().with("CARDNIN", "1234").with("TDESC", "kept").message(CARD_NOT_NUMERIC).on(screen);

        type(screen, "CARDNIN", NO_SUCH_CARD);
        screen.pressFunctionKey("F5");
        emptyForm().with("CARDNIN", NO_SUCH_CARD).with("TDESC", "kept").message(CARD_NOT_FOUND).on(screen);
        assertNothingWritten(before);
    }

    /**
     * Every key but Enter, F3, F4 and F5 is answered with 'Invalid key pressed. Please see
     * below...': the page comes back as it was sent, the account number and the description
     * typed are kept, and no card is looked up. An invalid key judges nothing and adds nothing,
     * also with a complete form and Y; it leaves every value where it was, so the next Enter
     * adds.
     */
    @TestTemplate
    void anyOtherKeyIsAnInvalidKeyAndKeepsThePage(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        for (String key : new String[] {"F12", "F1", "F2", "F6", "F7", "F8", "F9", "F13", "F24"}) {
            type(screen, "ACTIDIN", ACCOUNT_1, "TDESC", "Test purchase");
            screen.pressFunctionKey(key);
            emptyForm().with("ACTIDIN", ACCOUNT_1).with("TDESC", "Test purchase").message(INVALID_KEY).on(screen);
            screen.pressFunctionKey("F4");
        }
        assertNothingWritten(before);

        typeCompleteFormWithY(screen);
        screen.pressFunctionKey("F6");
        completeForm().with("CONFIRM", "Y").message(INVALID_KEY).on(screen);
        assertNothingWritten(before);

        screen.pressEnter();
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
    }

    /**
     * Clear, PA1 and PA2 send no field: each is answered with the invalid-key message over an
     * empty form; the values typed and the card looked up are gone, and nothing is added
     * although a Y was typed. Enter then finds neither an account nor a card number.
     */
    @TestTemplate
    void clearPa1AndPa2EmptyTheFormAndAreInvalidKeys(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openCheckPage(screen);
        type(screen, "CONFIRM", "Y");

        Keys.clear(screen);
        emptyForm().message(INVALID_KEY).on(screen);
        assertNothingWritten(before);

        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);
        type(screen, "CONFIRM", "Y");
        Keys.pa1(screen);
        emptyForm().message(INVALID_KEY).on(screen);

        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);
        type(screen, "CONFIRM", "Y");
        Keys.pa2(screen);
        emptyForm().message(INVALID_KEY).on(screen);
        assertNothingWritten(before);
    }
}
