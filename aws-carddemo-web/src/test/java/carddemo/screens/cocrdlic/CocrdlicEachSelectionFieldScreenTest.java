package carddemo.screens.cocrdlic;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Each of the seven selection fields of the credit card list by itself. The program receives
 * CRDSEL1 to CRDSEL7 one by one (COCRDLIC 2100-RECEIVE-SCREEN 972-978), edits every one of
 * them (2250-EDIT-ARRAY 1099-1115) and sets the attributes of each row in statements of its
 * own (1250-SETUP-ARRAY-ATTRIBS 751-831), so every form of a selection is tried in every row
 * of a full page: a space, a code typed and blanked, a code typed and erased, a character that
 * is no code, and the two codes.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdlicEachSelectionFieldScreenTest extends CocrdlicConversation {

    /**
     * A space typed into the selection field of any row is no selection: for each of the seven
     * rows the page is shown again with every selection field blank and open, the information
     * line and no message.
     */
    @TestTemplate
    void aSpaceInAnySelectionFieldIsNoSelection(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            select(screen, row, " ");
            screen.pressEnter();
            firstPage().on(screen);
        }
    }

    /**
     * A code typed into the selection field of any row and overtyped with a space before the
     * key is no selection, whether the code was S, U or a character that is no code: for each
     * of the seven rows the page is shown again with no message and nothing is opened.
     */
    @TestTemplate
    void aCodeTypedAndBlankedInAnySelectionFieldIsNoSelection(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            for (String code : List.of("S", "U", "X")) {
                select(screen, row, code);
                screen.clearField("CRDSEL" + row);
                screen.pressEnter();
                firstPage().on(screen);
            }
        }
    }

    /**
     * A code typed into the selection field of any row and erased before the key is no
     * selection: for each of the seven rows the page is shown again with no message and nothing
     * is opened.
     */
    @TestTemplate
    void aCodeTypedAndErasedInAnySelectionFieldIsNoSelection(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            select(screen, row, row % 2 == 0 ? "S" : "U");
            Keys.eraseEof(screen, "CRDSEL" + row);
            screen.pressEnter();
            firstPage().on(screen);
        }
    }

    /**
     * A character that is no code is refused in the selection field of every row: 'X' and the
     * lower-case 's' and 'u' in each of the seven rows each answer 'INVALID ACTION CODE' with
     * the code shown again in its own row and in no other, the seven cards read again, every
     * selection field open and the information line. An untouched Enter repeats the refusal of
     * that row, and once the code is blanked the next row is refused for itself. With the last
     * code blanked the page is shown with no message.
     */
    @TestTemplate
    void anInvalidCodeIsRefusedInTheSelectionFieldOfEveryRow(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            for (String code : List.of("X", "s", "u")) {
                select(screen, row, code);
                screen.pressEnter();
                firstPage().code(row, code).message(INVALID_ACTION_CODE).on(screen);
            }
            screen.pressEnter();
            firstPage().code(row, "u").message(INVALID_ACTION_CODE).on(screen);
            screen.clearField("CRDSEL" + row);
        }

        screen.pressEnter();
        firstPage().on(screen);
    }

    /**
     * An invalid code in each row of a later page is refused in the same way, and the answer
     * is read from the first record of the file under the page number that was showing: 'X' in
     * each of the seven rows of page 2 answers 'INVALID ACTION CODE' with the first seven cards
     * as page 2 and the code in its row.
     */
    @TestTemplate
    void anInvalidCodeIsRefusedInEveryRowOfALaterPage(ScreenTestContext screen) {
        openTheList(screen);
        screen.pressFunctionKey("F8");
        page("2").rows(cards(8, 14)).on(screen);

        for (int row = 1; row <= 7; row++) {
            select(screen, row, "X");
            screen.pressEnter();
            page("2").rows(cards(1, 7)).code(row, "X").message(INVALID_ACTION_CODE).on(screen);
            screen.clearField("CRDSEL" + row);
        }
    }

    /**
     * S in the selection field of any row opens the card view of the card in that row: for
     * each of the seven rows the view arrives with the row's account and card number, and F3
     * there leads back to the first page.
     */
    @TestTemplate
    void sInTheSelectionFieldOfEachRowOpensTheCardViewOfThatRow(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            select(screen, row, "S");
            screen.pressEnter();
            assertCardView(screen, cardAt(row));
            screen.pressFunctionKey("F3");
            firstPage().on(screen);
        }
    }

    /**
     * U in the selection field of any row opens the card update of the card in that row: for
     * each of the seven rows the update arrives with the row's account and card number, and F3
     * there leads back to the first page.
     */
    @TestTemplate
    void uInTheSelectionFieldOfEachRowOpensTheCardUpdateOfThatRow(ScreenTestContext screen) {
        openTheList(screen);

        for (int row = 1; row <= 7; row++) {
            select(screen, row, "U");
            screen.pressEnter();
            assertCardUpdate(screen, cardAt(row));
            screen.pressFunctionKey("F3");
            firstPage().on(screen);
        }
    }
}
