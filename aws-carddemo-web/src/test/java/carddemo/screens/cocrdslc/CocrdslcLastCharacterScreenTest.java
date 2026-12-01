package carddemo.screens.cocrdslc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The last character of a number that arrives from the card list. The list holds the account
 * and card number of a row as characters and moves them to the numeric fields of the
 * communication area (COCRDLIC 531-534); such a move completes the last character to a digit:
 * the digit half of its code is kept and the rest of it becomes that of a digit. Credit Card
 * View takes the two numbers as they arrive (COCRDSLC 0000-MAIN 342-343), reads the card by
 * the completed card number (9100-GETCARD-BYACCTCARD) and shows the completed numbers
 * (1200-SETUP-SCREEN-VARS 462-472): not the characters of the row. The numbers no longer
 * hold a character that is no digit, so the next key is not refused as it is for a letter or
 * a mark in any other position.
 *
 * <p>These tests use the characters whose code ends in the same digit in a mainframe's
 * character set (EBCDIC) and in the one the original is run with for the tests (ASCII): the letters A to I and a to i, which are 1 to
 * 9, and the blank, which is 0.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdslcLastCharacterScreenTest extends CocrdslcConversation {

    private static Card card(String number, String account, String name, String expiry, String status) {
        return new Card(number, account, "333", name, expiry, expiry.substring(5, 7), expiry.substring(0, 4), status);
    }

    /**
     * A card whose number ends in 'A', selected on the list, is read by the number ending in 1,
     * and another card has that number: the screen shows that other card, 'DIGIT LAST', active,
     * expiring 04/2032, with CARDSID '4000000000000001' and the account number of the row
     * selected, both protected, and no message. Nothing of the card selected is shown. Enter and
     * F5 read the same card again; F3 returns to the list.
     */
    @TestTemplate
    void aCardNumberEndingInALetterIsReadFromTheListByTheDigitTheLetterStandsFor(ScreenTestContext screen) {
        Card selected = card("400000000000000A", "00000000071", "LETTER LAST", "2031-03-31", "N");
        Card read = card("4000000000000001", "00000000072", "DIGIT LAST", "2032-04-30", "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, CARDS);
            cardsOnFile(data, List.of(selected, read));
        });
        openCardList(screen);
        assertFirstPageOfTheCardList(screen);
        screen.fillIn("ACCTSID", "00000000071");
        screen.pressEnter();
        screen.assertScreenId("COCRDLIC");
        assertEquals("400000000000000A", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("00000000071", shown(screen, "ACCTNO1"), "ACCTNO1");
        assertEquals("", shown(screen, "CRDNUM2"), "CRDNUM2");

        selectRow(screen, 1);
        showing(read).account("00000000071").fromTheList().on(screen);
        assertEquals("4000000000000001", typed(screen, "CARDSID"), "CARDSID");
        assertEquals("DIGIT LAST", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("Y", shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals("04", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2032", shown(screen, "EXPYEAR"), "EXPYEAR");

        screen.pressEnter();
        showing(read).account("00000000071").fromTheList().on(screen);

        screen.pressFunctionKey("F5");
        showing(read).account("00000000071").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * A card whose number ends in a small 'e', alone on file and selected on the list, is read
     * by the number ending in 5, which no card has: 'Did not find cards for this search
     * condition', CARDSID '4000000000000005' and the account number of the row, both protected,
     * no card. The completed number is sixteen digits, so Enter is not refused: it reads again
     * and gives the same answer. F3 returns to the list, which still shows the row as the file
     * holds it.
     */
    @TestTemplate
    void aCardNumberEndingInALetterIsNotFoundWhenNoCardHasTheCompletedNumber(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(card("400000000000000e", "00000000071", "LETTER LAST", "2031-03-31", "N")));
        });
        openCardList(screen);
        assertEquals("400000000000000e", shown(screen, "CRDNUM1"), "CRDNUM1");

        selectRow(screen, 1);
        prompt().account("00000000071").card("4000000000000005")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000071").card("4000000000000005")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("400000000000000e", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("00000000071", shown(screen, "ACCTNO1"), "ACCTNO1");
    }

    /**
     * A card whose number has fifteen digits and a blank behind them, selected on the list, is
     * read by the number ending in 0, the blank being completed to zero, and another card has
     * that number: the screen shows that other card, 'ENDS IN ZERO', with CARDSID
     * '4000000000000000' and the account number of the row selected. Enter shows it again.
     */
    @TestTemplate
    void aCardNumberEndingInABlankIsReadFromTheListAsEndingInZero(ScreenTestContext screen) {
        Card selected = card("400000000000000 ", "00000000071", "FIFTEEN DIGITS", "2031-03-31", "N");
        Card read = card("4000000000000000", "00000000072", "ENDS IN ZERO", "2033-10-31", "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(selected, read));
        });
        openCardList(screen);
        assertEquals("400000000000000", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("00000000071", shown(screen, "ACCTNO1"), "ACCTNO1");
        assertEquals("4000000000000000", shown(screen, "CRDNUM2"), "CRDNUM2");

        selectRow(screen, 1);
        showing(read).account("00000000071").fromTheList().on(screen);
        assertEquals("ENDS IN ZERO", shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals("10", shown(screen, "EXPMON"), "EXPMON");
        assertEquals("2033", shown(screen, "EXPYEAR"), "EXPYEAR");

        screen.pressEnter();
        showing(read).account("00000000071").fromTheList().on(screen);
    }

    /**
     * A card whose account number on file ends in 'A', selected on the list: the card is read
     * by its own number and shown, and ACCTSID shows the account number ending in 1,
     * '00000000071', protected, not the characters of the row. The card of account 00000000071
     * that is also on file is not the one shown: the account number takes no part in the read.
     * The completed number is eleven digits, so Enter and F8 are not refused and show the card
     * again. F3 returns to the list, which shows the row as the file holds it.
     */
    @TestTemplate
    void anAccountNumberEndingInALetterArrivesFromTheListEndingInTheDigitTheLetterStandsFor(ScreenTestContext screen) {
        Card selected = card("4000000000000094", "0000000007A", "LETTER ACCOUNT END", "2031-03-31", "N");
        Card other = card("4000000000000095", "00000000071", "OTHER CARD", "2032-04-30", "Y");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(selected, other));
        });
        openCardList(screen);
        assertEquals("0000000007A", shown(screen, "ACCTNO1"), "ACCTNO1");
        assertEquals("00000000071", shown(screen, "ACCTNO2"), "ACCTNO2");

        selectRow(screen, 1);
        showing(selected).account("00000000071").fromTheList().on(screen);
        assertEquals("00000000071", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("LETTER ACCOUNT END", shown(screen, "CRDNAME"), "CRDNAME");

        screen.pressEnter();
        showing(selected).account("00000000071").fromTheList().on(screen);

        screen.pressFunctionKey("F8");
        showing(selected).account("00000000071").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("4000000000000094", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("0000000007A", shown(screen, "ACCTNO1"), "ACCTNO1");
    }

    /**
     * A card whose account number on file ends in a small 'i' arrives with the account number
     * ending in 9, '00000000079', and is shown; Enter shows it again.
     */
    @TestTemplate
    void anAccountNumberEndingInASmallLetterArrivesEndingInItsDigit(ScreenTestContext screen) {
        Card selected = card("4000000000000094", "0000000007i", "SMALL LETTER ACCOUNT END", "2031-03-31", "N");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(selected));
        });
        openCardList(screen);
        assertEquals("0000000007i", shown(screen, "ACCTNO1"), "ACCTNO1");

        selectRow(screen, 1);
        showing(selected).account("00000000079").fromTheList().on(screen);

        screen.pressEnter();
        showing(selected).account("00000000079").fromTheList().on(screen);
    }

    /**
     * A card whose account number on file has ten digits and a blank behind them arrives with
     * the account number ending in 0, '00000000070', the blank being completed to zero, and is
     * shown; Enter shows it again.
     */
    @TestTemplate
    void anAccountNumberEndingInABlankArrivesEndingInZero(ScreenTestContext screen) {
        Card selected = card("4000000000000094", "0000000007 ", "TEN DIGIT ACCOUNT", "2031-03-31", "N");
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(selected));
        });
        openCardList(screen);
        assertEquals("0000000007", shown(screen, "ACCTNO1"), "ACCTNO1");

        selectRow(screen, 1);
        showing(selected).account("00000000070").fromTheList().on(screen);

        screen.pressEnter();
        showing(selected).account("00000000070").fromTheList().on(screen);
    }

    /**
     * Both numbers of a row ending in a letter: card '400000000000000B' of account
     * '0000000007C', alone on file, is read by the number ending in 2, which no card has: 'Did
     * not find cards for this search condition' with ACCTSID '00000000073' and CARDSID
     * '4000000000000002', both protected. Enter gives the same answer; F3 returns to the list
     * with the row as the file holds it.
     */
    @TestTemplate
    void bothNumbersOfARowEndingInALetterArriveCompleted(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            cardsOnFile(data, List.of(card("400000000000000B", "0000000007C", "BOTH END IN LETTERS", "2031-03-31", "N")));
        });
        openCardList(screen);
        assertEquals("400000000000000B", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("0000000007C", shown(screen, "ACCTNO1"), "ACCTNO1");

        selectRow(screen, 1);
        prompt().account("00000000073").card("4000000000000002")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressEnter();
        prompt().account("00000000073").card("4000000000000002")
                .message("Did not find cards for this search condition").fromTheList().on(screen);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COCRDLIC");
        assertEquals("400000000000000B", shown(screen, "CRDNUM1"), "CRDNUM1");
        assertEquals("0000000007C", shown(screen, "ACCTNO1"), "ACCTNO1");
    }
}
