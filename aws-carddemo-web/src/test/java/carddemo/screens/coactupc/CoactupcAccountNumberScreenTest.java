package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The one field of the first page, the account number (COACTUPC 1100-RECEIVE-MAP and
 * 1210-EDIT-ACCOUNT): nothing, spaces or '*' alone is "no input"; anything that is not eleven
 * digits, or is all zeros, is refused with one message and shown as typed; eleven digits are
 * looked up whatever their value. The map gives the field no justification, so a short number
 * is not filled with zeros.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcAccountNumberScreenTest extends CoactupcConversation {

    /**
     * Enter with the field blanked, which is answered 'No input received', and then with the value
     * typed, which must be refused as no number and shown as typed.
     */
    private static void assertNotANumber(ScreenTestContext screen, String typed) {
        screen.clearField("ACCTSID");
        screen.pressEnter();
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);
        fetch(screen, typed);
        assertPage(screen, Page.ASKING, number(typed), NOT_A_NUMBER);
    }

    /**
     * Enter with the account number never typed answers 'No input received': '*' is put in the
     * field, which stays the one open field; the details stay empty and nothing is read.
     * 'Account number not provided' is never shown.
     */
    @TestTemplate
    void anAccountNumberNeverTypedIsNoInput(ScreenTestContext screen) {
        open(screen);

        screen.pressEnter();

        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);
    }

    /**
     * An account number of spaces, one or eleven, is no input: 'No input received' with '*' in the
     * field.
     */
    @TestTemplate
    void anAccountNumberOfSpacesIsNoInput(ScreenTestContext screen) {
        open(screen);

        fetch(screen, " ");
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseAccountUpdate(screen);

        fetch(screen, "           ");
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);
    }

    /**
     * '*' alone is no input: Enter with the '*' the program put in the field left in place repeats
     * 'No input received', and so does a '*' typed. '**' and '*1' are not this case: they are
     * refused as a number.
     */
    @TestTemplate
    void anAsteriskAloneIsNoInput(ScreenTestContext screen) {
        open(screen);
        screen.pressEnter();
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        screen.pressEnter();
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        assertNotANumber(screen, "**");

        fetch(screen, "*");
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        assertNotANumber(screen, "*1");
    }

    /**
     * An account number typed and then blanked is no input: overtyped with spaces, and erased
     * with the Erase EOF key on a page that was sent with the field empty.
     */
    @TestTemplate
    void anAccountNumberTypedAndBlankedIsNoInput(ScreenTestContext screen) {
        open(screen);

        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        Keys.eraseEof(screen, "ACCTSID");
        screen.pressEnter();
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);

        screen.fillIn("ACCTSID", ACCOUNT_1.id);
        screen.clearField("ACCTSID");
        screen.pressEnter();
        assertPage(screen, Page.ASKING, number("*"), NO_INPUT);
    }

    /**
     * An account number with a letter or a space in it is refused with 'Account Number if supplied
     * must be a 11 digit Non-Zero Number': shown as typed, with no '*', the details empty, nothing
     * read. Letters, lower case, a letter behind ten digits, a space in front of and inside
     * digits.
     */
    @TestTemplate
    void anAccountNumberWithALetterOrASpaceIsRefused(ScreenTestContext screen) {
        open(screen);

        for (String typed : List.of("ABC", "ABCDEFGHIJK", "abc", "1234567890A", " 0000000001", "00000 00001")) {
            assertNotANumber(screen, typed);
        }
    }

    /**
     * An account number with a sign, a point or another mark is refused with the same message and
     * shown as typed: '-1', '+1', '1.5', '.50', '$600', '1,000', '**', '0000.000001'.
     */
    @TestTemplate
    void anAccountNumberWithASignOrAMarkIsRefused(ScreenTestContext screen) {
        open(screen);

        for (String typed : List.of("-1", "+1", "1.5", ".50", "$600", "1,000", "**", "0000.000001")) {
            assertNotANumber(screen, typed);
        }
    }

    /**
     * An account number of fewer than eleven digits is refused and shown as typed, left-justified:
     * the program neither pads it nor fills it with zeros, so '1' is not account 1.
     */
    @TestTemplate
    void anAccountNumberOfFewerThanElevenDigitsIsRefused(ScreenTestContext screen) {
        open(screen);

        for (String typed : List.of("1", "35", "600", "1234567890")) {
            assertNotANumber(screen, typed);
        }

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /** An account number of zeros is refused: eleven zeros, and the short zeros '0' and '00'. */
    @TestTemplate
    void anAccountNumberOfZerosIsRefused(ScreenTestContext screen) {
        open(screen);

        for (String typed : List.of("00000000000", "0", "00")) {
            assertNotANumber(screen, typed);
        }
    }

    /**
     * Eleven digits that are not all zero are looked up whatever their value: eleven nines find the
     * account with the largest number; a number on no file is answered by the cross-reference read,
     * not by the edit.
     */
    @TestTemplate
    void elevenDigitsAreLookedUpWhateverTheirValue(ScreenTestContext screen) {
        open(screen);

        fetch(screen, NO_SUCH_ACCOUNT);
        assertPage(screen, Page.ASKING, number(NO_SUCH_ACCOUNT), notInCrossReference(NO_SUCH_ACCOUNT));

        fetch(screen, ACCOUNT_99999999999.id);
        assertPage(screen, Page.SHOWN, showing(ACCOUNT_99999999999, CUSTOMER_999999999), NO_MESSAGE);
    }

    /**
     * An account whose number is a multiple of 4,294,967,296 is looked up and shown like any
     * other. Such a number is zero when it is cut to 32 bits, and it is not zero.
     */
    @TestTemplate
    void anAccountNumberThatIsAMultipleOfTwoToThe32ndIsLookedUp(ScreenTestContext screen) throws Exception {
        Account account = new Account("04294967296").with(a -> a.group = "TWOTOTHE32");
        Customer customer = new Customer("042949672").with(c -> c.firstName = "Thea");
        open(screen);
        addAccount(account);
        addCustomer(customer);
        addCrossReference("4000004294967296", customer.id, account.id);

        fetch(screen, account.id);

        assertPage(screen, Page.SHOWN, showing(account, customer), NO_MESSAGE);
    }

    /**
     * A refused number does not stay in the way: after 'ABC' and after a number on no file, the
     * number of account 1 typed over it is looked up and the message is gone.
     */
    @TestTemplate
    void aNumberTypedOverARefusedOneIsLookedUp(ScreenTestContext screen) {
        open(screen);
        assertNotANumber(screen, "ABC");
        fetch(screen, NO_SUCH_ACCOUNT);
        assertPage(screen, Page.ASKING, number(NO_SUCH_ACCOUNT), notInCrossReference(NO_SUCH_ACCOUNT));

        fetch(screen, ACCOUNT_1.id);

        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * The account number ends after eleven positions: of twelve characters the first eleven are
     * the number, and account 1 is looked up for '000000000019'.
     */
    @TestTemplate
    void aTwelfthCharacterIsNotPartOfTheAccountNumber(ScreenTestContext screen) {
        open(screen);

        fetch(screen, "000000000019");

        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }
}
