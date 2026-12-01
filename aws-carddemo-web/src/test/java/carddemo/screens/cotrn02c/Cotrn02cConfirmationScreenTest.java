package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The confirmation and the five fields of free text (COTRN02C PROCESS-ENTER-KEY, the EVALUATE
 * on CONFIRMI, and ADD-TRANSACTION): the confirmation is read last, Y and y add, a blank and N
 * and n ask, anything else is refused; source, description, merchant name, city and ZIP are
 * taken and stored exactly as typed.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cConfirmationScreenTest extends Cotrn02cConversation {

    /**
     * Source, description, merchant name, city and ZIP have one rule, not empty: lower case,
     * spaces in front, marks and the characters of a web page are shown again and stored
     * character for character, each padded on the right with spaces. Each of the five is
     * stored whole at its full length, 10, 60, 30, 25 and 10 characters, and as a single
     * character.
     */
    @TestTemplate
    void theFiveTextsAreShownAndStoredExactlyAsTyped(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        enter(screen, "TRNSRC", "web form", "TDESC", "  Refund <b>50%</b> & more", "MNAME", "O'Brien & Sons #2",
                "MCITY", "st. john's", "MZIP", "AB1 2CD");
        checkPage().with("TRNSRC", "web form").with("TDESC", "  Refund <b>50%</b> & more")
                .with("MNAME", "O'Brien & Sons #2").with("MCITY", "st. john's").with("MZIP", "AB1 2CD").on(screen);

        confirm(screen);
        addedPage(FIRST_NEW_ID).on(screen);
        written().with("TRNSRC", "web form").with("TDESC", "  Refund <b>50%</b> & more")
                .with("MNAME", "O'Brien & Sons #2").with("MCITY", "st. john's").with("MZIP", "AB1 2CD")
                .under(FIRST_NEW_ID);

        String source = "S23456789T";
        String description = "D".repeat(58) + "xY";
        String name = "N".repeat(28) + "xY";
        String city = "C".repeat(23) + "xY";
        String zip = "Z23456789T";
        typeCompleteFormWithY(screen);
        enter(screen, "TRNSRC", source, "TDESC", description, "MNAME", name, "MCITY", city, "MZIP", zip);
        addedPage(SECOND_NEW_ID).on(screen);
        written().with("TRNSRC", source).with("TDESC", description).with("MNAME", name).with("MCITY", city)
                .with("MZIP", zip).under(SECOND_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "TRNSRC", "s", "TDESC", "d", "MNAME", "n", "MCITY", "c", "MZIP", "z");
        addedPage("0000000996722790").on(screen);
        written().with("TRNSRC", "s").with("TDESC", "d").with("MNAME", "n").with("MCITY", "c").with("MZIP", "z")
                .under("0000000996722790");
    }

    /**
     * An empty confirmation in each of its forms asks 'Confirm to add this transaction...':
     * never typed into, a space typed, a Y typed and blanked with a space, a Y typed and
     * erased. N and n are answered the same way, with the letter still in the field and every
     * value kept: the form is neither cleared nor left. Nothing is added until a Y is typed
     * over the N.
     */
    @TestTemplate
    void anEmptyConfirmationAndNAskForTheConfirmation(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteForm(screen);
        type(screen, "CONFIRM", "Y");
        Keys.eraseEof(screen, "CONFIRM");
        screen.pressEnter();
        checkPage().on(screen);

        enterWithoutTheCard(screen, "CONFIRM", " ");
        checkPage().on(screen);

        type(screen, "CONFIRM", "Y");
        screen.clearField("CONFIRM");
        enterWithoutTheCard(screen);
        checkPage().on(screen);

        enter(screen, "CONFIRM", "N");
        checkPage().with("CONFIRM", "N").on(screen);

        enter(screen, "CONFIRM", "n");
        checkPage().with("CONFIRM", "n").on(screen);
        assertNothingWritten(before);

        confirm(screen);
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
    }

    /**
     * Any other character in the confirmation is refused with 'Invalid value. Valid values are
     * (Y/N)...' and stays in the field with every value kept: X, x, 1, 0, a question mark, J
     * and S. A Y typed over it adds.
     */
    @TestTemplate
    void anyOtherConfirmationIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteForm(screen);

        for (String value : new String[] {"X", "x", "1", "0", "?", "J", "S"}) {
            enterWithoutTheCard(screen, "CONFIRM", value);
            lookedUp().with("CONFIRM", value).message(INVALID_CONFIRMATION).on(screen);
        }
        assertNothingWritten(before);

        confirm(screen);
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
    }

    /**
     * The confirmation is read last: a Y beside a merchant id that is no number adds nothing;
     * an X beside an empty processing date is not reported, the date is; and only a page that
     * passes everything gets 'Invalid value. Valid values are (Y/N)...' for its X.
     */
    @TestTemplate
    void theConfirmationIsReadAfterEveryOtherField(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);

        enter(screen, "TDESC", "kept text", "MID", "ABC");
        refused(MERCHANT_ID_NOT_NUMERIC).with("TDESC", "kept text").with("MID", "ABC").on(screen);

        enterWithoutTheCard(screen, "CONFIRM", "X");
        lookedUp().with("TDESC", "kept text").with("MID", "ABC").with("CONFIRM", "X")
                .message(MERCHANT_ID_NOT_NUMERIC).on(screen);

        screen.clearField("TPROCDT");
        enter(screen, "MID", "123456789");
        lookedUp().with("TDESC", "kept text").with("TPROCDT", "").with("CONFIRM", "X").message(PROC_DATE_EMPTY)
                .on(screen);

        enter(screen, "TPROCDT", "2024-01-16");
        lookedUp().with("TDESC", "kept text").with("CONFIRM", "X").message(INVALID_CONFIRMATION).on(screen);
        assertNothingWritten(before);
    }
}
