package carddemo.screens.cousr02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the form that updates a user leads and what it hands over (COUSR02C MAIN-PARA and
 * RETURN-TO-PREV-SCREEN): F12 always to the menu for administrators, F3 to the program the form
 * was called from, which is remembered through every key of the form; every other answer stays
 * in the conversation of the form. Nothing of the form travels with a transfer; what the list
 * of users handed over about its own position goes back to it untouched.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cExitScreenTest extends Cousr02cConversation {

    /**
     * F12 hands the menu for administrators nothing of the form: with USER0002 fetched, the
     * menu arrives as from sign-on, nothing in its option field and no message, the
     * administrator still signed on; option 03 then leads to the empty form again.
     */
    @TestTemplate
    void f12HandsTheAdminMenuNothingOfTheForm(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "USER0002");
        assertNotOnScreen(screen, "AJITH");

        choose(screen, "03");
        assertFreshForm(screen);
        assertNothingWritten();
    }

    /**
     * F3 on a form called from the menu for administrators returns to that menu, which arrives
     * with no message and works on: option 01 opens the list of users.
     */
    @TestTemplate
    void f3ReturnsToTheAdminMenuWhichWorksOn(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "AJITH");

        choose(screen, "01");
        assertFirstListPage(screen, SAMPLE_USERS);
        assertNothingWritten();
    }

    /**
     * F3 on a form called from the list of users returns to the list entered anew: page 1 from
     * the first user, every selection field empty, the search id empty, the ten users and the
     * list's own message. The first user is not skipped.
     */
    @TestTemplate
    void f3ReturnsToTheListEnteredAnew(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_USERS);
        assertNotOnScreen(screen, "Update User");
        assertNothingWritten();
    }

    /**
     * F3 returns to the first page of the list whatever page the selection was made on: with
     * thirteen users on file, USER0006 selected on the second page and F3 on the form, the list
     * shows page 1 from ADMIN001 to USER0005.
     */
    @TestTemplate
    void f3ReturnsToTheFirstPageOfTheListWhateverPageTheSelectionWasMadeOn(ScreenTestContext screen) {
        List<Person> users = new ArrayList<>(SAMPLE_USERS);
        users.add(new Person("USER0006", "NORA", "BERG", "PASSWORD", "U"));
        users.add(new Person("USER0007", "OMAR", "DIAZ", "PASSWORD", "U"));
        users.add(new Person("USER0008", "PIA", "LIND", "PASSWORD", "U"));
        reseed(data -> records(data, users));
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        screen.assertScreenId("COUSR00C");
        shows(screen, "PAGENUM", "00000001");
        shows(screen, "USRID10", "USER0005");
        screen.pressFunctionKey("F8");
        shows(screen, "PAGENUM", "00000002");
        shows(screen, "USRID01", "USER0006");

        select(screen, 1, "U");
        assertForm(screen, new Shown("USER0006", "NORA", "BERG", "U"), PRESS_F5);
        screen.pressFunctionKey("F3");

        screen.assertScreenId("COUSR00C");
        shows(screen, "PAGENUM", "00000001");
        shows(screen, "USRIDIN", "");
        shows(screen, "USRID01", "ADMIN001");
        shows(screen, "FNAME01", "MARGARET");
        shows(screen, "USRID10", "USER0005");
        shows(screen, sel(1), "");
        assertEquals(13, keysOnFileNow().size(), "users on file");
    }

    /**
     * The position the list handed over comes back to it through the form. From the list with
     * USER0002, whose last id is USER0005 in row 10; USER0003 is deleted by someone else while
     * the form is shown; F3: the list shows nine rows on page 1 and row 10 empty. It replaces
     * its last id only when row 10 is filled, so it still holds the USER0005 that traveled
     * through the form: F7 answers that this is the top, and F8 reads on from behind USER0005
     * and shows ten empty rows under the list's end-of-file message.
     */
    @TestTemplate
    void thePositionOfTheListComesBackToItThroughTheForm(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);
        deleteUser("USER0003");

        screen.pressFunctionKey("F3");

        List<Person> nine = SAMPLE_USERS.stream().filter(p -> !p.id().equals("USER0003")).toList();
        assertFirstListPage(screen, nine);

        screen.pressFunctionKey("F7");
        screen.assertScreenId("COUSR00C");
        shows(screen, "PAGENUM", "00000001");
        shows(screen, "USRID01", "ADMIN001");
        shows(screen, "ERRMSG", LIST_STARTS_HERE);

        screen.pressFunctionKey("F8");
        screen.assertScreenId("COUSR00C");
        shows(screen, "PAGENUM", "00000001");
        for (int row = 1; row <= 10; row++) {
            shows(screen, String.format("USRID%02d", row), "");
        }
        shows(screen, "ERRMSG", LIST_ENDS_HERE);
    }

    /**
     * No key pressed on the form leads to sign-on and none ends the session: F3 and F12 from a
     * form called from the menu both end on the menu for administrators, the administrator
     * still signed on, never on the sign-on screen.
     */
    @TestTemplate
    void f3AndF12NeverLeadToSignOn(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "03");
        assertFreshForm(screen);
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        choose(screen, "03");
        assertFreshForm(screen);
        assertNothingWritten();
    }

    /**
     * Every answer that shows the form stays in the conversation of the form: an invalid key,
     * F4, a fetch and a save are each a page of COUSR02C under CU02, and the administrator is
     * signed on throughout: F12 at the end shows the menu for administrators.
     */
    @TestTemplate
    void everyAnswerThatShowsTheFormKeepsTheConversation(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);

        screen.fillIn("FNAME", "LARS");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), USER0003_UPDATED);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        assertSampleUsersExcept(USER0003.withFirstName("LARS"));
    }

    /**
     * The program F3 returns to is remembered as the form was called, through every key: from
     * the list with USER0002, then F4, USER0003 typed and fetched, LARS saved, an invalid key
     * and Clear, F3 at last returns to the list, although the user shown at the end was typed
     * in and not selected. The list shows USER0003 LARS ALME in row 8.
     */
    @TestTemplate
    void theWayBackToTheListIsRememberedThroughEveryKeyOfTheForm(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.fillIn("FNAME", "LARS");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), USER0003_UPDATED);
        screen.pressFunctionKey("F9");
        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), INVALID_KEY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, sampleUsersWith(USER0003.withFirstName("LARS")));
        assertSampleUsersExcept(USER0003.withFirstName("LARS"));
    }

    /**
     * The same keys on a form called from the menu end on the menu for administrators: F4, a
     * fetch, a save, an invalid key, Clear, and F3 at last.
     */
    @TestTemplate
    void theWayBackToTheMenuIsRememberedThroughEveryKeyOfTheForm(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.fillIn("FNAME", "LARS");
        screen.pressFunctionKey("F5");
        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), USER0003_UPDATED);
        screen.pressFunctionKey("F9");
        assertForm(screen, LAURITZ_ALME.withFirstName("LARS"), INVALID_KEY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertSampleUsersExcept(USER0003.withFirstName("LARS"));
    }

    /**
     * No exit changes who is signed on, and nothing of the form is handed to the target:
     * ADMIN002 fetches USER0002, types ARJUN and leaves with F3; the menu for administrators
     * arrives with no message and nothing of the form, and option 01 opens the list of users
     * for ADMIN002, with USER0002 ARJUN KUMAR in row 7.
     */
    @TestTemplate
    void noExitChangesWhoIsSignedOn(ScreenTestContext screen) {
        openFormAs(screen, "ADMIN002");
        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.fillIn("FNAME", "ARJUN");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotOnScreen(screen, "ARJUN");
        choose(screen, "01");
        assertFirstListPage(screen, sampleUsersWith(USER0002.withFirstName("ARJUN")));
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }
}
