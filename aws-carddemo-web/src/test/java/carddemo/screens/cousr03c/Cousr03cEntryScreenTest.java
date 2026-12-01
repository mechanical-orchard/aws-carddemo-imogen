package carddemo.screens.cousr03c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * How the form that deletes a user is entered (COUSR03C MAIN-PARA): started with nothing
 * carried over it hands over to sign-on before it looks at the key; from the menu for
 * administrators it arrives empty; from the list of users it arrives with the selected user
 * fetched and nothing deleted; and every arrival starts from nothing, whatever an earlier
 * visit left.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cEntryScreenTest extends Cousr03cConversation {

    /**
     * What a start with nothing carried over leads to once sign-on has answered the key: the
     * sign-on screen with that whole message, nobody deleted; and the form is reached only by
     * signing on and taking option 4, where it arrives empty.
     */
    private static void assertSignOnAnswersAndTheFormIsReachedBySigningOn(ScreenTestContext screen, String message) {
        assertSignOnScreen(screen, message);
        assertNotOnScreen(screen, "Delete User");
        assertNobodyDeleted();

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertFreshForm(screen);
        assertNobodyDeleted();
    }

    /**
     * The form started with nothing carried over shows no form: sign-on answers the Enter of the task
     * with 'Please enter User ID ...' on its own screen, CC00, nobody signed on, nothing read. A
     * sign-on from there leads to the menu, not to the form.
     */
    @StartAt("CU03")
    @TestTemplate
    void theFormStartedWithNothingCarriedOverLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the sign-on
     * screen asking for the user id.
     */
    @StartAt(value = "CU03", key = "ENTER")
    @TestTemplate
    void theFormStartedWithEnterFromAClearScreenLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, ENTER_USER_ID);
    }

    /**
     * The form started with F3 does not go back to any caller: the program transfers to sign-on
     * before it looks at the key, and sign-on answers F3 with its sign-off text on an otherwise empty
     * screen. No form, no menu, no sign-on screen; nobody deleted.
     */
    @StartAt(value = "CU03", key = "F3")
    @TestTemplate
    void theFormStartedWithF3EndsOnTheSignOffText(ScreenTestContext screen) {
        assertOnlyTheSignOffText(screen);
        assertNobodyDeleted();
    }

    /**
     * The form started with F5 deletes nobody and shows no form: sign-on answers the key with
     * 'Invalid key pressed. Please see below...' on its own screen.
     */
    @StartAt(value = "CU03", key = "F5")
    @TestTemplate
    void theFormStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F4 clears nothing of its own: the sign-on screen with the invalid-key
     * message.
     */
    @StartAt(value = "CU03", key = "F4")
    @TestTemplate
    void theFormStartedWithF4ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F12 does not lead to the menu for administrators: the sign-on screen with
     * the invalid-key message.
     */
    @StartAt(value = "CU03", key = "F12")
    @TestTemplate
    void theFormStartedWithF12ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with F1 is not answered by the form's own invalid-key arm: the screen is that
     * of sign-on, COSGN00C, with sign-on's invalid-key message.
     */
    @StartAt(value = "CU03", key = "F1")
    @TestTemplate
    void theFormStartedWithF1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with Clear: the sign-on screen with the invalid-key message.
     */
    @StartAt(value = "CU03", key = "CLEAR")
    @TestTemplate
    void theFormStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with PA1: the sign-on screen with the invalid-key message.
     */
    @StartAt(value = "CU03", key = "PA1")
    @TestTemplate
    void theFormStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * The form started with PA2: the sign-on screen with the invalid-key message.
     */
    @StartAt(value = "CU03", key = "PA2")
    @TestTemplate
    void theFormStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnAnswersAndTheFormIsReachedBySigningOn(screen, INVALID_KEY);
    }

    /**
     * Option 04 of the menu for administrators arrives on the empty form: CU03 and COUSR03C in the
     * header, the user id empty and open for typing, first name, last name and type empty and
     * protected, no message. Nothing typed on the menu reaches the form: the user id is empty
     * although the option field held 04. Nothing is read or deleted.
     */
    @TestTemplate
    void optionFourOfTheAdminMenuArrivesOnTheEmptyForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "04");

        assertForm(screen, BLANK, NO_MESSAGE);
        assertNobodyDeleted();
    }

    /**
     * The program does not ask who is signed on: another administrator, ADMIN005, arrives by option 4
     * on the same empty form, field for field, fetches USER0002 and deletes that user as ADMIN001
     * would.
     */
    @TestTemplate
    void anotherAdministratorArrivesOnTheSameFormAndDeletes(ScreenTestContext screen) {
        signOn(screen, "ADMIN005");
        assertFreshMenu(screen);
        choose(screen, "4");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER0002_DELETED);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * A regular user never arrives on the form: USER0001 is taken to the main menu by sign-on, and
     * only an administrator, who is taken to the menu for administrators, reaches the form by its
     * option 4.
     */
    @TestTemplate
    void aRegularUserArrivesOnTheMainMenuAndAnAdministratorReachesTheForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "OPTN004", "04. Credit Card View");
        assertNotOnScreen(screen, "User Delete");

        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, NO_MESSAGE);
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertFreshForm(screen);
        assertNobodyDeleted();
    }

    /**
     * D in the selection field of a row of the list of users arrives on the form with that user
     * fetched: USER0002 from row 7 in the user id, AJITH, KUMAR and U beside it, 'Press PF5 key to
     * delete this user ...'. The selection deletes nothing: USER0002 is still on file.
     */
    @TestTemplate
    void dOnARowOfTheListArrivesWithThatUserShownAndDeletesNothing(ScreenTestContext screen) {
        openList(screen);

        select(screen, 7, "D");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "List Users");
        assertNobodyDeleted();
    }

    /**
     * A lower-case d selects as D does: row 8 arrives with USER0003 LAURITZ ALME shown, nothing
     * deleted.
     */
    @TestTemplate
    void lowerCaseDOnARowOfTheListArrivesWithThatUserShown(ScreenTestContext screen) {
        openList(screen);

        select(screen, 8, "d");

        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNobodyDeleted();
    }

    /**
     * A user selected on the list who has been deleted since the list page was sent arrives as not
     * found: the selected id in the user id, no names, no type, 'User ID NOT found...'. The form then
     * works as after any failed fetch: USER0003 typed and Enter shows that user.
     */
    @TestTemplate
    void aUserSelectedOnTheListWhoIsNoLongerOnFileArrivesAsNotFound(ScreenTestContext screen) {
        openList(screen);
        deleteUser("USER0002");

        select(screen, 7, "D");
        assertForm(screen, idOnly("USER0002"), NOT_FOUND);
        assertSampleUsersWithout("USER0002");

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * Of what the list held only the selected id reaches the form: with USER0003 typed in the list's
     * search field and D in row 7, the form shows USER0002, the selection, not the search id.
     */
    @TestTemplate
    void onlyTheSelectionOfTheListReachesTheForm(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0003");

        select(screen, 7, "D");

        assertForm(screen, AJITH_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "USER0003");
        assertNobodyDeleted();
    }

    /**
     * The selection of the list is used once, on arrival. After F4 has blanked the form, Enter is
     * refused with 'User ID can NOT be empty...' instead of fetching USER0002 a second time, and F5
     * is refused the same way instead of deleting that user; USER0003 typed and Enter then shows
     * LAURITZ ALME.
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
        assertNobodyDeleted();

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNobodyDeleted();
    }

    /**
     * Every key on the shown form is answered for itself: the program remembers no fetch and no
     * earlier answer. After a refusal, a fetch, an invalid key and a clear, each next key works on
     * what the page holds alone.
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

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();

        fetch(screen, "USER0003");
        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0003_DELETED);
        assertSampleUsersWithout("USER0003");
    }

    /**
     * Nothing of an earlier visit is left on the next one. With USER0002 fetched, F12 and option 04
     * again arrive on the empty form: no id, no names, no message. After a delete, F12 and option 04
     * arrive on the empty form as well, without the success message.
     */
    @TestTemplate
    void nothingOfAnEarlierVisitIsLeftOnTheNextOne(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "USER0002");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER0002_DELETED);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertSampleUsersWithout("USER0002");
    }

    /**
     * A selection made on the list is gone once the form was left for the menu: from the list with
     * USER0002, F12, then option 04 arrives on the empty form with nobody fetched, and F3 from there
     * leads to the menu, the caller of this visit, not to the list.
     */
    @TestTemplate
    void aSelectionMadeOnTheListIsGoneAfterLeavingByTheMenu(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F12");
        assertFreshMenu(screen);
        choose(screen, "04");
        assertForm(screen, BLANK, NO_MESSAGE);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertNobodyDeleted();
    }

    /**
     * A second selection shows the second user only: from the list with USER0002, F3 back to the
     * list, D in row 8: the form shows USER0003 LAURITZ ALME and nothing of USER0002.
     */
    @TestTemplate
    void aSecondSelectionShowsTheSecondUserOnly(ScreenTestContext screen) {
        openFormFromTheListWithUser0002(screen);

        screen.pressFunctionKey("F3");
        assertFirstListPage(screen, SAMPLE_IDS);
        select(screen, 8, "D");

        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNotOnScreen(screen, "AJITH");
        assertNobodyDeleted();
    }
}
