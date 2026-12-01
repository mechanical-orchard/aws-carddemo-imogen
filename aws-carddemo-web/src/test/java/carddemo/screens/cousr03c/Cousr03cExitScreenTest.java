package carddemo.screens.cousr03c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the form leads and what it hands over (COUSR03C RETURN-TO-PREV-SCREEN and the RETURN at
 * the end of MAIN-PARA): F12 always to the menu for administrators, F3 to the program that
 * called, each arriving fresh with nothing of the form; every other answer stays in the
 * conversation of the form, and none changes who is signed on.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cExitScreenTest extends Cousr03cConversation {

    /**
     * F12 hands the menu for administrators a fresh start: CA00, nothing in the option field, no
     * message, nothing of the user shown on the form. The administrator is signed on as before:
     * option 04 leads to the empty form again.
     */
    @TestTemplate
    void f12HandsTheAdminMenuAFreshStartAndTheFormIsReachedAgain(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        assertNotOnScreen(screen, "USER0002");
        assertNotOnScreen(screen, "AJITH");

        choose(screen, "04");
        assertFreshForm(screen);
        assertNobodyDeleted();
    }

    /**
     * F3 on a form reached from the menu hands the menu a fresh start too, with the administrator
     * still signed on: option 04 leads to the empty form again, and F3 from there once more to the
     * menu.
     */
    @TestTemplate
    void f3HandsTheAdminMenuAFreshStartAndTheFormIsReachedAgain(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNotOnScreen(screen, "USER0002");

        choose(screen, "04");
        assertFreshForm(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * After F3 the menu works for the same administrator: option 01 opens the list of users, with
     * USER0002, who was only looked at, still in row 7.
     */
    @TestTemplate
    void f3ReturnsToAMenuThatOpensTheListWithTheUserStillOnIt(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        choose(screen, "01");

        assertFirstListPage(screen, SAMPLE_IDS);
        shows(screen, "USRID07", "USER0002");
        assertNobodyDeleted();
    }

    /**
     * F3 on a form reached from the list hands the list a fresh start: page 1 from the first user,
     * every selection field empty and the search id empty, although the list had held USER0003 as
     * search id and D in row 7 when the selection was made.
     */
    @TestTemplate
    void f3ReturnsToTheListEnteredAnewWhateverTheListHeld(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0003");
        select(screen, 7, "D");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        screen.pressFunctionKey("F3");

        assertFirstListPage(screen, SAMPLE_IDS);
        assertNobodyDeleted();
    }

    /**
     * Every answer that shows the form keeps the conversation of the form: an invalid key, F4, a
     * fetch, a delete and a refusal are each a page of COUSR03C with CU03 in the header, and the
     * administrator stays signed on: F12 afterward leads to the menu, whose option 04 opens the form
     * again.
     */
    @TestTemplate
    void everyAnswerOfTheFormKeepsTheConversationAndTheSignOn(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0003_DELETED);
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertFreshForm(screen);
        assertSampleUsersWithout("USER0003");
    }

    /**
     * No answer changes who is signed on, and nothing of the form reaches the menu: ADMIN002 fetches
     * and deletes USER0002, goes back with F3 to a menu that shows no id, no name and no message, and
     * is still an administrator there: option 04 opens the empty form.
     */
    @TestTemplate
    void theAdministratorIsStillSignedOnAfterADeleteAndNothingOfTheFormReachesTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);
        choose(screen, "04");
        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNotOnScreen(screen, "USER0002");
        assertNotOnScreen(screen, "has been deleted");

        choose(screen, "04");
        assertFreshForm(screen);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * After a delete and F3 the list of users opens for the same administrator, ADMIN002, without the
     * deleted user: nine rows, USER0003 in row 7.
     */
    @TestTemplate
    void theListOpensForTheSameAdministratorWithoutTheDeletedUser(ScreenTestContext screen) {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);
        choose(screen, "04");
        fetch(screen, "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        choose(screen, "01");

        assertFirstListPage(screen, List.of("ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005",
                "USER0001", "USER0003", "USER0004", "USER0005"));
    }

    /**
     * Which caller F3 returns to is remembered as it arrived, and no key of the form changes it. On a
     * form reached from the menu: F4, a fetch, a delete, an invalid key and Clear, and at last F3
     * leads to the menu.
     */
    @TestTemplate
    void theWayBackToTheMenuIsRememberedThroughEveryKeyOfTheForm(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0003_DELETED);
        screen.pressFunctionKey("F9");
        assertForm(screen, BLANK, INVALID_KEY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertSampleUsersWithout("USER0003");
    }

    /**
     * The same keys on a form reached from the list end on the list: from the list with USER0002,
     * then F4, USER0003 typed and fetched, F5, F9, Clear and at last F3: the list, now without
     * USER0003, although the user deleted was typed in and not selected.
     */
    @TestTemplate
    void theWayBackToTheListIsRememberedThroughEveryKeyOfTheForm(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0003_DELETED);
        screen.pressFunctionKey("F9");
        assertForm(screen, BLANK, INVALID_KEY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressFunctionKey("F3");
        assertFirstListPage(screen, List.of("ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005",
                "USER0001", "USER0002", "USER0004", "USER0005"));
        assertSampleUsersWithout("USER0003");
    }
}
