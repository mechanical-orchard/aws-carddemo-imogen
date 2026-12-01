package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the sign-on screen shows when another program is started with nobody signed on and
 * transfers to COSGN00C at once. The two menus transfer without a communication area, so the
 * sign-on program sends its first screen (MAIN-PARA, EIBCALEN = 0). The nine other programs
 * transfer with one, so the sign-on program runs the arm of the key of the task although it has
 * sent no screen yet: started with Enter, PROCESS-ENTER-KEY finds no user id. In every case the
 * screen is the sign-on screen under its own names, the caller's screen never appears, and the
 * next key belongs to the sign-on conversation.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cArrivalScreenTest extends Cosgn00cConversation {

    /**
     * The main menu started with nobody signed on (transaction CM00) hands over nothing: the
     * first sign-on screen under transaction CC00 and program COSGN00C, an empty user id and no
     * message. Enter with nothing typed is then the sign-on screen's own Enter and asks for the
     * user id.
     */
    @StartAt("CM00")
    @TestTemplate
    void theMainMenuStartedWithNobodySignedOnShowsTheFirstSignOnScreen(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * On the screen the main menu's start led to, a regular user signs on as on any first screen
     * and reaches the main menu.
     */
    @StartAt("CM00")
    @TestTemplate
    void aUserSignsOnFromTheScreenTheMainMenuLedTo(ScreenTestContext screen) {
        assertFirstScreen(screen);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * The admin menu started with nobody signed on (transaction CA00) hands over nothing: the
     * first sign-on screen under CC00 and COSGN00C with no message. Its password field holds the
     * map's underscores as on any first screen, so the administrator's user id typed alone
     * meets a wrong password.
     */
    @StartAt("CA00")
    @TestTemplate
    void theAdminMenuStartedWithNobodySignedOnShowsTheFirstSignOnScreen(ScreenTestContext screen) {
        assertFirstScreen(screen);

        screen.fillIn("USERID", "ADMIN001");
        screen.pressEnter();

        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);
    }

    /**
     * On the screen the admin menu's start led to, an administrator signs on and reaches the
     * admin menu.
     */
    @StartAt("CA00")
    @TestTemplate
    void anAdministratorSignsOnFromTheScreenTheAdminMenuLedTo(ScreenTestContext screen) {
        assertFirstScreen(screen);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }

    /**
     * The user list started with nobody signed on (transaction CU00) hands over a communication
     * area: the sign-on screen arrives already showing 'Please enter User ID ...', under CC00
     * and COSGN00C, with an empty user id. Enter with nothing typed gives the same answer again.
     */
    @StartAt("CU00")
    @TestTemplate
    void theUserListStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * Nothing leads back to the program that handed over: an administrator who signs on from the
     * screen the user list's start led to is on the admin menu, not on the user list.
     */
    @StartAt("CU00")
    @TestTemplate
    void anAdministratorSigningOnAfterTheUserListHandedOverGetsTheAdminMenu(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }

    /**
     * The user-add screen started with nobody signed on (CU01): the sign-on screen with 'Please
     * enter User ID ...'. The password field of that screen holds the map's underscores, so a
     * user id typed alone is looked up and its password is wrong.
     */
    @StartAt("CU01")
    @TestTemplate
    void theUserAddScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * The user-update screen started with nobody signed on (CU02): the sign-on screen with
     * 'Please enter User ID ...'. F3 on it is F3 in a conversation that began with a
     * communication area: the sign-off text.
     */
    @StartAt("CU02")
    @TestTemplate
    void theUserUpdateScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The user-delete screen started with nobody signed on (CU03): the sign-on screen with
     * 'Please enter User ID ...'. F5 on it replaces that message with the invalid-key message,
     * and Enter after it asks for the user id again.
     */
    @StartAt("CU03")
    @TestTemplate
    void theUserDeleteScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.pressFunctionKey("F5");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The transaction list started with nobody signed on (CT00): the sign-on screen with 'Please
     * enter User ID ...'. Clear on it is neither Enter nor F3: the invalid-key message on the
     * whole screen sent again.
     */
    @StartAt("CT00")
    @TestTemplate
    void theTransactionListStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        Keys.clear(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * A regular user who signs on from the screen the transaction list's start led to is on the
     * main menu, not on the transaction list.
     */
    @StartAt("CT00")
    @TestTemplate
    void aUserSigningOnAfterTheTransactionListHandedOverGetsTheMainMenu(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * The transaction-view screen started with nobody signed on (CT01): the sign-on screen with
     * 'Please enter User ID ...'. PA1 on it, with a right user id and password typed, gets the
     * invalid-key message and shows nothing of what was typed.
     */
    @StartAt("CT01")
    @TestTemplate
    void theTransactionViewScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        Keys.pa1(screen);

        assertSignOnScreen(screen, "", INVALID_KEY);
    }

    /**
     * The transaction-add screen started with nobody signed on (CT02): the sign-on screen with
     * 'Please enter User ID ...'. F3 receives nothing here either: with a right user id and
     * password typed it sends the sign-off text and signs nobody on.
     */
    @StartAt("CT02")
    @TestTemplate
    void theTransactionAddScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The bill-payment screen started with nobody signed on (CB00): the sign-on screen with
     * 'Please enter User ID ...'. The conversation is the sign-on program's from there: an
     * unknown user id is looked up and refused, and kept on the screen.
     */
    @StartAt("CB00")
    @TestTemplate
    void theBillPaymentScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "NOSUCHID", "PASSWORD");

        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);
    }

    /**
     * The reports screen started with nobody signed on (CR00): the sign-on screen with 'Please
     * enter User ID ...'. A user id with a password of spaces typed on it is then asked for the
     * password.
     */
    @StartAt("CR00")
    @TestTemplate
    void theReportsScreenStartedWithNobodySignedOnAsksForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "USER0001", "   ");

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }
}
