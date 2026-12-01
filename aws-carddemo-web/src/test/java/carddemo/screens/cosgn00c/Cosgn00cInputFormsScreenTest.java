package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The forms a user id and a password are accepted and refused in. Both fields are eight
 * characters without justification: a short value arrives padded on the right with spaces,
 * nothing is trimmed, and both are put in upper case before the user file is read
 * (PROCESS-ENTER-KEY, READ-USER-SEC-FILE). The stored side is used as it is on file.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cInputFormsScreenTest extends Cosgn00cConversation {

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.USRSEC, user("ADMIN", "ABC", "A"));
        data.add(ScreenData.File.USRSEC, user("A B-1", "P@SS-12!", "U"));
        data.add(ScreenData.File.USRSEC, user(" LEAD", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("user9999", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("USER0003", "Passw0rd", "U"));
    }

    /** A user id typed in lower case is looked up in upper case and signs on. */
    @TestTemplate
    void aLowerCaseUserIdSignsOn(ScreenTestContext screen) {
        signOn(screen, "user0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /** A user id typed in mixed case is looked up in upper case and signs on. */
    @TestTemplate
    void aMixedCaseUserIdSignsOn(ScreenTestContext screen) {
        signOn(screen, "Admin001", "PASSWORD");

        assertAdminMenu(screen);
    }

    /**
     * The lower-case user id finds its record (the answer is a wrong password, not an unknown
     * user), and the refused screen shows the user id as it was typed, not in upper case.
     */
    @TestTemplate
    void aRefusedLowerCaseUserIdIsFoundAndShownAsTyped(ScreenTestContext screen) {
        signOn(screen, "user0001", "WRONGPWD");

        assertSignOnScreen(screen, "user0001", WRONG_PASSWORD);
    }

    /** A password typed in lower case matches the stored PASSWORD. */
    @TestTemplate
    void aLowerCasePasswordSignsOn(ScreenTestContext screen) {
        signOn(screen, "USER0001", "password");

        assertMainMenu(screen);
    }

    /** A password typed in mixed case matches the stored PASSWORD. */
    @TestTemplate
    void aMixedCasePasswordSignsOn(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "PassWord");

        assertAdminMenu(screen);
    }

    /**
     * Only the typed side is put in upper case. A stored password with lower-case letters can
     * never be matched: typed exactly as stored, or all in upper case, it is wrong.
     */
    @TestTemplate
    void aStoredPasswordWithLowerCaseLettersNeverMatches(ScreenTestContext screen) {
        signOn(screen, "USER0003", "Passw0rd");
        assertSignOnScreen(screen, "USER0003", WRONG_PASSWORD);

        signOn(screen, "USER0003", "PASSW0RD");
        assertSignOnScreen(screen, "USER0003", WRONG_PASSWORD);
    }

    /**
     * A stored user id with lower-case letters can never be read: typed exactly as stored it is
     * looked up in upper case and not found.
     */
    @TestTemplate
    void aStoredUserIdWithLowerCaseLettersIsNeverFound(ScreenTestContext screen) {
        signOn(screen, "user9999", "PASSWORD");
        assertSignOnScreen(screen, "user9999", USER_NOT_FOUND);

        signOn(screen, "USER9999", "PASSWORD");
        assertSignOnScreen(screen, "USER9999", USER_NOT_FOUND);
    }

    /**
     * A user id of five characters is read with the full key of eight, padded with spaces: it
     * finds the record stored as 'ADMIN   ', and the short password 'ABC' matches the stored one
     * padded the same way.
     */
    @TestTemplate
    void aShortUserIdAndPasswordMatchTheRecordPaddedWithSpaces(ScreenTestContext screen) {
        signOn(screen, "ADMIN", "ABC");

        assertAdminMenu(screen);
    }

    /** The short password typed in lower case matches as well. */
    @TestTemplate
    void aShortLowerCasePasswordMatches(ScreenTestContext screen) {
        signOn(screen, "admin", "abc");

        assertAdminMenu(screen);
    }

    /**
     * There is no partial-key match and no fill with zeros: a user id one character short of
     * one on file is not found.
     */
    @TestTemplate
    void aUserIdOneCharacterShortIsNotFound(ScreenTestContext screen) {
        signOn(screen, "ADMIN00", "PASSWORD");
        assertSignOnScreen(screen, "ADMIN00", USER_NOT_FOUND);

        signOn(screen, "USER000", "PASSWORD");
        assertSignOnScreen(screen, "USER000", USER_NOT_FOUND);
    }

    /**
     * A leading space is part of the user id: ' USER000' and ' ADMIN' are looked up as typed
     * and not found, although 'ADMIN' is on file. The comparison of the two runs checks that the
     * field shows the space.
     */
    @TestTemplate
    void aLeadingSpaceIsPartOfTheUserId(ScreenTestContext screen) {
        signOn(screen, " USER000", "PASSWORD");
        assertSignOnScreen(screen, "USER000", USER_NOT_FOUND);

        signOn(screen, " ADMIN", "ABC");
        assertSignOnScreen(screen, "ADMIN", USER_NOT_FOUND);
    }

    /** A record whose key starts with a space is found by typing the space. */
    @TestTemplate
    void aUserIdStoredWithALeadingSpaceIsFoundWhenTypedWithIt(ScreenTestContext screen) {
        signOn(screen, " lead", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * Spaces, digits and punctuation inside a user id and a password are data: 'a b-1' finds the
     * record 'A B-1' and 'p@ss-12!' matches its password 'P@SS-12!'.
     */
    @TestTemplate
    void spacesAndPunctuationAreLookedUpAndComparedAsTyped(ScreenTestContext screen) {
        signOn(screen, "a b-1", "p@ss-12!");

        assertMainMenu(screen);
    }

    /** The same user with one punctuation mark different is found and has a wrong password. */
    @TestTemplate
    void aPasswordDifferingInOnePunctuationMarkIsWrong(ScreenTestContext screen) {
        signOn(screen, "a b-1", "p@ss_12!");

        assertSignOnScreen(screen, "a b-1", WRONG_PASSWORD);
    }

    /**
     * A password one character short, with a leading space in place of its first character, or
     * shifted one position to the left is wrong: it is compared over all eight positions.
     */
    @TestTemplate
    void aPasswordOneCharacterShortOrShiftedIsWrong(ScreenTestContext screen) {
        signOn(screen, "USER0001", "PASSWOR");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        signOn(screen, "USER0001", " ASSWORD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        signOn(screen, "USER0001", "ASSWORD1");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * Underscores left behind a short password are part of it: 'ABC_____' does not match the
     * stored 'ABC'.
     */
    @TestTemplate
    void underscoresBehindAShortPasswordMakeItWrong(ScreenTestContext screen) {
        signOn(screen, "ADMIN", "ABC_____");

        assertSignOnScreen(screen, "ADMIN", WRONG_PASSWORD);
    }

    /**
     * Both fields hold eight characters: of a longer user id and password only the first eight
     * reach the program, so 'USER00019' with 'PASSWORDX' signs USER0001 on.
     */
    @TestTemplate
    void inputLongerThanTheFieldIsCutToEightCharacters(ScreenTestContext screen) {
        signOn(screen, "USER00019", "PASSWORDX");

        assertMainMenu(screen);
    }
}
