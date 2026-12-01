package carddemo.screens.cousr02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a save writes and what follows from it (COUSR02C UPDATE-USER-INFO and
 * UPDATE-USER-SEC-FILE with the record layout CSUSR01Y): the eighty bytes just read with the
 * fields that differ replaced, to the record whose id is in the user id field when the key is
 * pressed, and to no other record or file. A saved password and a saved type count from the
 * next sign-on; the running conversation is not affected.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cSaveScreenTest extends Cousr02cConversation {

    private static final Shown ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");

    /** Leaves the form for the menu for administrators and that menu for the sign-on screen. */
    private static void signOff(ScreenTestContext screen) {
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
    }

    // ------------------------------------------------------------------ the record written

    /**
     * The record rewritten is the eighty bytes just read with the changed fields replaced, each
     * at its full length: the id as read, a first name of twenty letters, a last name of one
     * lower-case letter with nineteen spaces behind it, a password of eight characters with a
     * space and marks in clear, the type A, and the 23 bytes behind the type as read. Nothing
     * is put in upper case or trimmed, and the file has the same ten keys as before.
     */
    @TestTemplate
    void theRecordWrittenIsTheOneReadWithTheChangedFieldsReplaced(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "ABCDEFGHIJKLMNOPQRST", "x", "p@ss W0r", "A");

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("USER0002", "ABCDEFGHIJKLMNOPQRST", "x", "A"), USER0002_UPDATED);
        byte[] record = recordOnFile("USER0002");
        assertEquals(80, record.length, "length of the record");
        assertEquals(
                "USER0002" + "ABCDEFGHIJKLMNOPQRST" + "x" + " ".repeat(19) + "p@ss W0r" + "A" + " ".repeat(23),
                new String(record, java.nio.charset.StandardCharsets.ISO_8859_1),
                "the record of USER0002");
        assertSampleUsersExcept(new Person("USER0002", "ABCDEFGHIJKLMNOPQRST", "x", "p@ss W0r", "A"));
    }

    /**
     * The 23 bytes behind the type are never stored into: they are read with the record and
     * rewritten as read. FILLUSR1, whose record holds letters there, is saved with a new first
     * name, and the letters are still there; they are shown on no page.
     */
    @TestTemplate
    void theBytesBehindTheTypeAreRewrittenAsRead(ScreenTestContext screen) {
        Person jane = new Person("FILLUSR1", "JANE", "DOE", "PASSWORD", "U");
        String behindTheType = "ABCDEFGHIJKLMNOPQRSTUVW";
        reseed(data -> {
            sampleUsersAnd(data);
            data.add(ScreenData.File.USRSEC, user(jane, behindTheType));
        });
        openForm(screen);
        fetch(screen, "FILLUSR1");
        assertForm(screen, shownOf(jane), PRESS_F5);
        assertNotOnScreen(screen, behindTheType);

        screen.fillIn("FNAME", "JOAN");
        screen.pressFunctionKey("F5");

        assertForm(screen, shownOf(jane).withFirstName("JOAN"), "User FILLUSR1 has been updated ...");
        assertNotOnScreen(screen, behindTheType);
        assertRecordIs(user(jane.withFirstName("JOAN"), behindTheType));
    }

    /**
     * A save changes exactly one record and no other file: after ARJUN is saved to USER0002 the
     * user file holds the same ten keys, the nine other users are unchanged byte for byte, and
     * the account, card, cross-reference, customer and transaction files are as before.
     */
    @TestTemplate
    void aSaveChangesOneRecordAndNoOtherFile(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
        Map<String, Map<String, String>> after = everyRecord();
        assertEquals(before.keySet(), after.keySet(), "data files");
        for (String file : before.keySet()) {
            if (!file.equals("USRSEC")) {
                assertEquals(before.get(file), after.get(file), "records of " + file);
            }
        }
        assertEquals(before.get("USRSEC").keySet(), after.get("USRSEC").keySet(), "keys of the user file");
    }

    /**
     * The record a save writes is the one whose id is in the user id field when F5 is pressed,
     * not the one that was fetched: with USER0002 fetched, USER0003 typed over the id and ARJUN
     * as first name, F5 without an Enter in between answers 'User USER0003 has been updated
     * ...'; USER0003 holds ARJUN and KUMAR, the names the page showed, and USER0002 is
     * unchanged.
     */
    @TestTemplate
    void theIdInTheFieldAtTheSaveDecidesWhichRecordIsWritten(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, "USER0003", "ARJUN", null, null, null);

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withId("USER0003"), USER0003_UPDATED);
        assertSampleUsersExcept(new Person("USER0003", "ARJUN", "KUMAR", "PASSWORD", "U"));
        assertUnchanged("USER0002");
    }

    /**
     * An administrator's id typed over a fetched regular user: the save writes the page's four
     * values to ADMIN003, the type U included, so the administrator becomes a regular user.
     */
    @TestTemplate
    void anAdministratorWrittenOverWithTheValuesOfAUserBecomesAUser(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, "ADMIN003", "ARJUN", null, null, null);

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withId("ADMIN003"), "User ADMIN003 has been updated ...");
        assertSampleUsersExcept(new Person("ADMIN003", "ARJUN", "KUMAR", "PASSWORD", "U"));
    }

    /**
     * Two users handled in turn each keep their own values: USER0002 is fetched and saved with
     * ARJUN, USER0003 is fetched and saved with ALMEN; the save of the second writes nothing of
     * the first, and neither record holds a field of the other.
     */
    @TestTemplate
    void twoUsersSavedInTurnEachKeepTheirOwnValues(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.fillIn("LNAME", "ALMEN");
        screen.pressFunctionKey("F5");

        assertForm(screen, LAURITZ_ALME.withLastName("ALMEN"), USER0003_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"), USER0003.withLastName("ALMEN"));
    }

    /**
     * Nothing is written by an arrival, by Enter, by an invalid key, by a refused F5, by F4, by
     * an F5 with nothing to change, by an F5 for an id that is not on file, or by F12: after all
     * of them the user file is byte for byte what it was.
     */
    @TestTemplate
    void noKeyThatDoesNotSaveWritesAnything(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openFormFromTheListWithUser0002(screen);

        screen.fillIn("FNAME", "X");
        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        screen.fillIn("FNAME", "X");
        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR.withFirstName("X"), INVALID_KEY);

        screen.clearField("LNAME");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "X", "", "U"), LAST_NAME_EMPTY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME, NOTHING_MODIFIED);

        type(screen, "NOUSER01", "A", "B", "C", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "A", "B", "U"), UNABLE_TO_UPDATE);

        Keys.pa1(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        assertNothingWritten();
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * A save pressed twice writes once: after 'User USER0002 has been updated ...' the record
     * equals the page, so F5 again with nothing typed answers 'Please modify to update ...' and
     * the record stays as the first save left it.
     */
    @TestTemplate
    void aSavePressedTwiceWritesOnce(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, NOTHING_MODIFIED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    // ------------------------------------------------------------------ what a save means at the next sign-on

    /**
     * A saved password is the one sign-on asks for from then on: with NEWPASS1 saved for
     * USER0002, a sign-on as USER0002 with PASSWORD is answered 'Wrong Password. Try again ...'
     * and one with NEWPASS1 leads to the main menu.
     */
    @TestTemplate
    void aSavedPasswordIsTheOneSignOnAsksFor(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("PASSWD", "NEWPASS1");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, USER0002_UPDATED);
        signOff(screen);

        signOn(screen, "USER0002", "PASSWORD");
        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", WRONG_PASSWORD);

        signOn(screen, "USER0002", "NEWPASS1");
        assertFreshMainMenu(screen);
        assertSampleUsersExcept(USER0002.withPassword("NEWPASS1"));
    }

    /**
     * Sign-on puts what is typed in upper case before it compares, and this form stores the
     * password as typed: NEWPASS1 saved here is matched by 'newpass1' typed at sign-on, and a
     * password saved as 'secret' in lower case can be typed at sign-on neither as 'secret' nor
     * as 'SECRET'.
     */
    @TestTemplate
    void aPasswordSavedInLowerCaseCannotBeTypedAtSignOn(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("PASSWD", "NEWPASS1");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, USER0002_UPDATED);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.fillIn("PASSWD", "secret");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME, USER0003_UPDATED);
        assertSampleUsersExcept(USER0002.withPassword("NEWPASS1"), USER0003.withPassword("secret"));
        signOff(screen);

        signOn(screen, "USER0003", "secret");
        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", WRONG_PASSWORD);
        signOn(screen, "USER0003", "SECRET");
        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", WRONG_PASSWORD);

        signOn(screen, "USER0002", "newpass1");
        assertFreshMainMenu(screen);
    }

    /**
     * A user saved with type A lands on the menu for administrators at the next sign-on, and
     * reaches this form from there.
     */
    @TestTemplate
    void aUserSavedAsAdministratorLandsOnTheAdminMenu(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRTYPE", "A");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withType("A"), USER0002_UPDATED);
        signOff(screen);

        signOn(screen, "USER0002");

        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
        assertSampleUsersExcept(USER0002.withType("A"));
    }

    /**
     * An administrator saved with type U lands on the main menu at the next sign-on, where no
     * option leads to this form.
     */
    @TestTemplate
    void anAdministratorSavedAsUserLandsOnTheMainMenu(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "ADMIN002");
        assertForm(screen, new Shown("ADMIN002", "RUSSELL", "RUSSELL", "A"), PRESS_F5);
        screen.fillIn("USRTYPE", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("ADMIN002", "RUSSELL", "RUSSELL", "U"), "User ADMIN002 has been updated ...");
        signOff(screen);

        signOn(screen, "ADMIN002");

        assertFreshMainMenu(screen);
        assertNotOnScreen(screen, "User Update");
        assertSampleUsersExcept(sampleUser("ADMIN002").withType("U"));
    }

    /**
     * A type that is neither A nor U makes a regular user: USER0003 saved with a lower-case a
     * and USER0004 saved with X each land on the main menu at the next sign-on.
     */
    @TestTemplate
    void aTypeThatIsNeitherAOrULandsOnTheMainMenu(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "USER0003");
        screen.fillIn("USRTYPE", "a");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withType("a"), USER0003_UPDATED);
        fetch(screen, "USER0004");
        screen.fillIn("USRTYPE", "X");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0004", "AVERARDO", "MAZZI", "X"), "User USER0004 has been updated ...");
        signOff(screen);

        signOn(screen, "USER0003");
        assertFreshMainMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "USER0004");
        assertFreshMainMenu(screen);
        assertSampleUsersExcept(USER0003.withType("a"), sampleUser("USER0004").withType("X"));
    }

    /**
     * An administrator can change the own record, type and password included, and the running
     * conversation is not affected: ADMIN001 saves the own record with type U and the password
     * NEWPASS1, then fetches and saves USER0002 as before, leaves with F12 for the menu for
     * administrators and opens the list of users. The change counts from the next sign-on:
     * ADMIN001 with NEWPASS1 then lands on the main menu.
     */
    @TestTemplate
    void anAdministratorMayChangeTheOwnRecordAndStaysSignedOn(ScreenTestContext screen) {
        Person ownRecord = new Person("ADMIN001", "MARGARET", "GOLD", "NEWPASS1", "U");
        openForm(screen);
        fetch(screen, "ADMIN001");
        assertForm(screen, new Shown("ADMIN001", "MARGARET", "GOLD", "A"), PRESS_F5);
        type(screen, null, null, null, "NEWPASS1", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(ownRecord), "User ADMIN001 has been updated ...");

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertSampleUsersExcept(ownRecord, USER0002.withFirstName("ARJUN"));

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "01");
        screen.assertScreenId("COUSR00C");
        shows(screen, "USRID01", "ADMIN001");
        shows(screen, "UTYPE01", "U");
        shows(screen, "FNAME07", "ARJUN");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "ADMIN001", "NEWPASS1");
        assertFreshMainMenu(screen);
    }

    /**
     * The own record changed, the menu for administrators and the form still open for the
     * administrator who changed it: ADMIN001 saves the own record with type U and the password
     * NEWPASS1; F12 shows the menu for administrators, and option 03 the empty form again. Only
     * the next sign-on goes by the record: PASSWORD is then answered 'Wrong Password. Try again
     * ...', and NEWPASS1 leads to the main menu.
     */
    @TestTemplate
    void theOwnRecordChangedCountsFromTheNextSignOn(ScreenTestContext screen) {
        Person ownRecord = new Person("ADMIN001", "MARGARET", "GOLD", "NEWPASS1", "U");
        openForm(screen);
        fetch(screen, "ADMIN001");
        assertForm(screen, new Shown("ADMIN001", "MARGARET", "GOLD", "A"), PRESS_F5);
        type(screen, null, null, null, "NEWPASS1", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(ownRecord), "User ADMIN001 has been updated ...");
        assertSampleUsersExcept(ownRecord);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
        signOff(screen);

        signOn(screen, "ADMIN001", "PASSWORD");
        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", WRONG_PASSWORD);
        signOn(screen, "ADMIN001", "NEWPASS1");
        assertFreshMainMenu(screen);
        assertSampleUsersExcept(ownRecord);
    }

    /**
     * No answer of the form starts or ends a session: after a fetch, a refusal, a save, an
     * invalid key, Clear and F4 the administrator is still signed on; F12 shows the menu for
     * administrators, and option 03 opens the form again.
     */
    @TestTemplate
    void noAnswerOfTheFormEndsTheSession(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.clearField("FNAME");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressFunctionKey("F1");
        assertForm(screen, ARJUN_KUMAR, INVALID_KEY);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }
}
