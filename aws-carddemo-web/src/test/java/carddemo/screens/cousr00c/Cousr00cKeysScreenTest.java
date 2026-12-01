package carddemo.screens.cousr00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of the list (COUSR00C MAIN-PARA, EVALUATE EIBAID): Enter lists anew from the first
 * user or acts on what is typed, F3 leaves for the menu for administrators, F7 and F8 page or
 * say that there is nowhere to page to, and every other key, Clear and the PA keys included,
 * is answered with 'Invalid key pressed. Please see below...' on the page as it came back.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr00cKeysScreenTest extends Cousr00cConversation {

    private static void openSecondPageOf23(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * Enter with nothing typed reads the list anew from the first user and shows it as page 1,
     * whatever page was shown: from page 3 of 23 users back to ADMIN001 and USER0001 to
     * USER0009, with no message; F8 then shows page 2 again.
     */
    @TestTemplate
    void enterWithNothingTypedShowsTheFirstPageAgain(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * On a file of exactly one page every Enter shows the same ten users as page 1 with 'You
     * have reached the bottom of the page...' again; the page number does not count up.
     */
    @TestTemplate
    void enterOnAFileOfOnePageShowsThatPageWithItsBottomMessageEachTime(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        for (int press = 1; press <= 5; press++) {
            screen.pressEnter();
            assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
        }
    }

    /**
     * F3 leaves for the menu for administrators, shown anew with nothing in OPTION and no
     * message; the administrator is still signed on and option 1 lists again.
     */
    @TestTemplate
    void f3LeadsToTheMenuForAdministrators(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * F3 looks at nothing typed: on page 2 with D against USER0011 and a search id typed it
     * still leads to the menu; no delete screen appears, nobody is searched, and the list
     * entered again shows page 1 with nothing typed.
     */
    @TestTemplate
    void f3IgnoresASelectionAndASearchIdTyped(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        mark(screen, 2, "D");
        screen.fillIn("USRIDIN", "USER0005");

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        takeOptionOne(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /** F3 after an invalid key leads to the menu as well, with no message carried along. */
    @TestTemplate
    void f3AfterAnInvalidKeyLeadsToTheMenu(ScreenTestContext screen) {
        openList(screen);
        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", SAMPLE_USERS), INVALID_KEY);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F7 on page 2 shows the ten users before the first one shown, in ascending order, as page
     * 1 with 'You have reached the top of the page...'; F8 then leads forward to page 2 again.
     */
    @TestTemplate
    void f7OnTheSecondPageShowsTheFirst(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * F7 on page 1 reads nothing: 'You are already at the top of the page...' replaces the
     * bottom-of-list message, and rows and page number stay as they were.
     */
    @TestTemplate
    void f7OnTheFirstPageSaysAlreadyAtTheTop(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_TOP);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_TOP);
    }

    /**
     * F7 keeps what was typed when it has nowhere to go: the search id and the selection
     * character are still shown with 'You are already at the top of the page...'.
     */
    @TestTemplate
    void f7OnTheFirstPageKeepsWhatWasTyped(ScreenTestContext screen) {
        openList(screen);
        screen.fillIn("USRIDIN", "USER0002");
        mark(screen, 4, "D");

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000001", SAMPLE_USERS).search("USER0002").selected(4, "D"), ALREADY_AT_TOP);
    }

    /**
     * The page a search shows is page 1 although users precede its first row: F7 on it says
     * 'You are already at the top of the page...' and does not show ADMIN001 to USER0014.
     */
    @TestTemplate
    void f7OnThePageOfASearchSaysAlreadyAtTheTopAlthoughUsersPrecede(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        search(screen, "USER0015");
        assertList(screen, page("00000001", users(15, 22)), REACHED_BOTTOM);

        screen.pressFunctionKey("F7");

        assertList(screen, page("00000001", users(15, 22)), ALREADY_AT_TOP);
    }

    /**
     * F8 while users follow shows the next ten as the next page: USER0010 to USER0019 as page
     * 2, with no message; USER0009, the last row of page 1, is not repeated.
     */
    @TestTemplate
    void f8ShowsTheNextTenUsers(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * F8 when the last listing met the end of the file reads nothing: 'You are already at the
     * bottom of the page...', not 'You have reached the bottom of the page...', the ten rows
     * and the page number unchanged, also when pressed twice.
     */
    @TestTemplate
    void f8OnAFileOfOnePageSaysAlreadyAtTheBottom(ScreenTestContext screen) {
        openList(screen);
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_BOTTOM);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000001", SAMPLE_USERS), ALREADY_AT_BOTTOM);
    }

    /**
     * F8 on the last page of three keeps the page: the three users of page 3, page number
     * 00000003, a typed search id and a typed selection all stay, with 'You are already at the
     * bottom of the page...'.
     */
    @TestTemplate
    void f8OnTheLastPageKeepsThePageAndWhatWasTyped(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
        screen.fillIn("USRIDIN", "USER0002");
        mark(screen, 2, "U");

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000003", users(20, 22)).search("USER0002").selected(2, "U"), ALREADY_AT_BOTTOM);
    }

    /** F8 on a list shorter than a page: the three rows stay with 'You are already at the bottom of the page...'. */
    @TestTemplate
    void f8OnAShortListSaysAlreadyAtTheBottom(ScreenTestContext screen) {
        reseed(usersOnFile(3));
        openList(screen);
        assertList(screen, page("00000001", listOf(3)), REACHED_BOTTOM);

        screen.pressFunctionKey("F8");

        assertList(screen, page("00000001", listOf(3)), ALREADY_AT_BOTTOM);
    }

    /**
     * F5 is an invalid key: the page comes back as it was sent, with the search id and the
     * selection character typed, under 'Invalid key pressed. Please see below...'. Nothing is
     * searched and nobody is selected, and the position is unchanged: F8 afterward shows page
     * 3, where the selection character is still in its row and the search id is blanked by the
     * listing.
     */
    @TestTemplate
    void f5IsAnInvalidKeyAndKeepsThePageAndWhatWasTyped(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");
        mark(screen, 4, "U");

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003").selected(4, "U"), INVALID_KEY);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)).selected(4, "U"), REACHED_BOTTOM);
    }

    /**
     * After an invalid key F7 pages back from the page that was shown: page 1 with 'You have
     * reached the top of the page...', the search id typed before still in its field.
     */
    @TestTemplate
    void afterAnInvalidKeyF7PagesBackFromThePageShown(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000002", SECOND_PAGE).search("USER0003"), INVALID_KEY);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE).search("USER0003"), REACHED_TOP);
    }

    /**
     * F1, F2, F4, F6 and F9 to F12 are each an invalid key: F12 does not go back, F4 does not
     * clear, and the page stays with what was typed.
     */
    @TestTemplate
    void f1F2F4F6AndF9ToF12AreInvalidKeys(ScreenTestContext screen) {
        openList(screen);

        for (int key : new int[] {1, 2, 4, 6, 9, 10, 11, 12}) {
            String typed = key % 2 == 0 ? "USER0002" : "ADMIN003";
            screen.fillIn("USRIDIN", typed);
            screen.pressFunctionKey("F" + key);
            assertList(screen, page("00000001", SAMPLE_USERS).search(typed), INVALID_KEY);
        }
    }

    /**
     * F13 to F24 are each an invalid key as well: F15 is not F3, F19 and F20 do not page, F24
     * does not exit.
     */
    @TestTemplate
    void f13ToF24AreInvalidKeys(ScreenTestContext screen) {
        openList(screen);

        for (int key = 13; key <= 24; key++) {
            String typed = key % 2 == 0 ? "USER0002" : "ADMIN003";
            screen.fillIn("USRIDIN", typed);
            screen.pressFunctionKey("F" + key);
            assertList(screen, page("00000001", SAMPLE_USERS).search(typed), INVALID_KEY);
        }
    }

    /**
     * Clear sends no field: the list answers with the invalid-key message on a page that shows
     * no row, no page number, no search id and no selection. The position is untouched: F8
     * next shows page 3.
     */
    @TestTemplate
    void clearEmptiesThePageAndKeepsThePosition(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0003");
        mark(screen, 4, "U");

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);
    }

    /** After Clear on page 2, F7 pages back from that page: page 1 with the top-of-list message. */
    @TestTemplate
    void afterClearF7PagesBackFromThePageThatWasShown(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE), REACHED_TOP);
    }

    /**
     * After Clear, Enter has nothing typed to act on: neither the U against USER0013 nor the
     * search id is used, and page 1 is listed from the first user.
     */
    @TestTemplate
    void afterClearEnterListsFromTheFirstUser(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.fillIn("USRIDIN", "USER0015");
        mark(screen, 4, "U");

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * Clear on the last page, then F8: 'You are already at the bottom of the page...' over the
     * empty rows and the empty page number, because nothing is read and the page came back
     * empty.
     */
    @TestTemplate
    void afterClearOnTheLastPageF8SaysAlreadyAtTheBottomOverAnEmptyPage(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openSecondPageOf23(screen);
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000003", users(20, 22)), REACHED_BOTTOM);

        Keys.clear(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressFunctionKey("F8");
        assertList(screen, emptyPage(""), ALREADY_AT_BOTTOM);
    }

    /**
     * PA1 is answered as Clear is: the invalid-key message on an empty page; the D typed
     * against ADMIN001 selects nobody, and Enter afterward shows the ten users again.
     */
    @TestTemplate
    void pa1EmptiesThePageAndSelectsNobody(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 1, "D");

        Keys.pa1(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /** PA2 is answered the same way: an empty page with the invalid-key message, nobody selected. */
    @TestTemplate
    void pa2EmptiesThePageAndSelectsNobody(ScreenTestContext screen) {
        openList(screen);
        mark(screen, 1, "D");

        Keys.pa2(screen);
        assertList(screen, emptyPage(""), INVALID_KEY);

        screen.pressEnter();
        assertList(screen, page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A selection is acted on by Enter only, and a paging key carries it along: U typed
     * against USER0001 on page 1 is still in row 2 on page 2, now beside USER0011, with no
     * transfer; F7 brings it back beside USER0001 and F5 leaves it where it is.
     */
    @TestTemplate
    void aPagingKeyCarriesTheSelectionCharacterToThePageItShows(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "U");

        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE).selected(2, "U"), NO_MESSAGE);

        screen.pressFunctionKey("F7");
        assertList(screen, page("00000001", FIRST_PAGE).selected(2, "U"), REACHED_TOP);

        screen.pressFunctionKey("F5");
        assertList(screen, page("00000001", FIRST_PAGE).selected(2, "U"), INVALID_KEY);
    }

    /**
     * Enter acts on the selection for the user its row shows now: U typed against USER0001,
     * carried to page 2 by F8, selects USER0011 there.
     */
    @TestTemplate
    void enterActsOnACarriedSelectionForTheUserTheRowShowsNow(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);
        mark(screen, 2, "U");
        screen.pressFunctionKey("F8");
        assertList(screen, page("00000002", SECOND_PAGE).selected(2, "U"), NO_MESSAGE);

        screen.pressEnter();

        assertUpdateScreenFor(screen, "USER0011");
    }

    /**
     * The list has no other way out: F12, F4 and F2 stay on it with the invalid-key message,
     * and a selection character that is neither U nor D leads nowhere.
     */
    @TestTemplate
    void noOtherKeyOrCharacterLeavesTheList(ScreenTestContext screen) {
        reseed(usersOnFile(23));
        openList(screen);

        screen.pressFunctionKey("F12");
        assertList(screen, page("00000001", FIRST_PAGE), INVALID_KEY);
        screen.fillIn("USRIDIN", "USER0004");
        screen.pressFunctionKey("F4");
        assertList(screen, page("00000001", FIRST_PAGE).search("USER0004"), INVALID_KEY);
        screen.fillIn("USRIDIN", "USER0006");
        screen.pressFunctionKey("F2");
        assertList(screen, page("00000001", FIRST_PAGE).search("USER0006"), INVALID_KEY);

        screen.fillIn("USRIDIN", "        ");
        mark(screen, 1, "A");
        screen.pressEnter();
        assertList(screen, page("00000001", FIRST_PAGE).selected(1, "A"), INVALID_SELECTION);
    }
}
