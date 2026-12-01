package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The transfers between the programs that no other journey takes, and the inventory of all of
 * them. Each line names a transfer the COBOL source makes with XCTL, the key that takes it, and
 * the journey that reaches the source through sign-on and the menus, takes the transfer,
 * asserts the target with what it was handed, and presses the target's key back.
 *
 * <pre>
 * from      to                     key                    journey
 * COSGN00C  COMEN01C               Enter, regular user    here: signOnLeadsToTheMenuOfTheUsersTypeAndF3LeadsBack
 * COSGN00C  COADM01C               Enter, administrator   here: signOnLeadsToTheMenuOfTheUsersTypeAndF3LeadsBack
 * COMEN01C  COACTVWC COACTUPC      Enter, options 1 to 10 UserMenuTourJourneyTest#everyOptionOfTheMainMenuAndBack
 *           COCRDLIC COCRDSLC
 *           COCRDUPC COTRN00C
 *           COTRN01C COTRN02C
 *           CORPT00C COBIL00C
 * COMEN01C  COSGN00C               F3                     UserMenuTourJourneyTest#everyOptionOfTheMainMenuAndBack
 * COADM01C  COUSR00C COUSR01C      Enter, options 1 to 4  AdminMenuTourJourneyTest#everyOptionOfTheAdminMenuAndBack
 *           COUSR02C COUSR03C
 * COADM01C  COSGN00C               F3                     AdminMenuTourJourneyTest#everyOptionOfTheAdminMenuAndBack
 * each of the ten screens of       F3, after a look-up    ReturnWithF3JourneyTest#everyScreenOpenedFromTheMainMenuReturnsToIt
 *           the main menu, to
 *           COMEN01C
 * COUSR00C COUSR01C COUSR02C       F3, after a look-up    ReturnWithF3JourneyTest#everyScreenOpenedFromTheAdminMenuReturnsToIt
 *           COUSR03C, to COADM01C
 * COCRDLIC  COCRDSLC               S and Enter            ReturnWithF3JourneyTest#aScreenOpenedFromAListOfTheMainMenuReturnsToTheList
 * COCRDSLC  its caller COCRDLIC    F3                     the same
 * COCRDLIC  COCRDUPC               U and Enter            the same
 * COCRDUPC  its caller COCRDLIC    F3                     the same; after a save,
 *                                                         CardSelectionJourneyTest#aCardIsViewedUpdatedAndViewedAgain
 * COTRN00C  COTRN01C               S and Enter            the same
 * COTRN01C  its caller COTRN00C    F3                     the same
 * COTRN01C  COTRN00C               F5                     here: f5OnATransactionViewOpenedFromTheMenuLeadsToTheList,
 *                                                         f5OnATransactionViewOpenedFromTheListLeadsToTheListStartedAnew
 * COUSR00C  COUSR02C               U and Enter            ReturnWithF3JourneyTest#aUserFormOpenedFromTheListReturnsToTheList
 * COUSR02C  its caller COUSR00C    F3                     the same
 * COUSR00C  COUSR03C               D and Enter            the same
 * COUSR03C  its caller COUSR00C    F3                     the same
 * COUSR02C  COADM01C               F12                    here: f12OnAUserFormLeadsToTheAdminMenuAlsoWhenTheListOpenedIt
 * COUSR03C  COADM01C               F12                    here: f12OnAUserFormLeadsToTheAdminMenuAlsoWhenTheListOpenedIt
 * </pre>
 *
 * <p>Where the source decides the way back otherwise than "to the caller", the journeys assert
 * what the source does:
 * <ul>
 *   <li>A menu reached with F3 from a screen is no way back to that screen: F3 on a menu leads to
 *       COSGN00C, and F3 there ends the conversation with the sign-off text.
 *   <li>The transaction list reached with F5 from the view does not return to the view: its F3
 *       names COMEN01C whoever transferred to it.
 *   <li>F12 on the user update and the user delete form names COADM01C whoever opened the form.
 *   <li>Account View, Account Update, Transaction Add, Reports and Bill Payment have the main
 *       menu as their only caller, so "their caller" and COMEN01C are the same transfer.
 * </ul>
 *
 * <p>Transfers the source names that no path through sign-on and the menus takes:
 * <ul>
 *   <li>COMEN01C to COPAUS0C and COADM01C to COTRTLIC and COTRTUPC: the programs are not
 *       installed, and the option is answered on the menu (the two menu tours).
 *   <li>COUSR00C, COUSR01C, COUSR02C, COUSR03C, COTRN00C, COTRN01C, COTRN02C, COBIL00C and
 *       CORPT00C to COSGN00C: taken only when the program is started with no communication area,
 *       which a user who signed on never does; each screen's own tests start it that way.
 *   <li>COCRDLIC to itself: 0000-MAIN transfers to CCARD-NEXT-PROG only in the two arms that have
 *       put the card view or the card update there.
 * </ul>
 */
@ScreenTest(config = HarnessConfig.class)
class NavigationEdgesJourneyTest extends Journey {

