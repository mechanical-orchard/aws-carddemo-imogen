package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The account filter of the credit card list (ACCTSID, eleven positions, COCRDLIC
 * 2210-EDIT-ACCOUNT): not supplied, eleven digits with and without a card, and every form
 * that is no eleven-digit number. The map gives the field no justification and no fill, so a
 * short value reaches the program padded on the right with blanks and is refused.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicAccountFilterScreenTest extends CocrdlicConversation {

    /**
     * An account filter of blanks is no filter: one space typed, and eleven spaces typed, each
     * list every card from the first on, show the field empty again and give no message.
     */
    @TestTemplate
    void spacesInTheAccountFilterAreNoFilter(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", " ");
        screen.pressEnter();
        firstPage().on(screen);

        screen.fillIn("ACCTSID", "           ");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * An account filter typed and erased again before the key is no filter: the field is sent
     * with no content, every card is listed and the field is shown empty.
     */
    @TestTemplate
    void anAccountFilterTypedAndErasedIsNoFilter(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        Keys.eraseEof(screen, "ACCTSID");

        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * A filter in force is removed by overtyping it with blanks: the field comes back empty,
     * the message is gone, and the cards are listed from the first card that was shown on, here
     * the eighth, as page 1.
     */
    @TestTemplate
    void anAccountFilterInForceIsRemovedByBlankingIt(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();

        page("1").rows(cards(8, 14)).on(screen);
    }

    /**
     * Eleven digits of an account that has a card: only that account's card is listed, in row
     * 1, the rows below it empty with their selection fields closed; the filter is shown again
     * as typed and stays open; the scan ran to the end of the file, so 'NO MORE RECORDS TO
     * SHOW' with the information line.
     */
    @TestTemplate
    void elevenDigitsOfAnAccountListItsCard(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();

        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * Eleven digits that no card's account matches, on page 1: 'NO RECORDS FOUND FOR THIS
     * SEARCH CONDITION.', no row, every selection field closed, the filter shown as typed and
     * no information line.
     */
    @TestTemplate
    void elevenDigitsOfNoAccountFindNoRecords(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "99999999999");
        screen.pressEnter();

        page("1").account("99999999999").message(NO_RECORDS_FOUND).noInfoLine().on(screen);
    }

    /**
     * Fewer than eleven digits are refused with 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT
     * NUMBER': one digit, two digits and ten digits. The file is not read: the rows are those
     * of the page shown before, with its page number; every selection field is closed; the
     * filter is shown as typed; there is no information line.
     */
    @TestTemplate
    void fewerThanElevenDigitsAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String digits : List.of("1", "35", "0000000035")) {
            screen.fillIn("ACCTSID", digits);
            screen.pressEnter();
            firstPage().account(digits).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * A short account filter typed on page 2 leaves page 2 as it was shown: its seven cards and
     * its page number, with the message and every selection field closed.
     */
    @TestTemplate
    void aRefusedAccountFilterLeavesTheRowsOfThePageShownBefore(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");

        screen.fillIn("ACCTSID", "35");
        screen.pressEnter();

        page("2").rows(cards(8, 14)).account("35").filterInError()
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * Letters are refused with the account filter's message wherever they stand, and shown
     * again as typed: eleven letters, a letter in the last position and in the first, and
     * lower-case letters.
     */
    @TestTemplate
    void lettersInTheAccountFilterAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of("ABCDEFGHIJK", "0000000003A", "A0000000035", "abc")) {
            screen.fillIn("ACCTSID", value);
            screen.pressEnter();
            firstPage().account(value).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * A sign, a decimal point, a currency sign or a comma make the account filter no number:
     * '-0000000035', '+0000000035', '0000000035-', '00000035.00', '.50', '$600', '$0000000035'
     * and '00,000,0035' are each refused and shown again as typed, as are the amounts '600'
     * and '-1'.
     */
    @TestTemplate
    void signsAndMarksInTheAccountFilterAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of("-0000000035", "+0000000035", "0000000035-", "00000035.00", ".50", "$600",
                "$0000000035", "00,000,0035", "600", "-1")) {
            screen.fillIn("ACCTSID", value);
            screen.pressEnter();
            firstPage().account(value).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * A blank among the digits makes the account filter no number: a leading blank before ten
     * digits, a leading blank before two, and a blank in the middle are refused, and the field
     * shows the value again with its blank where it was typed.
     */
    @TestTemplate
    void aBlankAmongTheDigitsOfTheAccountFilterIsRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of(" 0000000035", " 35", "00000 00035")) {
            screen.fillIn("ACCTSID", value);
            screen.pressEnter();
            firstPage().account(value).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * Eleven zeros count as no filter: every card is listed with no message, and the field
     * comes back empty, not as typed.
     */
    @TestTemplate
    void elevenZerosInTheAccountFilterAreNoFilter(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000000");
        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * Zeros shorter than the field count as no filter too: the program compares the field as a
     * number with zero before it asks whether it is numeric, and the blanks behind the zeros
     * do not make that number another one. One zero, two zeros and ten zeros each list every
     * card with no message and come back as an empty field.
     */
    @TestTemplate
    void zerosShorterThanTheAccountFilterAreNoFilter(ScreenTestContext screen) {
        openTheList(screen);

        for (String zeros : List.of("0", "00", "0000000000")) {
            screen.fillIn("ACCTSID", zeros);
            screen.pressEnter();
            firstPage().on(screen);
        }
    }

    /**
     * The field holds eleven characters and no more: of twelve digits typed the first eleven
     * are the filter, so '000000000359' lists the card of account 00000000035; of twelve
     * characters with a letter among the first eleven, those eleven are refused and shown.
     */
    @TestTemplate
    void ofAnAccountFilterLongerThanTheFieldTheFirstElevenCharactersCount(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "000000000359");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.fillIn("ACCTSID", "1234567890AB");
        screen.pressEnter();
        page("1").account("1234567890A").rows(cards(8, 8)).filterInError()
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * A filter in error is repeated by an untouched Enter, because the field comes back with
     * every key; once it is corrected the list is read with it, the message is gone and the
     * selection field of the row that shows a card is open again.
     */
    @TestTemplate
    void aRefusedAccountFilterIsRepeatedUntilItIsCorrected(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "1");
        screen.pressEnter();
        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.pressEnter();
        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A filter in error that is blanked ends the error: every card is listed again from the
     * first card shown on, the selection fields are open, the information line is back.
     */
    @TestTemplate
    void aRefusedAccountFilterThatIsBlankedEndsTheError(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        screen.pressEnter();
        firstPage().account("ABC").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();

        firstPage().on(screen);
    }

    /**
     * The account filter stays in force on every later key because the page sends it back:
     * after it listed the account's card, Enter, F8 and F7 each answer with the filter still
     * in its field and only that card listed.
     */
    @TestTemplate
    void theAccountFilterStaysInForceOnEveryLaterKey(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "00000000035");
        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.pressEnter();
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(screen);

        screen.pressFunctionKey("F8");
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_PAGES).noInfoLine().on(screen);

        screen.pressFunctionKey("F7");
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_PREVIOUS_PAGES).noInfoLine().on(screen);
    }
}
