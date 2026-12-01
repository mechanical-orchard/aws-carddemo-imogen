package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where F3 leads from every screen that has it. A screen opened from a menu returns to that
 * menu, also after it has looked a record up; a screen opened from a list with a selection
 * returns to the list. Each program keeps its caller in the communication area
 * (CDEMO-FROM-PROGRAM) and transfers back to it.
 */
@ScreenTest(config = HarnessConfig.class)
class ReturnWithF3JourneyTest extends Journey {

    private static final String ACCOUNT = "00000000002";
    private static final String CARD = "0923877193247330";

    private static void backToTheMainMenu(ScreenTestContext screen) {
        press(screen, "F3", "COMEN01C", "CM00");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    private static void backToTheAdminMenu(ScreenTestContext screen) {
        press(screen, "F3", "COADM01C", "CA00");
        show(screen, "OPTION", "");
        message(screen, "");
    }

    /**
     * The ten screens of the main menu, each used before it is left: an account looked up on
     * the account view and fetched on the account update, the card list and the transaction
     * list paged forward, a card looked up on the card view and fetched on the card update, a
     * transaction looked up on the transaction view, a field typed on the transaction add and
     * on the reports, a balance shown on the bill payment. F3 returns to the main menu from
     * each, and nothing is written.
     */
    @TestTemplate
    void everyScreenOpenedFromTheMainMenuReturnsToIt(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");

        open(screen, "01", "COACTVWC", "CAVW");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        show(screen, "ACSFNAM", "Enrico");
        backToTheMainMenu(screen);

        open(screen, "02", "COACTUPC", "CAUP");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        show(screen, "ACSFNAM", "Enrico");
        backToTheMainMenu(screen);

        open(screen, "03", "COCRDLIC", "CCLI");
        screen.pressFunctionKey("F8");
        show(screen, "PAGENO", "2");
        backToTheMainMenu(screen);

        open(screen, "04", "COCRDSLC", "CCDL");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.fillIn("CARDSID", CARD);
        screen.pressEnter();
        show(screen, "CRDNAME", "Enrico Rosenbaum");
        backToTheMainMenu(screen);

        open(screen, "05", "COCRDUPC", "CCUP");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.fillIn("CARDSID", CARD);
        screen.pressEnter();
        show(screen, "CRDNAME", "ENRICO ROSENBAUM");
        backToTheMainMenu(screen);

        open(screen, "06", "COTRN00C", "CT00");
        screen.pressFunctionKey("F8");
        show(screen, "PAGENUM", "00000002");
        backToTheMainMenu(screen);

        open(screen, "07", "COTRN01C", "CT01");
        screen.fillIn("TRNIDIN", "0000000000683580");
        screen.pressEnter();
        show(screen, "TDESC", "Purchase at Abshire-Lowe");
        backToTheMainMenu(screen);

        open(screen, "08", "COTRN02C", "CT02");
        screen.fillIn("ACTIDIN", ACCOUNT);
        backToTheMainMenu(screen);

        open(screen, "09", "CORPT00C", "CR00");
        screen.fillIn("MONTHLY", "X");
        backToTheMainMenu(screen);

        open(screen, "10", "COBIL00C", "CB00");
        screen.fillIn("ACTIDIN", ACCOUNT);
        screen.pressEnter();
        show(screen, "CURBAL", "+0000000158.00");
        backToTheMainMenu(screen);
    }

    /**
     * The card view and the card update opened with S and U on the card list return to the
     * list, and the transaction view opened with S on the transaction list returns to that
     * list; each list then returns to the main menu.
     */
    @TestTemplate
    void aScreenOpenedFromAListOfTheMainMenuReturnsToTheList(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");

        open(screen, "03", "COCRDLIC", "CCLI");
        screen.fillIn("CRDSEL3", "S");
        screen.pressEnter();
        assertArrival(screen, "COCRDSLC", "CCDL");
        show(screen, "CARDSID", CARD);
        press(screen, "F3", "COCRDLIC", "CCLI");
        show(screen, "CRDNUM3", CARD);
        message(screen, "");

        screen.fillIn("CRDSEL3", "U");
        screen.pressEnter();
        assertArrival(screen, "COCRDUPC", "CCUP");
        show(screen, "CARDSID", CARD);
        press(screen, "F3", "COCRDLIC", "CCLI");
        show(screen, "CRDNUM3", CARD);
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "06", "COTRN00C", "CT00");
        screen.fillIn("SEL0002", "S");
        screen.pressEnter();
        assertArrival(screen, "COTRN01C", "CT01");
        show(screen, "TRNID", "0000000001774260");
        show(screen, "TRNAMT", "-00000919.00");
        press(screen, "F3", "COTRN00C", "CT00");
        show(screen, "TRNID02", "0000000001774260");
        message(screen, "");
        backToTheMainMenu(screen);
    }

    /**
     * The four user screens of the menu for administrators, each used before it is left: the
     * list paged, a field typed on the add form, a user fetched on the update form and on the
     * delete form. F3 returns to the menu from each. On the update form F3 saves before it
     * leaves (COUSR02C MAIN-PARA performs UPDATE-USER-INFO and then transfers); with nothing
     * changed there is nothing to save, and the menu is shown with no message.
     */
    @TestTemplate
    void everyScreenOpenedFromTheAdminMenuReturnsToIt(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");

        open(screen, "01", "COUSR00C", "CU00");
        screen.pressFunctionKey("F8");
        screen.assertScreenId("COUSR00C");
        backToTheAdminMenu(screen);

        open(screen, "02", "COUSR01C", "CU01");
        screen.fillIn("FNAME", "NOBODY");
        backToTheAdminMenu(screen);

        open(screen, "03", "COUSR02C", "CU02");
        screen.fillIn("USRIDIN", "USER0002");
        screen.pressEnter();
        show(screen, "FNAME", "AJITH");
        message(screen, "Press PF5 key to save your updates ...");
        backToTheAdminMenu(screen);

        open(screen, "04", "COUSR03C", "CU03");
        screen.fillIn("USRIDIN", "USER0002");
        screen.pressEnter();
        show(screen, "FNAME", "AJITH");
        backToTheAdminMenu(screen);
    }

    /**
     * The update form and the delete form opened with U and D on the list of users return to
     * the list with F3: from the update form once a change was saved by that F3, from the
     * delete form with nothing deleted. The list then returns to the menu.
     */
    @TestTemplate
    void aUserFormOpenedFromTheListReturnsToTheList(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        open(screen, "01", "COUSR00C", "CU00");
        show(screen, "USRID07", "USER0002");
        show(screen, "LNAME07", "KUMAR");

        screen.fillIn("SEL0007", "U");
        screen.pressEnter();
        assertArrival(screen, "COUSR02C", "CU02");
        show(screen, "USRIDIN", "USER0002");
        screen.fillIn("LNAME", "KUMARAN");
        press(screen, "F3", "COUSR00C", "CU00");
        show(screen, "USRID07", "USER0002");
        show(screen, "LNAME07", "KUMARAN");

        screen.fillIn("SEL0007", "D");
        screen.pressEnter();
        assertArrival(screen, "COUSR03C", "CU03");
        show(screen, "USRIDIN", "USER0002");
        show(screen, "LNAME", "KUMARAN");
        press(screen, "F3", "COUSR00C", "CU00");
        show(screen, "USRID07", "USER0002");
        backToTheAdminMenu(screen);
    }
}
