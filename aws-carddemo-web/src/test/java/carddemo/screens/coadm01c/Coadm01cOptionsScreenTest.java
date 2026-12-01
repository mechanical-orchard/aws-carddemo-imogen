package carddemo.screens.coadm01c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the options lead (COADM01C PROCESS-ENTER-KEY, the table of COADM02Y): options 1 to 4
 * transfer to the user list, User Add, User Update and User Delete, each handed the menu as
 * the calling program and nothing selected, so that each starts with its first screen and its
 * own F3 leads back here.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cOptionsScreenTest extends Coadm01cConversation {

    /**
     * Option 1, User List (Security): '01' with Enter shows the user list under CU00, its first
     * page from the start of the file, no search id and nothing selected. Its F3 leads back to
     * the menu.
     */
    @TestTemplate
    void optionOneLeadsToTheUserList(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Option 2, User Add (Security): '02' with Enter shows the empty add form under CU01, with
     * no message. Its F3 leads back to the menu.
     */
    @TestTemplate
    void optionTwoLeadsToUserAdd(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertUserAdd(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Option 3, User Update (Security): '03' with Enter shows the update form under CU02 asking
     * for a user id, no user shown and no message: no user is selected for it. Handed the menu
     * as the calling program, its F3 leads back to the menu.
     */
    @TestTemplate
    void optionThreeLeadsToTheEmptyUpdateForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "03");
        assertUserUpdate(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Option 4, User Delete (Security): '04' with Enter shows the delete form under CU03 asking
     * for a user id, no user shown and no message: no user is selected for it. Handed the menu
     * as the calling program, its F3 leads back to the menu.
     */
    @TestTemplate
    void optionFourLeadsToTheEmptyDeleteForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "04");
        assertUserDelete(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * An option taken after other answers is handed over the same way: after a refused number
     * and an invalid key, option 3 shows the empty update form, and nothing of the '07' or of
     * the messages goes with it.
     */
    @TestTemplate
    void anOptionTakenAfterOtherAnswersStartsItsProgramTheSameWay(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);
        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "03");

        assertUserUpdate(screen);
    }
}
