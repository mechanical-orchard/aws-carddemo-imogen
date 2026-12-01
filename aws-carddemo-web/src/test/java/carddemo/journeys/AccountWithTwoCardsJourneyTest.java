package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import org.junit.jupiter.api.TestTemplate;

/**
 * An account with two cards: account 00000000001 of the sample data, whose card is
 * 9680294154603697, is given a second card, 4000000000000001, with its cross-reference. The
 * account view (COACTVWC) looks the account up through the cross-references by account; the
 * credit card list (COCRDLIC) finds both cards with the account as its filter, and the card
 * view (COCRDSLC) shows each of them.
 */
@ScreenTest(config = HarnessConfig.class)
class AccountWithTwoCardsJourneyTest extends Journey {

    private static final String ACCOUNT = "00000000001";
    private static final String CARD_OF_THE_SAMPLE = "9680294154603697";
    private static final String SECOND_CARD = "4000000000000001";

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        CardRecord card = new CardRecord();
        card.setNumber(SECOND_CARD);
        card.setAccountId(ACCOUNT);
        card.setCvvCode("123");
        card.setEmbossedName("Immanuel M Kessler");
        card.setExpirationDate(new StoredDate("2027-03-31"));
        card.setActiveStatus("Y");
        data.add(ScreenData.File.CARDDAT, card.encode());
        CardCrossReferenceRecord crossReference = new CardCrossReferenceRecord();
        crossReference.setCardNumber(SECOND_CARD);
        crossReference.setCustomerId("000000001");
        crossReference.setAccountId(ACCOUNT);
        data.add(ScreenData.File.CCXREF, crossReference.encode());
    }

    /** The list filtered by the account: its two cards in the order of their numbers, and nothing behind them. */
    private static void assertBothCardsListed(ScreenTestContext screen) {
        screen.assertScreenId("COCRDLIC");
        show(screen, "PAGENO", "1");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "ACCTNO1", ACCOUNT);
        show(screen, "CRDNUM1", SECOND_CARD);
        show(screen, "CRDSTS1", "Y");
        show(screen, "ACCTNO2", ACCOUNT);
        show(screen, "CRDNUM2", CARD_OF_THE_SAMPLE);
        show(screen, "CRDSTS2", "Y");
        show(screen, "ACCTNO3", "");
        show(screen, "CRDNUM3", "");
        message(screen, "NO MORE RECORDS TO SHOW");
    }

    private static void assertCardView(ScreenTestContext screen, String card, String name, String month, String year) {
        assertArrival(screen, "COCRDSLC", "CCDL");
        show(screen, "ACCTSID", ACCOUNT);
        show(screen, "CARDSID", card);
        show(screen, "CRDNAME", name);
        show(screen, "CRDSTCD", "Y");
        show(screen, "EXPMON", month);
        show(screen, "EXPYEAR", year);
        show(screen, "INFOMSG", "Displaying requested details");
        message(screen, "");
    }

    /**
     * On the account view the account cannot be shown: the read through the alternate index
     * of a key that two cross-references share answers DUPKEY, for which 9200-GETCARDXREF-BYACCT
     * has no arm, so the message is 'File Error: READ     on CXACAIX   returned RESP 000000015
     * ,RESP2 000000140' and no detail is shown (docs/programs/COACTVWC/README.md). Each side is
     * asserted with what it shows, and TwoCardAccountViewJourneyTest holds the Java to the
     * source in every field. On the card list both cards are found with the account as the
     * filter, and S on each row shows that card on the card view.
     */
    @TestTemplate
    void bothCardsAreFoundThroughTheAccount(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "01", "COACTVWC", "CAVW");

        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        show(screen, "ACCTSID", ACCOUNT);
        if (screen.getTarget() == Target.LEGACY) {
            show(screen, "ACSTNUM", "000000001");
            show(screen, "ACSLNAM", "Kessler");
            show(screen, "ACURBAL", "+        194.00");
            message(screen, "");
        } else {
            show(screen, "ACSTNUM", "");
            show(screen, "ACSLNAM", "");
            show(screen, "ACURBAL", "");
            message(screen, "File Error: READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140");
        }

        press(screen, "F3", "COMEN01C", "CM00");
        open(screen, "03", "COCRDLIC", "CCLI");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        assertBothCardsListed(screen);

        screen.fillIn("CRDSEL1", "S");
        screen.pressEnter();
        assertCardView(screen, SECOND_CARD, "Immanuel M Kessler", "03", "2027");

        press(screen, "F3", "COCRDLIC", "CCLI");
        show(screen, "ACCTSID", "");
        show(screen, "CRDNUM1", "0500024453765740");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.pressEnter();
        assertBothCardsListed(screen);

        screen.fillIn("CRDSEL2", "S");
        screen.pressEnter();
        assertCardView(screen, CARD_OF_THE_SAMPLE, "Immanuel Kessler", "05", "2025");
    }
}
