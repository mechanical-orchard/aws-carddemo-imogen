package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Two tabs of one browser, each editing a record of its own. A terminal holds one conversation;
 * a signed-on browser can hold several pages of the same form, and what each page edits
 * travels with that page: a save from one tab writes the record that tab fetched, with the
 * values typed there, whatever the other tab has done in between. Walked on Account Update
 * (COACTUPC) with two accounts and on Card Update (COCRDUPC) with two cards, both opened from
 * the main menu (COMEN01C).
 */
class TwoTabsJourneyTest extends WebJourney {

    /** A second tab of the browser, showing the main menu of the user signed on in the first. */
    private static Browser secondTab(Browser first) {
        Browser second = first.newTab().open("/menu");
        assertEquals("COMEN01C", second.program());
        return second;
    }

    /**
     * Accounts 00000000010 and 00000000016 are fetched in two tabs and each given a new zip
     * code; both changes are validated before either is saved, and the saves are made in the
     * order opposite to the fetches. Each customer has the zip code typed in its own tab, and
     * no other record was written.
     */
    @Test
    void twoAccountsEditedInTwoTabsEachKeepTheirOwnChange() {
        Map<String, Map<String, String>> before = records();
        Browser first = signedOn(USER, "COMEN01C");
        Browser second = secondTab(first);

        first.press("ENTER", "OPTION", "02");
        first.press("ENTER", "ACCTSID", "00000000010");
        assertEquals("Maybell", first.shown("ACSFNAM"));
        second.press("ENTER", "OPTION", "02");
        second.press("ENTER", "ACCTSID", "00000000016");
        assertEquals("Carroll", second.shown("ACSFNAM"));

        first.press("ENTER", "ACSZIPC", "61234");
        assertEquals("Changes validated.Press F5 to save", first.shown("INFOMSG"));
        second.press("ENTER", "ACSZIPC", "50123");
        assertEquals("Changes validated.Press F5 to save", second.shown("INFOMSG"));

        second.press("F5");
        assertEquals("Changes committed to database", second.shown("INFOMSG"));
        assertEquals("00000000016", second.shown("ACCTSID"));
        first.press("F5");
        assertEquals("Changes committed to database", first.shown("INFOMSG"));
        assertEquals("00000000010", first.shown("ACCTSID"));

        assertEquals("CTUSA61234     ", record("CUSTDAT", "000000010").substring(234, 249), "state, country and zip of customer 10");
        assertEquals("VTUSA50123     ", record("CUSTDAT", "000000016").substring(234, 249), "state, country and zip of customer 16");
        assertEquals("Maybell", record("CUSTDAT", "000000010").substring(9, 34).strip());
        assertEquals("Carroll", record("CUSTDAT", "000000016").substring(9, 34).strip());
        assertOnlyWritten(before, "ACCTDAT:00000000010", "CUSTDAT:000000010", "ACCTDAT:00000000016",
                "CUSTDAT:000000016");
    }

    /**
     * Cards 2760836797107565 of account 00000000024 and 0500024453765740 of account 00000000050
     * are fetched in two tabs and each given a new name; both changes are validated before
     * either is saved, and the second tab saves first. Each card has the name typed in its own
     * tab and belongs to the account it had, and no other record was written.
     */
    @Test
    void twoCardsEditedInTwoTabsEachKeepTheirOwnChange() {
        Map<String, Map<String, String>> before = records();
        Browser first = signedOn(USER, "COMEN01C");
        Browser second = secondTab(first);

        first.press("ENTER", "OPTION", "05");
        assertEquals("COCRDUPC", first.program());
        first.press("ENTER", "ACCTSID", "00000000024", "CARDSID", "2760836797107565");
        assertEquals("STEFANIE DICKINSON", first.shown("CRDNAME"));
        assertEquals("Details of selected card shown above", first.shown("INFOMSG"));
        second.press("ENTER", "OPTION", "05");
        second.press("ENTER", "ACCTSID", "00000000050", "CARDSID", "0500024453765740");
        assertEquals("ANIYA VON", second.shown("CRDNAME"));

        first.press("ENTER", "CRDNAME", "STEFANIE FIRST TAB");
        assertEquals("Changes validated.Press F5 to save", first.shown("INFOMSG"));
        second.press("ENTER", "CRDNAME", "ANIYA SECOND TAB");
        assertEquals("Changes validated.Press F5 to save", second.shown("INFOMSG"));

        second.press("F5");
        assertEquals("Changes committed to database", second.shown("INFOMSG"));
        assertEquals("0500024453765740", second.shown("CARDSID"));
        first.press("F5");
        assertEquals("Changes committed to database", first.shown("INFOMSG"));
        assertEquals("2760836797107565", first.shown("CARDSID"));

        String firstCard = record("CARDDAT", "2760836797107565");
        String secondCard = record("CARDDAT", "0500024453765740");
        assertEquals("00000000024", firstCard.substring(16, 27));
        assertEquals("STEFANIE FIRST TAB", firstCard.substring(30, 80).strip());
        assertEquals("2025-02-11Y", firstCard.substring(80, 91));
        assertEquals("00000000050", secondCard.substring(16, 27));
        assertEquals("ANIYA SECOND TAB", secondCard.substring(30, 80).strip());
        assertEquals("2023-03-09Y", secondCard.substring(80, 91));
        assertOnlyWritten(before, "CARDDAT:2760836797107565", "CARDDAT:0500024453765740");
    }
}
