package carddemo.screens.cotrn01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import carddemo.web.records.TransactionRecord;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the page of the transaction view shows and how (COTRN01C SEND-TRNVIEW-SCREEN, map
 * COTRN1A): one protection state for every answer, a message line that holds one of four texts
 * or nothing, detail fields that last for one answer, an id field that comes back as it was
 * received, and each field of the record shown through its picture and cut to its length on
 * the screen.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cPageScreenTest extends Cotrn01cConversation {

    /**
     * Protection is the same after every answer: the id field is the one field that can be
     * typed into, also while a transaction is shown and after every message, and the header,
     * the thirteen detail fields and the message line never can. Walked through: the empty
     * view from the menu, a transaction shown, 'Tran ID can NOT be empty...', 'Transaction ID
     * NOT found...', 'Invalid key pressed. Please see below...', F4 and Clear. In each state
     * the fields that hold nothing show nothing: no underscores, zeros or other placeholder.
     */
    @TestTemplate
    void onlyTheIdFieldCanBeTypedIntoAfterEveryAnswer(ScreenTestContext screen) {
        openView(screen);
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        screen.pressFunctionKey("F6");
        assertRefused(screen, NO_SUCH_ID, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);

        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);

        fetch(screen, RECORD_3.id());
        assertShows(screen, RECORD_3);
    }

    /**
     * The detail fields of a shown transaction last for one answer; every answer that does not
     * fill them from a record shows all thirteen blank. With the first record on the screen:
     * F6 keeps the id and blanks them under 'Invalid key pressed. Please see below...'; Enter
     * with the id unchanged fills them again from the file; an id overtyped with spaces blanks
     * them under 'Tran ID can NOT be empty...'; an id no record has blanks them under
     * 'Transaction ID NOT found...'; F4 blanks them with no message; Clear blanks them and the
     * id field. No answer shows a message together with the fields of an earlier fetch.
     */
    @TestTemplate
    void theDetailFieldsLastForOneAnswer(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F6");
        assertRefused(screen, RECORD_1.id(), INVALID_KEY);

        screen.pressEnter();
        assertShows(screen, RECORD_1);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);
    }

    /**
     * The id field shows what was received: ' ab-1', with its blank in front and in lower
     * case, comes back unchanged with 'Transaction ID NOT found...' and again with 'Invalid key
     * pressed. Please see below...'; F4 then blanks it. Nothing is trimmed, put in upper case,
     * filled with zeros or moved to the right.
     */
    @TestTemplate
    void theIdFieldShowsWhatWasReceived(ScreenTestContext screen) {
        openView(screen);

        fetch(screen, " ab-1");
        assertRefused(screen, " ab-1", NOT_FOUND);

        screen.pressFunctionKey("F6");
        assertRefused(screen, " ab-1", INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);
    }

    private static final List<String> AMOUNT_IDS = List.of(
            "AMOUNT0000000001", "AMOUNT0000000002", "AMOUNT0000000003", "AMOUNT0000000004", "AMOUNT0000000005",
            "AMOUNT0000000006", "AMOUNT0000000007");

    /** Writes one purchase per amount, under the ids of {@link #AMOUNT_IDS}, and opens the view. */
    private void openViewOnAmounts(ScreenTestContext screen, List<String> stored) {
        reseed(data -> {
            users(data);
            for (int i = 0; i < stored.size(); i++) {
                data.add(ScreenData.File.TRANSACT, purchase(AMOUNT_IDS.get(i), "An amount", stored.get(i)).encode());
            }
        });
        openView(screen);
    }

    /** Fetches the amounts written by {@link #openViewOnAmounts} one after the other and asserts what TRNAMT shows of each. */
    private static void assertAmountsShown(ScreenTestContext screen, List<String> shownAs) {
        for (int i = 0; i < shownAs.size(); i++) {
            fetch(screen, AMOUNT_IDS.get(i));
            assertShows(screen, purchaseShown(AMOUNT_IDS.get(i), "An amount", shownAs.get(i)));
        }
    }

    /**
     * The amount is shown through the picture +99999999.99: always twelve characters, a sign
     * in front, eight integer digits with leading zeros, a point and two decimals. Zero is
     * '+00000000.00', one cent '+00000000.01', minus one cent '-00000000.01', and the largest
     * amounts of eight integer digits are shown whole with their sign. No currency sign, no
     * separator, no blank for zero.
     */
    @TestTemplate
    void anAmountIsShownWithItsSignAndLeadingZeros(ScreenTestContext screen) {
        openViewOnAmounts(screen,
                List.of("0.00", "0.01", "-0.01", "504.77", "-919.00", "99999999.99", "-99999999.99"));

        assertAmountsShown(screen, List.of("+00000000.00", "+00000000.01", "-00000000.01", "+00000504.77",
                "-00000919.00", "+99999999.99", "-99999999.99"));
    }

    /**
     * The stored amount has nine integer digits and the screen eight: the highest digit is cut
     * off and the sign shown is that of the stored amount. 100000000.00 is shown as
     * '+00000000.00', 123456789.12 as '+23456789.12', 999999999.99 as '+99999999.99', and the
     * negative ones keep their minus sign, over eight zeros too: '-00000000.00'.
     */
    @TestTemplate
    void theNinthDigitOfAnAmountIsCutOffAndTheSignKept(ScreenTestContext screen) {
        openViewOnAmounts(screen, List.of("100000000.00", "123456789.12", "999999999.99", "-123456789.12",
                "-999999999.99", "-100000000.00"));

        assertAmountsShown(screen, List.of("+00000000.00", "+23456789.12", "+99999999.99", "-23456789.12",
                "-99999999.99", "-00000000.00"));
    }

    /**
     * A merchant name longer than the thirty characters of its field is cut on the right with
     * nothing to mark the cut: 'Buckridge, Fisher and Schroeder' of the sample file is shown
     * without its last 'r'. The card number is shown in full, not masked.
     */
    @TestTemplate
    void aMerchantNameOfThirtyOneCharactersLosesItsLastCharacter(ScreenTestContext screen) {
        openView(screen);

        fetch(screen, "0000000169879332");

        assertShows(screen, RECORD_WITH_A_LONG_NAME);
    }

    private static TransactionRecord dated(String id, String originTimestamp, String processingTimestamp) {
        TransactionRecord record = purchase(id, "Dated", "1.00");
        record.setOriginTimestamp(originTimestamp);
        record.setProcessingTimestamp(processingTimestamp);
        return record;
    }

    private static Details datedShown(String id, String originDate, String processingDate) {
        return new Details(id, "4111000000000011", "01", "0005", "POS TERM", "Dated", "+00000001.00", originDate,
                processingDate, "800000001", "Harbour Books", "Seattle", "98101");
    }

    /**
     * The two dates are the first ten characters of the stored timestamps, as stored: year,
     * month and day in that order and no time of day; a leap day and the day after it are
     * shown as they are. Nothing is checked or converted: 'XXXX-01-15' and the first ten
     * characters of 'not a date at all, really!' are shown as text, and so is a thirteenth
     * month.
     */
    @TestTemplate
    void theDatesAreTheFirstTenCharactersOfTheTimestampsAsStored(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT,
                    dated("DATED00000000001", "2024-02-29 00:00:00.000000", "2024-03-01 23:59:59.999999").encode());
            data.add(ScreenData.File.TRANSACT,
                    dated("DATED00000000002", "XXXX-01-15 10:00:00.000000", "not a date at all, really!").encode());
            data.add(ScreenData.File.TRANSACT, dated("DATED00000000003", "2023-13-45 99:99:99.000000", "").encode());
        });
        openView(screen);

        fetch(screen, "DATED00000000001");
        assertShows(screen, datedShown("DATED00000000001", "2024-02-29", "2024-03-01"));

        fetch(screen, "DATED00000000002");
        assertShows(screen, datedShown("DATED00000000002", "XXXX-01-15", "not a date"));

        fetch(screen, "DATED00000000003");
        assertShows(screen, datedShown("DATED00000000003", "2023-13-45", ""));
    }

    private static TransactionRecord numbered(String id, String category, String merchantId) {
        TransactionRecord record = purchase(id, "Numbered", "1.00");
        record.setCategoryCode(category);
        record.setMerchantId(merchantId);
        return record;
    }

    private static Details numberedShown(String id, String category, String merchantId) {
        return new Details(id, "4111000000000011", "01", category, "POS TERM", "Numbered", "+00000001.00",
                "2023-11-05", "2023-12-01", merchantId, "Harbour Books", "Seattle", "98101");
    }

    /**
     * The category code and the merchant id are shown as their stored digits with leading
     * zeros, four and nine of them: zero as '0000' and '000000000', the largest as '9999' and
     * '999999999', merchant 42 as '000000042'.
     */
    @TestTemplate
    void categoryAndMerchantIdAreShownWithTheirLeadingZeros(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT, numbered("NUMBER0000000001", "0000", "000000000").encode());
            data.add(ScreenData.File.TRANSACT, numbered("NUMBER0000000002", "9999", "999999999").encode());
            data.add(ScreenData.File.TRANSACT, numbered("NUMBER0000000003", "0001", "000000042").encode());
        });
        openView(screen);

        fetch(screen, "NUMBER0000000001");
        assertShows(screen, numberedShown("NUMBER0000000001", "0000", "000000000"));

        fetch(screen, "NUMBER0000000002");
        assertShows(screen, numberedShown("NUMBER0000000002", "9999", "999999999"));

        fetch(screen, "NUMBER0000000003");
        assertShows(screen, numberedShown("NUMBER0000000003", "0001", "000000042"));
    }

    /**
     * Text is shown as stored: lower case stays lower case, and the characters that mean
     * something to a browser are data. A description of <b>5 & 6</b> "quoted" it's, a merchant
     * O'Brien & Sons <Ltd> and a source web <x> are shown character for character.
     */
    @TestTemplate
    void textIsShownAsStoredWithItsMarksAndItsCase(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            TransactionRecord record = purchase("MARKS00000000001", "<b>5 & 6</b> \"quoted\" it's", "6.00");
            record.setMerchantName("O'Brien & Sons <Ltd>");
            record.setSource("web <x>");
            data.add(ScreenData.File.TRANSACT, record.encode());
        });
        openView(screen);

        fetch(screen, "MARKS00000000001");

        assertShows(screen, new Details("MARKS00000000001", "4111000000000011", "01", "0005", "web <x>",
                "<b>5 & 6</b> \"quoted\" it's", "+00000006.00", "2023-11-05", "2023-12-01", "800000001",
                "O'Brien & Sons <Ltd>", "Seattle", "98101"));
    }

    /**
     * Stored text that begins with blanks is shown: a description stored with two blanks in
     * front and a merchant name, city, source and ZIP stored with one each show their whole
     * text, with nothing cut off at the end of the field and no message. That each text stands
     * as many positions to the right of the start of its field as it has blanks in front is
     * asserted on the page by Cotrn01cWebTest.
     */
    @TestTemplate
    void storedTextThatBeginsWithBlanksIsShownWhole(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            TransactionRecord record = purchase("BLANKS0000000001", "  two blanks in front", "7.00");
            record.setMerchantName(" Leading & Co");
            record.setMerchantCity(" Springfield");
            record.setSource(" WEB");
            record.setMerchantZip(" 1234");
            data.add(ScreenData.File.TRANSACT, record.encode());
        });
        openView(screen);

        fetch(screen, "BLANKS0000000001");

        assertShows(screen, new Details("BLANKS0000000001", "4111000000000011", "01", "0005", "WEB",
                "two blanks in front", "+00000007.00", "2023-11-05", "2023-12-01", "800000001", "Leading & Co",
                "Springfield", "1234"));
    }
}
