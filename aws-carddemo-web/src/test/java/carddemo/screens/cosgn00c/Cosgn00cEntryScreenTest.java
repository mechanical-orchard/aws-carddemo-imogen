package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the sign-on screen is entered and what its page looks like in each state: the first
 * display, re-entry within the conversation, and arrival from the two menus (COSGN00C
 * MAIN-PARA, SEND-SIGNON-SCREEN, POPULATE-HEADER-INFO).
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cEntryScreenTest extends Cosgn00cConversation {

    /**
     * Started with no communication area, the program sends an empty form under its header:
     * transaction CC00, program COSGN00C, both titles, date 01/15/24, time 08:30:00, the region
     * names, no message, the user id and the password open for typing and nothing else.
     * Nothing was looked at to get here: no key, no input, no user record.
     */
    @TestTemplate
    void theFirstScreenIsAnEmptyFormUnderItsHeader(ScreenTestContext screen) {
        assertFirstScreen(screen);
    }

    /**
     * Enter on a screen whose fields hold nothing typed is handled by PROCESS-ENTER-KEY: the user
     * id is asked for and the user file is not read.
     */
    @TestTemplate
    void enterWithNothingTypedAsksForTheUserId(ScreenTestContext screen) {
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The program keeps nothing between two key presses: there is no count of attempts and no
     * lock-out. After three wrong passwords the right one signs on as on a first attempt.
     */
    @TestTemplate
    void threeWrongPasswordsDoNotLockTheUserOut(ScreenTestContext screen) {
        for (String wrong : new String[] {"WRONG001", "WRONG002", "WRONG003"}) {
            signOn(screen, "USER0001", wrong);
            assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
        }

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * F3 on the main menu transfers to the sign-on program without a communication area, so the
     * program shows its first screen although the key of the task is F3: an empty form with no
     * message, not the sign-off text. F3 pressed on that screen is then the sign-on screen's own
     * key and ends the conversation.
     */
    @TestTemplate
    void f3OnTheMainMenuShowsTheFirstSignOnScreenNotTheSignOffText(ScreenTestContext screen) {
        signOn(screen, "USER0001", "PASSWORD");
        assertMainMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstScreen(screen);

        screen.pressFunctionKey("F3");
        assertSignOffText(screen);
    }

    /**
     * F3 on the admin menu transfers to the sign-on program without a communication area: the
     * first screen again, with nothing kept from the administrator's sign-on. The password
     * field holds the map's underscores as on any first screen, so a user id typed alone is
     * looked up and its password is wrong.
     */
    @TestTemplate
    void f3OnTheAdminMenuShowsTheFirstSignOnScreen(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "PASSWORD");
        assertAdminMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstScreen(screen);

        screen.fillIn("USERID", "ADMIN001");
        screen.pressEnter();
        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);
    }

    /**
     * Whoever signs on after an administrator left through F3 gets the menu of their own type:
     * the regular user reaches the main menu, not the admin menu.
     */
    @TestTemplate
    void aRegularUserSigningOnAfterAnAdministratorLeftGetsTheMainMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "PASSWORD");
        assertAdminMenu(screen);
        screen.pressFunctionKey("F3");
        assertFirstScreen(screen);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * Header, protection and the dark password field are the same after every answer, and each
     * answer shows only the message of the key just pressed: user id missing, password missing,
     * wrong password, unknown user, invalid key, one after the other in one conversation.
     */
    @TestTemplate
    void everyAnswerHasTheSameHeaderAndProtectionAndOnlyItsOwnMessage(ScreenTestContext screen) {
        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "USER0001", "   ");
        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);

        signOn(screen, "USER0001", "WRONGPWD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        screen.pressFunctionKey("F9");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * No message marks a field. The program moves no attribute, color or highlight to the map,
     * so after each of its six messages (user id missing, password missing, wrong password,
     * unknown user, user file unreadable, invalid key) the user id and the password are the two
     * open fields of the first screen, nothing else can be typed into, and what is typed into
     * them next is taken as on a first screen. Only the message line says what was refused.
     */
    @TestTemplate
    void noMessageMarksAFieldBothStayAsOnTheFirstScreen(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "USER0001", "        ");
        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);

        signOn(screen, "USER0001", "WRONGPWD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        removeUserFile();
        signOn(screen, "USER0001", "PASSWORD");
        assertSignOnScreen(screen, "USER0001", UNABLE_TO_VERIFY);

        screen.pressFunctionKey("F5");
        assertSignOnScreen(screen, "", INVALID_KEY);
    }
}