    private static void backToTheMainMenu(ScreenTestContext screen) {
        press(screen, "F3", "COMEN01C", "CM00");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    private static void assertAdminMenu(ScreenTestContext screen) {
        assertArrival(screen, "COADM01C", "CA00");
        show(screen, "OPTN001", "01. User List (Security)");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    /** The transaction list as F5 on the view shows it: page 1, from the second transaction of the file on. */
    private static void assertListFromTheSecondTransaction(ScreenTestContext screen) {
        show(screen, "PAGENUM", "00000001");
        show(screen, "TRNIDIN", "");
        show(screen, "TRNID01", "0000000001774260");
        show(screen, "TAMT001", "-00000919.00");
        show(screen, "TRNID02", "0000000006292564");
        show(screen, "TRNID10", "0000000025430891");
        show(screen, "SEL0001", "");
        message(screen, "");
    }

    /** The list of users as an arrival shows it, with USER0002 unchanged in row 7. */
    private static void assertUserList(ScreenTestContext screen) {
        assertArrival(screen, "COUSR00C", "CU00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "USRID01", "ADMIN001");
        show(screen, "USRID07", "USER0002");
        show(screen, "FNAME07", "AJITH");
        show(screen, "LNAME07", "KUMAR");
        show(screen, "UTYPE07", "U");
        show(screen, "USRID10", "USER0005");
    }

    /**
     * COSGN00C hands a regular user to COMEN01C and an administrator to COADM01C
     * (READ-USER-SEC-FILE). F3 on either menu transfers back to COSGN00C with nothing carried
     * over (RETURN-TO-SIGNON-SCREEN), which shows its screen anew: no user id, no message.
     */
    @TestTemplate
    void signOnLeadsToTheMenuOfTheUsersTypeAndF3LeadsBack(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        show(screen, "OPTN001", "01. Account View");
        press(screen, "F3", "COSGN00C", "CC00");
        show(screen, "USERID", "");
        message(screen, "");

        signOn(screen, ADMIN, "COADM01C", "CA00");
        show(screen, "OPTN001", "01. User List (Security)");
        press(screen, "F3", "COSGN00C", "CC00");
        show(screen, "USERID", "");
        message(screen, "");
    }

    /**
     * F5 on the transaction view transfers to the transaction list (COTRN01C MAIN-PARA names
     * COTRN00C for that key). The list starts anew as on any arrival, at the beginning of the
     * file and as page 1, but the key of the arrival is still F5, and PROCESS-PAGE-FORWARD
     * reads one record ahead for every key but Enter, F7 and F3: the page shows the second to
     * the eleventh transaction. F3 on the list leads to the main menu, not back to the view:
     * its F3 names COMEN01C.
     */
    @TestTemplate
    void f5OnATransactionViewOpenedFromTheMenuLeadsToTheList(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "07", "COTRN01C", "CT01");
        screen.fillIn("TRNIDIN", "0000000000683580");
        screen.pressEnter();
        show(screen, "TRNID", "0000000000683580");
        show(screen, "TRNAMT", "+00000504.77");

        press(screen, "F5", "COTRN00C", "CT00");
        assertListFromTheSecondTransaction(screen);

        backToTheMainMenu(screen);
    }

    /**
     * The same key on a view the list opened with S on its second page: the view was handed
     * the selected id and shows that transaction. F5 leads to the list, which does not come
     * back on the page it was left from: it starts anew as it does from the menu's view, with
     * the second to the eleventh transaction as page 1. F3 on the list leads to the main menu.
     */
    @TestTemplate
    void f5OnATransactionViewOpenedFromTheListLeadsToTheListStartedAnew(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "06", "COTRN00C", "CT00");
        screen.pressFunctionKey("F8");
        show(screen, "PAGENUM", "00000002");
        show(screen, "TRNID01", "0000000025430891");

        screen.fillIn("SEL0001", "S");
        screen.pressEnter();
        assertArrival(screen, "COTRN01C", "CT01");
        show(screen, "TRNIDIN", "0000000025430891");
        show(screen, "TRNID", "0000000025430891");
        message(screen, "");

        press(screen, "F5", "COTRN00C", "CT00");
        assertListFromTheSecondTransaction(screen);

        backToTheMainMenu(screen);
    }

    /**
     * F12 on the user update form and on the user delete form transfers to the menu for
     * administrators wherever the form was opened from: both name COADM01C for that key, where
     * F3 goes back to the caller. Walked from the list with U and with D, and from the menu;
     * nothing is saved or deleted, and the list shows the user as before.
     */
    @TestTemplate
    void f12OnAUserFormLeadsToTheAdminMenuAlsoWhenTheListOpenedIt(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        open(screen, "01", "COUSR00C", "CU00");
        assertUserList(screen);
        screen.fillIn("SEL0007", "U");
        screen.pressEnter();
        assertArrival(screen, "COUSR02C", "CU02");
        show(screen, "USRIDIN", "USER0002");
        show(screen, "FNAME", "AJITH");
        show(screen, "LNAME", "KUMAR");
        show(screen, "USRTYPE", "U");
        message(screen, "Press PF5 key to save your updates ...");
        screen.fillIn("LNAME", "NOT SAVED");
        screen.pressFunctionKey("F12");
        assertAdminMenu(screen);

        open(screen, "01", "COUSR00C", "CU00");
        assertUserList(screen);
        screen.fillIn("SEL0007", "D");
        screen.pressEnter();
        assertArrival(screen, "COUSR03C", "CU03");
        show(screen, "USRIDIN", "USER0002");
        show(screen, "FNAME", "AJITH");
        show(screen, "LNAME", "KUMAR");
        show(screen, "USRTYPE", "U");
        message(screen, "Press PF5 key to delete this user ...");
        screen.pressFunctionKey("F12");
        assertAdminMenu(screen);

        open(screen, "03", "COUSR02C", "CU02");
        screen.fillIn("USRIDIN", "USER0002");
        screen.pressEnter();
        show(screen, "LNAME", "KUMAR");
        screen.pressFunctionKey("F12");
        assertAdminMenu(screen);

        open(screen, "04", "COUSR03C", "CU03");
        screen.fillIn("USRIDIN", "USER0002");
        screen.pressEnter();
        show(screen, "LNAME", "KUMAR");
        screen.pressFunctionKey("F12");
        assertAdminMenu(screen);

        open(screen, "01", "COUSR00C", "CU00");
        assertUserList(screen);
    }
}
