package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Each of the ten selection fields on its own (COUSR00C PROCESS-ENTER-KEY, the ten WHEN arms
 * of lines 152 to 181): what is typed in the field of a row is taken for the user that row
 * shows, and a field that was typed into and then blanked, erased or overtyped holds no
 * selection, in every one of the ten rows.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cSelectionFieldsScreenTest extends Cousr00cConversation {

    /**
     * U typed into the selection field of each row and overtyped with a space before Enter
     * selects nobody: for every row from 1 to 10 the first page is listed again with no message
     * and no character in the field.
     */
    @TestTemplate
    void aSelectionOvertypedWithASpaceIsNoSelectionInAnyRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            screen.pressFunctionKey("F8");
            assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
            mark(screen, row, "U");
            mark(screen, row, " ");
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
    }

    /**
     * D typed into the selection field of each row and erased before Enter is not received:
     * for every row the first page is listed again, nobody is selected and no user is deleted.
     */
    @TestTemplate
    void aSelectionTypedAndErasedIsNoSelectionInAnyRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            screen.pressFunctionKey("F8");
            assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
            mark(screen, row, "D");
            Keys.eraseEof(screen, sel(row));
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
        assertEquals(listOf(23), usersOnFileNow(), "users on file");
    }

    /**
     * A space typed into the untouched selection field of each row is no selection: for every
     * row Enter lists the first page again with no message.
     */
    @TestTemplate
    void aSpaceTypedIsNoSelectionInAnyRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            screen.pressFunctionKey("F8");
            assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
            mark(screen, row, " ");
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
    }

    /**
     * A refused character the page shows again, blanked with a space, is gone: in each row X is
     * refused with 'Invalid selection. Valid values are U and D' and comes back in its field;
     * overtyped with a space, the next Enter lists with no message and an empty field.
     */
    @TestTemplate
    void aRefusedCharacterBlankedWithASpaceIsNoSelectionInAnyRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "X");
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE).selected(row, "X"), INVALID_SELECTION);

            mark(screen, row, " ");
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
    }

    /**
     * A character an invalid key left in the field, blanked with a space, is no selection
     * either: in each row D is kept by F5 with the invalid-key message, and after a space is
     * typed over it Enter lists with no message and deletes nobody.
     */
    @TestTemplate
    void aSelectionKeptByAnInvalidKeyAndBlankedIsNoSelectionInAnyRow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "D");
            screen.pressFunctionKey("F5");
            assertList(screen, page("00000001", FIRST_PAGE).selected(row, "D"), INVALID_KEY);

            mark(screen, row, " ");
            screen.pressEnter();
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
        assertEquals(listOf(23), usersOnFileNow(), "users on file");
    }

    /**
     * U in the selection field of each row selects the user of that row: for every row from 1
     * to 10 the update screen shows the user the row showed, and F3 there comes back to the
     * first page.
     */
    @TestTemplate
    void uInAnyRowSelectsTheUserOfThatRowForUpdate(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
            mark(screen, row, row % 2 == 0 ? "u" : "U");
            screen.pressEnter();
            assertUpdateScreenFor(screen, FIRST_PAGE.get(row - 1));
            screen.pressFunctionKey("F3");
        }
    }

    /**
     * D in the selection field of each row selects the user of that row: for every row the
     * delete screen shows the user the row showed; F3 there comes back to the first page and
     * nobody is deleted.
     */
    @TestTemplate
    void dInAnyRowSelectsTheUserOfThatRowForDelete(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        for (int row = 1; row <= 10; row++) {
            assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
            mark(screen, row, row % 2 == 0 ? "D" : "d");
            screen.pressEnter();
            assertDeleteScreenFor(screen, FIRST_PAGE.get(row - 1));
            screen.pressFunctionKey("F3");
        }
        assertEquals(listOf(23), usersOnFileNow(), "users on file");
    }
}
