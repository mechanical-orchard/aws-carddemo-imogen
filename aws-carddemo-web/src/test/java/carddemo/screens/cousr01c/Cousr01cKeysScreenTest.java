package carddemo.screens.cousr01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the form (COUSR01C MAIN-PARA, EVALUATE EIBAID): Enter checks and adds, F3 leaves
 * for the menu for administrators, F4 blanks the form, and every other key, F12, Clear and the
 * PA keys included, is answered with 'Invalid key pressed. Please see below...' on the form.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cKeysScreenTest extends Cousr01cConversation {

    /**
     * Enter is answered by what the fields hold, whatever went before: after an add the fields
     * are blank, so Enter with nothing typed asks for the first name; after F4 likewise; with
     * the complete form typed again it adds the next user.
     */
    @TestTemplate
    void enterIsAnsweredByWhatTheFieldsHoldInEveryState(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        typeCompleteForm(screen);
        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        type(screen, "JANE", "DOE", "NEWUSR02", "OTHERPW1", "A");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertRecord("NEWUSR02", "JANE", "DOE", "OTHERPW1", "A");
        assertUsersOnFile("NEWUSR01", "NEWUSR02");
    }

    /**
     * F3 on the form as it arrived leads to the menu for administrators as an arrival shows it:
     * CA00 and COADM01C, the six option lines, nothing in OPTION, no message. The
     * administrator is still signed on: option 2 leads to the form again.
     */
    @TestTemplate
    void f3OnTheFreshFormLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyAdded();
        choose(screen, "02");
        assertFreshForm(screen);
    }

    /**
     * F3 uses nothing of the form: with the complete form typed and not sent it leaves for the
     * menu and adds nobody.
     */
    @TestTemplate
    void f3WithTheCompleteFormTypedAddsNobody(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNoRecord("NEWUSR01");
        assertNobodyAdded();
    }

    /**
     * F3 after 'Last Name can NOT be empty...' leaves for the menu, which shows no message;
     * nothing is checked again and nobody is added.
     */
    @TestTemplate
    void f3AfterARefusalLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", null, "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyAdded();
    }

    /**
     * F3 after 'User ID already exist...' leaves for the menu; the user on file is as it was.
     */
    @TestTemplate
    void f3AfterADuplicateLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0001", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyAdded();
    }

    /**
     * F3 after 'User NEWUSR01 has been added ...' leaves for the menu for administrators, not
     * for the user list and not for sign-on; the user stays as written.
     */
    @TestTemplate
    void f3AfterAnAddLeadsToTheAdminMenuAndTheUserStays(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * F3 after an invalid key leaves for the menu although the complete form is still on the
     * page; nobody is added.
     */
    @TestTemplate
    void f3AfterAnInvalidKeyLeadsToTheAdminMenu(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
        assertNobodyAdded();
    }

    /**
     * F4 with the complete form typed blanks the five fields and shows no message at all;
     * nothing is checked and nobody is added. Enter with nothing typed afterward asks for the
     * first name.
     */
    @TestTemplate
    void f4BlanksTheTypedFormAndAddsNobody(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNoRecord("NEWUSR01");
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
    }

    /** F4 on the form as it arrived, nothing typed, shows the same empty form with no message. */
    @TestTemplate
    void f4OnTheFreshFormShowsTheEmptyForm(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyAdded();
    }

    /**
     * F4 after 'User Type can NOT be empty...': the four values the refusal kept, the password
     * in the dark field among them, and the message are gone. The names, the id and the type
     * typed again without the password are then refused for the password: the one typed before
     * F4 is not sent again.
     */
    @TestTemplate
    void f4AfterARefusalDropsTheKeptValuesAndThePassword(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        type(screen, "JOHN", "SMITH", "NEWUSR01", null, "U");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();
    }

    /**
     * F4 after 'User ID already exist...': the values and the message are gone, and the
     * password is not sent again with the next Enter.
     */
    @TestTemplate
    void f4AfterADuplicateDropsTheKeptValuesAndThePassword(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0001", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        type(screen, "JOHN", "SMITH", "NEWUSR01", null, "U");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();
    }

    /**
     * F4 after an invalid key that kept the complete form: the values and the message are
     * gone, and the password is not sent again with the next Enter.
     */
    @TestTemplate
    void f4AfterAnInvalidKeyDropsTheKeptValuesAndThePassword(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressFunctionKey("F5");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        type(screen, "JOHN", "SMITH", "NEWUSR01", null, "U");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();
    }

    /**
     * F4 after a successful add: the message is gone, the form stays blank, and the user stays
     * on file as written; F4 undoes nothing.
     */
    @TestTemplate
    void f4AfterAnAddRemovesTheMessageAndKeepsTheUser(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F4");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * F1, F2 and F5 to F11 are each an invalid key: the form again with 'Invalid key pressed.
     * Please see below...', the complete form shown as typed, and nobody added although the
     * form was complete. The password stays in the dark field through all of them: Enter with
     * nothing touched then adds the user with the password typed at the start.
     */
    @TestTemplate
    void f1F2AndF5ToF11AreInvalidKeysThatKeepTheForm(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        for (int key : List.of(1, 2, 5, 6, 7, 8, 9, 10, 11)) {
            screen.pressFunctionKey("F" + key);
            assertForm(screen, JOHN_SMITH, INVALID_KEY);
            assertNobodyAdded();
        }

        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * F13 to F24 are each an invalid key as well: F15 is not F3 and does not leave, F16 is not
     * F4 and blanks nothing, F24 does not exit. The complete form is kept through all twelve
     * and Enter with nothing touched then adds the user.
     */
    @TestTemplate
    void f13ToF24AreInvalidKeysThatKeepTheForm(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        for (int key = 13; key <= 24; key++) {
            screen.pressFunctionKey("F" + key);
            assertForm(screen, JOHN_SMITH, INVALID_KEY);
            assertNobodyAdded();
        }

        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * An invalid key on the form as it arrived shows the invalid-key message over the empty
     * fields; Enter with nothing typed is then refused for itself.
     */
    @TestTemplate
    void anInvalidKeyOnTheFreshFormLeavesTheFieldsEmpty(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, INVALID_KEY);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
        assertNobodyAdded();
    }

    /**
     * F12 does not exit although the key legend of the map names it: on the form as it arrived
     * and with the complete form typed it is answered on the form with the invalid-key message,
     * the typed values kept and nobody added. The administrator is still signed on: F3 then
     * leads to the menu.
     */
    @TestTemplate
    void f12IsAnInvalidKeyAndDoesNotExit(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F12");
        assertForm(screen, BLANK, INVALID_KEY);

        typeCompleteForm(screen);
        screen.pressFunctionKey("F12");
        assertForm(screen, JOHN_SMITH, INVALID_KEY);
        assertNobodyAdded();

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * An invalid key after a refusal replaces the refusal and keeps what the page held: after
     * 'Last Name can NOT be empty...' with the first name JOHN, F5 shows the invalid-key message
     * with JOHN still in its field.
     */
    @TestTemplate
    void anInvalidKeyAfterARefusalReplacesTheMessageAndKeepsTheValues(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("JOHN", "", "", ""), INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * An invalid key after a successful add replaces the success message with the invalid-key
     * message over the blank form; the user stays as written.
     */
    @TestTemplate
    void anInvalidKeyAfterAnAddReplacesTheSuccessMessage(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, INVALID_KEY);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * An invalid key after 'User ID already exist...' replaces that message and keeps the five
     * values; the user on file is unchanged.
     */
    @TestTemplate
    void anInvalidKeyAfterADuplicateReplacesTheMessageAndKeepsTheValues(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "USER0001", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("JOHN", "SMITH", "USER0001", "U"), INVALID_KEY);
        assertNobodyAdded();
    }

    /**
     * Clear with the complete form typed: no field is sent, so the form comes back with the
     * invalid-key message and nothing in its fields, and nobody is added. Enter with nothing
     * typed afterward asks for the first name.
     */
    @TestTemplate
    void clearIsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
    }

    /**
     * Clear after 'User Type can NOT be empty...': the four values the refusal kept are gone,
     * the password in the dark field too. The names, the id and the type typed again without
     * the password are refused for the password.
     */
    @TestTemplate
    void clearAfterARefusalDropsTheKeptValuesAndThePassword(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);

        type(screen, "JOHN", "SMITH", "NEWUSR01", null, "U");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();
    }

    /**
     * PA1 with the complete form typed is answered as Clear is: the invalid-key message, the
     * five fields empty, nobody added. The conversation goes on: the complete form typed again
     * and sent with Enter adds the user.
     */
    @TestTemplate
    void pa1IsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        Keys.pa1(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();

        typeCompleteForm(screen);
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * PA2 with the complete form typed is answered the same way: the invalid-key message, the
     * five fields empty, nobody added; Enter with nothing typed afterward asks for the first
     * name, and F3 still leads to the menu.
     */
    @TestTemplate
    void pa2IsAnInvalidKeyAndEmptiesTheForm(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        Keys.pa2(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }
}
