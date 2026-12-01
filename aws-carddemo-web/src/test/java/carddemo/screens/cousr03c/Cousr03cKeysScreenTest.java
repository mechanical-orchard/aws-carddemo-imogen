package carddemo.screens.cousr03c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the form (COUSR03C MAIN-PARA, EVALUATE EIBAID): Enter fetches the user whose id
 * is in the user id field, F3 goes back to the program that called and does nothing else, F4
 * blanks the form, F5 deletes the user whose id is in the field, F12 leaves for the menu for
 * administrators, and every other key, Clear and the PA keys included, is answered with
 * 'Invalid key pressed. Please see below...'.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cKeysScreenTest extends Cousr03cConversation {

    // ------------------------------------------------------------------ Enter

    /**
     * Enter with a user id typed fetches that user: USER0002 stays in the id field, AJITH, KUMAR and
     * U are shown beside it with 'Press PF5 key to delete this user ...'; the id field stays open for
     * typing, the three others protected. Enter deletes nobody.
     */
    @TestTemplate
    void enterFetchesTheUserWhoseIdWasTyped(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "USER0002");

        assertForm(screen, new Shown("USER0002", "AJITH", "KUMAR", "U"), "Press PF5 key to delete this user ...");
        assertNobodyDeleted();
    }

    /**
     * An administrator is fetched like any user: ADMIN003 shows RAYMOND, WHITMORE and type A.
     */
    @TestTemplate
    void enterFetchesAnAdministrator(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "ADMIN003");

        assertForm(screen, new Shown("ADMIN003", "RAYMOND", "WHITMORE", "A"), PRESS_F5);
        assertNobodyDeleted();
    }

    /**
     * Another id typed over a fetched user fetches the other: USER0003 over USER0002 shows LAURITZ
     * ALME. Enter with an id on file always ends on that user's record: after 'User ID NOT found...',
     * after 'Unable to Update User...' and after a delete as well.
     */
    @TestTemplate
    void anotherIdTypedOverAFetchedUserFetchesTheOther(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        fetch(screen, "USER0004");
        assertForm(screen, new Shown("USER0004", "AVERARDO", "MAZZI", "U"), PRESS_F5);

        screen.fillIn("USRIDIN", "NOUSER01");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("NOUSER01", "AVERARDO", "MAZZI", "U"), UNABLE_TO_UPDATE);
        fetch(screen, "USER0005");
        assertForm(screen, new Shown("USER0005", "LEE", "TING", "U"), PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, "User USER0005 has been deleted ...");
        fetch(screen, "ADMIN002");
        assertForm(screen, new Shown("ADMIN002", "RUSSELL", "RUSSELL", "A"), PRESS_F5);
        assertSampleUsersWithout("USER0005");
    }

    /**
     * Enter again on the fetched form with nothing touched fetches the same user again. Enter is no
     * confirmation: pressed three times it shows USER0002 AJITH KUMAR each time and deletes nobody.
     */
    @TestTemplate
    void enterAgainWithNothingTouchedFetchesTheSameUserAndDeletesNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ F3

    /**
     * F3 on the empty form goes back to the menu for administrators, which arrives fresh.
     */
    @TestTemplate
    void f3OnTheEmptyFormGoesBackToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F3 is plain "back": with USER0002 fetched and 'Press PF5 key to delete this user ...' shown, F3
     * leads to the menu and USER0002 is still on file.
     */
    @TestTemplate
    void f3OnTheFetchedFormGoesBackAndDeletesNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F3 with an id typed and never fetched leads to the menu; USER0003 is still on file.
     */
    @TestTemplate
    void f3WithAnIdTypedAndNeverFetchedDeletesNothing(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F3 after 'User USER0002 has been deleted ...' leads to the menu; the user stays deleted.
     */
    @TestTemplate
    void f3AfterADeleteGoesBackAndTheUserStaysDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * F3 on a form reached from the list of users returns to the list, entered anew: page 1 from the
     * first user, the ten users with USER0002 AJITH KUMAR still in row 7, no selection left. F3
     * deletes nothing.
     */
    @TestTemplate
    void f3OnAFormReachedFromTheListReturnsToTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_IDS);
        shows(screen, "USRID07", "USER0002");
        assertNobodyDeleted();
    }

    /**
     * F3 after a delete on a form reached from the list returns to the list, which reads the file
     * anew: nine rows, USER0003 now in row 7, row 10 empty.
     */
    @TestTemplate
    void f3AfterADeleteReturnsToAListWithoutTheUser(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, List.of("ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005",
                "USER0001", "USER0003", "USER0004", "USER0005"));
        assertSampleUsersWithout("USER0002");
    }

    // ------------------------------------------------------------------ F4

    /**
     * F4 clears the fetched form: id, first name, last name and type blank, no message, the id field
     * open for typing; USER0002 is still on file. A user fetched and cleared away is not deleted:
     * Enter and F5 pressed next are each refused with 'User ID can NOT be empty...'.
     */
    @TestTemplate
    void f4ClearsTheFetchedFormAndTheUserIsNotDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyDeleted();

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * F4 gives the same blank form in every other state and removes the message of the answer before:
     * on the empty form; after 'User ID NOT found...' with NOUSER01 shown; with an id typed and never
     * fetched; after 'Unable to Update User...' with NOUSER01 beside the names of USER0002; and after
     * a delete, where the user stays deleted.
     */
    @TestTemplate
    void f4GivesTheSameBlankFormInEveryState(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.fillIn("USRIDIN", "USER0004");
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        screen.fillIn("USRIDIN", "NOUSER01");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withId("NOUSER01"), UNABLE_TO_UPDATE);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyDeleted();

        fetch(screen, "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * F4 does not forget the calling program: on a form reached from the list, F4 and then F3 return
     * to the list.
     */
    @TestTemplate
    void f4OnAFormReachedFromTheListKeepsTheWayBack(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_IDS);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ F5

    /**
     * F5 on the fetched form deletes the user: 'User USER0002 has been deleted ...', the four fields
     * blank, the id field open for typing; the user file holds nine records, none with the key
     * USER0002, the nine others unchanged byte for byte.
     */
    @TestTemplate
    void f5DeletesTheFetchedUser(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("", "", "", ""), "User USER0002 has been deleted ...");
        assertNoRecord("USER0002");
        assertSampleUsersWithout("USER0002");
    }

    /**
     * F5 needs no fetch before it and asks no confirmation: USER0003 typed on the empty form and F5
     * deletes that user without the names ever having been shown.
     */
    @TestTemplate
    void f5DeletesWithoutAFetchBeforeIt(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, "User USER0003 has been deleted ...");
        assertNoRecord("USER0003");
        assertSampleUsersWithout("USER0003");
    }

    /**
     * F5 on a form reached from the list deletes the user the list handed over, and the program stays
     * on its form: 'User USER0002 has been deleted ...' with four blank fields, not the list.
     */
    @TestTemplate
    void f5OnAFormReachedFromTheListDeletesTheSelectedUser(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    // ------------------------------------------------------------------ F12

    /**
     * F12 on the empty form leaves for the menu for administrators, which arrives fresh.
     */
    @TestTemplate
    void f12OnTheEmptyFormLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F12 on the fetched form leads to the menu and deletes nothing: USER0002 is still on file.
     */
    @TestTemplate
    void f12OnTheFetchedFormLeadsToTheAdminMenuAndDeletesNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F12 after 'User ID NOT found...' leads to the menu.
     */
    @TestTemplate
    void f12AfterAFailedFetchLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * F12 after a delete leads to the menu; the deleted user stays deleted.
     */
    @TestTemplate
    void f12AfterADeleteLeadsToTheAdminMenu(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * F12 on a form reached from the list leads to the menu for administrators too, not back to the
     * list; USER0002 is still on file.
     */
    @TestTemplate
    void f12OnAFormReachedFromTheListLeadsToTheAdminMenuNotTheList(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ any other key

    /**
     * F1 on the empty form is an invalid key: 'Invalid key pressed. Please see below...', the four
     * fields empty, nothing read.
     */
    @TestTemplate
    void f1OnTheEmptyFormIsAnInvalidKey(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F1");

        assertForm(screen, BLANK, "Invalid key pressed. Please see below...");
        assertNobodyDeleted();
    }

    /**
     * An invalid key fetches nobody: with USER0002 typed on the empty form, F7 answers with the
     * invalid-key message, the id kept and the names empty.
     */
    @TestTemplate
    void anInvalidKeyWithAnIdTypedKeepsTheIdAndFetchesNobody(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");

        screen.pressFunctionKey("F7");

        assertForm(screen, idOnly("USER0002"), INVALID_KEY);
        assertNobodyDeleted();
    }

    /**
     * An invalid key loses nothing: on the fetched form F2 shows USER0002 AJITH KUMAR U again with
     * the invalid-key message and deletes nobody, and F5 pressed next deletes USER0002.
     */
    @TestTemplate
    void anInvalidKeyOnTheFetchedFormKeepsTheUserAndF5ThenDeletes(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F2");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        assertNobodyDeleted();

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * An invalid key shows the page as it was sent in: with USER0003 typed over the fetched USER0002,
     * F9 shows USER0003 beside AJITH, KUMAR and U.
     */
    @TestTemplate
    void anInvalidKeyShowsATypedIdBesideTheNamesOfTheUserFetchedBefore(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F9");

        assertForm(screen, AJITH_KUMAR.withId("USER0003"), INVALID_KEY);
        assertNobodyDeleted();
    }

    /**
     * F1, F2 and F6 to F11 are all answered alike on the fetched form: the invalid-key message with
     * USER0002 AJITH KUMAR U kept, no transfer, nobody deleted.
     */
    @TestTemplate
    void everyFunctionKeyTheProgramDoesNotNameIsAnInvalidKey(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        for (String key : List.of("F1", "F2", "F6", "F7", "F8", "F9", "F10", "F11")) {
            screen.pressFunctionKey(key);
            assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        }
        assertNobodyDeleted();
    }

    /**
     * No key stands for another: F17 does not delete, F15 does not go back, F16 does not clear and
     * F24 does not lead to the menu. Each is answered on the form with the invalid-key message,
     * USER0002 AJITH KUMAR U kept; USER0002 is still on file.
     */
    @TestTemplate
    void f17F15F16AndF24DoNotStandForF5F3F4AndF12(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        for (String key : List.of("F17", "F15", "F16", "F24")) {
            screen.pressFunctionKey(key);
            assertForm(screen, AJITH_KUMAR, INVALID_KEY);
            assertNobodyDeleted();
        }
    }

    /**
     * F13, F14 and F18 to F23 are invalid keys as well: the message, the fetched user kept, nobody
     * deleted.
     */
    @TestTemplate
    void f13F14AndF18ToF23AreInvalidKeys(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        for (String key : List.of("F13", "F14", "F18", "F19", "F20", "F21", "F22", "F23")) {
            screen.pressFunctionKey(key);
            assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        }
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ Clear, PA1, PA2

    /**
     * Clear on the fetched form sends no field: the invalid-key message over a form with nothing of
     * what was fetched. The user shown before Clear is neither fetched again nor deleted: Enter and
     * F5 with nothing typed are each refused with 'User ID can NOT be empty...'.
     */
    @TestTemplate
    void clearOnTheFetchedFormShowsNothingOfTheUserAndDeletesNobody(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * Clear with an id typed and never sent: the invalid-key message, the id gone, nobody fetched.
     */
    @TestTemplate
    void clearWithAnIdTypedShowsNothingOfIt(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0003");

        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyDeleted();
    }

    /**
     * Clear after a delete: the invalid-key message replaces the success message; the user stays
     * deleted.
     */
    @TestTemplate
    void clearAfterADeleteShowsTheInvalidKeyMessage(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        Keys.clear(screen);

        assertForm(screen, BLANK, INVALID_KEY);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * Clear keeps the calling program: on a form reached from the list, Clear and then F3 return to
     * the list.
     */
    @TestTemplate
    void clearOnAFormReachedFromTheListKeepsTheWayBack(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_IDS);
        assertNobodyDeleted();
    }

    /**
     * PA1 on the fetched form is answered as Clear is: the invalid-key message, the four fields
     * empty; F5 pressed next is refused with 'User ID can NOT be empty...' and USER0002 is still on
     * file.
     */
    @TestTemplate
    void pa1OnTheFetchedFormShowsNothingOfTheUserAndDeletesNobody(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        Keys.pa1(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * PA2 on the fetched form: as PA1.
     */
    @TestTemplate
    void pa2OnTheFetchedFormShowsNothingOfTheUserAndDeletesNobody(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        Keys.pa2(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }
}
