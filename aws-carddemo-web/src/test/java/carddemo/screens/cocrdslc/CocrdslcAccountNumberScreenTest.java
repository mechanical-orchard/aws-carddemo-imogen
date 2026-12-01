package carddemo.screens.cocrdslc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The edit of the account number (COCRDSLC 2200-EDIT-MAP-INPUTS and 2210-EDIT-ACCOUNT) and the
 * rules that take both numbers together. ACCTSID has eleven positions, is not justified and
 * not filled: what is typed arrives from the left with blanks behind it. A number that is not
 * supplied is asked for with '*' in its place; a value that is not eleven digits is refused
 * with 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER' and is not shown again. The
 * account is edited before the card, and the first message stays. No card is read while either
 * number is in error.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcAccountNumberScreenTest extends CocrdslcConversation {

    /** Types a value into the account number beside the number of card A, presses Enter and expects the refusal. */
    private static void assertRefused(ScreenTestContext screen, String value) {
        lookUp(screen, value, CARD_A.number());
        prompt().card(CARD_A.number()).message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER").on(screen);
    }

    /** Expects the answer to an account number that was not supplied beside the number of card A. */
    private static void assertAskedFor(ScreenTestContext screen) {
        prompt().account("*").card(CARD_A.number()).message("Account number not provided").on(screen);
    }

    /**
     * Enter with nothing typed in either number: 'No input received', '*' in both, the four
     * fields of the card empty, 'Please enter Account and Card Number'.
     */
    @TestTemplate
    void neitherNumberSuppliedIsNoInputReceived(ScreenTestContext screen) {
        openCardView(screen);

        screen.pressEnter();

        prompt().account("*").card("*").message("No input received").on(screen);
    }

    /**
     * A card number alone: 'Account number not provided', '*' in the account number, the card
     * number shown as typed, no card read although the read needs the card number only.
     */
    @TestTemplate
    void anAccountNumberNotSuppliedIsAskedFor(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("CARDSID", "9680294154603697");
        screen.pressEnter();

        prompt().account("*").card("9680294154603697").message("Account number not provided").on(screen);
    }

    /**
     * Blanks typed into the account number are no account number: one blank, and eleven, each
     * give 'Account number not provided' with '*'.
     */
    @TestTemplate
    void blanksInTheAccountNumberAreNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, " ", CARD_A.number());
        assertAskedFor(screen);

        lookUp(screen, "           ", CARD_A.number());
        assertAskedFor(screen);
    }

    /**
     * An account number typed and then overtyped with blanks is no account number: 'Account
     * number not provided' with '*'.
     */
    @TestTemplate
    void anAccountNumberTypedAndBlankedIsNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.clearField("ACCTSID");
        screen.fillIn("CARDSID", CARD_A.number());
        screen.pressEnter();

        assertAskedFor(screen);
    }

    /**
     * An account number typed on the first display and then erased with Erase EOF arrives with
     * no content: 'Account number not provided' with '*'.
     */
    @TestTemplate
    void anAccountNumberTypedAndErasedOnTheFirstDisplayIsNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        Keys.eraseEof(screen, "ACCTSID");
        screen.fillIn("CARDSID", CARD_A.number());
        screen.pressEnter();

        assertAskedFor(screen);
    }

    /**
     * An asterisk alone is no account number, typed or left by the answer before: both give
     * 'Account number not provided' with '*'.
     */
    @TestTemplate
    void anAsteriskAloneIsNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "*", CARD_A.number());
        assertAskedFor(screen);

        screen.pressEnter();
        assertAskedFor(screen);
    }

    /**
     * Eleven zeros are a number, but zero: no account number. 'Account number not provided'
     * with '*' in place of the zeros.
     */
    @TestTemplate
    void elevenZerosAreNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000000", CARD_A.number());

        assertAskedFor(screen);
    }

    /**
     * Each form of no account number beside no card number is 'No input received' with '*' in
     * both: blanks in both, an asterisk in both, zeros in both, both typed and erased.
     */
    @TestTemplate
    void everyFormOfNoNumberInBothFieldsIsNoInputReceived(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, " ", "  ");
        prompt().account("*").card("*").message("No input received").on(screen);

        lookUp(screen, "*", "*");
        prompt().account("*").card("*").message("No input received").on(screen);

        lookUp(screen, "00000000000", "0000000000000000");
        prompt().account("*").card("*").message("No input received").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseCardView(screen);
        screen.fillIn("ACCTSID", "00000000001");
        screen.fillIn("CARDSID", "9680294154603697");
        Keys.eraseEof(screen, "ACCTSID");
        Keys.eraseEof(screen, "CARDSID");
        screen.pressEnter();
        prompt().account("*").card("*").message("No input received").on(screen);
    }

    /**
     * Letters in the account number are refused, wherever they stand: 'ABC', eleven small
     * letters, a letter in the last position, in the first, an X behind ten digits. Each gives
     * 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'; the account number is sent back
     * empty, the card number as typed, and no card is read.
     */
    @TestTemplate
    void lettersInTheAccountNumberAreRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"ABC", "abcdefghijk", "0000000000A", "A0000000001", "1234567890X"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A sign in the account number is refused: '-1', '+1' and '-0000000001' each give 'ACCOUNT
     * FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER' with the account number empty.
     */
    @TestTemplate
    void aSignInTheAccountNumberIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"-1", "+1", "-0000000001"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A decimal point, a currency sign or a comma in the account number is refused: '1.5',
     * '.50', '$600' and '1,000' each give 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'
     * with the account number empty.
     */
    @TestTemplate
    void pointsAndMoneyMarksInTheAccountNumberAreRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"1.5", ".50", "$600", "1,000"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A blank inside or in front of the digits is refused: '0000 000001' and ' 0000000001' each
     * give 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'. Nothing is moved to the right
     * or filled.
     */
    @TestTemplate
    void aBlankInsideOrInFrontOfTheAccountNumberIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"0000 000001", " 0000000001"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * An asterisk with anything beside it is not the mark of an empty field: '**', '*1' and
     * '*0000000001' are refused with 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER' and
     * the account number is sent back empty, without '*'.
     */
    @TestTemplate
    void anAsteriskWithOtherCharactersIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"**", "*1", "*0000000001"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * Fewer than eleven digits are refused: '1', '35', '600' and ten digits each give 'ACCOUNT
     * FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER' with the account number empty. '1' is not
     * account 00000000001: nothing is filled with zeros.
     */
    @TestTemplate
    void anAccountNumberOfFewerThanElevenDigitsIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"1", "35", "600", "0000000001"}) {
            assertRefused(screen, value);
        }

        lookUp(screen, "00000000001", CARD_A.number());
        showing(CARD_A).on(screen);
    }

    /**
     * Zeros shorter than the field, '0', '00' and ten zeros, are taken for no account number:
     * 'Account number not provided' with '*', as for eleven zeros.
     */
    @TestTemplate
    void zerosShorterThanTheAccountNumberAreNoAccountNumber(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"0", "00", "0000000000"}) {
            lookUp(screen, value, CARD_A.number());
            assertAskedFor(screen);
        }
    }

    /**
     * Both numbers not numeric: the account is edited first and its message stays, 'ACCOUNT
     * FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'; neither number is shown again.
     */
    @TestTemplate
    void bothNumbersNotNumericGiveTheAccountMessage(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "ABC", "XYZ");

        prompt().message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER").on(screen);
    }

    /**
     * No account number and a card number that is not numeric: 'Account number not provided'
     * stays; '*' in the account number, the card number sent back empty.
     */
    @TestTemplate
    void noAccountNumberAndACardNumberNotNumericAsksForTheAccount(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("CARDSID", "XYZ");
        screen.pressEnter();

        prompt().account("*").message("Account number not provided").on(screen);
    }

    /**
     * An account number that is not numeric and no card number: the account message stays;
     * the account number is sent back empty and the card number shows '*'.
     */
    @TestTemplate
    void anAccountNumberNotNumericAndNoCardNumberGiveTheAccountMessage(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.pressEnter();

        prompt().card("*").message("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER").on(screen);
    }

    /**
     * Exactly eleven and sixteen digits that are not zero are accepted, leading zeros included,
     * and answered by the file: card A; card B, whose number begins with a zero; eleven and
     * sixteen nines, and card number 0000000000000001, which pass the edit and are not found.
     */
    @TestTemplate
    void elevenAndSixteenDigitsAreAcceptedAndAnsweredByTheFile(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);

        lookUp(screen, "00000000002", "0923877193247330");
        showing(CARD_B).on(screen);

        lookUp(screen, "99999999999", "9999999999999999");
        prompt().account("99999999999").card("9999999999999999")
                .message("Did not find cards for this search condition").on(screen);

        lookUp(screen, "00000000001", "0000000000000001");
        prompt().account("00000000001").card("0000000000000001")
                .message("Did not find cards for this search condition").on(screen);
    }

    /**
     * Eleven and sixteen characters fill the two fields and are received whole, the last
     * position included: a letter in the eleventh position of the account number and in the
     * sixteenth of the card number is refused, and a card number that differs from card A's in
     * its sixteenth digit only is not found. A terminal takes no character beyond them.
     */
    @TestTemplate
    void theLastPositionOfEachFieldIsReceived(ScreenTestContext screen) {
        openCardView(screen);

        assertRefused(screen, "0000000000A");

        lookUp(screen, "00000000001", "968029415460369X");
        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER").on(screen);

        lookUp(screen, "00000000001", "9680294154603690");
        prompt().account("00000000001").card("9680294154603690")
                .message("Did not find cards for this search condition").on(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
    }

    /**
     * The account number is required and edited but takes no part in the lookup: card A is
     * shown with an account number no card belongs to, and with the account number of card B,
     * and ACCTSID keeps the number typed, not the account of the card.
     */
    @TestTemplate
    void theAccountNumberTakesNoPartInTheLookup(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000099", "9680294154603697");
        showing(CARD_A).account("00000000099").on(screen);

        lookUp(screen, "00000000002", "9680294154603697");
        showing(CARD_A).account("00000000002").on(screen);
    }
}
