package carddemo.screens.cousr00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * A read that fails in the middle of a browse (COUSR00C READNEXT-USER-SEC-FILE and
 * READPREV-USER-SEC-FILE, WHEN OTHER): the list says 'Unable to lookup User...' and shows what
 * it had read until then. The file holds ADMIN001 and USER0001 to USER0120; while a page is
 * shown the block that holds USER0042 to USER0083 becomes unreadable, so a browse reads
 * normally up to USER0041, or down to USER0084, and fails at the next read.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cDamagedFileScreenTest extends Cousr00cConversation {

    private static final String FIRST_UNREADABLE = "USER0042";
    private static final String LAST_UNREADABLE = "USER0083";

    /**
     * A read that fails inside the fill of a page: the search starts at USER0039, three users
     * are read, and the fourth read fails. The three rows are shown above empty rows as page
     * 1, with 'Unable to lookup User...' and a blank search id; the listing turned paging
     * forward off, so F8 says already at the bottom. With the file readable again Enter lists
     * from the first user.
     */
    @TestTemplate
    void aReadThatFailsInsideTheFillShowsTheRowsReadSoFar(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, "USER0039");
            assertList(screen, page("00000001", users(39, 41)), LOOKUP_FAILED);

            screen.pressFunctionKey("F8");
            assertList(screen, page("00000001", users(39, 41)), ALREADY_AT_BOTTOM);
        } finally {
            restoreUserFile(intact);
        }
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * A read that fails behind a full page: the search starts at USER0032, ten users fill the
     * rows, the page number is raised to 1, and the read that looks for an eleventh fails. The
     * ten rows are shown with 'Unable to lookup User...' and a blank search id, and F8 says
     * already at the bottom although users follow. F7 on that page says already at the top and
     * lets F8 read on: with the file readable again it shows the ten users behind USER0041 as
     * page 2.
     */
    @TestTemplate
    void aReadThatFailsBehindAFullPageShowsThePageAndTurnsPagingForwardOff(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, "USER0032");
            assertList(screen, page("00000001", users(32, 41)), LOOKUP_FAILED);

            screen.pressFunctionKey("F8");
            assertList(screen, page("00000001", users(32, 41)), ALREADY_AT_BOTTOM);

            screen.pressFunctionKey("F7");
            assertList(screen, page("00000001", users(32, 41)), ALREADY_AT_TOP);
        } finally {
            restoreUserFile(intact);
        }
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(42, 51)), NO_MESSAGE);
    }

    /**
     * F8 whose first read of the fill fails: the last user shown is read and dropped, the rows
     * are cleared, and the read of the next user fails. All ten rows are empty, the page number
     * stays 00000001 because no row was filled, the typed search id is blanked, and the message
     * is 'Unable to lookup User...'; F8 again says already at the bottom over the empty rows.
     */
    @TestTemplate
    void f8WhoseFirstReadOfTheFillFailsShowsAnEmptyPageWithItsNumberUnchanged(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        search(screen, "USER0032");
        assertList(screen, page("00000001", users(32, 41)), NO_MESSAGE);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.fillIn("USRIDIN", "USER0003");
            screen.pressFunctionKey("F8");
            assertList(screen, emptyPage("00000001"), LOOKUP_FAILED);

            screen.pressFunctionKey("F8");
            assertList(screen, emptyPage("00000001"), ALREADY_AT_BOTTOM);
        } finally {
            restoreUserFile(intact);
        }
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * A browse that cannot start because the record it would start on cannot be read: the
     * search id names an unreadable user, the start answers with another response, and the list
     * says 'Unable to lookup User...' over the page as it came back, the search id kept and no
     * page number moved. With the file readable again Enter lists from that user.
     */
    @TestTemplate
    void aSearchThatCannotStartOnAnUnreadableUserKeepsThePageAndTheSearchId(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            search(screen, "USER0050");
            assertList(screen, page("00000002", SECOND_PAGE).search("USER0050"), LOOKUP_FAILED);
        } finally {
            restoreUserFile(intact);
        }
        screen.pressEnter();
        assertList(screen, page("00000001", users(50, 59)), NO_MESSAGE);
    }

    /**
     * A read backward that fails inside the fill: page 2 begins with USER0087, three users are
     * read backward into rows 10, 9 and 8, and the next read fails. Rows 1 to 7 are empty, the
     * page number is unchanged, the typed search id is kept, and the message is 'Unable to
     * lookup User...'. Row 10 was filled, so F8 reads on behind USER0086 and counts the page
     * number up to 3 for the users of page 2.
     */
    @TestTemplate
    void aReadBackwardThatFailsInsideTheFillShowsTheRowsReadFromTheBottomUp(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        search(screen, "USER0077");
        assertList(screen, page("00000001", users(77, 86)), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(87, 96)), NO_MESSAGE);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            screen.fillIn("USRIDIN", "USER0003");
            screen.pressFunctionKey("F7");
            assertList(screen, page("00000002", List.of("", "", "", "", "", "", "", "USER0084", "USER0085", "USER0086"))
                    .search("USER0003"), LOOKUP_FAILED);

            screen.fillIn("USRIDIN", "        ");
            screen.pressFunctionKey("F8");
            assertList(screen, page("00000003", users(87, 96)), NO_MESSAGE);
        } finally {
            restoreUserFile(intact);
        }
    }

    /**
     * A read backward that fails behind ten filled rows: page 2 begins with USER0094, the ten
     * users before it fill the rows, and the read that looks for one more fails. The ten rows
     * are shown with 'Unable to lookup User...', the typed search id kept, and the page number
     * is set to 1: F7 again says already at the top, and F8 shows the users behind USER0093 as
     * page 2. The failed read writes nothing: after it, and after each key that follows, every
     * byte of the six data files is what it was before the F7, while the user file is still as
     * it was damaged.
     */
    @TestTemplate
    void aReadBackwardThatFailsBehindTenRowsShowsThemAsPageOne(ScreenTestContext screen) {
        reseed(usersOnFile(121));
        openList(screen);
        search(screen, "USER0084");
        assertList(screen, page("00000001", users(84, 93)), NO_MESSAGE);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(94, 103)), NO_MESSAGE);
        byte[] intact = damageUsers(FIRST_UNREADABLE, LAST_UNREADABLE);
        try {
            Map<ScreenData.File, byte[]> damaged = dataFilesNow();
            screen.fillIn("USRIDIN", "USER0003");
            screen.pressFunctionKey("F7");
            assertList(screen, page("00000001", users(84, 93)).search("USER0003"), LOOKUP_FAILED);
            assertDataFilesAre(damaged, "when the read backward behind ten rows failed");

            screen.pressFunctionKey("F7");
            assertList(screen, page("00000001", users(84, 93)).search("USER0003"), ALREADY_AT_TOP);
            assertDataFilesAre(damaged, "when F7 followed the read that failed");

            screen.pressFunctionKey("F8");
            assertList(screen, page("00000002", users(94, 103)), NO_MESSAGE);
            assertDataFilesAre(damaged, "when F8 followed the read that failed");
        } finally {
            restoreUserFile(intact);
        }
    }
}
