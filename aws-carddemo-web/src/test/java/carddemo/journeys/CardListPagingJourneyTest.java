package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The credit card list paged forward and back across the whole card file of the sample data:
 * fifty cards, seven to a page, so seven full pages and an eighth with the last card. A regular
 * user signs on (COSGN00C), takes option 3 of the main menu (COMEN01C) and pages with F8 and F7
 * on the list (COCRDLIC).
 */
@ScreenTest(config = HarnessConfig.class)
class CardListPagingJourneyTest extends Journey {

    /** WS-INFORM-REC-ACTIONS of COCRDLIC, the text of INFOMSG. */
    private static final String INFO_LINE = "TYPE S FOR DETAIL, U TO UPDATE ANY RECORD";

    /** The card number and the account of every card of the sample data, in the order of the card file. */
    private static final String[][] CARDS = {
        {"0500024453765740", "00000000050"}, {"0683586198171516", "00000000027"},
        {"0923877193247330", "00000000002"}, {"0927987108636232", "00000000020"},
        {"0982496213629795", "00000000012"}, {"1014086565224350", "00000000044"},
        {"1142167692878931", "00000000037"}, {"1561409106491600", "00000000035"},
        {"2745303720002090", "00000000039"}, {"2760836797107565", "00000000024"},
        {"2871968252812490", "00000000006"}, {"2940139362300449", "00000000022"},
        {"2988091353094312", "00000000004"}, {"3260763612337560", "00000000010"},
        {"3766281984155154", "00000000041"}, {"3940246016141489", "00000000019"},
        {"3999169246375885", "00000000003"}, {"4011500891777367", "00000000013"},
        {"4385271476627819", "00000000034"}, {"4534784102713951", "00000000036"},
        {"4859452612877065", "00000000007"}, {"5407099850479866", "00000000021"},
        {"5656830544981216", "00000000046"}, {"5671184478505844", "00000000018"},
        {"5787351228879339", "00000000047"}, {"5975117516616077", "00000000042"},
        {"6009619150674526", "00000000005"}, {"6349250331648509", "00000000015"},
        {"6503535181795992", "00000000048"}, {"6509230362553816", "00000000030"},
        {"6723000463207764", "00000000028"}, {"6727055190616014", "00000000016"},
        {"6832676047698087", "00000000033"}, {"7026637615032277", "00000000031"},
        {"7058267261837752", "00000000043"}, {"7094142751055551", "00000000032"},
        {"7251508149188883", "00000000029"}, {"7379335634661142", "00000000045"},
        {"7427684863423209", "00000000011"}, {"7443870988897530", "00000000038"},
        {"8040580410348680", "00000000026"}, {"8112545834239735", "00000000023"},
        {"8262593602473076", "00000000049"}, {"8517866958206008", "00000000014"},
        {"8931369351894783", "00000000008"}, {"9056297931664011", "00000000025"},
        {"9349107475869214", "00000000017"}, {"9501733721429893", "00000000009"},
        {"9680294154603697", "00000000001"}, {"9805583408996588", "00000000040"},
    };

    /**
     * Asserts one page of the list: its number, the seven rows from the given position of the
     * file on (the first card being 1), every card active, empty rows behind the last card, the
     * information line and the message.
     */
    private static void assertPage(ScreenTestContext screen, String number, int firstCard, String info, String message) {
        screen.assertScreenId("COCRDLIC");
        show(screen, "PAGENO", number);
        show(screen, "ACCTSID", "");
        show(screen, "CARDSID", "");
        for (int row = 1; row <= 7; row++) {
            int at = firstCard + row - 2;
            boolean card = at < CARDS.length;
            show(screen, "CRDNUM" + row, card ? CARDS[at][0] : "");
            show(screen, "ACCTNO" + row, card ? CARDS[at][1] : "");
            show(screen, "CRDSTS" + row, card ? "Y" : "");
            show(screen, "CRDSEL" + row, "");
            if (card) {
                screen.assertEditable("CRDSEL" + row);
            } else {
                screen.assertNotEditable("CRDSEL" + row);
            }
        }
        show(screen, "INFOMSG", info);
        message(screen, message);
    }

    /**
     * F8 shows each next page up to the eighth, which holds the last card and says 'NO MORE
     * RECORDS TO SHOW'; F8 there stays on it with 'NO MORE PAGES TO DISPLAY'. F7 then shows
     * each page before, down to the first, which arrives with 'NO PREVIOUS PAGES TO DISPLAY'
     * (1400-SETUP-MESSAGE looks at the page number after 9100-READ-BACKWARDS has lowered it);
     * F7 there stays on it with the same message. F8 after that leads to the second page
     * again, and F3 back to the main menu.
     */
    @TestTemplate
    void theWholeCardFileForwardAndBack(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "03", "COCRDLIC", "CCLI");
        assertPage(screen, "1", 1, INFO_LINE, "");

        for (int page = 2; page <= 7; page++) {
            screen.pressFunctionKey("F8");
            assertPage(screen, String.valueOf(page), 7 * (page - 1) + 1, INFO_LINE, "");
        }
        screen.pressFunctionKey("F8");
        assertPage(screen, "8", 50, INFO_LINE, "NO MORE RECORDS TO SHOW");
        screen.pressFunctionKey("F8");
        assertPage(screen, "8", 50, "", "NO MORE PAGES TO DISPLAY");

        for (int page = 7; page >= 2; page--) {
            screen.pressFunctionKey("F7");
            assertPage(screen, String.valueOf(page), 7 * (page - 1) + 1, INFO_LINE, "");
        }
        screen.pressFunctionKey("F7");
        assertPage(screen, "1", 1, "", "NO PREVIOUS PAGES TO DISPLAY");
        screen.pressFunctionKey("F7");
        assertPage(screen, "1", 1, "", "NO PREVIOUS PAGES TO DISPLAY");

        screen.pressFunctionKey("F8");
        assertPage(screen, "2", 8, INFO_LINE, "");

        press(screen, "F3", "COMEN01C", "CM00");
        show(screen, "OPTION", "");
        message(screen, "");
    }
}
