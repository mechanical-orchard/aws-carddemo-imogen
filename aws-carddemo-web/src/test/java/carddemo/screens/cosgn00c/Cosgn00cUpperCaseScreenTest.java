package carddemo.screens.cosgn00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What putting the user id and the password in upper case changes (COSGN00C PROCESS-ENTER-KEY,
 * FUNCTION UPPER-CASE): the letters a to z, one character for one, and nothing else. Digits,
 * spaces and punctuation reach the read of the user file and the comparison of the password as
 * they were typed.
 */
@ScreenTest(config = HarnessConfig.class)
class Cosgn00cUpperCaseScreenTest extends Cosgn00cConversation {

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.USRSEC, user("A_B#1X", "Q.W-3Z!", "U"));
        data.add(ScreenData.File.USRSEC, user("ABCDEFGH", "IJKLMNOP", "U"));
        data.add(ScreenData.File.USRSEC, user("IJKLMNOP", "QRSTUVWX", "U"));
        data.add(ScreenData.File.USRSEC, user("QRSTUVWX", "YZ", "U"));
        data.add(ScreenData.File.USRSEC, user("YZ", "ABCDEFGH", "U"));
        data.add(ScreenData.File.USRSEC, user("<A&B>\"'", "PASSWORD", "U"));
    }

    /**
     * Only the letters change: 'a_b#1x' is looked up as 'A_B#1X', underscore, number sign and
     * digit untouched, and finds its record (the answer is a wrong password, not an unknown
     * user); 'a_b#1y' and 'a-b#1x' find none.
     */
    @TestTemplate
    void lettersAreCapitalizedAndDigitsAndPunctuationLeftAsTyped(ScreenTestContext screen) {
        signOn(screen, "a_b#1x", "WRONGPWD");
        assertSignOnScreen(screen, "a_b#1x", WRONG_PASSWORD);

        signOn(screen, "a_b#1y", "WRONGPWD");
        assertSignOnScreen(screen, "a_b#1y", USER_NOT_FOUND);

        signOn(screen, "a-b#1x", "WRONGPWD");
        assertSignOnScreen(screen, "a-b#1x", USER_NOT_FOUND);
    }

    /**
     * The same rule for the password: 'q.w-3z!' is compared as 'Q.W-3Z!' and signs the user on.
     */
    @TestTemplate
    void aPasswordOfLettersDigitsAndPunctuationMatchesInUpperCase(ScreenTestContext screen) {
        signOn(screen, "a_b#1x", "q.w-3z!");

        assertMainMenu(screen);
    }

    /**
     * Each of the twenty-six letters is capitalized in the user id: 'abcdefgh', 'ijklmnop',
     * 'qrstuvwx' and 'yz' find the records stored in capitals (a wrong password, not an unknown
     * user), and the refused screen shows each as it was typed.
     */
    @TestTemplate
    void everyLetterFromAToZIsCapitalizedInTheUserId(ScreenTestContext screen) {
        for (String typed : new String[] {"abcdefgh", "ijklmnop", "qrstuvwx", "yz"}) {
            signOn(screen, typed, "WRONGPWD");

            assertSignOnScreen(screen, typed, WRONG_PASSWORD);
        }
    }

    /**
     * Each of the twenty-six letters is capitalized in the password: four users whose stored
     * passwords are 'IJKLMNOP', 'QRSTUVWX', 'YZ' and 'ABCDEFGH' sign on with them typed in lower
     * case, one after the other, each leaving the main menu with F3.
     */
    @TestTemplate
    void everyLetterFromAToZIsCapitalizedInThePassword(ScreenTestContext screen) {
        String[][] users = {
            {"abcdefgh", "ijklmnop"}, {"ijklmnop", "qrstuvwx"}, {"qrstuvwx", "yz"}, {"yz", "abcdefgh"}
        };
        for (String[] user : users) {
            signOn(screen, user[0], user[1]);
            assertMainMenu(screen);

            screen.pressFunctionKey("F3");
            assertFirstScreen(screen);
        }
    }

    /**
     * Angle brackets, an ampersand and both quotation marks in a user id are data like any
     * other character: the letters between them are capitalized, the record stored with the
     * two capitals is found (a wrong password, not an unknown user), and the refused screen
     * shows the user id exactly as it was typed.
     */
    @TestTemplate
    void bracketsAmpersandAndQuotationMarksInAUserIdAreDataAndShownAsTyped(ScreenTestContext screen) {
        signOn(screen, "<a&b>\"'", "WRONGPWD");

        assertSignOnScreen(screen, "<a&b>\"'", WRONG_PASSWORD);
    }
}
