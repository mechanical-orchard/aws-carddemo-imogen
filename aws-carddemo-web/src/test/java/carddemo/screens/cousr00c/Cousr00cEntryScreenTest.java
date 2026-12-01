package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.SampleData;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * How control comes to the list of users (COUSR00C MAIN-PARA): started with no communication
 * area it transfers to the sign-on program, which answers the key it was started with; handed
 * one by the menu for administrators, or by the update or the delete screen on their way back,
 * it lists from the first user of the file as page 1; and once a page is shown, every key is
 * answered by the list itself with nothing kept but the position.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cEntryScreenTest extends Cousr00cConversation {

    /**
     * The list's transaction started with nothing carried over and nobody signed on never shows
     * the list: the sign-on program is handed a communication area and answers the Enter of the
     * task with 'Please enter User ID ...'. The administrator who signs on there arrives on the
     * menu, not on the list, and reaches the list by option 1.
     */
    @StartAt("CU00")
    @TestTemplate
    void theListStartedWithNothingCarriedOverLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * The same when the transaction id is typed on a clear screen and sent with Enter: the
     * sign-on screen asking for the user id, then the menu, then the list.
     */
    @StartAt(value = "CU00", key = "ENTER")
    @TestTemplate
    void theListStartedWithEnterFromAClearScreenLeadsToSignOnAskingForTheUserId(ScreenTestContext screen) {
        assertSignOnScreen(screen, "Please enter User ID ...");

        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * Started with F3 and nothing carried over, the list does not go back to the menu for
     * administrators as its F3 does: the transfer to the sign-on program is made before the key
     * is looked at, and the sign-on program answers the F3 of the task with the text 'Thank you
     * for using CardDemo application...'. That text stands on a line of its own; no list of
     * users, no menu and no sign-on screen is shown with it.
     */
    @StartAt(value = "CU00", key = "F3")
    @TestTemplate
    void theListStartedWithF3ShowsTheSignOffTextAndNoScreen(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();

        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        for (String shown : List.of("COUSR00C", "CU00", "List Users", "Search User ID", "ADMIN001",
                "COADM01C", "Admin Menu", "COSGN00C", "User ID", "Password")) {
            assertTrue(lines.stream().noneMatch(line -> line.contains(shown)), "'" + shown + "' is shown: " + lines);
        }
    }

    /**
     * Started with F7 and nothing carried over, the list does not page: the sign-on program
     * answers the key with its own 'Invalid key pressed. Please see below...'. On the list the
     * administrator then reaches, F7 is the list's key and finds it on its first page.
     */
    @StartAt(value = "CU00", key = "F7")
    @TestTemplate
    void theListStartedWithF7ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_TOP);
    }

    /**
     * Started with F8 and nothing carried over: the sign-on screen with the invalid-key
     * message, no second page and no bottom-of-list message of the list. On the list reached
     * afterward F8 is answered by the list.
     */
    @StartAt(value = "CU00", key = "F8")
    @TestTemplate
    void theListStartedWithF8ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_BOTTOM);
    }

    /**
     * Started with F5 and nothing carried over: the invalid-key message is the sign-on
     * screen's, under CC00 and COSGN00C. On the list reached afterward F5 gets the list's own
     * invalid-key answer, under CU00 and COUSR00C, with the rows kept.
     */
    @StartAt(value = "CU00", key = "F5")
    @TestTemplate
    void theListStartedWithF5ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", SAMPLE_USERS), INVALID_KEY);
    }

    /**
     * Started with Clear and nothing carried over: the sign-on screen with the invalid-key
     * message. On the list reached afterward Clear is the list's invalid key and empties the
     * page.
     */
    @StartAt(value = "CU00", key = "CLEAR")
    @TestTemplate
    void theListStartedWithClearShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
    }

    /**
     * Started with PA1 and nothing carried over: the sign-on screen with the invalid-key
     * message; on the list reached afterward PA1 is the list's invalid key.
     */
    @StartAt(value = "CU00", key = "PA1")
    @TestTemplate
    void theListStartedWithPa1ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        Keys.pa1(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
    }

    /**
     * Started with PA2 and nothing carried over: the sign-on screen with the invalid-key
     * message; on the list reached afterward PA2 is the list's invalid key.
     */
    @StartAt(value = "CU00", key = "PA2")
    @TestTemplate
    void theListStartedWithPa2ShowsTheSignOnScreenWithTheInvalidKeyMessage(ScreenTestContext screen) {
        assertSignOnScreen(screen, INVALID_KEY);

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        Keys.pa2(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);
    }

    /**
     * Option 1 of the menu for administrators arrives on the first page: CU00 and COUSR00C in
     * the header, the two titles, date and time, page 00000001, the ten users of the file in key
     * order with first name, last name and type, nothing in the search id and in the selection
     * fields, and 'You have reached the bottom of the page...' because nothing follows the
     * tenth user. Nothing typed on the menu is searched or selected.
     */
    @TestTemplate
    void optionOneOfTheAdminMenuArrivesOnTheFirstPage(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN001");

        takeOptionOne(screen);

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * The users of the sample files as the list shows them on arrival: ADMIN001 MARGARET GOLD
     * to ADMIN005 GRANVILLE LACHAPELLE of type A, USER0001 LAWRENCE THOMAS to USER0005 LEE TING
     * of type U, one full page with the bottom-of-list message.
     */
    @TestTemplate
    void theSampleFilesShowTheirTenUsersOnOnePage(ScreenTestContext screen) {
        reseed(SampleData::load);

        signOn(screen, SampleData.ADMIN);
        assertFreshMenu(screen);
        takeOptionOne(screen);

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        shows(screen, "USRID01", "ADMIN001");
        shows(screen, "FNAME01", "MARGARET");
        shows(screen, "LNAME01", "GOLD");
        shows(screen, "UTYPE01", "A");
        shows(screen, "USRID05", "ADMIN005");
        shows(screen, "FNAME05", "GRANVILLE");
        shows(screen, "LNAME05", "LACHAPELLE");
        shows(screen, "USRID08", "USER0003");
        shows(screen, "FNAME08", "LAURITZ");
        shows(screen, "LNAME08", "ALME");
        shows(screen, "UTYPE08", "U");
        shows(screen, "USRID10", "USER0005");
        shows(screen, "FNAME10", "LEE");
        shows(screen, "LNAME10", "TING");
    }

    /**
     * The list is the same for whoever arrives: signed on as ADMIN002, option 1 shows the same
     * ten rows, ADMIN002 itself in row 2 like any other user, and the keys answer as for
     * ADMIN001.
     */
    @TestTemplate
    void anotherAdministratorGetsTheSameList(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN002");

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_BOTTOM);

        search(screen, "USER0004");
        assertList(screen, page("00000001", users(4, 5)), REACHED_BOTTOM);
    }

    /**
     * The signed-on administrator's own record can be selected like any other: ADMIN002 marks
     * its own row with U and is taken to the update screen for ADMIN002.
     */
    @TestTemplate
    void anAdministratorCanSelectTheirOwnRecord(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN002");
        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        mark(screen, 2, "U");
        screen.pressEnter();

        assertUpdateScreenFor(screen, "ADMIN002");
    }

    /**
     * Only the menu for administrators leads here: a regular user who signs on is taken to the
     * main menu, whose options do not name the list, and the administrator who signs on after
     * that user has left reaches the list by option 1.
     */
    @TestTemplate
    void aRegularUserIsTakenToTheMainMenuAndAnAdministratorReachesTheList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "OPTN001", "01. Account View");
        screen.assertNoMessage();

        screen.pressFunctionKey("F3");
        assertSignOnScreen(screen, "");

        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * Back from the update screen by its F3 the list is entered anew: left on its second page
     * with USER0012 selected, it comes back on page 1 from the first user, with nothing
     * selected, no search id and no message of the update screen; the F3 that left the update
     * screen is not the list's F3 and skips no user.
     */
    @TestTemplate
    void backFromTheUpdateScreenTheListStartsAtItsFirstPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        mark(screen, 3, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "USER0012");

        screen.pressFunctionKey("F3");

        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * Back from the update screen on a file of one page the list shows that page again with
     * its bottom-of-list message, as on any arrival.
     */
    @TestTemplate
    void backFromTheUpdateScreenAShortFileShowsItsBottomMessageAgain(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 1, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN001");

        screen.pressFunctionKey("F3");

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * Back from the delete screen by its F3, without deleting: the list is read anew from the
     * first user, page 1, nothing selected, and USER0003 is still in row 8 and on file.
     */
    @TestTemplate
    void backFromTheDeleteScreenWithoutDeletingTheListIsUnchanged(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 8, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0003");

        screen.pressFunctionKey("F3");

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        assertEquals(SAMPLE_USERS, usersOnFileNow(), "users on file");
    }

    /**
     * Back from the delete screen after F5 there: the list is read from the file as it is now,
     * nine rows without USER0003, row 10 empty, page 1 with the bottom-of-list message. Nothing
     * of the page shown before is kept.
     */
    @TestTemplate
    void backFromTheDeleteScreenAfterADeleteTheUserIsGoneFromTheList(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 8, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0003");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        shows(screen, "ERRMSG", "User USER0003 has been deleted ...");

        screen.pressFunctionKey("F3");

        List<String> remaining = List.of(
                "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002", "USER0004", "USER0005");
        assertList(screen, page("00000001", remaining), REACHED_BOTTOM);
        assertEquals(remaining, usersOnFileNow(), "users on file");
    }

    /**
     * Arriving again from the menu remembers nothing: left by F3 on its second page, the list
     * opens on page 1 when option 1 is taken anew; left after a search for USER0015, it starts
     * at ADMIN001 again, with an empty search id.
     */
    @TestTemplate
    void arrivingAgainFromTheMenuRemembersNeitherThePageNorTheSearch(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        takeOptionOne(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        search(screen, "USER0015");
        assertList(screen, page("00000001", users(15, 22)), REACHED_BOTTOM);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        takeOptionOne(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * Within the conversation every key is answered on its own and only the position is kept:
     * F8 shows page 2, F8 page 3 with the bottom-of-list message, F5 the same page with the
     * invalid-key message, F7 page 2 with no message (the invalid-key message is not carried
     * on), Enter page 1 with no message. Each answer is the list's, under CU00 and COUSR00C.
     */
    @TestTemplate
    void everyKeyIsAnsweredOnItsOwnAndOnlyThePositionIsKept(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000003", users(20, 22)), INVALID_KEY);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * No arrival skips the first user of the file: on a file of three users option 1 shows
     * ADMIN001 in row 1, and so does the return from the update screen, whose F3 is the key of
     * the task that lists.
     */
    @TestTemplate
    void noArrivalSkipsTheFirstUser(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);

        mark(screen, 1, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN001");
        screen.pressFunctionKey("F3");

        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);
    }

    /** The sample users without USER0003, as the list shows them once that user is deleted. */
    private static final List<String> WITHOUT_USER0003 = List.of(
            "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002", "USER0004", "USER0005");

    /**
     * Back from the delete screen onto nine users the list still holds the last id it handed
     * over with the selection, because its tenth row is no longer filled: D beside USER0003,
     * F5 and F3 on the delete screen show the nine users left as page 1 with the
     * bottom-of-list message, and F8 there is refused as already at the bottom. F7 says
     * already at the top and allows F8, which then reads on behind USER0005: that user is read
     * and dropped, the rows are cleared and the next read meets the end of the file. Ten empty
     * rows, page 00000001 and 'You have reached the bottom of the page...', not 'Unable to
     * lookup User...' over the nine rows. F8 again is refused over the empty rows, and Enter
     * lists the nine users again.
     */
    @TestTemplate
    void backFromTheDeleteScreenOntoNineUsersF8ReadsOnBehindTheLastIdHandedBack(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 8, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0003");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        shows(screen, "ERRMSG", "User USER0003 has been deleted ...");
        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", WITHOUT_USER0003), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", WITHOUT_USER0003), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", WITHOUT_USER0003), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), ALREADY_AT_BOTTOM);

        screen.pressEnter();
        assertList(screen, page("00000001", WITHOUT_USER0003), REACHED_BOTTOM);
        assertEquals(WITHOUT_USER0003, usersOnFileNow(), "users on file");
    }

    /**
     * The update screen hands the position back as the delete screen does: U beside ADMIN002,
     * USER0003 deleted from the file while the update screen is shown, F3 there with nothing
     * changed. The list shows the nine users left as page 1; F7 says already at the top, and
     * F8 reads on behind the USER0005 that was handed back and shows ten empty rows as page
     * 00000001 with 'You have reached the bottom of the page...'.
     */
    @TestTemplate
    void backFromTheUpdateScreenOntoNineUsersF8ReadsOnBehindTheLastIdHandedBack(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 2, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN002");
        deleteUser("USER0003");
        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", WITHOUT_USER0003), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", WITHOUT_USER0003), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), REACHED_BOTTOM);
        assertEquals(WITHOUT_USER0003, usersOnFileNow(), "users on file");
    }

    /**
     * The users behind the last id handed back are listed, also one the page already shows.
     * From page 1 of eleven users (ADMIN001, USER0001 to USER0009) U beside ADMIN001; USER0001
     * to USER0008 are deleted while the update screen is shown; F3 there. The list shows
     * ADMIN001, USER0009 and USER0010 as page 1 with the bottom-of-list message, and still
     * holds USER0009 as its last id. F7, then F8: the browse starts at USER0009, drops it and
     * shows USER0010 alone as page 00000002 with 'You have reached the bottom of the page...'.
     */
    @TestTemplate
    void backFromTheUpdateScreenTheUsersBehindTheLastIdHandedBackAreListed(ScreenTestContext screen) {
        reseed(usersOnFile(11));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        mark(screen, 1, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "ADMIN001");
        deleteUsers(users(1, 8));
        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", List.of("ADMIN001", "USER0009", "USER0010")), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", List.of("ADMIN001", "USER0009", "USER0010")), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", List.of("USER0010")), REACHED_BOTTOM);
        assertEquals(List.of("ADMIN001", "USER0009", "USER0010"), usersOnFileNow(), "users on file");
    }

    /**
     * Back from the update screen while the user file cannot be read, the list keeps the
     * position it handed over but for the page number: from page 1 of 23 users U beside
     * USER0001, the file is taken away while the update screen is shown, and F3 there shows the
     * list with ten empty rows, no page number and 'Unable to lookup User...'. With the file
     * back, F8 is still allowed and reads on behind USER0009: USER0010 to USER0019 as page
     * 00000001, counted from the 0 of the entry, with no message; not 'You are already at the
     * bottom of the page...'. F7 there says already at the top although ten users precede, and
     * F8 shows USER0020 to USER0022 as page 00000002 with the bottom-of-list message.
     */
    @TestTemplate
    void backFromTheUpdateScreenWithNoUserFileF8ReadsOnBehindTheLastIdHandedBack(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        mark(screen, 2, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "USER0001");
        removeUserFile();
        screen.pressFunctionKey("F3");
        assertList(screen, emptyPage(""), LOOKUP_FAILED);

        reseed(usersOnFile(23));
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SECOND_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SECOND_PAGE), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(20, 22)), REACHED_BOTTOM);
        assertEquals(listOf(23), usersOnFileNow(), "users on file");
    }

    /**
     * The same return with no user file, answered with F7 and with Enter once the file is
     * back: F7 says 'You are already at the top of the page...' over the ten empty rows, the
     * page number still not shown; F8 after it shows USER0010 to USER0019 as page 00000001;
     * Enter lists from the first user of the file as page 00000001.
     */
    @TestTemplate
    void backFromTheUpdateScreenWithNoUserFileF7AndEnterAnswerFromThePositionHandedBack(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "U");
        screen.pressEnter();
        assertUpdateScreenFor(screen, "USER0001");
        removeUserFile();
        screen.pressFunctionKey("F3");
        assertList(screen, emptyPage(""), LOOKUP_FAILED);

        reseed(usersOnFile(23));
        screen.pressFunctionKey("F7");
        assertList(screen, emptyPage(""), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SECOND_PAGE), NO_MESSAGE);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * Back from the delete screen with no user file and paging forward not allowed: from page
     * 3 of 23 users (USER0020 to USER0022, the last id still the USER0019 of page 2) D beside
     * USER0021; the file is taken away while the delete screen is shown, and F3 there deletes
     * nothing and shows the list with ten empty rows and 'Unable to lookup User...'. With the
     * file back, F8 is refused as already at the bottom, as it was on page 3; F7 says already
     * at the top and allows it; F8 then reads on behind USER0019 and shows USER0020 to
     * USER0022 as page 00000001 with the bottom-of-list message, not 'Unable to lookup
     * User...' over ten empty rows.
     */
    @TestTemplate
    void backFromTheDeleteScreenWithNoUserFileTheListKeepsThatF8IsNotAllowed(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
        mark(screen, 2, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0021");
        removeUserFile();
        screen.pressFunctionKey("F3");
        assertList(screen, emptyPage(""), LOOKUP_FAILED);

        reseed(usersOnFile(23));
        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage(""), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, emptyPage(""), ALREADY_AT_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", users(20, 22)), REACHED_BOTTOM);
        assertEquals(listOf(23), usersOnFileNow(), "users on file");
    }

    /**
     * The last id handed back names a user who is gone, and no user follows: D beside
     * USER0005 in row 10, F5 and F3 on the delete screen show the nine users left as page 1
     * with the bottom-of-list message, and F8 there is refused as already at the bottom. F7
     * allows F8; with USER0002 typed as search id, F8 starts the browse at USER0005, finds no
     * record, and the read that follows cannot be answered: 'Unable to lookup User...' over
     * the nine rows as they were shown, page 00000001, and the search id still there.
     */
    @TestTemplate
    void backFromTheDeleteScreenTheLastIdHandedBackNamesAUserWhoIsGone(ScreenTestContext screen) {
        List<String> left = List.of(
                "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002", "USER0003", "USER0004");
        openList(screen);
        mark(screen, 10, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "USER0005");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        shows(screen, "ERRMSG", "User USER0005 has been deleted ...");
        screen.pressFunctionKey("F3");
        assertList(screen, page("00000001", left), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", left), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", left), ALREADY_AT_TOP);

        screen.fillIn("USRIDIN", "USER0002");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", left).search("USER0002"), LOOKUP_FAILED);
        assertEquals(left, usersOnFileNow(), "users on file");
    }
}
