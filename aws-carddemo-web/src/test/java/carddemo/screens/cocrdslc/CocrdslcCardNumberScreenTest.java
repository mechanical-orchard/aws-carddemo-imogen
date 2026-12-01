package carddemo.screens.cocrdslc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The edit of the card number (COCRDSLC 2220-EDIT-CARD). CARDSID has sixteen positions, is not
 * justified and not filled. Beside a valid account number, a card number that is not supplied
 * is asked for with 'Card number not provided' and '*' in its place; a value that is not
 * sixteen digits is refused with 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER' and is
 * not shown again. The account number stays as typed, and no card is read.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcCardNumberScreenTest extends CocrdslcConversation {

    /** Types a value into the card number beside account 00000000001, presses Enter and expects the refusal. */
    private static void assertRefused(ScreenTestContext screen, String value) {
        lookUp(screen, "00000000001", value);
        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER").on(screen);
    }

    /** Expects the answer to a card number that was not supplied beside account 00000000001. */
    private static void assertAskedFor(ScreenTestContext screen) {
        prompt().account("00000000001").card("*").message("Card number not provided").on(screen);
    }

    /**
     * An account number alone: 'Card number not provided', the account number shown as typed,
     * '*' in the card number, no card read.
     */
    @TestTemplate
    void aCardNumberNotSuppliedIsAskedFor(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();

        prompt().account("00000000001").card("*").message("Card number not provided").on(screen);
    }

    /**
     * Blanks typed into the card number are no card number: one blank, and sixteen, each give
     * 'Card number not provided' with '*'.
     */
    @TestTemplate
    void blanksInTheCardNumberAreNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", " ");
        assertAskedFor(screen);

        lookUp(screen, "00000000001", "                ");
        assertAskedFor(screen);
    }

    /**
     * A card number typed and then overtyped with blanks is no card number: 'Card number not
     * provided' with '*'.
     */
    @TestTemplate
    void aCardNumberTypedAndBlankedIsNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.fillIn("CARDSID", "9680294154603697");
        screen.clearField("CARDSID");
        screen.pressEnter();

        assertAskedFor(screen);
    }

    /**
     * A card number typed on the first display and then erased with Erase EOF arrives with no
     * content: 'Card number not provided' with '*'.
     */
    @TestTemplate
    void aCardNumberTypedAndErasedOnTheFirstDisplayIsNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.fillIn("CARDSID", "9680294154603697");
        Keys.eraseEof(screen, "CARDSID");
        screen.pressEnter();

        assertAskedFor(screen);
    }

    /**
     * An asterisk alone is no card number, typed or left by the answer before: both give 'Card
     * number not provided' with '*'.
     */
    @TestTemplate
    void anAsteriskAloneIsNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "*");
        assertAskedFor(screen);

        screen.pressEnter();
        assertAskedFor(screen);
    }

    /**
     * Sixteen zeros are a number, but zero: no card number. 'Card number not provided' with '*'
     * in place of the zeros.
     */
    @TestTemplate
    void sixteenZerosAreNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        lookUp(screen, "00000000001", "0000000000000000");

        assertAskedFor(screen);
    }

    /**
     * Letters in the card number are refused, wherever they stand: sixteen letters, a letter in
     * the last position and in the first. Each gives 'CARD ID FILTER,IF SUPPLIED MUST BE A 16
     * DIGIT NUMBER'; the card number is sent back empty, the account number as typed, and no
     * card is read.
     */
    @TestTemplate
    void lettersInTheCardNumberAreRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"ABCDEFGHIJKLMNOP", "968029415460369X", "X680294154603697", "abc"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A sign in the card number is refused: '-680294154603697' and '+1' each give 'CARD ID
     * FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER' with the card number empty.
     */
    @TestTemplate
    void aSignInTheCardNumberIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"-680294154603697", "+1"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A decimal point, a currency sign or a comma in the card number is refused:
     * '9680.94154603697', '$600' and '1,000' each give 'CARD ID FILTER,IF SUPPLIED MUST BE A 16
     * DIGIT NUMBER' with the card number empty.
     */
    @TestTemplate
    void pointsAndMoneyMarksInTheCardNumberAreRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"9680.94154603697", "$600", "1,000"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * A blank inside or in front of the digits is refused: '9680 94154603697' and
     * ' 680294154603697' each give 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER'.
     */
    @TestTemplate
    void aBlankInsideOrInFrontOfTheCardNumberIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"9680 94154603697", " 680294154603697"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * An asterisk with anything beside it is not the mark of an empty field: '**' and
     * '*680294154603697' are refused with 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER'
     * and the card number is sent back empty, without '*'.
     */
    @TestTemplate
    void anAsteriskWithOtherCharactersInTheCardNumberIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"**", "*680294154603697"}) {
            assertRefused(screen, value);
        }
    }

    /**
     * Fewer than sixteen digits are refused: '1', '9680' and fifteen digits each give 'CARD ID
     * FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER' with the card number empty; the sixteen
     * digits of card A then show the card.
     */
    @TestTemplate
    void aCardNumberOfFewerThanSixteenDigitsIsRefused(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"1", "9680", "968029415460369"}) {
            assertRefused(screen, value);
        }

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
    }

    /**
     * Zeros shorter than the field, '0', '00' and fifteen zeros, are taken for no card number:
     * 'Card number not provided' with '*', as for sixteen zeros.
     */
    @TestTemplate
    void zerosShorterThanTheCardNumberAreNoCardNumber(ScreenTestContext screen) {
        openCardView(screen);

        for (String value : new String[] {"0", "00", "000000000000000"}) {
            lookUp(screen, "00000000001", value);
            assertAskedFor(screen);
        }
    }

    /**
     * A refused card number after a card was shown: the card message, and the four fields of
     * the card shown before are empty.
     */
    @TestTemplate
    void aRefusedCardNumberAfterACardWasShownClearsTheCard(ScreenTestContext screen) {
        openCardView(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);

        screen.fillIn("CARDSID", "ABC");
        screen.pressEnter();

        prompt().account("00000000001").message("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER").on(screen);
    }
}
