package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The selection fields (SEL0001 to SEL0010, one character each): Enter takes the first row,
 * from the top, whose field holds a character, and acts on it for the user that row shows
 * (COUSR00C PROCESS-ENTER-KEY). U or u transfers to the update screen, D or d to the delete
 * screen, each with that row's id; any other character is refused with 'Invalid selection.
 * Valid values are U and D' and the list is read again; a character beside a row that shows
 * no user is nothing at all.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cSelectionScreenTest extends Cousr00cConversation {

    /** U against the first row transfers to the update screen, which shows ADMIN001 fetched. */
    @TestTemplate
    void upperCaseUSelectsTheUserForUpdate(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 1, "U");

        screen.pressEnter();

        assertUpdateScreenFor(screen, "ADMIN001");
    }

    /** A lower-case u is accepted exactly as U: against row 6 it leads to the update screen for USER0001. */
    @TestTemplate
    void lowerCaseUSelectsTheUserForUpdate(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 6, "u");

        screen.pressEnter();

        assertUpdateScreenFor(screen, "USER0001");
    }

    /**
     * D against the last row transfers to the delete screen, which shows USER0005; the
     * selection itself deletes nothing: the file still holds its ten users.
     */
    @TestTemplate
    void upperCaseDSelectsTheUserForDeleteAndDeletesNothing(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 10, "D");

        screen.pressEnter();

        assertDeleteScreenFor(screen, "USER0005");
        assertEquals(SAMPLE_USERS, usersOnFileNow(), "users on file");
    }

    /** A lower-case d is accepted exactly as D: against row 7 it leads to the delete screen for USER0002. */
    @TestTemplate
    void lowerCaseDSelectsTheUserForDelete(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 7, "d");

        screen.pressEnter();

        assertDeleteScreenFor(screen, "USER0002");
    }

    /**
     * Any other character against a row that shows a user is refused: 'Invalid selection.
     * Valid values are U and D', the first page listed again, the character still in its
     * field, and no transfer.
     */
    @TestTemplate
    void anXIsRefusedAsAnInvalidSelection(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        mark(screen, 3, "X");

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);
    }

    /**
     * Every character that is not U, u, D or d is refused alike: S, A, a digit, a question
     * mark, an asterisk, a slash, Y and a lower-case x each get the same message with the
     * character shown again.
     */
    @TestTemplate
    void lettersDigitsAndMarksAreRefusedAlike(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (String character : List.of("S", "A", "1", "?", "*", "/", "Y", "x")) {
            mark(screen, 3, character);
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE).selected(3, character), INVALID_SELECTION);
        }
    }

    /**
     * On a file that ends within the page read, the listing that follows the refusal meets the
     * end of the file and its message replaces the refusal: with ten users, X against the
     * first row is answered with 'You have reached the bottom of the page...'; the X stays and
     * nobody is selected.
     */
    @TestTemplate
    void onAFileOfOnePageTheBottomMessageReplacesTheRefusal(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 1, "X");

        screen.pressEnter();

        assertList(screen, page("00000001", SAMPLE_USERS).selected(1, "X"), REACHED_BOTTOM);
    }

    /** The same on a list shorter than a page: three users, X against the second, and the bottom-of-list message. */
    @TestTemplate
    void onAShortListTheBottomMessageReplacesTheRefusal(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        mark(screen, 2, "X");

        screen.pressEnter();

        assertList(screen, page("00000001", listOf(3)).selected(2, "X"), REACHED_BOTTOM);
    }

    /** As soon as an eleventh user follows the page, the refusal is what is shown. */
    @TestTemplate
    void withAnEleventhUserTheRefusalIsShown(ScreenTestContext screen) {
        reseed(usersOnFile(11));
        openList(screen);
        mark(screen, 1, "X");

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE).selected(1, "X"), INVALID_SELECTION);
    }

    /**
     * A refused selection leaves the page it was typed on: X against USER0013 on page 2 is
     * answered on page 1, listed from the first user, where the X is now beside USER0003.
     */
    @TestTemplate
    void aRefusedSelectionGoesBackToTheFirstPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        mark(screen, 4, "X");

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE).selected(4, "X"), INVALID_SELECTION);
    }

    /**
     * A character against a row that shows no user selects nobody and is not refused, whatever
     * it is: on a list of three users U in row 5, D in row 10 and X in row 4 each leave the
     * list as it is, with the character still in its field and no 'Invalid selection' message.
     */
    @TestTemplate
    void aCharacterBesideAnEmptyRowIsNothing(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);

        mark(screen, 5, "U");
        screen.pressEnter();
        assertList(screen, page("00000001", listOf(3)).selected(5, "U"), REACHED_BOTTOM);

        mark(screen, 5, " ");
        mark(screen, 10, "D");
        screen.pressEnter();
        assertList(screen, page("00000001", listOf(3)).selected(10, "D"), REACHED_BOTTOM);

        mark(screen, 10, " ");
        mark(screen, 4, "X");
        screen.pressEnter();
        assertList(screen, page("00000001", listOf(3)).selected(4, "X"), REACHED_BOTTOM);
    }

    /**
     * Of several rows marked the first from the top decides: D against USER0001 and U against
     * USER0006 lead to the delete screen for USER0001.
     */
    @TestTemplate
    void ofSeveralMarkedRowsTheFirstDecidesForDelete(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "D");
        mark(screen, 7, "U");

        screen.pressEnter();

        assertDeleteScreenFor(screen, "USER0001");
    }

    /** U against ADMIN001 in row 1 and D against USER0009 in row 10 lead to the update screen for ADMIN001. */
    @TestTemplate
    void ofSeveralMarkedRowsTheFirstDecidesForUpdate(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 1, "U");
        mark(screen, 10, "D");

        screen.pressEnter();

        assertUpdateScreenFor(screen, "ADMIN001");
    }

    /**
     * A refused character in the first marked row stops a valid one below it: X in row 1 and U
     * in row 2 get 'Invalid selection. Valid values are U and D', no transfer, both characters
     * still shown.
     */
    @TestTemplate
    void aRefusedCharacterInTheFirstMarkedRowStopsAValidOneBelow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 1, "X");
        mark(screen, 2, "U");

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE).selected(1, "X").selected(2, "U"), INVALID_SELECTION);
    }

    /**
     * A selection field holding a space is no selection: U typed against USER0003's row and
     * overtyped with a space before Enter selects nobody, and the page is listed again.
     */
    @TestTemplate
    void aSelectionOvertypedWithASpaceIsNoSelection(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        mark(screen, 3, "U");
        mark(screen, 3, " ");

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /** A space typed into an untouched selection field is no selection either. */
    @TestTemplate
    void aSpaceTypedIntoASelectionFieldIsNoSelection(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0004");
        assertList(screen, page("00000001", users(4, 5)), REACHED_BOTTOM);
        mark(screen, 1, " ");
        mark(screen, 2, " ");

        screen.pressEnter();

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A refused character stays in its field and is refused again by every Enter until it is
     * changed; overtyped with a space it is gone and the list has no message.
     */
    @TestTemplate
    void aRefusedCharacterIsRefusedAgainUntilItIsChanged(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 3, "X");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);

        mark(screen, 3, " ");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * U typed over a refused character is acted on by the next Enter for the user the row
     * shows: USER0002 in row 3.
     */
    @TestTemplate
    void aValidCharacterTypedOverARefusedOneIsTaken(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 3, "X");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);

        mark(screen, 3, "U");
        screen.pressEnter();

        assertUpdateScreenFor(screen, "USER0002");
    }

    /**
     * A selection kept by an invalid key is acted on by the next Enter with nothing touched: D
     * against USER0001, F5, Enter leads to the delete screen for USER0001.
     */
    @TestTemplate
    void aSelectionKeptByAnInvalidKeyIsTakenByTheNextEnter(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "D");
        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", FIRST_PAGE).selected(2, "D"), INVALID_KEY);

        screen.pressEnter();

        assertDeleteScreenFor(screen, "USER0001");
    }

    /**
     * A character typed into a selection field and erased, on a page that was sent with the
     * field blank, is not received: no selection, no refusal, the page listed again.
     */
    @TestTemplate
    void aSelectionTypedAndErasedIsNoSelection(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        mark(screen, 4, "U");
        Keys.eraseEof(screen, sel(4));

        screen.pressEnter();

        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * A valid selection is taken at once and a search id sent with it is never looked at: U
     * against USER0001 with USER0015 in the search id leads to the update screen for USER0001.
     */
    @TestTemplate
    void aValidSelectionBeatsTheSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "U");
        screen.fillIn("USRIDIN", "USER0015");

        screen.pressEnter();

        assertUpdateScreenFor(screen, "USER0001");
    }

    /**
     * A refused selection is followed by the listing from the search id sent with it: X in row
     * 2 and USER0005 in the search id show the refusal over USER0005 to USER0014 as page 1,
     * the search id blank, the X now beside USER0006.
     */
    @TestTemplate
    void aRefusedSelectionIsFollowedByTheListingFromTheSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "X");
        screen.fillIn("USRIDIN", "USER0005");

        screen.pressEnter();

        assertList(screen, page("00000001", users(5, 14)).selected(2, "X"), INVALID_SELECTION);
    }

    /**
     * The user selected is the one the row showed, not a user read anew: USER0003 is deleted
     * from the file while the page shows it in row 8, and U against that row still transfers
     * with USER0003, for which the update screen then finds nobody.
     */
    @TestTemplate
    void theIdHandedOverIsTheOneTheRowShowedAlthoughTheUserIsGone(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        deleteUser("USER0003");
        mark(screen, 8, "U");

        screen.pressEnter();

        assertUpdateScreenFindsNobody(screen, "USER0003");
    }

    /**
     * A user added in front of the rows does not shift the selection: the page shows ADMIN002
     * in row 2, AAAA0001 is added to the file, and D against row 2 leads to the delete screen
     * for ADMIN002, not for ADMIN001, who is in the second place of the file by then.
     */
    @TestTemplate
    void aUserAddedInFrontDoesNotShiftTheSelection(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        addUser("AAAA0001");
        mark(screen, 2, "D");

        screen.pressEnter();

        assertDeleteScreenFor(screen, "ADMIN002");
    }

    /**
     * The update screen is handed the id of the row and the list as its caller: U against row
     * 3 of page 2 shows USER0012 fetched there, as if the id had been typed on that screen and
     * Enter pressed; no page of the list is sent.
     */
    @TestTemplate
    void theUpdateScreenIsHandedTheIdOfTheRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        mark(screen, 3, "U");

        screen.pressEnter();

        assertUpdateScreenFor(screen, "USER0012");
    }

    /**
     * The delete screen is handed the id of the row: D against row 9 shows USER0004 with its
     * names and type, and the file is unchanged until F5 is pressed there.
     */
    @TestTemplate
    void theDeleteScreenIsHandedTheIdOfTheRow(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 9, "D");

        screen.pressEnter();

        assertDeleteScreenFor(screen, "USER0004");
        assertEquals(SAMPLE_USERS, usersOnFileNow(), "users on file");
    }

    /**
     * F12 on the update screen reached from the list leads to the menu for administrators,
     * shown anew; the administrator is still signed on and the list opens again from its first
     * page.
     */
    @TestTemplate
    void f12OnTheUpdateScreenLeadsToTheMenu(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN002");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /** F12 on the delete screen reached from the list leads to the menu for administrators as well, and deletes nobody. */
    @TestTemplate
    void f12OnTheDeleteScreenLeadsToTheMenu(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "ADMIN002");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * F3 on the update screen returns to the list, the program that handed over, and F3 on the
     * list then leads to the menu for administrators, not back to the update screen: the list
     * keeps no return point of its own.
     */
    @TestTemplate
    void f3OnTheUpdateScreenReturnsToTheListAndF3ThereToTheMenu(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN002");

        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /** F3 on the delete screen returns to the list, and F3 on the list then leads to the menu for administrators. */
    @TestTemplate
    void f3OnTheDeleteScreenReturnsToTheListAndF3ThereToTheMenu(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "ADMIN002");

        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }
}
