package carddemo.screens.cousr02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the user file answers and what the program makes of it (COUSR02C READ-USER-SEC-FILE and
 * UPDATE-USER-SEC-FILE): a record that is read, an id that is not on file, a file that cannot
 * be read, and a file that changed between two keys. Enter shows the record as it is on file at
 * that moment; F5 reads the record again, moves in what the page holds and rewrites it, and
 * after a read that failed it still tries the rewrite, which then fails with 'Unable to Update
 * User...'. The program keeps no image of what it fetched: nothing tells it that someone else
 * changed the record in between.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cFileScreenTest extends Cousr02cConversation {

    private static final Person TEST_USER = new Person("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "pw", "x");
    private static final String BEHIND_THE_TYPE = "ABCDEFGHIJKLMNOPQRSTUVW";

    private static final Shown ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");

    // ------------------------------------------------------------------ the read, normal

    /**
     * A fetch shows first name, last name and type as stored, each at its full length, and
     * nothing else of the record: for TESTUSR1 the twenty letters of the first name, the last
     * name with the space in front of it and the type x. The password and the 23 bytes behind
     * the type are read with the record and shown nowhere. The page holds exactly what the
     * record holds, the space in front of the last name and the short password included: F5
     * with nothing typed finds nothing to change. The read changes nothing.
     */
    @TestTemplate
    void aFetchShowsNamesAndTypeAsStoredAndHoldsThePasswordUnseen(ScreenTestContext screen) {
        reseed(data -> {
            sampleUsersAnd(data);
            data.add(ScreenData.File.USRSEC, user(TEST_USER, BEHIND_THE_TYPE));
        });
        openForm(screen);

        fetch(screen, "TESTUSR1");

        assertForm(screen, shownOf(TEST_USER), PRESS_F5);
        assertNotOnScreen(screen, BEHIND_THE_TYPE);
        assertRecordIs(user(TEST_USER, BEHIND_THE_TYPE));

        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(TEST_USER), NOTHING_MODIFIED);
        assertRecordIs(user(TEST_USER, BEHIND_THE_TYPE));
        assertEquals(11, keysOnFileNow().size(), "users on file");
    }

    // ------------------------------------------------------------------ the read, not found

    /**
     * An id that is not on file: Enter answers 'User ID NOT found...', the id as typed, first
     * name, last name and type blank. Nothing is written and no record NOUSER01 appears.
     */
    @TestTemplate
    void anIdNotOnFileIsAnsweredNotFoundWithTheOtherFieldsBlank(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "NOUSER01");

        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNoRecord("NOUSER01");
        assertNothingWritten();
    }

    /**
     * A not-found blanks the user shown before: with USER0002 fetched and NOUSER01 typed over
     * the id, the names and the type of USER0002 are gone, and so is the password the fetch had
     * put in the dark field: with names and type typed again, F5 asks for the password.
     */
    @TestTemplate
    void aNotFoundBlanksTheUserShownBefore(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNotOnScreen(screen, "AJITH");

        type(screen, null, "NEW", "USER", null, "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "NEW", "USER", "U"), PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * A not-found blanks what was typed: five fields typed with an id that is not on file and
     * Enter leave the id alone on the page.
     */
    @TestTemplate
    void aNotFoundBlanksWhatWasTyped(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "NOUSER01", "NEW", "USER", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNothingWritten();
    }

    /**
     * On an empty user file every id is not found: Enter with USER0002 answers 'User ID NOT
     * found...' with the four other fields blank, five filled fields and F5 answer 'Unable to
     * Update User...', and the file stays empty.
     */
    @TestTemplate
    void onAnEmptyUserFileEveryIdIsNotFoundAndNothingIsAdded(ScreenTestContext screen) {
        openForm(screen);
        deleteEveryUser();

        fetch(screen, "USER0002");
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);

        type(screen, null, "AJITH", "KUMAR", "PASSWORD", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, UNABLE_TO_UPDATE);
        assertEquals(List.of(), keysOnFileNow(), "users on file");
    }

    // ------------------------------------------------------------------ the read, any other response

    /**
     * A user file that cannot be read: Enter is answered with 'Unable to lookup User...', the id
     * kept as typed, the four other fields blank although they were typed, and no response
     * number in the message. Once the file is back, Enter with nothing touched fetches the
     * user.
     */
    @TestTemplate
    void aUserFileThatCannotBeReadIsAnsweredWithUnableToLookup(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "NEW", "NAME", "SECRET01", "A");
        removeUserFile();

        screen.pressEnter();
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_LOOKUP);
        assertNotOnScreen(screen, "RESP");

        reseed(data -> records(data, SAMPLE_USERS));
        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNothingWritten();
    }

    /**
     * A user selected on the list while the user file cannot be read arrives on the form with
     * the selected id, 'Unable to lookup User...' and blank fields.
     */
    @TestTemplate
    void aUserSelectedOnTheListWhenTheFileCannotBeReadArrivesWithUnableToLookup(ScreenTestContext screen) {
        openList(screen);
        removeUserFile();

        select(screen, 7, "U");

        assertForm(screen, idOnly("USER0002"), UNABLE_TO_LOOKUP);
    }

    /**
     * F5 when the user file cannot be read ends on 'Unable to Update User...', not on 'Unable to
     * lookup User...': the read fails, the rewrite is tried all the same and fails too, and its
     * answer is the one that stays. The fields are as they were sent, ARJUN included, and no
     * response number is shown. F4 and an invalid key read no file and are answered as always;
     * F12 leads to the menu.
     */
    @TestTemplate
    void f5WhenTheFileCannotBeReadEndsOnUnableToUpdate(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        removeUserFile();

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, UNABLE_TO_UPDATE);
        assertNotOnScreen(screen, "RESP");
        assertNotOnScreen(screen, "Unable to lookup");

        screen.pressFunctionKey("F9");
        assertForm(screen, ARJUN_KUMAR, INVALID_KEY);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
    }

    /**
     * F3 when the user file cannot be read writes nothing and leaves for the calling program:
     * the menu for administrators, with no message of the form.
     */
    @TestTemplate
    void f3WhenTheFileCannotBeReadLeavesForTheMenu(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        removeUserFile();

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "Unable");
    }

    // ------------------------------------------------------------------ the read on F5

    /**
     * F5 reads the record it saves to, but the answer of that read is never what an F5 ends on:
     * after a save the page shows 'User USER0002 has been updated ...' and after an F5 with
     * nothing changed 'Please modify to update ...', neither time 'Press PF5 key to save your
     * updates ...'.
     */
    @TestTemplate
    void f5NeverEndsOnTheFetchMessage(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertNotOnScreen(screen, "Press PF5");

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, NOTHING_MODIFIED);
        assertNotOnScreen(screen, "Press PF5");
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * F5 for an id that is not on file cannot add a user: with five filled fields the answer is
     * 'Unable to Update User...', not 'User ID NOT found...', the five fields as they were sent;
     * no record NOUSER01 is created and no record changes. Enter pressed next answers 'User ID
     * NOT found...' and blanks the four fields.
     */
    @TestTemplate
    void f5ForAnIdNotOnFileEndsOnUnableToUpdateAndAddsNobody(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "NOUSER01", "NEW", "USER", "SECRET01", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("NOUSER01", "NEW", "USER", "U"), UNABLE_TO_UPDATE);
        assertNotOnScreen(screen, "NOT found");
        assertNotOnScreen(screen, "RESP");
        assertNoRecord("NOUSER01");
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ the rewrite

    /**
     * A rewrite replaces the record read in the same task and no other: with KUMARAN typed as
     * last name the answer is 'User USER0002 has been updated ...' alone, the record of
     * USER0002 holds KUMARAN, and the nine other users and the other files are unchanged.
     */
    @TestTemplate
    void aRewriteReplacesTheRecordAndNoOther(ScreenTestContext screen) {
        var before = everyRecord();
        openFormWithUser0002(screen);
        screen.fillIn("LNAME", "KUMARAN");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withLastName("KUMARAN"), USER0002_UPDATED);
        assertNotOnScreen(screen, "Press PF5");
        assertSampleUsersExcept(USER0002.withLastName("KUMARAN"));
        var after = everyRecord();
        for (String file : List.of("ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "TRANSACT")) {
            assertEquals(before.get(file), after.get(file), "records of " + file);
        }
    }

    /**
     * A rewrite the file refuses although the read before it succeeded: with the user file made
     * read-only between the fetch and F5, the record is read and the rewrite fails. The answer
     * is 'Unable to Update User...' with the page as it was sent, ARJUN included, and no
     * response number; the record is unchanged. Enter still fetches the user from the read-only
     * file. Once the file can be written again, the same F5 saves.
     */
    @TestTemplate
    void aRewriteTheFileRefusesAfterAGoodReadIsAnsweredUnableToUpdate(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        refuseWritingToTheUserFile();
        try {
            screen.pressFunctionKey("F5");
            assertForm(screen, ARJUN_KUMAR, UNABLE_TO_UPDATE);
            assertNotOnScreen(screen, "RESP");

            screen.pressEnter();
            assertForm(screen, AJITH_KUMAR, PRESS_F5);
        } finally {
            allowWritingToTheUserFile();
        }
        assertNothingWritten();

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    // ------------------------------------------------------------------ the file changed between two keys

    /**
     * A user deleted by someone else between the fetch and the save is not written back: with
     * ARJUN typed, F5 answers 'Unable to Update User...' with the page as it was sent, and the
     * file has no record USER0002 afterward.
     */
    @TestTemplate
    void aUserDeletedSinceTheFetchIsNotWrittenBack(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, UNABLE_TO_UPDATE);
        assertNoRecord("USER0002");
        assertEquals(9, keysOnFileNow().size(), "users on file");
    }

    /**
     * The same with nothing typed: the fetched values are not blank, so F5 alone for a user
     * deleted since the fetch answers 'Unable to Update User...' too, not 'Please modify to
     * update ...', and writes nothing.
     */
    @TestTemplate
    void f5AloneForAUserDeletedSinceTheFetchIsAnsweredUnableToUpdate(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, UNABLE_TO_UPDATE);
        assertNoRecord("USER0002");
        assertEquals(9, keysOnFileNow().size(), "users on file");
    }

    /**
     * F3 for a user deleted since the fetch writes nothing and leaves for the menu for
     * administrators; the user stays deleted.
     */
    @TestTemplate
    void f3ForAUserDeletedSinceTheFetchWritesNothingAndLeaves(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNoRecord("USER0002");
        assertEquals(9, keysOnFileNow().size(), "users on file");
    }

    /**
     * A save overwrites what someone else changed meanwhile: with USER0002 fetched as AJITH
     * KUMAR, PASSWORD, U, and the record then rewritten by someone else to KUMARAN, OTHERPW1 and
     * A, ARJUN typed and F5 are answered 'User USER0002 has been updated ...', and the record
     * holds ARJUN, KUMAR, PASSWORD and U: the other person's three changes are replaced by what
     * this page still showed. There is no "changed by someone else" answer.
     */
    @TestTemplate
    void aSaveOverwritesWhatSomeoneElseChangedMeanwhile(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(new Person("USER0002", "AJITH", "KUMARAN", "OTHERPW1", "A"));
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * After a change by someone else, F5 with nothing typed is a save: the page differs from the
     * record as it is now. With the first name rewritten to ARJUN by someone else, F5 alone
     * answers 'User USER0002 has been updated ...' and the record holds AJITH again.
     */
    @TestTemplate
    void afterAChangeBySomeoneElseF5AloneIsASave(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(USER0002.withFirstName("ARJUN"));

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, USER0002_UPDATED);
        assertNothingWritten();
    }

    /**
     * A change by someone else that already made the record what this page holds leaves nothing
     * to do: with the first name rewritten to ARJUN by someone else and ARJUN typed here, F5
     * answers 'Please modify to update ...' and the record stays as the other person left it.
     */
    @TestTemplate
    void aChangeBySomeoneElseThatEqualsThePageLeavesNothingToDo(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(USER0002.withFirstName("ARJUN"));
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, NOTHING_MODIFIED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * Enter always shows the record as it is on file now: with USER0002 shown and the record
     * rewritten by someone else to ARJUN and type A, Enter shows ARJUN, KUMAR and A with the
     * fetch message.
     */
    @TestTemplate
    void enterShowsTheRecordAsItIsOnFileNow(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(new Person("USER0002", "ARJUN", "KUMAR", "PASSWORD", "A"));

        screen.pressEnter();

        assertForm(screen, new Shown("USER0002", "ARJUN", "KUMAR", "A"), PRESS_F5);
        assertSampleUsersExcept(new Person("USER0002", "ARJUN", "KUMAR", "PASSWORD", "A"));
    }

    /**
     * Enter for a user deleted since the page showed that user answers 'User ID NOT found...'
     * with the id kept and the four other fields blank.
     */
    @TestTemplate
    void enterForAUserDeletedSinceTheFetchAnswersNotFound(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        deleteUser("USER0002");

        screen.pressEnter();

        assertForm(screen, idOnly("USER0002"), NOT_FOUND);
        assertNoRecord("USER0002");
    }

    /**
     * A fetch reserves nothing: the record is held only while the key is answered. With
     * USER0002 shown, someone else rewrites the record, deletes it and adds it again as it was,
     * without being refused or kept waiting; F5 here then finds the page equal to the record.
     * A second fetch that is never followed by a save holds nothing either: someone else's
     * change of the last name goes through, and the save typed here afterward is carried out
     * on the record as it is then.
     */
    @TestTemplate
    void aFetchedUserIsNotReservedForWhoeverFetchedIt(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        rewriteUser(USER0002.withLastName("KUMARAN"));
        deleteUser("USER0002");
        addUser(USER0002);

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        rewriteUser(USER0002.withLastName("KUMARAN"));
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }
}
