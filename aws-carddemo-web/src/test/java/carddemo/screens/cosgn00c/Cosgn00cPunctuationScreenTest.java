package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The punctuation marks a keyboard has beside its letters, typed between letters in the user id
 * and in the password (COSGN00C PROCESS-ENTER-KEY, FUNCTION UPPER-CASE; READ-USER-SEC-FILE). The
 * letters are put in upper case and every mark reaches the read of the user file and the
 * comparison of the password as it was typed: the commercial at, the grave accent, the braces,
 * the vertical bar, the tilde and the backslash, which stand next to the letters in a character
 * table, are no more letters than the dollar sign or the comma.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cPunctuationScreenTest extends Cosgn00cConversation {

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.USRSEC, user("@A`B{C|D", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("}E~F\\G$H", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("%I(J)K*L", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("+M,N/O:P", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user(";Q=R?S", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("MARKUSR1", "@P`Q{R|S", "U"));
        data.add(ScreenData.File.USRSEC, user("MARKUSR2", "}T~U\\V$W", "U"));
    }

    /**
     * Five user ids of letters and marks, typed with the letters in lower case, each find the
     * record stored with the letters in capitals and the same marks (the answer is a wrong
     * password, not an unknown user), and the refused screen shows each as it was typed.
     */
    @TestTemplate
    void everyOtherPunctuationMarkInAUserIdStaysAsTypedBetweenCapitalizedLetters(ScreenTestContext screen) {
        for (String typed : new String[] {"@a`b{c|d", "}e~f\\g$h", "%i(j)k*l", "+m,n/o:p", ";q=r?s"}) {
            signOn(screen, typed, "WRONGPWD");

            assertSignOnScreen(screen, typed, WRONG_PASSWORD);
        }
    }

    /**
     * A mark is not exchanged for the one that stands beside it or looks like it: with the
     * vertical bar typed as a closing brace, the grave accent as an apostrophe, the commercial
     * at as a grave accent, the tilde as a hyphen or the backslash as a slash, no record is
     * found.
     */
    @TestTemplate
    void aUserIdWithOneMarkTypedAsItsNeighborIsNotFound(ScreenTestContext screen) {
        for (String typed : new String[] {"@a`b{c}d", "@a'b{c|d", "`a`b{c|d", "}e-f\\g$h", "}e~f/g$h"}) {
            signOn(screen, typed, "PASSWORD");

            assertSignOnScreen(screen, typed, USER_NOT_FOUND);
        }
    }

    /**
     * The same for the password: '@p`q{r}s' is wrong against the stored '@P`Q{R|S', which the
     * password typed with its own marks and small letters matches; the second user signs on
     * with '}t~u\v$w' against '}T~U\V$W'.
     */
    @TestTemplate
    void aPasswordOfLettersAndMarksMatchesWithItsLettersCapitalizedAndItsMarksAsTyped(ScreenTestContext screen) {
        signOn(screen, "markusr1", "@p`q{r}s");
        assertSignOnScreen(screen, "markusr1", WRONG_PASSWORD);

        signOn(screen, "markusr1", "@p`q{r|s");
        assertMainMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstScreen(screen);

        signOn(screen, "markusr2", "}t~u\\v$w");
        assertMainMenu(screen);
    }
}
