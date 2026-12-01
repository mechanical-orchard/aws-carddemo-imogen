package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A change made on Account Update (COACTUPC) saved, and seen on Account View (COACTVWC): the
 * field changed shows its new value and every other field what it showed before. The accounts
 * are the four of the sample data whose customers fail no edit but that of the zip code for
 * their state, and the field changed is that zip code; see AccountUpdateJourneyTest for the
 * steps up to the validated change, which the original shows alike.
 *
 * <p>The save itself, the two rewrites of 9600-WRITE-PROCESSING, is walked in the browser and
 * held to the program's source.
 */
class AccountUpdateSaveJourneyTest extends WebJourney {

    /** Opens Account Update from the main menu, fetches an account, changes its zip code, validates and saves. */
    private static void saveANewZip(Browser browser, String account, String zip) {
        browser.press("ENTER", "OPTION", "02");
        assertEquals("COACTUPC", browser.program());
        browser.press("ENTER", "ACCTSID", account);
        assertEquals("Update account details presented above.", browser.shown("INFOMSG"));
        browser.press("ENTER", "ACSZIPC", zip);
        assertEquals("Changes validated.Press F5 to save", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));
        browser.press("F5");
        assertEquals("COACTUPC", browser.program());
        assertEquals("Changes committed to database", browser.shown("INFOMSG"));
        assertEquals("", browser.shown("ERRMSG"));
        browser.press("F3");
        assertEquals("COMEN01C", browser.program());
    }

    /** Opens Account View from the main menu and looks an account up. */
    private static void view(Browser browser, String account) {
        browser.press("ENTER", "OPTION", "01");
        assertEquals("COACTVWC", browser.program());
        browser.press("ENTER", "ACCTSID", account);
        assertEquals("COACTVWC", browser.program());
        assertEquals(account, browser.shown("ACCTSID"));
        assertEquals("", browser.shown("ERRMSG"));
    }

    /**
     * Account 00000000010: the zip code 44803 of its customer is changed to 61234 and saved.
     * Account View then shows 61234 and, in each of its other twenty-seven fields, the value of
     * the sample data. On file the customer record has the new zip code and nothing else
     * changed in its fields, the account record has its fields as before, and no other record
     * of any file was written.
     */
    @Test
    void aChangedZipIsSavedAndEveryOtherFieldIsUnchanged() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");

        saveANewZip(browser, "00000000010", "61234");
        view(browser, "00000000010");

        assertEquals("Y", browser.shown("ACSTTUS"));
        assertEquals("2015-09-13", browser.shown("ADTOPEN"));
        assertEquals("+      5,401.00", browser.shown("ACRDLIM"));
        assertEquals("2023-01-27", browser.shown("AEXPDT"));
        assertEquals("+      4,442.00", browser.shown("ACSHLIM"));
        assertEquals("2023-01-27", browser.shown("AREISDT"));
        assertEquals("+        159.00", browser.shown("ACURBAL"));
        assertEquals("+           .00", browser.shown("ACRCYCR"));
        assertEquals("", browser.shown("AADDGRP"));
        assertEquals("+           .00", browser.shown("ACRCYDB"));
        assertEquals("000000010", browser.shown("ACSTNUM"));
        assertEquals("754-75-5746", browser.shown("ACSTSSN"));
        assertEquals("1980-06-11", browser.shown("ACSTDOB"));
        assertEquals("476", browser.shown("ACSTFCO"));
        assertEquals("Maybell", browser.shown("ACSFNAM"));
        assertEquals("Creola", browser.shown("ACSMNAM"));
        assertEquals("Mann", browser.shown("ACSLNAM"));
        assertEquals("77933 Adah Dale", browser.shown("ACSADL1"));
        assertEquals("CT", browser.shown("ACSSTTE"));
        assertEquals("Suite 343", browser.shown("ACSADL2"));
        assertEquals("61234", browser.shown("ACSZIPC"));
        assertEquals("Andersonfurt", browser.shown("ACSCITY"));
        assertEquals("USA", browser.shown("ACSCTRY"));
        assertEquals("(614)594-2619", browser.shown("ACSPHN1"));
        assertEquals("00000000000212824755", browser.shown("ACSGOVT"));
        assertEquals("(667)057-0235", browser.shown("ACSPHN2"));
        assertEquals("0093803568", browser.shown("ACSEFTC"));
        assertEquals("Y", browser.shown("ACSPFLG"));

        assertEquals("000000010" + pad("Maybell", 25) + pad("Creola", 25) + pad("Mann", 25) + pad("77933 Adah Dale", 50)
                + pad("Suite 343", 50) + pad("Andersonfurt", 50) + "CT" + "USA" + "61234     " + "(614)594-2619  "
                + "(667)057-0235  " + "754755746" + "00000000000212824755" + "1980-06-11" + "0093803568" + "Y" + "476",
                record("CUSTDAT", "000000010").substring(0, 332), "customer record, bytes 0 to 331");
        assertEquals("00000000010" + "Y" + "00000001590{" + "00000054010{" + "00000044420{" + "2015-09-13"
                + "2023-01-27" + "2023-01-27" + "00000000000{" + "00000000000{",
                record("ACCTDAT", "00000000010").substring(0, 102), "account record, bytes 0 to 101");
        assertOnlyWritten(before, "ACCTDAT:00000000010", "CUSTDAT:000000010");
    }

    /**
     * The three other accounts, each with nothing changed but the zip code: every untouched
     * field passes its edit, the save is committed, and Account View shows the new zip code
     * beside the name and the state the customer had.
     */
    @Test
    void threeMoreAccountsAreSavedWithNothingButTheZipChanged() {
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");

        saveANewZip(browser, "00000000016", "50123");
        view(browser, "00000000016");
        assertEquals("Carroll", browser.shown("ACSFNAM"));
        assertEquals("Bergstrom", browser.shown("ACSLNAM"));
        assertEquals("VT", browser.shown("ACSSTTE"));
        assertEquals("50123", browser.shown("ACSZIPC"));
        assertEquals("326", browser.shown("ACSTFCO"));
        assertEquals("+        733.00", browser.shown("ACURBAL"));
        browser.press("F3");

        saveANewZip(browser, "00000000024", "66044");
        view(browser, "00000000024");
        assertEquals("Stefanie", browser.shown("ACSFNAM"));
        assertEquals("Dickinson", browser.shown("ACSLNAM"));
        assertEquals("KS", browser.shown("ACSSTTE"));
        assertEquals("66044", browser.shown("ACSZIPC"));
        assertEquals("711", browser.shown("ACSTFCO"));
        assertEquals("+        400.00", browser.shown("ACURBAL"));
        browser.press("F3");

        saveANewZip(browser, "00000000043", "73101");
        view(browser, "00000000043");
        assertEquals("Britney", browser.shown("ACSFNAM"));
        assertEquals("Waters", browser.shown("ACSLNAM"));
        assertEquals("OK", browser.shown("ACSSTTE"));
        assertEquals("73101", browser.shown("ACSZIPC"));
        assertEquals("558", browser.shown("ACSTFCO"));
        assertEquals("+        610.00", browser.shown("ACURBAL"));

        assertOnlyWritten(before, "ACCTDAT:00000000016", "CUSTDAT:000000016", "ACCTDAT:00000000024",
                "CUSTDAT:000000024", "ACCTDAT:00000000043", "CUSTDAT:000000043");
    }

    private static String pad(String text, int length) {
        return text + " ".repeat(length - text.length());
    }
}
