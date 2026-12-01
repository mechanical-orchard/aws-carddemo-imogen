package carddemo.screens.cousr02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The checks for blank fields (COUSR02C PROCESS-ENTER-KEY and UPDATE-USER-INFO): Enter asks for
 * the user id and for nothing else; F5 asks for the user id, the first name, the last name, the
 * password and the user type, in that order, and names only the first that is blank. A field is
 * blank when nothing was typed into it, when it holds spaces, and when it was typed and blanked
 * again. A refusal reads no record, writes none and changes no field of the page.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cBlankFieldsScreenTest extends Cousr02cConversation {

    private static final Shown ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");

    // ------------------------------------------------------------------ Enter: the user id

    /**
     * Enter on the empty form: 'User ID can NOT be empty...' over five empty fields; nothing is
     * read.
     */
    @TestTemplate
    void enterOnTheEmptyFormAsksForTheUserId(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * Enter without a user id blanks nothing: JOHN, SMITH and U typed beside the password
     * SECRET01 are shown again under 'User ID can NOT be empty...', the user id empty. The
     * password is still in the dark field: with USER0002 typed in the user id, F5 saves all four
     * values to that user.
     */
    @TestTemplate
    void enterWithoutAUserIdKeepsTheOtherFields(ScreenTestContext screen) {
        openForm(screen);
        type(screen, null, "JOHN", "SMITH", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, new Shown("", "JOHN", "SMITH", "U"), USER_ID_EMPTY);
        assertNotOnScreen(screen, "SECRET01");
        assertNothingWritten();

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "JOHN", "SMITH", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "JOHN", "SMITH", "SECRET01", "U"));
    }

    /**
     * A user id of spaces is no user id for Enter: one space typed, and eight, are each refused
     * with 'User ID can NOT be empty...', the field blank, nobody fetched.
     */
    @TestTemplate
    void enterWithSpacesInTheUserIdIsRefused(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("USRIDIN", " ");
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        screen.fillIn("USRIDIN", "        ");
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * A user id typed and overtyped with spaces again, on a page that was sent with the field
     * empty, is no user id: Enter is refused and USER0002 is not fetched.
     */
    @TestTemplate
    void enterWithAUserIdTypedAndOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        screen.clearField("USRIDIN");

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNotOnScreen(screen, "AJITH");
        assertNothingWritten();
    }

    /**
     * A user id typed and erased again, on a page that was sent with the field empty, is no user
     * id: Enter is refused and USER0002 is not fetched.
     */
    @TestTemplate
    void enterWithAUserIdTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        Keys.eraseEof(screen, "USRIDIN");

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNotOnScreen(screen, "AJITH");
        assertNothingWritten();
    }

    /**
     * The id of a fetched user overtyped with spaces: Enter is refused with 'User ID can NOT be
     * empty...', and the refusal blanks nothing: AJITH, KUMAR and U are still shown beside the
     * empty id, and the fetched password is still in the dark field, so USER0002 typed again
     * and F5 find nothing to change.
     */
    @TestTemplate
    void enterWithAFetchedUserIdOvertypedWithSpacesIsRefusedAndBlanksNothing(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.clearField("USRIDIN");

        screen.pressEnter();

        assertForm(screen, AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        assertNothingWritten();

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * Enter checks the user id and nothing else: with USER0002 typed, the first name and the
     * password left empty, ZZZ as last name and 9 as type, there is no refusal; the user is
     * fetched and the four fields show the record.
     */
    @TestTemplate
    void enterChecksTheUserIdAndNothingElse(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", null, "ZZZ", null, "9");

        screen.pressEnter();

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5: the user id

    /**
     * F5 on the empty form asks for the user id first: 'User ID can NOT be empty...' over five
     * empty fields, nothing read.
     */
    @TestTemplate
    void f5OnTheEmptyFormAsksForTheUserId(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * F5 without a user id keeps the other fields and writes nothing: JOHN, SMITH and U are
     * shown again under 'User ID can NOT be empty...', and the password SECRET01 is still in the
     * dark field: with USER0003 typed, F5 saves all four values to that user.
     */
    @TestTemplate
    void f5WithoutAUserIdKeepsTheOtherFieldsAndWritesNothing(ScreenTestContext screen) {
        openForm(screen);
        type(screen, null, "JOHN", "SMITH", "SECRET01", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("", "JOHN", "SMITH", "U"), USER_ID_EMPTY);
        assertNothingWritten();

        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0003", "JOHN", "SMITH", "U"), USER0003_UPDATED);
        assertSampleUsersExcept(new Person("USER0003", "JOHN", "SMITH", "SECRET01", "U"));
    }

    /**
     * A user id of spaces is no user id for F5: with the four other fields typed, one space and
     * eight spaces in the user id are each refused with 'User ID can NOT be empty...'.
     */
    @TestTemplate
    void f5WithSpacesInTheUserIdIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, " ", "JOHN", "SMITH", "SECRET01", "U");

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "JOHN", "SMITH", "U"), USER_ID_EMPTY);

        screen.fillIn("USRIDIN", "        ");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "JOHN", "SMITH", "U"), USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * The id of a fetched user overtyped with spaces: F5 is refused with 'User ID can NOT be
     * empty...'; ARJUN, typed before, is shown beside KUMAR and U, and USER0002, whom the page
     * showed, is not written.
     */
    @TestTemplate
    void f5WithAFetchedUserIdOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("USRIDIN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withId(""), USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * A user id typed and overtyped with spaces again on the empty form, with the four other
     * fields typed: F5 is refused with 'User ID can NOT be empty...', the four fields as typed.
     */
    @TestTemplate
    void f5WithAUserIdTypedAndOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "ARJUN", "KUMAR", "PASSWORD", "U");
        screen.clearField("USRIDIN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withId(""), USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * A user id typed and erased again on the empty form, with the four other fields typed: F5
     * is refused with 'User ID can NOT be empty...', the four fields as typed.
     */
    @TestTemplate
    void f5WithAUserIdTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "ARJUN", "KUMAR", "PASSWORD", "U");
        Keys.eraseEof(screen, "USRIDIN");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withId(""), USER_ID_EMPTY);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5: the first name

    /**
     * F5 with no first name: with USER0002, KUMAR, PASSWORD and U typed on the empty form,
     * 'First Name can NOT be empty...', the fields as typed, no record read.
     */
    @TestTemplate
    void f5WithoutAFirstNameIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", null, "KUMAR", "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * F5 with only a user id typed and no Enter before it asks for the first name: nothing was
     * fetched, so the record's names are not there to save.
     */
    @TestTemplate
    void f5WithOnlyAUserIdAsksForTheFirstName(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");

        screen.pressFunctionKey("F5");

        assertForm(screen, idOnly("USER0002"), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * The first name of a fetched user overtyped with spaces: F5 is refused with 'First Name can
     * NOT be empty...', the field blank, KUMAR and U as shown; nothing is written. Three spaces
     * typed over the name are refused alike.
     */
    @TestTemplate
    void f5WithAFetchedFirstNameOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.clearField("FNAME");

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.fillIn("FNAME", "   ");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * After 'User ID NOT found...' the four fields hold the spaces the failed fetch put there:
     * with the id corrected to USER0002 and F5 pressed without Enter, the first name is still
     * blank and is asked for; nothing of what was typed before the fetch is left to save.
     */
    @TestTemplate
    void f5AfterANotFoundStillFindsTheBlankedFirstName(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "NOUSER01", "NEW", "USER", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");

        assertForm(screen, idOnly("USER0002"), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * A first name typed and overtyped with spaces again on a page sent with the field empty is
     * no first name: F5 is refused with 'First Name can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAFirstNameTypedAndOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "X", "KUMAR", "PASSWORD", "U");
        screen.clearField("FNAME");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * A first name typed and erased again on a page sent with the field empty is no first name:
     * F5 is refused with 'First Name can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAFirstNameTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "X", "KUMAR", "PASSWORD", "U");
        Keys.eraseEof(screen, "FNAME");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5: the last name

    /**
     * F5 with no last name: with USER0002, AJITH, PASSWORD and U typed on the empty form, 'Last
     * Name can NOT be empty...', the fields as typed, no record read.
     */
    @TestTemplate
    void f5WithoutALastNameIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", null, "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * The last name of a fetched user overtyped with spaces: F5 is refused with 'Last Name can
     * NOT be empty...'; ARJUN, typed as first name, is kept on the page and not saved; all five
     * fields stay open for typing and none is marked.
     */
    @TestTemplate
    void f5WithAFetchedLastNameOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("LNAME");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * A last name typed and overtyped with spaces again on a page sent with the field empty is
     * no last name: F5 is refused with 'Last Name can NOT be empty...'.
     */
    @TestTemplate
    void f5WithALastNameTypedAndOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "X", "PASSWORD", "U");
        screen.clearField("LNAME");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * A last name typed and erased again on a page sent with the field empty is no last name:
     * F5 is refused with 'Last Name can NOT be empty...'.
     */
    @TestTemplate
    void f5WithALastNameTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "X", "PASSWORD", "U");
        Keys.eraseEof(screen, "LNAME");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5: the password

    /**
     * F5 with no password: with USER0002, AJITH, KUMAR and U typed on the empty form, 'Password
     * can NOT be empty...'. Nothing was fetched, so the password on file is not taken in its
     * place; nothing is written.
     */
    @TestTemplate
    void f5WithoutAPasswordIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", null, "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * The fetched password overtyped with spaces: F5 is refused with 'Password can NOT be
     * empty...'; ARJUN is kept on the page and not saved, and the password on file stays
     * PASSWORD. A blanked password is not "keep the old one".
     */
    @TestTemplate
    void f5WithAFetchedPasswordOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.clearField("PASSWD");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * A password typed and overtyped with spaces again on a page sent with the field holding
     * nothing is no password: F5 is refused with 'Password can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAPasswordTypedAndOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", "X", "U");
        screen.clearField("PASSWD");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * A password typed and erased again on a page sent with the field holding nothing is no
     * password: F5 is refused with 'Password can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAPasswordTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", "X", "U");
        Keys.eraseEof(screen, "PASSWD");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ F5: the user type

    /**
     * F5 with no user type: with USER0002, AJITH, KUMAR and PASSWORD typed on the empty form,
     * 'User Type can NOT be empty...', the fields as typed, no record read.
     */
    @TestTemplate
    void f5WithoutAUserTypeIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", "PASSWORD", null);

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);
        assertNothingWritten();
    }

    /**
     * The type of a fetched user overtyped with a space: F5 is refused with 'User Type can NOT
     * be empty...', the type blank; ARJUN is kept on the page and not saved.
     */
    @TestTemplate
    void f5WithAFetchedUserTypeOvertypedWithASpaceIsRefused(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.fillIn("USRTYPE", " ");

        screen.pressFunctionKey("F5");

        assertForm(screen, ARJUN_KUMAR.withType(""), USER_TYPE_EMPTY);
        assertNothingWritten();
    }

    /**
     * A user type typed and overtyped with a space again on a page sent with the field empty is
     * no user type: F5 is refused with 'User Type can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAUserTypeTypedAndOvertypedWithASpaceIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", "PASSWORD", "A");
        screen.clearField("USRTYPE");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);
        assertNothingWritten();
    }

    /**
     * A user type typed and erased again on a page sent with the field empty is no user type:
     * F5 is refused with 'User Type can NOT be empty...'.
     */
    @TestTemplate
    void f5WithAUserTypeTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "USER0002", "AJITH", "KUMAR", "PASSWORD", "A");
        Keys.eraseEof(screen, "USRTYPE");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);
        assertNothingWritten();
    }

    // ------------------------------------------------------------------ the order of the checks, and what a refusal leaves

    /**
     * The first blank field decides, in the order user id, first name, last name, password,
     * user type, and only its message is shown: filling one field more before each F5 walks
     * through the five refusals, and with all five filled and equal to the record the answer is
     * 'Please modify to update ...'. Nothing is written on the way.
     */
    @TestTemplate
    void theFirstBlankFieldDecidesTheMessage(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, idOnly("USER0002"), FIRST_NAME_EMPTY);

        screen.fillIn("FNAME", "AJITH");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "AJITH", "", ""), LAST_NAME_EMPTY);

        screen.fillIn("LNAME", "KUMAR");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "AJITH", "KUMAR", ""), PASSWORD_EMPTY);

        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "AJITH", "KUMAR", ""), USER_TYPE_EMPTY);

        screen.fillIn("USRTYPE", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * With the user id and the user type both blank and the rest filled, only the user id is
     * asked for; with the first name and the password both blank, only the first name.
     */
    @TestTemplate
    void ofTwoBlankFieldsOnlyTheFirstIsAskedFor(ScreenTestContext screen) {
        openForm(screen);
        type(screen, null, "AJITH", "KUMAR", "PASSWORD", null);

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "AJITH", "KUMAR", ""), USER_ID_EMPTY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        type(screen, "USER0002", null, "KUMAR", null, "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingWritten();
    }

    /**
     * A refusal changes nothing, and the corrected form is saved without anything being typed
     * twice: with USER0002 fetched, ARJUN and the password NEWPASS1 typed and the last name
     * blanked, F5 answers 'Last Name can NOT be empty...' with ARJUN shown; KUMARAN typed and
     * F5 again save ARJUN, KUMARAN and NEWPASS1.
     */
    @TestTemplate
    void aRefusalChangesNothingAndTheCorrectedFormIsSaved(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "ARJUN", null, "NEWPASS1", null);
        screen.clearField("LNAME");

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNotOnScreen(screen, "NEWPASS1");
        assertNothingWritten();

        screen.fillIn("LNAME", "KUMARAN");
        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("USER0002", "ARJUN", "KUMARAN", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ARJUN", "KUMARAN", "NEWPASS1", "U"));
    }
}
