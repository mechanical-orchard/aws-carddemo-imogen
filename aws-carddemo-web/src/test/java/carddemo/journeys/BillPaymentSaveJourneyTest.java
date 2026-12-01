package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The balance of an account paid on Bill Payment (COBIL00C), and the payment seen on the
 * other screens: as a transaction on the Transaction List (COTRN00C) and the Transaction View
 * (COTRN01C), and as a balance of zero on the Account View (COACTVWC); a second payment is then
 * refused. Account 00000000001 of the sample data owes 194.00; its card is 9680294154603697,
 * and the payment gets the id 0000000996722788.
 *
 * <p>BillPaymentJourneyTest walks the same on the original too. Here the two amounts the
 * payment writes are asserted as the records store them: their last character carries the sign
 * in the form of a mainframe, and this test holds the Java to that form.
 */
class BillPaymentSaveJourneyTest extends WebJourney {

    private static final String ACCOUNT = "00000000001";
    private static final String PAYMENT = "0000000996722788";

    /**
     * Enter with the account number shows the balance and asks for the confirmation; Y pays.
     * The list, searched from the new id, shows the payment, and the view shows it as
     * PROCESS-ENTER-KEY builds it: type 02, category 0002, 'BILL PAYMENT - ONLINE', the card of
     * the account, merchant 999999999 'BILL PAYMENT', and the day of the payment in both dates.
     * The account view shows a balance of zero and everything else as before, and Bill Payment
     * answers 'You have nothing to pay...'. On file the payment's amount is '0000001940{' and
     * the balance '00000000000{'; no other record was written.
     */
    @Test
    void aBalanceIsPaidSeenEverywhereAndCannotBePaidTwice() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");
        browser.press("ENTER", "OPTION", "10");
        assertEquals("COBIL00C", browser.program());

        browser.press("ENTER", "ACTIDIN", ACCOUNT);
        assertEquals("+0000000194.00", browser.shown("CURBAL"));
        assertEquals("Confirm to make a bill payment...", browser.shown("ERRMSG"));
        browser.press("ENTER", "CONFIRM", "Y");
        assertEquals("COBIL00C", browser.program());
        assertEquals("Payment successful.  Your Transaction ID is " + PAYMENT + ".", browser.shown("ERRMSG"));

        browser.press("F3");
        assertEquals("COMEN01C", browser.program());
        browser.press("ENTER", "OPTION", "06");
        browser.press("ENTER", "TRNIDIN", PAYMENT);
        assertEquals("COTRN00C", browser.program());
        assertEquals(PAYMENT, browser.shown("TRNID01"));
        assertEquals("01/15/24", browser.shown("TDATE01"));
        assertEquals("BILL PAYMENT - ONLINE", browser.shown("TDESC01"));
        assertEquals("+00000194.00", browser.shown("TAMT001"));
        assertEquals("", browser.shown("TRNID02"));
        assertEquals("You have reached the bottom of the page...", browser.shown("ERRMSG"));

        browser.press("ENTER", "SEL0001", "S");
        assertEquals("COTRN01C", browser.program());
        assertEquals(PAYMENT, browser.shown("TRNID"));
        assertEquals("9680294154603697", browser.shown("CARDNUM"));
        assertEquals("02", browser.shown("TTYPCD"));
        assertEquals("0002", browser.shown("TCATCD"));
        assertEquals("POS TERM", browser.shown("TRNSRC"));
        assertEquals("BILL PAYMENT - ONLINE", browser.shown("TDESC"));
        assertEquals("+00000194.00", browser.shown("TRNAMT"));
        assertEquals("2024-01-15", browser.shown("TORIGDT"));
        assertEquals("2024-01-15", browser.shown("TPROCDT"));
        assertEquals("999999999", browser.shown("MID"));
        assertEquals("BILL PAYMENT", browser.shown("MNAME"));
        assertEquals("N/A", browser.shown("MCITY"));
        assertEquals("N/A", browser.shown("MZIP"));
        assertEquals("", browser.shown("ERRMSG"));

        browser.press("F3");
        assertEquals("COTRN00C", browser.program());
        browser.press("F3");
        assertEquals("COMEN01C", browser.program());
        browser.press("ENTER", "OPTION", "01");
        browser.press("ENTER", "ACCTSID", ACCOUNT);
        assertEquals("COACTVWC", browser.program());
        assertEquals("+           .00", browser.shown("ACURBAL"));
        assertEquals("+      2,020.00", browser.shown("ACRDLIM"));
        assertEquals("+      1,020.00", browser.shown("ACSHLIM"));
        assertEquals("000000001", browser.shown("ACSTNUM"));
        assertEquals("Kessler", browser.shown("ACSLNAM"));
        assertEquals("", browser.shown("ERRMSG"));

        browser.press("F3");
        browser.press("ENTER", "OPTION", "10");
        browser.press("ENTER", "ACTIDIN", ACCOUNT);
        assertEquals("COBIL00C", browser.program());
        assertEquals("+0000000000.00", browser.shown("CURBAL"));
        assertEquals("You have nothing to pay...", browser.shown("ERRMSG"));

        assertEquals("0000001940{", record("TRANSACT", PAYMENT).substring(132, 143), "the amount of the payment as stored");
        assertEquals(ACCOUNT + "Y" + "00000000000{" + "00000020200{" + "00000010200{",
                record("ACCTDAT", ACCOUNT).substring(0, 48), "the account record, bytes 0 to 47");
        assertEquals(301, records().get("TRANSACT").size(), "transactions on file");
        Map<String, Map<String, String>> now = records();
        now.get("TRANSACT").keySet().retainAll(before.get("TRANSACT").keySet());
        before.get("ACCTDAT").put(hexKey(ACCOUNT), now.get("ACCTDAT").get(hexKey(ACCOUNT)));
        assertEquals(before, now, "no other record was written");
    }

    private static String hexKey(String key) {
        return HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1));
    }
}
