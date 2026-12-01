package carddemo.screens.cosgn00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DualLegTest;
import carddemo.harness.ScreenData;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;

/**
 * What the tests of the sign-on screen (COSGN00C, map COSGN0A) share: the users on file, the
 * texts the program sends, and what each kind of answer looks like as a whole.
 *
 * <p>Every helper that describes a screen asserts the header and the protection of every field
 * as well, because the program builds the header anew and moves no attribute on every send:
 * each answer of a test therefore also checks POPULATE-HEADER-INFO and the map's attributes.
 */
abstract class Cosgn00cConversation extends DualLegTest {

    static final String ENTER_USER_ID = "Please enter User ID ...";
    static final String ENTER_PASSWORD = "Please enter Password ...";
    static final String WRONG_PASSWORD = "Wrong Password. Try again ...";
    static final String USER_NOT_FOUND = "User not found. Try again ...";
    static final String UNABLE_TO_VERIFY = "Unable to verify the User ...";
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    private static final List<String> PROTECTED_FIELDS =
            List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "APPLID", "SYSID", "ERRMSG");

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String password, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("MARGARET-ANNE-LOUISE");
        record.setLastName("VAN DER GOLDSMITH-LE");
        record.setPassword(password);
        record.setType(type);
        return record.encode();
    }

    /** An administrator and a regular user, as in the sample data. */
    @Override
    protected void seed(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "PASSWORD", "A"));
        data.add(ScreenData.File.USRSEC, user("USER0001", "PASSWORD", "U"));
    }

    /** Types both fields and presses Enter. */
    static void signOn(ScreenTestContext screen, String userId, String password) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", password);
        screen.pressEnter();
    }

    /** What a field shows, without the blanks around it. */
    private static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).strip(), "field " + field);
    }

    /**
     * The sign-on screen as every send of it looks: the header of POPULATE-HEADER-INFO, the
     * user id the screen shows, the whole message line, the two fields that can be typed into
     * and the nine that cannot.
     *
     * @param userId what USERID shows, without leading blanks
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertSignOnScreen(ScreenTestContext screen, String userId, String message) {
        assertSignOnScreenApartFromItsMessage(screen, userId);
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
    }

    /**
     * Everything of a sent sign-on screen except the text of its message line: header, the user
     * id shown and the protection of all eleven fields.
     */
    static void assertSignOnScreenApartFromItsMessage(ScreenTestContext screen, String userId) {
        assertSignOnScreenApartFromItsMessage(screen, userId, "01/15/24", "08:30:00");
    }

    /**
     * The sign-on screen sent at another moment than the usual one: as {@link
     * #assertSignOnScreen(ScreenTestContext, String, String)}, with the date and the time of day
     * the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    static void assertSignOnScreenAt(ScreenTestContext screen, String date, String time, String userId,
            String message) {
        assertSignOnScreenApartFromItsMessage(screen, userId, date, time);
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
    }

    private static void assertSignOnScreenApartFromItsMessage(ScreenTestContext screen, String userId, String date,
            String time) {
        screen.assertScreenId("COSGN00C");
        shows(screen, "TRNNAME", "CC00");
        shows(screen, "PGMNAME", "COSGN00C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        shows(screen, "APPLID", "CARDDEMO");
        shows(screen, "SYSID", "CICS");
        shows(screen, "USERID", userId);
        screen.assertEditable("USERID");
        screen.assertEditable("PASSWD");
        for (String field : PROTECTED_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The screen as the program sends it when started with no communication area. */
    static void assertFirstScreen(ScreenTestContext screen) {
        assertSignOnScreen(screen, "", "");
    }

    /** The main menu (COMEN01C, transaction CM00) on its first display. */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "OPTN001", "01. Account View");
        shows(screen, "OPTN011", "11. Pending Authorization View");
        shows(screen, "OPTION", "");
        screen.assertEditable("OPTION");
        screen.assertNoMessage();
    }

    /** The admin menu (COADM01C, transaction CA00) on its first display. */
    static void assertAdminMenu(ScreenTestContext screen) {
        screen.assertScreenId("COADM01C");
        shows(screen, "TRNNAME", "CA00");
        shows(screen, "OPTN001", "01. User List (Security)");
        shows(screen, "OPTN004", "04. User Delete (Security)");
        shows(screen, "OPTION", "");
        screen.assertEditable("OPTION");
        screen.assertNoMessage();
    }

    /**
     * The text SEND-PLAIN-TEXT leaves on an otherwise empty screen: no map, so nothing of the
     * sign-on screen is shown any more.
     */
    static void assertSignOffText(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("COSGN00C") || line.contains("User ID")),
                "the sign-on screen is still shown: " + lines);
    }

    /**
     * Takes the user file away from under the running application, as a file that is closed or
     * not there: a read of it then answers with a condition that is neither normal nor "not
     * found". The fixture of the next test puts the file back.
     */
    static void removeUserFile() {
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dataDir()).toString())) {
            admin.deleteCluster("USRSEC");
        } catch (Exception e) {
            throw new IllegalStateException("could not remove the user file", e);
        }
    }
}
