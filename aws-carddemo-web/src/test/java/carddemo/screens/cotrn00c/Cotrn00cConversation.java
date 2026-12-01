package carddemo.screens.cotrn00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DualLegTest;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What the tests of the transaction list (COTRN00C, map COTRN0A, transaction CT00) share: the
 * records on file, the texts the program sends, and what each kind of answer looks like as a
 * whole.
 *
 * <p>Every helper that describes the list asserts the header and the protection of all 59
 * fields as well, because the program builds the header anew and moves no attribute on every
 * send: each answer of a test therefore also checks POPULATE-HEADER-INFO and the map's
 * attributes.
 *
 * <p>Two kinds of transaction file are used. The sample file is the one shipped with CardDemo:
 * 300 transactions, all dated 10 June 2022. "A file of N" holds N transactions written by
 * {@link #transaction(int)}: number k has the id {@link #id(int)}, the description
 * 'Transaction number k', an amount of k.0k that is negative for even k, and the k-th day of
 * November 2023 as its date.
 */
abstract class Cotrn00cConversation extends DualLegTest {

    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String INVALID_SELECTION = "Invalid selection. Valid value is S";
    static final String NOT_NUMERIC = "Tran ID must be Numeric ...";
    static final String ALREADY_AT_TOP = "You are already at the top of the page...";
    static final String ALREADY_AT_BOTTOM = "You are already at the bottom of the page...";
    static final String NOTHING_FOUND = "You are at the top of the page...";
    static final String UNABLE_TO_LOOKUP = "Unable to lookup transaction...";
    static final String REACHED_BOTTOM = "You have reached the bottom of the page...";
    static final String REACHED_TOP = "You have reached the top of the page...";

    /** The first 41 transactions of the sample file, in key order: SAMPLE.get(0) is record 1. */
    static final List<String> SAMPLE = List.of(
            "0000000000683580", "0000000001774260", "0000000006292564", "0000000009101861", "0000000010142252",
            "0000000010229018", "0000000016259484", "0000000017874199", "0000000019065428", "0000000021711604",
            "0000000025430891", "0000000028097268", "0000000030755266", "0000000032979555", "0000000033688127",
            "0000000040455859", "0000000043636099", "0000000051205286", "0000000054288996", "0000000054727064",
            "0000000058866561", "0000000060921254", "0000000061394789", "0000000070754800", "0000000072220498",
            "0000000084515950", "0000000085824369", "0000000095706092", "0000000099965527", "0000000100915314",
            "0000000107748365", "0000000108402349", "0000000109340521", "0000000109506921", "0000000111054243",
            "0000000115716061", "0000000130111733", "0000000132831571", "0000000137879630", "0000000139910093",
            "0000000142315472");

    /** The last ten transactions of the sample file, records 291 to 300. */
    static final List<String> SAMPLE_LAST_TEN = List.of(
            "0000000957864065", "0000000961186055", "0000000961714986", "0000000971342087", "0000000973907278",
            "0000000974167587", "0000000976770816", "0000000982241353", "0000000992103545", "0000000996722787");

    /** The eleven fields of map COTRN0A that are UNPROT. */
    static final List<String> INPUT_FIELDS = List.of(
            "TRNIDIN", "SEL0001", "SEL0002", "SEL0003", "SEL0004", "SEL0005", "SEL0006", "SEL0007", "SEL0008",
            "SEL0009", "SEL0010");

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("MARGARET-ANNE-LOUISE");
        record.setLastName("VAN DER GOLDSMITH-LE");
        record.setPassword("PASSWORD");
        record.setType(type);
        return record.encode();
    }

    /** The id of transaction number k of "a file of N": k times one hundred, sixteen digits. */
    static String id(int k) {
        return String.format("%016d", k * 100L);
    }

    /** The ids of the transactions numbered from first to last of "a file of N". */
    static List<String> ids(int first, int last) {
        List<String> ids = new ArrayList<>();
        for (int k = first; k <= last; k++) {
            ids.add(id(k));
        }
        return ids;
    }

    /** One record of the transaction file (TRAN-RECORD of CVTRA05Y). */
    static byte[] transaction(String id, String description, String amount, String originTimestamp) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription(description);
        record.setAmount(new BigDecimal(amount));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Seattle");
        record.setMerchantZip("98101");
        record.setCardNumber("4111000000000011");
        record.setOriginTimestamp(originTimestamp);
        record.setProcessingTimestamp("2023-12-01 02:00:00.000000");
        return record.encode();
    }

    /** Transaction number k of "a file of N". */
    static byte[] transaction(int k) {
        return transaction(id(k), "Transaction number " + k, amountStored(k),
                String.format("2023-11-%02d 10:15:30.000000", day(k)));
    }

    /** Transaction number k of "a file of N" stored under another id. */
    static byte[] transaction(String id, int k) {
        return transaction(id, "Transaction number " + k, amountStored(k),
                String.format("2023-11-%02d 10:15:30.000000", day(k)));
    }

    /**
     * The ids of "a file of 25 with blanks in front": the first begins with two blanks, the
     * second to the twelfth with one, the thirteenth to the twenty-fifth are those of "a file of
     * N". An id that begins with a blank lies before every id of digits in the key sequence of
     * the file, and two blanks lie before one. BLANK_LED.get(0) is the id of transaction 1.
     */
    static final List<String> BLANK_LED = List.of(
            "  00000000000001", " 000000000000200", " 000000000000300", " 000000000000400", " 000000000000500",
            " 000000000000600", " 000000000000700", " 000000000000800", " 000000000000900", " 000000000001000",
            " 000000000001100", " 000000000001200", "0000000000001300", "0000000000001400", "0000000000001500",
            "0000000000001600", "0000000000001700", "0000000000001800", "0000000000001900", "0000000000002000",
            "0000000000002100", "0000000000002200", "0000000000002300", "0000000000002400", "0000000000002500");

    /**
     * The users and "a file of 25 with blanks in front": the transactions of "a file of 25",
     * each with its date, description and amount, under the ids of {@link #BLANK_LED}.
     */
    static void fileWithBlanksInFrontOfIds(ScreenData data) {
        users(data);
        for (int k = 1; k <= 25; k++) {
            data.add(ScreenData.File.TRANSACT, transaction(BLANK_LED.get(k - 1), k));
        }
    }

    private static int day(int k) {
        return (k - 1) % 30 + 1;
    }

    private static String amountStored(int k) {
        return (k % 2 == 0 ? "-" : "") + k + "." + String.format("%02d", k % 100);
    }

    /** What TDATEnn shows for transaction number k of "a file of N". */
    static String dateShown(int k) {
        return String.format("11/%02d/23", day(k));
    }

    /** What TAMTnnn shows for transaction number k of "a file of N". */
    static String amountShown(int k) {
        return (k % 2 == 0 ? "-" : "+") + String.format("%08d.%02d", k, k % 100);
    }

    /** The users every test starts with: two regular users, an administrator, two of other types. */
    static void users(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "A"));
        data.add(ScreenData.File.USRSEC, user("USER0001", "U"));
        data.add(ScreenData.File.USRSEC, user("USER0002", "U"));
        data.add(ScreenData.File.USRSEC, user("TYPEX001", "X"));
        data.add(ScreenData.File.USRSEC, user("TYPEBLNK", " "));
    }

    /** The users and "a file of N": transactions number 1 to n. */
    static void fileOf(ScreenData data, int n) {
        users(data);
        for (int k = 1; k <= n; k++) {
            data.add(ScreenData.File.TRANSACT, transaction(k));
        }
    }

    /** The sample files as shipped; the users of {@link #users} that the sample does not have are added. */
    static void sampleFile(ScreenData data) {
        SampleData.load(data);
        data.add(ScreenData.File.USRSEC, user("TYPEX001", "X"));
        data.add(ScreenData.File.USRSEC, user("TYPEBLNK", " "));
    }

    /** Every test starts on the sample files unless it writes its own. */
    @Override
    protected void seed(ScreenData data) {
        sampleFile(data);
    }

    // ------------------------------------------------------------------ the way to the list

    /** Signs on at the sign-on screen with the password every user has. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs on as USER0001 and takes option 6 of the main menu. */
    static void openList(ScreenTestContext screen) {
        openListAs(screen, "USER0001");
    }

    /** Signs on as the given user, who is taken to the main menu, and takes option 6 there. */
    static void openListAs(ScreenTestContext screen, String userId) {
        signOn(screen, userId);
        screen.assertScreenId("COMEN01C");
        screen.fillIn("OPTION", "06");
        screen.pressEnter();
    }

    /** Types a search id and presses Enter. */
    static void search(ScreenTestContext screen, String transactionId) {
        screen.fillIn("TRNIDIN", transactionId);
        screen.pressEnter();
    }

    /** Types a character into the selection field of a row. */
    static void mark(ScreenTestContext screen, int row, String character) {
        screen.fillIn(sel(row), character);
    }

    static String sel(int row) {
        return String.format("SEL%04d", row);
    }

    // ------------------------------------------------------------------ what a page shows

    /** What a field shows, without the blanks around it. */
    static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').strip(), "field " + field);
    }

    /**
     * Whether the screen under test is the original's terminal and not the Java's page. The two
     * are read differently in one respect: a field of a terminal is read with the blanks in
     * front of its value, a field of the page without them. The difference is none of the
     * program: the comparison of what the two runs show keeps the blanks in front of every
     * field that can be typed into, and Cotrn00cWebTest asserts the value of the input as the
     * page carries it.
     */
    static boolean onATerminal(ScreenTestContext screen) {
        return screen.getTarget() == Target.LEGACY;
    }

    /** What a field that can be typed into shows, leading blanks included. */
    static void showsAsTyped(ScreenTestContext screen, String field, String expected) {
        if (onATerminal(screen)) {
            assertEquals(expected, screen.readField(field).replace('\0', ' ').stripTrailing(), "field " + field);
        } else {
            // the page is read without the blanks in front of the value; that the page carries them
            // is held by the comparison of the two runs, and asserted for the search field of the
            // list by Cotrn00cWebTest#aRefusedSearchKeepsItsLeadingBlank
            assertEquals(expected.stripLeading(), screen.readField(field).replace('\0', ' ').stripTrailing(),
                    "field " + field);
        }
    }

    /**
     * The list page as every send of it looks, its rows apart: the header of
     * POPULATE-HEADER-INFO, the page number, the search field, the whole message line, the
     * eleven fields that can be typed into and the 48 that cannot.
     *
     * @param page the whole of PAGENUM, empty for none
     * @param search what TRNIDIN shows, empty for nothing
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertList(ScreenTestContext screen, String page, String search, String message) {
        assertListAt(screen, "01/15/24", "08:30:00", page, search, message);
    }

    /** The list page sent at another moment than the usual one: as {@link #assertList}, with the header's date and time. */
    static void assertListAt(ScreenTestContext screen, String date, String time, String page, String search,
            String message) {
        screen.assertScreenId("COTRN00C");
        shows(screen, "TRNNAME", "CT00");
        shows(screen, "PGMNAME", "COTRN00C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        shows(screen, "PAGENUM", page);
        showsAsTyped(screen, "TRNIDIN", search);
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        assertProtection(screen);
    }

    /** TRNIDIN and the ten selection fields can be typed into; no other field of the map can. */
    static void assertProtection(ScreenTestContext screen) {
        for (String field : INPUT_FIELDS) {
            screen.assertEditable(field);
        }
        for (String field : List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENUM",
                "ERRMSG")) {
            screen.assertNotEditable(field);
        }
        for (int row = 1; row <= 10; row++) {
            screen.assertNotEditable(String.format("TRNID%02d", row));
            screen.assertNotEditable(String.format("TDATE%02d", row));
            screen.assertNotEditable(String.format("TDESC%02d", row));
            screen.assertNotEditable(String.format("TAMT%03d", row));
        }
    }

    /** The four fields of one row. */
    static void assertRow(ScreenTestContext screen, int row, String id, String date, String description,
            String amount) {
        shows(screen, String.format("TRNID%02d", row), id);
        shows(screen, String.format("TDATE%02d", row), date);
        shows(screen, String.format("TDESC%02d", row), description);
        shows(screen, String.format("TAMT%03d", row), amount);
    }

    /** A row that shows no transaction: all four fields blank. */
    static void assertBlankRow(ScreenTestContext screen, int row) {
        assertRow(screen, row, "", "", "", "");
    }

    /**
     * The ids the rows show from row 1 down; every row below them shows no transaction in any
     * of its four fields.
     */
    static void assertIds(ScreenTestContext screen, List<String> ids) {
        assertTrue(ids.size() <= 10, "a page has ten rows");
        for (int row = 1; row <= ids.size(); row++) {
            shows(screen, String.format("TRNID%02d", row), ids.get(row - 1));
        }
        for (int row = ids.size() + 1; row <= 10; row++) {
            assertBlankRow(screen, row);
        }
    }

    /** Rows of the sample file: records first to last (counted from 1) in rows 1 and down, blank rows below. */
    static void assertSampleRecords(ScreenTestContext screen, int first, int last) {
        assertIds(screen, SAMPLE.subList(first - 1, last));
        for (int row = 1; row <= last - first + 1; row++) {
            shows(screen, String.format("TDATE%02d", row), "06/10/22");
        }
    }

    /**
     * Rows of "a file of N": transactions number first to last in rows 1 and down, each with its
     * date, description and amount, and blank rows below.
     */
    static void assertTransactions(ScreenTestContext screen, int first, int last) {
        assertTransactionsFromRow(screen, 1, first, last);
    }

    /**
     * Rows of "a file of N" on a page whose upper rows are blank: rows above firstRow show no
     * transaction, the rows from firstRow down show transactions number first to last, the rows
     * below those show none.
     */
    static void assertTransactionsFromRow(ScreenTestContext screen, int firstRow, int first, int last) {
        for (int row = 1; row < firstRow; row++) {
            assertBlankRow(screen, row);
        }
        int row = firstRow;
        for (int k = first; k <= last; k++, row++) {
            assertRow(screen, row, id(k), dateShown(k), "Transaction number " + k, amountShown(k));
        }
        for (; row <= 10; row++) {
            assertBlankRow(screen, row);
        }
    }

    /**
     * Rows of "a file of 25 with blanks in front": transactions number first to last in rows 1
     * and down, each with its date, description and amount, and blank rows below. An id is
     * compared here from its first character that is no blank.
     */
    static void assertBlankLedTransactions(ScreenTestContext screen, int first, int last) {
        int row = 1;
        for (int k = first; k <= last; k++, row++) {
            assertRow(screen, row, BLANK_LED.get(k - 1).strip(), dateShown(k), "Transaction number " + k,
                    amountShown(k));
        }
        for (; row <= 10; row++) {
            assertBlankRow(screen, row);
        }
    }

    /** No selection field holds a character. */
    static void assertNoMarks(ScreenTestContext screen) {
        assertMarks(screen, "          ");
    }

    /**
     * What the ten selection fields show, as one string of ten characters: position n is the
     * character in SEL000n, a blank for none.
     */
    static void assertMarks(ScreenTestContext screen, String marks) {
        assertEquals(10, marks.length(), "one character per row");
        for (int row = 1; row <= 10; row++) {
            shows(screen, sel(row), marks.substring(row - 1, row).strip());
        }
    }

    /** The first page of the sample file as an arrival from the menu shows it: records 1 to 10, no message. */
    static void assertFirstSamplePage(ScreenTestContext screen) {
        assertList(screen, "00000001", "", "");
        assertSampleRecords(screen, 1, 10);
        assertNoMarks(screen);
    }

    // ------------------------------------------------------------------ the screens around the list

    /** The main menu (COMEN01C, transaction CM00) as an arrival shows it: nothing in OPTION, no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "PGMNAME", "COMEN01C");
        shows(screen, "OPTN001", "01. Account View");
        shows(screen, "OPTN006", "06. Transaction List");
        shows(screen, "OPTN011", "11. Pending Authorization View");
        shows(screen, "OPTION", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** The sign-on screen (COSGN00C, transaction CC00) with nobody signed on and the given message. */
    static void assertSignOnScreen(ScreenTestContext screen, String message) {
        screen.assertScreenId("COSGN00C");
        shows(screen, "TRNNAME", "CC00");
        shows(screen, "PGMNAME", "COSGN00C");
        shows(screen, "USERID", "");
        shows(screen, "ERRMSG", message);
        screen.assertEditable("USERID");
        screen.assertEditable("PASSWD");
    }

    /**
     * The text the sign-on program leaves on an otherwise empty screen when F3 reaches it: no
     * map, so nothing of the sign-on screen, of the main menu or of the list is shown.
     */
    static void assertSignOffText(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
        assertTrue(lines.contains("Thank you for using CardDemo application..."),
                "the sign-off text is not shown as a line of its own: " + lines);
        for (String shown : List.of("COSGN00C", "CC00", "User ID", "Password", "COMEN01C", "Main Menu", "COTRN00C",
                "CT00", "List Transactions", "Search Tran ID")) {
            assertTrue(lines.stream().noneMatch(line -> line.contains(shown)), "'" + shown + "' is shown: " + lines);
        }
    }

    /**
     * The transaction view (COTRN01C, transaction CT01) showing one transaction: its search
     * field and its id field hold the id, and no message is shown.
     */
    static void assertViewShows(ScreenTestContext screen, String transactionId) {
        screen.assertScreenId("COTRN01C");
        shows(screen, "TRNNAME", "CT01");
        shows(screen, "PGMNAME", "COTRN01C");
        shows(screen, "TRNIDIN", transactionId);
        shows(screen, "TRNID", transactionId);
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
    }

    /** The transaction view as the main menu opens it: an empty form, no transaction, no message. */
    static void assertEmptyView(ScreenTestContext screen) {
        screen.assertScreenId("COTRN01C");
        shows(screen, "TRNNAME", "CT01");
        shows(screen, "TRNIDIN", "");
        shows(screen, "TRNID", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
    }

    /** The transaction view showing transaction number k of "a file of N", with that record's details. */
    static void assertViewShowsTransaction(ScreenTestContext screen, int k) {
        assertViewShows(screen, id(k));
        shows(screen, "CARDNUM", "4111000000000011");
        shows(screen, "TDESC", "Transaction number " + k);
        shows(screen, "TRNAMT", amountShown(k));
    }

    // ------------------------------------------------------------------ the file between two keys

    /** Deletes transactions from under the running application, as another user's work would. */
    static void deleteTransactions(List<String> transactionIds) {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            file.openIO("TRANSACT");
            for (String transactionId : transactionIds) {
                byte[] key = transactionId.getBytes(StandardCharsets.ISO_8859_1);
                file.readAt(key);
                file.delete(key);
            }
        } catch (Exception e) {
            throw new IllegalStateException("could not delete transactions " + transactionIds, e);
        }
    }

    /** Adds a transaction under the running application, as another user's work would. */
    static void addTransaction(byte[] record) {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            file.openIO("TRANSACT");
            file.write(record);
        } catch (Exception e) {
            throw new IllegalStateException("could not add a transaction", e);
        }
    }

    /**
     * Takes the transaction file away from under the running application, as a file that is
     * closed or not there: a browse of it then answers with a condition that is neither normal
     * nor "not found". The fixture of the next test puts the file back.
     */
    static void removeTransactionFile() {
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            admin.deleteCluster("TRANSACT");
        } catch (Exception e) {
            throw new IllegalStateException("could not remove the transaction file", e);
        }
    }

    /** The transaction file of a directory of data files, byte for byte as it is now. */
    static byte[] transactionFile(Path dir) {
        try {
            return Files.readAllBytes(ScreenData.File.TRANSACT.in(dir));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The transaction file under the running application, byte for byte as it is now. */
    static byte[] transactionFile() {
        return transactionFile(dataDir());
    }

    /** Puts the transaction file back as {@link #transactionFile(Path)} gave it. */
    static void restoreTransactionFile(Path dir, byte[] intact) {
        try {
            Files.write(ScreenData.File.TRANSACT.in(dir), intact);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Puts the transaction file under the running application back as {@link #transactionFile()} gave it. */
    static void restoreTransactionFile(byte[] intact) {
        restoreTransactionFile(dataDir(), intact);
    }

    private static final int BLOCK_SIZE = 4096;

    /**
     * Damages "a file of N" so that a run of consecutive transactions can no longer be read
     * while those before and behind them can: the block of the file that holds their records is
     * overwritten with zeros, as a block of a data set that has become unreadable. A browse
     * then reads normally up to the damaged transactions and fails at the first of them with a
     * response that is neither normal nor the end of the file, and it cannot start on one of
     * them.
     *
     * <p>Which transactions share a block follows from the size of the records and the order
     * they were written in; the caller names the first and the last transaction of the block,
     * and the damage is refused when the file is laid out otherwise. The file as it was is
     * returned, to be put back with {@link #restoreTransactionFile(Path, byte[])} before the
     * test ends: the fixture of the next test cannot replace a damaged file.
     */
    static byte[] damageTransactions(Path dir, int first, int last) {
        byte[] intact = transactionFile(dir);
        int block = blockOf(intact, first);
        assertEquals(block, blockOf(intact, last), "transaction " + last + " is not in the block of " + first);
        assertTrue(block != blockOf(intact, first - 1), "the block of transaction " + first + " begins earlier");
        assertTrue(block != blockOf(intact, last + 1), "the block of transaction " + last + " ends later");
        byte[] damaged = intact.clone();
        Arrays.fill(damaged, block * BLOCK_SIZE, (block + 1) * BLOCK_SIZE, (byte) 0);
        restoreTransactionFile(dir, damaged);
        return intact;
    }

    /** Damages the transaction file under the running application ({@link #damageTransactions(Path, int, int)}). */
    static byte[] damageTransactions(int first, int last) {
        return damageTransactions(dataDir(), first, last);
    }

    /**
     * The block of the file that holds the record of transaction number k: the block of rows
     * (its first byte says so) one of whose rows has that transaction's id as its key. A row is
     * its length, its number, a short header and then the key and the record.
     */
    private static int blockOf(byte[] file, int k) {
        byte[] key = id(k).getBytes(StandardCharsets.ISO_8859_1);
        for (int block = 1; block < file.length / BLOCK_SIZE; block++) {
            int start = block * BLOCK_SIZE;
            if (file[start] != 0x0D) {
                continue;
            }
            int rows = twoBytes(file, start + 3);
            for (int row = 0; row < rows; row++) {
                int at = start + twoBytes(file, start + 8 + 2 * row);
                at = behindNumber(file, behindNumber(file, at));
                int data = at + (file[at] & 0x7F);
                if (Arrays.equals(file, data, data + key.length, key, 0, key.length)) {
                    return block;
                }
            }
        }
        throw new IllegalStateException("no record of transaction " + k + " in a block of rows of the file");
    }

    private static int twoBytes(byte[] file, int at) {
        return ((file[at] & 0xFF) << 8) | (file[at + 1] & 0xFF);
    }

    /** The position behind a number of variable length: each of its bytes but the last has the high bit set. */
    private static int behindNumber(byte[] file, int at) {
        int next = at;
        while ((file[next] & 0x80) != 0) {
            next++;
        }
        return next + 1;
    }
}
