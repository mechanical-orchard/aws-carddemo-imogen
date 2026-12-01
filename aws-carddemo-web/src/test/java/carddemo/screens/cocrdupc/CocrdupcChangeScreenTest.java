package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * Whether the user changed anything (COCRDUPC 1200-EDIT-MAP-INPUTS 668-714): the comparison of
 * what the screen sends back with the card as it was fetched, which runs before any edit; the
 * four edits that every difference sets off, in the order name, status, month, year; and the
 * page of a change that passed them all.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcChangeScreenTest extends CocrdupcConversation {

    /**
     * Enter on a shown card with nothing changed: 'No change detected with respect to values
     * fetched.', the card shown again as fetched, its four fields open, the state unchanged;
     * and again on the next Enter. Nothing is read or written.
     */
    @TestTemplate
    void enterWithNothingChangedIsNoChangeDetected(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);

        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
        screen.assertMessage("No change detected with respect to values fetched.");
        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
        assertNothingWritten(asSeeded);
    }

    /**
     * The comparison ignores letter case: the name retyped with the same letters in mixed case
     * and the status retyped as 'y' are no change, and the page shows the fetched values again,
     * upper case in place of what was typed. The status edit did not run.
     */
    @TestTemplate
    void theSameLettersInAnotherCaseAreNoChange(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "Immanuel Kessler");
        screen.fillIn("CRDSTCD", "y");
        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
        screen.assertField("CRDNAME", "IMMANUEL KESSLER");
        screen.assertField("CRDSTCD", "Y");

        screen.fillIn("CRDNAME", "immanuel kessler");
        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);
    }

    /**
     * A name that is blank on file never compares equal: the card is shown with CRDNAME empty,
     * and Enter with nothing touched is taken as a change and refused with 'Card name not
     * provided' and '*' in the name. Once a name is typed the card validates and is saved.
     */
    @TestTemplate
    void aCardWithNoNameOnFileIsRefusedUntouchedAndSavedOnceNamed(ScreenTestContext screen) {
        openCard(screen, CARD_NO_NAME);
        screen.assertField("CRDNAME", "");

        screen.pressEnter();
        refused(CARD_NO_NAME).name(STAR).message(NO_NAME).on(screen);
        screen.pressEnter();
        refused(CARD_NO_NAME).name(STAR).message(NO_NAME).on(screen);

        screen.fillIn("CRDNAME", "NOW NAMED");
        screen.pressEnter();
        validated(CARD_NO_NAME).name("NOW NAMED").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_NO_NAME).name("NOW NAMED").on(screen);
        assertSaved(screen, "4000000000000070", "00000000070", "NOW NAMED", "2026-04-15", "Y");
    }

    /**
     * A status that is a space on file never compares equal either: Enter with nothing touched
     * is refused with 'Card Active Status must be Y or N' and '*' in the status.
     */
    @TestTemplate
    void aCardWithNoStatusOnFileIsRefusedUntouched(ScreenTestContext screen) {
        openCard(screen, CARD_NO_STATUS);
        screen.assertField("CRDSTCD", "");

        screen.pressEnter();
        refused(CARD_NO_STATUS).status(STAR).message(STATUS_REFUSED).on(screen);
        assertOnFile(CARD_NO_STATUS);
    }

    /**
     * No change on a refused page: after month 13 was refused, the month put back to the value
     * on file is 'No change detected', but the page stays that of a refusal: 'Update card
     * details presented above.', the fields as received and open. A name retyped in lower case
     * on that page is still no change and stays as typed.
     */
    @TestTemplate
    void noChangeAfterARefusalKeepsThePageOfTheRefusal(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).month("13").message(MONTH_REFUSED).on(screen);

        screen.fillIn("EXPMON", "05");
        screen.pressEnter();
        refused(CARD_A).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDNAME", "immanuel kessler");
        screen.pressEnter();
        refused(CARD_A).name("immanuel kessler").message(NO_CHANGE).on(screen);

        screen.fillIn("EXPMON", "11");
        screen.pressEnter();
        validated(CARD_A).name("immanuel kessler").month("11").on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * Any difference runs all four edits and the first that fails gives the message: with the
     * name, the status, the month and the year all wrong it is the name's, 'Card name can only
     * contain alphabets and spaces', and all four are shown as typed, open, on the page 'Update
     * card details presented above.'.
     */
    @TestTemplate
    void withAllFourFieldsWrongTheMessageIsTheNames(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "J0HN");
        screen.fillIn("CRDSTCD", "X");
        screen.fillIn("EXPMON", "13");
        screen.fillIn("EXPYEAR", "1900");
        screen.pressEnter();
        refused(CARD_A).name("J0HN").status("X").month("13").year("1900").message(NAME_REFUSED).on(screen);
        screen.assertMessage("Card name can only contain alphabets and spaces");
        assertOnFile(CARD_A);
    }

    /**
     * With the name untouched and the status and the month wrong the message is the status's;
     * with only the month and the year wrong it is the month's; with only the year wrong the
     * year's. Each wrong field is shown as typed, the others as fetched.
     */
    @TestTemplate
    void theFirstFailingEditInTheOrderNameStatusMonthYearGivesTheMessage(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDSTCD", "X");
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "Y");
        screen.fillIn("EXPYEAR", "1900");
        screen.pressEnter();
        refused(CARD_A).month("13").year("1900").message(MONTH_REFUSED).on(screen);

        screen.fillIn("EXPMON", "05");
        screen.pressEnter();
        refused(CARD_A).year("1900").message(YEAR_REFUSED).on(screen);
    }

    /**
     * Every edit passed: 'Changes validated.Press F5 to save', no message, the six fields shown
     * as typed and all protected, the second key line 'F5=Save F12=Cancel' visible; nothing is
     * written yet.
     */
    @TestTemplate
    void aChangeThatPassesEveryEditIsValidatedAndLocked(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "JOHN SMITH");
        screen.fillIn("CRDSTCD", "N");
        screen.fillIn("EXPMON", "11");
        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(CARD_A).name("JOHN SMITH").status("N").month("11").year("2026").on(screen);
        screen.assertField("INFOMSG", "Changes validated.Press F5 to save");
        screen.assertField("FKEYSC", "F5=Save F12=Cancel");
        for (String field : DETAIL_FIELDS) {
            screen.assertNotEditable(field);
        }
        assertOnFile(CARD_A);
    }

    /**
     * One changed field is enough: only the status, or only the month, validates with the other
     * three as fetched.
     */
    @TestTemplate
    void oneChangedFieldIsEnoughToValidate(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);

        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * Once a card is shown its two numbers are not edited again: through the no-change answer,
     * a refusal, a validation and the save, ACCTSID and CARDSID show the fetched numbers on
     * every page, protected, and the record written carries them.
     */
    @TestTemplate
    void theTwoNumbersStayAsFetchedOnEveryPageOfACard(ScreenTestContext screen) {
        openCard(screen, CARD_B);

        screen.pressEnter();
        showing(CARD_B).message(NO_CHANGE).on(screen);
        screen.fillIn("EXPYEAR", "2100");
        screen.pressEnter();
        refused(CARD_B).year("2100").message(YEAR_REFUSED).on(screen);
        screen.fillIn("EXPYEAR", "2027");
        screen.pressEnter();
        validated(CARD_B).year("2027").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_B).year("2027").on(screen);
        screen.assertField("ACCTSID", "00000000002");
        screen.assertField("CARDSID", "0923877193247330");

        assertSaved(screen, "0923877193247330", "00000000002", "ENRICO ROSENBAUM", "2027-08-11", "Y");
    }
}
