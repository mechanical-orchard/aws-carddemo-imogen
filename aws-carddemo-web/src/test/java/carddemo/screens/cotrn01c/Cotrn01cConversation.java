package carddemo.screens.cotrn01c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.DualLegTest;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/**
 * What the tests of the transaction view (COTRN01C, map COTRN1A, transaction CT01) share: the
 * records on file, the four texts the program sends, and what one send of the screen looks
 * like as a whole.
 *
 * <p>The program sends the whole map with ERASE on every answer, builds the header anew each
 * time and moves no attribute, so {@link #assertView} asserts the header, the id field, the
 * whole message line and the protection of all 21 fields on every answer, and each test adds
 * either {@link #assertDetails} or {@link #assertNoDetails} for the thirteen fields of the
 * transaction.
 *
 * <p>Tests start on the sample file shipped with CardDemo (300 transactions, all dated 10 June
 * 2022) unless they write their own records.
 */
abstract class Cotrn01cConversation extends DualLegTest {

    /** CCDA-MSG-INVALID-KEY of CSMSG01Y, sent by the WHEN OTHER arm of the key dispatch. */
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";

    /** PROCESS-ENTER-KEY when the id field holds nothing or spaces. */
    static final String EMPTY_ID = "Tran ID can NOT be empty...";

    /** READ-TRANSACT-FILE when no record has the id. */
    static final String NOT_FOUND = "Transaction ID NOT found...";

    /** READ-TRANSACT-FILE on any other answer of the read. */
    static final String UNABLE_TO_LOOKUP = "Unable to lookup Transaction...";

    /** The thirteen fields of map COTRN1A that show the transaction. */
    static final List<String> DETAIL_FIELDS = List.of("TRNID", "CARDNUM", "TTYPCD", "TCATCD", "TRNSRC", "TDESC",
            "TRNAMT", "TORIGDT", "TPROCDT", "MID", "MNAME", "MCITY", "MZIP");

    /** The fields of the map that are protected in every state besides the thirteen. */
    static final List<String> HEADER_AND_MESSAGE_FIELDS =
            List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ERRMSG");

    /**
     * What the thirteen detail fields show for one transaction, each as the screen shows it.
     *
     * @param id TRNID
     * @param card CARDNUM
     * @param type TTYPCD
     * @param category TCATCD
     * @param source TRNSRC
     * @param description TDESC
     * @param amount TRNAMT
     * @param originDate TORIGDT
     * @param processingDate TPROCDT
     * @param merchantId MID
     * @param merchantName MNAME
     * @param merchantCity MCITY
     * @param merchantZip MZIP
     */
    record Details(String id, String card, String type, String category, String source, String description,
            String amount, String originDate, String processingDate, String merchantId, String merchantName,
            String merchantCity, String merchantZip) {

        /** The values in the order of {@link #DETAIL_FIELDS}. */
        List<String> values() {
            return List.of(id, card, type, category, source, description, amount, originDate, processingDate,
                    merchantId, merchantName, merchantCity, merchantZip);
        }

        Details withDescription(String shown) {
            return new Details(id, card, type, category, source, shown, amount, originDate, processingDate,
                    merchantId, merchantName, merchantCity, merchantZip);
        }

        Details withAmount(String shown) {
            return new Details(id, card, type, category, source, description, shown, originDate, processingDate,
                    merchantId, merchantName, merchantCity, merchantZip);
        }
    }

    /** The first record of the sample file. */
    static final Details RECORD_1 = new Details("0000000000683580", "4859452612877065", "01", "0001", "POS TERM",
            "Purchase at Abshire-Lowe", "+00000504.77", "2022-06-10", "", "800000000", "Abshire-Lowe",
            "North Enoshaven", "72112");

    /** The second record of the sample file: a return, with a negative amount. */
    static final Details RECORD_2 = new Details("0000000001774260", "0927987108636232", "03", "0001", "OPERATOR",
            "Return item at Nitzsche, Nicolas and Lowe", "-00000919.00", "2022-06-10", "", "800000000",
            "Nitzsche, Nicolas and Lowe", "Fidelshire", "53378");

    /** The third record of the sample file. */
    static final Details RECORD_3 = new Details("0000000006292564", "6009619150674526", "01", "0001", "POS TERM",
            "Purchase at Ernser, Roob and Gleason", "+00000067.88", "2022-06-10", "", "800000000",
            "Ernser, Roob and Gleason", "North Makenziemouth", "78487-7965");

