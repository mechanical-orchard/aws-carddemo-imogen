package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.DualLegTest;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.StoredDate;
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
import java.util.List;
import java.util.Map;

/**
 * What the tests of Bill Payment (COBIL00C, map COBIL0A, transaction CB00) share: the records on
 * file, the texts the program sends, what one send of the screen looks like as a whole, and how
 * the records a payment writes are read back.
 *
 * <p>The files are those shipped with CardDemo: 50 accounts, each with one card in the
 * cross-reference and a balance above zero, and 300 transactions whose highest id is
 * 0000000996722787, so the first payment of a test gets the id 0000000996722788. Account
 * 00000000001 owes 194.00 and has card 9680294154603697; account 00000000002 owes 158.00 and has
 * card 0923877193247330.
 *
 * <p>The program moves no attribute and builds the header anew on every send, so {@link Shown#on}
 * asserts all ten fields each time: the six of the header, the account number, the balance, the
 * confirmation and the message line, and that the account number and the confirmation are the
 * two fields that can be typed into.
 */
abstract class Cobil00cConversation extends DualLegTest {

    /** PROCESS-ENTER-KEY, an account number of spaces or nothing. */
    static final String EMPTY_ACCOUNT = "Acct ID can NOT be empty...";

    /** PROCESS-ENTER-KEY, a confirmation that is not Y, y, N, n or blank. */
    static final String INVALID_CONFIRMATION = "Invalid value. Valid values are (Y/N)...";

    /** READ-ACCTDAT-FILE, no account has the number. */
    static final String NOT_FOUND = "Account ID NOT found...";

    /** READ-ACCTDAT-FILE, any other response. */
    static final String UNABLE_TO_LOOKUP_ACCOUNT = "Unable to lookup Account...";

    /** PROCESS-ENTER-KEY, a balance that is not above zero. */
    static final String NOTHING_TO_PAY = "You have nothing to pay...";

    /** PROCESS-ENTER-KEY, an account that owes something and no confirmation yet. */
    static final String CONFIRM_REQUEST = "Confirm to make a bill payment...";

    /** MAIN-PARA, a key that is not Enter, F3 or F4 (CCDA-MSG-INVALID-KEY of CSMSG01Y). */
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";

    /** WRITE-TRANSACT-FILE, a record with the new id is on file already. */
    static final String ID_ALREADY_EXISTS = "Tran ID already exist...";

    /** The message of the first payment of a test: two blanks after the first sentence. */
    static final String PAID_FIRST = "Payment successful.  Your Transaction ID is 0000000996722788.";

    /** The message of the second payment of a test. */
    static final String PAID_SECOND = "Payment successful.  Your Transaction ID is 0000000996722789.";

    /** The id the first payment of a test gets: one more than the highest id of the sample file. */
    static final String FIRST_NEW_ID = "0000000996722788";

    static final String SECOND_NEW_ID = "0000000996722789";

    /** The highest transaction id of the sample file. */
    static final String HIGHEST_SAMPLE_ID = "0000000996722787";

    static final String ACCOUNT_1 = "00000000001";
    static final String CARD_1 = "9680294154603697";
    static final String BALANCE_1 = "+0000000194.00";

    static final String ACCOUNT_2 = "00000000002";
    static final String CARD_2 = "0923877193247330";
    static final String BALANCE_2 = "+0000000158.00";

    /** An account number of eleven digits that no account has. */
    static final String NO_SUCH_ACCOUNT = "99999999999";

    /** An account that is on no file until a test adds it, with its card. */
    static final String ACCOUNT_60 = "00000000060";

    static final String CARD_60 = "4000000000000060";

    /**
     * Bytes 24 to 299 of the record of account 00000000001 in the sample file: credit limit
     * 2020.00, cash credit limit 1020.00, the three dates, cycle credit and debit 0.00, the ZIP,
     * an empty group and the 178 unused bytes. A payment leaves them as they are.
     */
    static final String REST_OF_ACCOUNT_1 = "00000020200{" + "00000010200{" + "2014-11-20" + "2025-05-20" + "2025-05-20"
            + "00000000000{" + "00000000000{" + "A000000000" + " ".repeat(10) + " ".repeat(178);

    /** Bytes 24 to 299 of the record of account 00000000002 in the sample file. */
    static final String REST_OF_ACCOUNT_2 = "00000061300{" + "00000054480{" + "2013-06-19" + "2024-08-11" + "2024-08-11"
            + "00000000000{" + "00000000000{" + "A000000000" + " ".repeat(10) + " ".repeat(178);

