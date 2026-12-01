package carddemo.screens.cotrn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Each of the ten selection fields of the transaction list in each form it can take (COTRN00C
 * PROCESS-ENTER-KEY, one WHEN per row, SEL0001 to SEL0010): a space, a mark typed and blanked
 * again, a refused character, a mark an invalid key kept, and a lower-case 's'. Every row is
 * read by its own statements, so every form is tried in every row.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn00cSelectionFieldsScreenTest extends Cotrn00cConversation {

    /** Ten characters that are no valid mark, one for each row. */
    private static final List<String> REFUSED = List.of("X", "1", "D", "U", "?", "/", "x", "A", "Z", "9");

    /** The ten selection fields with one character in the given row and nothing in the others. */
    private static String markIn(int row, String character) {
        return " ".repeat(row - 1) + character + " ".repeat(10 - row);
    }

    /**
     * A space typed into the selection field of any row is no mark: in each of the ten rows in
     * turn, a space and Enter show the plain list from the first record, with no transfer, no
     * message and the field blank.
     */
    @TestTemplate
    void aSpaceTypedInAnyRowIsNoMark(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, " ");
            screen.pressEnter();
            assertFirstSamplePage(screen);
        }
    }

    /**
     * 'S' typed into the selection field of any row and overtyped with a space is no mark: in
     * each of the ten rows in turn Enter shows the plain list and opens no transaction.
     */
    @TestTemplate
    void anSTypedAndOvertypedWithASpaceInAnyRowIsNoMark(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "S");
            mark(screen, row, " ");
            screen.pressEnter();
            assertFirstSamplePage(screen);
        }
    }

    /**
     * 'S' typed into the selection field of any row and erased to the end of the field is no
     * mark: in each of the ten rows in turn Enter shows the plain list and opens no
     * transaction.
     */
    @TestTemplate
    void anSTypedAndErasedInAnyRowIsNoMark(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "S");
            Keys.eraseEof(screen, sel(row));
            screen.pressEnter();
            assertFirstSamplePage(screen);
        }
    }

    /**
     * A character that is no valid mark is refused in every row: in each of the ten rows in
     * turn, a letter, digit or sign beside the transaction gets 'Invalid selection. Valid value
     * is S' on the list read again, with the character still in its row and no other field
     * marked; overtyped with a space, Enter gives the plain list again.
     */
    @TestTemplate
    void aRefusedCharacterInAnyRowIsReportedKeptAndGoneOnceBlanked(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            String character = REFUSED.get(row - 1);
            mark(screen, row, character);
            screen.pressEnter();
            assertList(screen, "00000001", "", INVALID_SELECTION);
            assertSampleRecords(screen, 1, 10);
            assertMarks(screen, markIn(row, character));

            mark(screen, row, " ");
            screen.pressEnter();
            assertFirstSamplePage(screen);
        }
    }

    /**
     * A mark an invalid key kept and the user then blanked selects nothing: in each of the ten
     * rows in turn, 'S' with F5 comes back in its row beside 'Invalid key pressed. Please see
     * below...' and opens no transaction; overtyped with a space, Enter gives the plain list.
     */
    @TestTemplate
    void aMarkKeptByAnInvalidKeyAndBlankedInAnyRowIsNoMark(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "S");
            screen.pressFunctionKey("F5");
            assertList(screen, "00000001", "", INVALID_KEY);
            assertSampleRecords(screen, 1, 10);
            assertMarks(screen, markIn(row, "S"));

            mark(screen, row, " ");
            screen.pressEnter();
            assertFirstSamplePage(screen);
        }
    }

    /**
     * A lower-case 's' selects in every row: in each of the ten rows in turn it opens the
     * transaction view for the id that row shows, and F3 there comes back to the first page
     * with no row marked.
     */
    @TestTemplate
    void aLowerCaseSInAnyRowOpensTheTransactionOfThatRow(ScreenTestContext screen) {
        openList(screen);
        assertFirstSamplePage(screen);

        for (int row = 1; row <= 10; row++) {
            mark(screen, row, "s");
            screen.pressEnter();
            assertViewShows(screen, SAMPLE.get(row - 1));

            screen.pressFunctionKey("F3");
            assertFirstSamplePage(screen);
        }
    }
}
