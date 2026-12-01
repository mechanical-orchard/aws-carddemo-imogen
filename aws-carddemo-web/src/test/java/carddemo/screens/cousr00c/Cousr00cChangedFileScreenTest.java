package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
import carddemo.harness.HarnessConfig;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The list reads the user file anew at every Enter, F7 and F8 and keeps nothing of it between
 * two keys but the ids of the first and the last row and a page number. These tests change the
 * file while a page is shown: users deleted, added and rewritten, and the whole file taken
 * away, and show what the next key makes of the position it kept.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cChangedFileScreenTest extends Cousr00cConversation {

    private static void openSecondPageOf23(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * F8 when the last user shown and every user behind it are gone: the browse cannot start
     * on the last id, the read that should drop the last row answers with neither a record nor
     * the end of the file, and the list says 'Unable to lookup User...' over the rows and the
     * page number it showed.
     */
    @TestTemplate
    void f8WhenTheLastUserShownAndAllBehindItAreGoneCannotLookUp(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        deleteUsers(users(19, 22));

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000002", SECOND_PAGE), LOOKUP_FAILED);
    }

    /**
     * F7 when the first user shown and every user behind it are gone: the browse cannot start
     * on the first id and the read backward answers with neither a record nor the beginning of
     * the file: 'Unable to lookup User...' over the three rows of page 3 as they were shown.
     */
    @TestTemplate
    void f7WhenTheFirstUserShownAndAllBehindItAreGoneCannotLookUp(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
        deleteUsers(users(20, 22));

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000003", users(20, 22)), LOOKUP_FAILED);
    }

    /**
     * The same F8 with a search id typed: the id is still in its field under 'Unable to lookup
     * User...', because the listing never gets as far as blanking it; the X typed beside
     * USER0011 stays as well.
     */
    @TestTemplate
    void f8WhenAllBehindTheLastUserAreGoneKeepsATypedSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        deleteUsers(users(19, 22));
        screen.fillIn("USRIDIN", "USER0003");
        mark(screen, 2, "X");

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003").selected(2, "X"), LOOKUP_FAILED);
    }

    /**
     * The same F7 with a search id typed: the id is kept under 'Unable to lookup User...' over
     * the three rows and the page number of page 3.
     */
    @TestTemplate
    void f7WhenAllFromTheFirstUserOnAreGoneKeepsATypedSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
        deleteUsers(users(20, 22));
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000003", users(20, 22)).search("USER0003"), LOOKUP_FAILED);
    }

    /**
     * F7 on a page above the first when the whole file was emptied meanwhile: the same answer,
     * 'Unable to lookup User...' over the ten rows and the page number of page 2.
     */
    @TestTemplate
    void f7OnTheSecondPageOfAFileEmptiedMeanwhileCannotLookUp(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        deleteUsers(listOf(23));

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000002", SECOND_PAGE), LOOKUP_FAILED);
    }

    /**
     * Option 1 on an empty user file: the start of the browse finds no record and the list is
     * shown with 'You are at the top of the page...', no row, nothing in the search id and no
     * page number at all, not 00000000: the page is the one sent with the message, before any
     * page number was moved. No record is written.
     */
    @TestTemplate
    void anEmptyUserFileShowsTheTopMessageAndNoPageNumber(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN001");
        deleteUsers(SAMPLE_USERS);
        Map<String, Map<String, String>> before = DataDump.of(dataDir());

        takeOptionOne(screen);

        assertList(screen, emptyPage(""), NOTHING_FROM_HERE);
        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * Enter on a page of the list after the file was emptied: 'You are at the top of the
     * page...' over the page as it came back, the ten rows and page number 00000001 still
     * shown.
     */
    @TestTemplate
    void enterOnAFileEmptiedMeanwhileShowsTheTopMessageOverThePageShown(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        deleteUsers(SAMPLE_USERS);

        screen.pressEnter();

        assertList(screen, page("00000001", SAMPLE_USERS), NOTHING_FROM_HERE);
    }

    /**
     * The list emptied through the delete screen: the one user of the file is selected with D,
     * deleted there with F5, and F3 comes back to a list that finds no record: 'You are at the
     * top of the page...', no row and no page number.
     */
    @TestTemplate
    void theLastUserDeletedOnTheDeleteScreenLeavesAnEmptyList(ScreenTestContext screen) {
        reseed(usersOnFile(1));
        openList(screen);
        assertList(screen, page("00000001", List.of("ADMIN001")), REACHED_BOTTOM);
        mark(screen, 1, "D");
        screen.pressEnter();
        assertDeleteScreenFor(screen, "ADMIN001");
        screen.pressFunctionKey("F5");
        screen.assertScreenId("COUSR03C");
        shows(screen, "ERRMSG", "User ADMIN001 has been deleted ...");

        screen.pressFunctionKey("F3");

        assertList(screen, emptyPage(""), NOTHING_FROM_HERE);
        assertEquals(List.of(), usersOnFileNow(), "users on file");
    }

    /**
     * A search id higher than every user id: the start of the browse finds no record. The
     * message is 'You are at the top of the page...', not a bottom-of-list or not-found text,
     * over the page as it came back: the ten users shown before, page number 00000001 and not
     * 00000000, and the search id still in its field. No record is written.
     */
    @TestTemplate
    void aSearchIdAboveEveryUserShowsTheTopMessageOverThePageShown(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = DataDump.of(dataDir());
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "ZZZZZZZZ");

        assertList(screen, page("00000001", SAMPLE_USERS).search("ZZZZZZZZ"), NOTHING_FROM_HERE);
        assertEquals(before, DataDump.of(dataDir()), "a data file changed");
    }

    /**
     * The same from page 2 of 23 users: USER9999 finds no record, and the message is shown over
     * USER0010 to USER0019 with page number 00000002 and the search id kept.
     */
    @TestTemplate
    void aSearchIdAboveEveryUserFromTheSecondPageKeepsThatPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);

        search(screen, "USER9999");

        assertList(screen, page("00000002", SECOND_PAGE).search("USER9999"), NOTHING_FROM_HERE);
    }

    /**
     * A refused selection sent with such a search id: the message of the start replaces the
     * refusal, 'You are at the top of the page...' and not 'Invalid selection. Valid values
     * are U and D', and the X stays in its field.
     */
    @TestTemplate
    void theTopMessageOfAFailedStartReplacesTheRefusalOfASelection(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 1, "X");

        search(screen, "ZZZZZZZZ");

        assertList(screen, page("00000001", FIRST_PAGE).search("ZZZZZZZZ").selected(1, "X"), NOTHING_FROM_HERE);
    }

    /**
     * Option 1 when the user file cannot be read: the list arrives with 'Unable to lookup
     * User...', no row, no page number and nothing in the search id; the message carries no
     * response number. F8 and F7 then read nothing and give their already-at answers over the
     * empty page, and once the file is back Enter lists it.
     */
    @TestTemplate
    void theListArrivesWithItsMessageWhenTheUserFileCannotBeRead(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN001");
        removeUserFile();

        takeOptionOne(screen);
        assertList(screen, emptyPage(""), LOOKUP_FAILED);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage(""), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, emptyPage(""), ALREADY_AT_TOP);

        reseed(people(SAMPLE_USERS));
        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * Enter when the user file cannot be read: 'Unable to lookup User...' over the page as it
     * came back, the rows and the page number of page 2 and the search id still in its field.
     * The page number the program keeps is the 0 of an Enter by then: F7 says 'You are already
     * at the top of the page...' although page 2 is shown, and once the file is back Enter
     * lists from the search id still in the field.
     */
    @TestTemplate
    void enterWhenTheUserFileCannotBeReadKeepsThePageAndTheSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");
        removeUserFile();

        screen.pressEnter();
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003"), LOOKUP_FAILED);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003"), ALREADY_AT_TOP);

        reseed(usersOnFile(23));
        screen.pressEnter();
        assertList(screen, page("00000001", users(3, 12)), NO_MESSAGE);
    }

    /**
     * F8 when the user file cannot be read: 'Unable to lookup User...', the page as it came
     * back, a typed search id kept. The position is unchanged: with the file back, F8 shows
     * page 3.
     */
    @TestTemplate
    void f8WhenTheUserFileCannotBeReadKeepsThePageAndThePosition(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");
        removeUserFile();

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003"), LOOKUP_FAILED);

        reseed(usersOnFile(23));
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
    }

    /**
     * F7 when the user file cannot be read: the same message over the same page; with the file
     * back, F7 shows page 1, the search id still in its field.
     */
    @TestTemplate
    void f7WhenTheUserFileCannotBeReadKeepsThePageAndThePosition(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");
        removeUserFile();

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003"), LOOKUP_FAILED);

        reseed(usersOnFile(23));
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE).search("USER0003"), REACHED_TOP);
    }

    /**
     * Paging back when fewer than ten users precede the first one shown: the rows are filled
     * from row 10 upward and the rows not reached stay empty at the top of the page, with 'You
     * have reached the top of the page...' and the page number left as it was. F7 again shows
     * the same page; F8 then reads on behind row 10 and counts the page number up to 3 for the
     * users of page 2.
     */
    @TestTemplate
    void pagingBackOverFewerThanTenUsersLeavesTheTopRowsEmpty(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        deleteUsers(List.of("ADMIN001", "USER0001", "USER0002", "USER0003", "USER0004"));
        List<String> fiveRowsAtTheBottom =
                List.of("", "", "", "", "", "USER0005", "USER0006", "USER0007", "USER0008", "USER0009");

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", fiveRowsAtTheBottom), REACHED_TOP);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", fiveRowsAtTheBottom), REACHED_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * After such a page Enter lists from the first user the file has now, as page 1; and a
     * character beside an empty row at the top keeps a marked row below it from being acted
     * on: U in row 1 and D in row 6 select nobody, and both characters come back beside the
     * users the rows show afterward.
     */
    @TestTemplate
    void aMarkedEmptyRowAtTheTopKeepsALaterMarkedRowFromBeingActedOn(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        deleteUsers(List.of("ADMIN001", "USER0001", "USER0002", "USER0003", "USER0004"));
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002",
                List.of("", "", "", "", "", "USER0005", "USER0006", "USER0007", "USER0008", "USER0009")), REACHED_TOP);
        mark(screen, 1, "U");
        mark(screen, 6, "D");

        screen.pressEnter();

        assertList(screen, page("00000001", users(5, 14)).selected(1, "U").selected(6, "D"), NO_MESSAGE);
    }

    /**
     * F8 when the last user shown is gone but later users exist: the browse starts on the next
     * higher user and the read meant to drop the last row drops that user instead. Page 2
     * begins one user later, with USER0011; USER0010 is on no page of this pass forward and
     * appears in row 10 when F7 pages back.
     */
    @TestTemplate
    void f8WhenTheLastUserShownIsGoneSkipsTheUserBehindIt(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        deleteUser("USER0009");

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(11, 20)), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", List.of("ADMIN001", "USER0001", "USER0002", "USER0003", "USER0004",
                "USER0005", "USER0006", "USER0007", "USER0008", "USER0010")), REACHED_TOP);
    }

    /**
     * F8 when every user behind the last one shown is gone: the rows are cleared, none is
     * filled, the page number stays 00000001 and the bottom-of-list message is shown. F7 then
     * says already at the top, and Enter lists the ten users that remain.
     */
    @TestTemplate
    void f8WhenTheFileShrankShowsAnEmptyPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        deleteUsers(users(10, 22));

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage("00000001"), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, emptyPage("00000001"), ALREADY_AT_TOP);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_BOTTOM);
    }

    /**
     * The page number counts key presses, not places in the file: with two users added in
     * front since page 2 was read, F7 fills ten rows, finds a further user before them, shows
     * no top-of-list message and still lowers the page number to 1; F7 again refuses to go
     * further although two users precede row 1, and Enter lists from the first of them.
     */
    @TestTemplate
    void thePageNumberCountsKeyPressesNotPlacesInTheFile(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        addUser("AAAA0001");
        addUser("AAAA0002");

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), ALREADY_AT_TOP);

        screen.pressEnter();
        assertList(screen, page("00000001", List.of("AAAA0001", "AAAA0002", "ADMIN001", "USER0001", "USER0002",
                "USER0003", "USER0004", "USER0005", "USER0006", "USER0007")), NO_MESSAGE);
    }

    /**
     * Every listing shows the file as it is at that moment: an eleventh user added while the
     * page is open takes the bottom-of-list message away at the next Enter and is alone on
     * page 2; a user deleted then is gone from the next listing, and the others move up.
     */
    @TestTemplate
    void everyListingShowsTheFileAsItIsThen(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        addUser("USER0006");
        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(6, 6)), REACHED_BOTTOM);

        deleteUser("ADMIN003");
        screen.pressEnter();
        assertList(screen, page("00000001", List.of("ADMIN001", "ADMIN002", "ADMIN004", "ADMIN005", "USER0001",
                "USER0002", "USER0003", "USER0004", "USER0005", "USER0006")), REACHED_BOTTOM);
    }

    /**
     * Nothing is locked by a page that is shown: the record of USER0002 is rewritten with
     * another last name while the list shows it, the rewrite succeeds, and the next Enter
     * shows the new name in row 7.
     */
    @TestTemplate
    void aUserRewrittenWhileThePageIsOpenShowsChangedAtTheNextEnter(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        renameUser("USER0002", "Renamed-Since");
        String key = HexFormat.of().formatHex("USER0002".getBytes(StandardCharsets.ISO_8859_1));
        UserRecord onFile = UserRecord.decode(
                HexFormat.of().parseHex(DataDump.of(dataDir()).get("USRSEC").get(key)));
        assertEquals("Renamed-Since", onFile.getLastName().strip(), "last name on file");

        screen.pressEnter();

        assertListWith(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM,
                new Person("USER0002", "AJITH", "Renamed-Since", "U"));
    }
}
