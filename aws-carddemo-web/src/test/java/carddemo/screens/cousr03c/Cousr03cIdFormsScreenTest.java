package carddemo.screens.cousr03c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the program makes of a user id (COUSR03C PROCESS-ENTER-KEY 160, DELETE-USER-INFO 189):
 * the eight characters of the field are the key of the read exactly as they were received.
 * Nothing is put in upper case, trimmed or shifted, no character is refused, and a short id is
 * the whole key, padded with spaces, never the beginning of a longer one.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cIdFormsScreenTest extends Cousr03cConversation {

    private static final Person LOWER_CASE = new Person("user0002", "JOHN", "LOWER", "PASSWORD", "U");
    private static final Person TWO_LETTERS = new Person("AB", "ANNA", "BELL", "PASSWORD", "U");
    private static final Person LEADING_SPACE = new Person(" LEADING", "LEA", "DING", "PASSWORD", "U");
    private static final Person DIGITS = new Person("12345678", "NUM", "BER", "PASSWORD", "U");
    private static final Person SPACE_INSIDE = new Person("A B", "ANN", "BEE", "PASSWORD", "U");

    /** The keys of the user file with the ten sample users and these users besides them, in the order of the file. */
    private static List<String> sampleKeysAnd(String... others) {
        List<String> keys = new ArrayList<>(SAMPLE_IDS);
        for (String other : others) {
            keys.add(padded(other, 8));
        }
        keys.sort(null);
        return keys;
    }

    /**
     * The id is used as typed, with no upper-casing: user0002 finds nobody although USER0002 is on
     * file. Enter answers 'User ID NOT found...' with the id shown as typed; F5 answers 'Unable to
     * Update User...' and USER0002 is still on file.
     */
    @TestTemplate
    void aLowerCaseIdIsNotPutInUpperCase(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "user0002");
        assertForm(screen, idOnly("user0002"), NOT_FOUND);

        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("user0002"), UNABLE_TO_UPDATE);
        assertNobodyDeleted();
    }

    /**
     * With a record stored under user0002 beside USER0002, the lower-case id fetches and deletes the
     * lower-case record: JOHN LOWER is shown, 'User user0002 has been deleted ...', and USER0002
     * AJITH KUMAR stays on file.
     */
    @TestTemplate
    void aLowerCaseIdFindsAndDeletesTheRecordStoredInLowerCase(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, LOWER_CASE));
        openForm(screen);

        fetch(screen, "user0002");
        assertForm(screen, new Shown("user0002", "JOHN", "LOWER", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User user0002 has been deleted ...");
        assertNoRecord("user0002");
        assertNobodyDeleted();
    }

    /**
     * A short id is no prefix: USER finds none of USER0001 to USER0005, and neither do U, 1 and
     * USER000. Each is answered with 'User ID NOT found...' and shown as typed. F5 with USER answers
     * 'Unable to Update User...' and deletes none of the users that start with it.
     */
    @TestTemplate
    void aShortIdIsNoPrefixOfALongerOne(ScreenTestContext screen) {
        openForm(screen);

        for (String id : List.of("USER", "U", "1", "USER000")) {
            fetch(screen, id);
            assertForm(screen, idOnly(id), NOT_FOUND);
        }

        screen.fillIn("USRIDIN", "USER");
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER"), UNABLE_TO_UPDATE);
        assertNobodyDeleted();
    }

    /**
     * A short id is the whole key of a record stored under it: AB fetches ANNA BELL, and F5 deletes
     * that record with 'User AB has been deleted ...'.
     */
    @TestTemplate
    void aShortIdFindsAndDeletesTheRecordStoredUnderIt(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, TWO_LETTERS));
        openForm(screen);

        fetch(screen, "AB");
        assertForm(screen, new Shown("AB", "ANNA", "BELL", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User AB has been deleted ...");
        assertNoRecord("AB");
        assertNobodyDeleted();
    }

    /**
     * An id with a leading space is not blank and is not shifted to the left: ' USER00' is answered
     * with 'User ID NOT found...' and shown with its space, not with 'User ID can NOT be empty...'. '
     * LEADING' fetches the record stored under exactly that key, and F5 deletes it; the message names
     * the id up to its first space, which here is nothing: 'User has been deleted ...'.
     */
    @TestTemplate
    void anIdWithALeadingSpaceIsNotBlankAndNotShifted(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, LEADING_SPACE));
        openForm(screen);

        fetch(screen, " USER00");
        if (onATerminal(screen)) {
            assertForm(screen, idOnly(" USER00"), NOT_FOUND);
        } else {
            // the page is read without the blank in front of the id; that the page carries it is
            // asserted by Cousr03cWebTest#anIdWithALeadingSpaceIsLookedUpAndDeletedWithoutShifting
            assertForm(screen, idOnly("USER00"), NOT_FOUND);
        }

        fetch(screen, " LEADING");
        if (onATerminal(screen)) {
            assertForm(screen, new Shown(" LEADING", "LEA", "DING", "U"), PRESS_F5);
        } else {
            assertForm(screen, new Shown("LEADING", "LEA", "DING", "U"), PRESS_F5);
        }

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User  has been deleted ...");
        assertNoRecord(" LEADING");
        assertNobodyDeleted();
    }

    /**
     * Digits are data of the key like letters: 12345678, which fills the field, fetches NUM BER and
     * F5 deletes that record with 'User 12345678 has been deleted ...'.
     */
    @TestTemplate
    void anIdOfEightDigitsIsFetchedAndDeleted(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, DIGITS));
        openForm(screen);

        fetch(screen, "12345678");
        assertForm(screen, new Shown("12345678", "NUM", "BER", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User 12345678 has been deleted ...");
        assertNoRecord("12345678");
        assertNobodyDeleted();
    }

    /**
     * A space inside an id is part of the key: 'A B' fetches ANN BEE and F5 deletes the record stored
     * under 'A B', while the message names the id up to its first space: 'User A has been deleted
     * ...'.
     */
    @TestTemplate
    void anIdWithASpaceInsideIsFetchedAndDeleted(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, SPACE_INSIDE));
        openForm(screen);

        fetch(screen, "A B");
        assertForm(screen, new Shown("A B", "ANN", "BEE", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User A has been deleted ...");
        assertNoRecord("A B");
        assertNobodyDeleted();
    }

    /**
     * The field takes any character and reads no number, date or amount: 600, $600, .50, -1 and
     * 2024-01- are ids like any other, and so are an apostrophe and angle brackets. None is refused
     * for its form; each is looked up, answered with 'User ID NOT found...' and shown as typed.
     */
    @TestTemplate
    void numbersSignsAndPunctuationAreIdsLikeAnyOther(ScreenTestContext screen) {
        openForm(screen);

        for (String id : List.of("600", "$600", ".50", "-1", "2024-01-", "O'NEIL", "<b>", "<script>", "A&B\"C")) {
            fetch(screen, id);
            assertForm(screen, idOnly(id), NOT_FOUND);
        }
        assertNobodyDeleted();
    }

    /**
     * Names and an id made of markup characters are shown as those characters and deleted like any
     * other: the record stored under {@code <b>x</b>} shows its first name {@code <i>&"q"</i>} and
     * its last name O'NEIL, and F5 answers 'User {@code <b>x</b>} has been deleted ...'.
     */
    @TestTemplate
    void markupCharactersInAnIdAndInNamesAreShownAsText(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, new Person("<b>x</b>", "<i>&\"q\"</i>", "O'NEIL", "PASSWORD", "U")));
        openForm(screen);

        fetch(screen, "<b>x</b>");
        assertForm(screen, new Shown("<b>x</b>", "<i>&\"q\"</i>", "O'NEIL", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User <b>x</b> has been deleted ...");
        assertNoRecord("<b>x</b>");
        assertNobodyDeleted();
    }

    /**
     * The id field ends after eight characters: of USER00029 the ninth is not part of the id, and
     * Enter fetches USER0002.
     */
    @TestTemplate
    void aNinthCharacterIsNotPartOfTheId(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "USER00029");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted();
    }

    /**
     * What first name, last name and type hold when a key arrives is not used: with USER0002 AJITH
     * KUMAR shown and USER0003 typed over the id, F5 deletes USER0003 and leaves USER0002 as it was.
     */
    @TestTemplate
    void theNamesOnThePageDoNotDecideWhoIsDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0003_DELETED);
        assertUnchanged("USER0002");
        assertSampleUsersWithout("USER0003");
    }

    /**
     * An id left untouched comes back as the page holds it, and the key pressed works on that: after
     * 'User ID NOT found...' with NOUSER01, Enter again gives the same page; F5 with nothing touched
     * answers 'Unable to Update User...' with NOUSER01 still shown, and again on a second F5.
     */
    @TestTemplate
    void anUntouchedIdComesBackAsThePageHoldsIt(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("NOUSER01"), UNABLE_TO_UPDATE);
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("NOUSER01"), UNABLE_TO_UPDATE);
        assertNobodyDeleted();
    }

    /**
     * The five odd ids on file together: each is found by its exact key and only that record goes
     * with each F5; the ten sample users are untouched throughout.
     */
    @TestTemplate
    void eachOddIdDeletesItsOwnRecordOnly(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, LOWER_CASE, TWO_LETTERS, LEADING_SPACE, DIGITS, SPACE_INSIDE));
        openForm(screen);
        assertEquals(sampleKeysAnd("user0002", "AB", " LEADING", "12345678", "A B"), keysOnFileNow(), "users on file");

        screen.fillIn("USRIDIN", "AB");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User AB has been deleted ...");
        assertEquals(sampleKeysAnd("user0002", " LEADING", "12345678", "A B"), keysOnFileNow(), "users on file");

        screen.fillIn("USRIDIN", "A B");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User A has been deleted ...");
        assertEquals(sampleKeysAnd("user0002", " LEADING", "12345678"), keysOnFileNow(), "users on file");

        screen.fillIn("USRIDIN", "A");
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("A"), UNABLE_TO_UPDATE);
        assertEquals(sampleKeysAnd("user0002", " LEADING", "12345678"), keysOnFileNow(), "users on file");
        for (String id : SAMPLE_IDS) {
            assertUnchanged(id);
        }
    }
}
