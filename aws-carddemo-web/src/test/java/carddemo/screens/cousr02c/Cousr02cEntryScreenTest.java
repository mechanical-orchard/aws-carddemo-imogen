package carddemo.screens.cousr02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the form that updates a user is entered (COUSR02C MAIN-PARA): started with nothing
 * carried over it hands over to sign-on before it looks at the key; from the menu for
 * administrators it arrives empty; from the list of users it arrives with the selected user
 * fetched and nothing written; and every arrival starts from nothing, whatever an earlier
 * visit left.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cEntryScreenTest extends Cousr02cConversation {

    /**
     * What a start with nothing carried over leads to once sign-on has answered the key: the
     * sign-on screen with that whole message, nothing written; and the form is reached only by
     * signing on and taking option 3, where it arrives empty.
     */
    private static void assertSignOnAnswersAndTheFormIsReachedBySigningOn(ScreenTestContext screen, String message) {
        assertSignOnScreen(screen, message);
        assertNotOnScreen(screen, "Update User");
        assertNothingWritten();

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
        assertNothingWritten();
    }

    /**
     * The form started with nothing carried over shows no form: sign-on answers the Enter of the
     * task with 'Please enter User ID ...' on its own screen, CC00, nobody signed on, nothing
     * read. A sign-on from there leads to the menu, not to the form.
     */
    @StartAt("CU02")
    @TestTemplate
    void theFormStartedWithNothingCarriedOverLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen asking for the user id.
     */
    @StartAt(value = "CU02", key = "ENTER")
    @TestTemplate
    void theFormStartedWithEnterFromAClearScreenLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The form started with F3 saves nothing and goes back to no caller: the program transfers
     * to sign-on before it looks at the key, and sign-on answers F3 with its sign-off text on an
     * otherwise empty screen. No form, no menu, no sign-on screen; nothing written.
     */
    @StartAt(value = "CU02", key = "F3")
    @TestTemplate
    void theFormStartedWithF3EndsOnTheSignOffText(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
        assertNothingWritten();
    }

    /**
     * The form started with F5 saves nothing and shows no form: sign-on answers the key with
     * 'Invalid key pressed. Please see below...' on its own screen.
     */
    @StartAt(value = "CU02", key = "F5")
    @TestTemplate
    void theFormStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F4 clears nothing of its own: the sign-on screen with the
     * invalid-key message.
     */
    @StartAt(value = "CU02", key = "F4")
    @TestTemplate
    void theFormStartedWithF4ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F12 does not lead to the menu for administrators: the sign-on screen
     * with the invalid-key message.
     */
    @StartAt(value = "CU02", key = "F12")
    @TestTemplate
    void theFormStartedWithF12ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F1 is not answered by the form's own invalid-key arm: the screen is
     * that of sign-on, COSGN00C, with sign-on's invalid-key message.
     */
    @StartAt(value = "CU02", key = "F1")
    @TestTemplate
    void theFormStartedWithF1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with Clear: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CU02", key = "CLEAR")
    @TestTemplate
    void theFormStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with PA1: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CU02", key = "PA1")
    @TestTemplate
    void theFormStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /** The form started with PA2: the sign-on screen with the invalid-key message. */
    @StartAt(value = "CU02", key = "PA2")
    @TestTemplate
    void theFormStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * Option 03 of the menu for administrators arrives on the empty form: CU02 and COUSR02C in
     * the header, the five fields empty and open for typing, no message. Nothing typed on the
     * menu reaches the form and no key is looked at: Enter with nothing typed is then refused
     * with 'User ID can NOT be empty...' although the option field held 03. The password field
     * holds nothing: with id, both names and the type typed, F5 asks for the password. Nothing
     * is read or written.
     */
    @TestTemplate
    void option03OfTheAdminMenuArrivesOnTheEmptyForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "03");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNotOnScreen(screen, "Admin Menu");
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        type(screen, "USER0002", "AJITH", "KUMAR", null, "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, PASSWORD_EMPTY);
        assertNothingWritten();
    }

    /**
     * A single 3 on the menu for administrators is option 3 as well: the empty form, no message,
     * nothing of the menu on it.
     */
    @TestTemplate
    void aSingle3OnTheAdminMenuArrivesOnTheEmptyForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "3");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();
    }

    /**
     * U in the selection field of a row of the list of users arrives on the form with that user
     * fetched: USER0002 from row 7 in the user id, AJITH, KUMAR and U beside it, 'Press PF5 key
     * to save your updates ...'. The password of the record is in the dark field: F5 with
     * nothing typed finds nothing to change. The selection writes nothing.
     */
    @TestTemplate
    void uOnARowOfTheListArrivesWithThatUserFetched(ScreenTestContext screen) {
        openList(screen);

        select(screen, 7, "U");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "List Users");
        assertNotOnScreen(screen, "PASSWORD");
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * A lower-case u selects as U does: row 3 arrives with ADMIN003 RAYMOND WHITMORE, an
     * administrator, fetched; nothing written.
     */
    @TestTemplate
    void lowerCaseUOnARowOfTheListArrivesWithThatUserFetched(ScreenTestContext screen) {
        openList(screen);

        select(screen, 3, "u");

        assertForm(screen, new Shown("ADMIN003", "RAYMOND", "WHITMORE", "A"), PRESS_F5);
        assertNothingWritten();
    }

    /**
     * A user selected on the list who has been deleted since the list page was sent arrives as
     * not found: the selected id in the user id, no names, no type, 'User ID NOT found...'. The
     * form then works as after any failed fetch: USER0003 typed and Enter shows that user.
     * Nothing is written and USER0002 is not put back.
     */
    @TestTemplate
    void aUserSelectedOnTheListWhoIsNoLongerOnFileArrivesAsNotFound(ScreenTestContext screen) {
        openList(screen);
        deleteUser("USER0002");

        select(screen, 7, "U");
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);
        assertNoRecord("USER0002");

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNoRecord("USER0002");
        assertUnchanged("USER0003");
    }

    /**
     * Of what the list held only the selected id reaches the form: with USER0003 typed in the
     * list's search field and U in row 7, the form shows USER0002, the selection, not the search
     * id.
     */
    @TestTemplate
    void onlyTheSelectionOfTheListReachesTheForm(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0003");

        select(screen, 7, "U");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "USER0003");
        assertNotOnScreen(screen, "LAURITZ");
        assertNothingWritten();
    }

    /**
     * The program does not ask who is signed on: another administrator, ADMIN005, arrives by
     * option 3 on the same empty form, field for field, fetches USER0002 and saves a new first
     * name as ADMIN001 would.
     */
    @TestTemplate
    void anotherAdministratorArrivesOnTheSameFormAndSaves(ScreenTestContext screen) {
        openFormAs(screen, "ADMIN005");

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");

        assertForm(screen, AJITH_KUMAR.withFirstName("ARJUN"), USER0002_UPDATED);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * A regular user never arrives on the form: USER0001 is taken to the main menu by sign-on,
     * which offers no update of users, and only an administrator, who is taken to the menu for
     * administrators, reaches the form by its option 3.
     */
    @TestTemplate
    void aRegularUserArrivesOnTheMainMenuAndAnAdministratorReachesTheForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMainMenu(screen);
        assertNotOnScreen(screen, "User Update");

        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
        assertNothingWritten();
    }

    /**
     * The selection of the list is used once, on arrival. After F4 has blanked the form, Enter
     * is refused with 'User ID can NOT be empty...' instead of fetching USER0002 a second time,
     * and F5 is refused the same way instead of saving to that user; USER0003 typed and Enter
     * then shows LAURITZ ALME.
     */
    @TestTemplate
    void theSelectionOfTheListIsUsedOnceOnArrival(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNothingWritten();
    }

    /**
     * Every key on the shown form is answered for itself: the program remembers no fetch, no
     * refusal and no save. After a refusal, a fetch, an invalid key, a save and a clear, each
     * next key works on what the page holds alone: F5 after F4 saves nothing of the user saved
     * before, and USER0003 typed and Enter shows that user.
     */
    @TestTemplate
    void everyKeyOnTheShownFormIsAnsweredForItself(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        screen.pressFunctionKey("F1");
        assertForm(screen, AJITH_KUMAR, INVALID_KEY);

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName("ARJUN"), USER0002_UPDATED);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * Nothing of an earlier visit is left on the next one. With USER0002 fetched and a new first
     * name typed, F12 and option 03 again arrive on the empty form: no id, no names, no message,
     * and nothing was written.
     */
    @TestTemplate
    void aVisitLeftWithF12LeavesNothingForTheNext(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "CHANGED");

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "03");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNothingWritten();

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNothingWritten();
    }

    /**
     * After a save the next visit starts empty too: 'User USER0002 has been updated ...', F12,
     * option 03: the empty form with no message, and the record stays as saved.
     */
    @TestTemplate
    void aVisitAfterASaveStartsEmpty(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName("ARJUN"), USER0002_UPDATED);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "03");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNotOnScreen(screen, "has been updated");
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * A selection made on the list is gone once the form was left for the menu: from the list
     * with USER0002, F12, then option 03 arrives on the empty form with nobody fetched, and F3
     * from there leads to the menu, the caller of this visit, not to the list.
     */
    @TestTemplate
    void aSelectionMadeOnTheListIsGoneAfterLeavingByTheMenu(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "03");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNothingWritten();
    }

    /**
     * A second selection shows the second user only: from the list with USER0002, F3 back to
     * the list, U in row 8: the form shows USER0003 LAURITZ ALME and nothing of USER0002.
     */
    @TestTemplate
    void aSecondSelectionShowsTheSecondUserOnly(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F3");
        assertFirstListPage(screen, SAMPLE_USERS);
        select(screen, 8, "U");

        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNotOnScreen(screen, "AJITH");
        assertNothingWritten();
    }
}
