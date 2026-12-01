package carddemo.screens.coadm01c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Coming back to the menu from the four user programs (COUSR00C to COUSR03C): each hands the
 * menu a communication area with the context of a first entry, so the menu is shown anew, with
 * no message and nothing in OPTION, the administrator still signed on. The key that left the
 * other program is not a key of the menu, and nothing the other program held comes with it.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cArrivalScreenTest extends Coadm01cConversation {

    /**
     * F3 on the user list comes back to the menu as a first entry: no message, OPTION empty
     * and not '01'. The F3 that left the list is not the menu's F3: the administrator is still
     * signed on and not at the sign-on screen.
     */
    @TestTemplate
    void backFromTheUserListTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        assertUserList(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * What the user list kept behind the common part of the communication area does not come
     * back with it: left from its second page, the list opens on its first page again when
     * option 1 is taken anew.
     */
    @TestTemplate
    void theListLeftOnItsSecondPageOpensOnItsFirstPageAgain(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        assertUserList(screen);
        screen.pressFunctionKey("F8");
        screen.assertScreenId("COUSR00C");
        shows(screen, "USRID01", "USER0009");
        shows(screen, "USRID04", "USER0012");
        shows(screen, "USRID05", "");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);
    }

    /**
     * F3 on User Add comes back to the menu as a first entry: no message, OPTION empty and not
     * '02'. Nothing typed into the add form comes with it, and the F3 adds no user: the user
     * file still holds its fourteen records and none for the id that was typed.
     */
    @TestTemplate
    void backFromUserAddTheMenuIsShownAnewAndNoUserIsAdded(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "02");
        assertUserAdd(screen);
        screen.fillIn("FNAME", "Typed");
        screen.fillIn("USERID", "NEWUSER1");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertEquals(14, DataDump.of(dataDir()).get("USRSEC").size(), "records in the user file");
        assertNull(userOnFile("NEWUSER1"), "F3 on User Add added the user");
    }

    /**
     * F3 on the empty update form comes back to the menu, because the form was entered from
     * it: the menu anew, with no message. Whatever User Update answered to its own F3 in the
     * same task is not seen.
     */
    @TestTemplate
    void backFromTheEmptyUpdateFormByF3(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        assertUserUpdate(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on User Update saves before it comes back: with USER0003 shown and the first name
     * overtyped, F3 leads to the menu anew, with no message of the update, and the record of
     * USER0003 carries the new first name and is otherwise what it was.
     */
    @TestTemplate
    void f3OnUserUpdateSavesTheChangeAndComesBackToTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        screen.fillIn("USRIDIN", "USER0003");
        screen.pressEnter();
        screen.assertScreenId("COUSR02C");
        shows(screen, "FNAME", "First3");
        screen.fillIn("FNAME", "Changed");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNotNull(userOnFile("USER0003"), "USER0003 is gone from the user file");
        assertEquals("Changed", userOnFile("USER0003").getFirstName().strip(), "first name on file");
        assertEquals("Last3", userOnFile("USER0003").getLastName().strip(), "last name on file");
        assertEquals("PASSWORD", userOnFile("USER0003").getPassword(), "password on file");
        assertEquals("U", userOnFile("USER0003").getType(), "type on file");
    }

    /**
     * F12 on User Update comes to the menu and saves nothing: with USER0003 shown and the
     * first name overtyped, F12 leads to the menu anew and the record keeps its first name.
     */
    @TestTemplate
    void f12OnUserUpdateComesBackWithoutSaving(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        screen.fillIn("USRIDIN", "USER0003");
        screen.pressEnter();
        screen.assertScreenId("COUSR02C");
        shows(screen, "FNAME", "First3");
        screen.fillIn("FNAME", "Changed");

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertEquals("First3", userOnFile("USER0003").getFirstName().strip(), "first name on file");
    }

    /** F12 on the empty update form comes to the menu anew, with no message. */
    @TestTemplate
    void backFromTheEmptyUpdateFormByF12(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "03");
        assertUserUpdate(screen);

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
    }

    /**
     * F12 on User Update comes to the menu whoever called it: reached from the user list with
     * 'U' against USER0002, it leads to the menu, not back to the list. The user selected on
     * the list is not kept: option 3 afterward shows the empty update form.
     */
    @TestTemplate
    void f12OnUserUpdateReachedFromTheListComesToTheMenuNotTheList(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        assertUserList(screen);
        screen.fillIn("SEL0004", "U");
        screen.pressEnter();
        screen.assertScreenId("COUSR02C");
        shows(screen, "USRIDIN", "USER0002");
        shows(screen, "FNAME", "First2");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        choose(screen, "03");
        assertUserUpdate(screen);
    }

    /**
     * F3 on the empty delete form comes back to the menu, because the form was entered from
     * it: the menu anew, with no message, OPTION empty and not '04'.
     */
    @TestTemplate
    void backFromTheEmptyDeleteFormByF3(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "04");
        assertUserDelete(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on User Delete deletes nothing: with USER0004 shown, F3 leads to the menu anew and
     * USER0004 is still on file, its record what it was.
     */
    @TestTemplate
    void f3OnUserDeleteWithAUserShownDeletesNothing(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "04");
        screen.fillIn("USRIDIN", "USER0004");
        screen.pressEnter();
        screen.assertScreenId("COUSR03C");
        shows(screen, "FNAME", "First4");

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertEquals(14, DataDump.of(dataDir()).get("USRSEC").size(), "records in the user file");
        assertEquals("First4", userOnFile("USER0004").getFirstName().strip(), "USER0004 on file");
    }

    /**
     * F12 on User Delete comes to the menu and deletes nothing: from the empty form, and with
     * USER0004 shown, the menu is shown anew and the user file keeps its fourteen records.
     */
    @TestTemplate
    void f12OnUserDeleteComesBackAndDeletesNothing(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "04");
        assertUserDelete(screen);
        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);

        choose(screen, "04");
        screen.fillIn("USRIDIN", "USER0004");
        screen.pressEnter();
        screen.assertScreenId("COUSR03C");
        shows(screen, "FNAME", "First4");

        screen.pressFunctionKey("F12");

        assertFreshMenu(screen);
        assertEquals(14, DataDump.of(dataDir()).get("USRSEC").size(), "records in the user file");
        assertNotNull(userOnFile("USER0004"), "F12 on User Delete deleted the user");
    }

    /**
     * F12 on User Delete comes to the menu whoever called it: reached from the user list with
     * 'D' against USER0003, it leads to the menu, not back to the list, and deletes nothing.
     * The user selected on the list is not kept: option 4 afterward shows the empty delete
     * form.
     */
    @TestTemplate
    void f12OnUserDeleteReachedFromTheListComesToTheMenuNotTheList(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        assertUserList(screen);
        screen.fillIn("SEL0005", "D");
        screen.pressEnter();
        screen.assertScreenId("COUSR03C");
        shows(screen, "USRIDIN", "USER0003");
        shows(screen, "FNAME", "First3");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        assertNotNull(userOnFile("USER0003"), "F12 on User Delete deleted the user");

        choose(screen, "04");
        assertUserDelete(screen);
    }

    /**
     * An arrival shows nothing of what the menu showed before: after a refused 07 and option 2
     * typed over it, F3 on User Add leads to the menu with no message and an empty OPTION,
     * neither '07' nor '02'.
     */
    @TestTemplate
    void anArrivalShowsNeitherTheEarlierMessageNorTheOptionTyped(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);
        choose(screen, "02");
        assertUserAdd(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * The menu never returns to the program that handed over to it: back from the user list,
     * F3 on the menu leads to the first sign-on screen, not to the list and not to the menu
     * again.
     */
    @TestTemplate
    void f3OnTheMenuAfterComingBackFromTheListLeadsToSignOn(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "01");
        assertUserList(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /**
     * The administrator stays signed on across every transfer and return: each of the four
     * options is taken and left with F3 in turn, the menu is shown anew each time, and the
     * first option still leads to the user list at the end.
     */
    @TestTemplate
    void theAdministratorStaysSignedOnAcrossEveryTransferAndReturn(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        for (int option = 1; option <= 4; option++) {
            choose(screen, "0" + option);
            assertTargetOf(screen, option);

            screen.pressFunctionKey("F3");
            assertFreshMenu(screen);
        }

        choose(screen, "01");
        assertUserList(screen);
    }
}
