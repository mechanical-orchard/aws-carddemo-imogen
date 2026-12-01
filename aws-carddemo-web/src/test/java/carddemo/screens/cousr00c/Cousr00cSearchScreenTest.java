package carddemo.screens.cousr00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The search id (USRIDIN, eight characters, no justification): Enter starts the list at the
 * first user whose id is equal to it or higher (COUSR00C PROCESS-ENTER-KEY, STARTBR), as page 1
 * and with the field blanked afterward. The id is used as typed, padded on the right with
 * spaces; a field that is untouched, holds spaces or was emptied starts the list at the first
 * user of the file.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cSearchScreenTest extends Cousr00cConversation {

    /**
     * A search id that is a user's id starts the list at that user: USER0003 shows USER0003,
     * USER0004 and USER0005 in rows 1 to 3 and nothing below, as page 1, the search id blank
     * again, with the bottom-of-list message.
     */
    @TestTemplate
    void aSearchIdThatIsAUsersIdStartsTheListAtThatUser(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "USER0003");

        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);
    }

    /**
     * On a longer file the page of a search is full and has no message: USER0005 shows
     * USER0005 to USER0014 as page 1.
     */
    @TestTemplate
    void aSearchOnALongerFileShowsAFullPageFromThatUser(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        search(screen, "USER0005");

        assertList(screen, page("00000001", users(5, 14)), NO_MESSAGE);
    }

    /**
     * A search id no user has starts the list at the next higher id; there is no not-found
     * message and no exact-match rule. ADMIN009, B and USER0000 each start at USER0001; ADMIN
     * and AAAAAAAA at ADMIN001.
     */
    @TestTemplate
    void aSearchIdNoUserHasStartsAtTheNextHigherId(ScreenTestContext screen) {
        openList(screen);

        search(screen, "ADMIN009");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "ADMIN");
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "B");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "AAAAAAAA");
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "USER0000");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);
    }

    /**
     * A short search id is padded on the right with spaces and nothing else: USER, U and
     * USER00 are keys lower than USER0001 and start there; USER0005 is that user alone; a
     * single A starts at ADMIN001. Nothing is trimmed, zero-filled or moved to the right.
     */
    @TestTemplate
    void aShortSearchIdIsPaddedOnTheRightWithSpaces(ScreenTestContext screen) {
        openList(screen);

        search(screen, "USER");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "USER0005");
        assertList(screen, page("00000001", users(5, 5)), REACHED_BOTTOM);

        search(screen, "U");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "A");
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        search(screen, "USER00");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);
    }

    /**
     * An untouched search id starts the list at the first user, and a search is not applied a
     * second time: after USER0003, Enter with nothing touched shows ADMIN001 to USER0005 again.
     */
    @TestTemplate
    void aSearchIsNotAppliedASecondTime(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0003");
        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);

        screen.pressEnter();

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * Eight spaces typed into the search id are no search id: the list starts at the first
     * user, with no message about the id.
     */
    @TestTemplate
    void eightSpacesAreNoSearchId(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0003");
        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);

        search(screen, "        ");

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /** One space typed into the search id is no search id either. */
    @TestTemplate
    void oneSpaceIsNoSearchId(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0003");
        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);

        search(screen, " ");

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A search id typed and then overtyped with spaces is no search id: the list starts at the
     * first user and not at USER0004. The same for an id an invalid key had left in the field.
     */
    @TestTemplate
    void aSearchIdOvertypedWithSpacesIsNoSearchId(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0003");
        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);

        screen.fillIn("USRIDIN", "USER0004");
        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.fillIn("USRIDIN", "USER0004");
        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", SAMPLE_USERS).search("USER0004"), INVALID_KEY);
        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A search id typed and then erased, on a page that was sent with the field blank, is not
     * received: the list starts at the first user.
     */
    @TestTemplate
    void aSearchIdTypedAndErasedIsNoSearchId(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0004");
        assertList(screen, page("00000001", users(4, 5)), REACHED_BOTTOM);

        screen.fillIn("USRIDIN", "USER0003");
        Keys.eraseEof(screen, "USRIDIN");
        screen.pressEnter();

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A search id an answer left in the field is searched by the next Enter with nothing
     * touched: typed before F7 on page 1 it stays with 'You are already at the top of the
     * page...', and Enter then lists from USER0003 and blanks the field.
     */
    @TestTemplate
    void aSearchIdKeptByF7AtTheTopIsSearchedByTheNextEnter(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0003");
        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SAMPLE_USERS).search("USER0003"), ALREADY_AT_TOP);

        screen.pressEnter();

        assertList(screen, page("00000001", users(3, 5)), REACHED_BOTTOM);
    }

    /** A search id kept by an invalid key is searched by the next Enter as well. */
    @TestTemplate
    void aSearchIdKeptByAnInvalidKeyIsSearchedByTheNextEnter(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0004");
        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", SAMPLE_USERS).search("USER0004"), INVALID_KEY);

        screen.pressEnter();

        assertList(screen, page("00000001", users(4, 5)), REACHED_BOTTOM);
    }

    /**
     * A search id kept by F8 at the bottom, and one kept by a page back, are searched by the
     * next Enter too: on the last page of 23 users USER0002 stays through 'You are already at
     * the bottom of the page...' and through the page F7 shows, and Enter then lists from
     * USER0002 as page 1.
     */
    @TestTemplate
    void aSearchIdKeptByF8AtTheBottomAndByAPageBackIsSearchedByTheNextEnter(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        screen.pressFunctionKey("F8");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
        screen.fillIn("USRIDIN", "USER0002");

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)).search("USER0002"), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0002"), NO_MESSAGE);

        screen.pressEnter();
        assertList(screen, page("00000001", users(2, 11)), NO_MESSAGE);
    }

    /**
     * The search id is used as typed and is not put in upper case: on a file whose ids are all
     * in lower case, userb starts the list at userb, where an id made upper case would start
     * it elsewhere.
     */
    @TestTemplate
    void aSearchIdInLowerCaseIsNotPutInUpperCase(ScreenTestContext screen) {
        reseed(people(List.of("ADMIN001", "usera", "userb", "userc")));
        arriveOnTheMenu(screen, "ADMIN001");
        deleteUser("ADMIN001");
        takeOptionOne(screen);
        assertList(screen, page("00000001", List.of("usera", "userb", "userc")), REACHED_BOTTOM);

        search(screen, "userb");
        assertList(screen, page("00000001", List.of("userb", "userc")), REACHED_BOTTOM);

        search(screen, "userc");
        assertList(screen, page("00000001", List.of("userc")), REACHED_BOTTOM);
    }

    /**
     * Digits are characters of the key like any other: on a file whose ids are all digits,
     * 23456789 starts the list at that user and a single 2 at the first id not lower than it.
     */
    @TestTemplate
    void aSearchIdOfDigitsIsComparedAsCharacters(ScreenTestContext screen) {
        reseed(people(List.of("ADMIN001", "12345678", "23456789", "34567890")));
        arriveOnTheMenu(screen, "ADMIN001");
        deleteUser("ADMIN001");
        takeOptionOne(screen);
        assertList(screen, page("00000001", List.of("12345678", "23456789", "34567890")), REACHED_BOTTOM);

        search(screen, "23456789");
        assertList(screen, page("00000001", List.of("23456789", "34567890")), REACHED_BOTTOM);

        search(screen, "2");
        assertList(screen, page("00000001", List.of("23456789", "34567890")), REACHED_BOTTOM);

        search(screen, "3456789");
        assertList(screen, page("00000001", List.of("34567890")), REACHED_BOTTOM);
    }

    /**
     * No character is refused in a search id: a hyphen, a period and a space inside it get
     * no message about the id; each is a key lower than USER0001, where the list then starts.
     */
    @TestTemplate
    void marksAndASpaceInsideASearchIdAreNotRefused(ScreenTestContext screen) {
        openList(screen);

        search(screen, "USER-001");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "ADMIN005");
        assertList(screen, page("00000001", List.of("ADMIN005", "USER0001", "USER0002", "USER0003", "USER0004", "USER0005")),
                REACHED_BOTTOM);

        search(screen, "USER.001");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);

        search(screen, "USER0005");
        assertList(screen, page("00000001", users(5, 5)), REACHED_BOTTOM);

        search(screen, "US ER001");
        assertList(screen, page("00000001", users(1, 5)), REACHED_BOTTOM);
    }

    /**
     * A leading space is part of the search id and is not trimmed: ' USER003' is a key lower
     * than every id on file, so the list starts at the first user and not at USER0003.
     */
    @TestTemplate
    void aLeadingSpaceIsPartOfTheSearchId(ScreenTestContext screen) {
        openList(screen);
        search(screen, "USER0004");
        assertList(screen, page("00000001", users(4, 5)), REACHED_BOTTOM);

        search(screen, " USER003");

        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * The search id is a starting point, not a filter, and its page is page 1: from USER0005,
     * F8 shows USER0015 to USER0022 as page 2 with the bottom-of-list message, F7 the ten users
     * from USER0005 again as page 1 with no message, and F7 once more 'You are already at the
     * top of the page...' although five users precede the first row.
     */
    @TestTemplate
    void aSearchIsAStartingPointAndItsPageIsPageOne(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        search(screen, "USER0005");
        assertList(screen, page("00000001", users(5, 14)), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", users(15, 22)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", users(5, 14)), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", users(5, 14)), ALREADY_AT_TOP);
    }
}
