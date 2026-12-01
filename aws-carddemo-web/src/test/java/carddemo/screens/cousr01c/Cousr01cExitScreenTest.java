package carddemo.screens.cousr01c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the form leads and what an add means for the rest of the application (COUSR01C
 * RETURN-TO-PREV-SCREEN and the record WRITE-USER-SEC-FILE leaves behind): F3 always hands
 * over to the menu for administrators, which starts afresh with the same administrator signed
 * on; the user added can sign on at once with what was typed, lands by the type stored, and is
 * on the list of users.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cExitScreenTest extends Cousr01cConversation {

    /**
     * F3 hands the menu for administrators a fresh start: CA00 and COADM01C, nothing in OPTION,
     * no message, nothing of the form. The menu works at once: option 2 leads to the empty
     * form again, and from there F3 leads back once more.
     */
    @TestTemplate
    void f3HandsTheAdminMenuAFreshStartAndTheFormIsReachedAgain(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", null);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertFreshForm(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNobodyAdded();
    }

    /**
     * The menu reached by F3 answers its own keys again: a number that is no option is refused
     * by the menu, and option 2 after that leads to the empty form.
     */
    @TestTemplate
    void theMenuReachedByF3AnswersItsOwnKeys(ScreenTestContext screen) {
        openForm(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "09");
        screen.assertScreenId("COADM01C");
        shows(screen, "ERRMSG", "Please enter a valid option number...");

        choose(screen, "02");
        assertFreshForm(screen);
    }

    /**
     * After an add the form stays; it is F3 that leaves, and it leaves for the menu for
     * administrators, not for the list of users and not for the sign-on screen.
     */
    @TestTemplate
    void afterAnAddTheFormStaysAndF3LeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * The signed-on user is not changed by an add: the administrator who added a regular user
     * is on the menu for administrators after F3, not on the main menu a regular user gets, and
     * reaches the form again by option 2.
     */
    @TestTemplate
    void theAdministratorIsStillAnAdministratorAfterAddingARegularUser(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertFreshForm(screen);
        type(screen, "JANE", "DOE", "NEWUSR02", "OTHERPW1", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        assertUsersOnFile("NEWUSR01", "NEWUSR02");
    }

    /**
     * A regular user added here can sign on at once with the id and the password typed, and
     * arrives on the main menu.
     */
    @TestTemplate
    void aRegularUserAddedSignsOnAndArrivesOnTheMainMenu(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "NEWUSR01", "SECRET01");

        assertFreshMainMenu(screen);
    }

    /**
     * An administrator added here can sign on at once and arrives on the menu for
     * administrators, from which the form is reached again.
     */
    @TestTemplate
    void anAdministratorAddedSignsOnAndArrivesOnTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JANE", "DOE", "ADMIN006", "PASSW0RD", "A");
        screen.pressEnter();
        assertForm(screen, BLANK, "User ADMIN006 has been added ...");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "ADMIN006", "PASSW0RD");

        assertFreshMenu(screen);
        choose(screen, "02");
        assertFreshForm(screen);
    }

    /**
     * The password stored is the one typed and no other: the user added with SECRET01 is
     * refused at sign-on with another password, 'Wrong Password. Try again ...'.
     */
    @TestTemplate
    void theUserAddedIsRefusedWithAnotherPassword(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        screen.pressFunctionKey("F3");
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "NEWUSR01", "WRONG");

        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", "Wrong Password. Try again ...");
    }

    /**
     * A user added with a type that is neither A nor U signs on and gets the main menu, as a
     * regular user does: with type X, and with a lower-case a.
     */
    @TestTemplate
    void aUserOfAnotherTypeSignsOnAsARegularUser(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR02", "SECRET01", "X");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        type(screen, "JANE", "DOE", "NEWUSR03", "SECRET01", "a");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR03 has been added ...");
        screen.pressFunctionKey("F3");
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "NEWUSR02", "SECRET01");
        assertFreshMainMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
        signOn(screen, "NEWUSR03", "SECRET01");
        assertFreshMainMenu(screen);
    }

    /**
     * A user id stored with lower-case letters cannot sign on: the sign-on screen puts what is
     * typed in upper case and finds no user NEWUSR01, 'User not found. Try again ...'.
     */
    @TestTemplate
    void aUserAddedWithALowerCaseIdCannotSignOn(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NewUsr01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NewUsr01 has been added ...");
        screen.pressFunctionKey("F3");
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "NewUsr01", "SECRET01");

        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", "User not found. Try again ...");
    }

    /**
     * A password stored with lower-case letters never matches: the sign-on screen puts the
     * typed password in upper case before it compares, 'Wrong Password. Try again ...'.
     */
    @TestTemplate
    void aUserAddedWithALowerCasePasswordCannotSignOn(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR07", "Pa$$w0rd", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR07 has been added ...");
        screen.pressFunctionKey("F3");
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "NEWUSR07", "Pa$$w0rd");

        screen.assertScreenId("COSGN00C");
        shows(screen, "ERRMSG", "Wrong Password. Try again ...");
    }

    /**
     * The user added is on the list of users, in key order, with what was typed: ADMIN006 JOHN
     * SMITH of type A stands in the sixth row, between ADMIN005 and USER0001; the password is
     * shown nowhere; and USER0005 has moved to a second page.
     */
    @TestTemplate
    void theUserAddedIsOnTheListOfUsers(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "ADMIN006", "SECRET01", "A");
        screen.pressEnter();
        assertForm(screen, BLANK, "User ADMIN006 has been added ...");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "01");

        screen.assertScreenId("COUSR00C");
        shows(screen, "TRNNAME", "CU00");
        shows(screen, "USRID05", "ADMIN005");
        shows(screen, "USRID06", "ADMIN006");
        shows(screen, "FNAME06", "JOHN");
        shows(screen, "LNAME06", "SMITH");
        shows(screen, "UTYPE06", "A");
        shows(screen, "USRID07", "USER0001");
        shows(screen, "USRID10", "USER0004");
        assertNotOnScreen(screen, "SECRET01");

        screen.pressFunctionKey("F8");
        screen.assertScreenId("COUSR00C");
        shows(screen, "USRID01", "USER0005");
        shows(screen, "USRID02", "");
    }
}
