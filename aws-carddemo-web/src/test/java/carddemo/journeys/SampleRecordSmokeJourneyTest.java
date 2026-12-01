package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Every screen reached by the user it is offered to and asked for the first record of the
 * sample data that suits it: the first account (00000000001), the first card of the card file
 * (0500024453765740 of account 00000000050), the first transaction (0000000000683580), the
 * first user (ADMIN001). Sign-on (COSGN00C) leads a regular user to the main menu (COMEN01C)
 * and an administrator to the menu for administrators (COADM01C); the same option number
 * opens another screen on each, and neither menu offers the other's screens.
 */
@ScreenTest(config = HarnessConfig.class)
class SampleRecordSmokeJourneyTest extends Journey {

    private static final String ACCOUNT = "00000000001";
    private static final String FIRST_CARD = "0500024453765740";
    private static final String ACCOUNT_OF_THE_FIRST_CARD = "00000000050";
    private static final String FIRST_TRANSACTION = "0000000000683580";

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
     * USER0001 opens the ten screens of the main menu in turn. Account View and Account Update
     * show the first account and its customer, Immanuel Kessler; the card list its first page
     * and the card view and card update the first card; the transaction list its first page and
     * the transaction view the first transaction; Transaction Add finds the card of the account;
     * Reports asks for the confirmation of a monthly report; Bill Payment shows the balance.
     * Nothing is written, and F3 returns to the menu each time.
     */
    @TestTemplate
    void aRegularUserAsksEveryScreenOfTheMainMenuForItsFirstRecord(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        show(screen, "OPTN001", "01. Account View");

        open(screen, "01", "COACTVWC", "CAVW");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        show(screen, "ACSTTUS", "Y");
        show(screen, "ACURBAL", "+        194.00");
        show(screen, "ACRDLIM", "+      2,020.00");
        show(screen, "ACSTNUM", "000000001");
        show(screen, "ACSFNAM", "Immanuel");
        show(screen, "ACSLNAM", "Kessler");
        show(screen, "ACSTSSN", "020-97-3888");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "02", "COACTUPC", "CAUP");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COACTUPC");
        show(screen, "ACSTTUS", "Y");
        show(screen, "ACURBAL", "+        194.00");
        show(screen, "ACSTNUM", "000000001");
        show(screen, "ACSFNAM", "Immanuel");
        show(screen, "ACSLNAM", "Kessler");
        show(screen, "ACSTFCO", "274");
        show(screen, "INFOMSG", "Update account details presented above.");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "03", "COCRDLIC", "CCLI");
        show(screen, "PAGENO", "1");
        show(screen, "CRDNUM1", FIRST_CARD);
        show(screen, "ACCTNO1", ACCOUNT_OF_THE_FIRST_CARD);
        show(screen, "CRDSTS1", "Y");
        show(screen, "CRDNUM7", "1142167692878931");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "04", "COCRDSLC", "CCDL");
        screen.fillIn("ACCTSID", ACCOUNT_OF_THE_FIRST_CARD);
        screen.fillIn("CARDSID", FIRST_CARD);
        screen.pressEnter();
        screen.assertScreenId("COCRDSLC");
        show(screen, "CRDNAME", "Aniya Von");
        show(screen, "CRDSTCD", "Y");
        show(screen, "EXPMON", "03");
        show(screen, "EXPYEAR", "2023");
        show(screen, "INFOMSG", "Displaying requested details");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "05", "COCRDUPC", "CCUP");
        screen.fillIn("ACCTSID", ACCOUNT_OF_THE_FIRST_CARD);
        screen.fillIn("CARDSID", FIRST_CARD);
        screen.pressEnter();
        screen.assertScreenId("COCRDUPC");
        show(screen, "CRDNAME", "ANIYA VON");
        show(screen, "CRDSTCD", "Y");
        show(screen, "EXPMON", "03");
        show(screen, "EXPYEAR", "2023");
        show(screen, "INFOMSG", "Details of selected card shown above");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "06", "COTRN00C", "CT00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "TRNID01", FIRST_TRANSACTION);
        show(screen, "TDATE01", "06/10/22");
        show(screen, "TDESC01", "Purchase at Abshire-Lowe");
        show(screen, "TAMT001", "+00000504.77");
        show(screen, "TRNID10", "0000000021711604");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "07", "COTRN01C", "CT01");
        screen.fillIn("TRNIDIN", FIRST_TRANSACTION);
        screen.pressEnter();
        screen.assertScreenId("COTRN01C");
        show(screen, "TRNID", FIRST_TRANSACTION);
        show(screen, "CARDNUM", "4859452612877065");
        show(screen, "TTYPCD", "01");
        show(screen, "TCATCD", "0001");
        show(screen, "TRNSRC", "POS TERM");
        show(screen, "TDESC", "Purchase at Abshire-Lowe");
        show(screen, "TRNAMT", "+00000504.77");
        show(screen, "MNAME", "Abshire-Lowe");
        message(screen, "");
        backToTheMainMenu(screen);

        open(screen, "08", "COTRN02C", "CT02");
        screen.fillIn("ACTIDIN", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COTRN02C");
        show(screen, "ACTIDIN", ACCOUNT);
        show(screen, "CARDNIN", "9680294154603697");
        message(screen, "Type CD can NOT be empty...");
        backToTheMainMenu(screen);

        open(screen, "09", "CORPT00C", "CR00");
        screen.fillIn("MONTHLY", "X");
        screen.pressEnter();
        screen.assertScreenId("CORPT00C");
        show(screen, "MONTHLY", "X");
        message(screen, "Please confirm to print the Monthly report...");
        backToTheMainMenu(screen);

        open(screen, "10", "COBIL00C", "CB00");
        screen.fillIn("ACTIDIN", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        show(screen, "CURBAL", "+0000000194.00");
        message(screen, "Confirm to make a bill payment...");
        backToTheMainMenu(screen);

        screen.fillIn("OPTION", "12");
        screen.pressEnter();
        assertArrival(screen, "COMEN01C", "CM00");
        message(screen, "Please enter a valid option number...");
    }

    /**
     * ADMIN001 is led to the menu for administrators, whose option 01 is the list of users
     * where the main menu has Account View. The list shows the first user, ADMIN001, and
     * starts from USER0001 when that id is searched; the add form refuses the id of the first
     * user, which exists; the update form and the delete form fetch that user. Nothing is
     * written, and F3 or F12 returns to the menu each time. The options of this menu end at
     * 06: option 07, the transaction view on the main menu, is refused.
     */
    @TestTemplate
    void anAdministratorAsksEveryUserScreenForItsFirstRecord(ScreenTestContext screen) {
        signOn(screen, ADMIN, "COADM01C", "CA00");
        show(screen, "OPTN001", "01. User List (Security)");

        open(screen, "01", "COUSR00C", "CU00");
        show(screen, "PAGENUM", "00000001");
        show(screen, "USRID01", "ADMIN001");
        show(screen, "FNAME01", "MARGARET");
        show(screen, "LNAME01", "GOLD");
        show(screen, "UTYPE01", "A");
        show(screen, "USRID10", "USER0005");
        screen.fillIn("USRIDIN", "USER0001");
        screen.pressEnter();
        screen.assertScreenId("COUSR00C");
        show(screen, "USRID01", "USER0001");
        show(screen, "FNAME01", "LAWRENCE");
        show(screen, "LNAME01", "THOMAS");
        show(screen, "UTYPE01", "U");
        show(screen, "USRID05", "USER0005");
        show(screen, "USRID06", "");
        backToTheAdminMenu(screen);

        open(screen, "02", "COUSR01C", "CU01");
        screen.fillIn("FNAME", "MARGARET");
        screen.fillIn("LNAME", "GOLD");
        screen.fillIn("USERID", "ADMIN001");
        screen.fillIn("PASSWD", "PASSWORD");
        screen.fillIn("USRTYPE", "A");
        screen.pressEnter();
        screen.assertScreenId("COUSR01C");
        show(screen, "USERID", "ADMIN001");
        message(screen, "User ID already exist...");
        backToTheAdminMenu(screen);

        open(screen, "03", "COUSR02C", "CU02");
        screen.fillIn("USRIDIN", "ADMIN001");
        screen.pressEnter();
        screen.assertScreenId("COUSR02C");
        show(screen, "FNAME", "MARGARET");
        show(screen, "LNAME", "GOLD");
        show(screen, "USRTYPE", "A");
        message(screen, "Press PF5 key to save your updates ...");
        press(screen, "F12", "COADM01C", "CA00");
        message(screen, "");

        open(screen, "04", "COUSR03C", "CU03");
        screen.fillIn("USRIDIN", "ADMIN001");
        screen.pressEnter();
        screen.assertScreenId("COUSR03C");
        show(screen, "FNAME", "MARGARET");
        show(screen, "LNAME", "GOLD");
        show(screen, "USRTYPE", "A");
        message(screen, "Press PF5 key to delete this user ...");
        backToTheAdminMenu(screen);

        screen.fillIn("OPTION", "07");
        screen.pressEnter();
        assertArrival(screen, "COADM01C", "CA00");
        message(screen, "Please enter a valid option number...");
    }
}
