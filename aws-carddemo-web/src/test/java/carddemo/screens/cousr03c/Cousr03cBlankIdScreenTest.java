package carddemo.screens.cousr03c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The one check of the form (COUSR03C PROCESS-ENTER-KEY and DELETE-USER-INFO): the user id must
 * hold something that is not spaces, for Enter and for F5 alike. A blank id is answered with
 * 'User ID can NOT be empty...'; nothing is read, nothing is deleted, and the three fields that
 * show a user are sent back as the page held them. The id counts as blank when it was never
 * touched, when it holds only spaces, and when what was typed into it was blanked out or erased
 * again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr03cBlankIdScreenTest extends Cousr03cConversation {

    // ------------------------------------------------------------------ Enter

    /**
     * Enter on the form as it arrived, nothing typed: 'User ID can NOT be empty...', the four fields
     * empty, the id field open for typing, nothing read.
     */
    @TestTemplate
    void enterWithNothingTypedIsRefused(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();

        assertForm(screen, BLANK, "User ID can NOT be empty...");
        assertNobodyDeleted();
    }

    /**
     * Enter with an id of spaces, one typed or eight, is refused like an id never typed.
     */
    @TestTemplate
    void enterWithAnIdOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, " ");
        assertForm(screen, BLANK, USER_ID_EMPTY);

        fetch(screen, "        ");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * Enter with USER0002 typed and then overtyped with spaces, on a form that arrived empty: 'User
     * ID can NOT be empty...', nothing in the four fields, USER0002 not fetched.
     */
    @TestTemplate
    void enterWithAnIdTypedAndBlankedOutIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        screen.clearField("USRIDIN");

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * Enter with USER0002 typed and then erased, on a form that arrived empty: the field holds
     * nothing, 'User ID can NOT be empty...', USER0002 not fetched.
     */
    @TestTemplate
    void enterWithAnIdTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        Keys.eraseEof(screen, "USRIDIN");

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * Enter with the id of a fetched user overtyped with spaces: the refusal blanks nothing, so
     * AJITH, KUMAR and U are still shown under a blank id with 'User ID can NOT be empty...'. Enter
     * again with nothing touched gives the same page.
     */
    @TestTemplate
    void enterWithTheFetchedIdOvertypedWithSpacesIsRefusedAndTheNamesStay(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.clearField("USRIDIN");

        screen.pressEnter();
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);

        screen.pressEnter();
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * Enter with the id blanked out after 'User ID NOT found...': the refusal with all four fields
     * blank, because the failed fetch had blanked the names before.
     */
    @TestTemplate
    void enterWithTheIdBlankedOutAfterAFailedFetchIsRefusedWithFourBlankFields(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        screen.clearField("USRIDIN");

        screen.pressEnter();

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ F5

    /**
     * F5 on the form as it arrived, nothing typed: 'User ID can NOT be empty...', the four fields
     * empty; no record is read and none deleted: the file holds its ten users.
     */
    @TestTemplate
    void f5WithNothingTypedIsRefused(ScreenTestContext screen) {
        openForm(screen);

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, "User ID can NOT be empty...");
        assertNobodyDeleted();
    }

    /**
     * F5 with an id of spaces, one typed or eight, is refused and deletes nobody.
     */
    @TestTemplate
    void f5WithAnIdOfSpacesIsRefused(ScreenTestContext screen) {
        openForm(screen);

        screen.fillIn("USRIDIN", " ");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);

        screen.fillIn("USRIDIN", "        ");
        screen.pressFunctionKey("F5");
        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * F5 with USER0002 typed and then overtyped with spaces, on a form that arrived empty, is
     * refused; USER0002 is still on file.
     */
    @TestTemplate
    void f5WithAnIdTypedAndBlankedOutIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        screen.clearField("USRIDIN");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * F5 with USER0002 typed and then erased, on a form that arrived empty, is refused; USER0002 is
     * still on file.
     */
    @TestTemplate
    void f5WithAnIdTypedAndErasedIsRefused(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "USER0002");
        Keys.eraseEof(screen, "USRIDIN");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    /**
     * F5 with the id of a fetched user overtyped with spaces: 'User ID can NOT be empty...' with
     * AJITH, KUMAR and U still shown under the blank id, and USER0002 still on file. The names on the
     * page do not decide what is deleted; the id does.
     */
    @TestTemplate
    void f5WithTheFetchedIdOvertypedWithSpacesIsRefusedAndNobodyIsDeleted(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.clearField("USRIDIN");

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);
        assertNobodyDeleted();

        screen.pressFunctionKey("F5");
        assertForm(screen, new Shown("", "AJITH", "KUMAR", "U"), USER_ID_EMPTY);
        assertNobodyDeleted();
    }

    // ------------------------------------------------------------------ the only check

    /**
     * The blank test is the only check before a delete: no fetch is needed, no confirmation is asked,
     * and the type of the user does not matter. ADMIN002, an administrator, typed on the empty form
     * and F5: 'User ADMIN002 has been deleted ...'.
     */
    @TestTemplate
    void theBlankCheckIsTheOnlyCheckBeforeADelete(ScreenTestContext screen) {
        openForm(screen);
        screen.fillIn("USRIDIN", "ADMIN002");

        screen.pressFunctionKey("F5");

        assertForm(screen, BLANK, "User ADMIN002 has been deleted ...");
        assertSampleUsersWithout("ADMIN002");
    }
}
