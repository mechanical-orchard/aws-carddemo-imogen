package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The pages of the screen as a whole (COACTUPC 3000-SEND-MAP and the paragraphs it performs):
 * which fields are open on which page, what the information line and the two legends show, how
 * stored fields are cut over the fields of the screen, and the header with the date and time of
 * each send.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcPageScreenTest extends CoactupcConversation {

    /**
     * One conversation through all six pages. The first page: only the account number open,
     * 'Enter or update id of account to update', both legends dark. A refused number: the same
     * page with the number and the message. The shown account: 40 fields open, number, customer id
     * and country protected, 'Update account details presented above.'. A refusal: the same with
     * the message and 'F12=Cancel'. Validated: everything protected, 'Changes validated.Press F5
     * to save', 'F5=Save' and 'F12=Cancel'. After a save that found no customer record:
     * everything protected, 'Changes committed to database', both legends dark. After a save that
     * found no account record: only the number open, 'Changes unsuccessful. Please try again',
     * 'F12=Cancel'. 'ENTER=Process F3=Exit' on every page.
     */
    @TestTemplate
    void theSixPagesOfTheScreen(ScreenTestContext screen) throws Exception {
        open(screen);
        fetch(screen, "ABC");
        assertPage(screen, Page.ASKING, number("ABC"), NOT_A_NUMBER);

        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");

        enter(screen, "ACSTFCO", "710");
        assertPage(screen, Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);

        deleteCustomer(CUSTOMER_1.id);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.SAVED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_CUSTOMER_LOCK);

        screen.pressEnter();
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);

        fetch(screen, ACCOUNT_60.id);
        Shown account60 = showing(ACCOUNT_60, CUSTOMER_60);
        assertPage(screen, Page.SHOWN, account60, NO_MESSAGE);
        enter(screen, "ACSTTUS", "Y");
        assertPage(screen, Page.VALIDATED, account60.with("ACSTTUS", "Y"), NO_MESSAGE);
        deleteAccount(ACCOUNT_60.id);
        screen.pressFunctionKey("F5");
        assertPage(screen, Page.FAILED, account60.with("ACSTTUS", "Y"), NO_ACCOUNT_LOCK);
    }

    /**
     * How stored fields are cut over the screen at a fetch. A date is taken from positions 1-4,
     * 6-7 and 9-10 whatever stands between them: '2014/11/20' and '2025.05.20' show as 2014 11 20
     * and 2025 05 20, and '20250520' as the year 2025, the month 52 and no day. A phone number
     * stored as '9081198310' shows as 081, 983 and 0. A zip of ten characters shows its first
     * five. Nothing typed, Enter: the reissue date as cut is refused.
     */
    @TestTemplate
    void storedValuesOfAnotherShapeAreCutTheSameWay(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_83.id);
        Shown fetched = showing(ACCOUNT_83, CUSTOMER_83);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);
        assertEquals("2014", shown(screen, "OPNYEAR"), "OPNYEAR");
        assertEquals("11", shown(screen, "OPNMON"), "OPNMON");
        assertEquals("20", shown(screen, "OPNDAY"), "OPNDAY");
        assertEquals("2025", shown(screen, "RISYEAR"), "RISYEAR");
        assertEquals("52", shown(screen, "RISMON"), "RISMON");
        assertEquals("", shown(screen, "RISDAY"), "RISDAY");
        assertEquals("081", shown(screen, "ACSPH1A"), "ACSPH1A");
        assertEquals("983", shown(screen, "ACSPH1B"), "ACSPH1B");
        assertEquals("0", shown(screen, "ACSPH1C"), "ACSPH1C");
        assertEquals("19852", shown(screen, "ACSZIPC"), "ACSZIPC");

        screen.pressEnter();
        assertPage(screen, Page.REFUSED, fetched.with("RISDAY", "*"),
                "Reissue Date: Month must be a number between 1 and 12.");
    }

    /**
     * What the screen can never change stays as it was through a whole conversation without a
     * save: looking up, refusing, validating, canceling and leaving write no record of any file,
     * the cross-references and the cards included.
     */
    @TestTemplate
    void aConversationWithoutASaveWritesNoRecord(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);

        enter(screen, "ACSTFCO", "900");
        assertPage(screen, Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");
        enter(screen, "ACSTFCO", "710", "ACRDLIM", "-500", "ACSTTUS", "N");
        assertPage(screen, Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSTFCO", "710", "ACRDLIM", "-        500.00", "ACSTTUS", "N"), NO_MESSAGE);
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * The header shows the date and the time of each send: on the last day of 2024, thirty seconds
     * before midnight, every page shows '12/31/24' and '23:59:30': the first page, a shown
     * account, a refusal and validated changes.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theHeaderShowsTheDateAndTimeOfTheSend(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        chooseAccountUpdate(screen);
        assertPageAt(screen, "12/31/24", "23:59:30", Page.ASKING, NOTHING, NO_MESSAGE);

        fetch(screen, ACCOUNT_1.id);
        assertPageAt(screen, "12/31/24", "23:59:30", Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        enter(screen, "ACSTFCO", "900");
        assertPageAt(screen, "12/31/24", "23:59:30", Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                "FICO Score: should be between 300 and 850");

        enter(screen, "ACSTFCO", "710", "DOBYEAR", "2024", "DOBMON", "12", "DOBDAY", "30");
        assertPageAt(screen, "12/31/24", "23:59:30", Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSTFCO", "710", "DOBYEAR", "2024", "DOBMON", "12", "DOBDAY", "30"),
                NO_MESSAGE);
    }

    /**
     * On 29 February 2000 at midnight the header shows '02/29/00' and '00:00:00', on the first
     * page and on a shown account.
     */
    @ClockAt("2000-02-29T00:00:00Z")
    @TestTemplate
    void theHeaderOnALeapDayAtMidnight(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        chooseAccountUpdate(screen);
        assertPageAt(screen, "02/29/00", "00:00:00", Page.ASKING, NOTHING, NO_MESSAGE);

        fetch(screen, ACCOUNT_1.id);
        assertPageAt(screen, "02/29/00", "00:00:00", Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }
}
