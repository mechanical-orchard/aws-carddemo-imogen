package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.TestTemplate;

/**
 * Which keys of the programs behind options 1 to 5 bring a user back to the main menu
 * (COMEN01C). Account View, Account Update, the card list, Card View and Card Update translate
 * the key pressed with the shared paragraph YYYY-STORE-PFKEY (CSSTRPFY) and leave for the menu
 * on F3 and on F15, its twin, only. Every other function key is answered by the program itself
 * as Enter is, on what was typed; Clear, PA1 and PA2 as Enter with nothing received. The menu
 * is not shown until F3 is pressed.
 *
 * <p>Each test presses all of these keys in one visit: a function key with '1' typed as the
 * account number, which the program refuses as a number of the wrong length, then a key with
 * the field blanked or one of Clear, PA1 and PA2, which the program answers as it answers no
 * input, and so on in turn.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cCallerKeysScreenTest extends Comen01cConversation {

    private static final String NO_INPUT = "No input received";
    private static final String BAD_ACCOUNT_FILTER = "ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER";

    /** Every key but Enter, F3 and F15: F1, F2, F4 to F14, F16 to F24, Clear, PA1 and PA2. */
    private static final List<String> OTHER_KEYS = List.of(
            "F1", "CLEAR", "F2", "PA1", "F4", "PA2", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
            "F13", "F14", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24");

    /**
     * Presses every key of {@link #OTHER_KEYS} on the program entered from the menu. A
     * function key is sent in turn with '1' typed in the account number and with the account
     * number blanked; Clear, PA1 and PA2 send no field.
     *
     * @param accountRefused what the program shows after a function key with '1' typed
     * @param nothingReceived what it shows after a function key with the field blanked and
     *     after Clear, PA1 and PA2
     */
    private static void pressEveryOtherKey(ScreenTestContext screen,
            Consumer<ScreenTestContext> accountRefused, Consumer<ScreenTestContext> nothingReceived) {
        boolean refused = false;
        for (String key : OTHER_KEYS) {
            switch (key) {
                case "CLEAR" -> Keys.clear(screen);
                case "PA1" -> Keys.pa1(screen);
                case "PA2" -> Keys.pa2(screen);
                default -> {
                    if (refused) {
                        screen.clearField("ACCTSID");
                    } else {
                        screen.fillIn("ACCTSID", "1");
                    }
                    screen.pressFunctionKey(key);
                }
            }
            refused = key.startsWith("F") && !refused;
            if (refused) {
                accountRefused.accept(screen);
            } else {
                nothingReceived.accept(screen);
            }
        }
    }

    /**
     * Account View, entered by option 1: no key but F3 and F15 leads to the menu. Each other
     * function key is taken as Enter ('1' as account number: 'Account Filter must  be a
     * non-zero 11 digit number'; nothing typed: 'No input received'), Clear, PA1 and PA2 as
     * Enter with nothing received; F3 then comes back to the menu shown anew.
     */
    @TestTemplate
    void noOtherKeyOfAccountViewLeadsToTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "01");
        assertAccountView(screen);

        pressEveryOtherKey(screen,
                refused -> {
                    refused.assertScreenId("COACTVWC");
                    shows(refused, "TRNNAME", "CAVW");
                    shows(refused, "ACCTSID", "1");
                    shows(refused, "ERRMSG", "Account Filter must  be a non-zero 11 digit number");
                },
                nothing -> {
                    nothing.assertScreenId("COACTVWC");
                    shows(nothing, "TRNNAME", "CAVW");
                    shows(nothing, "ERRMSG", NO_INPUT);
                });

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Account Update, entered by option 2: no key but F3 and F15 leads to the menu. Each other
     * function key, F5 and F12 included while no account has been fetched, is taken as Enter
     * ('1' as account number: 'Account Number if supplied must be a 11 digit Non-Zero Number';
     * nothing typed: 'No input received'), Clear, PA1 and PA2 as Enter with nothing received;
     * F3 then comes back to the menu shown anew.
     */
    @TestTemplate
    void noOtherKeyOfAccountUpdateLeadsToTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "02");
        assertAccountUpdate(screen);

        pressEveryOtherKey(screen,
                refused -> {
                    refused.assertScreenId("COACTUPC");
                    shows(refused, "TRNNAME", "CAUP");
                    shows(refused, "ACCTSID", "1");
                    shows(refused, "ERRMSG", "Account Number if supplied must be a 11 digit Non-Zero Number");
                },
                nothing -> {
                    nothing.assertScreenId("COACTUPC");
                    shows(nothing, "TRNNAME", "CAUP");
                    shows(nothing, "ERRMSG", NO_INPUT);
                });

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The card list, entered by option 3: no key but F3 and F15 leads to the menu. F7 and F8
     * (F19 and F20 too) page within the list and every other key is taken as Enter: with '1'
     * as account filter the list answers 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT
     * NUMBER', with no filter it shows its cards again; F3 then comes back to the menu shown
     * anew.
     */
    @TestTemplate
    void noOtherKeyOfTheCardListLeadsToTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "03");
        assertCardList(screen);

        pressEveryOtherKey(screen,
                refused -> {
                    refused.assertScreenId("COCRDLIC");
                    shows(refused, "TRNNAME", "CCLI");
                    shows(refused, "ACCTSID", "1");
                    shows(refused, "ERRMSG", BAD_ACCOUNT_FILTER);
                },
                nothing -> {
                    nothing.assertScreenId("COCRDLIC");
                    shows(nothing, "TRNNAME", "CCLI");
                    shows(nothing, "ACCTSID", "");
                    shows(nothing, "CRDNUM1", CARD);
                    shows(nothing, "CRDNUM3", OTHER_CARD);
                });

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Card View, entered by option 4: no key but F3 and F15 leads to the menu. Each other
     * function key is taken as Enter ('1' as account number: 'ACCOUNT FILTER,IF SUPPLIED MUST
     * BE A 11 DIGIT NUMBER'; nothing typed: 'No input received'), Clear, PA1 and PA2 as Enter
     * with nothing received; F3 then comes back to the menu shown anew.
     */
    @TestTemplate
    void noOtherKeyOfCardViewLeadsToTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "04");
        assertCardView(screen);

        pressEveryOtherKey(screen,
                refused -> {
                    refused.assertScreenId("COCRDSLC");
                    shows(refused, "TRNNAME", "CCDL");
                    shows(refused, "ERRMSG", BAD_ACCOUNT_FILTER);
                },
                nothing -> {
                    nothing.assertScreenId("COCRDSLC");
                    shows(nothing, "TRNNAME", "CCDL");
                    shows(nothing, "ERRMSG", NO_INPUT);
                });

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Card Update, entered by option 5: no key but F3 and F15 leads to the menu. Each other
     * function key, F5 and F12 included while no card has been fetched, is taken as Enter ('1'
     * as account number: 'ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER'; nothing
     * typed: 'No input received'), Clear, PA1 and PA2 as Enter with nothing received; F3 then
     * comes back to the menu shown anew.
     */
    @TestTemplate
    void noOtherKeyOfCardUpdateLeadsToTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "05");
        assertCardUpdate(screen);

        pressEveryOtherKey(screen,
                refused -> {
                    refused.assertScreenId("COCRDUPC");
                    shows(refused, "TRNNAME", "CCUP");
                    shows(refused, "ACCTSID", "1");
                    shows(refused, "ERRMSG", BAD_ACCOUNT_FILTER);
                },
                nothing -> {
                    nothing.assertScreenId("COCRDUPC");
                    shows(nothing, "TRNNAME", "CCUP");
                    shows(nothing, "ERRMSG", NO_INPUT);
                });

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }
}