    /** The fourteenth record of the sample file, the fourth row of the list's second page. */
    static final Details RECORD_14 = new Details("0000000032979555", "6509230362553816", "01", "0001", "POS TERM",
            "Purchase at Treutel-Leffler", "+00000029.44", "2022-06-10", "", "800000000", "Treutel-Leffler",
            "New Nicolette", "65014-0045");

    /**
     * The record of the sample file whose merchant name, 'Buckridge, Fisher and Schroeder', is
     * one character longer than the thirty the screen shows of it.
     */
    static final Details RECORD_WITH_A_LONG_NAME = new Details("0000000169879332", "6723000463207764", "01", "0001",
            "POS TERM", "Purchase at Buckridge, Fisher and Schroeder", "+00000256.00", "2022-06-10", "",
            "800000000", "Buckridge, Fisher and Schroede", "Port Kiraport", "29568");

    /** The last record of the sample file, the three-hundredth. */
    static final Details RECORD_300 = new Details("0000000996722787", "3260763612337560", "01", "0001", "POS TERM",
            "Purchase at Kilback LLC", "+00000603.22", "2022-06-10", "", "800000000", "Kilback LLC",
            "Cummeratamouth", "53200-7529");

    /** The first eleven transactions of the sample file, in key order: SAMPLE.get(0) is record 1. */
    static final List<String> SAMPLE = List.of(
            "0000000000683580", "0000000001774260", "0000000006292564", "0000000009101861", "0000000010142252",
            "0000000010229018", "0000000016259484", "0000000017874199", "0000000019065428", "0000000021711604",
            "0000000025430891");

    /** An id no record of the sample file has. */
    static final String NO_SUCH_ID = "0000000000000001";

    // ------------------------------------------------------------------ records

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

