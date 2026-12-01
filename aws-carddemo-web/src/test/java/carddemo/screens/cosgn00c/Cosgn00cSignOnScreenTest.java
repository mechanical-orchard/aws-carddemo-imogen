package carddemo.screens.cosgn00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the read of the user file leads to (READ-USER-SEC-FILE): the menu of the user's type
 * when the password matches, and a message on the sign-on screen for a wrong password, an
 * unknown user and a file that cannot be read. The program reads only; no record is changed.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cSignOnScreenTest extends Cosgn00cConversation {

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.USRSEC, user("TYPEX001", "PASSWORD", "X"));
        data.add(ScreenData.File.USRSEC, user("TYPEBLNK", "PASSWORD", " "));
        data.add(ScreenData.File.USRSEC, user("TYPELOWA", "PASSWORD", "a"));
    }

    /**
     * A regular user with the right password is transferred to the main menu (COMEN01C,
     * transaction CM00), which shows its first display.
     */
    @TestTemplate
    void aRegularUserIsTakenToTheMainMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * An administrator with the right password is transferred to the admin menu (COADM01C,
     * transaction CA00), which shows its first display.
     */
    @TestTemplate
    void anAdministratorIsTakenToTheAdminMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "PASSWORD");

        assertAdminMenu(screen);
    }

    /** Only type 'A' selects the admin menu: a user of type 'X' gets the main menu. */
    @TestTemplate
    void aUserOfAnUnknownTypeIsTakenToTheMainMenu(ScreenTestContext screen) {
        signOn(screen, "TYPEX001", "PASSWORD");

        assertMainMenu(screen);
    }

    /** A user whose type is a space gets the main menu. */
    @TestTemplate
    void aUserWithABlankTypeIsTakenToTheMainMenu(ScreenTestContext screen) {
        signOn(screen, "TYPEBLNK", "PASSWORD");

        assertMainMenu(screen);
    }

    /** The type is compared as stored: a lower-case 'a' is not an administrator. */
    @TestTemplate
    void aUserOfTypeLowerCaseAIsTakenToTheMainMenu(ScreenTestContext screen) {
        signOn(screen, "TYPELOWA", "PASSWORD");

        assertMainMenu(screen);
    }

    /**
     * A wrong password: 'Wrong Password. Try again ...', the user id kept on the screen, both
     * fields open, nobody signed on.
     */
    @TestTemplate
    void aWrongPasswordIsRefusedAndTheUserIdKept(ScreenTestContext screen) {
        signOn(screen, "USER0001", "WRONGPWD");

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /** The same answer for an administrator's record. */
    @TestTemplate
    void aWrongPasswordForAnAdministratorIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001", "WRONGPWD");

        assertSignOnScreen(screen, "ADMIN001", WRONG_PASSWORD);
    }

    /**
     * A user id with no record: 'User not found. Try again ...', the user id kept on the
     * screen, nobody signed on.
     */
    @TestTemplate
    void anUnknownUserIsRefusedAndTheUserIdKept(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");

        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);
    }

    /**
     * The refused screen stays with the sign-on program and keeps the password in its dark
     * field: correcting only the user id and pressing Enter signs on.
     */
    @TestTemplate
    void afterAnUnknownUserCorrectingOnlyTheUserIdSignsOn(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertMainMenu(screen);
    }

    /**
     * The password typed with a missing user id is kept as well: typing only the user id on the
     * 'Please enter User ID ...' screen signs on.
     */
    @TestTemplate
    void afterAMissingUserIdTypingOnlyTheUserIdSignsOn(ScreenTestContext screen) {
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.fillIn("USERID", "ADMIN001");
        screen.pressEnter();

        assertAdminMenu(screen);
    }

    /** With no record in the user file every user id is unknown. */
    @TestTemplate
    void withAnEmptyUserFileEveryUserIsUnknown(ScreenTestContext screen) {
        reseed(data -> {});

        signOn(screen, "USER0001", "PASSWORD");

        assertSignOnScreen(screen, "USER0001", USER_NOT_FOUND);
    }

    /**
     * When the user file cannot be read the answer is 'Unable to verify the User ...', the user
     * id kept on the screen and nobody signed on although user id and password are right; the
     * same again on the next Enter.
     */
    @TestTemplate
    void aUserFileThatCannotBeReadRefusesEvenARightPassword(ScreenTestContext screen) {
        removeUserFile();

        signOn(screen, "USER0001", "PASSWORD");
        assertSignOnScreen(screen, "USER0001", UNABLE_TO_VERIFY);

        screen.pressEnter();
        assertSignOnScreen(screen, "USER0001", UNABLE_TO_VERIFY);
    }

    /**
     * Refused sign-ons and the sign-off change no record: after a wrong password, an unknown
     * user, an invalid key and F3 every record of the six data files is what it was.
     */
    @TestTemplate
    void refusedSignOnsAndTheSignOffChangeNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.USER, "WRONGPWD");
        assertSignOnScreen(screen, SampleData.USER, WRONG_PASSWORD);
        signOn(screen, "NOSUCHID", SampleData.PASSWORD);
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);
        screen.pressFunctionKey("F6");
        assertSignOnScreen(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertSignOffText(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * A successful sign-on changes no record either: the user file is read, not updated, and
     * no other file is touched.
     */
    @TestTemplate
    void aSuccessfulSignOnChangesNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.USER, SampleData.PASSWORD);
        assertMainMenu(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }
}
