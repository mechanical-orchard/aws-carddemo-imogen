package carddemo.screens.comen01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the menu looks like from one answer to the next (COMEN01C SEND-MENU-SCREEN,
 * POPULATE-HEADER-INFO, BUILD-MENU-OPTIONS): header and option lines are built anew for every
 * send, the message belongs to one answer only, protection never changes, and the program
 * neither reads nor writes any file.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cPageScreenTest extends Comen01cConversation {

    /**
     * Header, option lines and protection are the same in every state the menu can be in: as it
     * arrives, after 'Please enter a valid option number...', after 'Invalid key pressed. Please
     * see below...', after 'This option Pending Authorization View is not installed...' and
     * after Clear. Each time CM00, COMEN01C, the two titles, date and time, the eleven lines
     * with their leading zeros, an empty twelfth line, and OPTION the one field that can be
     * typed into; no field is hidden.
     */
    @TestTemplate
    void headerOptionLinesAndProtectionAreTheSameInEveryState(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "12", INVALID_KEY);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * The twelfth line is on the screen and stays empty: the table has eleven entries, so after
     * a refused 12 no twelfth option appears either.
     */
    @TestTemplate
    void theTwelfthLineStaysEmpty(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        shows(screen, "OPTN012", "");
        screen.assertNotEditable("OPTN012");

        choose(screen, "12");

        assertMenu(screen, "12", INVALID_OPTION);
        shows(screen, "OPTN011", "11. Pending Authorization View");
        shows(screen, "OPTN012", "");
        screen.assertNotEditable("OPTN012");
    }

    /**
     * The option lines are the same for every user: a user of type 'X' sees all eleven lines,
     * option 11 included although its program is not installed, on the menu as it arrives and
     * after an invalid key.
     */
    @TestTemplate
    void theOptionLinesAreTheSameForAUserOfAnotherType(ScreenTestContext screen) {
        signOn(screen, "TYPEX001");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F9");

        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * A message is shown once, for the answer it belongs to: the refusal of 12 is replaced by
     * the invalid-key message of F5, that by the not-installed message of 11, and after a
     * transfer by 06 and the return by F3 the menu has no message at all.
     */
    @TestTemplate
    void eachMessageIsReplacedByTheNextAnswer(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "12", INVALID_KEY);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        choose(screen, "06");
        assertTransactionList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * Each of the three messages on its own menu, and none carried into the next answer: 13 is
     * refused, F24 is an invalid key, 11 is not installed, and 00 is refused with the first
     * message again.
     */
    @TestTemplate
    void theThreeMessagesOfTheMenu(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "13");
        assertMenu(screen, "13", INVALID_OPTION);

        screen.pressFunctionKey("F24");
        assertMenu(screen, "13", INVALID_KEY);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);
    }

    /**
     * No message changes what can be typed where: after Enter with nothing typed, after 12,
     * after 11 and after F5 OPTION is open and every other field closed, as on the menu that
     * arrived.
     */
    @TestTemplate
    void noMessageChangesTheOptionField(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "11", INVALID_KEY);
    }

    /**
     * What OPTION shows when the menu is sent again: the number the program read after Enter,
     * what was received after an invalid function key, nothing after Clear, and nothing on an
     * arrival. The value an invalid key left in the field is still there for Enter.
     */
    @TestTemplate
    void whatTheOptionFieldShowsOnEachKindOfAnswer(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);

        screen.fillIn("OPTION", "09");
        screen.pressFunctionKey("F5");
        assertMenu(screen, "09", INVALID_KEY);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);

        screen.fillIn("OPTION", "09");
        screen.pressFunctionKey("F8");
        assertMenu(screen, "09", INVALID_KEY);

        screen.pressEnter();
        assertReports(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The menu reads no file: with the signed-on user's record deleted from the user file since
     * the sign-on it answers as for any user. Enter with nothing typed, 12 and F5 get their
     * three answers and nobody is sent to the sign-on screen.
     */
    @TestTemplate
    void theMenuAnswersTheSameWhenTheUsersRecordIsGone(ScreenTestContext screen) throws Exception {
        signOn(screen, "USER0002");
        assertFreshMenu(screen);
        deleteUser("USER0002");

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "12", INVALID_KEY);

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * With the user's record gone the options still transfer, and the exit still leads to the
     * first sign-on screen.
     */
    @TestTemplate
    void withTheUsersRecordGoneTheOptionsStillTransfer(ScreenTestContext screen) throws Exception {
        signOn(screen, "USER0002");
        assertFreshMenu(screen);
        deleteUser("USER0002");

        choose(screen, "06");
        assertTransactionList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * The menu writes nothing: after an arrival, Enter with nothing typed, 12, 11, an invalid
     * key, Clear and the exit to sign-on, every record of the six data files is what it was.
     */
    @TestTemplate
    void aConversationOnTheMenuChangesNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.USER);
        assertFreshMenu(screen);
        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);
        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
        screen.pressFunctionKey("F5");
        assertMenu(screen, "11", INVALID_KEY);
        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * A transfer by an option and the return change no record either: after option 6, F3 on
     * the transaction list and F3 on the menu every record is what it was.
     */
    @TestTemplate
    void aTransferAndTheReturnChangeNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.USER);
        assertFreshMenu(screen);
        choose(screen, "06");
        screen.assertScreenId("COTRN00C");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /** Deletes a record of the user file from under the running application. */
    private static void deleteUser(String userId) throws Exception {
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dataDir()).toString())) {
            users.openIO("USRSEC");
            byte[] key = userId.getBytes(StandardCharsets.ISO_8859_1);
            users.readAt(key);
            users.delete(key);
        }
    }
}
