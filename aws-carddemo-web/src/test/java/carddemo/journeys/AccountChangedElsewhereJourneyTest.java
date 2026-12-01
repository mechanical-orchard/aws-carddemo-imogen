package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * An account fetched on Account Update (COACTUPC), changed by another user before the save,
 * and the save refused: 'Record changed by some one else. Please review'. Before it rewrites,
 * 9700-CHECK-CHANGE-IN-REC compares the account record and the customer record read for
 * update with what was fetched, the fields of the account first and those of the customer
 * second; the journey makes the other user's change once in each of the two groups. Both users
 * reach the screen from the main menu (COMEN01C).
 *
 * <p>Walked in the browser only, and held to the program's source.
 */
class AccountChangedElsewhereJourneyTest extends WebJourney {

    private static final String ACCOUNT = "00000000010";
    private static final String CHANGED_BY_SOMEONE_ELSE = "Record changed by some one else. Please review";

    /** Opens Account Update from the main menu and fetches the account. */
    private static void fetch(Browser browser) {
        if (!"COMEN01C".equals(browser.program())) {
            browser.press("F3");
        }
        assertEquals("COMEN01C", browser.program());
        browser.press("ENTER", "OPTION", "02");
        browser.press("ENTER", "ACCTSID", ACCOUNT);
        assertEquals("COACTUPC", browser.program());
        assertEquals("Maybell", browser.shown("ACSFNAM"));
        assertEquals("Update account details presented above.", browser.shown("INFOMSG"));
    }

    private static void validate(Browser browser, String field, String value) {
        browser.press("ENTER", field, value);
        assertEquals("", browser.shown("ERRMSG"));
        assertEquals("Changes validated.Press F5 to save", browser.shown("INFOMSG"));
    }

    private static String customer() {
        return record("CUSTDAT", "000000010");
    }

    private static String account() {
        return record("ACCTDAT", ACCOUNT);
    }

    /**
     * USER0001 fetches the account and has a new zip code validated. USER0002 fetches the same
     * account, changes the zip code to another and saves. The save of USER0001 is then refused
     * and writes nothing: the customer keeps the zip code of USER0002.
     *
     * <p>USER0001 fetches again and has a new FICO score validated. USER0002 changes the credit
     * limit, a field of the account record, and saves. The save of USER0001 is refused again:
     * the account has the new limit and the customer the FICO score it had. Fetched once more,
     * the change of USER0001 is saved.
     */
    @Test
    void aSaveIsRefusedAfterAChangeOfTheCustomerAndAfterAChangeOfTheAccount() {
        Browser first = signedOn(USER, "COMEN01C");
        Browser second = signedOn("USER0002", "COMEN01C");

        fetch(first);
        validate(first, "ACSZIPC", "61234");
        fetch(second);
        validate(second, "ACSZIPC", "62345");
        second.press("F5");
        assertEquals("Changes committed to database", second.shown("INFOMSG"));
        assertEquals("CTUSA62345     ", customer().substring(234, 249));

        first.press("F5");
        assertEquals("COACTUPC", first.program());
        assertEquals(CHANGED_BY_SOMEONE_ELSE, first.shown("ERRMSG"));
        assertEquals("CTUSA62345     ", customer().substring(234, 249), "the customer after the refused save");

        fetch(first);
        assertEquals("62345", first.shown("ACSZIPC"));
        validate(first, "ACSTFCO", "480");
        fetch(second);
        validate(second, "ACRDLIM", "6000");
        second.press("F5");
        assertEquals("Changes committed to database", second.shown("INFOMSG"));
        assertEquals("00000060000{", account().substring(24, 36), "the credit limit USER0002 saved");

        String customerBefore = customer();
        String accountBefore = account();
        first.press("F5");
        assertEquals(CHANGED_BY_SOMEONE_ELSE, first.shown("ERRMSG"));
        assertEquals(customerBefore, customer(), "the customer after the refused save");
        assertEquals(accountBefore, account(), "the account after the refused save");
        assertEquals("476", customerBefore.substring(329, 332));

        fetch(first);
        assertEquals("+      6,000.00", first.shown("ACRDLIM"));
        validate(first, "ACSTFCO", "480");
        first.press("F5");
        assertEquals("Changes committed to database", first.shown("INFOMSG"));
        assertEquals("480", customer().substring(329, 332));
        assertEquals("00000060000{", account().substring(24, 36));
    }
}
