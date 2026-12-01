package carddemo.screens.cousr03c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the user file answers and what the program makes of it (COUSR03C READ-USER-SEC-FILE and
 * DELETE-USER-SEC-FILE): a record that is read, an id that is not on file, a file that cannot
 * be read, and a file that changed between two keys. Enter shows the record as it is on file
 * at that moment; F5 reads the record again and deletes what it finds, and after a read that
 * failed it still tries the delete, which then fails with 'Unable to Update User...'.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cFileScreenTest extends Cousr03cConversation {

    private static final Person TEST_USER =
            new Person("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "S3CR3T!!", "x");
    private static final String BEHIND_THE_TYPE = "ABCDEFGHIJKLMNOPQRSTUVW";

    /** A user whose first name and last name each fill the twenty characters of the record and of the map. */
    private static final Person FULL_NAMES =
            new Person("TESTUSR2", "Bartholomew-Maximus1", "Featherstonehaugh-Xy", "PASSWORD", "U");

    // ------------------------------------------------------------------ the read, normal

    /**
     * A fetch shows first name, last name and type as stored, each at its full length, and nothing
     * else of the record: for TESTUSR1 the twenty letters of the first name, the last name 'Lead
     * Space' and the type x. The password S3CR3T!! and the 23 bytes behind the type are read with the
     * record and shown nowhere. The read changes nothing: the record is on file byte for byte as
     * before.
     */
    @TestTemplate
    void aFetchShowsNamesAndTypeAsStoredAndNothingElseOfTheRecord(ScreenTestContext screen) {
        reseed(data -> {
            sampleUsersAnd(data);
            data.add(ScreenData.File.USRSEC, user(TEST_USER, BEHIND_THE_TYPE));
        });
        openForm(screen);

        fetch(screen, "TESTUSR1");

        assertForm(screen, new Shown("TESTUSR1", "abcdefghijklmnopqrst", "Lead Space", "x"), PRESS_F5);
        assertNotOnScreen(screen, "S3CR3T!!");
        assertNotOnScreen(screen, BEHIND_THE_TYPE);
        assertRecordIs(user(TEST_USER, BEHIND_THE_TYPE));
        assertEquals(11, keysOnFileNow().size(), "users on file");

        screen.pressFunctionKey("F2");
        assertForm(screen, new Shown("TESTUSR1", "abcdefghijklmnopqrst", "Lead Space", "x"), INVALID_KEY);
        assertNotOnScreen(screen, "S3CR3T!!");
        assertNotOnScreen(screen, BEHIND_THE_TYPE);
    }

    /**
     * A last name that fills its twenty characters is shown whole, as a first name of that length
     * is: for TESTUSR2 'Bartholomew-Maximus1' and 'Featherstonehaugh-Xy', neither cut nor run into
     * the field behind it, on the answer of the fetch and again under an invalid key. The read
     * changes nothing; F5 then deletes that record and no other.
     */
    @TestTemplate
    void aLastNameOfTwentyCharactersIsShownWhole(ScreenTestContext screen) {
        reseed(data -> sampleUsersAnd(data, FULL_NAMES));
        Shown whole = new Shown("TESTUSR2", "Bartholomew-Maximus1", "Featherstonehaugh-Xy", "U");
        openForm(screen);

        fetch(screen, "TESTUSR2");

        assertForm(screen, whole, PRESS_F5);
        screen.pressFunctionKey("F2");
        assertForm(screen, whole, INVALID_KEY);
        assertRecordIs(user(FULL_NAMES));
        assertEquals(11, keysOnFileNow().size(), "users on file");

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User TESTUSR2 has been deleted ...");
        assertNoRecord("TESTUSR2");
        assertNobodyDeleted();
    }

    /**
     * F5 reads the record it deletes, but the answer of that read is never what an F5 ends on:
     * USER0002 typed on the empty form and F5 shows 'User USER0002 has been deleted ...' over four
     * blank fields, with neither 'Press PF5 key to delete this user ...' nor the names of the user
     * anywhere on the screen.
     */
    @TestTemplate
    void f5NeverEndsOnTheFetchMessageOrTheNames(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0002_DELETED);
        assertNotOnScreen(screen, "Press PF5");
        assertNotOnScreen(screen, "AJITH");
        assertNotOnScreen(screen, "KUMAR");
        assertSampleUsersWithout("USER0002");
    }

    // ------------------------------------------------------------------ the read, any other response

    /**
     * A user file that cannot be read: Enter is answered with 'Unable to lookup User...', the id kept
     * as typed, the three display fields blank, and no response number in the message. Once the file
     * is back, Enter with nothing touched fetches the user.
     */
    @TestTemplate
    void aUserFileThatCannotBeReadIsAnsweredWithUnableToLookup(ScreenTestContext screen) {
        openForm(screen);
        removeUserFile();

        fetch(screen, "USER0002");
        assertForm(screen, idOnly("USER0002"), "Unable to lookup User...");

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted();
    }

    /**
     * A failed read blanks the names of a user fetched before: with USER0002 AJITH KUMAR shown and
     * the file gone, Enter answers 'Unable to lookup User...' with the id kept and the three display
     * fields blank. F4 and an invalid key do not read the file and are answered as always.
     */
    @TestTemplate
    void aFailedReadBlanksTheNamesOfTheUserFetchedBefore(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        removeUserFile();

        screen.pressEnter();
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_LOOKUP);

        screen.pressFunctionKey("F6");
        assertForm(screen, idOnly("USER0002"), INVALID_KEY);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * An arrival from the list when the user file can no longer be read: the form with the selected
     * id, 'Unable to lookup User...' and blank display fields.
     */
    @TestTemplate
    void anArrivalFromTheListWithAFileThatCannotBeReadShowsTheSelectedIdAndUnableToLookup(ScreenTestContext screen) {
        openList(screen);
        removeUserFile();

        select(screen, 7, "D");
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_LOOKUP);

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ the read, not found

    /**
     * An id that is not on file: Enter answers 'User ID NOT found...', the id kept as typed, first
     * name, last name and type blank; nothing changes in the file and no record NOUSER01 appears.
     */
    @TestTemplate
    void anIdNotOnFileIsAnsweredWithNotFound(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "NOUSER01");

        assertForm(screen, new Shown("NOUSER01", "", "", ""), "User ID NOT found...");
        assertNoRecord("NOUSER01");
        assertNobodyDeleted();
    }

    /**
     * An id not on file typed over a fetched user: 'User ID NOT found...' with the names and the type
     * of USER0002 gone.
     */
    @TestTemplate
    void anIdNotOnFileTypedOverAFetchedUserBlanksTheNames(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        fetch(screen, "NOUSER01");

        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNotOnScreen(screen, "AJITH");
        assertNobodyDeleted();
    }

    /**
     * An empty user file: every read finds nothing. Enter with USER0002 answers 'User ID NOT
     * found...'; F5 answers 'Unable to Update User...'; the file stays empty.
     */
    @TestTemplate
    void anEmptyUserFileAnswersNotFoundAndThenUnableToUpdate(ScreenTestContext screen) {
        openForm(screen);
        reseed(Cousr03cConversation::otherFiles);

        fetch(screen, "USER0002");
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);

        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_UPDATE);
        assertEquals(List.of(), keysOnFileNow(), "users on file");
    }

    /**
     * F5 for an id that is not on file ends on 'Unable to Update User...', not on 'User ID NOT
     * found...': after the read has found nothing the program still issues the delete, with no record
     * read for it. The id is kept, the display fields stay empty, and the file holds its ten users.
     * Enter pressed next answers 'User ID NOT found...'.
     */
    @TestTemplate
    void f5ForAnIdNotOnFileEndsOnUnableToUpdate(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "NOUSER01");

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "", "", ""), "Unable to Update User...");
        assertNotOnScreen(screen, "NOT found");
        assertNobodyDeleted();

        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNobodyDeleted();
    }

    /**
     * F5 for an id not on file, typed over a fetched user: 'Unable to Update User...' with NOUSER01
     * beside AJITH, KUMAR and U, because the failed delete clears nothing; USER0002 is still on file.
     * Enter pressed next answers 'User ID NOT found...' and blanks the names.
     */
    @TestTemplate
    void f5ForAnIdNotOnFileTypedOverAFetchedUserKeepsTheNames(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRIDIN", "NOUSER01");

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "AJITH", "KUMAR", "U"), UNABLE_TO_UPDATE);
        assertNobodyDeleted();

        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNobodyDeleted();
    }

    /**
     * F5 when the user file cannot be read ends on 'Unable to Update User...', not on 'Unable to
     * lookup User...': the failed read is followed by the delete all the same. USER0002 AJITH KUMAR U
     * are kept as the page held them and nothing is deleted. With the file back and nothing touched,
     * F5 deletes USER0002.
     */
    @TestTemplate
    void f5WithAUserFileThatCannotBeReadEndsOnUnableToUpdate(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        removeUserFile();

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, UNABLE_TO_UPDATE);
        assertNotOnScreen(screen, "lookup");

        reseed(data -> records(data, SAMPLE_USERS));
        assertNobodyDeleted();
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The same with no fetch before: USER0003 typed on the empty form and F5 with the file gone:
     * 'Unable to Update User...', the id kept, no names.
     */
    @TestTemplate
    void f5WithAUserFileThatCannotBeReadAndNoFetchBefore(ScreenTestContext screen) {
        openForm(screen);
        removeUserFile();
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER0003"), UNABLE_TO_UPDATE);

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressEnter();
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ the file, changed between two keys

    /**
     * The user is deleted by someone else between the fetch and F5: the read finds nothing and the
     * answer is 'Unable to Update User...', with USER0002 AJITH KUMAR U still on the page; there is
     * no 'User USER0002 has been deleted ...' for a delete this key did not do. The file holds nine
     * users, none touched by this F5. Enter pressed next answers 'User ID NOT found...' with the
     * names gone. Nothing was kept waiting: a fetch reserves nobody.
     */
    @TestTemplate
    void aUserDeletedBySomeoneElseBetweenTheFetchAndF5IsNotReportedAsDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, UNABLE_TO_UPDATE);
        assertSampleUsersWithout("USER0002");

        screen.pressEnter();
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The record is changed by someone else between the fetch and F5: the program compares nothing.
     * The page shows the user AJITH KUMAR; the record has become the administrator ARJUN KUMARAN; F5
     * deletes it as it is now: 'User USER0002 has been deleted ...', no record USER0002.
     */
    @TestTemplate
    void aRecordChangedBySomeoneElseIsDeletedAsItIsNow(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(new Person("USER0002", "ARJUN", "KUMARAN", "PASSWORD", "A"));

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The user is deleted and added again under the same id between the fetch and F5: the new record
     * is deleted like the old one would have been.
     */
    @TestTemplate
    void aUserDeletedAndAddedAgainUnderTheSameIdIsDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");
        addUser(new Person("USER0002", "SOMEONE", "ELSE", "NEWPASS1", "A"));

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * Enter always shows the record as it is on file now: after someone else has changed USER0002 to
     * ARJUN, type A, Enter with nothing touched shows ARJUN, KUMAR and A. The fetch before kept
     * nobody from changing the record, and the record is on file as rewritten.
     */
    @TestTemplate
    void enterShowsTheRecordAsItIsOnFileNow(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        Person changed = new Person("USER0002", "ARJUN", "KUMAR", "PASSWORD", "A");
        rewriteUser(changed);

        screen.pressEnter();

        assertForm(screen, new Shown("USER0002", "ARJUN", "KUMAR", "A"), PRESS_F5);
        assertRecordIs(user(changed));
        assertEquals(10, keysOnFileNow().size(), "users on file");
    }

    /**
     * Enter for a user deleted since the fetch: 'User ID NOT found...', the id kept, the three
     * display fields blank.
     */
    @TestTemplate
    void enterForAUserDeletedSinceTheFetchAnswersNotFound(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");

        screen.pressEnter();

        assertForm(screen, idOnly("USER0002"), NOT_FOUND);
        assertSampleUsersWithout("USER0002");
    }
}
