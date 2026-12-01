package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What Transaction Add leaves on file (COTRN02C ADD-TRANSACTION and WRITE-TRANSACT-FILE): one
 * transaction record per add and nothing else, written under an id worked out at the Enter that
 * adds, and read by the other screens like any other transaction. Nothing is written by any
 * other answer, nothing is locked and nothing is compared.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cRecordScreenTest extends Cotrn02cConversation {

    /**
     * Nothing is written unless an add is written: a conversation of refusals, a lookup, the
     * request for the confirmation, F5, an invalid key, F4 and F3 leaves every record of every
     * file as it was.
     */
    @TestTemplate
    void noAnswerButAnAddWritesAnything(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        screen.pressEnter();
        emptyForm().message(NO_ACCOUNT_AND_NO_CARD).on(screen);

        enter(screen, "ACTIDIN", ACCOUNT_1);
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(TYPE_EMPTY).on(screen);

        typeTransaction(screen);
        enter(screen, "TRNAMT", "600");
        lookedUp().with("TRNAMT", "600").message(AMOUNT_FORMAT).on(screen);

        enter(screen, "TRNAMT", "+00000123.45");
        checkPage().on(screen);

        screen.pressFunctionKey("F5");
        lastSampleTransaction().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(PROC_DATE_EMPTY).on(screen);

        screen.pressFunctionKey("F6");
        lastSampleTransaction().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).message(INVALID_KEY).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertNothingWritten(before);
    }

    /**
     * A record added here is a transaction like any other: the transaction view shows it with
     * its card, its fields and its negative amount; the transaction list shows it behind the
     * last sample transaction with the date typed; and the next bill payment gets the id
     * behind it.
     */
    @TestTemplate
    void theOtherScreensReadTheRecordThatWasAdded(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteFormWithY(screen);
        enter(screen, "TRNAMT", "-00000050.00");
        addedPage(FIRST_NEW_ID).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "07");
        screen.assertScreenId("COTRN01C");
        screen.fillIn("TRNIDIN", FIRST_NEW_ID);
        screen.pressEnter();
        screen.assertScreenId("COTRN01C");
        assertEquals(FIRST_NEW_ID, shown(screen, "TRNID"), "TRNID");
        assertEquals(CARD_1, shown(screen, "CARDNUM"), "CARDNUM");
        assertEquals("01", shown(screen, "TTYPCD"), "TTYPCD");
        assertEquals("0001", shown(screen, "TCATCD"), "TCATCD");
        assertEquals("POS TERM", shown(screen, "TRNSRC"), "TRNSRC");
        assertEquals("Test purchase", shown(screen, "TDESC"), "TDESC");
        assertEquals("-00000050.00", shown(screen, "TRNAMT"), "TRNAMT");
        assertEquals("2024-01-15", shown(screen, "TORIGDT"), "TORIGDT");
        assertEquals("2024-01-16", shown(screen, "TPROCDT"), "TPROCDT");
        assertEquals("123456789", shown(screen, "MID"), "MID");
        assertEquals("Test Merchant", shown(screen, "MNAME"), "MNAME");
        assertEquals("Seattle", shown(screen, "MCITY"), "MCITY");
        assertEquals("98101", shown(screen, "MZIP"), "MZIP");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "06");
        screen.assertScreenId("COTRN00C");
        screen.fillIn("TRNIDIN", HIGHEST_SAMPLE_ID);
        screen.pressEnter();
        screen.assertScreenId("COTRN00C");
        assertEquals(HIGHEST_SAMPLE_ID, shown(screen, "TRNID01"), "TRNID01");
        assertEquals(FIRST_NEW_ID, shown(screen, "TRNID02"), "TRNID02");
        assertEquals("01/15/24", shown(screen, "TDATE02"), "TDATE02");
        assertEquals("Test purchase", shown(screen, "TDESC02"), "TDESC02");
        assertEquals("-00000050.00", shown(screen, "TAMT002"), "TAMT002");
        assertEquals("", shown(screen, "TRNID03"), "TRNID03");

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "10");
        screen.assertScreenId("COBIL00C");
        screen.fillIn("ACTIDIN", ACCOUNT_2);
        screen.fillIn("CONFIRM", "Y");
        screen.pressEnter();
        screen.assertScreenId("COBIL00C");
        assertEquals("Payment successful.  Your Transaction ID is 0000000996722789.", shown(screen, "ERRMSG"),
                "ERRMSG");
    }

    /**
     * The id is worked out from the file as it is at the Enter that adds, not as it was when
     * the page asked for the confirmation: with a transaction 0000000996722788 added to the
     * file by someone else in between, Y adds under 0000000996722789, and both records are on
     * file. Nothing was held for the user meanwhile.
     */
    @TestTemplate
    void theIdIsWorkedOutAtTheEnterThatAdds(ScreenTestContext screen) throws Exception {
        openCheckPage(screen);
        addTransaction(transaction(FIRST_NEW_ID).encode());

        confirm(screen);

        addedPage(SECOND_NEW_ID).on(screen);
        written().under(SECOND_NEW_ID);
        String other = stored(ScreenData.File.TRANSACT, FIRST_NEW_ID);
        assertNotNull(other, "the transaction added in between is gone");
        assertEquals("Refund at Harbour Books", other.substring(32, 132).stripTrailing(),
                "the description of the transaction added in between");
        assertEquals(302, transactions(), "records on TRANSACT");
    }
}
