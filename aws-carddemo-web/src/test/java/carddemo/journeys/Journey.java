package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DualLegTest;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;

/**
 * What the journeys through several screens share. A journey starts at the sign-on screen on
 * the sample data shipped with CardDemo and reaches every screen the way a user does: through
 * the menus and the keys of the screens. Each journey names the screens it crosses in its own
 * assertions; the helpers here take the screen expected as an argument for that reason.
 */
abstract class Journey extends DualLegTest {

    static final String USER = "USER0001";
    static final String ADMIN = "ADMIN001";
    static final String PASSWORD = "PASSWORD";

    /** The text COSGN00C leaves on an empty screen when F3 ends the session (SEND-PLAIN-TEXT). */
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    /** The date and the time every header shows: both sides run at 15 January 2024, 08:30:00. */
    static final String DATE = "01/15/24";

    static final String TIME = "08:30:00";

    @Override
    protected void seed(ScreenData data) {
        SampleData.load(data);
    }

    /** Types a user id and a password on the sign-on screen and presses Enter. */
    static void signOn(ScreenTestContext screen, String userId, String password) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", password);
        screen.pressEnter();
    }

    /** Signs a user of the sample data on and asserts the menu the sign-on leads to. */
    static void signOn(ScreenTestContext screen, String userId, String menu, String menuTransaction) {
        signOn(screen, userId, PASSWORD);
        assertArrival(screen, menu, menuTransaction);
        show(screen, "OPTION", "");
        screen.assertNoMessage();
    }

    /** Types an option on a menu, presses Enter and asserts the screen the option opens. */
    static void open(ScreenTestContext screen, String option, String program, String transaction) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
        assertArrival(screen, program, transaction);
    }

    /** Presses a function key and asserts the screen it leads to. */
    static void press(ScreenTestContext screen, String key, String program, String transaction) {
        screen.pressFunctionKey(key);
        assertArrival(screen, program, transaction);
    }

    /** The screen showing is that of the program, with its transaction and name in the header. */
    static void assertArrival(ScreenTestContext screen, String program, String transaction) {
        screen.assertScreenId(program);
        show(screen, "TRNNAME", transaction);
        show(screen, "PGMNAME", program);
        show(screen, "CURDATE", DATE);
        show(screen, "CURTIME", TIME);
    }

    /** What a field shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /** Asserts what a field shows, without the blanks around it. */
    static void show(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, shown(screen, field), field);
    }

    /** Asserts the whole of the message line. */
    static void message(ScreenTestContext screen, String expected) {
        show(screen, "ERRMSG", expected);
        if (expected.isEmpty()) {
            screen.assertNoMessage();
        }
    }

    /** The sign-off text stands on a screen that shows nothing of the sign-on screen any more. */
    static void assertSignOffText(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("User ID")), "the sign-on screen is still shown: " + lines);
    }
}
