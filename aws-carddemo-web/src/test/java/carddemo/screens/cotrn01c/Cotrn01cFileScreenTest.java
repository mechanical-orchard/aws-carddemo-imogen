package carddemo.screens.cotrn01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import carddemo.web.records.TransactionRecord;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The one file command of the transaction view (COTRN01C READ-TRANSACT-FILE): a READ of
 * TRANSACT by the full sixteen characters of the id, with UPDATE and nothing rewritten. A
 * record found is shown; no record under that id is 'Transaction ID NOT found...'; any other
 * answer of the read is 'Unable to lookup Transaction...'. The file is asked anew with every
 * Enter, nothing is held between two keys, and no record of any file is ever changed.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cFileScreenTest extends Cotrn01cConversation {

    /**
     * The last record of the file is found by its id and shown with all thirteen fields: id,
     * card number in full, type, category as four digits, source, description, amount with its
     * sign and leading zeros, the first ten characters of the origin timestamp, a blank
     * processing date, merchant id as nine digits, merchant name, city and ZIP.
     */
    @TestTemplate
    void theLastRecordOfTheFileIsShownWithAllItsFields(ScreenTestContext screen) {
        openView(screen);

        fetch(screen, "0000000996722787");

        assertShows(screen, RECORD_300);
    }

    /**
     * A record with a negative amount is shown with its sign: the second record of the sample
     * file, a return of 919.00, shows '-00000919.00', and a record written with -1234.56 shows
     * '-00001234.56'.
     */
    @TestTemplate
    void aNegativeAmountIsShownWithItsSign(ScreenTestContext screen) {
        reseed(data -> {
            sampleFile(data);
            data.add(ScreenData.File.TRANSACT, purchase("NEGATIVE00000001", "A refund", "-1234.56").encode());
        });
        openView(screen);

        fetch(screen, "0000000001774260");
        assertShows(screen, RECORD_2);

        fetch(screen, "NEGATIVE00000001");
        assertShows(screen, purchaseShown("NEGATIVE00000001", "A refund", "-00001234.56"));
    }

    /**
     * An id no record has is 'Transaction ID NOT found...': the id is kept in the field, which
     * can be typed into, and the detail fields are blank. The conversation goes on: F3 shows
     * the main menu to the same user and option 7 opens the empty view.
     */
    @TestTemplate
    void anIdNoRecordHasIsNotFoundAndTheConversationGoesOn(ScreenTestContext screen) {
        openView(screen);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        chooseView(screen);
        assertEmptyView(screen);
    }

    /**
     * The read is by the exact key: an id below the first record, one above the first record,
     * one below it and one above the last record are each 'Transaction ID NOT found...' with
     * the id as typed. The next higher record is never shown in the place of the one asked for.
     */
    @TestTemplate
    void theReadIsByTheExactKey(ScreenTestContext screen) {
        openView(screen);

        for (String typed : List.of("0000000000000000", "0000000000683581", "9999999999999999", "0000000000683579")) {
            fetch(screen, typed);
            assertRefused(screen, typed, NOT_FOUND);
        }
    }

    /**
     * On a file with no record every id is 'Transaction ID NOT found...', a second Enter gets
     * the same answer, and F3 shows the main menu with the user still signed on.
     */
    @TestTemplate
    void aFileWithNoRecordFindsNothing(ScreenTestContext screen) {
        reseed(Cotrn01cConversation::users);
        openView(screen);

        fetch(screen, RECORD_1.id());
        assertRefused(screen, RECORD_1.id(), NOT_FOUND);

        screen.pressEnter();
        assertRefused(screen, RECORD_1.id(), NOT_FOUND);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * A file that cannot be read is 'Unable to lookup Transaction...': with the first record
     * on the screen and the file taken away, Enter shows that message alone on the message
     * line, with no response number, the id kept and all thirteen detail fields blank. The task
     * ends normally: F4 clears the screen, a typed id gets the same message, and with the file
     * back Enter shows the record with no message; F3 leads to the main menu.
     */
    @TestTemplate
    void aFileThatCannotBeReadIsAFileError(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        byte[] intact = removeTransactionFile();
        try {
            screen.pressEnter();
            assertRefused(screen, RECORD_1.id(), UNABLE_TO_LOOKUP);

            screen.pressFunctionKey("F4");
            assertEmptyView(screen);

            fetch(screen, RECORD_1.id());
            assertRefused(screen, RECORD_1.id(), UNABLE_TO_LOOKUP);
        } finally {
            restoreTransactionFile(intact);
        }

        screen.pressEnter();
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * The same file error on a first entry from the list: with the file taken away while the
     * list is shown, 'S' beside the third row opens the view, not the list, with 'Unable to
     * lookup Transaction...', the selected id in the id field and no detail. With the file
     * back F3 hands over to the list.
     */
    @TestTemplate
    void aFileThatCannotBeReadWhenARowIsSelectedIsAFileErrorOnTheView(ScreenTestContext screen) {
        openList(screen);
        assertListFromTheFirstRecord(screen);

        byte[] intact = removeTransactionFile();
        try {
            select(screen, 3);
            assertRefused(screen, RECORD_3.id(), UNABLE_TO_LOOKUP);
        } finally {
            restoreTransactionFile(intact);
        }

        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);
    }

    /**
     * The file is asked anew with every Enter: an id that was 'Transaction ID NOT found...' is
     * found once a record has it. With such a record added in the meantime, Enter with nothing
     * changed shows it, with its amount of 0.01 and no message.
     */
    @TestTemplate
    void anIdNotFoundIsFoundOnceARecordHasIt(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        addTransaction(purchase(NO_SUCH_ID, "Added in between", "0.01"));
        screen.pressEnter();

        assertShows(screen, purchaseShown(NO_SUCH_ID, "Added in between", "+00000000.01"));
    }

    /** A record with every text field filled to its full length. */
    private static TransactionRecord filledToTheLastPosition() {
        TransactionRecord record = purchase("AAAAAAAAAAAAAAAA", "1234567890".repeat(10), "5.00");
        record.setSource("SOURCE7890");
        record.setMerchantName("N" + "n".repeat(49));
        record.setMerchantCity("C" + "c".repeat(49));
        record.setMerchantZip("1234567890");
        record.setProcessingTimestamp("2024-01-14 23:59:59.999999");
        return record;
    }

    /** A record with as little in it as a record can hold. */
    private static TransactionRecord nearlyEmpty() {
        TransactionRecord record = purchase("BBBBBBBBBBBBBBBB", "y", "0.00");
        record.setCategoryCode("0000");
        record.setMerchantId("000000000");
        record.setMerchantName("");
        record.setMerchantCity("");
        record.setMerchantZip("");
        record.setOriginTimestamp("");
        record.setProcessingTimestamp("");
        return record;
    }

    /**
     * Every field shown comes from the record just read. A record with every text field filled
     * to its last position is shown cut to the screen: sixty of the hundred characters of the
     * description, thirty of the fifty of the merchant name, twenty-five of the fifty of the
     * city, and source, ZIP, id and card number in full. A record with a description of one
     * character, no merchant name, city or ZIP, no timestamps, amount, merchant id and category
     * zero, fetched right after it, shows 'y', blanks, '+00000000.00', '000000000' and '0000',
     * and nothing of the record before.
     */
    @TestTemplate
    void everyFieldShownComesFromTheRecordJustRead(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            data.add(ScreenData.File.TRANSACT, filledToTheLastPosition().encode());
            data.add(ScreenData.File.TRANSACT, nearlyEmpty().encode());
        });
        openView(screen);

        fetch(screen, "AAAAAAAAAAAAAAAA");
        assertShows(screen, new Details("AAAAAAAAAAAAAAAA", "4111000000000011", "01", "0005", "SOURCE7890",
                "123456789012345678901234567890123456789012345678901234567890", "+00000005.00", "2023-11-05",
                "2024-01-14", "800000001", "Nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "Ccccccccccccccccccccccccc",
                "1234567890"));

        fetch(screen, "BBBBBBBBBBBBBBBB");
        assertShows(screen, new Details("BBBBBBBBBBBBBBBB", "4111000000000011", "01", "0000", "POS TERM", "y",
                "+00000000.00", "", "", "000000000", "", "", ""));
    }

    /**
     * The card behind a transaction is not looked up: a transaction with the card number
     * '1111222233334444', which no card on file has, is shown with that number in full and no
     * message.
     */
    @TestTemplate
    void theCardNumberIsShownAsStoredWithoutLookingTheCardUp(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            TransactionRecord record = purchase("0000000000004400", "A card nobody holds", "44.00");
            record.setCardNumber("1111222233334444");
            data.add(ScreenData.File.TRANSACT, record.encode());
        });
        openView(screen);

        fetch(screen, "0000000000004400");

        assertShows(screen, new Details("0000000000004400", "1111222233334444", "01", "0005", "POS TERM",
                "A card nobody holds", "+00000044.00", "2023-11-05", "2023-12-01", "800000001", "Harbour Books",
                "Seattle", "98101"));
    }

    /**
     * The view writes nothing: after a conversation that fetches the first, the last and a
     * negative record, is refused an empty id and an id no record has, clears the screen, gets
     * an invalid key and Clear and leaves with F3, every record of the six files is byte for
     * byte what it was, and none was added or removed. The read for update changes no record.
     */
    @TestTemplate
    void aConversationOnTheViewChangesNoRecord(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = recordsOnFile();
        openView(screen);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        assertEquals(before, recordsOnFile(), "the records on file after a fetch");

        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);
        fetch(screen, RECORD_300.id());
        assertShows(screen, RECORD_300);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);
        screen.pressFunctionKey("F4");
        assertEmptyView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);
        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);
        Keys.clear(screen);
        assertRefused(screen, "", INVALID_KEY);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        assertEquals(before, recordsOnFile(), "the records on file after the conversation");
    }

    /**
     * Nor is a record changed on the way through the list: F5 to the list, a selection back to
     * the view, another fetch there and F3 to the list leave every record of the six files as
     * it was.
     */
    @TestTemplate
    void aConversationThroughTheListChangesNoRecord(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = recordsOnFile();
        openView(screen);

        screen.pressFunctionKey("F5");
        assertListFromTheSecondRecord(screen);
        select(screen, 1);
        assertShows(screen, RECORD_2);
        fetch(screen, RECORD_3.id());
        assertShows(screen, RECORD_3);
        screen.pressFunctionKey("F3");
        assertListFromTheFirstRecord(screen);

        assertEquals(before, recordsOnFile(), "the records on file after the conversation");
    }
}
