package carddemo.screens.cousr03c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page on each answer of the form (COUSR03C SEND-USRDEL-SCREEN and what the
 * paragraphs move before it): the header and the protection that never change, the one message
 * of each answer, and what the user id and the three fields that show a user hold. Those three
 * are protected but come back with every key, so an answer that does not store into them shows
 * them again as they were.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cPageScreenTest extends Cousr03cConversation {

    /** The literals of map COUSR3A. */
    private static final List<String> LITERALS = List.of(
            "Tran:", "Date:", "Prog:", "Time:", "Delete User", "Enter User ID:",
            "**********************************************************************",
            "First Name:", "Last Name:", "User Type:", "(A=Admin, U=User)",
            "ENTER=Fetch  F3=Back  F4=Clear  F5=Delete");

    private static void assertLiterals(ScreenTestContext screen) {
        List<String> lines = linesOf(screen);
        for (String literal : LITERALS) {
            assertTrue(lines.stream().anyMatch(line -> line.contains(literal)),
                    "'" + literal + "' is not on the screen: " + lines);
        }
    }

    /**
     * Header and protection are the same in every state the form can be in: as it arrives, with a
     * user fetched, after 'User ID NOT found...', after 'User ID can NOT be empty...', after 'Unable
     * to Update User...', after a delete, after F4, after an invalid key and after Clear. Each time
     * CU03, COUSR03C, the two titles, date and time; the user id open for typing, also after a fetch
     * and after a delete; first name, last name, type, header and message line protected.
     */
    @TestTemplate
    void headerAndProtectionAreTheSameInEveryState(ScreenTestContext screen) {
        openForm(screen);
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        screen.fillIn("USRIDIN", "NOUSER01");
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("NOUSER01"), UNABLE_TO_UPDATE);

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F7");
        assertForm(screen, idOnly("USER0003"), INVALID_KEY);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The literals of the map are on every page of the form: 'Tran:', 'Date:', 'Prog:', 'Time:', the
     * title 'Delete User', 'Enter User ID:', the line of seventy asterisks, the three labels,
     * '(A=Admin, U=User)' and the key legend, which names Enter, F3, F4 and F5 and not F12, although
     * F12 is handled. They are there on the form as it arrives, with a user fetched, under a refusal,
     * under the success message and after an invalid key.
     */
    @TestTemplate
    void theLiteralsOfTheMapAreOnEveryPage(ScreenTestContext screen) {
        openForm(screen);
        assertLiterals(screen);
        assertEquals(List.of("ENTER=Fetch  F3=Back  F4=Clear  F5=Delete"),
                linesOf(screen).stream().filter(line -> line.contains("ENTER=")).toList(), "the key legend");

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertLiterals(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        assertLiterals(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertLiterals(screen);

        screen.pressFunctionKey("F10");
        assertForm(screen, BLANK, INVALID_KEY);
        assertLiterals(screen);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
    }

    /**
     * The seven messages of the form, each whole on its own answer: the refusal of a blank id for
     * Enter and for F5, 'User ID NOT found...', 'Unable to Update User...', 'Invalid key pressed.
     * Please see below...', the message of a fetch and the message of a delete.
     */
    @TestTemplate
    void theMessagesOfTheForm(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        screen.assertMessage("User ID can NOT be empty...");
        screen.pressFunctionKey("F5");
        screen.assertMessage("User ID can NOT be empty...");
        fetch(screen, "NOUSER01");
        screen.assertMessage("User ID NOT found...");
        screen.pressFunctionKey("F5");
        screen.assertMessage("Unable to Update User...");
        screen.pressFunctionKey("F1");
        screen.assertMessage("Invalid key pressed. Please see below...");
        assertForm(screen, idOnly("NOUSER01"), INVALID_KEY);

        fetch(screen, "USER0004");
        screen.assertMessage("Press PF5 key to delete this user ...");
        assertForm(screen, new Shown("USER0004", "AVERARDO", "MAZZI", "U"), PRESS_F5);
        screen.pressFunctionKey("F5");
        screen.assertMessage("User USER0004 has been deleted ...");
        assertForm(screen, BLANK, "User USER0004 has been deleted ...");
        assertSampleUsersWithout("USER0004");
    }

    /**
     * A message lasts for one answer and is replaced whole by the next: the fetch message by the
     * success message, that by the refusal of a blank id, F4 shows none, and a fetch shows its
     * message again. Nothing of a longer message stays behind a shorter one.
     */
    @TestTemplate
    void eachMessageIsReplacedByTheNextAnswer(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNotOnScreen(screen, "has been deleted");

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);

        screen.pressFunctionKey("F8");
        assertForm(screen, LAURITZ_ALME, INVALID_KEY);
        assertNotOnScreen(screen, "Press PF5");

        screen.pressEnter();
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The names of a user fetched earlier stay on the page under answers that concern another id or
     * none: USER0003 typed over the fetched USER0002 and an invalid key shows USER0003 beside AJITH
     * KUMAR U, and a further invalid key shows the same again; NOUSER01 and F5 shows 'Unable to
     * Update User...' with NOUSER01 beside AJITH KUMAR U; the id blanked out and Enter, or F5, shows
     * 'User ID can NOT be empty...' above AJITH KUMAR U.
     */
    @TestTemplate
    void theNamesOfAUserFetchedEarlierStayUnderAnswersAboutAnotherIdOrNone(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F1");
        assertForm(screen, new Shown("USER0003", "AJITH", "KUMAR", "U"), INVALID_KEY);
        screen.pressFunctionKey("F6");
        assertForm(screen, new Shown("USER0003", "AJITH", "KUMAR", "U"), INVALID_KEY);

        screen.fillIn("USRIDIN", "NOUSER01");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "AJITH", "KUMAR", "U"), UNABLE_TO_UPDATE);

        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);
        screen.pressFunctionKey("F11");
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), INVALID_KEY);
        assertNobodyDeleted();
    }

    /**
     * The names go only with a fetch, F4, a delete, Clear or a PA key: a fetch of another user
     * replaces them, a fetch that finds nobody blanks them, F4 blanks them, a delete blanks them, and
     * Clear shows a form that holds nothing.
     */
    @TestTemplate
    void theNamesGoWithAFetchF4ADeleteAndClear(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNotOnScreen(screen, "AJITH");

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNotOnScreen(screen, "LAURITZ");

        fetch(screen, "USER0002");
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNotOnScreen(screen, "AJITH");

        fetch(screen, "USER0002");
        Keys.pa1(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertNotOnScreen(screen, "AJITH");

        fetch(screen, "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        assertNotOnScreen(screen, "AJITH");
        assertNotOnScreen(screen, "KUMAR");
        assertSampleUsersWithout("USER0002");
    }

    /**
     * After a delete the id and the names of the deleted user are gone from the page and only the
     * message names the id; the id field is open for the next one: USER0003 typed and F5 at once
     * shows 'User USER0003 has been deleted ...' over four blank fields again.
     */
    @TestTemplate
    void afterADeleteOnlyTheMessageNamesTheUserAndTheNextIdCanBeTyped(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        holds(screen, "USRIDIN", "");

        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0003_DELETED);
        assertNotOnScreen(screen, "USER0002");
        assertSampleUsersWithout("USER0002", "USER0003");
    }

    /**
     * The message of a delete names the id of the record up to its first space, after the message
     * area was cleared: AB gives 'User AB has been deleted ...', 'A B' gives 'User A has been deleted
     * ...' although the record deleted is 'A B', and ' LEADING' gives 'User has been deleted ...'
     * with two spaces and no id.
     */
    @TestTemplate
    void theMessageOfADeleteNamesTheIdUpToItsFirstSpace(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data,
                new Person("AB", "ANNA", "BELL", "PASSWORD", "U"),
                new Person("A B", "ANN", "BEE", "PASSWORD", "U"),
                new Person(" LEADING", "LEA", "DING", "PASSWORD", "U")));
        openForm(screen);

        fetch(screen, "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User USER0002 has been deleted ...");

        fetch(screen, "AB");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User AB has been deleted ...");

        fetch(screen, "A B");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User A has been deleted ...");
        assertNoRecord("A B");

        fetch(screen, " LEADING");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User  has been deleted ...");
        assertNoRecord(" LEADING");
        assertSampleUsersWithout("USER0002");
    }
}
