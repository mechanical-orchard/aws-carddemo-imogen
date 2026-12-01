package carddemo.screens.cocrdupc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page after each answer (COCRDUPC 3100-SCREEN-INIT to 3300-SETUP-SCREEN-ATTRS):
 * which fields can be typed into in each state of the conversation, the two fields that are
 * dark, the information line and the message line, which values a page shows, and the header
 * and the fixed texts of the map.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcPageScreenTest extends CocrdupcConversation {

    private static void assertOpen(ScreenTestContext screen, List<String> open, List<String> locked) {
        for (String field : open) {
            screen.assertEditable(field);
        }
        for (String field : locked) {
            screen.assertNotEditable(field);
        }
    }

    /**
     * While the program asks for the two numbers only ACCTSID and CARDSID can be typed into: on
     * the first page, after a refused number and after a card that was not found. The four
     * fields of the card and the dark day are protected.
     */
    @TestTemplate
    void whileAskingOnlyTheTwoNumbersAreOpen(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        assertOpen(screen, NUMBER_FIELDS, DETAIL_FIELDS);
        screen.assertNotEditable("EXPDAY");

        lookUp(screen, "ABC", CARD_A.number());
        asking("ABC", CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);
        assertOpen(screen, NUMBER_FIELDS, DETAIL_FIELDS);

        lookUp(screen, "00000000001", NO_SUCH_CARD);
        asking("00000000001", NO_SUCH_CARD).message(NOT_FOUND).on(screen);
        assertOpen(screen, NUMBER_FIELDS, DETAIL_FIELDS);
    }

    /**
     * Once a card is shown the protection flips: the two numbers are protected and the four
     * fields of the card open; the same on the no-change answer, on a refusal and after F12.
     */
    @TestTemplate
    void whileACardIsShownOrRefusedOnlyItsFourFieldsAreOpen(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        assertOpen(screen, DETAIL_FIELDS, NUMBER_FIELDS);
        screen.assertNotEditable("EXPDAY");

        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
        assertOpen(screen, DETAIL_FIELDS, NUMBER_FIELDS);

        screen.fillIn("CRDSTCD", "X");
        screen.pressEnter();
        refused(CARD_A).status("X").message(STATUS_REFUSED).on(screen);
        assertOpen(screen, DETAIL_FIELDS, NUMBER_FIELDS);

        screen.pressFunctionKey("F12");
        showing(CARD_A).message(STATUS_REFUSED).on(screen);
        assertOpen(screen, DETAIL_FIELDS, NUMBER_FIELDS);
    }

    /**
     * With 'Changes validated.Press F5 to save' the four fields of the card go from open to
     * protected, and they stay protected after the save: on both pages none of the six typed
     * fields can be typed into.
     */
    @TestTemplate
    void aValidatedChangeAndASavedOneLockAllSixFields(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        assertOpen(screen, DETAIL_FIELDS, NUMBER_FIELDS);

        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);
        assertOpen(screen, List.of(), NUMBER_FIELDS);
        assertOpen(screen, List.of(), DETAIL_FIELDS);

        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        assertOpen(screen, List.of(), NUMBER_FIELDS);
        assertOpen(screen, List.of(), DETAIL_FIELDS);
        screen.assertNotEditable("EXPDAY");
    }

    /**
     * After a save that failed the two numbers are open again while the page still shows the
     * card's numbers and the validated values, and the four fields of the card stay protected.
     */
    @TestTemplate
    void afterAFailedSaveTheTwoNumbersAreOpenAndTheFourFieldsLocked(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        deleteCard(CARD_A.number());
        screen.pressFunctionKey("F5");

        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);
        assertOpen(screen, NUMBER_FIELDS, DETAIL_FIELDS);
        assertEquals("00000000001", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("9680294154603697", typed(screen, "CARDSID"), "CARDSID");
    }

    /**
     * The day of the expiry date is never shown and never open, yet it travels with the page:
     * a card expiring on the 13th keeps the 13 when only its month is changed, and a terminal
     * reads nothing in the field on any page of the conversation.
     */
    @TestTemplate
    void theDayIsNeverShownAndIsKeptThroughASave(ScreenTestContext screen) {
        openCard(screen, ROW_2);
        screen.assertNotEditable("EXPDAY");
        if (onATerminal(screen)) {
            assertEquals("", shown(screen, "EXPDAY"), "EXPDAY while the card is shown");
        }

        screen.fillIn("EXPMON", "12");
        screen.pressEnter();
        validated(ROW_2).month("12").on(screen);
        screen.assertNotEditable("EXPDAY");
        screen.pressFunctionKey("F5");
        saved(ROW_2).month("12").on(screen);
        screen.assertNotEditable("EXPDAY");
        if (onATerminal(screen)) {
            assertEquals("", shown(screen, "EXPDAY"), "EXPDAY after the save");
        }

        assertSaved(screen, "0683586198171516", "00000000027", "WARD JONES", "2025-12-13", "Y");
    }

    /**
     * The key line 'ENTER=Process F3=Exit' is on every page. The second key line 'F5=Save
     * F12=Cancel' is dark until a change is validated, visible on that page only, and dark again
     * after the save and after F12.
     */
    @TestTemplate
    void theSecondKeyLineShowsOnlyWhileAValidatedChangeWaits(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        assertEquals("ENTER=Process F3=Exit", shown(screen, "FKEYS"), "FKEYS");
        assertSecondKeyLineIsDark(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        assertSecondKeyLineIsDark(screen);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        assertEquals("F5=Save F12=Cancel", shown(screen, "FKEYSC"), "FKEYSC");
        assertEquals("ENTER=Process F3=Exit", shown(screen, "FKEYS"), "FKEYS");

        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);
        assertSecondKeyLineIsDark(screen);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        assertSecondKeyLineIsDark(screen);
    }

    /** A terminal reads nothing where the dark key line is, and the field cannot be typed into. */
    private static void assertSecondKeyLineIsDark(ScreenTestContext screen) {
        screen.assertNotEditable("FKEYSC");
        if (onATerminal(screen)) {
            assertEquals("", shown(screen, "FKEYSC"), "FKEYSC");
        }
    }

    /**
     * The information line shows one text on every send, by the state: 'Please enter Account and
     * Card Number', 'Details of selected card shown above', 'Update card details presented
     * above.', 'Changes validated.Press F5 to save', 'Changes committed to database'.
     */
    @TestTemplate
    void theInformationLineNamesTheStateOfTheConversation(ScreenTestContext screen) {
        openCardUpdate(screen);
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");
        screen.pressEnter();
        assertEquals("Please enter Account and Card Number", shown(screen, "INFOMSG"), "INFOMSG");

        lookUp(screen, CARD_A);
        assertEquals("Details of selected card shown above", shown(screen, "INFOMSG"), "INFOMSG");

        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        assertEquals("Update card details presented above.", shown(screen, "INFOMSG"), "INFOMSG");

        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        assertEquals("Changes validated.Press F5 to save", shown(screen, "INFOMSG"), "INFOMSG");

        screen.pressFunctionKey("F5");
        assertEquals("Changes committed to database", shown(screen, "INFOMSG"), "INFOMSG");
        saved(CARD_A).month("06").on(screen);
    }

    /**
     * After a save that failed the information line says 'Changes unsuccessful. Please try
     * again' beside the message of the failure.
     */
    @TestTemplate
    void theInformationLineAfterAFailedSave(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_B);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        deleteCard(CARD_B.number());
        screen.pressFunctionKey("F5");

        assertEquals("Changes unsuccessful. Please try again", shown(screen, "INFOMSG"), "INFOMSG");
        failed(CARD_B).status("N").message(NOT_LOCKED).on(screen);
    }

    /**
     * The information line is sent bright and without protection on every page, and the second
     * key line likewise on the validated page: both can be typed over. What is typed there is
     * never read: the next answer is the same as without it and writes the text again.
     */
    @TestTemplate
    void whatIsTypedOverTheInformationLineIsNeverRead(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.assertEditable("INFOMSG");

        screen.fillIn("INFOMSG", "00000000001 9680294154603697");
        screen.pressEnter();
        asking(STAR, STAR).message(NO_INPUT).on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.fillIn("INFOMSG", "N");
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.assertEditable("FKEYSC");

        screen.fillIn("FKEYSC", "F5=Cancel");
        screen.fillIn("INFOMSG", "Changes refused");
        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");
    }

    /**
     * The message line shows one message or none and keeps it for one answer only: a refused
     * account number shows the account message; valid numbers after it show the card with no
     * message; the no-change message is gone on the validated page; and the page of a save shows
     * none, the confirmation being in the information line.
     */
    @TestTemplate
    void aMessageLastsForOneAnswer(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);
        screen.assertNoMessage();

        lookUp(screen, "ABC", CARD_A.number());
        screen.assertMessage("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER");
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.assertNoMessage();

        screen.pressEnter();
        screen.assertMessage("No change detected with respect to values fetched.");
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.assertNoMessage();

        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        screen.assertNoMessage();
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        assertEquals("Changes committed to database", shown(screen, "INFOMSG"), "INFOMSG");
    }

    /**
     * The '*' of a missing value marks the field that is missing and no other: a missing card
     * number beside a valid account number; a refused status beside three fetched values shows
     * no '*' at all; a blanked year shows '*' in the year only. The marks are set anew by every
     * answer: once the value is corrected none is left.
     */
    @TestTemplate
    void theStarOfAMissingValueMarksThatFieldOnly(ScreenTestContext screen) {
        openCardUpdate(screen);
        screen.fillIn("ACCTSID", "00000000001");
        screen.pressEnter();
        asking("00000000001", STAR).message(NO_CARD).on(screen);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.fillIn("CRDSTCD", "X");
        screen.pressEnter();
        refused(CARD_A).status("X").message(STATUS_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "Y");
        screen.clearField("EXPYEAR");
        screen.pressEnter();
        refused(CARD_A).year(STAR).message(YEAR_REFUSED).on(screen);

        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(CARD_A).year("2026").on(screen);
        for (String field : List.of("ACCTSID", "CARDSID", "CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR")) {
            assertTrue(!shown(screen, field).contains("*"), field + " shows a '*'");
        }
    }

    /**
     * Which values a page shows: on a refused, a validated and a saved page the values last
     * received, lower case included; on the page of a shown card the values on file, which
     * replace what was typed after the no-change answer and after F12.
     */
    @TestTemplate
    void typedValuesStayOnRefusedValidatedAndSavedPages(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "john smith");
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).name("john smith").month("13").message(MONTH_REFUSED).on(screen);

        screen.fillIn("EXPMON", "11");
        screen.pressEnter();
        validated(CARD_A).name("john smith").month("11").on(screen);

        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);
        screen.assertField("CRDNAME", "IMMANUEL KESSLER");
        screen.assertField("EXPMON", "05");

        screen.fillIn("CRDNAME", "john smith");
        screen.fillIn("EXPMON", "11");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).name("john smith").month("11").on(screen);
    }

    /**
     * The header of every send: transaction CCUP, program COCRDUPC, the two titles, the date
     * and the time of the send; and the fixed texts of the map around the fields.
     */
    @TestTemplate
    void theHeaderAndTheFixedTextsOfTheMap(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        assertEquals("CCUP", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COCRDUPC", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
        assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
        assertEquals("01/15/24", shown(screen, "CURDATE"), "CURDATE");
        assertEquals("08:30:00", shown(screen, "CURTIME"), "CURTIME");

        if (onATerminal(screen)) {
            List<String> lines = screen.getEngine().readScreenLines().stream()
                    .map(line -> line.replace('\0', ' ').strip()).toList();
            String all = String.join("\n", lines);
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Update Credit Card Details",
                    "Account Number    :", "Card Number       :", "Name on card      :", "Card Active Y/N   :",
                    "Expiry Date       :")) {
                assertTrue(all.contains(literal), "'" + literal + "' is not on the screen");
            }
            assertTrue(lines.stream().anyMatch(line -> line.matches("Expiry Date       :\\s+05\\s*/\\s*2025.*")),
                    "month and year are not shown with '/' between them: " + lines);
        }
    }
}