    /** The users of every fixture that is not the sample file: a regular user and an administrator. */
    static void users(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "A"));
        data.add(ScreenData.File.USRSEC, user("USER0001", "U"));
    }

    /**
     * A transaction record (TRAN-RECORD of CVTRA05Y) with the given id, description and amount
     * and the other fields of an ordinary purchase; {@link #purchaseShown} is what the screen
     * shows of them.
     */
    static TransactionRecord purchase(String id, String description, String amount) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("01");
        record.setCategoryCode("0005");
        record.setSource("POS TERM");
        record.setDescription(description);
        record.setAmount(new BigDecimal(amount));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Seattle");
        record.setMerchantZip("98101");
        record.setCardNumber("4111000000000011");
        record.setOriginTimestamp("2023-11-05 10:15:30.000000");
        record.setProcessingTimestamp("2023-12-01 02:00:00.000000");
        return record;
    }

    /** What the screen shows of a record made by {@link #purchase}, given its id, description and amount as shown. */
    static Details purchaseShown(String id, String description, String amount) {
        return new Details(id, "4111000000000011", "01", "0005", "POS TERM", description, amount, "2023-11-05",
                "2023-12-01", "800000001", "Harbour Books", "Seattle", "98101");
    }

    /** The id of transaction number k of "a file of N": k times one hundred, sixteen digits. */
    static String id(int k) {
        return String.format("%016d", k * 100L);
    }

    /** The users and "a file of N": the purchases number 1 to n, number k with the id {@link #id}, 'Transaction number k' and k.00. */
    static void fileOf(ScreenData data, int n) {
        users(data);
        for (int k = 1; k <= n; k++) {
            data.add(ScreenData.File.TRANSACT, purchase(id(k), "Transaction number " + k, k + ".00").encode());
        }
    }

    /** The sample files as shipped. */
    static void sampleFile(ScreenData data) {
        SampleData.load(data);
    }

    /** Every test starts on the sample files unless it writes its own. */
    @Override
    protected void seed(ScreenData data) {
        sampleFile(data);
    }

    // ------------------------------------------------------------------ the way to the view

    /** Signs on at the sign-on screen with the password every user has. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Takes option 7 of the main menu, "Transaction View". */
    static void chooseView(ScreenTestContext screen) {
        screen.fillIn("OPTION", "07");
        screen.pressEnter();
    }

    /** Takes option 6 of the main menu, "Transaction List". */
    static void chooseList(ScreenTestContext screen) {
        screen.fillIn("OPTION", "06");
        screen.pressEnter();
    }

    /** Signs on as USER0001 and takes option 7 of the main menu: the view as the menu opens it. */
    static void openView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        chooseView(screen);
    }

    /** Signs on as USER0001 and takes option 6 of the main menu: the first page of the transaction list. */
    static void openList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        chooseList(screen);
    }

    /** Marks a row of the list with 'S' and presses Enter: the view as the list opens it. */
    static void select(ScreenTestContext screen, int row) {
        screen.fillIn(String.format("SEL%04d", row), "S");
        screen.pressEnter();
    }

    /** Signs on as USER0001, opens the list and selects a row of its first page. */
    static void openViewFromList(ScreenTestContext screen, int row) {
        openList(screen);
        screen.assertScreenId("COTRN00C");
        select(screen, row);
    }

    /** Types a transaction id into the id field and presses Enter. */
    static void fetch(ScreenTestContext screen, String transactionId) {
        screen.fillIn("TRNIDIN", transactionId);
        screen.pressEnter();
    }

    // ------------------------------------------------------------------ what the view shows

    /**
     * What a field shows, without the blanks around it. Where a value stands in its field, with
     * blanks in front of it, is not read here: for the id field the comparison of what the two
     * sides show keeps the blanks in front, and Cotrn01cWebTest asserts them on the page for
     * the id field and for the detail fields.
     */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /**
     * The view as every send of it looks, the thirteen detail fields apart: transaction CT01
     * and program COTRN01C in the header with the two titles, the date and the time, what the
     * id field shows, the whole message line, and the protection of all 21 fields.
     *
     * @param idField what TRNIDIN shows, empty for nothing; asserted without the blanks around it
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertView(ScreenTestContext screen, String idField, String message) {
        assertViewAt(screen, "01/15/24", "08:30:00", idField, message);
    }

    /** The view sent at another moment than the usual one: as {@link #assertView}, with the header's date and time. */
    static void assertViewAt(ScreenTestContext screen, String date, String time, String idField, String message) {
        screen.assertScreenId("COTRN01C");
        assertEquals("CT01", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COTRN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
        assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
        assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
        assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
        assertEquals(idField.strip(), shown(screen, "TRNIDIN"), "TRNIDIN");
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        assertProtection(screen);
    }

    /** The id field can be typed into; no other field of the map can. */
    static void assertProtection(ScreenTestContext screen) {
        screen.assertEditable("TRNIDIN");
        for (String field : HEADER_AND_MESSAGE_FIELDS) {
            screen.assertNotEditable(field);
        }
        for (String field : DETAIL_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The thirteen detail fields show the transaction. */
    static void assertDetails(ScreenTestContext screen, Details transaction) {
        List<String> values = transaction.values();
        for (int i = 0; i < DETAIL_FIELDS.size(); i++) {
            assertEquals(values.get(i), shown(screen, DETAIL_FIELDS.get(i)), DETAIL_FIELDS.get(i));
        }
    }

    /** The thirteen detail fields show nothing. */
    static void assertNoDetails(ScreenTestContext screen) {
        for (String field : DETAIL_FIELDS) {
            assertEquals("", shown(screen, field), field);
        }
    }

    /** The view with nothing in it: no id, no transaction, no message. */
    static void assertEmptyView(ScreenTestContext screen) {
        assertView(screen, "", "");
        assertNoDetails(screen);
    }

    /** The view showing a transaction: its id in the id field, its thirteen fields, no message. */
    static void assertShows(ScreenTestContext screen, Details transaction) {
        assertView(screen, transaction.id(), "");
        assertDetails(screen, transaction);
    }

    /** The view with a message: what the id field shows, the message, and no transaction. */
    static void assertRefused(ScreenTestContext screen, String idField, String message) {
        assertView(screen, idField, message);
        assertNoDetails(screen);
    }

    // ------------------------------------------------------------------ the screens around the view

    /** The main menu (COMEN01C, transaction CM00) as an arrival shows it: nothing in OPTION, no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("01. Account View", shown(screen, "OPTN001"), "OPTN001");
        assertEquals("07. Transaction View", shown(screen, "OPTN007"), "OPTN007");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** The sign-on screen (COSGN00C, transaction CC00) with nobody signed on and the given message. */
    static void assertSignOnScreen(ScreenTestContext screen, String message) {
        screen.assertScreenId("COSGN00C");
        assertEquals("CC00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COSGN00C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("", shown(screen, "USERID"), "USERID");
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertEditable("USERID");
        screen.assertEditable("PASSWD");
    }

    /**
     * The text the sign-on program leaves on an otherwise empty screen when F3 reaches it: no
     * map, so nothing of the sign-on screen, of the main menu or of the view is shown.
     */
    static void assertSignOffText(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
        assertTrue(lines.contains("Thank you for using CardDemo application..."),
                "the sign-off text is not shown as a line of its own: " + lines);
        for (String text : List.of("COSGN00C", "CC00", "User ID", "Password", "COMEN01C", "Main Menu", "COTRN01C",
                "CT01", "View Transaction", "Enter Tran ID")) {
            assertTrue(lines.stream().noneMatch(line -> line.contains(text)), "'" + text + "' is shown: " + lines);
        }
    }

    /**
     * A page of the transaction list (COTRN00C, transaction CT00): its page number, an empty
     * search field, the whole message line, the ids of the ten rows from the first row down
     * with blank rows below them, and no row marked.
     */
    static void assertList(ScreenTestContext screen, String page, String message, List<String> ids) {
        screen.assertScreenId("COTRN00C");
        assertEquals("CT00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COTRN00C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals(page, shown(screen, "PAGENUM"), "PAGENUM");
        assertEquals("", shown(screen, "TRNIDIN"), "TRNIDIN of the list");
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        assertTrue(ids.size() <= 10, "a page has ten rows");
        for (int row = 1; row <= 10; row++) {
            assertEquals(row <= ids.size() ? ids.get(row - 1) : "", shown(screen, String.format("TRNID%02d", row)),
                    "id of row " + row);
            assertEquals("", shown(screen, String.format("SEL%04d", row)), "mark of row " + row);
        }
    }

    /** The first page of the sample file as the list shows it when no record is skipped: records 1 to 10. */
    static void assertListFromTheFirstRecord(ScreenTestContext screen) {
        assertList(screen, "00000001", "", SAMPLE.subList(0, 10));
    }

    /** The first page of the sample file as the list shows it after reading one record without showing it: records 2 to 11. */
    static void assertListFromTheSecondRecord(ScreenTestContext screen) {
        assertList(screen, "00000001", "", SAMPLE.subList(1, 11));
    }

    // ------------------------------------------------------------------ the file between two keys

    private static byte[] key(String transactionId) {
        return String.format("%-16s", transactionId).getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Rewrites a transaction from under the running application, as another user's work would. */
    static void rewriteTransaction(TransactionRecord record) {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            file.openIO("TRANSACT");
            file.readAt(key(record.getId()));
            file.rewrite(record.encode());
        } catch (Exception e) {
            throw new IllegalStateException("could not rewrite transaction " + record.getId(), e);
        }
    }

    /** Deletes a transaction from under the running application, as another user's work would. */
    static void deleteTransaction(String transactionId) {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            file.openIO("TRANSACT");
            file.readAt(key(transactionId));
            file.delete(key(transactionId));
        } catch (Exception e) {
            throw new IllegalStateException("could not delete transaction " + transactionId, e);
        }
    }

    /** Adds a transaction under the running application, as another user's work would. */
    static void addTransaction(TransactionRecord record) {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            file.openIO("TRANSACT");
            file.write(record.encode());
        } catch (Exception e) {
            throw new IllegalStateException("could not add transaction " + record.getId(), e);
        }
    }

    /** The transaction file under the running application, byte for byte as it is now. */
    static byte[] transactionFile() {
        try {
            return Files.readAllBytes(ScreenData.File.TRANSACT.in(dataDir()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Takes the transaction file away from under the running application, as a file that is
     * closed or not there: a read of it then answers with a condition that is neither normal
     * nor "not found". The file as it was is returned, to be put back with {@link
     * #restoreTransactionFile}; the fixture of the next test replaces it in any case.
     */
    static byte[] removeTransactionFile() {
        byte[] intact = transactionFile();
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.TRANSACT.in(dataDir()).toString())) {
            admin.deleteCluster("TRANSACT");
        } catch (Exception e) {
            throw new IllegalStateException("could not remove the transaction file", e);
        }
        return intact;
    }

    /** Puts the transaction file back as {@link #removeTransactionFile} found it. */
    static void restoreTransactionFile(byte[] intact) {
        try {
            Files.write(ScreenData.File.TRANSACT.in(dataDir()), intact);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Every record of the six data files as it is now, by file and by key. */
    static Map<String, Map<String, String>> recordsOnFile() {
        Map<String, Map<String, String>> files = DataDump.of(dataDir());
        assertTrue(files.keySet().containsAll(List.of("USRSEC", "ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "TRANSACT")),
                "the six data files are there: " + files.keySet());
        return files;
    }
}
