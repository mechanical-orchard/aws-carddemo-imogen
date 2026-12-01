package carddemo.screens.cosgn00c;

import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the sign-on program answers when one of the nine programs that hand over a communication
 * area is started, with nobody signed on, by another first key than Enter. Each of them tests
 * for a missing communication area before it looks at the key and transfers to COSGN00C at
 * once; COSGN00C then runs the arm of the key of the task although it has sent no screen yet
 * (MAIN-PARA, EVALUATE EIBAID). Started with F3 the first and only answer is the sign-off text;
 * started with any other key it is the sign-on screen with the invalid-key message, from which
 * the conversation goes on as the sign-on program's own.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cFirstKeyScreenTest extends Cosgn00cConversation {

    /**
     * The sign-off text as the first thing shown, and nothing of the program whose transaction
     * was started.
     */
    private static void assertOnlyTheSignOffText(ScreenTestContext screen, String startedProgram) {
        assertSignOffText(screen);
        List<String> lines = screen.getEngine().readScreenLines();
        assertTrue(lines.stream().noneMatch(line -> line.contains(startedProgram)),
                "the screen of " + startedProgram + " is shown: " + lines);
    }

    /**
     * The user list's transaction (CU00) started with F3: the sign-off text 'Thank you for using
     * CardDemo application...' and no sign-on screen at all.
     */
    @StartAt(value = "CU00", key = "F3")
    @TestTemplate
    void theUserListStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COUSR00C");
    }

    /** The user-add screen's transaction (CU01) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CU01", key = "F3")
    @TestTemplate
    void theUserAddScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COUSR01C");
    }

    /** The user-update screen's transaction (CU02) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CU02", key = "F3")
    @TestTemplate
    void theUserUpdateScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COUSR02C");
    }

    /** The user-delete screen's transaction (CU03) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CU03", key = "F3")
    @TestTemplate
    void theUserDeleteScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COUSR03C");
    }

    /** The transaction list's transaction (CT00) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CT00", key = "F3")
    @TestTemplate
    void theTransactionListStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COTRN00C");
    }

    /** The transaction-view screen's transaction (CT01) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CT01", key = "F3")
    @TestTemplate
    void theTransactionViewScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COTRN01C");
    }

    /** The transaction-add screen's transaction (CT02) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CT02", key = "F3")
    @TestTemplate
    void theTransactionAddScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COTRN02C");
    }

    /** The bill-payment screen's transaction (CB00) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CB00", key = "F3")
    @TestTemplate
    void theBillPaymentScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "COBIL00C");
    }

    /** The reports screen's transaction (CR00) started with F3: the sign-off text, no sign-on screen. */
    @StartAt(value = "CR00", key = "F3")
    @TestTemplate
    void theReportsScreenStartedWithF3ShowsTheSignOffTextAndNoSignOnScreen(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen, "CORPT00C");
    }

    /**
     * The user list's transaction (CU00) started with F5: the first screen shown is the sign-on
     * screen under CC00 and COSGN00C with 'Invalid key pressed. Please see below...', not
     * 'Please enter User ID ...'. Enter with nothing typed is then the sign-on screen's own
     * Enter and asks for the user id.
     */
    @StartAt(value = "CU00", key = "F5")
    @TestTemplate
    void theUserListStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * An administrator who signs on from the screen the user list's start with F5 led to is on
     * the admin menu, not on the user list.
     */
    @StartAt(value = "CU00", key = "F5")
    @TestTemplate
    void anAdministratorSigningOnAfterTheUserListWasStartedWithF5GetsTheAdminMenu(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }

    /**
     * The user-add screen's transaction (CU01) started with Clear: the sign-on screen with the
     * invalid-key message. Its password field holds the map's underscores, so a user id typed
     * alone is looked up and its password is wrong.
     */
    @StartAt(value = "CU01", key = "CLEAR")
    @TestTemplate
    void theUserAddScreenStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * The user-update screen's transaction (CU02) started with PA1: the sign-on screen with the
     * invalid-key message. F3 on it ends the conversation with the sign-off text.
     */
    @StartAt(value = "CU02", key = "PA1")
    @TestTemplate
    void theUserUpdateScreenStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The user-delete screen's transaction (CU03) started with PA2: the sign-on screen with the
     * invalid-key message. A user id that is not on file, typed with a password, is then looked
     * up, refused and kept on the screen.
     */
    @StartAt(value = "CU03", key = "PA2")
    @TestTemplate
    void theUserDeleteScreenStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "NOSUCHID", "PASSWORD");

        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);
    }

    /**
     * The transaction list's transaction (CT00) started with F1: the sign-on screen with the
     * invalid-key message. A user id with a password of spaces typed on it is asked for the
     * password.
     */
    @StartAt(value = "CT00", key = "F1")
    @TestTemplate
    void theTransactionListStartedWithF1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "USER0001", "   ");

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * The transaction-view screen's transaction (CT01) started with F24, the last function key:
     * the sign-on screen with the invalid-key message. A wrong password typed on it is refused
     * and the user id kept.
     */
    @StartAt(value = "CT01", key = "F24")
    @TestTemplate
    void theTransactionViewScreenStartedWithF24ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "USER0001", "WRONGPWD");

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * The transaction-add screen's transaction (CT02) started with F12: the sign-on screen with
     * the invalid-key message. F3 receives nothing: with a right user id and password typed it
     * sends the sign-off text and signs nobody on.
     */
    @StartAt(value = "CT02", key = "F12")
    @TestTemplate
    void theTransactionAddScreenStartedWithF12ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F3");

        assertSignOffText(screen);
    }

    /**
     * The bill-payment screen's transaction (CB00) started with F13: the sign-on screen with the
     * invalid-key message. The same key pressed again on that screen gets the same answer, and
     * Enter after it asks for the user id.
     */
    @StartAt(value = "CB00", key = "F13")
    @TestTemplate
    void theBillPaymentScreenStartedWithF13ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F13");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * A regular user who signs on from the screen the bill-payment screen's start with F5 led to
     * is on the main menu, not on the bill-payment screen.
     */
    @StartAt(value = "CB00", key = "F5")
    @TestTemplate
    void aUserSigningOnAfterTheBillPaymentScreenWasStartedWithF5GetsTheMainMenu(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * The reports screen's transaction (CR00) started with F4: the sign-on screen with the
     * invalid-key message. Clear on it, with a right user id and password typed, sends the whole
     * screen again with the same message and nothing of what was typed, so Enter then finds no
     * user id.
     */
    @StartAt(value = "CR00", key = "F4")
    @TestTemplate
    void theReportsScreenStartedWithF4ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        Keys.clear(screen);
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }
}
