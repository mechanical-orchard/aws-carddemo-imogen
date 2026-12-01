package carddemo.screens.cousr01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The five checks of the form (COUSR01C PROCESS-ENTER-KEY): each field must hold something that
 * is not spaces, in the order first name, last name, user id, password, user type; the first
 * field that fails is named in the message, the others are shown again as typed, and nothing
 * is written. A field counts as empty when it was never touched, when it holds only spaces,
 * and when what was typed into it was blanked out or erased again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cBlankFieldsScreenTest extends Cousr01cConversation {

    // ------------------------------------------------------------------ first name

    /**
     * The first name not touched, the other four fields filled: 'First Name can NOT be
     * empty...', the first name empty, the last name, the user id and the type shown as typed,
     * nothing written. The password is kept in its dark field: with the first name supplied
     * the user is added with it.
     */
    @TestTemplate
    void anUntouchedFirstNameIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, null, "SMITH", "NEWUSR01", "SECRET01", "U");

        screen.pressEnter();
        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /** Enter on the form as it arrived, nothing typed at all, asks for the first name. */
    @TestTemplate
    void enterWithNothingTypedAsksForTheFirstName(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, FIRST_NAME_EMPTY);
        assertNobodyAdded();
    }

    /**
     * A first name of spaces is no first name: one space typed, twenty spaces typed, and JOHN
     * typed and blanked out again are each refused with 'First Name can NOT be empty...', the
     * other four fields kept and nothing written.
     */
    @TestTemplate
    void aFirstNameOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, " ", "SMITH", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("FNAME", "                    ");
        screen.pressEnter();
        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("FNAME", "JOHN");
        screen.clearField("FNAME");
        screen.pressEnter();
        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded();
    }

    /**
     * A first name typed and erased again on the form as it arrived is no first name: 'First
     * Name can NOT be empty...', the other four fields kept, nothing written.
     */
    @TestTemplate
    void aFirstNameTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        Keys.eraseEof(screen, "FNAME");

        screen.pressEnter();

        assertForm(screen, new Shown("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded();
    }

    // ------------------------------------------------------------------ last name

    /**
     * The last name not touched, the other four fields filled: 'Last Name can NOT be empty...',
     * the last name empty, the first name, the user id and the type shown as typed, nothing
     * written. With the last name supplied the user is added with the password typed before.
     */
    @TestTemplate
    void anUntouchedLastNameIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", null, "NEWUSR01", "SECRET01", "U");

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("LNAME", "SMITH");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A last name of spaces is no last name: one space typed, twenty spaces typed, and SMITH
     * typed and blanked out again are each refused with 'Last Name can NOT be empty...', the
     * other four fields kept and nothing written.
     */
    @TestTemplate
    void aLastNameOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", " ", "NEWUSR01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("LNAME", "                    ");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded();

        screen.fillIn("LNAME", "SMITH");
        screen.clearField("LNAME");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded();
    }

    /**
     * A last name typed and erased again on the form as it arrived is no last name: 'Last Name
     * can NOT be empty...', the other four fields kept, nothing written.
     */
    @TestTemplate
    void aLastNameTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        Keys.eraseEof(screen, "LNAME");

        screen.pressEnter();

        assertForm(screen, new Shown("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded();
    }

    // ------------------------------------------------------------------ user id

    /**
     * The user id not touched, the other four fields filled: 'User ID can NOT be empty...', the
     * user id empty, the names and the type shown as typed, and no record with a key of spaces
     * written. With the user id supplied the user is added with the password typed before.
     */
    @TestTemplate
    void anUntouchedUserIdIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", null, "SECRET01", "U");

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNoRecord("");
        assertNobodyAdded();

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A user id of spaces is no user id: one space typed, eight spaces typed, and NEWUSR01
     * typed and blanked out again are each refused with 'User ID can NOT be empty...', the
     * other four fields kept and nothing written.
     */
    @TestTemplate
    void aUserIdOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", " ", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USERID", "        ");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USERID", "NEWUSR01");
        screen.clearField("USERID");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNoRecord("");
        assertNobodyAdded();
    }

    /**
     * A user id typed and erased again on the form as it arrived is no user id: 'User ID can
     * NOT be empty...', the other four fields kept, nothing written.
     */
    @TestTemplate
    void aUserIdTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        Keys.eraseEof(screen, "USERID");

        screen.pressEnter();

        assertForm(screen, new Shown("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNobodyAdded();
    }

    // ------------------------------------------------------------------ password

    /**
     * The password not touched, the other four fields filled: 'Password can NOT be empty...',
     * the names, the user id and the type shown as typed, nothing written. Enter again with
     * nothing touched gets the same answer; with a password typed the user is added with it.
     */
    @TestTemplate
    void anUntouchedPasswordIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", null, "U");

        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();

        screen.fillIn("PASSWD", "SECRET01");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A password of spaces is no password: one space typed, eight spaces typed, and SECRET01
     * typed and blanked out again are each refused with 'Password can NOT be empty...', the
     * other four fields kept; no user with a password of spaces is added.
     */
    @TestTemplate
    void aPasswordOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", " ", "U");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();

        screen.fillIn("PASSWD", "        ");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();

        screen.fillIn("PASSWD", "SECRET01");
        screen.clearField("PASSWD");
        screen.pressEnter();
        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNoRecord("NEWUSR01");
        assertNobodyAdded();
    }

    /**
     * A password typed and erased again on the form as it arrived is no password: 'Password can
     * NOT be empty...', the other four fields kept, nothing written.
     */
    @TestTemplate
    void aPasswordTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        Keys.eraseEof(screen, "PASSWD");

        screen.pressEnter();

        assertForm(screen, JOHN_SMITH, PASSWORD_EMPTY);
        assertNobodyAdded();
    }

    // ------------------------------------------------------------------ user type

    /**
     * The user type not touched, the other four fields filled: 'User Type can NOT be empty...',
     * the type empty, the names and the user id shown as typed, nothing written. With the type
     * supplied and nothing else touched the user is added with the password typed before.
     */
    @TestTemplate
    void anUntouchedUserTypeIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", null);

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A user type of a space is no user type: a space typed, and U typed and blanked out again,
     * are each refused with 'User Type can NOT be empty...', the other four fields kept and
     * nothing written.
     */
    @TestTemplate
    void aUserTypeOfASpaceIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", " ");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USRTYPE", "U");
        screen.clearField("USRTYPE");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNoRecord("NEWUSR01");
        assertNobodyAdded();
    }

    /**
     * A user type typed and erased again on the form as it arrived is no user type: 'User Type
     * can NOT be empty...', the other four fields kept, nothing written.
     */
    @TestTemplate
    void aUserTypeTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        Keys.eraseEof(screen, "USRTYPE");

        screen.pressEnter();

        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNobodyAdded();
    }

    // ------------------------------------------------------------------ the order of the checks

    /**
     * One message per Enter, in the order of the checks: with nothing typed the first name is
     * asked for; with it supplied the last name; then the user id; then the password; then the
     * user type; and with all five the user is added. At each step the fields typed so far are
     * shown again and nothing is written before the last.
     */
    @TestTemplate
    void theFieldsAreCheckedInTheOrderOfTheFormOneMessageAtATime(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, FIRST_NAME_EMPTY);

        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);

        screen.fillIn("LNAME", "SMITH");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", ""), USER_ID_EMPTY);

        screen.fillIn("USERID", "NEWUSR01");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), PASSWORD_EMPTY);

        screen.fillIn("PASSWD", "SECRET01");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNobodyAdded();

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("NEWUSR01");
    }

    /**
     * Only the first empty field is reported: with nothing but the user type typed the first
     * name is asked for and the type is kept; with the first name and the password supplied
     * the last name is asked for, not the user id; with the last name supplied and the type
     * blanked out the user id is asked for, not the type.
     */
    @TestTemplate
    void onlyTheFirstEmptyFieldIsReported(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();
        assertForm(screen, new Shown("", "", "", "U"), FIRST_NAME_EMPTY);

        screen.fillIn("FNAME", "JOHN");
        screen.fillIn("PASSWD", "SECRET01");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", "U"), LAST_NAME_EMPTY);

        screen.fillIn("LNAME", "SMITH");
        screen.clearField("USRTYPE");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "", ""), USER_ID_EMPTY);
        assertNobodyAdded();
    }
}
