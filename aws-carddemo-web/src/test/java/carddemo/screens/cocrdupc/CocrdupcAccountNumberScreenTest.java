package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The account number typed on the prompt (COCRDUPC 1100-RECEIVE-MAP 589-596, 1210-EDIT-ACCOUNT):
 * the forms that count as not supplied, the forms that are refused as no number of eleven
 * digits, and what the page shows of each. ACCTSID has no justification in the map: a short
 * value arrives with blanks behind it and is refused, never padded.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcAccountNumberScreenTest extends CocrdupcConversation {

    private static final String CARD = "9680294154603697";

    /** Types each value as the account number beside card A's number and expects it refused and shown again as typed. */
    private static void assertEachRefused(ScreenTestContext screen, List<String> values) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.fillIn("CARDSID", CARD);
        for (String value : values) {
            screen.fillIn("ACCTSID", value);
            screen.pressEnter();
            asking(value, CARD).message(ACCOUNT_REFUSED).on(screen);
        }
        assertOnFile(CARD_A);
    }

    /**
     * Neither number supplied, the fields untouched: 'No input received', '*' in both numbers,
     * the four fields of the card empty and protected, still asking.
     */
    @TestTemplate
    void neitherNumberSuppliedIsNoInputReceived(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
        screen.assertMessage("No input received");
    }

    /**
     * The other ways of supplying neither number are answered the same: both fields overtyped
     * with spaces, a lone '*' in both (which is also what the page of the refusal sends back),
     * both typed and then emptied with Erase EOF, and zeros of full length in both.
     */
    @TestTemplate
    void spacesStarsErasedFieldsAndZerosInBothNumbersAreNoInputReceived(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        typeNumbers(screen, "00000000001", CARD);
        screen.clearField("ACCTSID");
        screen.clearField("CARDSID");
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);

        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);

        lookUp(screen, "*", "*");
        asking(STAR, STAR).message(NO_INPUT).on(screen);

        lookUp(screen, "00000000000", "0000000000000000");
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * Both numbers typed on the first page and emptied again with Erase EOF arrive with nothing
     * in them: 'No input received'.
     */
    @TestTemplate
    void numbersTypedAndErasedOnTheFirstPageAreNoInputReceived(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        typeNumbers(screen, "00000000001", CARD);
        Keys.eraseEof(screen, "ACCTSID");
        Keys.eraseEof(screen, "CARDSID");
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * The account number left untouched beside a valid card number: 'Account number not
     * provided', '*' in ACCTSID, the card number shown again; the card number alone looks no
     * card up. Enter again with nothing touched repeats the answer, the '*' counting as not
     * supplied.
     */
    @TestTemplate
    void anAccountNumberLeftEmptyIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.fillIn("CARDSID", CARD);
        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);
        screen.assertMessage("Account number not provided");

        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);
    }

    /**
     * An account number of spaces, a lone '*', a number typed and blanked, and a number typed
     * and emptied with Erase EOF on the first page are each 'Account number not provided'.
     */
    @TestTemplate
    void anAccountNumberOfSpacesOrAStarOrBlankedOrErasedIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        typeNumbers(screen, "00000000001", CARD);
        Keys.eraseEof(screen, "ACCTSID");
        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.clearField("ACCTSID");
        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);

        screen.fillIn("ACCTSID", "*");
        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);

        screen.fillIn("ACCTSID", "           ");
        screen.pressEnter();
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);
    }

    /**
     * Eleven zeros count as no account number: 'Account number not provided' with '*' shown in
     * place of the zeros; with the card number empty too the answer is 'No input received'.
     */
    @TestTemplate
    void anAccountNumberOfElevenZerosIsNotProvided(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "00000000000", CARD);
        asking(STAR, CARD).message(NO_ACCOUNT).on(screen);

        screen.fillIn("ACCTSID", "00000000000");
        screen.clearField("CARDSID");
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * Letters in the account number: 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER', the
     * value shown again as typed, the card number kept, no card looked up. A letter in the
     * first or the last of eleven positions is enough.
     */
    @TestTemplate
    void anAccountNumberWithLettersIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("ABC", "abcdefghijk", "0000000000A", "A0000000001", "1234567890X"));
        screen.assertMessage("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER");
    }

    /**
     * A sign, a decimal point, a currency sign, a comma or a '*' beside digits is no number:
     * '-1', '+1', '-0000000001', '1.5', '.50', '$600', '1,000', '*1', '*0000000001' are each
     * refused with the account message and shown again as typed.
     */
    @TestTemplate
    void anAccountNumberWithASignAPointOrAMarkIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen,
                List.of("-1", "+1", "-0000000001", "1.5", ".50", "$600", "1,000", "*1", "*0000000001"));
    }

    /**
     * A blank inside or in front of the digits is no number: '0000 000001' and ' 0000000001'
     * are refused with the account message and shown again with the blank.
     */
    @TestTemplate
    void anAccountNumberWithABlankInsideOrInFrontIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("0000 000001", " 0000000001"));
    }

    /**
     * Fewer than eleven digits are refused with the account message and shown again as typed:
     * '1' is not account 00000000001. The same for '35', '600' and ten digits.
     */
    @TestTemplate
    void anAccountNumberOfFewerThanElevenDigitsIsRefused(ScreenTestContext screen) {
        assertEachRefused(screen, List.of("1", "35", "600", "0000000001"));
    }

    /**
     * Zeros shorter than the field, '0', '00' and ten zeros, are taken for no account number:
     * 'Account number not provided' with '*'.
     */
    @TestTemplate
    void zerosShorterThanTheFieldAreNoAccountNumber(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.fillIn("CARDSID", CARD);

        for (String zeros : List.of("0", "00", "0000000000")) {
            screen.fillIn("ACCTSID", zeros);
            screen.pressEnter();
            asking(STAR, CARD).message(NO_ACCOUNT).on(screen);
        }
    }

    /**
     * Both numbers in error: the account is edited first and its message stays, and each field
     * shows its own fault. Letters in both: the account message, both shown as typed. Once the
     * account number is corrected the card's message appears.
     */
    @TestTemplate
    void withBothNumbersRefusedTheMessageIsTheAccounts(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "ABC", "XYZ");
        asking("ABC", "XYZ").message(ACCOUNT_REFUSED).on(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        asking("00000000001", "XYZ").message(CARD_REFUSED).on(screen);

        lookUp(screen, "1", "4111");
        asking("1", "4111").message(ACCOUNT_REFUSED).on(screen);
    }

    /**
     * One number refused and the other missing: letters in the account number with no card
     * number give the account message and '*' in CARDSID; no account number with letters in the
     * card number gives 'Account number not provided', '*' in ACCTSID and the letters shown.
     * Only when both are missing is the message 'No input received'.
     */
    @TestTemplate
    void withOneNumberRefusedAndTheOtherMissingTheMessageIsTheAccounts(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.pressEnter();
        asking("ABC", STAR).message(ACCOUNT_REFUSED).on(screen);

        screen.clearField("ACCTSID");
        screen.fillIn("CARDSID", "XYZ");
        screen.pressEnter();
        asking(STAR, "XYZ").message(NO_ACCOUNT).on(screen);

        screen.clearField("CARDSID");
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);
    }

    /**
     * Eleven and sixteen digits, neither all zeros, are valid whatever their leading zeros: the
     * card is read. Account 00000000050 with card 0500024453765740 shows 'ANIYA VON', 'Y', '03',
     * '2023'.
     */
    @TestTemplate
    void numbersWithLeadingZerosAreValid(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "00000000050", "0500024453765740");
        showing(ROW_1).on(screen);
        screen.assertField("CRDNAME", "ANIYA VON");
        screen.assertField("EXPMON", "03");
        screen.assertField("EXPYEAR", "2023");
    }

    /**
     * Enter with nothing touched after a refusal repeats it: the refused account number comes
     * back as shown and is refused again. Overtyped with a valid number it shows the card, and
     * the message of the refusal is gone.
     */
    @TestTemplate
    void enterUntouchedAfterARefusedAccountNumberRepeatsTheRefusal(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "ABC", CARD);
        asking("ABC", CARD).message(ACCOUNT_REFUSED).on(screen);
        screen.pressEnter();
        asking("ABC", CARD).message(ACCOUNT_REFUSED).on(screen);

        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }
}
