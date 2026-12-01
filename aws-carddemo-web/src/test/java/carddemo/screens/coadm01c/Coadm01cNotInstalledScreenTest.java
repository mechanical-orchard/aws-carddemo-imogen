package carddemo.screens.coadm01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Options 5 and 6, whose programs COTRTLIC and COTRTUPC are not installed (COADM01C
 * PROCESS-ENTER-KEY and PGMIDERR-ERR-PARA): the transfer fails, the menu answers 'This option
 * is not installed ...' with the number still in OPTION, and returns the communication area it
 * had prepared for the transfer, whose context is that of a first entry. The key that follows
 * is therefore not a key of the menu: whatever it is, the menu is shown anew, and only the key
 * after that is answered.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cNotInstalledScreenTest extends Coadm01cConversation {

    /**
     * Option 5 is answered on the menu: 'This option is not installed ...', OPTION '05', header
     * and option lines complete, no transfer. The message names no option.
     */
    @TestTemplate
    void optionFiveIsAnsweredOnTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "05");

        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * Option 6 is answered on the menu with the same text as option 5: 'This option is not
     * installed ...', OPTION '06', no transfer.
     */
    @TestTemplate
    void optionSixIsAnsweredOnTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "06");

        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * A single 5 or 6 is the same option: '5' is answered with the message and comes back as
     * '05', and after the menu has been shown anew '6' is answered with it and comes back as
     * '06'.
     */
    @TestTemplate
    void aSingleFiveOrSixGetsTheSameAnswer(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "5");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "6");
        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * Enter with nothing touched after the not-installed answer does not answer for the '05'
     * still in the field: the menu is shown anew, with no message and an empty OPTION. The
     * Enter after that is the menu's again and is refused for the empty field.
     */
    @TestTemplate
    void enterAfterTheNotInstalledAnswerShowsTheMenuAnew(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * An option typed over the '05' of the not-installed answer is not taken: '01' with Enter
     * shows the menu anew, not the user list. '01' with Enter once more leads to the user list.
     */
    @TestTemplate
    void anOptionTypedAfterTheNotInstalledAnswerIsNotTaken(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        choose(screen, "01");
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);
    }

    /**
     * F3 after the not-installed answer does not leave: the menu is shown anew and the
     * administrator is still signed on. F3 once more leads to the first sign-on screen.
     */
    @TestTemplate
    void f3AfterTheNotInstalledAnswerDoesNotLeave(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * F5 after the not-installed answer gets no invalid-key message: the menu is shown anew
     * with an empty message line. F5 once more is the menu's invalid key.
     */
    @TestTemplate
    void f5AfterTheNotInstalledAnswerGetsNoInvalidKeyMessage(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressFunctionKey("F5");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Clear after the not-installed answer of option 6 shows the menu anew with an empty
     * message line. Clear once more is the menu's invalid key.
     */
    @TestTemplate
    void clearAfterTheNotInstalledAnswerShowsTheMenuAnew(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);

        Keys.clear(screen);
        assertFreshMenu(screen);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * PA1 after the not-installed answer shows the menu anew with an empty message line. PA1
     * once more is the menu's invalid key.
     */
    @TestTemplate
    void pa1AfterTheNotInstalledAnswerShowsTheMenuAnew(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        Keys.pa1(screen);
        assertFreshMenu(screen);

        Keys.pa1(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * PA2 after the not-installed answer shows the menu anew with an empty message line. PA2
     * once more is the menu's invalid key.
     */
    @TestTemplate
    void pa2AfterTheNotInstalledAnswerShowsTheMenuAnew(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        Keys.pa2(screen);
        assertFreshMenu(screen);

        Keys.pa2(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Option 5 chosen again and again answers with the message and with the menu anew in turn:
     * the message, the menu, the message, the menu.
     */
    @TestTemplate
    void optionFiveChosenRepeatedlyAnswersWithTheMessageAndTheMenuInTurn(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        choose(screen, "05");
        assertFreshMenu(screen);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        choose(screen, "05");
        assertFreshMenu(screen);
    }

    /**
     * The conversation stays with the menu after the not-installed answer of option 6: Enter
     * shows the menu anew, and option 1 is then taken as usual and leads to the user list.
     */
    @TestTemplate
    void afterOptionSixTheMenuIsShownAnewAndTheNextOptionIsTaken(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);
    }

    /**
     * The not-installed message belongs to its one answer: a number refused two keys later is
     * answered with 'Please enter a valid option number...' alone, and the menu is complete
     * each time.
     */
    @TestTemplate
    void aNumberRefusedAfterTheNotInstalledAnswerGetsItsOwnMessage(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);
    }

    /**
     * A refused number typed over the '06' of the not-installed answer is not checked on that
     * key: '07' with Enter shows the menu anew with no message; '07' with Enter once more is
     * refused.
     */
    @TestTemplate
    void aRefusedNumberTypedAfterTheNotInstalledAnswerIsNotChecked(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);

        choose(screen, "07");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);
    }
}
