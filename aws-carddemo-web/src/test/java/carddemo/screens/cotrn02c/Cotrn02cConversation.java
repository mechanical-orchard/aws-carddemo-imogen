package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.DualLegTest;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.TransactionRecord;
import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * What the tests of Transaction Add (COTRN02C, map COTRN2A, transaction CT02) share: the
 * records on file, the texts the program sends, the way to the form, what one send of the form
 * looks like as a whole, and how the record an add writes is read back.
 *
 * <p>The files are those shipped with CardDemo: 50 accounts, each with one card in the
 * cross-reference, and 300 transactions whose highest id is 0000000996722787, so the first add
 * of a test gets the id 0000000996722788. Account 00000000001 has card 9680294154603697,
 * account 00000000002 card 0923877193247330. No sample transaction has a processing timestamp.
 *
 * <p>The program moves no attribute but the color of the message and builds the header anew on
 * every send, so {@link Shown#on} asserts all twenty-one fields each time: the six of the
 * header, the fourteen that can be typed into, each with what it holds, and the message line.
 */
abstract class Cotrn02cConversation extends DualLegTest {

    // ------------------------------------------------------------------ the texts the program sends

    /** VALIDATE-INPUT-KEY-FIELDS, neither an account number nor a card number. */
    static final String NO_ACCOUNT_AND_NO_CARD = "Account or Card Number must be entered...";

    /** VALIDATE-INPUT-KEY-FIELDS, an account number that is not eleven digits. */
    static final String ACCOUNT_NOT_NUMERIC = "Account ID must be Numeric...";

    /** VALIDATE-INPUT-KEY-FIELDS, a card number that is not sixteen digits. */
    static final String CARD_NOT_NUMERIC = "Card Number must be Numeric...";

    /** READ-CXACAIX-FILE, no cross-reference has the account number. */
    static final String ACCOUNT_NOT_FOUND = "Account ID NOT found...";

    /** READ-CXACAIX-FILE, any other response. */
    static final String ACCOUNT_LOOKUP_FAILED = "Unable to lookup Acct in XREF AIX file...";

    /** READ-CCXREF-FILE, no cross-reference has the card number. */
    static final String CARD_NOT_FOUND = "Card Number NOT found...";

    /** READ-CCXREF-FILE, any other response. */
    static final String CARD_LOOKUP_FAILED = "Unable to lookup Card # in XREF file...";

    static final String TYPE_EMPTY = "Type CD can NOT be empty...";
    static final String CATEGORY_EMPTY = "Category CD can NOT be empty...";
    static final String SOURCE_EMPTY = "Source can NOT be empty...";
    static final String DESCRIPTION_EMPTY = "Description can NOT be empty...";
    static final String AMOUNT_EMPTY = "Amount can NOT be empty...";
    static final String ORIG_DATE_EMPTY = "Orig Date can NOT be empty...";
    static final String PROC_DATE_EMPTY = "Proc Date can NOT be empty...";
    static final String MERCHANT_ID_EMPTY = "Merchant ID can NOT be empty...";
    static final String MERCHANT_NAME_EMPTY = "Merchant Name can NOT be empty...";
    static final String MERCHANT_CITY_EMPTY = "Merchant City can NOT be empty...";
    static final String MERCHANT_ZIP_EMPTY = "Merchant Zip can NOT be empty...";

    static final String TYPE_NOT_NUMERIC = "Type CD must be Numeric...";
    static final String CATEGORY_NOT_NUMERIC = "Category CD must be Numeric...";
    static final String AMOUNT_FORMAT = "Amount should be in format -99999999.99";
    static final String ORIG_DATE_FORMAT = "Orig Date should be in format YYYY-MM-DD";
    static final String PROC_DATE_FORMAT = "Proc Date should be in format YYYY-MM-DD";
    static final String ORIG_DATE_INVALID = "Orig Date - Not a valid date...";
    static final String PROC_DATE_INVALID = "Proc Date - Not a valid date...";
    static final String MERCHANT_ID_NOT_NUMERIC = "Merchant ID must be Numeric...";

    /** PROCESS-ENTER-KEY, a confirmation that is blank, N or n. */
    static final String CONFIRM_REQUEST = "Confirm to add this transaction...";

    /** PROCESS-ENTER-KEY, a confirmation that is not Y, y, N, n or blank. */
    static final String INVALID_CONFIRMATION = "Invalid value. Valid values are (Y/N)...";

    /** MAIN-PARA, a key that is not Enter, F3, F4 or F5 (CCDA-MSG-INVALID-KEY of CSMSG01Y). */
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";

    /** STARTBR-TRANSACT-FILE and READPREV-TRANSACT-FILE, any response the program does not name. */
    static final String TRANSACTION_LOOKUP_FAILED = "Unable to lookup Transaction...";

    /** WRITE-TRANSACT-FILE, a record with the new id is on file already. */
    static final String ID_ALREADY_EXISTS = "Tran ID already exist...";

    /** WRITE-TRANSACT-FILE, any other response. */
    static final String UNABLE_TO_ADD = "Unable to Add Transaction...";

    /** What the sign-on program says when Enter is pressed with no user id. */
    static final String ENTER_USER_ID = "Please enter User ID ...";

    /** The highest transaction id of the sample file. */
    static final String HIGHEST_SAMPLE_ID = "0000000996722787";

    /** The id the first add of a test gets: one more than the highest id of the sample file. */
    static final String FIRST_NEW_ID = "0000000996722788";

    static final String SECOND_NEW_ID = "0000000996722789";

    static final String ACCOUNT_1 = "00000000001";
    static final String CARD_1 = "9680294154603697";
    static final String ACCOUNT_2 = "00000000002";
    static final String CARD_2 = "0923877193247330";

    /** An account number of eleven digits that no cross-reference has. */
    static final String NO_SUCH_ACCOUNT = "99999999999";

    /** A card number of sixteen digits that no cross-reference has. */
    static final String NO_SUCH_CARD = "1111111111111111";

    /** The two fields that name the account or the card of the transaction. */
    static final List<String> KEY_FIELDS = List.of("ACTIDIN", "CARDNIN");

    /** The eleven fields of the transaction, in the order VALIDATE-INPUT-DATA-FIELDS judges them. */
    static final List<String> DATA_FIELDS = List.of("TTYPCD", "TCATCD", "TRNSRC", "TDESC", "TRNAMT", "TORIGDT",
            "TPROCDT", "MID", "MNAME", "MCITY", "MZIP");

    /** The fourteen fields of map COTRN2A that are UNPROT, in the order of the map. */
    static final List<String> TYPED_FIELDS = List.of("ACTIDIN", "CARDNIN", "TTYPCD", "TCATCD", "TRNSRC", "TDESC",
            "TRNAMT", "TORIGDT", "TPROCDT", "MID", "MNAME", "MCITY", "MZIP", "CONFIRM");

    /** The seven fields of map COTRN2A that are ASKIP: header and message line. */
    static final List<String> PROTECTED_FIELDS =
            List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ERRMSG");

    /** The message of an add: two blanks between its sentences, the sixteen characters of the id, a period. */
    static String added(String id) {
        return "Transaction added successfully.  Your Tran ID is " + id + ".";
    }

    // ------------------------------------------------------------------ the records on file

    /** The sample files of CardDemo. */
    @Override
    protected void seed(ScreenData data) {
        SampleData.load(data);
    }

    /** One record of the cross-reference file (CARD-XREF-RECORD of CVACT03Y). */
    static byte[] crossReference(String cardNumber, String customerId, String accountId) {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber(cardNumber);
        record.setCustomerId(customerId);
        record.setAccountId(accountId);
        return record.encode();
    }

    /**
     * A transaction that passes every test of the form when it is copied: type 03, category
     * 0005, an amount of -50.00, both timestamps with a time of day as the bill payment writes
     * them, card 4111000000000011.
     */
    static TransactionRecord transaction(String id) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("03");
        record.setCategoryCode("0005");
        record.setSource("OPERATOR");
        record.setDescription("Refund at Harbour Books");
        record.setAmount(new BigDecimal("-50.00"));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Tacoma");
        record.setMerchantZip("98402-1234");
        record.setCardNumber("4111000000000011");
        record.setOriginTimestamp("2022-06-10 19:27:53.000000");
        record.setProcessingTimestamp("2022-06-11 02:00:00.000000");
        return record;
    }

    /** The sample files with more transactions. */
    protected final void withTransactions(TransactionRecord... more) {
        byte[][] records = new byte[more.length][];
        for (int i = 0; i < more.length; i++) {
            records[i] = more[i].encode();
        }
        withTransactionRecords(records);
    }

    /** The sample files with more transactions, each given as the bytes of its record. */
    protected final void withTransactionRecords(byte[]... more) {
        reseed(data -> {
            SampleData.load(data);
            for (byte[] record : more) {
                data.add(ScreenData.File.TRANSACT, record);
            }
        });
    }

    // ------------------------------------------------------------------ records read back and changed

    private static Path file(ScreenData.File file) {
        return file.in(dataDir());
    }

    /** The file the original reads cross-references by account from: the alternate index CXACAIX as a file of its own. */
    private static Path crossReferencesByAccount() {
        return dataDir().resolve("cxacaix.sqlite");
    }

    private static byte[] key(String key) {
        return key.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Every record of every data file as it is now, by file and by key in hexadecimal. */
    static Map<String, Map<String, String>> allRecords() {
        return DataDump.of(dataDir());
    }

    /** A record as the file holds it now, one character for each byte, or null when no record has the key. */
    static String stored(ScreenData.File file, String key) {
        String hex = allRecords().getOrDefault(file.name(), Map.of()).get(HexFormat.of().formatHex(key(key)));
        return hex == null ? null : new String(HexFormat.of().parseHex(hex), StandardCharsets.ISO_8859_1);
    }

    /** How many transactions are on file now. */
    static int transactions() {
        return allRecords().getOrDefault("TRANSACT", Map.of()).size();
    }

    /** Asserts that the transaction file is the sample file: its 300 records and no other. */
    static void assertNothingAdded() {
        assertEquals(300, transactions(), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "a transaction was written");
    }

    /**
     * What an add writes besides the amount (ADD-TRANSACTION 450-465): the id, the type, the
     * category, the source, the description, the merchant's id, name, city and ZIP, the card
     * and the two timestamps, each character field at its full length.
     */
    static final class Written {
        private final Map<String, String> fields = new LinkedHashMap<>();
        private String amountDigits = "0000001234";
        private String unusedEnd = " ".repeat(20);

        private Written() {
            fields.put("TTYPCD", "01");
            fields.put("TCATCD", "0001");
            fields.put("TRNSRC", "POS TERM");
            fields.put("TDESC", "Test purchase");
            fields.put("MID", "123456789");
            fields.put("MNAME", "Test Merchant");
            fields.put("MCITY", "Seattle");
            fields.put("MZIP", "98101");
            fields.put("CARDNIN", CARD_1);
            fields.put("TORIGDT", "2024-01-15");
            fields.put("TPROCDT", "2024-01-16");
        }

        /** What one field of the form put into the record; CARDNIN for the card. */
        Written with(String field, String value) {
            assertTrue(fields.containsKey(field), field + " is no field of the record");
            fields.put(field, value);
            return this;
        }

        /**
         * The first ten of the eleven digits of TRAN-AMT, bytes 132 to 141. The last byte holds
         * the last digit together with the sign; the tests read it back through the form, with
         * F5, and Cotrn02cWebTest asserts the byte itself.
         */
        Written amountDigits(String firstTenDigits) {
            amountDigits = firstTenDigits;
            return this;
        }

        /**
         * Bytes 330 to 349, to which the program moves nothing: those of the record read
         * backward; null where no record was read and the bytes are whatever storage held.
         */
        Written unusedEnd(String twentyCharacters) {
            unusedEnd = twentyCharacters;
            return this;
        }

        /** Asserts that the transaction file holds a record under this id with these fields. */
        void under(String id) {
            String record = stored(ScreenData.File.TRANSACT, id);
            assertNotNull(record, "transaction " + id + " is not on file");
            assertEquals(350, record.length(), "length of the transaction record");
            assertEquals(id, record.substring(0, 16), "TRAN-ID");
            assertEquals(padded(fields.get("TTYPCD"), 2), record.substring(16, 18), "TRAN-TYPE-CD");
            assertEquals(padded(fields.get("TCATCD"), 4), record.substring(18, 22), "TRAN-CAT-CD");
            assertEquals(padded(fields.get("TRNSRC"), 10), record.substring(22, 32), "TRAN-SOURCE");
            assertEquals(padded(fields.get("TDESC"), 100), record.substring(32, 132), "TRAN-DESC");
            assertEquals(amountDigits, record.substring(132, 142), "the first ten digits of TRAN-AMT");
            assertEquals(padded(fields.get("MID"), 9), record.substring(143, 152), "TRAN-MERCHANT-ID");
            assertEquals(padded(fields.get("MNAME"), 50), record.substring(152, 202), "TRAN-MERCHANT-NAME");
            assertEquals(padded(fields.get("MCITY"), 50), record.substring(202, 252), "TRAN-MERCHANT-CITY");
            assertEquals(padded(fields.get("MZIP"), 10), record.substring(252, 262), "TRAN-MERCHANT-ZIP");
            assertEquals(fields.get("CARDNIN"), record.substring(262, 278), "TRAN-CARD-NUM");
            assertEquals(padded(fields.get("TORIGDT"), 26), record.substring(278, 304), "TRAN-ORIG-TS");
            assertEquals(padded(fields.get("TPROCDT"), 26), record.substring(304, 330), "TRAN-PROC-TS");
            if (unusedEnd != null) {
                assertEquals(unusedEnd, record.substring(330), "bytes 330 to 349");
            }
        }
    }

    /** The record of the complete form these tests type, for card 9680294154603697. */
    static Written written() {
        return new Written();
    }

    private static String padded(String text, int length) {
        return text + " ".repeat(length - text.length());
    }

    /**
     * Asserts that nothing on file changed but the transactions added under these ids: every
     * other transaction and every record of the five other files is as it was.
     */
    static void assertOnlyAdded(Map<String, Map<String, String>> before, String... newIds) {
        Map<String, Map<String, String>> after = allRecords();
        Map<String, String> transactionsBeside = new LinkedHashMap<>(after.get("TRANSACT"));
        for (String id : newIds) {
            assertNotNull(transactionsBeside.remove(HexFormat.of().formatHex(key(id))),
                    "transaction " + id + " is not on file");
        }
        assertEquals(before.get("TRANSACT"), transactionsBeside, "the transactions that were on file before");
        for (String other : List.of("ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "USRSEC")) {
            assertEquals(before.get(other), after.get(other), other);
        }
    }

    /** Asserts that every record of every file is as it was. */
    static void assertNothingWritten(Map<String, Map<String, String>> before) {
        assertEquals(before, allRecords(), "the records on file");
    }

    /** Adds a transaction record from under the running application. */
    static void addTransaction(byte[] record) throws Exception {
        try (VsamSqliteFile transactions = new VsamSqliteFile(file(ScreenData.File.TRANSACT).toString())) {
            transactions.openIO("TRANSACT");
            transactions.write(record);
        }
    }

    /** Rewrites a record from under the running application: the record on file is replaced by what the change makes of it. */
    static void rewrite(ScreenData.File in, String recordKey, UnaryOperator<byte[]> change) throws Exception {
        try (VsamSqliteFile records = new VsamSqliteFile(file(in).toString())) {
            records.openIO(in.name());
            records.rewrite(change.apply(records.readAt(key(recordKey))));
        }
    }

    /**
     * Deletes the cross-reference of a card and its account from under the running application,
     * from the file itself and from the file the original reads it from by account.
     */
    static void deleteCrossReference(String cardNumber, String accountId) throws Exception {
        delete(ScreenData.File.CCXREF, cardNumber);
        try (VsamSqliteFile byAccount = new VsamSqliteFile(crossReferencesByAccount().toString())) {
            byAccount.openIO("CXACAIX");
            byAccount.readAt(key(accountId));
            byAccount.delete(key(accountId));
        }
    }

    /** Deletes a record from under the running application. */
    static void delete(ScreenData.File from, String recordKey) throws Exception {
        try (VsamSqliteFile records = new VsamSqliteFile(file(from).toString())) {
            records.openIO(from.name());
            records.readAt(key(recordKey));
            records.delete(key(recordKey));
        }
    }

    /**
     * Takes a file away from under the running application: its records and the table that
     * holds them are removed, so that a request on it finds nothing to open. The cross-reference
     * is taken away together with the file the original reads it from by account.
     */
    static void takeAway(ScreenData.File file) throws Exception {
        dropTable(file(file), file.name());
        if (file == ScreenData.File.CCXREF) {
            dropTable(crossReferencesByAccount(), "CXACAIX");
        }
    }

    private static void dropTable(Path path, String table) throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(path.toString())) {
            if (admin.clusterExists(table)) {
                admin.deleteCluster(table);
            }
        }
    }

    /** Leaves the transaction file with no record in it, from under the running application. */
    static void emptyTheTransactionFile() throws Exception {
        dropTable(file(ScreenData.File.TRANSACT), "TRANSACT");
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(file(ScreenData.File.TRANSACT).toString())) {
            admin.defineCluster(VsamClusterDefinition.builder("TRANSACT").primaryKey("pk", 0, 16).build());
        }
    }

    /**
     * Makes a data file one that can be read and cannot be written, from under the running
     * application. The fixture of the next test cannot replace such a file, so a test puts it
     * back with {@link #makeWritable} before it ends.
     */
    static void makeReadOnly(ScreenData.File file) throws IOException {
        Files.setPosixFilePermissions(file(file), PosixFilePermissions.fromString("r--r--r--"));
    }

    /** Makes a data file one that can be written again. */
    static void makeWritable(ScreenData.File file) throws IOException {
        Files.setPosixFilePermissions(file(file), PosixFilePermissions.fromString("rw-r--r--"));
    }

    // ------------------------------------------------------------------ the way to the form

    /** Signs on at the sign-on screen; every user of the sample file has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Types an option number on the main menu and presses Enter. */
    static void choose(ScreenTestContext screen, String option) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
    }

    /** Signs on as USER0001 and takes option 8 of the main menu: the form as COMEN01C enters it. */
    static void openForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        choose(screen, "08");
        emptyForm().on(screen);
    }

    /** Types into fields of the form: pairs of a field of the map and what is typed into it. */
    static void type(ScreenTestContext screen, String... fieldsAndValues) {
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            screen.fillIn(fieldsAndValues[i], fieldsAndValues[i + 1]);
        }
    }

    /**
     * The eleven fields of the transaction these tests type, in the order of the program's
     * tests: type 01, category 0001, source 'POS TERM', description 'Test purchase', amount
     * +00000123.45, origination date 2024-01-15, processing date 2024-01-16, merchant 123456789
     * 'Test Merchant' of Seattle, ZIP 98101.
     */
    static final Map<String, String> TRANSACTION = transactionTyped();

    private static Map<String, String> transactionTyped() {
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("TTYPCD", "01");
        typed.put("TCATCD", "0001");
        typed.put("TRNSRC", "POS TERM");
        typed.put("TDESC", "Test purchase");
        typed.put("TRNAMT", "+00000123.45");
        typed.put("TORIGDT", "2024-01-15");
        typed.put("TPROCDT", "2024-01-16");
        typed.put("MID", "123456789");
        typed.put("MNAME", "Test Merchant");
        typed.put("MCITY", "Seattle");
        typed.put("MZIP", "98101");
        return typed;
    }

    /** Types the eleven fields of {@link #TRANSACTION}. */
    static void typeTransaction(ScreenTestContext screen) {
        typeTransactionWithout(screen);
    }

    /** Types the fields of {@link #TRANSACTION} but those named, which are not touched. */
    static void typeTransactionWithout(ScreenTestContext screen, String... fieldsLeftAlone) {
        List<String> leftAlone = List.of(fieldsLeftAlone);
        TRANSACTION.forEach((field, value) -> {
            if (!leftAlone.contains(field)) {
                screen.fillIn(field, value);
            }
        });
    }

    /** Types the complete form: account 00000000001 and the eleven fields of {@link #typeTransaction}. */
    static void typeCompleteForm(ScreenTestContext screen) {
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransaction(screen);
    }

    /** Opens the form, types the complete form and presses Enter: the page that asks for the confirmation. */
    static void openCheckPage(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        screen.pressEnter();
        checkPage().on(screen);
    }

    /** Types into fields of the form and presses Enter. */
    static void enter(ScreenTestContext screen, String... fieldsAndValues) {
        type(screen, fieldsAndValues);
        screen.pressEnter();
    }

    /**
     * Blanks the card number, types into fields of the form and presses Enter: for a page on
     * which the account number has brought its card. The account number decides, so the
     * program reads the cross-reference and fills the card in once more with every such Enter.
     */
    static void enterWithoutTheCard(ScreenTestContext screen, String... fieldsAndValues) {
        screen.clearField("CARDNIN");
        enter(screen, fieldsAndValues);
    }

    /** Blanks the form with F4, types into fields of the blank form and presses Enter. */
    static void enterOnABlankForm(ScreenTestContext screen, String... fieldsAndValues) {
        screen.pressFunctionKey("F4");
        enter(screen, fieldsAndValues);
    }

    /** Types the complete form with Y in the confirmation, which adds when it is sent with Enter. */
    static void typeCompleteFormWithY(ScreenTestContext screen) {
        typeCompleteForm(screen);
        type(screen, "CONFIRM", "Y");
    }

    /** Types Y into the confirmation and presses Enter. */
    static void confirm(ScreenTestContext screen) {
        screen.fillIn("CONFIRM", "Y");
        screen.pressEnter();
    }

    // ------------------------------------------------------------------ what a screen shows

    /** What a field that cannot be typed into shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /** What a field that can be typed into shows: blanks in front count, blanks behind do not. */
    static String typed(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').stripTrailing();
    }

    /**
     * The value expected of a field that can be typed into, as it can be read on the side that
     * is showing. On the original the field is read with the blanks in front of its value. On
     * the Java the page is read without them, so there the expected value is taken without them
     * as well; that a value sent with a blank in front is shown again with that blank is held on
     * both sides by the comparison of what the two show, which keeps blanks in front, and on the
     * page itself by Cotrn02cWebTest.
     */
    static String asRead(ScreenTestContext screen, String expected) {
        return screen.getTarget() == Target.LEGACY ? expected : expected.stripLeading();
    }

    /** The lines of the screen as a person reads them, without the blanks around them and without empty lines. */
    static List<String> linesOf(ScreenTestContext screen) {
        return screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("08. Transaction Add", shown(screen, "OPTN008"), "OPTN008");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** The sign-on screen (COSGN00C, CC00) with nobody's user id in it and this message. */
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
     * The text COSGN00C leaves on an otherwise empty screen when it ends the conversation, and
     * nothing of the sign-on screen or of Transaction Add.
     */
    static void assertOnlyTheSignOffText(ScreenTestContext screen) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.contains("Thank you for using CardDemo application..."),
                "the sign-off text is not shown as a line of its own: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("COSGN00C") || line.contains("User ID")),
                "the sign-on screen is shown: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("COTRN02C") || line.contains("Add Transaction")),
                "the screen of Transaction Add is shown: " + lines);
    }

    // ------------------------------------------------------------------ one send of the form

    /** The form as an arrival, F4 and an add show it: the fourteen fields empty and no message. */
    static Shown emptyForm() {
        return new Shown();
    }

    /** The complete form as typed: account 00000000001 and the eleven fields of the transaction, no card, no confirmation. */
    static Shown completeForm() {
        return new Shown()
                .with("ACTIDIN", ACCOUNT_1)
                .with("TTYPCD", "01")
                .with("TCATCD", "0001")
                .with("TRNSRC", "POS TERM")
                .with("TDESC", "Test purchase")
                .with("TRNAMT", "+00000123.45")
                .with("TORIGDT", "2024-01-15")
                .with("TPROCDT", "2024-01-16")
                .with("MID", "123456789")
                .with("MNAME", "Test Merchant")
                .with("MCITY", "Seattle")
                .with("MZIP", "98101");
    }

    /**
     * The eleven fields of the last transaction of the sample file, 0000000996722787, as F5
     * copies them: a purchase of 603.22 at Kilback LLC on 2022-06-10 with no processing date.
     */
    static Shown lastSampleTransaction() {
        return new Shown()
                .with("TTYPCD", "01")
                .with("TCATCD", "0001")
                .with("TRNSRC", "POS TERM")
                .with("TDESC", "Purchase at Kilback LLC")
                .with("TRNAMT", "+00000603.22")
                .with("TORIGDT", "2022-06-10")
                .with("MID", "800000000")
                .with("MNAME", "Kilback LLC")
                .with("MCITY", "Cummeratamouth")
                .with("MZIP", "53200-7529");
    }

    /** The complete form once the cross-reference was read: the card of account 00000000001 beside its number. */
    static Shown lookedUp() {
        return completeForm().with("CARDNIN", CARD_1);
    }

    /** The complete form with the card looked up and the Y that was sent with it still in the confirmation. */
    static Shown refused(String message) {
        return lookedUp().with("CONFIRM", "Y").message(message);
    }

    /** The page that asks for the confirmation of the complete form. */
    static Shown checkPage() {
        return lookedUp().message(CONFIRM_REQUEST);
    }

    /** The page an add answers with: the fourteen fields blank and the message naming the new id. */
    static Shown addedPage(String id) {
        return new Shown().message(added(id));
    }

    /** One send of the form: what each of its twenty-one fields shows. */
    static final class Shown {
        private final Map<String, String> fields = new LinkedHashMap<>();
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String message = "";

        private Shown() {
            for (String field : TYPED_FIELDS) {
                fields.put(field, "");
            }
        }

        /** What one of the fourteen fields that can be typed into shows; null for a field whose content is not asserted. */
        Shown with(String field, String value) {
            assertTrue(fields.containsKey(field), field + " is no field that can be typed into");
            fields.put(field, value);
            return this;
        }

        /** The eleven fields of the transaction empty. */
        Shown withoutTransaction() {
            for (String field : DATA_FIELDS) {
                fields.put(field, "");
            }
            return this;
        }

        /** The whole of ERRMSG. */
        Shown message(String text) {
            message = text;
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Shown at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        /** Asserts that the screen showing is Transaction Add exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COTRN02C");
            assertEquals("CT02", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COTRN02C", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
            for (Map.Entry<String, String> field : fields.entrySet()) {
                if (field.getValue() != null) {
                    assertEquals(asRead(screen, field.getValue()), typed(screen, field.getKey()), field.getKey());
                }
            }
            assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
            if (message.isEmpty()) {
                screen.assertNoMessage();
            }
            for (String field : TYPED_FIELDS) {
                screen.assertEditable(field);
            }
            for (String field : PROTECTED_FIELDS) {
                screen.assertNotEditable(field);
            }
        }
    }
}
