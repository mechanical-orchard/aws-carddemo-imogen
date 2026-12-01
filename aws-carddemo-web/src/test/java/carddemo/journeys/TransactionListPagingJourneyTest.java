package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The Transaction List (COTRN00C) paged across the three hundred transactions of the sample
 * data, ten to a page: to the last page, beyond it, back to the first and before it; then a
 * row selected, seen on the Transaction View (COTRN01C), and the return to the list.
 */
@ScreenTest(config = HarnessConfig.class)
class TransactionListPagingJourneyTest extends Journey {

    /** The ids in the first and the last row of each of the thirty pages. */
    private static final String[][] PAGES = {
        {"0000000000683580", "0000000021711604"},
        {"0000000025430891", "0000000054727064"},
        {"0000000058866561", "0000000100915314"},
        {"0000000107748365", "0000000139910093"},
        {"0000000142315472", "0000000183226769"},
        {"0000000184933166", "0000000202217428"},
        {"0000000202886897", "0000000226849749"},
        {"0000000232640164", "0000000253579636"},
        {"0000000253685514", "0000000283702177"},
        {"0000000292939458", "0000000328781772"},
        {"0000000329446511", "0000000373973344"},
        {"0000000375247552", "0000000400022505"},
        {"0000000400762013", "0000000429557611"},
        {"0000000432231260", "0000000474475283"},
        {"0000000475609951", "0000000498615524"},
        {"0000000498857207", "0000000519935575"},
        {"0000000522130011", "0000000549364593"},
        {"0000000550089732", "0000000573732499"},
        {"0000000575834812", "0000000601496057"},
        {"0000000603071214", "0000000627601011"},
        {"0000000628524597", "0000000672061881"},
        {"0000000672573296", "0000000727152111"},
        {"0000000731515153", "0000000751696292"},
        {"0000000755736377", "0000000776200014"},
        {"0000000778829157", "0000000812607213"},
        {"0000000821287727", "0000000841555701"},
        {"0000000845039454", "0000000884070277"},
        {"0000000885437581", "0000000910081354"},
        {"0000000925687557", "0000000957695517"},
        {"0000000957864065", "0000000996722787"},
    };

    /** Asserts a page by its number, the ids of its first and last row, and its message. */
    private static void assertPage(ScreenTestContext screen, int number, String message) {
        screen.assertScreenId("COTRN00C");
        show(screen, "PAGENUM", String.format("%08d", number));
        show(screen, "TRNID01", PAGES[number - 1][0]);
        show(screen, "TRNID10", PAGES[number - 1][1]);
        show(screen, "TRNIDIN", "");
        message(screen, message);
    }

    /**
     * F8 shows each next page. The thirtieth holds the last ten transactions and arrives with
     * 'You have reached the bottom of the page...', because the read that looks for an
     * eleventh row meets the end of the file (PROCESS-PAGE-FORWARD); F8 there answers 'You
     * are already at the bottom of the page...' and stays. F7 shows each page before; the
     * first arrives with 'You have reached the top of the page...', the read behind its first
     * row meeting the start of the file (PROCESS-PAGE-BACKWARD), and F7 there answers 'You
     * are already at the top of the page...'. S on the
     * seventh row of the first page opens the view with that transaction, a return of -56.77,
     * and F3 there returns to the first page of the list; F3 on the list leads to the menu.
     */
    @TestTemplate
    void toTheEndBeyondItBackToTheStartAndBeforeIt(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "06", "COTRN00C", "CT00");
        assertPage(screen, 1, "");

        for (int page = 2; page <= 29; page++) {
            screen.pressFunctionKey("F8");
            assertPage(screen, page, "");
        }
        screen.pressFunctionKey("F8");
        assertPage(screen, 30, "You have reached the bottom of the page...");
        show(screen, "TDESC10", "Purchase at Kilback LLC");
        show(screen, "TAMT010", "+00000603.22");
        screen.pressFunctionKey("F8");
        assertPage(screen, 30, "You are already at the bottom of the page...");

        for (int page = 29; page >= 2; page--) {
            screen.pressFunctionKey("F7");
            assertPage(screen, page, "");
        }
        screen.pressFunctionKey("F7");
        assertPage(screen, 1, "You have reached the top of the page...");
        screen.pressFunctionKey("F7");
        assertPage(screen, 1, "You are already at the top of the page...");

        show(screen, "TRNID07", "0000000016259484");
        show(screen, "TDESC07", "Return item at Sipes Inc");
        show(screen, "TAMT007", "-00000056.77");
        screen.fillIn("SEL0007", "S");
        screen.pressEnter();
        assertArrival(screen, "COTRN01C", "CT01");
        show(screen, "TRNID", "0000000016259484");
        show(screen, "TTYPCD", "03");
        show(screen, "TCATCD", "0001");
        show(screen, "TDESC", "Return item at Sipes Inc");
        show(screen, "TRNAMT", "-00000056.77");
        message(screen, "");

        screen.pressFunctionKey("F3");
        assertPage(screen, 1, "");

        press(screen, "F3", "COMEN01C", "CM00");
        message(screen, "");
    }
}
