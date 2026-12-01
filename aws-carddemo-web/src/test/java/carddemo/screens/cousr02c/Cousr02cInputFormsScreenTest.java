package carddemo.screens.cousr02c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the five fields take and what a save makes of it (COUSR02C PROCESS-ENTER-KEY and
 * UPDATE-USER-INFO with map COUSR2A): every field is text, used and stored as typed, a short
 * value padded on the right with spaces; nothing is put in upper case, trimmed or checked for
 * its kind. The user id is the whole key of the record. A save compares each of the four other
 * fields with the record byte for byte and writes when one differs.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cInputFormsScreenTest extends Cousr02cConversation {

    // ------------------------------------------------------------------ the user id

    /**
     * The user id is looked up as typed, as the whole key: lower case, a shorter id, seven of
     * the eight characters, a leading space, a space inside, digits alone and a mark in place of
     * the last digit each name nobody among the sample users. Each is answered 'User ID NOT
     * found...' with the id as typed and the four other fields blank.
     */
    @TestTemplate
    void aUserIdIsLookedUpAsTypedAndAsTheWholeKey(ScreenTestContext screen) {
        openForm(screen);

        for (String id : List.of("user0002", "USER2", "USER000", " USER002", "USER 002", "00000002", "USER000*")) {
            fetch(screen, id);
            assertForm(screen, idOnly(id), NOT_FOUND);
        }
        assertNothingWritten();
    }

    /**
     * The same ids save nothing: 'user0002' in lower case with four filled fields and F5 is no
     * save to USER0002; the answer is 'Unable to Update User...' and no record changes.
     */
    @TestTemplate
    void aUserIdInLowerCaseSavesNothingToTheUpperCaseUser(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "user0002", "ARJUN", "KUMAR", "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("user0002", "ARJUN", "KUMAR", "U"), UNABLE_TO_UPDATE);
        assertNothingWritten();
    }

    /**
     * A record whose key is in lower case is fetched by the id typed in lower case: 'user0002'
     * shows JANE DOE, not AJITH KUMAR of USER0002, and a save goes to that record alone.
     */
    @TestTemplate
    void aRecordWithALowerCaseKeyIsFetchedAndSavedByThatKey(ScreenTestContext screen) {
        Person jane = new Person("user0002", "JANE", "DOE", "PASSWORD", "U");
        reseed(data -> sampleUsersAnd(data, jane));
        openForm(screen);

        fetch(screen, "user0002");
        assertForm(screen, shownOf(jane), PRESS_F5);

        screen.fillIn("FNAME", "JOAN");
        screen.pressFunctionKey("F5");

        assertForm(screen, shownOf(jane).withFirstName("JOAN"), "User user0002 has been updated ...");
        assertRecordIs(jane.withFirstName("JOAN"));
        assertUnchanged("USER0002");
    }

    /**
     * A record with a short key is fetched and saved by the short id: AB shows SHORT ID, and
     * with LONG typed as first name F5 answers 'User AB has been updated ...' and rewrites the
     * record whose key is AB and six spaces.
     */
    @TestTemplate
    void aRecordWithAShortKeyIsFetchedAndSavedByTheShortId(ScreenTestContext screen) {
        Person shortId = new Person("AB", "SHORT", "ID", "PASSWORD", "U");
        reseed(data -> sampleUsersAnd(data, shortId));
        openForm(screen);

        fetch(screen, "AB");
        assertForm(screen, shownOf(shortId), PRESS_F5);

        screen.fillIn("FNAME", "LONG");
        screen.pressFunctionKey("F5");

        assertForm(screen, shownOf(shortId).withFirstName("LONG"), "User AB has been updated ...");
        assertRecordIs(shortId.withFirstName("LONG"));
        assertEquals(11, keysOnFileNow().size(), "users on file");
    }

    /**
     * Records whose key holds a space or is all digits are fetched with the id typed exactly so:
     * 'A B' shows SPACE ID and 12345678 shows DIGIT ID.
     */
    @TestTemplate
    void recordsWithASpaceInTheKeyOrAKeyOfDigitsAreFetched(ScreenTestContext screen) {
        Person spaced = new Person("A B", "SPACE", "ID", "PASSWORD", "U");
        Person digits = new Person("12345678", "DIGIT", "ID", "PASSWORD", "U");
        reseed(data -> sampleUsersAnd(data, spaced, digits));
        openForm(screen);

        fetch(screen, "A B");
        assertForm(screen, shownOf(spaced), PRESS_F5);

        fetch(screen, "12345678");
        assertForm(screen, shownOf(digits), PRESS_F5);

        screen.fillIn("LNAME", "KEY");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(digits).withLastName("KEY"), "User 12345678 has been updated ...");
        assertRecordIs(digits.withLastName("KEY"));
        assertRecordIs(spaced);
    }

    // ------------------------------------------------------------------ the names

    /**
     * A first name in lower case is stored in lower case, padded on the right with spaces, and
     * a fetch shows it so: 'ajith' is not put in upper case. A first name with a hyphen, an
     * apostrophe and a digit, nineteen characters long, is stored as typed.
     */
    @TestTemplate
    void aFirstNameIsStoredAsTypedWhateverItsCaseAndCharacters(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.fillIn("FNAME", "ajith");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName("ajith"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ajith"));

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR.withFirstName("ajith"), PRESS_F5);

        screen.fillIn("FNAME", "Jean-Luc O'Neil 3rd");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName("Jean-Luc O'Neil 3rd"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("Jean-Luc O'Neil 3rd"));

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR.withFirstName("Jean-Luc O'Neil 3rd"), PRESS_F5);
    }

    /**
     * A space in front of a name is part of the name: ' AJITH' is a change of AJITH, is stored
     * with the space, and a fetch puts it back in the field with the space, so F5 pressed after
     * the fetch finds nothing to change.
     */
    @TestTemplate
    void aSpaceInFrontOfAFirstNameIsStoredAndFetchedWithIt(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.fillIn("FNAME", " AJITH");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(" AJITH"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName(" AJITH"));

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR.withFirstName(" AJITH"), PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(" AJITH"), NOTHING_MODIFIED);
        assertSampleUsersExcept(USER0002.withFirstName(" AJITH"));
    }

    /**
     * Names of twenty characters fill their fields and are stored whole; a last name of one
     * character is stored with nineteen spaces behind it.
     */
    @TestTemplate
    void namesOfTwentyCharactersAndOfOneAreStoredWhole(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        type(screen, null, "ABCDEFGHIJKLMNOPQRST", "TSRQPONMLKJIHGFEDCBA", null, null);
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "ABCDEFGHIJKLMNOPQRST", "TSRQPONMLKJIHGFEDCBA", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ABCDEFGHIJKLMNOPQRST", "TSRQPONMLKJIHGFEDCBA", "PASSWORD", "U"));

        screen.pressEnter();
        assertForm(screen, new Shown("USER0002", "ABCDEFGHIJKLMNOPQRST", "TSRQPONMLKJIHGFEDCBA", "U"), PRESS_F5);

        screen.fillIn("LNAME", "X");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "ABCDEFGHIJKLMNOPQRST", "X", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ABCDEFGHIJKLMNOPQRST", "X", "PASSWORD", "U"));
    }

    /**
     * Characters that mean something in a web page are characters of a name like any other:
     * with a first name of angle brackets, an ampersand and quotation marks typed and the last
     * name blanked, the refusal shows the first name as typed; the corrected form stores it as
     * typed, and a fetch shows it from the record.
     */
    @TestTemplate
    void angleBracketsAmpersandsAndQuotationMarksInANameAreText(ScreenTestContext screen) {
        String marked = "<b>&\"x\"</b>";
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", marked);
        screen.clearField("LNAME");

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", marked, "", "U"), LAST_NAME_EMPTY);
        assertNothingWritten();

        screen.fillIn("LNAME", "KUMAR");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(marked), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName(marked));

        screen.pressEnter();
        assertForm(screen, AJITH_KUMAR.withFirstName(marked), PRESS_F5);

        screen.fillIn("LNAME", "<script>");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", marked, "<script>", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", marked, "<script>", "PASSWORD", "U"));
    }

    // ------------------------------------------------------------------ the password

    /**
     * The password takes any content that is not blank, whatever the form says about eight
     * characters, and is stored in clear as typed: NEWPASS1; 'pw' in lower case with six spaces
     * behind it; letters, digits and marks; a space inside; a space in front. Each save answers
     * 'User USER0002 has been updated ...' and no page shows the password.
     */
    @TestTemplate
    void thePasswordIsStoredAsTypedWhateverItsLengthCaseAndCharacters(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        for (String password : List.of("NEWPASS1", "pw", "S3cr3t!!", "A B", " X")) {
            screen.fillIn("PASSWD", password);
            screen.pressFunctionKey("F5");

            assertForm(screen, AJITH_KUMAR, USER0002_UPDATED);
            assertNotOnScreen(screen, "NEWPASS1");
            assertNotOnScreen(screen, "S3cr3t!!");
            assertSampleUsersExcept(USER0002.withPassword(password));
        }
    }

    // ------------------------------------------------------------------ the user type

    /**
     * The user type takes any single character that is not blank; A and U are a hint, not a
     * rule: A, a, u, X, 1 and an asterisk are each saved as typed, and Enter shows the character
     * again.
     */
    @TestTemplate
    void theUserTypeTakesAnyCharacter(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        for (String type : List.of("A", "a", "u", "X", "1", "*")) {
            screen.fillIn("USRTYPE", type);
            screen.pressFunctionKey("F5");
            assertForm(screen, AJITH_KUMAR.withType(type), USER0002_UPDATED);
            assertSampleUsersExcept(USER0002.withType(type));

            screen.pressEnter();
            assertForm(screen, AJITH_KUMAR.withType(type), PRESS_F5);
        }
    }

    // ------------------------------------------------------------------ longer than the field

    /**
     * No field takes more than its length: a user id of thirteen characters is USER0002, its
     * first eight, and fetches that user; a first name of twenty-six letters is stored as its
     * first twenty, a type of two characters as its first, a password of twelve characters as
     * its first eight.
     */
    @TestTemplate
    void noFieldTakesMoreThanItsLength(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "USER0002EXTRA");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        type(screen, null, "ABCDEFGHIJKLMNOPQRSTUVWXYZ", null, "NEWPASS12345", "UA");
        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("USER0002", "ABCDEFGHIJKLMNOPQRST", "KUMAR", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ABCDEFGHIJKLMNOPQRST", "KUMAR", "NEWPASS1", "U"));
    }

    /**
     * A last name longer than its field is its first twenty characters: with twenty-six letters
     * typed, F5 answers 'User USER0002 has been updated ...', the page shows the first twenty,
     * and the record holds exactly those, first name, password and type as before. A fetch
     * shows the twenty again, and F5 after it finds nothing to change.
     */
    @TestTemplate
    void aLastNameLongerThanItsFieldIsItsFirstTwentyCharacters(ScreenTestContext screen) {
        Shown cut = AJITH_KUMAR.withLastName("ZYXWVUTSRQPONMLKJIHG");
        openFormWithUser0002(screen);
        screen.fillIn("LNAME", "ZYXWVUTSRQPONMLKJIHGFEDCBA");

        screen.pressFunctionKey("F5");

        assertForm(screen, cut, USER0002_UPDATED);
        assertNotOnScreen(screen, "FEDCBA");
        assertSampleUsersExcept(USER0002.withLastName("ZYXWVUTSRQPONMLKJIHG"));

        screen.pressEnter();
        assertForm(screen, cut, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, cut, NOTHING_MODIFIED);
        assertSampleUsersExcept(USER0002.withLastName("ZYXWVUTSRQPONMLKJIHG"));
    }

    // ------------------------------------------------------------------ changed or not

    /**
     * F5 with the four fields equal to the record writes nothing: with USER0002 fetched and
     * nothing typed, 'Please modify to update ...' with the fields as fetched. The untouched
     * dark field delivers the fetched password, which is no change.
     */
    @TestTemplate
    void f5WithNothingChangedAnswersPleaseModify(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNotOnScreen(screen, "Press PF5");
        assertNotOnScreen(screen, "has been updated");
        assertNothingWritten();
    }

    /**
     * Typing over a field with what the record already holds is no change: AJITH typed again,
     * KUMAR followed by typed spaces, PASSWORD typed again and U typed again are answered
     * 'Please modify to update ...', and nothing is written.
     */
    @TestTemplate
    void typingTheSameValuesAgainIsNoChange(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "AJITH", "KUMAR   ", "PASSWORD", "U");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * The comparison is byte for byte: another case, a period more or a lower-case letter is
     * a change and is saved. 'Ajith' for AJITH, 'KUMAR.' for KUMAR, 'password' for PASSWORD and
     * 'u' for U are each answered 'User USER0002 has been updated ...' and stored as typed.
     */
    @TestTemplate
    void anotherCaseOrOneCharacterMoreIsAChange(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.fillIn("FNAME", "Ajith");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName("Ajith"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("Ajith"));

        screen.fillIn("LNAME", "KUMAR.");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "Ajith", "KUMAR.", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "Ajith", "KUMAR.", "PASSWORD", "U"));

        screen.fillIn("PASSWD", "password");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "Ajith", "KUMAR.", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "Ajith", "KUMAR.", "password", "U"));

        screen.fillIn("USRTYPE", "u");
        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("USER0002", "Ajith", "KUMAR.", "u"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "Ajith", "KUMAR.", "password", "u"));
    }

    /**
     * A change of the last name alone is enough for a save: KUMARAN is stored, and first name,
     * password and type stay as they were.
     */
    @TestTemplate
    void aChangeOfTheLastNameAloneIsSaved(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("LNAME", "KUMARAN");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withLastName("KUMARAN"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withLastName("KUMARAN"));
    }

    /**
     * A change of the password alone is enough for a save: NEWPASS1 is stored in clear, names
     * and type stay, and the page shows the password neither before nor after.
     */
    @TestTemplate
    void aChangeOfThePasswordAloneIsSaved(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("PASSWD", "NEWPASS1");
        assertNotOnScreen(screen, "NEWPASS1");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR, USER0002_UPDATED);
        assertNotOnScreen(screen, "NEWPASS1");
        assertSampleUsersExcept(USER0002.withPassword("NEWPASS1"));
    }

    /**
     * A change of the user type alone is enough for a save: A is stored, names and password
     * stay.
     */
    @TestTemplate
    void aChangeOfTheUserTypeAloneIsSaved(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("USRTYPE", "A");

        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withType("A"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withType("A"));
    }

    /**
     * All four fields changed at once are saved by one rewrite: ARJUN, KUMARAN, NEWPASS1 and A
     * are in the record of USER0002 afterward, and every other record is unchanged.
     */
    @TestTemplate
    void allFourFieldsChangedAreSavedAtOnce(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, null, "ARJUN", "KUMARAN", "NEWPASS1", "A");

        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("USER0002", "ARJUN", "KUMARAN", "A"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ARJUN", "KUMARAN", "NEWPASS1", "A"));
    }

    // ------------------------------------------------------------------ no numbers, no dates

    /**
     * The form has no numeric, date or amount field: digits, signs and dates are text. 600,
     * $600, .50 and -1 as first name, a date and a digit behind a space as last name, eight
     * digits as password and 0 as type are each saved as typed, padded on the right with
     * spaces, never moved to the right, filled with zeros or reformatted.
     */
    @TestTemplate
    void digitsSignsAndDatesAreText(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        Person stored = USER0002;

        for (String firstName : List.of("600", "$600", ".50", "-1")) {
            screen.fillIn("FNAME", firstName);
            screen.pressFunctionKey("F5");
            stored = stored.withFirstName(firstName);
            assertForm(screen, shownOf(stored), USER0002_UPDATED);
            assertSampleUsersExcept(stored);
        }

        for (String lastName : List.of("2024-01-15", " 7")) {
            screen.fillIn("LNAME", lastName);
            screen.pressFunctionKey("F5");
            stored = stored.withLastName(lastName);
            assertForm(screen, shownOf(stored), USER0002_UPDATED);
            assertSampleUsersExcept(stored);
        }

        screen.fillIn("PASSWD", "00000001");
        screen.pressFunctionKey("F5");
        stored = stored.withPassword("00000001");
        assertForm(screen, shownOf(stored), USER0002_UPDATED);
        assertSampleUsersExcept(stored);

        screen.fillIn("USRTYPE", "0");
        screen.pressFunctionKey("F5");
        stored = stored.withType("0");
        assertForm(screen, shownOf(stored), USER0002_UPDATED);
        assertSampleUsersExcept(stored);

        screen.pressEnter();
        assertForm(screen, shownOf(stored), PRESS_F5);
    }
}
