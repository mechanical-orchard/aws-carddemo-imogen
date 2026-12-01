package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page of the list (map COUSR0A as COUSR00C sends it): which fields can be
 * typed into, the header, the message line, the page number, what a row shows of a user, what
 * the search id and the selection fields show after each kind of answer, and that the program
 * writes nothing.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cPageScreenTest extends Cousr00cConversation {

    private static final List<String> ALL_FIELDS = allFields();

    private static List<String> allFields() {
        List<String> fields = new ArrayList<>(List.of(
                "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENUM", "USRIDIN", "ERRMSG"));
        for (int row = 1; row <= 10; row++) {
            String nn = String.format("%02d", row);
            fields.addAll(List.of(sel(row), "USRID" + nn, "FNAME" + nn, "LNAME" + nn, "UTYPE" + nn));
        }
        return fields;
    }

    /**
     * Protection never changes: the search id and the ten selection fields can be typed into,
     * the selection fields of rows that show no user included, and the other 48 fields cannot,
     * on a full page, on a short page, after a refused selection, after an invalid key, after
     * the already-at messages and after Clear has emptied the page.
     */
    @TestTemplate
    void theSameElevenFieldsCanBeTypedIntoInEveryState(ScreenTestContext screen) {
        reseed(usersOnFile(13));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        mark(screen, 5, "Q");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(5, "Q"), INVALID_SELECTION);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 12)).selected(5, "Q"), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 12)).selected(5, "Q"), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F9");
        assertList(screen, page("00000002", users(10, 12)).selected(5, "Q"), INVALID_KEY);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_TOP);
    }

    /**
     * A selection field beside an empty row takes what is typed and gives it back: on a list
     * of three users a character typed into each of the seven fields below the last user comes
     * back in its field after Enter.
     */
    @TestTemplate
    void theSelectionFieldsOfEmptyRowsTakeWhatIsTyped(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        Shown expected = page("00000001", listOf(3));
        for (int row = 4; row <= 10; row++) {
            String character = String.valueOf((char) ('A' + row));
            mark(screen, row, character);
            expected = expected.selected(row, character);
        }

        screen.pressEnter();

        assertList(screen, expected, REACHED_BOTTOM);
    }

    /**
     * The message line belongs to one answer: empty on arrival, 'You are already at the top of
     * the page...' after F7, empty on page 2, 'You have reached the top of the page...' back
     * on page 1, 'Invalid key pressed. Please see below...' after F5, empty after Enter. None
     * is carried over to the next answer.
     */
    @TestTemplate
    void aMessageBelongsToOneAnswerAndIsReplacedByTheNext(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", FIRST_PAGE), INVALID_KEY);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * After a refused selection the page is the list as usual: the message on the message
     * line, the refused character in its field, the search id empty and still the field to
     * type into, and the same protection of every field.
     */
    @TestTemplate
    void aRefusedSelectionLeavesTheSearchIdReadyForTyping(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 7, "Z");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(7, "Z"), INVALID_SELECTION);

        mark(screen, 7, " ");
        search(screen, "USER0018");

        assertList(screen, page("00000001", users(18, 22)), REACHED_BOTTOM);
    }

    /**
     * The header is built anew on every send: CU00, COUSR00C, the two titles, date and time on
     * arrival and the same after a page forward, a page back, each message and Clear. The
     * map's own 'mm/dd/yy' and 'hh:mm:ss' are never seen.
     */
    @TestTemplate
    void theHeaderIsTheSameOnEverySend(ScreenTestContext screen) {
        reseed(usersOnFile(11));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
        shows(screen, "CURDATE", "01/15/24");
        shows(screen, "CURTIME", "08:30:00");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
    }

    /**
     * The fixed texts of the map are on every page of the list: the four header captions, the
     * title 'List Users', 'Page:', 'Search User ID:', the five column heads, the instruction
     * line with U and D in single quotes, and the key line naming Enter, F3, F7 and F8; on
     * arrival, on a page that shows no row after Clear, and on the page a key leads to.
     */
    @TestTemplate
    void theFixedTextsOfTheMapAreOnEveryPage(ScreenTestContext screen) {
        reseed(usersOnFile(11));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        assertFixedTexts(screen);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
        assertFixedTexts(screen);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(10, 10)), REACHED_BOTTOM);
        assertFixedTexts(screen);
    }

    private static void assertFixedTexts(ScreenTestContext screen) {
        String text = String.join(" ", screen.getEngine().readScreenLines()).replace('\0', ' ').replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "List Users", "Page:", "Search User ID:",
                "Sel", "User ID", "First Name", "Last Name", "Type",
                "Type 'U' to Update or 'D' to Delete a User from the list",
                "ENTER=Continue F3=Back F7=Backward F8=Forward")) {
            assertTrue(text.contains(literal), "the screen lacks the map's text '" + literal + "': " + text);
        }
    }

    /**
     * The page number is eight digits with leading zeros and is written only by a listing:
     * 00000001, 00000002 and 00000003 going forward, still 00000003 with 'You are already at
     * the bottom of the page...', 00000002 going back, and nothing at all after Clear, which
     * brings no page number back.
     */
    @TestTemplate
    void thePageNumberIsEightDigitsAndIsWrittenOnlyByAListing(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        shows(screen, "PAGENUM", "00000001");

        screen.pressFunctionKey("F8");
        shows(screen, "PAGENUM", "00000002");
        screen.pressFunctionKey("F8");
        shows(screen, "PAGENUM", "00000003");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), ALREADY_AT_BOTTOM);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
        screen.pressFunctionKey("F5");
        assertList(screen, emptyPage(""), INVALID_KEY);
    }

    /**
     * A row shows the id, the first name, the last name and the type exactly as stored: twenty
     * characters of each name in the case they were stored in, a name with a space and one
     * with an apostrophe and a hyphen, and a type that is neither A nor U, a lower-case a, an
     * X and a space, shown as it is and not translated. Rows are in ascending key order.
     */
    @TestTemplate
    void aRowShowsIdNamesAndTypeExactlyAsStored(ScreenTestContext screen) {
        reseed(people(List.of("ADMIN001", "LOWTYPE1", "MAXLEN01", "SPACE001")));

        openList(screen);

        assertList(screen, page("00000001", List.of("ADMIN001", "LOWTYPE1", "MAXLEN01", "SPACE001")), REACHED_BOTTOM);
        shows(screen, "FNAME02", "Lowell");
        shows(screen, "LNAME02", "Small");
        shows(screen, "UTYPE02", "a");
        shows(screen, "USRID03", "MAXLEN01");
        shows(screen, "FNAME03", "ABCDEFGHIJKLMNOPQRST");
        shows(screen, "LNAME03", "abcdefghijklmnopqrst");
        shows(screen, "UTYPE03", "X");
        shows(screen, "FNAME04", "Mary Ann");
        shows(screen, "LNAME04", "O'Neil-Smith");
        shows(screen, "UTYPE04", "");
    }

    /**
     * The password read with each record is shown nowhere: with every user given a password of
     * its own, no field of the page holds any of them, on arrival, after a page forward, after a
     * page back and after a search.
     */
    @TestTemplate
    void noFieldOfThePageShowsAPassword(ScreenTestContext screen) {
        reseed(data -> {
            data.add(ScreenData.File.USRSEC, user("ADMIN001", "MARGARET", "GOLD", "PASSWORD", "A"));
            for (int n = 1; n <= 11; n++) {
                String id = String.format("USER%04d", n);
                data.add(ScreenData.File.USRSEC, user(id, "Hidden" + n, "Secret" + n, String.format("S3CR3T%02d", n), "U"));
            }
            otherFiles(data);
        });
        openList(screen);
        assertNoPasswordShown(screen);
        shows(screen, "USRID02", "USER0001");
        shows(screen, "FNAME02", "Hidden1");
        shows(screen, "LNAME02", "Secret1");

        screen.pressFunctionKey("F8");
        assertNoPasswordShown(screen);
        shows(screen, "USRID02", "USER0011");
        shows(screen, "FNAME02", "Hidden11");
        shows(screen, "LNAME02", "Secret11");

        screen.pressFunctionKey("F7");
        assertNoPasswordShown(screen);
        shows(screen, "USRID10", "USER0009");
        shows(screen, "FNAME10", "Hidden9");
        shows(screen, "LNAME10", "Secret9");
        shows(screen, "UTYPE10", "U");

        search(screen, "USER0003");
        assertNoPasswordShown(screen);
        shows(screen, "USRID01", "USER0003");
        shows(screen, "FNAME01", "Hidden3");
        shows(screen, "LNAME01", "Secret3");
    }

    private static void assertNoPasswordShown(ScreenTestContext screen) {
        screen.assertScreenId("COUSR00C");
        for (String field : ALL_FIELDS) {
            String shown = screen.readField(field);
            assertFalse(shown.contains("S3CR3T") || shown.contains("PASSWORD"), field + " shows a password: " + shown);
        }
    }

    /**
     * What the search id shows after each kind of answer: kept by a page back, blanked by a
     * page forward. Typed on page 2, USER0003 is still shown on the page F7 leads to and gone
     * from the page F8 leads to.
     */
    @TestTemplate
    void theSearchIdIsKeptByAPageBackAndBlankedByAPageForward(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE).search("USER0003"), REACHED_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * The selection fields are never written by the program: an X typed in row 10 of page 1
     * is in row 10 of page 2, and of page 3 beside an empty row, where Enter takes it for no
     * selection and lists page 1 with the X beside USER0009 and no message; Enter again
     * refuses it for USER0009.
     */
    @TestTemplate
    void aSelectionCharacterStaysInItsRowWhateverTheRowShows(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 10, "X");

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE).selected(10, "X"), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)).selected(10, "X"), REACHED_BOTTOM);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(10, "X"), NO_MESSAGE);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(10, "X"), INVALID_SELECTION);
    }

    /**
     * The two answers that read nothing send the page as it stood: with a search id and a D
     * typed, F8 on a file of one page shows the ten rows, the page number, both typed values
     * and 'You are already at the bottom of the page...'; nothing typed is lost.
     */
    @TestTemplate
    void theAlreadyAtTheBottomAnswerKeepsEverythingTyped(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0002");
        mark(screen, 4, "D");

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000001", SAMPLE_USERS).search("USER0002").selected(4, "D"), ALREADY_AT_BOTTOM);
    }

    /**
     * The list writes nothing: after an arrival, a search, a page forward and back, a refused
     * selection, an invalid key, Clear and F3, every record of the six files is byte for byte
     * what it was.
     */
    @TestTemplate
    void aConversationOnTheListChangesNoRecord(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        openList(screen);
        search(screen, "USER0003");
        assertList(screen, page("00000001", users(3, 12)), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(13, 22)), REACHED_BOTTOM);
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", users(3, 12)), NO_MESSAGE);
        mark(screen, 2, "X");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(2, "X"), INVALID_SELECTION);
        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", FIRST_PAGE).selected(2, "X"), INVALID_KEY);
        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * Selecting changes no record either: U and F12 back, then D and F12 back, leave every
     * record of the six files as it was; the delete is the delete screen's F5, not the
     * selection.
     */
    @TestTemplate
    void selectingForUpdateAndForDeleteChangesNoRecord(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        openList(screen);
        mark(screen, 3, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN003");
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        takeOptionOne(screen);
        mark(screen, 9, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0004");
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * The list neither signs anybody on nor off: after a page forward, F3 to the menu, the
     * list again, a selection and F12 back, the administrator is on the menu for
     * administrators and option 1 still lists.
     */
    @TestTemplate
    void theAdministratorStaysSignedOnThroughEveryTransfer(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        takeOptionOne(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        mark(screen, 4, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "USER0003");
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * A name stored with a blank in front is shown in its row with the id and the type of that
     * user, on arrival, on the page an invalid key keeps and on the page Enter reads anew:
     * BLANKS01 with the first name ' Ann' and the last name ' Lead Space', and BLANKS02 with two
     * blanks in front of 'Zoe' and a last name of twenty characters that begins with one. The
     * names are read here without the blanks around them.
     */
    @TestTemplate
    void aNameStoredWithABlankInFrontIsShownInItsRow(ScreenTestContext screen) {
        reseed(data -> {
            data.add(ScreenData.File.USRSEC, user("ADMIN001"));
            data.add(ScreenData.File.USRSEC, user("BLANKS01", " Ann", " Lead Space", "U"));
            data.add(ScreenData.File.USRSEC, user("BLANKS02", "  Zoe", " bcdefghijklmnopqrst", "A"));
            otherFiles(data);
        });
        Person one = new Person("BLANKS01", "Ann", "Lead Space", "U");
        Person two = new Person("BLANKS02", "Zoe", "bcdefghijklmnopqrst", "A");
        Shown rows = page("00000001", List.of("ADMIN001", "BLANKS01", "BLANKS02"));

        openList(screen);
        assertListWith(screen, rows, REACHED_BOTTOM, one, two);

        screen.pressFunctionKey("F5");
        assertListWith(screen, rows, INVALID_KEY, one, two);

        screen.pressEnter();
        assertListWith(screen, rows, REACHED_BOTTOM, one, two);
    }
}
