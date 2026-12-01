package carddemo.screens.cousr01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the form looks like from one answer to the next (COUSR01C SEND-USRADD-SCREEN,
 * POPULATE-HEADER-INFO, INITIALIZE-ALL-FIELDS and map COUSR1A): the header and the literals of
 * the map are on every page, the five fields are open for typing in every state, the password
 * is never displayed, a message belongs to one answer only, and the fields are blanked by an
 * add and by F4 and by nothing else.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cPageScreenTest extends Cousr01cConversation {

    /** The literals of map COUSR1A; '(8 Char)' stands on the map twice. */
    private static final List<String> LITERALS = List.of(
            "Tran:", "Date:", "Prog:", "Time:", "Add User", "First Name:", "Last Name:", "User ID:", "(8 Char)",
            "Password:", "User Type:", "(A=Admin, U=User)", "ENTER=Add User  F3=Back  F4=Clear  F12=Exit");

    private static void assertLiterals(ScreenTestContext screen) {
        for (String literal : LITERALS) {
            assertOnScreen(screen, literal);
        }
    }

    /**
     * Header and protection are the same in every state the form can be in: as it arrives,
     * after each of the five refusals, after 'User ID already exist...', after the add, after
     * F4, after an invalid key and after Clear. Each time CU01, COUSR01C, the two titles, date
     * and time; the first name, the last name, the user id, the password and the user type
     * open for typing; header and message line protected. Nothing becomes protected after the
     * add.
     */
    @TestTemplate
    void headerAndProtectionAreTheSameInEveryState(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
        type(screen, "JOHN", null, null, null, null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);
        type(screen, null, "SMITH", null, null, null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", ""), USER_ID_EMPTY);
        type(screen, null, null, "USER0002", null, null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", ""), PASSWORD_EMPTY);
        type(screen, null, null, null, "SECRET01", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", ""), USER_TYPE_EMPTY);
        type(screen, null, null, null, null, "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", "U"), ALREADY_EXISTS);

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        typeCompleteForm(screen);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        typeCompleteForm(screen);
        screen.pressFunctionKey("F7");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
    }

    /**
     * The literals of the map are on every page of the form: 'Tran:', 'Date:', 'Prog:',
     * 'Time:', the title 'Add User', the five labels, '(8 Char)' beside the user id and beside
     * the password, '(A=Admin, U=User)', and the key legend, which names F12 although the
     * program has no such key. They are there on the form as it arrives, under a refusal, under
     * the success message, after F4 and after an invalid key.
     */
    @TestTemplate
    void theLiteralsOfTheMapAreOnEveryPage(ScreenTestContext screen) {
        openForm(screen);
        assertLiterals(screen);
        long hints = linesOf(screen).stream().filter(line -> line.contains("(8 Char)"))
                .mapToInt(line -> line.split("\\(8 Char\\)", -1).length - 1).sum();
        assertEquals(2, hints, "'(8 Char)' beside the user id and beside the password");

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
        assertLiterals(screen);

        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertLiterals(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertLiterals(screen);

        screen.pressFunctionKey("F12");
        assertForm(screen, BLANK, INVALID_KEY);
        assertLiterals(screen);
    }

    /**
     * The password is never displayed: what is typed into it is on no line of the screen under
     * a refusal that keeps it, under 'User ID already exist...', after an invalid key and after
     * the add, while the names, the user id and the type typed beside it are shown. The field
     * stays open for typing throughout.
     */
    @TestTemplate
    void thePasswordIsNeverDisplayed(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0001", "S3CR3T!!", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", ""), USER_TYPE_EMPTY);
        assertNotOnScreen(screen, "S3CR3T!!");
        holds(screen, "LNAME", "SMITH");
        if (onATerminal(screen)) {
            assertOnScreen(screen, "SMITH");
        }

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
        assertNotOnScreen(screen, "S3CR3T!!");

        screen.pressFunctionKey("F6");
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), INVALID_KEY);
        assertNotOnScreen(screen, "S3CR3T!!");

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertNotOnScreen(screen, "S3CR3T!!");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "S3CR3T!!", "U");
    }

    /**
     * One message per answer, each whole and gone with the next: the refusal is replaced by
     * 'User ID already exist...', that by a refusal, that by the invalid-key message, that by
     * the success message, and F4 shows none. No message is added to another.
     */
    @TestTemplate
    void eachMessageIsReplacedByTheNextAnswer(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        screen.assertMessage(FIRST_NAME_EMPTY);
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        type(screen, "JOHN", "SMITH", "USER0004", "SECRET01", "U");
        screen.pressEnter();
        screen.assertMessage(ALREADY_EXISTS);
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0004", "U"), ALREADY_EXISTS);

        screen.clearField("LNAME");
        screen.pressEnter();
        screen.assertMessage(LAST_NAME_EMPTY);
        assertForm(screen, new Shown("JOHN", "", "USER0004", "U"), LAST_NAME_EMPTY);

        screen.pressFunctionKey("F2");
        screen.assertMessage(INVALID_KEY);
        assertForm(screen, new Shown("JOHN", "", "USER0004", "U"), INVALID_KEY);

        type(screen, null, "SMITH", "NEWUSR01", null, null);
        screen.pressEnter();
        screen.assertMessage(NEWUSR01_ADDED);
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
    }

    /**
     * The eight messages that say something is wrong, each whole on its own answer: the five
     * refusals of an empty field, 'User ID already exist...' and 'Invalid key pressed. Please
     * see below...'; and the one that says an add succeeded. After the success message the next
     * answer is an ordinary refusal again.
     */
    @TestTemplate
    void theMessagesOfTheForm(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        screen.assertMessage("First Name can NOT be empty...");
        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        screen.assertMessage("Last Name can NOT be empty...");
        screen.fillIn("LNAME", "SMITH");
        screen.pressEnter();
        screen.assertMessage("User ID can NOT be empty...");
        screen.fillIn("USERID", "ADMIN002");
        screen.pressEnter();
        screen.assertMessage("Password can NOT be empty...");
        screen.fillIn("PASSWD", "SECRET01");
        screen.pressEnter();
        screen.assertMessage("User Type can NOT be empty...");
        screen.fillIn("USRTYPE", "A");
        screen.pressEnter();
        screen.assertMessage("User ID already exist...");
        screen.pressFunctionKey("F10");
        screen.assertMessage("Invalid key pressed. Please see below...");
        assertForm(screen, new Shown("JOHN", "SMITH", "ADMIN002", "A"), INVALID_KEY);

        screen.fillIn("USERID", "ADMIN006");
        screen.pressEnter();
        screen.assertMessage("User ADMIN006 has been added ...");
        assertForm(screen, BLANK, "User ADMIN006 has been added ...");

        screen.pressEnter();
        screen.assertMessage("First Name can NOT be empty...");
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
    }

    /**
     * After an add nothing typed is left, not even the password: none of the values is on the
     * success page, Enter again asks for the first name, and the names, a new id and the type
     * typed without a password are refused for the password.
     */
    @TestTemplate
    void afterAnAddNothingTypedIsLeftNotEvenThePassword(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertNotOnScreen(screen, "JOHN");
        assertNotOnScreen(screen, "SMITH");
        assertNotOnScreen(screen, "SECRET01");

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        type(screen, "A", "B", "NEWUSR02", null, "U");
        screen.pressEnter();
        assertForm(screen, new Shown("A", "B", "NEWUSR02", "U"), PASSWORD_EMPTY);
        assertNoRecord("NEWUSR02");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * The fields are blanked by an add and by F4 and by nothing else: a refusal, a duplicate
     * and an invalid key each show the four visible values again, and the password is still
     * there for the add that follows.
     */
    @TestTemplate
    void onlyAnAddAndF4BlankTheFields(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0002", "SECRET01", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", ""), USER_TYPE_EMPTY);

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", "U"), ALREADY_EXISTS);

        screen.pressFunctionKey("F8");
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0002", "U"), INVALID_KEY);

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");

        typeCompleteForm(screen);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
    }
}
