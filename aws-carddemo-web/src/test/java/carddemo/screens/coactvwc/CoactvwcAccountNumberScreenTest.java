package carddemo.screens.coactvwc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The edit of the account number (COACTVWC 2200-EDIT-MAP-INPUTS and 2210-EDIT-ACCOUNT), the one
 * field of the screen that can be typed into. It is not supplied (nothing, blanks or a lone
 * '*'), or it is not eleven digits or all zeros, or it is a valid number. The field has no
 * justification and is not numeric on the terminal: a short value reaches the program
 * left-justified and padded with blanks, and is refused; nothing is padded with zeros. After
 * the first two outcomes no file is read and no detail is shown.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcAccountNumberScreenTest extends CoactvwcConversation {

    /** Types each value in turn, presses Enter, and expects the refusal of a number with the value shown again as typed. */
    private static void refusedAsTyped(ScreenTestContext screen, String... values) {
        for (String value : values) {
            lookUp(screen, value);
            prompt().number(value).message(NOT_A_NUMBER).on(screen);
        }
    }

    /**
     * The edit comes before any file: with no account, customer or cross-reference on file,
     * nothing typed is still 'No input received', 'ABC' and eleven zeros are still refused as
     * numbers, each with exactly one message; only a valid number reaches the files and gets
     * the answer of the cross-reference.
     */
    @TestTemplate
    void theNumberIsEditedBeforeAnyFileIsRead(ScreenTestContext screen) {
        reseed(CoactvwcConversation::users);
        openAccountView(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, "00000000000");
        prompt().number("00000000000").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        prompt().number(ACCOUNT_1.id()).message(notInCrossReference(ACCOUNT_1.id())).on(screen);
    }

    /**
     * Enter with nothing typed on the first display: 'No input received' (never 'Account number
     * not provided'), '*' in the account number, all detail fields empty, the prompt unchanged.
     */
    @TestTemplate
    void nothingTypedIsAnsweredWithNoInputReceived(ScreenTestContext screen) {
        openAccountView(screen);

        screen.pressEnter();

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * An account number of blanks is no account number: one blank, three blanks and eleven
     * blanks each give 'No input received' with '*' in the field.
     */
    @TestTemplate
    void blanksAreNoAccountNumber(ScreenTestContext screen) {
        openAccountView(screen);

        for (String blanks : new String[] {" ", "   ", "           "}) {
            lookUp(screen, blanks);
            prompt().number("*").message(NO_INPUT).on(screen);
        }
    }

    /**
     * A number typed and then overtyped with blanks is no account number: 'No input received'
     * with '*', and the account whose number was typed is not shown.
     */
    @TestTemplate
    void aNumberOvertypedWithBlanksIsNoAccountNumber(ScreenTestContext screen) {
        openAccountView(screen);

        screen.fillIn("ACCTSID", ACCOUNT_1.id());
        screen.clearField("ACCTSID");
        screen.pressEnter();

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * A lone '*' is read as nothing: typed on the first display it gives 'No input received'
     * with '*' shown, and the '*' the program itself put there gives the same on every Enter
     * with nothing touched.
     */
    @TestTemplate
    void aLoneAsteriskIsNoAccountNumber(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, "*");
        prompt().number("*").message(NO_INPUT).on(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * A number typed into the empty field and removed again with Erase EOF leaves a field with
     * nothing in it: 'No input received' with '*', and no account is shown.
     */
    @TestTemplate
    void aNumberTypedAndErasedIsNoAccountNumber(ScreenTestContext screen) {
        openAccountView(screen);

        screen.fillIn("ACCTSID", ACCOUNT_1.id());
        Keys.eraseEof(screen, "ACCTSID");
        screen.pressEnter();

        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * On an account shown, the number overtyped with blanks and Enter: 'No input received' with
     * '*', and every detail of the account is gone. The same after a refused 'ABC' is blanked.
     */
    @TestTemplate
    void theNumberOfAnAccountShownBlankedIsNoAccountNumber(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * A '*' together with anything else is not the lone '*': '**', '*1', '1*', a blank before
     * the '*' and '*0000000001' are each refused with 'Account Filter must  be a non-zero 11
     * digit number' and shown again as typed.
     */
    @TestTemplate
    void anAsteriskWithAnythingElseIsRefusedAsANumber(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "**", "*1", "1*", " *", "*0000000001");
    }

    /**
     * A number shorter than eleven digits is refused and shown as typed, left-justified: '1'
     * does not show account 00000000001, nor do '35', '123', ten digits or '1234567890'. Nothing
     * is padded with zeros or moved to the right.
     */
    @TestTemplate
    void aNumberShorterThanElevenDigitsIsRefused(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "1", "35", "123", "0000000001", "1234567890");
    }

    /**
     * Letters are refused with the number message and shown again exactly as typed, in their
     * own case: eleven letters, three small letters, a letter in the last and in the first
     * position of eleven characters.
     */
    @TestTemplate
    void lettersAreRefused(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "ABCDEFGHIJK", "abc", "1234567890A", "A0000000001", "0000000000A");
    }

    /**
     * Signs, decimal points, a currency sign and a comma are refused with the number message
     * and shown again as typed: '-1', '+1', '-0000000001', '1.5', '.50', '$600', '1,000'.
     */
    @TestTemplate
    void signsAndPunctuationAreRefused(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "-1", "+1", "-0000000001", "1.5", ".50", "$600", "1,000");
    }

    /**
     * A blank among or before the digits is not a digit: '12345 67890' and a blank followed by
     * ten digits are refused and shown with the blank where it was typed; '600' and ten digits
     * followed by a blank are refused as short numbers.
     */
    @TestTemplate
    void aBlankAmongTheDigitsIsRefused(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "12345 67890", " 0000000001", "600");

        lookUp(screen, "0000000001 ");
        prompt().number("0000000001").message(NOT_A_NUMBER).on(screen);
    }

    /**
     * Eleven zeros are refused with the number message and shown again; '0', '00' and ten zeros
     * are refused as short numbers and shown as typed.
     */
    @TestTemplate
    void zerosAreRefused(ScreenTestContext screen) {
        openAccountView(screen);

        refusedAsTyped(screen, "00000000000", "0", "00", "0000000000");
    }

    /**
     * Eleven digits that are not all zero are a valid number and reach the files: the first
     * and the last account of the sample are shown; leading zeros are part of the number.
     */
    @TestTemplate
    void elevenDigitsAreLookedUp(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, ACCOUNT_50.id());
        showing(ACCOUNT_50, CUSTOMER_50).on(screen);
    }

    /**
     * The largest number, eleven nines, is valid and shows its account when there is one; valid
     * numbers with no record ('00000000099', '10000000000') get the answer of the
     * cross-reference, not the number message.
     */
    @TestTemplate
    void aValidNumberIsAnsweredByTheFilesNotByTheEdit(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_99999999999.id());
        showing(ACCOUNT_99999999999, CUSTOMER_999999999).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);

        lookUp(screen, "10000000000");
        prompt().number("10000000000").message(notInCrossReference("10000000000")).on(screen);
    }

    /**
     * The field holds eleven characters and the program receives all of them: a refused number
     * that fills the field is shown whole, a valid one is looked up whole, and a refusal does
     * not stand in the way of the next number.
     */
    @TestTemplate
    void elevenCharactersFillTheFieldAndAreReceivedWhole(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, "0000000001X");
        prompt().number("0000000001X").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, "00000000001");
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, "x0000000001");
        prompt().number("x0000000001").message(NOT_A_NUMBER).on(screen);
    }
}