    private static final List<String> PROTECTED_FIELDS =
            List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "CURBAL", "ERRMSG");

    // ------------------------------------------------------------------ the records on file

    /** The sample files of CardDemo. */
    @Override
    protected void seed(ScreenData data) {
        SampleData.load(data);
    }

    /**
     * One record of the account file (ACCOUNT-RECORD of CVACT01Y) for an account a test adds:
     * active, opened in 2020, with limits and cycle totals that a payment must leave alone.
     */
    static byte[] account(String id, String balance) {
        AccountRecord record = new AccountRecord();
        record.setId(id);
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal(balance));
        record.setCreditLimit(new BigDecimal("7500.00"));
        record.setCashCreditLimit(new BigDecimal("750.50"));
        record.setOpenDate(new StoredDate("2020-02-29"));
        record.setExpirationDate(new StoredDate("2027-12-31"));
        record.setReissueDate(new StoredDate("2024-06-30"));
        record.setCurrentCycleCredit(new BigDecimal("12.34"));
        record.setCurrentCycleDebit(new BigDecimal("-56.78"));
        record.setAddressZip("98101-1234");
        record.setGroupId("GOLDMEMBER");
        return record.encode();
    }

    /** One record of the cross-reference file (CARD-XREF-RECORD of CVACT03Y). */
    static byte[] crossReference(String cardNumber, String customerId, String accountId) {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber(cardNumber);
        record.setCustomerId(customerId);
        record.setAccountId(accountId);
        return record.encode();
    }

    /** One record of the transaction file (TRAN-RECORD of CVTRA05Y) that is no bill payment. */
    static byte[] purchase(String id) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription("Purchase at Harbour Books");
        record.setAmount(new BigDecimal("-12.50"));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Seattle");
        record.setMerchantZip("98101");
        record.setCardNumber("4111000000000011");
        record.setOriginTimestamp("2023-11-30 10:15:30.000000");
        record.setProcessingTimestamp("2023-12-01 02:00:00.000000");
        return record.encode();
    }

    /** The sample files with one more account, which has a card. */
    protected final void withAccount(String id, String balance, String card) {
        reseed(data -> {
            SampleData.load(data);
            data.add(ScreenData.File.ACCTDAT, account(id, balance));
            data.add(ScreenData.File.CCXREF, crossReference(card, "000000060", id));
        });
    }

    /** The sample files with account 00000000060 added: the given balance and card 4000000000000060. */
    protected final void withAccount60(String balance) {
        withAccount(ACCOUNT_60, balance, CARD_60);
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

    /** Every record of a file as it is now, by key in hexadecimal. */
    private static Map<String, String> records(ScreenData.File file) {
        return DataDump.of(dataDir()).getOrDefault(file.name(), Map.of());
    }

    /** A record as the file holds it now, one character for each byte, or null when no record has the key. */
    static String stored(ScreenData.File file, String key) {
        String hex = records(file).get(HexFormat.of().formatHex(key(key)));
        return hex == null ? null : new String(HexFormat.of().parseHex(hex), StandardCharsets.ISO_8859_1);
    }

    /** How many records a file holds now. */
    static int count(ScreenData.File file) {
        return records(file).size();
    }

    /** The balance an account has on file now (ACCT-CURR-BAL). */
    static BigDecimal balanceOf(String account) {
        String record = stored(ScreenData.File.ACCTDAT, account);
        assertNotNull(record, "account " + account + " is not on file");
        return AccountRecord.decode(record.getBytes(StandardCharsets.ISO_8859_1)).getCurrentBalance();
    }

    /**
     * Asserts that an account is on file with this balance and that the 288 bytes around the
     * balance, 0 to 11 and 24 to 299, are these.
     *
     * @param status ACCT-ACTIVE-STATUS, byte 11
     * @param rest bytes 24 to 299
     */
    static void assertAccount(String account, String status, String balance, String rest) {
        String record = stored(ScreenData.File.ACCTDAT, account);
        assertNotNull(record, "account " + account + " is not on file");
        assertEquals(300, record.length(), "length of the account record");
        assertEquals(account + status, record.substring(0, 12), "account number and status");
        assertEquals(new BigDecimal(balance), balanceOf(account), "balance of account " + account);
        assertEquals(rest, record.substring(24), "bytes 24 to 299 of account " + account);
    }

    /** Asserts that the sample files hold their 300 transactions and no other: nothing was paid. */
    static void assertNoTransactionWritten() {
        assertEquals(300, count(ScreenData.File.TRANSACT), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "a transaction was written");
    }

    /** Asserts that account 00000000001 is as the sample file has it and that no transaction was written. */
    static void assertAccount1Unpaid() {
        assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);
        assertNoTransactionWritten();
    }

    /**
     * Asserts the transaction a payment writes (PROCESS-ENTER-KEY 218-232), field by field: the
     * id, type '02', category '0002', source 'POS TERM', description 'BILL PAYMENT - ONLINE', the
     * amount, merchant id '999999999', merchant name 'BILL PAYMENT', city and ZIP 'N/A', the card
     * of the account and the two timestamps, each character field at its full length.
     *
     * @param timestamp what both TRAN-ORIG-TS and TRAN-PROC-TS hold, 26 characters
     */
    static void assertPayment(String id, String amount, String card, String timestamp) {
        String record = stored(ScreenData.File.TRANSACT, id);
        assertNotNull(record, "transaction " + id + " is not on file");
        assertEquals(350, record.length(), "length of the transaction record");
        assertEquals(id, record.substring(0, 16), "TRAN-ID");
        assertEquals("02", record.substring(16, 18), "TRAN-TYPE-CD");
        assertEquals("0002", record.substring(18, 22), "TRAN-CAT-CD");
        assertEquals("POS TERM  ", record.substring(22, 32), "TRAN-SOURCE");
        assertEquals("BILL PAYMENT - ONLINE" + " ".repeat(79), record.substring(32, 132), "TRAN-DESC");
        assertEquals(new BigDecimal(amount),
                TransactionRecord.decode(record.getBytes(StandardCharsets.ISO_8859_1)).getAmount(), "TRAN-AMT");
        assertEquals("999999999", record.substring(143, 152), "TRAN-MERCHANT-ID");
        assertEquals("BILL PAYMENT" + " ".repeat(38), record.substring(152, 202), "TRAN-MERCHANT-NAME");
        assertEquals("N/A" + " ".repeat(47), record.substring(202, 252), "TRAN-MERCHANT-CITY");
        assertEquals("N/A" + " ".repeat(7), record.substring(252, 262), "TRAN-MERCHANT-ZIP");
        assertEquals(card, record.substring(262, 278), "TRAN-CARD-NUM");
        assertEquals(timestamp, record.substring(278, 304), "TRAN-ORIG-TS");
        assertEquals(timestamp, record.substring(304, 330), "TRAN-PROC-TS");
    }

    /** The same for a payment made at the usual moment of the tests, 15 January 2024, 08:30:00. */
    static void assertPayment(String id, String amount, String card) {
        assertPayment(id, amount, card, "2024-01-15 08:30:00.000000");
    }

    /** The amount of a transaction on file (TRAN-AMT). */
    static BigDecimal amountOf(String transactionId) {
        String record = stored(ScreenData.File.TRANSACT, transactionId);
        assertNotNull(record, "transaction " + transactionId + " is not on file");
        return TransactionRecord.decode(record.getBytes(StandardCharsets.ISO_8859_1)).getAmount();
    }

    /** Bytes 330 to 349 of a transaction on file: the unused end of the record. */
    static String unusedEndOf(String transactionId) {
        String record = stored(ScreenData.File.TRANSACT, transactionId);
        assertNotNull(record, "transaction " + transactionId + " is not on file");
        return record.substring(330);
    }

    /** Rewrites the balance of an account from under the running application. */
    static void setBalance(String account, String balance) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            AccountRecord record = AccountRecord.decode(accounts.readAt(key(account)));
            record.setCurrentBalance(new BigDecimal(balance));
            accounts.rewrite(record.encode());
        }
    }

    /** Rewrites the status and the expiry date of an account from under the running application. */
    static void setStatusAndExpiry(String account, String status, String expiry) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            AccountRecord record = AccountRecord.decode(accounts.readAt(key(account)));
            record.setActiveStatus(status);
            record.setExpirationDate(new StoredDate(expiry));
            accounts.rewrite(record.encode());
        }
    }

    /** Deletes an account record from under the running application. */
    static void deleteAccount(String account) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.readAt(key(account));
            accounts.delete(key(account));
        }
    }

    /**
     * Deletes the cross-reference of a card and account from under the running application, from
     * the file itself and from the file the original reads it from by account.
     */
    static void deleteCrossReference(String cardNumber, String accountId) throws Exception {
        try (VsamSqliteFile byCard = new VsamSqliteFile(file(ScreenData.File.CCXREF).toString())) {
            byCard.openIO("CCXREF");
            byCard.readAt(key(cardNumber));
            byCard.delete(key(cardNumber));
        }
        try (VsamSqliteFile byAccount = new VsamSqliteFile(crossReferencesByAccount().toString())) {
            byAccount.openIO("CXACAIX");
            byAccount.readAt(key(accountId));
            byAccount.delete(key(accountId));
        }
    }

    /** Adds a transaction record from under the running application. */
    static void addTransaction(byte[] record) throws Exception {
        try (VsamSqliteFile transactions = new VsamSqliteFile(file(ScreenData.File.TRANSACT).toString())) {
            transactions.openIO("TRANSACT");
            transactions.write(record);
        }
    }

    /** Deletes a transaction record from under the running application. */
    static void deleteTransaction(String id) throws Exception {
        try (VsamSqliteFile transactions = new VsamSqliteFile(file(ScreenData.File.TRANSACT).toString())) {
            transactions.openIO("TRANSACT");
            transactions.readAt(key(id));
            transactions.delete(key(id));
        }
    }

    /**
     * Takes a file away from under the running application: its records and the table that
     * holds them are removed, so that a request on it finds nothing to open.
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

    /** Every record of every data file as it is now, by file and by key in hexadecimal. */
    static Map<String, Map<String, String>> allRecords() {
        return DataDump.of(dataDir());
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

    /** Leaves a file with no record in it, from under the running application: the account file or the transaction file. */
    static void empty(ScreenData.File file) throws Exception {
        dropTable(file(file), file.name());
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(file(file).toString())) {
            admin.defineCluster(VsamClusterDefinition.builder(file.name())
                    .primaryKey("pk", 0, file == ScreenData.File.ACCTDAT ? 11 : 16).build());
        }
    }

    // ------------------------------------------------------------------ the conversation

    /** Signs on at the sign-on screen; every user of the sample file has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs on as USER0001 and takes option 10 of the main menu: Bill Payment as COMEN01C enters it. */
    static void openBillPayment(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseBillPayment(screen);
    }

    /** Takes option 10 of the main menu. */
    static void chooseBillPayment(ScreenTestContext screen) {
        screen.fillIn("OPTION", "10");
        screen.pressEnter();
    }

    /** Types an account number and presses Enter. */
    static void lookUp(ScreenTestContext screen, String account) {
        screen.fillIn("ACTIDIN", account);
        screen.pressEnter();
    }

    /** Types a confirmation and presses Enter. */
    static void answer(ScreenTestContext screen, String confirmation) {
        screen.fillIn("CONFIRM", confirmation);
        screen.pressEnter();
    }

    /** Types an account number and a confirmation and presses Enter. */
    static void send(ScreenTestContext screen, String account, String confirmation) {
        screen.fillIn("ACTIDIN", account);
        screen.fillIn("CONFIRM", confirmation);
        screen.pressEnter();
    }

    /** Looks account 00000000001 up from a form just opened and asserts the page that asks for the confirmation. */
    static void openLookupPageOfAccount1(ScreenTestContext screen) {
        openBillPayment(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, BALANCE_1).on(screen);
    }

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
     * page itself by Cobil00cWebTest.
     */
    static String asRead(ScreenTestContext screen, String expected) {
        return screen.getTarget() == Target.LEGACY ? expected : expected.stripLeading();
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("10. Bill Payment", shown(screen, "OPTN010"), "OPTN010");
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
     * nothing of the sign-on screen or of Bill Payment.
     */
    static void assertOnlyTheSignOffText(ScreenTestContext screen) {
        List<String> lines = screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
        assertTrue(lines.contains("Thank you for using CardDemo application..."),
                "the sign-off text is not shown as a line of its own: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("COSGN00C") || line.contains("User ID")),
                "the sign-on screen is shown: " + lines);
        assertTrue(lines.stream().noneMatch(line -> line.contains("COBIL00C") || line.contains("Bill Payment")),
                "the screen of Bill Payment is shown: " + lines);
    }

    // ------------------------------------------------------------------ one send of the screen

    /** The form as an arrival shows it: the three fields empty and no message. */
    static Shown emptyForm() {
        return new Shown();
    }

    /** The page that asks for the confirmation: the number as typed, the balance read, CONFIRM empty. */
    static Shown lookupPage(String account, String balance) {
        return new Shown().number(account).balance(balance).message(CONFIRM_REQUEST);
    }

    /** The page a payment answers with: the three fields blank and the message naming the new transaction. */
    static Shown paidPage(String message) {
        return new Shown().message(message);
    }

    /** One send of the screen: what each of its ten fields shows. */
    static final class Shown {
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String number = "";
        private String balance = "";
        private String confirmation = "";
        private String message = "";

        /** What ACTIDIN shows. */
        Shown number(String value) {
            number = value;
            return this;
        }

        /** What CURBAL shows. */
        Shown balance(String value) {
            balance = value;
            return this;
        }

        /** What CONFIRM shows. */
        Shown confirmation(String value) {
            confirmation = value;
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

        /** Asserts that the screen showing is Bill Payment exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COBIL00C");
            assertEquals("CB00", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COBIL00C", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
            assertEquals(asRead(screen, number), typed(screen, "ACTIDIN"), "ACTIDIN");
            assertEquals(balance, shown(screen, "CURBAL"), "CURBAL");
            assertEquals(asRead(screen, confirmation), typed(screen, "CONFIRM"), "CONFIRM");
            assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
            if (message.isEmpty()) {
                screen.assertNoMessage();
            }
            screen.assertEditable("ACTIDIN");
            screen.assertEditable("CONFIRM");
            for (String field : PROTECTED_FIELDS) {
                screen.assertNotEditable(field);
            }
        }
    }
}
