package carddemo.screens.cousr03c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a delete does to the data and to the rest of the application (COUSR03C DELETE-USER-INFO
 * and DELETE-USER-SEC-FILE): one whole record of the user file goes, the one whose id is in the
 * user id field when F5 is pressed, whatever it holds and whoever it belongs to; nothing else
 * is written; and no other key changes the file.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cDeleteScreenTest extends Cousr03cConversation {

    /**
     * A delete removes one whole record and writes nothing else: after USER0002 was deleted the user
     * file is what it was without the key USER0002, every other record byte for byte, and the files
     * of accounts, cards, cross-references, customers and transactions are unchanged.
     */
    @TestTemplate
    void aDeleteRemovesOneWholeRecordAndNothingElse(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        assertEquals(10, before.get("USRSEC").size(), "users on file before");
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        before.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        expected.get("USRSEC").remove("5553455230303032");
        assertEquals(expected, everyRecord(), "every record of every file after the delete");
        assertEquals(9, everyRecord().get("USRSEC").size(), "users on file after");
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The record a delete removes is the one whose id is in the id field when F5 is pressed, not the
     * one that was fetched: with USER0002 AJITH KUMAR shown and USER0003 typed over the id, F5
     * answers 'User USER0003 has been deleted ...' and the record of USER0002 is unchanged.
     */
    @TestTemplate
    void theUserDeletedIsTheOneInTheIdFieldNotTheOneShown(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, "User USER0003 has been deleted ...");
        assertNoRecord("USER0003");
        assertUnchanged("USER0002");
        assertSampleUsersWithout("USER0003");
    }

    /**
     * The same with an administrator typed over the fetched user: ADMIN003 is deleted, USER0002
     * stays.
     */
    @TestTemplate
    void anAdministratorTypedOverAFetchedUserIsDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRIDIN", "ADMIN003");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, "User ADMIN003 has been deleted ...");
        assertUnchanged("USER0002");
        assertSampleUsersWithout("ADMIN003");
    }

    /**
     * Any record is deleted whatever it holds: an administrator; a record whose 23 bytes behind the
     * type hold text; a record with blank names, a password of spaces and the type x, which a fetch
     * shows with blank names and x. None of the three keys is left, and the sample users not named
     * are unchanged.
     */
    @TestTemplate
    void anyRecordIsDeletedWhateverItHolds(ScreenTestContext screen) {
        reseed(data -> {
            sampleUsersAnd(data, new Person("ODDTYPE1", "", "", "", "x"));
            data.add(ScreenData.File.USRSEC,
                    user(new Person("FILLUSR1", "JANE", "DOE", "PASSWORD", "U"), "ABCDEFGHIJKLMNOPQRSTUVW"));
        });
        openForm(screen);

        screen.fillIn("USRIDIN", "ADMIN003");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ADMIN003 has been deleted ...");

        screen.fillIn("USRIDIN", "FILLUSR1");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User FILLUSR1 has been deleted ...");

        fetch(screen, "ODDTYPE1");
        assertForm(screen, new Shown("ODDTYPE1", "", "", "x"), PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ODDTYPE1 has been deleted ...");

        assertNoRecord("FILLUSR1");
        assertNoRecord("ODDTYPE1");
        assertSampleUsersWithout("ADMIN003");
    }

    /**
     * Nothing but F5 with an id on file changes the user file: an arrival, a fetch, Enter again, an
     * invalid key, F4, F5 refused for a blank id, a fetch of another user, F5 for an id not on file,
     * Clear, PA1 and F12 leave every record of every file as it was.
     */
    @TestTemplate
    void noOtherKeyAndNoRefusedDeleteChangesAnyFile(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openFormWithUser0002(screen);

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.fillIn("USRIDIN", "NOUSER01");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withId("NOUSER01"), UNABLE_TO_UPDATE);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        fetch(screen, "USER0003");
        Keys.pa1(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * An arrival from the list with a selected user and the keys that do not delete change nothing
     * either: D in row 7, Enter again, an invalid key, F3 back to the list: every record of every
     * file is as it was.
     */
    @TestTemplate
    void anArrivalFromTheListAndTheWayBackChangeNoFile(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openFormFromTheListWithUser0002(screen);

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertFirstListPage(screen, SAMPLE_IDS);

        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * A deleted user is gone for sign-on from that moment: after USER0002 was deleted and the
     * administrator has left by the menu, USER0002 with the old password is answered 'User not found.
     * Try again ...', while USER0003 signs on as before.
     */
    @TestTemplate
    void aDeletedUserCannotSignOn(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);

        signOn(screen, "USER0002");
        screen.assertScreenId("COSGN00C");
        screen.assertMessage("User not found. Try again ...");

        signOn(screen, "USER0003");
        screen.assertScreenId("COMEN01C");
        assertSampleUsersWithout("USER0002");
    }

    /**
     * A deleted user is not found on this form either: the id typed again and Enter answers 'User ID
     * NOT found...'; F5 answers 'Unable to Update User...'; nothing more is deleted.
     */
    @TestTemplate
    void aDeletedUserIsNotFoundOnThisFormAndCannotBeDeletedAgain(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        fetch(screen, "USER0002");
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);

        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_UPDATE);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * The id of a deleted user is free again: a user added under USER0002 on the screen that adds
     * users is fetched here with the new names and type and deleted like any other.
     */
    @TestTemplate
    void theIdOfADeletedUserIsFreeAgain(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        choose(screen, "02");
        screen.assertScreenId("COUSR01C");
        screen.fillIn("FNAME", "NEW");
        screen.fillIn("LNAME", "PERSON");
        screen.fillIn("USERID", "USER0002");
        screen.fillIn("PASSWD", "NEWPASS1");
        screen.fillIn("USRTYPE", "A");
        screen.pressEnter();
        screen.assertScreenId("COUSR01C");
        screen.assertMessage("User USER0002 has been added ...");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        choose(screen, "04");
        fetch(screen, "USER0002");
        assertForm(screen, new Shown("USER0002", "NEW", "PERSON", "A"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * An administrator can delete the own record, and the running conversation goes on: ADMIN001
     * fetches ADMIN001, MARGARET GOLD, and F5 answers 'User ADMIN001 has been deleted ...'; USER0002
     * is fetched afterward as before, and F12 leads to the menu for administrators, whose option 04
     * still opens the form. The delete counts from the next sign-on: after leaving, ADMIN001 is
     * answered 'User not found. Try again ...'.
     */
    @TestTemplate
    void anAdministratorCanDeleteTheOwnRecordAndGoesOnWorking(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "ADMIN001");
        assertForm(screen, new Shown("ADMIN001", "MARGARET", "GOLD", "A"), PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ADMIN001 has been deleted ...");
        assertSampleUsersWithout("ADMIN001");

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertFreshForm(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "ADMIN001");
        screen.assertScreenId("COSGN00C");
        screen.assertMessage("User not found. Try again ...");
        assertSampleUsersWithout("ADMIN001");
    }

    /**
     * The list of users opens for an administrator who has deleted the own record: its first row is
     * ADMIN002.
     */
    @TestTemplate
    void theListOpensForAnAdministratorWhoDeletedTheOwnRecord(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "ADMIN001");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ADMIN001 has been deleted ...");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "01");

        assertFirstListPage(screen, List.of("ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005",
                "USER0001", "USER0002", "USER0003", "USER0004", "USER0005"));
    }

    /**
     * Nothing keeps the last administrator or the last user from being deleted. With only ADMIN001
     * and USER0001 on file, ADMIN001 deletes the own record, leaving USER0001 alone, and then
     * USER0001, leaving the file empty. The form goes on working: Enter with an id answers 'User ID
     * NOT found...', F3 leads to the menu; and nobody can sign on any more.
     */
    @TestTemplate
    void theLastAdministratorAndTheLastUserCanBeDeleted(ScreenTestContext screen) {
        reseed(data -> records(data, List.of(sampleUser("ADMIN001"), sampleUser("USER0001"))));
        openForm(screen);

        screen.fillIn("USRIDIN", "ADMIN001");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ADMIN001 has been deleted ...");
        assertEquals(List.of("USER0001"), keysOnFileNow(), "users on file");

        screen.fillIn("USRIDIN", "USER0001");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User USER0001 has been deleted ...");
        assertEquals(List.of(), keysOnFileNow(), "users on file");

        fetch(screen, "USER0001");
        assertForm(screen, idOnly("USER0001"), NOT_FOUND);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "ADMIN001");
        screen.assertScreenId("COSGN00C");
        screen.assertMessage("User not found. Try again ...");
    }

    /**
     * The only user of the file, selected on the list and deleted: F3 returns to a list entered on an
     * empty file, which shows no row and its own message for that state.
     */
    @TestTemplate
    void theOnlyUserDeletedFromTheListLeavesAnEmptyList(ScreenTestContext screen) {
        reseed(data -> records(data, List.of(sampleUser("ADMIN001"))));
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "01");
        assertFirstListPage(screen, List.of("ADMIN001"));

        select(screen, 1, "D");
        assertForm(screen, new Shown("ADMIN001", "MARGARET", "GOLD", "A"), PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User ADMIN001 has been deleted ...");
        assertEquals(List.of(), keysOnFileNow(), "users on file");

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COUSR00C");
        shows(screen, "USRID01", "");
        shows(screen, "PAGENUM", "");
        shows(screen, "ERRMSG", "You are at the top of the page...");
    }

    /**
     * A delete pressed twice deletes once: the page of the first delete has a blank id, so F5 again
     * with nothing typed is refused with 'User ID can NOT be empty...', and the file is as the first
     * F5 left it. The same id typed again and F5 answers 'Unable to Update User...'; nothing more is
     * deleted.
     */
    @TestTemplate
    void aDeletePressedTwiceDeletesOnce(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertSampleUsersWithout("USER0002");

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER0002"), UNABLE_TO_UPDATE);
        assertSampleUsersWithout("USER0002");
    }
}
