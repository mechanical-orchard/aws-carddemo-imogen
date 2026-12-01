package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * A card of the sample data selected on the credit card list (COCRDLIC), seen on the card
 * view (COCRDSLC), changed on the card update (COCRDUPC) and seen again. The card is the third
 * of the second page: 2760836797107565 of account 00000000024, embossed 'Stefanie Dickinson',
 * active, expiring 2025-02-11. CardUpdateSaveJourneyTest asserts the record the save writes.
 *
 * <p>The list does not come back on the page it was left from: on every arrival from another
 * program it starts anew at its first page (COCRDLIC 0000-MAIN, the arm for a caller other
 * than itself), so the user pages forward again to find the card.
 */
@ScreenTest(config = HarnessConfig.class)
class CardSelectionJourneyTest extends Journey {

    private static final String ACCOUNT = "00000000024";
    private static final String CARD = "2760836797107565";

    /** The list on the page that holds the card, with the status its row shows. */
    private static void assertSecondPage(ScreenTestContext screen, String statusOfTheCard) {
        screen.assertScreenId("COCRDLIC");
        show(screen, "PAGENO", "2");
        show(screen, "CRDNUM1", "1561409106491600");
        show(screen, "ACCTNO3", ACCOUNT);
        show(screen, "CRDNUM3", CARD);
        show(screen, "CRDSTS3", statusOfTheCard);
        show(screen, "CRDNUM7", "3260763612337560");
        message(screen, "");
    }

    /** The list as an arrival from another program shows it: the first page, nothing selected, no message. */
    private static void assertFirstPage(ScreenTestContext screen) {
        assertArrival(screen, "COCRDLIC", "CCLI");
        show(screen, "PAGENO", "1");
        show(screen, "ACCTSID", "");
        show(screen, "CARDSID", "");
        show(screen, "CRDNUM1", "0500024453765740");
        show(screen, "CRDNUM7", "1142167692878931");
        show(screen, "CRDSEL3", "");
        show(screen, "INFOMSG", "TYPE S FOR DETAIL, U TO UPDATE ANY RECORD");
        message(screen, "");
    }

    /** The card view with the card as the list handed it over. */
    private static void assertCardView(ScreenTestContext screen, String name, String status) {
        assertArrival(screen, "COCRDSLC", "CCDL");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "CARDSID", CARD);
        show(screen, "CRDNAME", name);
        show(screen, "CRDSTCD", status);
        show(screen, "EXPMON", "02");
        show(screen, "EXPYEAR", "2025");
        show(screen, "INFOMSG", "Displaying requested details");
        message(screen, "");
    }

    /**
     * S on the row opens the card view with that card; F3 there returns to the list. U on the
     * row opens the card update with the same card, its name in upper case; a new name and
     * status N are validated with Enter and saved with F5; F3 returns to the list, whose row
     * shows the new status, and S on the row shows the new name on the card view.
     */
    @TestTemplate
    void aCardIsViewedUpdatedAndViewedAgain(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "03", "COCRDLIC", "CCLI");
        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "Y");

        screen.fillIn("CRDSEL3", "S");
        screen.pressEnter();
        assertCardView(screen, "Stefanie Dickinson", "Y");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);

        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "Y");
        screen.fillIn("CRDSEL3", "U");
        screen.pressEnter();
        assertArrival(screen, "COCRDUPC", "CCUP");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "CARDSID", CARD);
        show(screen, "CRDNAME", "STEFANIE DICKINSON");
        show(screen, "CRDSTCD", "Y");
        show(screen, "EXPMON", "02");
        show(screen, "EXPYEAR", "2025");
        show(screen, "INFOMSG", "Details of selected card shown above");
        message(screen, "");

        screen.fillIn("CRDNAME", "STEFANIE D HOLMES");
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.assertScreenId("COCRDUPC");
        show(screen, "CRDNAME", "STEFANIE D HOLMES");
        show(screen, "CRDSTCD", "N");
        show(screen, "INFOMSG", "Changes validated.Press F5 to save");
        message(screen, "");

        screen.pressFunctionKey("F5");
        screen.assertScreenId("COCRDUPC");
        show(screen, "CRDNAME", "STEFANIE D HOLMES");
        show(screen, "CRDSTCD", "N");
        show(screen, "INFOMSG", "Changes committed to database");
        message(screen, "");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);

        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "N");
        screen.fillIn("CRDSEL3", "S");
        screen.pressEnter();
        assertCardView(screen, "STEFANIE D HOLMES", "N");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);
    }

    /**
     * A change that is validated and then given up changes nothing: U on the row opens the
     * card update, a new name and status N are validated with Enter, and F12 shows the card as
     * fetched again. F3 returns to the list, whose row shows the status the card had, and S on
     * the row shows the card unchanged on the card view.
     */
    @TestTemplate
    void aCardIsViewedAndAChangeToItIsValidatedAndGivenUp(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "03", "COCRDLIC", "CCLI");
        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "Y");

        screen.fillIn("CRDSEL3", "S");
        screen.pressEnter();
        assertCardView(screen, "Stefanie Dickinson", "Y");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);

        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "Y");
        screen.fillIn("CRDSEL3", "U");
        screen.pressEnter();
        assertCardUpdate(screen, "STEFANIE DICKINSON", "Y", "Details of selected card shown above");

        screen.fillIn("CRDNAME", "STEFANIE D HOLMES");
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        assertCardUpdate(screen, "STEFANIE D HOLMES", "N", "Changes validated.Press F5 to save");

        screen.pressFunctionKey("F12");
        assertCardUpdate(screen, "STEFANIE DICKINSON", "Y", "Details of selected card shown above");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);

        screen.pressFunctionKey("F8");
        assertSecondPage(screen, "Y");
        screen.fillIn("CRDSEL3", "S");
        screen.pressEnter();
        assertCardView(screen, "Stefanie Dickinson", "Y");

        screen.pressFunctionKey("F3");
        assertFirstPage(screen);
    }

    /** The card update with the card of the journey, what its name and status show, and the information line. */
    private static void assertCardUpdate(ScreenTestContext screen, String name, String status, String info) {
        assertArrival(screen, "COCRDUPC", "CCUP");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "CARDSID", CARD);
        show(screen, "CRDNAME", name);
        show(screen, "CRDSTCD", status);
        show(screen, "EXPMON", "02");
        show(screen, "EXPYEAR", "2025");
        show(screen, "INFOMSG", info);
        message(screen, "");
    }
}
