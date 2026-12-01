package carddemo.screens.cousr01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The write of the form (COUSR01C WRITE-USER-SEC-FILE): the record built from the five fields
 * is written to the user file under the user id; a new id is added and the form blanked, an id
 * already on file is refused by the file with the record left as it was, and a file that
 * cannot be written is answered with 'Unable to Add User...'. The file is asked anew at every
 * Enter and nothing is read before the write.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cAddScreenTest extends Cousr01cConversation {

    /**
     * A regular user is added: JOHN SMITH, NEWUSR01, password SECRET01, type U. The form
     * answers 'User NEWUSR01 has been added ...' with its five fields blank and open for the
     * next user; the file holds eleven users, the new record carrying the id, the two names,
     * the password in clear and the type, each padded with spaces, in eighty bytes; the ten
     * users that were there are unchanged.
     */
    @TestTemplate
    void aRegularUserIsAdded(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, BLANK, "User NEWUSR01 has been added ...");
        screen.assertMessage("User NEWUSR01 has been added ...");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
        assertEquals(11, usersOnFileNow().size(), "users on file");
    }

    /**
     * An administrator is added with values that fill their fields: twenty characters in each
     * name, eight in the id and in the password, type A. Each value is stored whole. A second
     * user can be added from the same form at once: ADMIN007 makes twelve.
     */
    @TestTemplate
    void anAdministratorIsAddedWithValuesThatFillTheirFieldsAndThenAnother(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "ADMIN006", "Pa$$w0rd", "A");

        screen.pressEnter();
        assertForm(screen, BLANK, "User ADMIN006 has been added ...");
        assertRecord("ADMIN006", "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "Pa$$w0rd", "A");
        assertUsersOnFile("ADMIN006");

        type(screen, "JANE", "DOE", "ADMIN007", "OTHERPW1", "A");
        screen.pressEnter();
        assertForm(screen, BLANK, "User ADMIN007 has been added ...");
        assertRecord("ADMIN007", "JANE", "DOE", "OTHERPW1", "A");
        assertRecord("ADMIN006", "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "Pa$$w0rd", "A");
        assertUsersOnFile("ADMIN006", "ADMIN007");
        assertEquals(12, usersOnFileNow().size(), "users on file");
    }

    /**
     * A user id that is on file is refused by the write: 'User ID already exist...', the five
     * values shown again as typed, and USER0001 still LAWRENCE THOMAS with his password and
     * type, every byte as before. With the user id changed to a new one and nothing else
     * touched the user is added with the names, the password and the type typed before.
     */
    @TestTemplate
    void aUserIdOnFileIsRefusedAndTheRecordStays(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0001", "SECRET01", "A");

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "A"), ALREADY_EXISTS);
        screen.assertMessage(ALREADY_EXISTS);
        assertRecord("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U");
        assertNobodyAdded();

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "A");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * Enter with nothing touched after 'User ID already exist...' is refused again, each time
     * by the file: the same message, the same values, the record on file unchanged.
     */
    @TestTemplate
    void aDuplicateSentAgainIsRefusedAgain(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "ADMIN003", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "ADMIN003", "U"), ALREADY_EXISTS);

        screen.pressEnter();

        assertForm(screen, new Shown("JOHN", "SMITH", "ADMIN003", "U"), ALREADY_EXISTS);
        assertRecord("ADMIN003", "RAYMOND", "WHITMORE", "PASSWORD", "A");
        assertNobodyAdded();
    }

    /**
     * A user file that cannot be written: 'Unable to Add User...' with no response number, the
     * five values shown again as typed, nothing written. The password is kept: once the file is
     * back, Enter with nothing touched adds the user with it.
     */
    @TestTemplate
    void aUserFileThatCannotBeWrittenIsAnsweredWithUnableToAdd(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        removeUserFile();

        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, UNABLE_TO_ADD);
        screen.assertMessage(UNABLE_TO_ADD);

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * Any other key than Enter does not try the file: with the user file gone, F5 gets the
     * invalid-key message and F4 the blank form, neither 'Unable to Add User...'.
     */
    @TestTemplate
    void onlyEnterTriesTheUserFile(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        removeUserFile();

        screen.pressFunctionKey("F5");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
    }

    /**
     * The first user of an empty file is added like any other: with every record of the user
     * file gone while the form is shown, the complete form is answered with the success message
     * and the file holds exactly that one user.
     */
    @TestTemplate
    void theFirstUserOfAnEmptyFileIsAdded(ScreenTestContext screen) {
        openForm(screen);
        reseed(data -> { });
        typeCompleteForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertEquals(List.of("NEWUSR01"), usersOnFileNow(), "users on file");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * What counts as the same user is the id alone: USER0001 with other names, another
     * password and another type is refused, and the user on file keeps his own.
     */
    @TestTemplate
    void theSameIdWithOtherNamesPasswordAndTypeIsStillADuplicate(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "Someone", "Else", "USER0001", "x", "A");

        screen.pressEnter();

        assertForm(screen, new Shown("Someone", "Else", "USER0001", "A"), ALREADY_EXISTS);
        assertRecord("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U");
        assertNobodyAdded();
    }

    /**
     * An id that differs from one on file by a single position is another user: USER000, seven
     * characters, is added beside USER0001, its key ending in a space.
     */
    @TestTemplate
    void anIdOneCharacterShorterThanOneOnFileIsAdded(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER000", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, BLANK, "User USER000 has been added ...");
        assertRecord("USER000", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("USER000");
    }

    /**
     * Users are added before the first and behind the last record of the file as well:
     * AAAAAAAA and ZZZZZZZZ are both added and every other record is unchanged.
     */
    @TestTemplate
    void usersAreAddedBeforeTheFirstAndBehindTheLastRecord(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "ZZZZZZZZ", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User ZZZZZZZZ has been added ...");

        type(screen, "JANE", "DOE", "AAAAAAAA", "OTHERPW1", "A");
        screen.pressEnter();
        assertForm(screen, BLANK, "User AAAAAAAA has been added ...");

        assertRecord("ZZZZZZZZ", "JOHN", "SMITH", "SECRET01", "U");
        assertRecord("AAAAAAAA", "JANE", "DOE", "OTHERPW1", "A");
        assertUsersOnFile("AAAAAAAA", "ZZZZZZZZ");
        assertEquals("AAAAAAAA", usersOnFileNow().get(0), "first user on file");
        assertEquals("ZZZZZZZZ", usersOnFileNow().get(11), "last user on file");
    }

    /**
     * The same user added twice: the second write is refused with 'User ID already exist...',
     * the second set of values is shown again, and the record keeps what the first add wrote.
     */
    @TestTemplate
    void theSameUserAddedTwiceIsRefusedTheSecondTime(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        type(screen, "JANE", "DOE", "NEWUSR01", "OTHERPW1", "A");
        screen.pressEnter();

        assertForm(screen, new Shown("JANE", "DOE", "NEWUSR01", "A"), ALREADY_EXISTS);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * The file is asked at each Enter as it is at that moment: USER0005 is refused as a
     * duplicate; once that user has been deleted from the file, Enter with nothing touched
     * adds USER0005 with the values on the page.
     */
    @TestTemplate
    void aUserThatVanishedFromTheFileCanBeAdded(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0005", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0005", "U"), ALREADY_EXISTS);
        assertRecord("USER0005", "LEE", "TING", "PASSWORD", "U");

        deleteUser("USER0005");
        screen.pressEnter();

        assertForm(screen, BLANK, "User USER0005 has been added ...");
        assertRecord("USER0005", "JOHN", "SMITH", "SECRET01", "U");
        assertEquals(10, usersOnFileNow().size(), "users on file");
    }

    /**
     * A user that appeared in the file while the form was being typed is a duplicate: NEWUSR01
     * added from outside as PETER PAN is not overwritten by the complete form; 'User ID already
     * exist...' and that record unchanged.
     */
    @TestTemplate
    void aUserThatAppearedInTheFileIsNotOverwritten(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        addUser(new Person("NEWUSR01", "PETER", "PAN", "PASSWORD", "U"));

        screen.pressEnter();

        assertForm(screen, JOHN_SMITH, ALREADY_EXISTS);
        assertRecord("NEWUSR01", "PETER", "PAN", "PASSWORD", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * The record written holds the five fields as typed and nothing else changes: Mary Ann
     * O'Neil-Smith Jr., NEWUSR09, password Pa$$w0rd, type U are stored character for character,
     * the password in clear; no other user and no record of any other file is touched.
     */
    @TestTemplate
    void theRecordWrittenHoldsTheFiveFieldsAsTyped(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "Mary Ann", "O'Neil-Smith Jr.", "NEWUSR09", "Pa$$w0rd", "U");

        screen.pressEnter();

        assertForm(screen, BLANK, "User NEWUSR09 has been added ...");
        assertRecord("NEWUSR09", "Mary Ann", "O'Neil-Smith Jr.", "Pa$$w0rd", "U");
        assertUsersOnFile("NEWUSR09");
    }

    /**
     * The answers that write nothing: an invalid key and Clear with the complete form on the
     * page, F4, each of the five refusals, a duplicate and F3 leave the user file as it was,
     * the same ten records byte for byte. In every one of these answers the five fields stay
     * open for typing and the header is the form's.
     */
    @TestTemplate
    void theAnswersThatWriteNothingLeaveTheFileAsItWas(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);
        assertNobodyAdded();

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();

        typeCompleteForm(screen);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);
        screen.fillIn("LNAME", "SMITH");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", ""), USER_ID_EMPTY);
        screen.fillIn("USERID", "USER0003");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0003", ""), PASSWORD_EMPTY);
        screen.fillIn("PASSWD", "SECRET01");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0003", ""), USER_TYPE_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0003", "U"), ALREADY_EXISTS);
        assertNobodyAdded();

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNobodyAdded();
    }
}
