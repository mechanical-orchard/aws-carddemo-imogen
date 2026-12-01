package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the menu (COMEN01C MAIN-PARA, EVALUATE EIBAID): Enter takes the option, F3 leaves
 * for the sign-on screen, and every other key, Clear and the PA keys included, is answered
 * with 'Invalid key pressed. Please see below...' on the menu, where OPTION shows what the key
 * brought with it.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cKeysScreenTest extends Comen01cConversation {

    /** Enter with an option typed takes it: 06 leads to the transaction list. */
    @TestTemplate
    void enterTakesTheOptionTyped(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /**
     * Only Enter selects. A valid option sent with F4 stays on the menu with the invalid-key
     * message and the option still in the field; Enter with nothing touched then takes it and
     * leads to the transaction list.
     */
    @TestTemplate
    void aValidOptionSentWithAnotherKeySelectsNothingUntilEnter(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.fillIn("OPTION", "06");
        screen.pressFunctionKey("F4");
        assertMenu(screen, "06", INVALID_KEY);

        screen.pressEnter();

        assertTransactionList(screen);
    }

    /**
     * F3 on the menu as it arrived leads to the first sign-on screen: CC00, COSGN00C, an empty
     * user id and no message, not the sign-off text.
     */
    @TestTemplate
    void f3LeadsToTheFirstSignOnScreen(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /** F3 uses nothing of the screen: with a valid option typed it still leaves for sign-on, not for option 6. */
    @TestTemplate
    void f3IgnoresAValidOptionTyped(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /** F3 after a refused number leaves for the first sign-on screen with no message. */
    @TestTemplate
    void f3AfterARefusedNumberLeadsToTheFirstSignOnScreen(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /** F3 with letters typed in OPTION leaves for the first sign-on screen: nothing is checked. */
    @TestTemplate
    void f3IgnoresLettersTyped(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "ZZ");

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /**
     * F3 ends the signed-on state: the sign-on screen it leads to knows nobody, and the menu is
     * reached again only by signing on again.
     */
    @TestTemplate
    void afterF3TheUserSignsOnAgainToReachTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        signOn(screen, "USER0001");

        assertFreshMenu(screen);
    }

    /**
     * F1, F2 and F4 to F12 are each an invalid key: the menu again with 'Invalid key pressed.
     * Please see below...', header and option lines as before, and the option typed still in
     * the field: nothing is evaluated, F12 does not cancel.
     */
    @TestTemplate
    void f1F2AndF4ToF12AreInvalidKeys(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        for (int key = 1; key <= 12; key++) {
            if (key == 3) {
                continue;
            }
            screen.fillIn("OPTION", "06");
            screen.pressFunctionKey("F" + key);
            assertMenu(screen, "06", INVALID_KEY);
        }
    }

    /**
     * F13 to F24 are each an invalid key as well: F15 is not F3 here and F24 does not exit; the
     * option typed stays in the field and nothing is evaluated.
     */
    @TestTemplate
    void f13ToF24AreInvalidKeys(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        for (int key = 13; key <= 24; key++) {
            screen.fillIn("OPTION", "06");
            screen.pressFunctionKey("F" + key);
            assertMenu(screen, "06", INVALID_KEY);
        }
    }

    /**
     * An invalid key on the menu as it arrived leaves OPTION empty; Enter with nothing typed is
     * then refused for itself, and a valid option after that is taken.
     */
    @TestTemplate
    void anInvalidKeyWithNothingTypedLeavesTheOptionEmpty(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "09");
        assertReports(screen);
    }

    /**
     * After an invalid key OPTION shows what was received, untouched by the program: 12 typed
     * comes back as 12 although it is no option, and two spaces come back as a blank field.
     */
    @TestTemplate
    void anInvalidKeyShowsWhatWasTypedUnchecked(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "12");
        screen.pressFunctionKey("F5");
        assertMenu(screen, "12", INVALID_KEY);

        screen.fillIn("OPTION", "  ");
        screen.pressFunctionKey("F7");
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Clear with an option typed: no field is sent, so the menu comes back complete with the
     * invalid-key message and an empty OPTION; the '06' is gone and nothing was selected. A
     * valid option with Enter works afterward.
     */
    @TestTemplate
    void clearIsAnInvalidKeyAndEmptiesTheOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);

        choose(screen, "06");
        assertTransactionList(screen);
    }

    /**
     * Clear after a refused number: the invalid-key message replaces the refusal and OPTION is
     * empty, not '12'. Enter with nothing touched then has no number to check.
     */
    @TestTemplate
    void clearAfterARefusedNumberShowsNeitherTheNumberNorTheRefusal(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * PA1 with an option typed is answered as Clear is: the menu with the invalid-key message
     * and an empty OPTION, no transfer; the user is still on the menu and option 11 gets its
     * answer.
     */
    @TestTemplate
    void pa1IsAnInvalidKeyAndEmptiesTheOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");

        Keys.pa1(screen);
        assertMenu(screen, "", INVALID_KEY);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * PA2 with an option typed is answered the same way: the invalid-key message, an empty
     * OPTION, no transfer; F3 afterward still leaves for the sign-on screen.
     */
    @TestTemplate
    void pa2IsAnInvalidKeyAndEmptiesTheOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");

        Keys.pa2(screen);
        assertMenu(screen, "", INVALID_KEY);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }
}
