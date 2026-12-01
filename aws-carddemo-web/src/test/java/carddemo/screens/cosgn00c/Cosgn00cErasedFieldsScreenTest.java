package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * A user id typed and then emptied with Erase EOF, on a screen the program had sent with an
 * empty user id: the terminal sends the field with no content, the program receives LOW-VALUES
 * and the first blank check of PROCESS-ENTER-KEY answers 'Please enter User ID ...'. What was
 * typed before the erase is not received.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cErasedFieldsScreenTest extends Cosgn00cConversation {

    /**
     * A right user id typed on the first screen and erased again, with the right password
     * typed: 'Please enter User ID ...', the user id empty, nobody looked up or signed on.
     */
    @TestTemplate
    void aUserIdTypedThenErasedOnTheFirstScreenIsRefused(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        Keys.eraseEof(screen, "USERID");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The same with the password left untouched: the user id is asked for, never the password,
     * and the underscores the password field holds are not compared with anything.
     */
    @TestTemplate
    void aUserIdTypedThenErasedWithThePasswordUntouchedIsRefused(ScreenTestContext screen) {
        screen.fillIn("USERID", "ADMIN001");
        Keys.eraseEof(screen, "USERID");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * On the screen an invalid key left behind, which shows an empty user id again: a user id
     * typed and erased, with the right password typed, is no user id.
     */
    @TestTemplate
    void aUserIdTypedThenErasedAfterAnInvalidKeyIsRefused(ScreenTestContext screen) {
        screen.pressFunctionKey("F5");
        assertSignOnScreen(screen, "", INVALID_KEY);

        screen.fillIn("USERID", "USER0001");
        Keys.eraseEof(screen, "USERID");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * On the screen that asked for the user id, which shows it empty: a user id typed and
     * erased, with the right password typed, is asked for again.
     */
    @TestTemplate
    void aUserIdTypedThenErasedAfterTheUserIdWasAskedForIsRefused(ScreenTestContext screen) {
        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.fillIn("USERID", "USER0001");
        Keys.eraseEof(screen, "USERID");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * An erased user id is only an empty field: a user id typed into it afterward is received
     * as typed and, with the right password, looked up and signed on. Here the user id typed
     * after the erase is not on file and is refused under its own name.
     */
    @TestTemplate
    void aUserIdTypedAfterAnEraseIsReceivedAsTyped(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        Keys.eraseEof(screen, "USERID");
        screen.fillIn("USERID", "NOSUCH");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "NOSUCH", USER_NOT_FOUND);
    }
}
