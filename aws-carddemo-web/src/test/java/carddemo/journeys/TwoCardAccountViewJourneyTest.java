package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.ScreenData;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The account view (COACTVWC) asked for an account with two cards: account 00000000001 of the
 * sample data with a second card, 4000000000000001, and its cross-reference. The read through
 * the alternate index of a key that two cross-references share answers DUPKEY, for which
 * 9200-GETCARDXREF-BYACCT has no arm: the account cannot be shown, and the message carries both
 * responses (docs/programs/COACTVWC/README.md). The cards are found through the account on the
 * credit card list (COCRDLIC). AccountWithTwoCardsJourneyTest walks the same on the original
 * too.
 *
 * <p>Here every field of the answer is asserted as the source gives it.
 */
class TwoCardAccountViewJourneyTest extends WebJourney {

    private static final String ACCOUNT = "00000000001";

    private static void secondCard(ScreenData data) {
        CardRecord card = new CardRecord();
        card.setNumber("4000000000000001");
        card.setAccountId(ACCOUNT);
        card.setCvvCode("123");
        card.setEmbossedName("Immanuel M Kessler");
        card.setExpirationDate(new StoredDate("2027-03-31"));
        card.setActiveStatus("Y");
        data.add(ScreenData.File.CARDDAT, card.encode());
        CardCrossReferenceRecord crossReference = new CardCrossReferenceRecord();
        crossReference.setCardNumber("4000000000000001");
        crossReference.setCustomerId("000000001");
        crossReference.setAccountId(ACCOUNT);
        data.add(ScreenData.File.CCXREF, crossReference.encode());
    }

    /**
     * Enter with the account number answers 'File Error: READ     on CXACAIX   returned RESP
     * 000000015 ,RESP2 000000140' with the number kept and no field of the account or the
     * customer filled. An account with one card is shown as ever, F3 leads to the main menu
     * (COMEN01C), and the card list filtered by the account shows its two cards. Nothing is
     * written.
     */
    @Test
    void theAccountCannotBeShownAndItsCardsAreOnTheList() {
        sampleDataWith(TwoCardAccountViewJourneyTest::secondCard);
        Map<String, Map<String, String>> before = records();
        Browser browser = signedOn(USER, "COMEN01C");
        browser.press("ENTER", "OPTION", "01");
        assertEquals("COACTVWC", browser.program());

        browser.press("ENTER", "ACCTSID", ACCOUNT);
        assertEquals("COACTVWC", browser.program());
        assertEquals(ACCOUNT, browser.shown("ACCTSID"));
        assertEquals("File Error: READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140",
                browser.shown("ERRMSG"));
        for (String field : new String[] {"ACSTTUS", "ADTOPEN", "ACRDLIM", "AEXPDT", "ACSHLIM", "AREISDT", "ACURBAL",
            "ACRCYCR", "AADDGRP", "ACRCYDB", "ACSTNUM", "ACSTSSN", "ACSTDOB", "ACSTFCO", "ACSFNAM", "ACSMNAM",
            "ACSLNAM", "ACSADL1", "ACSSTTE", "ACSADL2", "ACSZIPC", "ACSCITY", "ACSCTRY", "ACSPHN1", "ACSGOVT",
            "ACSPHN2", "ACSEFTC", "ACSPFLG"}) {
            assertEquals("", browser.shown(field), field);
        }

        browser.press("ENTER", "ACCTSID", "00000000002");
        assertEquals("Enrico", browser.shown("ACSFNAM"));
        assertEquals("+        158.00", browser.shown("ACURBAL"));
        assertEquals("", browser.shown("ERRMSG"));

        browser.press("F3");
        assertEquals("COMEN01C", browser.program());
        browser.press("ENTER", "OPTION", "03");
        browser.press("ENTER", "ACCTSID", ACCOUNT);
        assertEquals("COCRDLIC", browser.program());
        assertEquals("4000000000000001", browser.shown("CRDNUM1"));
        assertEquals("9680294154603697", browser.shown("CRDNUM2"));
        assertEquals("", browser.shown("CRDNUM3"));
        assertEquals("NO MORE RECORDS TO SHOW", browser.shown("ERRMSG"));
        assertEquals(before, records(), "no record changed");
    }
}
