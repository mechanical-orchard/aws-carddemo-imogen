package carddemo.screens.cotrn01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The id field of the transaction view (COTRN01C PROCESS-ENTER-KEY, TRNIDIN of map COTRN1A).
 * Its only rule is "not empty": nothing or spaces get 'Tran ID can NOT be empty...', and
 * whatever else it holds is looked up exactly as received, sixteen characters padded on the
 * right with spaces. There is no numeric rule, no zero fill, no upper case and no trimming, and
 * only Enter reads the field.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn01cTransactionIdScreenTest extends Cotrn01cConversation {

    private static final String KEYED_BY_TEXT = "TX-2024/00000001";

    /**
     * Enter with the id field untouched on the empty view is refused with 'Tran ID can NOT be
     * empty...': the field stays empty and can be typed into, the detail fields are blank. A
     * second Enter gets the same answer.
     */
    @TestTemplate
    void anUntouchedIdFieldIsRefused(ScreenTestContext screen) {
        openView(screen);
        assertEmptyView(screen);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * An id of spaces is an empty id: one space typed, and sixteen spaces typed, each get 'Tran
     * ID can NOT be empty...' with the field blank; no record with a blank id is asked for.
     */
    @TestTemplate
    void anIdOfSpacesIsRefused(ScreenTestContext screen) {
        openView(screen);

        fetch(screen, " ");
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, "                ");
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * An id typed and then blanked on the empty view is an empty id: overtyped with spaces, or
     * emptied with Erase EOF, the first record's id is not fetched and 'Tran ID can NOT be
     * empty...' is shown.
     */
    @TestTemplate
    void anIdTypedAndThenBlankedIsRefused(ScreenTestContext screen) {
        openView(screen);

        screen.fillIn("TRNIDIN", RECORD_1.id());
        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        screen.fillIn("TRNIDIN", RECORD_1.id());
        Keys.eraseEof(screen, "TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * An id the program put into the field itself, overtyped with spaces, is an empty id: the
     * third record opened from the list, its id blanked, Enter gets 'Tran ID can NOT be
     * empty...' with all thirteen detail fields blank. The record is not shown again and the
     * id selected on the list is not put back.
     */
    @TestTemplate
    void anIdTheListHandedOverOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openViewFromList(screen, 3);
        assertShows(screen, RECORD_3);

        screen.clearField("TRNIDIN");
        screen.pressEnter();

        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * An id the program sent back with a refusal or with a transaction, overtyped with spaces,
     * is an empty id as well: after 'Transaction ID NOT found...' the answer is 'Tran ID can
     * NOT be empty...', not the same refusal again, and after the first record was fetched the
     * record is not fetched again.
     */
    @TestTemplate
    void anIdTheProgramSentBackOvertypedWithSpacesIsRefused(ScreenTestContext screen) {
        openView(screen);
        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.clearField("TRNIDIN");
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);
    }

    /**
     * Whatever the id field holds is looked up as it is: letters, lower case, a sign, a
     * decimal point, a currency sign, a comma, letters behind digits and a short number are
     * each answered with 'Transaction ID NOT found...', the answer of the file, with the field
     * exactly as typed. There is no 'Tran ID must be Numeric ...' on this screen.
     */
    @TestTemplate
    void theIdIsLookedUpAsTypedWhateverItHolds(ScreenTestContext screen) {
        openView(screen);

        for (String typed : List.of("ABCDEFGHIJKLMNOP", "abc", "-1", "+1", ".50", "$600", "1,000", "12AB", "600")) {
            fetch(screen, typed);
            assertRefused(screen, typed, NOT_FOUND);
        }
    }

    /**
     * A short number is not filled with zeros and not moved to the right: '683580', '1', the
     * first fifteen digits of the first record's id and '00683580' are each 'Transaction ID NOT
     * found...' with the field as typed. The first record is found by its sixteen characters
     * only.
     */
    @TestTemplate
    void aShortNumberIsNotFilledWithZeros(ScreenTestContext screen) {
        openView(screen);

        for (String typed : List.of("683580", "1", "000000000068358", "00683580")) {
            fetch(screen, typed);
            assertRefused(screen, typed, NOT_FOUND);
        }

        fetch(screen, "0000000000683580");
        assertShows(screen, RECORD_1);
    }

    /**
     * An id that is not a number is a valid id when a record has it: 'TX-2024/00000001' typed
     * on the view shows the record stored under it, with no message.
     */
    @TestTemplate
    void anIdThatIsNotANumberFindsItsRecord(ScreenTestContext screen) {
        reseed(data -> {
            sampleFile(data);
            data.add(ScreenData.File.TRANSACT, purchase(KEYED_BY_TEXT, "Keyed by text", "12.34").encode());
        });
        openView(screen);

        fetch(screen, KEYED_BY_TEXT);

        assertShows(screen, purchaseShown(KEYED_BY_TEXT, "Keyed by text", "+00000012.34"));
    }

    /**
     * Letters are not put in upper case: with a record 'TXN000000000000A' on file,
     * 'txn000000000000a' is 'Transaction ID NOT found...' and comes back in lower case, and
     * 'TXN000000000000A' shows the record.
     */
    @TestTemplate
    void lettersAreNotPutInUpperCase(ScreenTestContext screen) {
        reseed(data -> {
            sampleFile(data);
            data.add(ScreenData.File.TRANSACT, purchase("TXN000000000000A", "Upper case key", "2.00").encode());
        });
        openView(screen);

        fetch(screen, "txn000000000000a");
        assertRefused(screen, "txn000000000000a", NOT_FOUND);

        fetch(screen, "TXN000000000000A");
        assertShows(screen, purchaseShown("TXN000000000000A", "Upper case key", "+00000002.00"));
    }

    /**
     * A record whose id is shorter than sixteen characters is found by typing the short id:
     * the padding of the field is the padding of the key. 'ABC', and 'ABC' followed by three
     * typed spaces, show the record stored as 'ABC' and thirteen spaces. A space in front
     * (' ABC') or inside ('AB C') is part of the id: 'Transaction ID NOT found...', the field
     * as typed with its space.
     */
    @TestTemplate
    void aShortIdFindsTheRecordStoredUnderIt(ScreenTestContext screen) {
        reseed(data -> {
            sampleFile(data);
            data.add(ScreenData.File.TRANSACT, purchase("ABC", "Short key", "1.00").encode());
        });
        openView(screen);

        fetch(screen, "ABC");
        assertShows(screen, purchaseShown("ABC", "Short key", "+00000001.00"));

        fetch(screen, " ABC");
        assertRefused(screen, " ABC", NOT_FOUND);

        fetch(screen, "ABC   ");
        assertShows(screen, purchaseShown("ABC", "Short key", "+00000001.00"));

        fetch(screen, "AB C");
        assertRefused(screen, "AB C", NOT_FOUND);
    }

    /**
     * Only Enter judges the id field. On the empty view with nothing typed F4 shows the empty
     * view with no message, F6 shows 'Invalid key pressed. Please see below...' and F3 shows
     * the main menu: none of them 'Tran ID can NOT be empty...'. With the first record's id
     * typed and not sent, F6 looks nothing up.
     */
    @TestTemplate
    void onlyEnterJudgesTheIdField(ScreenTestContext screen) {
        openView(screen);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        screen.pressFunctionKey("F6");
        assertRefused(screen, "", INVALID_KEY);

        screen.fillIn("TRNIDIN", RECORD_1.id());
        screen.pressFunctionKey("F6");
        assertRefused(screen, RECORD_1.id(), INVALID_KEY);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
    }

    /**
     * A refusal lasts for one answer: after 'Tran ID can NOT be empty...' the first record is
     * shown with no message; F4 shows the empty view with no message; after 'Transaction ID NOT
     * found...' the second record is shown with no message. No message is ever shown together
     * with a transaction.
     */
    @TestTemplate
    void aMessageIsShownForOneAnswer(ScreenTestContext screen) {
        openView(screen);
        screen.pressEnter();
        assertRefused(screen, "", EMPTY_ID);

        fetch(screen, RECORD_1.id());
        assertShows(screen, RECORD_1);

        screen.pressFunctionKey("F4");
        assertEmptyView(screen);

        fetch(screen, NO_SUCH_ID);
        assertRefused(screen, NO_SUCH_ID, NOT_FOUND);

        fetch(screen, RECORD_2.id());
        assertShows(screen, RECORD_2);
    }

    /**
     * The id handed over by the list is not validated differently from a typed one: on a file
     * of three records 'S' beside the row that shows 'TX-2024/00000001' opens the view with
     * that record and no message. The three ids differ in their last digit only, so the list
     * shows them in the same order whatever the order of letters and digits.
     */
    @TestTemplate
    void anIdSelectedOnTheListIsLookedUpAsItIs(ScreenTestContext screen) {
        reseed(data -> {
            fileOf(data, 0);
            data.add(ScreenData.File.TRANSACT, purchase(KEYED_BY_TEXT, "Keyed by text", "12.34").encode());
            data.add(ScreenData.File.TRANSACT, purchase("TX-2024/00000002", "Transaction number 2", "2.00").encode());
            data.add(ScreenData.File.TRANSACT, purchase("TX-2024/00000003", "Transaction number 3", "3.00").encode());
        });
        openList(screen);
        assertList(screen, "00000001", "You have reached the bottom of the page...",
                List.of(KEYED_BY_TEXT, "TX-2024/00000002", "TX-2024/00000003"));

        select(screen, 1);

        assertShows(screen, purchaseShown(KEYED_BY_TEXT, "Keyed by text", "+00000012.34"));
    }
}
