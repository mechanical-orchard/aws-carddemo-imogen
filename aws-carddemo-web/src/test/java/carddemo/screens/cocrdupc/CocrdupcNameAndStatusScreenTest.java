package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The edits of the name on the card (COCRDUPC 1230-EDIT-NAME) and of the active status
 * (1240-EDIT-CARDSTATUS): what counts as not supplied, what is refused, what is accepted, and
 * what the page shows of each.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcNameAndStatusScreenTest extends CocrdupcConversation {

    private static final String FIFTY_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWX";

    /**
     * A name overtyped with spaces is not supplied: 'Card name not provided', '*' in the name,
     * the other three fields as fetched. The '*' comes back with an untouched Enter and is
     * refused again.
     */
    @TestTemplate
    void aNameOfSpacesIsNotProvided(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.clearField("CRDNAME");
        screen.pressEnter();
        refused(CARD_A).name(STAR).message(NO_NAME).on(screen);
        screen.assertMessage("Card name not provided");

        screen.pressEnter();
        refused(CARD_A).name(STAR).message(NO_NAME).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * A lone '*' typed as the name, and fifty zeros, are not supplied either: 'Card name not
     * provided' with '*' shown.
     */
    @TestTemplate
    void aNameOfAStarOrOfFiftyZerosIsNotProvided(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", "*");
        screen.pressEnter();
        refused(CARD_A).name(STAR).message(NO_NAME).on(screen);

        screen.fillIn("CRDNAME", "0".repeat(50));
        screen.pressEnter();
        refused(CARD_A).name(STAR).message(NO_NAME).on(screen);
    }

    /**
     * A name with a digit, a hyphen, an apostrophe, a period, a comma or a '*' beside letters
     * is refused: 'Card name can only contain alphabets and spaces', the name shown again as
     * typed. One zero and digits alone are refused the same way, not taken for a missing name.
     */
    @TestTemplate
    void aNameWithACharacterThatIsNoLetterIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String name : List.of("JOHN SMITH 2", "J0HN", "MARY-ANN", "O'BRIEN", "J. SMITH", "SMITH, JOHN", "*JOHN",
                "JOHN*", "0", "12345")) {
            screen.fillIn("CRDNAME", name);
            screen.pressEnter();
            refused(CARD_A).name(name).message(NAME_REFUSED).on(screen);
        }
        assertOnFile(CARD_A);
    }

    /**
     * Letters of either case and spaces are accepted in any arrangement, and shown on the
     * validated page as typed: upper case, lower case, mixed, one letter, blanks in front.
     */
    @TestTemplate
    void aNameOfLettersAndSpacesIsAccepted(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String name : List.of("JOHN SMITH", "john smith", "John Q Public", "Q", "  JOHN")) {
            screen.fillIn("CRDNAME", name);
            screen.pressEnter();
            validated(CARD_A).name(name).on(screen);
            screen.pressFunctionKey("F12");
            showing(CARD_A).on(screen);
        }
    }

    /**
     * A name of fifty letters with no space fills the field to its last position, is accepted
     * and is stored whole.
     */
    @TestTemplate
    void aNameOfFiftyLettersIsAcceptedAndStoredWhole(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDNAME", FIFTY_LETTERS);
        screen.pressEnter();
        validated(CARD_A).name(FIFTY_LETTERS).on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).name(FIFTY_LETTERS).on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", FIFTY_LETTERS, "2025-05-20", "Y");
    }

    /**
     * A card whose name on file holds an apostrophe cannot be changed until the name is retyped:
     * untouched it is 'No change detected'; with the month changed the name the screen sends
     * back is edited and refused; with the name retyped without the apostrophe the change
     * validates.
     */
    @TestTemplate
    void aNameOnFileWithAnApostropheBlocksEveryChangeUntilItIsRetyped(ScreenTestContext screen) {
        openCard(screen, CARD_O);
        screen.assertField("CRDNAME", "LUCIOUS O'CONNELL");

        screen.pressEnter();
        showing(CARD_O).message(NO_CHANGE).on(screen);

        screen.fillIn("EXPMON", "07");
        screen.pressEnter();
        refused(CARD_O).month("07").message(NAME_REFUSED).on(screen);

        screen.fillIn("CRDNAME", "LUCIOUS OCONNELL");
        screen.pressEnter();
        validated(CARD_O).name("LUCIOUS OCONNELL").month("07").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_O).name("LUCIOUS OCONNELL").month("07").on(screen);
        assertSaved(screen, "7026637615032277", "00000000031", "LUCIOUS OCONNELL", "2025-07-08", "Y");
    }

    /**
     * A status overtyped with a space, a '*' and a zero are not supplied: 'Card Active Status
     * must be Y or N' with '*' in the status; the '*' comes back with an untouched Enter and is
     * refused again.
     */
    @TestTemplate
    void aStatusOfASpaceAStarOrAZeroIsNotProvided(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.clearField("CRDSTCD");
        screen.pressEnter();
        refused(CARD_A).status(STAR).message(STATUS_REFUSED).on(screen);
        screen.assertMessage("Card Active Status must be Y or N");
        screen.pressEnter();
        refused(CARD_A).status(STAR).message(STATUS_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "0");
        screen.pressEnter();
        refused(CARD_A).status(STAR).message(STATUS_REFUSED).on(screen);

        screen.fillIn("CRDSTCD", "*");
        screen.pressEnter();
        refused(CARD_A).status(STAR).message(STATUS_REFUSED).on(screen);
        assertOnFile(CARD_A);
    }

    /**
     * A status that is neither 'Y' nor 'N' is refused with 'Card Active Status must be Y or N'
     * and shown again as typed: a letter, a digit, a hyphen, and 'n' in lower case.
     */
    @TestTemplate
    void aStatusThatIsNeitherYNorNIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        for (String status : List.of("X", "1", "A", "-", "n")) {
            screen.fillIn("CRDSTCD", status);
            screen.pressEnter();
            refused(CARD_A).status(status).message(STATUS_REFUSED).on(screen);
        }
    }

    /**
     * Lower case is not accepted: 'y' beside a real change is refused with the status message,
     * although 'y' alone compares equal to the 'Y' on file and is no change.
     */
    @TestTemplate
    void aLowerCaseYBesideAChangeIsRefused(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDSTCD", "y");
        screen.pressEnter();
        showing(CARD_A).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDSTCD", "y");
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        refused(CARD_A).status("y").month("06").message(STATUS_REFUSED).on(screen);
    }

    /** 'N' on an active card is accepted and stored. */
    @TestTemplate
    void statusNIsAcceptedAndStored(ScreenTestContext screen) {
        openCard(screen, CARD_A);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");
    }

    /**
     * On a card stored with 'N', 'Y' is the change: untouched it is 'No change detected'; 'Y' is
     * accepted and stored.
     */
    @TestTemplate
    void statusYOnACardThatIsNotActiveIsAcceptedAndStored(ScreenTestContext screen) {
        openCard(screen, CARD_INACTIVE);
        screen.assertField("CRDSTCD", "N");
        screen.pressEnter();
        showing(CARD_INACTIVE).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDSTCD", "Y");
        screen.pressEnter();
        validated(CARD_INACTIVE).status("Y").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_INACTIVE).status("Y").on(screen);
        assertSaved(screen, "4000000000000074", "00000000074", "INACTIVE HOLDER", "2030-12-31", "Y");
    }
}
