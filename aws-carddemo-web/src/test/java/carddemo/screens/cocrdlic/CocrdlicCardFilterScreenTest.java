package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The card filter of the credit card list (CARDSID, sixteen positions, COCRDLIC
 * 2220-EDIT-CARD) and the two filters together: not supplied, sixteen digits with and without
 * a card, every form that is no sixteen-digit number, and which message, which rows and which
 * protection the page has when one filter or both are refused.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicCardFilterScreenTest extends CocrdlicConversation {

    /**
     * A card filter of blanks is no filter: one space, sixteen spaces, and a number typed and
     * erased again each list every card from the first on, show the field empty and give no
     * message.
     */
    @TestTemplate
    void spacesInTheCardFilterAreNoFilter(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("CARDSID", " ");
        screen.pressEnter();
        firstPage().on(screen);

        screen.fillIn("CARDSID", "                ");
        screen.pressEnter();
        firstPage().on(screen);

        screen.fillIn("CARDSID", "4859452612877065");
        Keys.eraseEof(screen, "CARDSID");
        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * Sixteen digits of a card on file: that card alone is listed in row 1, the filter is shown
     * again, the account filter stays empty, 'NO MORE RECORDS TO SHOW' with the information
     * line.
     */
    @TestTemplate
    void sixteenDigitsOfACardListThatCard(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();

        page("1").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * Sixteen digits of no card on file, on page 1: 'NO RECORDS FOUND FOR THIS SEARCH
     * CONDITION.', no row, every selection field closed, the filter shown as typed, no
     * information line.
     */
    @TestTemplate
    void sixteenDigitsOfNoCardFindNoRecords(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("CARDSID", "4111111111111111");
        screen.pressEnter();

        page("1").card("4111111111111111").message(NO_RECORDS_FOUND).noInfoLine().on(screen);
    }

    /**
     * Fewer than sixteen digits are refused with 'CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT
     * NUMBER': one digit and fifteen digits. The file is not read: the rows and page number of
     * the page shown before, every selection field closed, the filter shown as typed, no
     * information line.
     */
    @TestTemplate
    void fewerThanSixteenDigitsAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String digits : List.of("4", "485945261287706")) {
            screen.fillIn("CARDSID", digits);
            screen.pressEnter();
            firstPage().card(digits).filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * Anything that is no digit makes the card filter no number: letters, a letter in the last
     * position, hyphens or blanks between groups of four, a sign, a decimal point and a leading
     * blank are each refused with the card filter's message and shown again as typed.
     */
    @TestTemplate
    void whatIsNoDigitInTheCardFilterIsRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of("ABCDEFGHIJKLMNOP", "485945261287706X", "4859-4526-1287-7", "4859 4526 1287 7",
                "-485945261287706", "485945261287.065", " 485945261287706")) {
            screen.fillIn("CARDSID", value);
            screen.pressEnter();
            firstPage().card(value).filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * The forms an amount is written in are no card number: '600', '$600', '.50' and '-1' are
     * each refused with the card filter's message and shown again as typed; the file is not
     * read, and every selection field is closed.
     */
    @TestTemplate
    void amountsInTheCardFilterAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of("600", "$600", ".50", "-1")) {
            screen.fillIn("CARDSID", value);
            screen.pressEnter();
            firstPage().card(value).filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * A sign or a currency sign makes sixteen characters no card number, in front of the digits
     * or behind them: '+485945261287706', '$485945261287706', '485945261287706-',
     * '485945261287706+' and '4859,4526,1287,7' fill the field, are refused with the card
     * filter's message and are shown again as typed; so is '+4', a sign before a short number.
     */
    @TestTemplate
    void signsAndMarksInAFullCardFilterAreRefused(ScreenTestContext screen) {
        openTheList(screen);

        for (String value : List.of("+485945261287706", "$485945261287706", "485945261287706-", "485945261287706+",
                "4859,4526,1287,7", "+4")) {
            screen.fillIn("CARDSID", value);
            screen.pressEnter();
            firstPage().card(value).filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
        }
    }

    /**
     * The field holds sixteen characters and no more: of seventeen digits typed the first
     * sixteen are the filter, so '48594526128770659' lists card 4859452612877065.
     */
    @TestTemplate
    void ofACardFilterLongerThanTheFieldTheFirstSixteenCharactersCount(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("CARDSID", "48594526128770659");
        screen.pressEnter();

        page("1").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * Sixteen zeros count as no filter: every card is listed with no message and the field
     * comes back empty. Zeros shorter than the field do the same: the program compares the
     * field as a number with zero before it asks whether it is numeric.
     */
    @TestTemplate
    void zerosInTheCardFilterAreNoFilter(ScreenTestContext screen) {
        openTheList(screen);

        for (String zeros : List.of("0000000000000000", "0", "000")) {
            screen.fillIn("CARDSID", zeros);
            screen.pressEnter();
            firstPage().on(screen);
        }
    }

    /**
     * With both filters valid a card is listed only if it matches both: the account of the
     * card and that card's number list the card.
     */
    @TestTemplate
    void bothFiltersTogetherListTheCardThatMatchesBoth(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000007");
        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();

        page("1").account("00000000007").card("4859452612877065").rows(cards(21, 21))
                .message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * An account and the number of another account's card match no card: 'NO RECORDS FOUND FOR
     * THIS SEARCH CONDITION.', no row, both filters shown as typed, no information line.
     */
    @TestTemplate
    void bothFiltersTogetherFindNothingWhenTheCardIsOfAnotherAccount(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000007");
        screen.fillIn("CARDSID", "0500024453765740");
        screen.pressEnter();

        page("1").account("00000000007").card("0500024453765740").message(NO_RECORDS_FOUND).noInfoLine().on(screen);
    }

    /**
     * Both filters in error give one message, the account filter's; both fields are shown as
     * typed, the rows are those shown before and every selection field is closed.
     */
    @TestTemplate
    void bothFiltersInErrorGiveTheAccountFiltersMessage(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "ABC");
        screen.fillIn("CARDSID", "XYZ");
        screen.pressEnter();

        firstPage().account("ABC").card("XYZ").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .on(screen);
    }

    /**
     * The account filter in error beside a valid card filter: the account filter's message, no
     * read, the rows shown before and not the card the card filter names; the card filter is
     * shown as typed.
     */
    @TestTemplate
    void aRefusedAccountFilterBesideAValidCardFilterReadsNothing(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "35");
        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();

        firstPage().account("35").card("4859452612877065").filterInError()
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * A valid account filter beside a card filter in error: the card filter's message, and no
     * read although the account filter is good; the rows shown before, every selection field
     * closed, both filters shown as typed.
     */
    @TestTemplate
    void aRefusedCardFilterBesideAValidAccountFilterReadsNothing(ScreenTestContext screen) {
        openTheList(screen);

        screen.fillIn("ACCTSID", "00000000035");
        screen.fillIn("CARDSID", "4");
        screen.pressEnter();

        firstPage().account("00000000035").card("4").filterInError()
                .message(CARD_FILTER_REFUSED).noInfoLine().on(screen);
    }

    /**
     * Correcting the account filter while the card filter is still wrong brings the card
     * filter's message forward; correcting that too reads the list with both.
     */
    @TestTemplate
    void theCardFiltersMessageShowsOnceTheAccountFilterIsCorrected(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("ACCTSID", "ABC");
        screen.fillIn("CARDSID", "XYZ");
        screen.pressEnter();
        firstPage().account("ABC").card("XYZ").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .on(screen);

        screen.fillIn("ACCTSID", "00000000007");
        screen.pressEnter();
        firstPage().account("00000000007").card("XYZ").filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                .on(screen);

        screen.fillIn("CARDSID", "4859452612877065");
        screen.pressEnter();
        page("1").account("00000000007").card("4859452612877065").rows(cards(21, 21))
                .message(NO_MORE_RECORDS).on(screen);
    }

    /**
     * A card filter in error is repeated by an untouched Enter and ended by blanking the field:
     * the list is read again, the selection fields are open, the information line is back.
     */
    @TestTemplate
    void aRefusedCardFilterIsRepeatedUntilItIsBlanked(ScreenTestContext screen) {
        openTheList(screen);
        screen.fillIn("CARDSID", "4");
        screen.pressEnter();
        firstPage().card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);

        screen.pressEnter();
        firstPage().card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine().on(screen);

        screen.clearField("CARDSID");
        screen.pressEnter();
        firstPage().on(screen);
    }
}
