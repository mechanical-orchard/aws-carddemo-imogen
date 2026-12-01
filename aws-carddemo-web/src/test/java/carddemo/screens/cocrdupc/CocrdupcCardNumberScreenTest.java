package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The card number typed on the prompt (COCRDUPC 1100-RECEIVE-MAP 598-605, 1220-EDIT-CARD): the
 * forms that count as not supplied, the forms that are refused as no number of sixteen digits,
 * and what the page shows of each. CARDSID has no justification in the map: a short value
 * arrives with blanks behind it and is refused.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcCardNumberScreenTest extends CocrdupcConversation {

    private static final String ACCOUNT = "00000000001";

    /** Types each value as the card number beside account 1 and expects it refused and shown again as typed. */
    private static void assertEachRefused(ScreenTestContext screen, List<String> values) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.fillIn("ACCTSID", ACCOUNT);
        for (String value : values) {
            screen.fillIn("CARDSID", value);
            screen.pressEnter();
            asking(ACCOUNT, value).message(CARD_REFUSED).on(screen);
        }
    }

    /**
     * The card number left untouched beside a valid account number: 'Card number not provided',
     * the account number shown again, '*' in CARDSID; the account number alone looks no card up.
     * Enter again with nothing touched repeats the answer.
     */
    @TestTemplate
    void aCardNumberLeftEmptyIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);
        screen.assertMessage("Card number not provided");

        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);
    }

    /**
     * A card number of spaces, a lone '*', a number typed and blanked, and a number typed and
     * emptied with Erase EOF on the first page are each 'Card number not provided'.
     */
    @TestTemplate
    void aCardNumberOfSpacesOrAStarOrBlankedOrErasedIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        typeNumbers(screen, ACCOUNT, CARD_A.number());
        Keys.eraseEof(screen, "CARDSID");
        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);

        screen.fillIn("CARDSID", CARD_A.number());
        screen.clearField("CARDSID");
        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);

        screen.fillIn("CARDSID", "*");
        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);

        screen.fillIn("CARDSID", "                ");
        screen.pressEnter();
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);
    }

    /** Sixteen zeros count as no card number: 'Card number not provided' with '*' in place of the zeros. */
    @TestTemplate
    void aCardNumberOfSixteenZerosIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, ACCOUNT, "0000000000000000");
        asking(ACCOUNT, STAR).message(NO_CARD).on(screen);
    }

    /**
     * Letters in the card number: 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER', the
     * value shown again as typed, the account number kept, no card looked up. A letter in the
     * first or the last of sixteen positions is enough.
     */
    @TestTemplate
    void aCardNumberWithLettersIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("ABCD", "968029415460369X", "X680294154603697"));
        screen.assertMessage("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER");
    }

    /**
     * A sign, a decimal point, a currency sign, a comma or a '*' beside digits is no number:
     * each is refused with the card message and shown again as typed.
     */
    @TestTemplate
    void aCardNumberWithASignAPointOrAMarkIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen,
                List.of("-680294154603697", "9680.94154603697", "$600", "1,000", "+1", "*968029415460369"));
    }

    /**
     * A blank inside or in front of the digits is no number: '9680 29415460369' and
     * ' 968029415460369' are refused with the card message and shown again with the blank.
     */
    @TestTemplate
    void aCardNumberWithABlankInsideOrInFrontIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("9680 29415460369", " 968029415460369"));
    }

    /**
     * Fewer than sixteen digits are refused with the card message and shown again as typed:
     * '1', '4111' and fifteen digits.
     */
    @TestTemplate
    void aCardNumberOfFewerThanSixteenDigitsIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("1", "4111", "968029415460369"));
    }

    /**
     * Zeros shorter than the field, '0', '0000' and fifteen zeros, are taken for no card number:
     * 'Card number not provided' with '*'.
     */
    @TestTemplate
    void zerosShorterThanTheFieldAreNoCardNumber(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.fillIn("ACCTSID", ACCOUNT);

        for (String zeros : List.of("0", "0000", "000000000000000")) {
            screen.fillIn("CARDSID", zeros);
            screen.pressEnter();
            asking(ACCOUNT, STAR).message(NO_CARD).on(screen);
        }
    }

    /**
     * Enter with nothing touched after a refused card number repeats the refusal; a pair that
     * was not found is looked up and not found again; the card number corrected shows the card.
     */
    @TestTemplate
    void enterUntouchedAfterARefusedCardNumberRepeatsTheRefusal(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, ACCOUNT, "4111");
        asking(ACCOUNT, "4111").message(CARD_REFUSED).on(screen);
        screen.pressEnter();
        asking(ACCOUNT, "4111").message(CARD_REFUSED).on(screen);

        screen.fillIn("CARDSID", "9680294154603698");
        screen.pressEnter();
        asking(ACCOUNT, "9680294154603698").message(NOT_FOUND).on(screen);
        screen.pressEnter();
        asking(ACCOUNT, "9680294154603698").message(NOT_FOUND).on(screen);

        screen.fillIn("CARDSID", "9680294154603697");
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }
}
