package carddemo.screens.cousr02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What each key does on the form that updates a user (COUSR02C MAIN-PARA, EVALUATE EIBAID):
 * Enter fetches, F3 saves and leaves for the calling program whatever the save did, F4 clears,
 * F5 saves and stays, F12 leaves for the menu for administrators without saving, and every other
 * key, Clear and the PA keys included, is answered with the invalid-key message.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cKeysScreenTest extends Cousr02cConversation {

    private static final Shown ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");
    private static final Person USER0002_AS_ARJUN = USER0002.withFirstName("ARJUN");

    // ------------------------------------------------------------------ Enter

    /**
     * Enter with a user id typed fetches that user: USER0002 shows AJITH, KUMAR and U with
     * 'Press PF5 key to save your updates ...', all five fields still open for typing. The
     * password of the record is put in the dark field and shown nowhere: F5 with nothing typed
     * then finds nothing to change. The read writes nothing.
     */
    @TestTemplate
    void enterFetchesTheUserWhoseIdIsTyped(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "USER0002");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "PASSWORD");
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /** Enter fetches an administrator alike: ADMIN003 shows RAYMOND, WHITMORE and A. */
    @TestTemplate
    void enterFetchesAnAdministrator(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "ADMIN003");

        assertForm(screen, new Shown("ADMIN003", "RAYMOND", "WHITMORE", "A"), PRESS_F5);
        assertNothingWritten();
    }

    /**
     * Enter never saves: with USER0002 fetched and a new first name, last name, password and
     * type typed, Enter fetches again and drops all four. The page shows AJITH KUMAR U, the
     * record is unchanged, and F5 pressed next finds nothing to change, so nothing of what was
     * typed is left, the password included.
     */
    @TestTemplate
    void enterOnAFetchedUserDropsWhatWasTypedAndFetchesAgain(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "CHANGED", "NAME", "NEWPASS1", "A");

        screen.pressEnter();

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * The user id stays open for typing after a fetch, and Enter reads whoever it names now:
     * USER0003 typed over USER0002 shows LAURITZ ALME U with the fetch message; nothing is
     * written.
     */
    @TestTemplate
    void anotherIdTypedOverAFetchedUserFetchesTheOther(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        fetch(screen, "USER0003");

        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNotOnScreen(screen, "AJITH");
        assertNothingWritten();
    }

    /**
     * Enter with an id on file ends on that user's record whatever the answer before was: after
     * a save of USER0002, after a refusal and after 'User ID NOT found...', USER0003 typed and
     * Enter shows LAURITZ ALME each time.
     */
    @TestTemplate
    void enterWithAnIdOnFileFetchesAfterASaveARefusalAndANotFound(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);

        screen.clearField("LNAME");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withLastName(""), LAST_NAME_EMPTY);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertSampleUsersExcept(USER0002_AS_ARJUN);
    }

    // ------------------------------------------------------------------ F3

    /**
     * F3 saves and leaves: with USER0002 fetched from a form reached from the menu and a new
     * first name typed, F3 writes the record and shows the menu for administrators as it
     * arrives, with no success message anywhere.
     */
    @TestTemplate
    void f3SavesAndReturnsToTheAdminMenu(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "has been updated");
        assertSampleUsersExcept(USER0002_AS_ARJUN);
    }

    /**
     * F3 on a form reached from the list of users saves and returns to the list: the list is
     * entered anew at page 1 and reads the record just rewritten, so row 7 shows USER0002 AJITH
     * KUMARAN. The message is the list's own.
     */
    @TestTemplate
    void f3OnAFormReachedFromTheListSavesAndReturnsToTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);
        screen.fillIn("LNAME", "KUMARAN");

        screen.pressFunctionKey("F3");

        Person saved = USER0002.withLastName("KUMARAN");
        assertFirstListPage(screen, sampleUsersWith(saved));
        assertNotOnScreen(screen, "has been updated");
        assertSampleUsersExcept(saved);
    }

    /**
     * F3 on the empty form is plain "back": the refusal 'User ID can NOT be empty...' is sent
     * and at once replaced by the menu for administrators, which arrives with no message.
     * Nothing is written.
     */
    @TestTemplate
    void f3OnTheEmptyFormGoesBackToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "can NOT be empty");
        assertNothingWritten();
    }

    /**
     * F3 with a form the checks refuse leaves all the same and silently drops what was typed:
     * with USER0002 fetched, ARJUN typed and the last name blanked, F3 shows the menu, the
     * refusal is never seen, and the record is unchanged: ARJUN is lost.
     */
    @TestTemplate
    void f3WithABlankLastNameLeavesAndSavesNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("LNAME");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "can NOT be empty");
        assertNothingWritten();
    }

    /**
     * The same for each other field: with ARJUN typed and the first name blanked instead, or the
     * password, the user type or the user id, F3 leads to the menu and writes nothing.
     */
    @TestTemplate
    void f3WithAnyOtherBlankFieldLeavesAndSavesNothing(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        for (String blanked : List.of("FNAME", "PASSWD", "USRTYPE", "USRIDIN")) {
            assertFreshMenu(screen);
            choose(screen, "03");
            assertFreshForm(screen);
            fetch(screen, "USER0002");
            assertForm(screen, AJITH_KUMAR, PRESS_F5);
            screen.fillIn("LNAME", "CHANGED");
            screen.clearField(blanked);

            screen.pressFunctionKey("F3");

            assertFreshMenu(screen);
            assertNothingWritten();
        }
    }

    /**
     * A refused F3 on a form reached from the list returns to the list: with the user type
     * blanked, the list shows its first page with USER0002 unchanged in row 7.
     */
    @TestTemplate
    void f3WithABlankTypeOnAFormReachedFromTheListReturnsToTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("USRTYPE");

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_USERS);
        assertNothingWritten();
    }

    /**
     * F3 on a fetched user with nothing changed leaves without writing: 'Please modify to update
     * ...' is replaced by the menu for administrators, and the record is byte for byte as
     * before.
     */
    @TestTemplate
    void f3WithNothingChangedLeavesWithoutWriting(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "Please modify");
        assertNothingWritten();
    }

    /**
     * F3 with nothing changed on a form reached from the list returns to the list at page 1,
     * the ten users as they were.
     */
    @TestTemplate
    void f3WithNothingChangedOnAFormReachedFromTheListReturnsToTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_USERS);
        assertNothingWritten();
    }

    /**
     * F3 cannot add a user: with five filled fields and an id that is not on file, F3 writes
     * nothing and leads to the menu for administrators; no record NOUSER01 exists afterward.
     */
    @TestTemplate
    void f3ForAnIdNotOnFileWritesNothingAndLeaves(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "NOUSER01", "NEW", "USER", "SECRET01", "U");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNoRecord("NOUSER01");
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F4

    /**
     * F4 clears the form and reads nothing: with USER0002 fetched and CHANGED typed as first
     * name, all five fields are blank afterward, there is no message, and the record is
     * unchanged. Enter and F5 pressed next are refused with 'User ID can NOT be empty...', and
     * the password field holds nothing any more: with the four other fields typed again, F5
     * asks for the password.
     */
    @TestTemplate
    void f4ClearsTheFormAndReadsNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "CHANGED");

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);

        type(screen, "USER0002", "ARJUN", "KUMAR", null, "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /** F4 on the empty form changes nothing that can be seen: the empty form, no message. */
    @TestTemplate
    void f4OnTheEmptyFormChangesNothing(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();
    }

    /**
     * F4 after 'User ID NOT found...' removes the id and the message: NOUSER01 is gone from the
     * user id and the message line is empty.
     */
    @TestTemplate
    void f4RemovesTheIdAndTheMessageOfANotFound(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();
    }

    /**
     * F4 after a refusal blanks what the refusal kept: after 'First Name can NOT be empty...'
     * with the id, the last name and the type typed, all five fields are blank and the message
     * is gone.
     */
    @TestTemplate
    void f4AfterARefusalBlanksEverything(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", null, "KUMAR", "PASSWORD", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();
    }

    /**
     * F4 after a save blanks the form and takes nothing back: 'User USER0002 has been updated
     * ...' is gone, the fields are blank, and the record stays as saved.
     */
    @TestTemplate
    void f4AfterASaveBlanksTheFormAndKeepsTheSavedRecord(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertSampleUsersExcept(USER0002_AS_ARJUN);
    }

    /**
     * F4 blanks five fields that were typed and never fetched or saved: nothing of them is left
     * and nothing is written.
     */
    @TestTemplate
    void f4BlanksFiveFieldsThatWereTypedAndNeverFetched(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0003", "LARS", "ALMEN", "NEWPASS1", "A");

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * F4 does not forget where the form was called from: on a form reached from the list, F3
     * after F4 returns to the list, not to the menu.
     */
    @TestTemplate
    void f4OnAFormReachedFromTheListKeepsTheWayBack(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_USERS);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5

    /**
     * F5 saves and stays: with USER0002 fetched and ARJUN typed as first name, the answer is
     * 'User USER0002 has been updated ...' on the form, the fields as they were sent and still
     * open for typing. The record holds ARJUN and is otherwise as before; no other record
     * changed.
     */
    @TestTemplate
    void f5SavesAndStaysOnTheForm(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertNotOnScreen(screen, "Press PF5");
        assertSampleUsersExcept(USER0002_AS_ARJUN);
    }

    /**
     * F5 needs no fetch before it: USER0003, LARS, ALME, PASSWORD and U typed on the empty form
     * and F5 save to USER0003, whose first name becomes LARS and whose other fields stay.
     */
    @TestTemplate
    void f5NeedsNoFetchBeforeIt(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0003", "LARS", "ALME", "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), USER0003_UPDATED);
        assertSampleUsersExcept(USER0003.withFirstName("LARS"));
    }

    /**
     * F5 without a fetch and with the four fields equal to the record writes nothing: USER0003,
     * LAURITZ, ALME, PASSWORD and U typed on the empty form are answered 'Please modify to
     * update ...'.
     */
    @TestTemplate
    void f5WithoutAFetchAndNothingDifferentWritesNothing(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0003", "LAURITZ", "ALME", "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, LAURITZ_ALME, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F12

    /** F12 on the empty form leads to the menu for administrators as it arrives. */
    @TestTemplate
    void f12OnTheEmptyFormLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNothingWritten();
    }

    /**
     * F12 cancels: with USER0002 fetched and a new first name, last name, password and type
     * typed, nothing is validated, read or written; the menu for administrators is shown and the
     * record is unchanged.
     */
    @TestTemplate
    void f12DropsEverythingTyped(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "ARJUN", "X", "NEWPASS1", "A");

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNothingWritten();
    }

    /**
     * F12 after a refusal leads to the menu too: after 'Password can NOT be empty...' the menu
     * arrives with no message and nothing is written.
     */
    @TestTemplate
    void f12AfterARefusalLeadsToTheAdminMenu(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("PASSWD");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, PASSWORD_EMPTY);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNothingWritten();
    }

    /**
     * F12 after a save takes nothing back: the menu is shown and the record stays as saved.
     */
    @TestTemplate
    void f12AfterASaveKeepsTheSavedRecord(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertSampleUsersExcept(USER0002_AS_ARJUN);
    }

    /**
     * F12 on a form reached from the list of users leads to the menu for administrators too,
     * not back to the list, and saves nothing of what was typed.
     */
    @TestTemplate
    void f12OnAFormReachedFromTheListLeadsToTheAdminMenuNotTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ any other key

    /**
     * F1 on the empty form is no key of the program: 'Invalid key pressed. Please see below...'
     * over five empty fields.
     */
    @TestTemplate
    void anInvalidKeyOnTheEmptyFormShowsItsMessage(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F1");

        assertForm(screen, BLANK, INVALID_KEY);
        assertNothingWritten();
    }

    /**
     * An invalid key fetches nothing: with USER0002 typed on the empty form, F7 shows the
     * message, keeps the id and leaves the names and the type empty.
     */
    @TestTemplate
    void anInvalidKeyFetchesNothing(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");

        screen.pressFunctionKey("F7");

        assertForm(screen, idOnly("USER0002"), INVALID_KEY);
        assertNothingWritten();
    }

    /**
     * An invalid key loses nothing: with USER0002 fetched and ARJUN and the password NEWPASS1
     * typed, F2 shows the message beside USER0002, ARJUN, KUMAR and U, and writes nothing. F5
     * pressed next saves ARJUN and NEWPASS1: the dark field kept what was typed.
     */
    @TestTemplate
    void anInvalidKeyLosesNothingOfWhatWasTyped(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.fillIn("PASSWD", "NEWPASS1");

        screen.pressFunctionKey("F2");

        assertForm(screen, ARJUN_KUMAR, INVALID_KEY);
        assertNotOnScreen(screen, "NEWPASS1");
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(USER0002_AS_ARJUN.withPassword("NEWPASS1"));
    }

    /**
     * Each of F1, F2 and F6 to F11 is an invalid key: with USER0002 fetched and ARJUN typed,
     * each shows the message with the page as it was sent and writes nothing.
     */
    @TestTemplate
    void everyLowFunctionKeyTheProgramDoesNotNameIsInvalid(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        for (String key : List.of("F1", "F2", "F6", "F7", "F8", "F9", "F10", "F11")) {
            screen.pressFunctionKey(key);
            assertForm(screen, ARJUN_KUMAR, INVALID_KEY);
        }
        assertNothingWritten();
    }

    /**
     * F13 to F24 are invalid keys too and stand for no other key: with USER0002 fetched and
     * ARJUN typed, F15 does not save and leave, F16 does not clear, F17 does not save and F24
     * does not cancel; each of the twelve shows the message on the form with ARJUN kept, and
     * the record is unchanged.
     */
    @TestTemplate
    void f13ToF24AreInvalidKeysAndStandForNoOtherKey(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        for (String key : List.of("F15", "F16", "F17", "F24", "F13", "F14", "F18", "F19", "F20", "F21", "F22", "F23")) {
            screen.pressFunctionKey(key);
            assertForm(screen, ARJUN_KUMAR, INVALID_KEY);
        }
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ Clear, PA1, PA2

    /**
     * Clear sends no field, so the form comes back with nothing in it: with USER0002 fetched and
     * ARJUN typed, the answer is the invalid-key message over five empty fields. Nothing of what
     * was fetched or typed is left: Enter is refused with 'User ID can NOT be empty...', and
     * with id, names and type typed again and the password not touched, F5 asks for the
     * password. Nothing is written.
     */
    @TestTemplate
    void clearEmptiesTheFormAndAnswersInvalidKey(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        type(screen, "USER0002", "ARJUN", "KUMAR", null, "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * Clear after a refusal keeps nothing of what the refusal kept: after 'User Type can NOT be
     * empty...' with the four other fields shown, the form is empty under the invalid-key
     * message.
     */
    @TestTemplate
    void clearAfterARefusalKeepsNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.clearField("USRTYPE");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);

        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNothingWritten();
    }

    /** Clear on the empty form: the empty form with the invalid-key message. */
    @TestTemplate
    void clearOnTheEmptyFormAnswersInvalidKey(ScreenTestContext screen) {
        openForm(screen);

        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNothingWritten();
    }

    /**
     * Clear does not forget where the form was called from: on a form reached from the list, F3
     * after Clear returns to the list.
     */
    @TestTemplate
    void clearOnAFormReachedFromTheListKeepsTheWayBack(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_USERS);
        assertNothingWritten();
    }

    /**
     * PA1 is answered as Clear is: with USER0002 fetched and ARJUN typed, the invalid-key
     * message over five empty fields, nothing written; F5 pressed next asks for the user id.
     */
    @TestTemplate
    void pa1EmptiesTheFormAndAnswersInvalidKey(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        Keys.pa1(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * PA2 is answered as Clear is: with USER0002 fetched and ARJUN typed, the invalid-key
     * message over five empty fields, nothing written; Enter pressed next asks for the user id.
     */
    @TestTemplate
    void pa2EmptiesTheFormAndAnswersInvalidKey(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        Keys.pa2(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }
}
