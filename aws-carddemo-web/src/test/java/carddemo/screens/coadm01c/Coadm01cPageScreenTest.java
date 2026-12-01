package carddemo.screens.coadm01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the menu looks like from one answer to the next (COADM01C SEND-MENU-SCREEN,
 * POPULATE-HEADER-INFO, BUILD-MENU-OPTIONS): header and option lines are built anew for every
 * send, the message belongs to one answer only, protection never changes, and the program
 * neither reads nor writes any file.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cPageScreenTest extends Coadm01cConversation {

    /**
     * Header, option lines and protection are the same in every state the menu can be in: as it
     * arrives, after 'Please enter a valid option number...', after 'Invalid key pressed. Please
     * see below...', after 'This option is not installed ...', on the key after that, and after
     * Clear. Each time CA00, COADM01C, the two titles, date and time, the six lines with their
     * leading zeros, the seventh to twelfth lines empty, and OPTION the one field that can be
     * typed into; no field is hidden.
     */
    @TestTemplate
    void headerOptionLinesAndProtectionAreTheSameInEveryState(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        screen.fillIn("OPTION", "01");
        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * The seventh to twelfth lines stay empty whatever number is asked for: after 07, 08, 09,
     * 10, 11 and 12, each refused, none of the six lines has been filled, and the six option
     * lines above them are what they were.
     */
    @TestTemplate
    void theSeventhToTwelfthLinesStayEmpty(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        for (String number : new String[] {"07", "08", "09", "10", "11", "12"}) {
            choose(screen, number);
            assertMenu(screen, number, INVALID_OPTION);
        }
    }

    /**
     * A message is shown once, for the answer it belongs to: the refusal of 07 is replaced by
     * the invalid-key message, that by the not-installed answer of option 5, and the menu shown
     * anew on the next key has none. After a transfer to the user list and back the menu has
     * none either.
     */
    @TestTemplate
    void eachMessageIsReplacedByTheNextAnswer(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "01");
        assertUserList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The three messages of the menu, each whole and on its own answer: 'Please enter a valid
     * option number...' for Enter with nothing typed, 'Invalid key pressed. Please see below...'
     * for F5, 'This option is not installed ...' for option 6. Only the message line says that
     * something is wrong: OPTION is the field to type into after each of them.
     */
    @TestTemplate
    void theThreeMessagesOfTheMenu(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        screen.pressEnter();
        screen.assertMessage(INVALID_OPTION);
        assertMenu(screen, "", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        screen.assertMessage(INVALID_KEY);
        assertMenu(screen, "", INVALID_KEY);

        choose(screen, "06");
        screen.assertMessage(NOT_INSTALLED);
        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * No message changes the option field: after Enter with nothing typed, a refused 07, the
     * not-installed answer of option 5 and an invalid key, OPTION is each time the one field
     * that can be typed into, and what is typed into it next is taken.
     */
    @TestTemplate
    void noMessageChangesTheOptionField(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.fillIn("OPTION", "08");
        screen.pressFunctionKey("F5");
        assertMenu(screen, "08", INVALID_KEY);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "09");
        assertMenu(screen, "09", INVALID_OPTION);
    }

    /**
     * What OPTION shows on each kind of answer: the number as two digits after Enter, also with
     * the not-installed answer; what was received after an invalid function key; nothing after
     * Clear; nothing on the key after the not-installed answer; nothing on an arrival.
     */
    @TestTemplate
    void whatTheOptionFieldShowsOnEachKindOfAnswer(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "7");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.fillIn("OPTION", "02");
        screen.pressFunctionKey("F9");
        assertMenu(screen, "02", INVALID_KEY);

        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);

        choose(screen, "6");
        assertMenu(screen, "06", NOT_INSTALLED);

        screen.pressEnter();
        assertFreshMenu(screen);

        choose(screen, "02");
        assertUserAdd(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The menu reads no file: with the signed-on administrator's record deleted from the user
     * file since the sign-on it answers as for any administrator. Enter with nothing typed, 07,
     * F5 and option 5 get their four answers and nobody is sent to the sign-on screen.
     */
    @TestTemplate
    void theMenuAnswersTheSameWhenTheAdministratorsRecordIsGone(ScreenTestContext screen) throws Exception {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);
        deleteUser("ADMIN002");

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * The user type is not looked at again either: with the signed-on administrator's record
     * rewritten as that of a regular user since the sign-on, the menu gives the same four
     * answers and nobody is sent to the main menu.
     */
    @TestTemplate
    void theMenuAnswersTheSameWhenTheAdministratorHasBecomeARegularUser(ScreenTestContext screen) throws Exception {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);
        makeRegularUser("ADMIN002");

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressFunctionKey("F5");
        assertMenu(screen, "07", INVALID_KEY);

        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * With the administrator's record gone the options still transfer, and the exit still leads
     * to the first sign-on screen: option 2 shows User Add, its F3 the menu anew, F3 there the
     * sign-on screen.
     */
    @TestTemplate
    void withTheAdministratorsRecordGoneTheOptionsStillTransfer(ScreenTestContext screen) throws Exception {
        signOn(screen, "ADMIN002");
        assertFreshMenu(screen);
        deleteUser("ADMIN002");

        choose(screen, "02");
        assertUserAdd(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * The menu depends on no data file: with the account, card, cross-reference, customer and
     * transaction files empty and the user file holding the administrator alone, it is shown
     * and answers the same.
     */
    @TestTemplate
    void withEveryOtherFileEmptyTheMenuIsTheSame(ScreenTestContext screen) {
        reseed(data -> data.add(ScreenData.File.USRSEC, user("ADMIN001", "Ada", "Lindqvist", "A")));

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * The menu writes nothing: after an arrival, Enter with nothing typed, 07, a letter before
     * a digit, option 5 and the key after it, option 6 and the key after it, an invalid key,
     * Clear and the exit to sign-on, every record of the six data files is what it was.
     */
    @TestTemplate
    void aConversationOnTheMenuChangesNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.ADMIN);
        assertFreshMenu(screen);
        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);
        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);
        choose(screen, "A1");
        assertMenu(screen, "A1", INVALID_OPTION);
        choose(screen, "05");
        assertMenu(screen, "05", NOT_INSTALLED);
        screen.pressEnter();
        assertFreshMenu(screen);
        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);
        screen.pressFunctionKey("F5");
        assertFreshMenu(screen);
        screen.pressFunctionKey("F5");
        assertMenu(screen, "", INVALID_KEY);
        Keys.clear(screen);
        assertMenu(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);

        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * A transfer by an option and the return change no record either: after option 1, F3 on
     * the user list and F3 on the menu every record is what it was.
     */
    @TestTemplate
    void aTransferAndTheReturnChangeNoRecord(ScreenTestContext screen) {
        reseed(SampleData::load);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        signOn(screen, SampleData.ADMIN);
        assertFreshMenu(screen);
        choose(screen, "01");
        screen.assertScreenId("COUSR00C");
        shows(screen, "USRID01", "ADMIN001");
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

    /** Rewrites a record of the user file with the type of a regular user, from under the running application. */
    private static void makeRegularUser(String userId) throws Exception {
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dataDir()).toString())) {
            users.openIO("USRSEC");
            UserRecord record = UserRecord.decode(users.readAt(userId.getBytes(StandardCharsets.ISO_8859_1)));
            record.setType("U");
            users.rewrite(record.encode());
        }
    }
}
