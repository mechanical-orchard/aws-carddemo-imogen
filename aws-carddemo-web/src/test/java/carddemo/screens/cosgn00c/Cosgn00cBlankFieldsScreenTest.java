package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The two blank checks of PROCESS-ENTER-KEY (user id first, then password) for a field that is
 * untouched, filled with spaces, or typed and then blanked, and what the program receives from
 * a password field nobody touched: the eight underscores the map puts there.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cBlankFieldsScreenTest extends Cosgn00cConversation {

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.USRSEC, user("USER0002", "________", "U"));
        data.add(ScreenData.File.USRSEC, user("USER0003", "        ", "U"));
    }

    /**
     * A password typed and the user id left untouched: 'Please enter User ID ...', the user id
     * still empty and open for typing, no user looked up.
     */
    @TestTemplate
    void anUntouchedUserIdIsRefused(ScreenTestContext screen) {
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /** A user id of one space, and of eight, is no user id. */
    @TestTemplate
    void aUserIdOfSpacesIsRefused(ScreenTestContext screen) {
        signOn(screen, " ", "PASSWORD");
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        signOn(screen, "        ", "PASSWORD");
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /** A user id typed and blanked again before Enter is no user id. */
    @TestTemplate
    void aUserIdTypedThenBlankedIsRefused(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.clearField("USERID");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /** A user id typed and then overtyped with spaces is no user id. */
    @TestTemplate
    void aUserIdOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("USERID", "   ");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * The user id an earlier error left on the screen can be blanked too: after 'User not found'
     * kept NOSUCHID in the field, blanking it and pressing Enter asks for the user id.
     */
    @TestTemplate
    void blankingTheUserIdAnEarlierErrorKeptIsRefused(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        screen.clearField("USERID");
        screen.pressEnter();

        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * With both fields blank the user id is asked for, never the password: the user-id check
     * comes first. Tried with both fields filled with spaces and with both blanked.
     */
    @TestTemplate
    void withBothFieldsBlankTheUserIdIsAskedForFirst(ScreenTestContext screen) {
        signOn(screen, "   ", "   ");
        assertSignOnScreen(screen, "", ENTER_USER_ID);

        screen.clearField("USERID");
        screen.clearField("PASSWD");
        screen.pressEnter();
        assertSignOnScreen(screen, "", ENTER_USER_ID);
    }

    /**
     * A password of spaces, three or eight of them: 'Please enter Password ...', the user id
     * kept on the screen and both fields still open.
     */
    @TestTemplate
    void aPasswordOfSpacesIsRefusedAndTheUserIdKept(ScreenTestContext screen) {
        signOn(screen, "USER0001", "   ");
        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);

        signOn(screen, "USER0001", "        ");
        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * The blank password is refused before any user is looked up: a user id that is not on file
     * gets 'Please enter Password ...' too, not 'User not found'.
     */
    @TestTemplate
    void aPasswordOfSpacesIsRefusedBeforeTheUserIsLookedUp(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "   ");

        assertSignOnScreen(screen, "NOSUCHID", ENTER_PASSWORD);
    }

    /**
     * A password typed and blanked again before Enter is no password: 'Please enter Password
     * ...', the user id kept, the user not looked up.
     */
    @TestTemplate
    void aPasswordTypedThenBlankedIsRefused(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.clearField("PASSWD");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * The password a wrong-password answer kept in the dark field can be blanked: Enter then
     * asks for the password and does not try the kept one again.
     */
    @TestTemplate
    void blankingThePasswordAnEarlierErrorKeptIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001", "WRONGPWD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        screen.clearField("PASSWD");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * A right password kept by an unknown-user answer is not used once it was blanked: with the
     * user id corrected and the password blanked the answer is the missing password, not the
     * main menu.
     */
    @TestTemplate
    void blankingARightPasswordAnEarlierErrorKeptSignsNobodyOn(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        screen.fillIn("USERID", "USER0001");
        screen.clearField("PASSWD");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * The password a wrong-password answer kept in the dark field can be overtyped with spaces:
     * Enter then asks for the password instead of trying the old one again.
     */
    @TestTemplate
    void overtypingThePasswordAnEarlierErrorKeptWithSpacesIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001", "WRONGPWD");
        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);

        screen.fillIn("PASSWD", "   ");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);
    }

    /**
     * A password field nobody touched on the first screen is sent as the eight underscores the
     * map holds there. That is not blank, so the user is looked up and the answer is 'Wrong
     * Password. Try again ...', never 'Please enter Password ...'.
     */
    @TestTemplate
    void anUntouchedPasswordIsSentAsTheUnderscoresOfTheMap(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0001");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /** With an untouched password an unknown user id gets 'User not found. Try again ...'. */
    @TestTemplate
    void anUntouchedPasswordStillLetsAnUnknownUserBeLookedUp(ScreenTestContext screen) {
        screen.fillIn("USERID", "NOSUCHID");
        screen.pressEnter();

        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);
    }

    /**
     * A user whose stored password is eight underscores signs on by typing the user id alone on
     * the first screen: the untouched field delivers exactly that password.
     */
    @TestTemplate
    void aUserWhosePasswordIsEightUnderscoresSignsOnWithTheUserIdAlone(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0002");
        screen.pressEnter();

        assertMainMenu(screen);
    }

    /**
     * For that user every other password is still wrong: the underscores are a password like
     * any other.
     */
    @TestTemplate
    void aUserWhosePasswordIsEightUnderscoresIsRefusedWithAnotherPassword(ScreenTestContext screen) {
        signOn(screen, "USER0002", "PASSWORD");

        assertSignOnScreen(screen, "USER0002", WRONG_PASSWORD);
    }

    /**
     * A password of spaces is refused with 'Please enter Password ...' and the screen is sent
     * from the area the spaces were received into, so the field holds them. Enter with nothing
     * touched delivers them again: the screen stays, the user id is kept and nobody is looked
     * up or signed on. By the program's source the message of that second Enter is 'Please enter
     * Password ...' again; its text is fixed in Cosgn00cWebTest and not here.
     */
    @TestTemplate
    void afterAPasswordOfSpacesEnterWithNothingTouchedStaysOnTheSignOnScreen(ScreenTestContext screen) {
        signOn(screen, "USER0001", "   ");
        assertSignOnScreen(screen, "USER0001", ENTER_PASSWORD);

        screen.pressEnter();

        assertSignOnScreenApartFromItsMessage(screen, "USER0001");
    }

    /**
     * A password typed over the one an earlier answer kept replaces it, also when it is eight
     * underscores, the very text an untouched field of a fresh screen holds: USER0002, whose
     * password is eight underscores, is refused with PASSWORD and signs on once the underscores
     * are typed.
     */
    @TestTemplate
    void eightUnderscoresTypedOverAKeptPasswordAreThePasswordTyped(ScreenTestContext screen) {
        signOn(screen, "USER0002", "PASSWORD");
        assertSignOnScreen(screen, "USER0002", WRONG_PASSWORD);

        screen.fillIn("PASSWD", "________");
        screen.pressEnter();

        assertMainMenu(screen);
    }

    /**
     * Eight underscores typed over a kept password are not taken for an untouched field: after
     * 'User not found' kept the right password of USER0001, correcting the user id and typing
     * the underscores gives a wrong password; the kept one is not used.
     */
    @TestTemplate
    void eightUnderscoresTypedOverAKeptRightPasswordAreAWrongPassword(ScreenTestContext screen) {
        signOn(screen, "NOSUCHID", "PASSWORD");
        assertSignOnScreen(screen, "NOSUCHID", USER_NOT_FOUND);

        signOn(screen, "USER0001", "________");

        assertSignOnScreen(screen, "USER0001", WRONG_PASSWORD);
    }

    /**
     * A user whose stored password is eight spaces cannot sign on with the one input that would
     * match it: a password of spaces, three or eight of them, is refused with 'Please enter
     * Password ...' before the user file is read.
     */
    @TestTemplate
    void aStoredPasswordOfSpacesIsNotMatchedByAPasswordOfSpaces(ScreenTestContext screen) {
        signOn(screen, "USER0003", "        ");
        assertSignOnScreen(screen, "USER0003", ENTER_PASSWORD);

        signOn(screen, "USER0003", "   ");
        assertSignOnScreen(screen, "USER0003", ENTER_PASSWORD);
    }

    /**
     * For that user every password that reaches the comparison is wrong: the underscores of an
     * untouched field on the first screen, then PASSWORD typed over them.
     */
    @TestTemplate
    void aStoredPasswordOfSpacesIsNotMatchedByAnUntouchedOrATypedPassword(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0003");
        screen.pressEnter();
        assertSignOnScreen(screen, "USER0003", WRONG_PASSWORD);

        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
        assertSignOnScreen(screen, "USER0003", WRONG_PASSWORD);
    }

    /**
     * Blanking the password does not sign that user on either: typed and blanked again before
     * Enter it is no password.
     */
    @TestTemplate
    void aStoredPasswordOfSpacesIsNotMatchedByABlankedPassword(ScreenTestContext screen) {
        screen.fillIn("USERID", "USER0003");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.clearField("PASSWD");
        screen.pressEnter();

        assertSignOnScreen(screen, "USER0003", ENTER_PASSWORD);
    }
}
