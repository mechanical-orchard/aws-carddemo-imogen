package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The account number and the card number of Transaction Add (COTRN02C
 * VALIDATE-INPUT-KEY-FIELDS, READ-CXACAIX-FILE, READ-CCXREF-FILE): one of the two must be
 * there; an account number decides when both are; either must be all digits at its full length
 * and on the cross-reference, which then supplies the other; and a refusal here is the answer
 * whatever else the page holds.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cKeyFieldsScreenTest extends Cotrn02cConversation {

    /**
     * Neither an account number nor a card number: 'Account or Card Number must be
     * entered...'. Nothing else is judged: with the eleven fields of the transaction and a Y
     * typed the answer is the same, every value is kept and nothing is added. Every form of an
     * empty number counts as none, for either field: untouched, a space typed, the field filled
     * with spaces, a number typed and blanked with spaces.
     */
    @TestTemplate
    void withNeitherNumberNothingElseIsJudged(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        typeTransaction(screen);
        enter(screen, "CONFIRM", "Y");
        completeForm().with("ACTIDIN", "").with("CONFIRM", "Y").message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        enterOnABlankForm(screen, "ACTIDIN", " ");
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        enterOnABlankForm(screen, "ACTIDIN", " ".repeat(11), "CARDNIN", " ".repeat(16));
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        enterOnABlankForm(screen, "CARDNIN", " ");
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1, "CARDNIN", CARD_1);
        screen.clearField("ACTIDIN");
        screen.clearField("CARDNIN");
        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);
        assertNothingWritten(before);
    }

    /**
     * An account number that is not eleven digits is refused with 'Account ID must be
     * Numeric...' and shown again as typed: letters, a letter in the last or the first place, a
     * sign, a point, a comma, a currency sign, a space inside. Nothing is looked up, and a good
     * card number beside it does not help. A short number is not filled with zeros: one digit,
     * two, five, ten, and eleven characters that begin with spaces are refused alike; account
     * 00000000001 is reached by its eleven digits only.
     */
    @TestTemplate
    void anAccountNumberThatIsNotElevenDigitsIsRefused(ScreenTestContext screen) {
        openForm(screen);

        for (String value : new String[] {"ABC", "abcdefghijk", "0000000000A", "A0000000001", "-0000000001",
            "+0000000001", "1.5", "1,000", "$600", "00000 00001"}) {
            enterOnABlankForm(screen, "ACTIDIN", value);
            emptyForm().with("ACTIDIN", value).message(ACCOUNT_NOT_NUMERIC).on(screen);
        }

        enterOnABlankForm(screen, "ACTIDIN", "ABC", "CARDNIN", CARD_1);
        emptyForm().with("ACTIDIN", "ABC").with("CARDNIN", CARD_1).message(ACCOUNT_NOT_NUMERIC).on(screen);

        for (String value : new String[] {"1", "50", "00001", "0000000001", " 0000000001", "          1"}) {
            enterOnABlankForm(screen, "ACTIDIN", value);
            emptyForm().with("ACTIDIN", value).message(ACCOUNT_NOT_NUMERIC).on(screen);
        }

        enterOnABlankForm(screen, "ACTIDIN", ACCOUNT_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY).on(screen);
        assertNothingAdded();
    }

    /**
     * With both numbers on the page the account number decides: the card typed beside it is
     * not judged and is replaced by the card of the account. The card of another account, a
     * card on no file and text that is no number each give a transaction for card
     * 9680294154603697. After a lookup by card the page holds both numbers, so the next key
     * goes by the account as well: with the account number left as the lookup filled it and the
     * card changed to that of another account, the transaction is added for the card of the
     * account shown. F5 judges the numbers twice in one task, by card and then by account.
     */
    @TestTemplate
    void aCardTypedBesideAnAccountNumberIsReplacedByTheCardOfTheAccount(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        typeCompleteForm(screen);
        enter(screen, "CARDNIN", CARD_2);
        checkPage().on(screen);

        enter(screen, "CARDNIN", CARD_2, "CONFIRM", "Y");
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "CARDNIN", NO_SUCH_CARD);
        addedPage(SECOND_NEW_ID).on(screen);
        written().under(SECOND_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "CARDNIN", "NOT A CARD");
        addedPage("0000000996722790").on(screen);
        written().under("0000000996722790");

        enter(screen, "CARDNIN", CARD_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY).on(screen);
        typeTransaction(screen);
        enter(screen, "CARDNIN", CARD_2, "CONFIRM", "Y");
        addedPage("0000000996722791").on(screen);
        written().under("0000000996722791");
        assertOnlyAdded(before, FIRST_NEW_ID, SECOND_NEW_ID, "0000000996722790", "0000000996722791");

        type(screen, "CARDNIN", CARD_2);
        screen.pressFunctionKey("F5");
        completeForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).message(CONFIRM_REQUEST).on(screen);
    }

    /**
     * A card number that is not sixteen digits, with no account number: 'Card Number must be
     * Numeric...', the number shown as typed and nothing looked up. Letters, a letter last,
     * the number typed in groups with spaces or hyphens, a sign, a point. A short number is not
     * filled with zeros: one digit, fifteen digits, and fifteen digits behind a space are
     * refused alike; the sixteen digits are then found.
     */
    @TestTemplate
    void aCardNumberThatIsNotSixteenDigitsIsRefused(ScreenTestContext screen) {
        openForm(screen);

        for (String value : new String[] {"ABCD", "968029415460369A", "9680 2941 5460 3", "9680-2941-5460-3",
            "+968029415460369", "9680294154603.97", "1", "968029415460369", " 968029415460369"}) {
            enterOnABlankForm(screen, "CARDNIN", value);
            emptyForm().with("CARDNIN", value).message(CARD_NOT_NUMERIC).on(screen);
        }

        enterOnABlankForm(screen, "CARDNIN", CARD_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY).on(screen);
        assertNothingAdded();
    }

    /**
     * Sixteen digits of a card on the cross-reference, with no account number: the account of
     * the card is put into the account field, every digit of the card typed being the key of
     * the read. With the rest of the form the page asks for the confirmation, and with Y the
     * transaction is added for that card.
     */
    @TestTemplate
    void aCardNumberOfSixteenDigitsBringsItsAccount(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, "CARDNIN", "9805583408996588");
        emptyForm().with("ACTIDIN", "00000000040").with("CARDNIN", "9805583408996588").message(TYPE_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        typeTransaction(screen);
        enter(screen, "CARDNIN", CARD_1);
        checkPage().on(screen);

        screen.pressFunctionKey("F4");
        typeTransaction(screen);
        enter(screen, "CARDNIN", CARD_2, "CONFIRM", "Y");
        addedPage(FIRST_NEW_ID).on(screen);
        written().with("CARDNIN", CARD_2).under(FIRST_NEW_ID);
    }

    /**
     * The card number is looked up for every empty form of the account number: untouched, a
     * space, spaces, a number typed and blanked with spaces, and, on a form opened anew, a
     * number typed and erased. And the other way round: the account number is looked up for
     * every empty form of the card number. Both numbers typed and erased on a form opened anew
     * are no number at all: 'Account or Card Number must be entered...'.
     */
    @TestTemplate
    void theOtherNumberDecidesForEveryEmptyFormOfANumber(ScreenTestContext screen) {
        openForm(screen);
        Shown byCard = emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY);
        Shown byAccount = emptyForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).message(TYPE_EMPTY);

        enter(screen, "CARDNIN", CARD_1);
        byCard.on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", " ", "CARDNIN", CARD_1);
        byCard.on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", " ".repeat(11), "CARDNIN", CARD_1);
        byCard.on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_1);
        screen.clearField("ACTIDIN");
        screen.pressEnter();
        byCard.on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", ACCOUNT_2);
        byAccount.on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", " ");
        byAccount.on(screen);

        screen.pressFunctionKey("F4");
        enter(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", " ".repeat(16));
        byAccount.on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_1);
        screen.clearField("CARDNIN");
        screen.pressEnter();
        byAccount.on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "08");
        type(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_1);
        Keys.eraseEof(screen, "ACTIDIN");
        screen.pressEnter();
        byCard.on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "08");
        type(screen, "ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_1);
        Keys.eraseEof(screen, "CARDNIN");
        screen.pressEnter();
        byAccount.on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "08");
        type(screen, "ACTIDIN", ACCOUNT_1, "CARDNIN", CARD_1);
        Keys.eraseEof(screen, "ACTIDIN");
        Keys.eraseEof(screen, "CARDNIN");
        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);
    }

    /**
     * The numbers are judged before every other field and before the confirmation: with a type
     * that is no number, an amount in the wrong form and a confirmation that is no answer the
     * message is that of the numbers alone, and an account that is not on file is refused
     * although the rest of the form is complete and carries a Y. A refusal of the numbers leaves
     * the eleven fields of the transaction as they were sent: an account number that is not on
     * file, one that is no number, neither number, and a card that is not on file each come
     * back with the complete transaction and the Y still on the page.
     */
    @TestTemplate
    void aRefusalOfTheNumbersComesBeforeEveryOtherRefusal(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        enter(screen, "TTYPCD", "AB", "TRNAMT", "600", "CONFIRM", "X");
        emptyForm().with("TTYPCD", "AB").with("TRNAMT", "600").with("CONFIRM", "X").message(NO_ACCOUNT_AND_NO_CARD)
                .on(screen);

        enter(screen, "ACTIDIN", "ABC");
        emptyForm().with("ACTIDIN", "ABC").with("TTYPCD", "AB").with("TRNAMT", "600").with("CONFIRM", "X")
                .message(ACCOUNT_NOT_NUMERIC).on(screen);

        screen.pressFunctionKey("F4");
        typeTransaction(screen);
        enter(screen, "ACTIDIN", NO_SUCH_ACCOUNT, "CONFIRM", "Y");
        completeForm().with("ACTIDIN", NO_SUCH_ACCOUNT).with("CONFIRM", "Y").message(ACCOUNT_NOT_FOUND).on(screen);

        enter(screen, "ACTIDIN", "ABC");
        completeForm().with("ACTIDIN", "ABC").with("CONFIRM", "Y").message(ACCOUNT_NOT_NUMERIC).on(screen);

        screen.clearField("ACTIDIN");
        screen.pressEnter();
        completeForm().with("ACTIDIN", "").with("CONFIRM", "Y").message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        enter(screen, "CARDNIN", NO_SUCH_CARD);
        completeForm().with("ACTIDIN", "").with("CARDNIN", NO_SUCH_CARD).with("CONFIRM", "Y").message(CARD_NOT_FOUND)
                .on(screen);
        assertNothingWritten(before);
    }

    /**
     * Eleven digits no cross-reference has: 'Account ID NOT found...', the number as typed and
     * the card field as it was received, empty or with the card typed, which is not used to
     * find the account. The read is exact: all nines, all zeros and the number behind the last
     * account are each not found.
     */
    @TestTemplate
    void anAccountNumberOnNoCrossReferenceIsNotFound(ScreenTestContext screen) {
        openForm(screen);

        for (String value : new String[] {NO_SUCH_ACCOUNT, "00000000000", "00000000051"}) {
            enterOnABlankForm(screen, "ACTIDIN", value);
            emptyForm().with("ACTIDIN", value).message(ACCOUNT_NOT_FOUND).on(screen);
        }

        enterOnABlankForm(screen, "ACTIDIN", NO_SUCH_ACCOUNT, "CARDNIN", CARD_1);
        emptyForm().with("ACTIDIN", NO_SUCH_ACCOUNT).with("CARDNIN", CARD_1).message(ACCOUNT_NOT_FOUND).on(screen);
        assertNothingAdded();
    }

    /**
     * Sixteen digits no cross-reference has, with no account number: 'Card Number NOT
     * found...', the number as typed and the account field empty. The read is exact: all ones,
     * all zeros and the number one above a card on file are each not found; with the rest of
     * the form and a Y nothing is added.
     */
    @TestTemplate
    void aCardNumberOnNoCrossReferenceIsNotFound(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        for (String value : new String[] {NO_SUCH_CARD, "0000000000000000", "9680294154603698"}) {
            enterOnABlankForm(screen, "CARDNIN", value);
            emptyForm().with("CARDNIN", value).message(CARD_NOT_FOUND).on(screen);
        }

        screen.pressFunctionKey("F4");
        typeTransaction(screen);
        enter(screen, "CARDNIN", NO_SUCH_CARD, "CONFIRM", "Y");
        completeForm().with("ACTIDIN", "").with("CARDNIN", NO_SUCH_CARD).with("CONFIRM", "Y").message(CARD_NOT_FOUND)
                .on(screen);
        assertNothingWritten(before);
    }
}
