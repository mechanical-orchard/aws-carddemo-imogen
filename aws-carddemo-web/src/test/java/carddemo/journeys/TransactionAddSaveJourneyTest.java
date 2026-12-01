package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Two transactions added on Transaction Add (COTRN02C), one with a negative and one with a
 * positive amount, found on the Transaction List (COTRN00C) and opened on the Transaction View
 * (COTRN01C): the record one screen writes is read back by the two others with the amount and
 * the sign that were typed. The highest id of the sample data is 0000000996722787, so the
 * additions get 0000000996722788 and 0000000996722789.
 *
 * <p>TransactionAddJourneyTest walks the same on the original too. Here the amounts are
 * asserted as the records store them: a signed amount carries its sign in its last character
 * in the form of a mainframe, and this test holds the Java to that form.
 */
class TransactionAddSaveJourneyTest extends WebJourney {

    private static final String REFUND = "0000000996722788";
    private static final String PURCHASE = "0000000996722789";

    /** Types a complete transaction for an account, has it checked with Enter and confirms it with Y. */
    private static void add(Browser browser, String account, String card, String type, String description,
            String amount, String newId) {
        browser.press("ENTER", "ACTIDIN", account, "TTYPCD", type, "TCATCD", "0001", "TRNSRC", "POS TERM", "TDESC",
                description, "TRNAMT", amount, "TORIGDT", "2024-01-15", "TPROCDT", "2024-01-16", "MID", "123456789",
                "MNAME", "Journey Merchant", "MCITY", "Seattle", "MZIP", "98101");
        assertEquals("COTRN02C", browser.program());
        assertEquals(card, browser.shown("CARDNIN"));
        assertEquals(amount, browser.shown("TRNAMT"));
        assertEquals("Confirm to add this transaction...", browser.shown("ERRMSG"));
        browser.press("ENTER", "CONFIRM", "Y");
        assertEquals("Transaction added successfully.  Your Tran ID is " + newId + ".", browser.shown("ERRMSG"));
        assertEquals("", browser.shown("TRNAMT"));
    }

    /** Searches the list from the first new id: both additions in rows 1 and 2, nothing behind them. */
    private static void searchBoth(Browser browser) {
        assertEquals("COTRN00C", browser.program());
        assertEquals("0000000000683580", browser.shown("TRNID01"));
        browser.press("ENTER", "TRNIDIN", REFUND);
        assertEquals(REFUND, browser.shown("TRNID01"));
        assertEquals("01/15/24", browser.shown("TDATE01"));
        assertEquals("Journey refund", browser.shown("TDESC01"));
        assertEquals("-00000045.67", browser.shown("TAMT001"));
        assertEquals(PURCHASE, browser.shown("TRNID02"));
        assertEquals("01/15/24", browser.shown("TDATE02"));
        assertEquals("Journey purchase", browser.shown("TDESC02"));
        assertEquals("+00000123.45", browser.shown("TAMT002"));
        assertEquals("", browser.shown("TRNID03"));
        assertEquals("You have reached the bottom of the page...", browser.shown("ERRMSG"));
    }

    private static void assertView(Browser browser, String id, String card, String type, String description,
            String amount) {
        assertEquals("COTRN01C", browser.program());
        assertEquals(id, browser.shown("TRNID"));
        assertEquals(card, browser.shown("CARDNUM"));
        assertEquals(type, browser.shown("TTYPCD"));
        assertEquals("0001", browser.shown("TCATCD"));
        assertEquals("POS TERM", browser.shown("TRNSRC"));
        assertEquals(description, browser.shown("TDESC"));
        assertEquals(amount, browser.shown("TRNAMT"));
        assertEquals("2024-01-15", browser.shown("TORIGDT"));
        assertEquals("2024-01-16", browser.shown("TPROCDT"));
        assertEquals("123456789", browser.shown("MID"));
        assertEquals("Journey Merchant", browser.shown("MNAME"));
        assertEquals("Seattle", browser.shown("MCITY"));
        assertEquals("98101", browser.shown("MZIP"));
        assertEquals("", browser.shown("ERRMSG"));
    }

    /**
     * A refund of -45.67 on account 00000000001 and a purchase of +123.45 on account
     * 00000000002 are added. The list shows them as '-00000045.67' and '+00000123.45', and S on
     * each row opens the view with the same amount and every field as typed. On file the
     * amounts are '0000000456P' and '0000001234E': eleven digits, the last carrying the sign,
     * 'P' for a negative 7 and 'E' for a positive 5. No other record was written.
     */
    @Test
    void aNegativeAndAPositiveAmountAreReadBackAsTheyWereAdded() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");
        browser.press("ENTER", "OPTION", "08");
        assertEquals("COTRN02C", browser.program());
        add(browser, "00000000001", "9680294154603697", "03", "Journey refund", "-00000045.67", REFUND);
        add(browser, "00000000002", "0923877193247330", "01", "Journey purchase", "+00000123.45", PURCHASE);

        browser.press("F3");
        assertEquals("COMEN01C", browser.program());
        browser.press("ENTER", "OPTION", "06");
        searchBoth(browser);
        browser.press("ENTER", "SEL0001", "S");
        assertView(browser, REFUND, "9680294154603697", "03", "Journey refund", "-00000045.67");
        browser.press("F3");
        searchBoth(browser);
        browser.press("ENTER", "SEL0002", "S");
        assertView(browser, PURCHASE, "0923877193247330", "01", "Journey purchase", "+00000123.45");

        assertEquals("0000000456P", record("TRANSACT", REFUND).substring(132, 143), "the amount of the refund as stored");
        assertEquals("0000001234E", record("TRANSACT", PURCHASE).substring(132, 143),
                "the amount of the purchase as stored");
        assertEquals("9680294154603697", record("TRANSACT", REFUND).substring(262, 278));
        assertEquals("0923877193247330", record("TRANSACT", PURCHASE).substring(262, 278));
        assertEquals(302, records().get("TRANSACT").size(), "transactions on file");
        Map<String, Map<String, String>> now = records();
        now.get("TRANSACT").keySet().retainAll(before.get("TRANSACT").keySet());
        assertEquals(before, now, "no other record was written");
    }
}
