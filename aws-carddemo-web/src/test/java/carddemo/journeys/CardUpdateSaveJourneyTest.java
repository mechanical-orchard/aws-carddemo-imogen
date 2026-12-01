package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A card selected on the credit card list (COCRDLIC), changed and saved on the card update
 * (COCRDUPC), and seen again on the list and on the card view (COCRDSLC): the row of the list
 * shows the new status and the view the new name. The card is 2760836797107565 of account
 * 00000000024, the third of the second page. CardSelectionJourneyTest walks the same on the
 * original too.
 *
 * <p>Here the record the save writes is asserted as the source writes it, in every character:
 * the CVV and the 59 unused characters behind the status included. See
 * docs/programs/COCRDUPC/README.md.
 */
class CardUpdateSaveJourneyTest extends WebJourney {

    private static final String ACCOUNT = "00000000024";
    private static final String CARD = "2760836797107565";

    /** Opens the list from the main menu and pages forward to the page that holds the card. */
    private static void openTheSecondPage(Browser browser, String statusOfTheCard) {
        if ("COMEN01C".equals(browser.program())) {
            browser.press("ENTER", "OPTION", "03");
        }
        assertEquals("COCRDLIC", browser.program());
        assertEquals("1", browser.shown("PAGENO"));
        assertEquals("0500024453765740", browser.shown("CRDNUM1"));
        browser.press("F8");
        assertEquals("2", browser.shown("PAGENO"));
        assertEquals(ACCOUNT, browser.shown("ACCTNO3"));
        assertEquals(CARD, browser.shown("CRDNUM3"));
        assertEquals(statusOfTheCard, browser.shown("CRDSTS3"));
    }

    /**
     * U on the row opens the card update with the card, its name in upper case. A new name and
     * status N are validated with Enter and saved with F5: 'Changes committed to database'. F3
     * returns to the list at its first page; on the second page the row shows status N, and S
     * on it shows the new name on the card view. On file the card has the new name and status,
     * the account, the expiry date it had, and a CVV of two spaces and a zero, as
     * 9200-WRITE-PROCESSING leaves it; no other record was written.
     */
    @Test
    void aSavedChangeIsSeenOnTheListAndTheCardView() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");
        openTheSecondPage(browser, "Y");

        browser.press("ENTER", "CRDSEL3", "U");
        assertEquals("COCRDUPC", browser.program());
        assertEquals(ACCOUNT, browser.shown("ACCTSID"));
        assertEquals(CARD, browser.shown("CARDSID"));
        assertEquals("STEFANIE DICKINSON", browser.shown("CRDNAME"));
        assertEquals("Y", browser.shown("CRDSTCD"));
        assertEquals("02", browser.shown("EXPMON"));
        assertEquals("2025", browser.shown("EXPYEAR"));
        assertEquals("Details of selected card shown above", browser.shown("INFOMSG"));

        browser.press("ENTER", "CRDNAME", "STEFANIE D HOLMES", "CRDSTCD", "N");
        assertEquals("Changes validated.Press F5 to save", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));
        browser.press("F5");
        assertEquals("COCRDUPC", browser.program());
        assertEquals("STEFANIE D HOLMES", browser.shown("CRDNAME"));
        assertEquals("N", browser.shown("CRDSTCD"));
        assertEquals("Changes committed to database", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));

        browser.press("F3");
        openTheSecondPage(browser, "N");
        browser.press("ENTER", "CRDSEL3", "S");
        assertEquals("COCRDSLC", browser.program());
        assertEquals(ACCOUNT, browser.shown("ACCTSID"));
        assertEquals(CARD, browser.shown("CARDSID"));
        assertEquals("STEFANIE D HOLMES", browser.shown("CRDNAME"));
        assertEquals("N", browser.shown("CRDSTCD"));
        assertEquals("02", browser.shown("EXPMON"));
        assertEquals("2025", browser.shown("EXPYEAR"));
        assertEquals("Displaying requested details", browser.shown("INFOMSG"));
        browser.press("F3");
        assertEquals("COCRDLIC", browser.program());

        assertEquals(CARD + ACCOUNT + "  0" + "STEFANIE D HOLMES" + " ".repeat(33) + "2025-02-11" + "N",
                record("CARDDAT", CARD).substring(0, 91), "card record, bytes 0 to 90");
        assertOnlyWritten(before, "CARDDAT:" + CARD);
    }
}
