package carddemo.screens.cousr01c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the form accepts once no field is empty (COUSR01C PROCESS-ENTER-KEY 154-158): every
 * field is taken exactly as typed, padded on the right with spaces, with no check of its
 * length, its case or its characters, and stored that way; and how a refusal is corrected
 * without typing the other fields again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr01cInputFormsScreenTest extends Cousr01cConversation {

    /**
     * The user type is checked for being empty and for nothing else: X, a lower-case a, a
     * lower-case u, the digit 1 and an asterisk are each accepted, although the form says
     * '(A=Admin, U=User)', and stored as typed in the last byte of the user's data.
     */
    @TestTemplate
    void anyCharacterIsAcceptedAsUserTypeAndStoredAsTyped(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "NEWUSR02", "SECRET01", "X");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR02", "JOHN", "SMITH", "SECRET01", "X");

        type(screen, "JOHN", "SMITH", "NEWUSR03", "SECRET01", "a");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR03 has been added ...");
        assertRecord("NEWUSR03", "JOHN", "SMITH", "SECRET01", "a");

        type(screen, "JOHN", "SMITH", "NEWUSR04", "SECRET01", "u");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR04 has been added ...");
        assertRecord("NEWUSR04", "JOHN", "SMITH", "SECRET01", "u");

        type(screen, "JOHN", "SMITH", "NEWUSR05", "SECRET01", "1");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR05 has been added ...");
        assertRecord("NEWUSR05", "JOHN", "SMITH", "SECRET01", "1");

        type(screen, "JOHN", "SMITH", "NEWUSR06", "SECRET01", "*");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR06 has been added ...");
        assertRecord("NEWUSR06", "JOHN", "SMITH", "SECRET01", "*");

        assertUsersOnFile("NEWUSR02", "NEWUSR03", "NEWUSR04", "NEWUSR05", "NEWUSR06");
    }

    /**
     * A user id shorter than eight characters is accepted although the form says '(8 Char)':
     * BOB and the single letter X are each added, the key padded on the right with spaces, and
     * the message names the id without the padding.
     */
    @TestTemplate
    void aUserIdShorterThanEightCharactersIsAccepted(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "BOB", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User BOB has been added ...");
        assertRecord("BOB", "JOHN", "SMITH", "SECRET01", "U");

        type(screen, "JOHN", "SMITH", "X", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User X has been added ...");
        assertRecord("X", "JOHN", "SMITH", "SECRET01", "U");

        assertUsersOnFile("BOB", "X");
    }

    /**
     * Nothing typed is put in upper case: 'user0001' is a key of its own beside USER0001 and
     * is added, not refused as a duplicate, and 'NewUsr01' is stored in mixed case. USER0001
     * stays as it was.
     */
    @TestTemplate
    void aLowerCaseUserIdIsAKeyOfItsOwn(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "user0001", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User user0001 has been added ...");
        assertRecord("user0001", "JOHN", "SMITH", "SECRET01", "U");
        assertUnchanged("USER0001");

        type(screen, "JOHN", "SMITH", "NewUsr01", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NewUsr01 has been added ...");
        assertRecord("NewUsr01", "JOHN", "SMITH", "SECRET01", "U");

        assertUsersOnFile("NewUsr01", "user0001");
    }

    /**
     * Enter with nothing touched after a refusal repeats the same refusal, any number of times:
     * after 'Last Name can NOT be empty...' with the first name JOHN, two more Enters show the
     * same message and the same page, and nothing is written.
     */
    @TestTemplate
    void enterWithNothingTouchedRepeatsTheRefusal(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("FNAME", "JOHN");
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);

        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "", "", ""), LAST_NAME_EMPTY);
        assertNobodyAdded();
    }

    /**
     * A new password typed after a refusal replaces the one the dark field kept: after 'User
     * Type can NOT be empty...' with SECRET01 typed, OTHERPW1 and the type are typed, and the
     * user is added with OTHERPW1.
     */
    @TestTemplate
    void aPasswordTypedAfterARefusalReplacesTheKeptOne(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", null);
        screen.pressEnter();
        assertForm(screen, new Shown("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        screen.fillIn("PASSWD", "OTHERPW1");
        screen.fillIn("USRTYPE", "U");
        screen.pressEnter();

        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "OTHERPW1", "U");
    }

    /**
     * A user id with a space in it is not empty and is stored as typed; the message shows the
     * id only up to its first space: 'AB CD' is added as 'User AB has been added ...'.
     */
    @TestTemplate
    void aUserIdWithASpaceInItIsStoredWholeAndNamedUpToTheSpace(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", "AB CD", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, BLANK, "User AB has been added ...");
        assertRecord("AB CD", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile("AB CD");
    }

    /**
     * A user id that begins with a space is not empty either: ' ABC' is stored with its leading
     * space, and the message names nothing of it, 'User  has been added ...' with two spaces
     * between 'User' and 'has'.
     */
    @TestTemplate
    void aUserIdWithALeadingSpaceIsStoredAndTheMessageNamesNothing(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "JOHN", "SMITH", " ABC", "SECRET01", "U");

        screen.pressEnter();

        assertForm(screen, BLANK, "User  has been added ...");
        assertRecord(" ABC", "JOHN", "SMITH", "SECRET01", "U");
        assertUsersOnFile(" ABC");
    }

    /**
     * The user id takes any characters: eight digits, and letters mixed with a period, a
     * hyphen, an underscore, a digit and a dollar sign, are keys like any other.
     */
    @TestTemplate
    void digitsAndMarksAreAcceptedInTheUserId(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "12345678", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User 12345678 has been added ...");
        assertRecord("12345678", "JOHN", "SMITH", "SECRET01", "U");

        type(screen, "JOHN", "SMITH", "A.B-C_1$", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User A.B-C_1$ has been added ...");
        assertRecord("A.B-C_1$", "JOHN", "SMITH", "SECRET01", "U");

        assertUsersOnFile("12345678", "A.B-C_1$");
    }

    /**
     * The password is checked for being empty and for nothing else: three lower-case letters,
     * mixed case with dollar signs and a digit, a leading space, a space inside and a single
     * digit are each stored as typed, padded on the right with spaces, although the form says
     * '(8 Char)'.
     */
    @TestTemplate
    void thePasswordIsStoredAsTypedWhateverItsLengthCaseAndCharacters(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "JOHN", "SMITH", "NEWUSR02", "abc", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR02", "JOHN", "SMITH", "abc", "U");

        type(screen, "JOHN", "SMITH", "NEWUSR03", "Pa$$w0rd", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR03 has been added ...");
        assertRecord("NEWUSR03", "JOHN", "SMITH", "Pa$$w0rd", "U");

        type(screen, "JOHN", "SMITH", "NEWUSR04", " PW", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR04 has been added ...");
        assertRecord("NEWUSR04", "JOHN", "SMITH", " PW", "U");

        type(screen, "JOHN", "SMITH", "NEWUSR05", "A B", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR05 has been added ...");
        assertRecord("NEWUSR05", "JOHN", "SMITH", "A B", "U");

        type(screen, "JOHN", "SMITH", "NEWUSR06", "1", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR06 has been added ...");
        assertRecord("NEWUSR06", "JOHN", "SMITH", "1", "U");

        assertUsersOnFile("NEWUSR02", "NEWUSR03", "NEWUSR04", "NEWUSR05", "NEWUSR06");
    }

    /**
     * The two names are checked for being empty and for nothing else and are stored as typed:
     * twenty characters each in upper and in mixed case, a single character each, names with
     * spaces, an apostrophe, a hyphen and a period, and a first name with a leading space
     * beside a last name of digits.
     */
    @TestTemplate
    void theNamesAreStoredAsTypedWhateverTheirLengthCaseAndCharacters(ScreenTestContext screen) {
        openForm(screen);

        type(screen, "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "NEWUSR02", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR02", "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "SECRET01", "U");

        type(screen, "J", "x", "NEWUSR03", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR03 has been added ...");
        assertRecord("NEWUSR03", "J", "x", "SECRET01", "U");

        type(screen, "Mary Ann", "O'Neil-Smith Jr.", "NEWUSR04", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR04 has been added ...");
        assertRecord("NEWUSR04", "Mary Ann", "O'Neil-Smith Jr.", "SECRET01", "U");

        type(screen, " JOHN", "42", "NEWUSR05", "SECRET01", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, "User NEWUSR05 has been added ...");
        assertRecord("NEWUSR05", " JOHN", "42", "SECRET01", "U");

        assertUsersOnFile("NEWUSR02", "NEWUSR03", "NEWUSR04", "NEWUSR05");
    }

    /**
     * A redisplay shows every field as it was typed, character for character: a first name with
     * a leading space in lower case, a last name with an apostrophe and a lower-case user id
     * come back unchanged under 'User Type can NOT be empty...', and the password, in lower
     * case and shorter than its field, is kept unseen: with a lower-case u as type the user is
     * added with all of it.
     */
    @TestTemplate
    void aRedisplayShowsEveryFieldAsItWasTyped(ScreenTestContext screen) {
        openForm(screen);
        type(screen, " john", "O'Neil", "user0001", "secret", null);

        screen.pressEnter();
        if (onATerminal(screen)) {
            assertForm(screen, new Shown(" john", "O'Neil", "user0001", ""), USER_TYPE_EMPTY);
        } else {
            // the page is read without the blank in front of the first name; that the page carries
            // it is asserted by Cousr01cWebTest#aRedisplayShowsTheCharactersReceived
            assertForm(screen, new Shown("john", "O'Neil", "user0001", ""), USER_TYPE_EMPTY);
        }
        assertNobodyAdded();

        screen.fillIn("USRTYPE", "u");
        screen.pressEnter();
        assertForm(screen, BLANK, "User user0001 has been added ...");
        assertRecord("user0001", " john", "O'Neil", "secret", "u");
        assertUsersOnFile("user0001");
    }

    /**
     * Angle brackets, quotation marks, an ampersand and a slash are characters like any other:
     * a first name of '<b>"A"&B</b>' comes back as exactly those twelve characters under 'Last
     * Name can NOT be empty...', and with the other fields supplied it is stored as typed, like
     * a password of such characters.
     */
    @TestTemplate
    void anglesQuotesAndAmpersandsAreShownAndStoredAsTyped(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("FNAME", "<b>\"A\"&B</b>");

        screen.pressEnter();
        assertForm(screen, new Shown("<b>\"A\"&B</b>", "", "", ""), LAST_NAME_EMPTY);
        assertNobodyAdded();

        type(screen, null, "A<B>&C", "NEWUSR01", "<i>&\"'/>", "U");
        screen.pressEnter();
        assertForm(screen, BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "<b>\"A\"&B</b>", "A<B>&C", "<i>&\"'/>", "U");
    }

    /**
     * An invalid key shows the names again exactly as typed as well: mixed case, a space
     * inside and the full twenty characters come back unchanged under the invalid-key message.
     */
    @TestTemplate
    void anInvalidKeyShowsEveryFieldAsItWasTyped(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "Mary Ann", "Zyxwvutsrqponmlkjihg", "NewUsr01", "Pa$$w0rd", "x");

        screen.pressFunctionKey("F9");
        assertForm(screen, new Shown("Mary Ann", "Zyxwvutsrqponmlkjihg", "NewUsr01", "x"), INVALID_KEY);
        assertNobodyAdded();

        screen.pressEnter();
        assertForm(screen, BLANK, "User NewUsr01 has been added ...");
        assertRecord("NewUsr01", "Mary Ann", "Zyxwvutsrqponmlkjihg", "Pa$$w0rd", "x");
    }
}
