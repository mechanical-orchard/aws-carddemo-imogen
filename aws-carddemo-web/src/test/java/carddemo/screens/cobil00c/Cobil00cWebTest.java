package carddemo.screens.cobil00c;

import static carddemo.screens.cobil00c.Cobil00cConversation.ACCOUNT_1;
import static carddemo.screens.cobil00c.Cobil00cConversation.ACCOUNT_2;
import static carddemo.screens.cobil00c.Cobil00cConversation.BALANCE_1;
import static carddemo.screens.cobil00c.Cobil00cConversation.BALANCE_2;
import static carddemo.screens.cobil00c.Cobil00cConversation.CARD_1;
import static carddemo.screens.cobil00c.Cobil00cConversation.CARD_2;
import static carddemo.screens.cobil00c.Cobil00cConversation.CONFIRM_REQUEST;
import static carddemo.screens.cobil00c.Cobil00cConversation.EMPTY_ACCOUNT;
import static carddemo.screens.cobil00c.Cobil00cConversation.FIRST_NEW_ID;
import static carddemo.screens.cobil00c.Cobil00cConversation.INVALID_CONFIRMATION;
import static carddemo.screens.cobil00c.Cobil00cConversation.INVALID_KEY;
import static carddemo.screens.cobil00c.Cobil00cConversation.NOTHING_TO_PAY;
import static carddemo.screens.cobil00c.Cobil00cConversation.NOT_FOUND;
import static carddemo.screens.cobil00c.Cobil00cConversation.PAID_FIRST;
import static carddemo.screens.cobil00c.Cobil00cConversation.PAID_SECOND;
import static carddemo.screens.cobil00c.Cobil00cConversation.SECOND_NEW_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenCatalog;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.harness.contract.WebClient;
import carddemo.web.HostileInput;
import carddemo.web.data.AddNextResult;
import carddemo.web.data.DataFiles;
import carddemo.web.data.TransactionRepository;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.MapConformance;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * What Bill Payment (COBIL00C) must do as a web page and a terminal never shows: that its
 * address needs a signed-on session, what a request without a page of the form is, that two
 * pages of one session each pay their own account, that a posted balance is neither paid nor
 * shown, the cursor and the kind of each message, the bytes a payment stores, and what is made
 * of input a terminal cannot send and of file states held to the program's source. Expected
 * texts and states are those of the COBOL program and of map COBIL0A.
 */
class Cobil00cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String BILL = ScreenCatalog.get().url("COBIL00C");

    /** Bytes 143 to 329 of the transaction a payment of account 1 writes at the usual moment of the tests. */
    private static final String MERCHANT_CARD_AND_TIMESTAMPS = "999999999" + "BILL PAYMENT" + " ".repeat(38) + "N/A"
            + " ".repeat(47) + "N/A" + " ".repeat(7) + "9680294154603697" + "2024-01-15 08:30:00.000000"
            + "2024-01-15 08:30:00.000000";

    private static Path dir;
    private static WebApp app;

    /** Every record of every file as the fixture of the running test last wrote it. */
    private static Map<String, Map<String, String>> asWritten;

    /** The application with a transaction file that answers as told; started when a test first asks for it. */
    private static WebApp appWithAnswers;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cobil00c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        writeRecords(data -> {});
        app = WebApp.start(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
        if (appWithAnswers != null) {
            appWithAnswers.close();
            appWithAnswers = null;
        }
    }

    /**
     * A browser of the application whose transaction file can be told how its next request
     * ends ({@link Cobil00cTransactionFileAnswers}); it works on the same data files.
     */
    private static WebClient browserOfTheApplicationWithAnswers() {
        if (appWithAnswers == null) {
            appWithAnswers = WebApp.start(dir, Map.of("spring.main.sources", Cobil00cTransactionFileAnswers.class.getName()));
        }
        return new WebClient(appWithAnswers.baseUrl());
    }

    @BeforeEach
    void recordsOnFile() {
        writeRecords(data -> {});
    }

    /** Writes the six data files anew: the sample files of CardDemo, and more. */
    private static void writeRecords(Consumer<ScreenData> more) {
        ScreenData data = new ScreenData(dir);
        SampleData.load(data);
        more.accept(data);
        data.write();
        asWritten = allRecords();
    }

    // ------------------------------------------------------------------ the records on file

    private static Map<String, Map<String, String>> allRecords() {
        return DataDump.of(dir);
    }

    private static String hex(String key) {
        return HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** A record as the file holds it now, one character for each byte, or null when no record has the key. */
    private static String stored(ScreenData.File file, String key) {
        String record = allRecords().getOrDefault(file.name(), Map.of()).get(hex(key));
        return record == null ? null : new String(HexFormat.of().parseHex(record), StandardCharsets.ISO_8859_1);
    }

    private static int transactions() {
        return allRecords().get("TRANSACT").size();
    }

    /** Bytes 12 to 23 of an account record: ACCT-CURR-BAL as stored. */
    private static String balanceStored(String account) {
        String record = stored(ScreenData.File.ACCTDAT, account);
        assertNotNull(record, "account " + account + " is not on file");
        return record.substring(12, 24);
    }

    /** Bytes 132 to 142 of a transaction record: TRAN-AMT as stored. */
    private static String amountStored(String transaction) {
        String record = stored(ScreenData.File.TRANSACT, transaction);
        assertNotNull(record, "transaction " + transaction + " is not on file");
        return record.substring(132, 143);
    }

    private static void assertUnpaid(String account, String balanceStored) {
        assertEquals(balanceStored, balanceStored(account), "balance of account " + account);
    }

    /**
     * Accounts 1 and 2 are unpaid, the transaction file holds the 300 records of the sample, and
     * every record of every file is as the fixture wrote it: no request so far wrote anything.
     */
    private static void assertNothingPaid() {
        assertNothingPaidBeside(300);
        assertNoRecordChanged("nothing was to be written");
    }

    /** Asserts that every record of every file is as the fixture of the running test last wrote it. */
    private static void assertNoRecordChanged(String when) {
        assertEquals(asWritten, allRecords(), when + ": a record changed on file");
    }

    /** The same for the files named, while another file is not there. */
    private static void assertNoRecordChangedIn(String when, ScreenData.File... files) {
        Map<String, Map<String, String>> now = allRecords();
        for (ScreenData.File file : files) {
            assertEquals(asWritten.get(file.name()), now.get(file.name()), when + ": a record of " + file.name() + " changed");
        }
    }

    /** Accounts 1 and 2 are unpaid and the transaction file holds the records the fixture gave it. */
    private static void assertNothingPaidBeside(int transactionsOnFile) {
        assertUnpaid(ACCOUNT_1, "00000001940{");
        assertUnpaid(ACCOUNT_2, "00000001580{");
        assertEquals(transactionsOnFile, transactions(), "records on TRANSACT");
    }

    private static void setBalance(String account, String balance) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
            accounts.openIO("ACCTDAT");
            AccountRecord record = AccountRecord.decode(accounts.readAt(account.getBytes(StandardCharsets.ISO_8859_1)));
            record.setCurrentBalance(new BigDecimal(balance));
            accounts.rewrite(record.encode());
        }
    }

    /** Makes a data file one that can be read and cannot be written. */
    private static void makeReadOnly(ScreenData.File file) throws IOException {
        Files.setPosixFilePermissions(file.in(dir), PosixFilePermissions.fromString("r--r--r--"));
    }

    /** Makes a data file one that can be written again, so that the next test can replace it. */
    private static void makeWritable(ScreenData.File file) throws IOException {
        Files.setPosixFilePermissions(file.in(dir), PosixFilePermissions.fromString("rw-r--r--"));
    }

    /**
     * Overwrites with zeros the block of the transaction file that holds the transaction with
     * the highest id of the sample file, as a block of a data set that has become unreadable:
     * the other transactions can still be read, so a browse from the end of the file starts, and
     * its first backward read fails. The file as it was is returned, to be written back before
     * the test ends: the fixture of the next test cannot replace a damaged file.
     */
    private static byte[] damageTheBlockOfTheHighestTransaction() throws IOException {
        Path file = ScreenData.File.TRANSACT.in(dir);
        byte[] intact = Files.readAllBytes(file);
        byte[] wanted = "0000000996722787".getBytes(StandardCharsets.ISO_8859_1);
        int blockSize = ((intact[16] & 0xFF) << 8) | (intact[17] & 0xFF);
        int at = -1;
        for (int i = blockSize; i <= intact.length - wanted.length && at < 0; i++) {
            if (Arrays.equals(intact, i, i + wanted.length, wanted, 0, wanted.length)) {
                at = i;
            }
        }
        assertTrue(at >= 0, "the highest transaction is stored behind the first block");
        byte[] damaged = intact.clone();
        int block = at / blockSize;
        Arrays.fill(damaged, block * blockSize, (block + 1) * blockSize, (byte) 0);
        Files.write(file, damaged);
        return intact;
    }

    /** A record of a dump, one character for each byte. */
    private static String text(String recordInHex) {
        return new String(HexFormat.of().parseHex(recordInHex), StandardCharsets.ISO_8859_1);
    }

    /**
     * The 350 bytes of the transaction a payment writes at the usual moment of the tests
     * (COBIL00C PROCESS-ENTER-KEY 218-232): the id, type '02', category '0002', source 'POS
     * TERM', the description, the amount as stored, merchant id '999999999', merchant name 'BILL
     * PAYMENT', city and ZIP 'N/A', the card, both timestamps, and the unused end.
     */
    private static String paymentRecord(String id, String amountStored, String card, String unusedEnd) {
        return paymentRecordOf("2024-01-15 08:30:00.000000", id, amountStored, card, unusedEnd);
    }

    /**
     * The same record for a payment made at another moment: both timestamps are that moment,
     * the 26 characters GET-CURRENT-TIMESTAMP builds (COBIL00C 249-267, moved at 230-232).
     *
     * @param moment the moment as YYYY-MM-DD, a blank, HH:MM:SS, a point and six zeros
     */
    private static String paymentRecordOf(String moment, String id, String amountStored, String card, String unusedEnd) {
        return id + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE" + " ".repeat(79) + amountStored + "999999999"
                + "BILL PAYMENT" + " ".repeat(38) + "N/A" + " ".repeat(47) + "N/A" + " ".repeat(7) + card
                + moment + moment + unusedEnd;
    }

    /**
     * Asserts everything payments left on file, against the records as they were before them:
     * each new transaction whole and every other transaction as it was; each paid account with
     * a balance of zero, '00000000000{', and every other byte of its record as before; every
     * other account as it was; and the four files a payment does not write unchanged.
     *
     * @param newTransactions for each id a payment was made under, the whole record expected
     */
    private static void assertOnlyThesePaymentsAreOnFile(Map<String, Map<String, String>> before,
            Map<String, String> newTransactions, List<String> paidAccounts, String when) {
        Map<String, Map<String, String>> after = allRecords();
        for (String file : List.of("CCXREF", "CARDDAT", "CUSTDAT", "USRSEC")) {
            assertEquals(before.get(file), after.get(file), when + ": " + file + " changed");
        }
        Map<String, String> transactionsBeside = new LinkedHashMap<>(after.get("TRANSACT"));
        for (Map.Entry<String, String> written : newTransactions.entrySet()) {
            String record = transactionsBeside.remove(hex(written.getKey()));
            assertNotNull(record, when + ": transaction " + written.getKey() + " is not on file");
            assertEquals(written.getValue(), text(record), when + ": transaction " + written.getKey());
        }
        assertEquals(new LinkedHashMap<>(before.get("TRANSACT")), transactionsBeside, when + ": another transaction changed");
        Map<String, String> accountsBeside = new LinkedHashMap<>(after.get("ACCTDAT"));
        Map<String, String> accountsBesideBefore = new LinkedHashMap<>(before.get("ACCTDAT"));
        for (String account : paidAccounts) {
            String was = text(accountsBesideBefore.remove(hex(account)));
            String is = accountsBeside.remove(hex(account));
            assertNotNull(is, when + ": account " + account + " is not on file");
            assertEquals(account + was.substring(11, 12) + "00000000000{" + was.substring(24), text(is),
                    when + ": account " + account);
        }
        assertEquals(accountsBesideBefore, accountsBeside, when + ": another account changed");
    }

    // ------------------------------------------------------------------ the job log

    /** The lines the application logged while something ran that carry the two response numbers of a file request. */
    private static List<String> responseLinesLoggedBy(Runnable requests) {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> lines = new ListAppender<>();
        lines.start();
        root.addAppender(lines);
        try {
            requests.run();
        } finally {
            root.detachAppender(lines);
        }
        return lines.list.stream().map(ILoggingEvent::getFormattedMessage).filter(line -> line.contains("RESP:")).toList();
    }

    /**
     * Asserts the lines file requests left in the log, as the program's DISPLAY 'RESP:'
     * WS-RESP-CD 'REAS:' WS-REAS-CD writes them: one line for each request that ended in a
     * response the program does not name, in the order of the requests, each with the two
     * captions followed by their numbers.
     *
     * @param responses for each expected line the RESP and the RESP2 value
     */
    private static void assertResponseLines(List<String> lines, String when, int[]... responses) {
        assertEquals(responses.length, lines.size(), when + ": lines with response numbers in the log: " + lines);
        for (int i = 0; i < responses.length; i++) {
            String numbers = "RESP:[ +]*0*" + responses[i][0] + "(?!\\d).*REAS:[ +]*0*" + responses[i][1] + "(?!\\d)";
            assertTrue(Pattern.compile(numbers).matcher(lines.get(i)).find(), when + ": line " + (i + 1)
                    + " of the log does not carry RESP " + responses[i][0] + " and REAS " + responses[i][1] + ": " + lines.get(i));
        }
    }

    private static int[] response(int resp, int reason) {
        return new int[] {resp, reason};
    }

    // ------------------------------------------------------------------ what a page shows

    private static WebClient browser() {
        return new WebClient(app.baseUrl());
    }

    /** The opening tag of the element that carries a field of the map. */
    private static String tag(WebClient.Response page, String field) {
        Matcher m = Pattern.compile("<\\w+\\b[^>]*data-field=\"" + field + "\"[^>]*>").matcher(page.body());
        assertTrue(m.find(), "the page has no element for " + field);
        return m.group();
    }

    private static String attribute(String tag, String name) {
        Matcher m = Pattern.compile("(?<![\\w-])" + name + "\\s*=\\s*\"([^\"]*)\"").matcher(tag);
        return m.find() ? unescape(m.group(1)) : null;
    }

    /** Whether an opening tag carries an attribute by that name, with or without a value. */
    private static boolean has(String tag, String name) {
        return Pattern.compile("\\s" + name + "(?=[\\s=>/])").matcher(tag).find();
    }

    private static boolean isInput(String tag) {
        return tag.toLowerCase().matches("(?s)<(input|select|textarea)\\b.*");
    }

    private static String unescape(String text) {
        return text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
                .replace("&amp;", "&");
    }

    /** What a field of a page shows, without the blanks behind it. */
    private static String shown(WebClient.Response page, String field) {
        String value = page.field(field);
        assertNotNull(value, "the page has no element for " + field);
        return unescape(value).stripTrailing();
    }

    /** Every named input of a page with the value the page shows in it, the page's state included. */
    private static Map<String, String> inputs(WebClient.Response page) {
        Map<String, String> shown = new LinkedHashMap<>();
        Matcher input = Pattern.compile("<input\\b[^>]*>").matcher(page.body());
        while (input.find()) {
            String name = attribute(input.group(), "name");
            if (name != null) {
                String value = attribute(input.group(), "value");
                shown.put(name, value == null ? "" : value);
            }
        }
        return shown;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    /** The value of the session cookie a browser holds, or null. */
    private static String session(WebClient client) {
        return client.cookies().entrySet().stream()
                .filter(c -> c.getKey().toUpperCase().contains("SESSION"))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }

    /** Follows an answer the way a browser does, each redirect with everything its address carries. */
    private static WebClient.Response followed(WebClient client, WebClient.Response answer) {
        WebClient.Response page = answer;
        for (int hop = 0; hop < 5 && page.isRedirect(); hop++) {
            String location = page.location();
            if (location.startsWith("http")) {
                URI address = URI.create(location);
                location = address.getRawPath() + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
            }
            page = client.get(location);
        }
        return page;
    }

    /** The main menu an answer leads to, as an arrival shows it: nothing typed and no message. */
    private static WebClient.Response assertMainMenu(WebClient client, WebClient.Response answer) {
        assertTrue(answer.isRedirect(), "no transfer (status " + answer.status() + ")");
        assertEquals(MENU, path(answer.location()), "address of the main menu");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COMEN01C", page.program(), "the main menu is shown");
        assertEquals("CM00", shown(page, "TRNNAME"));
        assertEquals("10. Bill Payment", shown(page, "OPTN010"));
        assertEquals("", shown(page, "OPTION"), "the menu shows an option typed");
        assertEquals("", shown(page, "ERRMSG"), "the menu has a message");
        return page;
    }

    /** The sign-on screen an answer leads to, with this message. */
    private static void assertSignOn(WebClient client, WebClient.Response answer, String message) {
        assertTrue(answer.isRedirect(), "not sent to sign-on (status " + answer.status() + ")");
        assertEquals(SIGN_ON, path(answer.location()), "address of the sign-on screen");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COSGN00C", page.program(), "the sign-on screen is shown");
        assertEquals(message, shown(page, "ERRMSG"));
        assertEquals("", shown(page, "USERID"));
    }

    /**
     * Asserts one send of the form as a page and returns it: what each of the ten fields shows
     * and the state every page of the form has. The account number and the confirmation are the
     * two inputs, open, shown, holding at most eleven characters and one, never marked in error;
     * the other eight fields cannot be typed into. The message line is of kind "success" for the
     * message of a payment and "error" for every other text asserted through this method (the
     * map makes the line red and the program moves no other color but the green of a written
     * payment), and of no kind when empty. Exactly one input has the cursor.
     *
     * @param focus the field with the cursor: ACTIDIN or CONFIRM
     */
    private static WebClient.Response assertForm(WebClient.Response page, String number, String balance,
            String confirmation, String message, String focus) {
        String kind = message.isEmpty() ? null : message.startsWith("Payment successful.") ? "success" : "error";
        return assertFormOfKind(page, number, balance, confirmation, message, kind, focus);
    }

    /**
     * The same with the kind of the message named, for the one text that has both: the message
     * of a rewrite that failed is of kind "success" when it is sent after the write of the
     * transaction, in the green that write moved, and of kind "error" when the write was refused.
     *
     * @param expectedKind "success", "error", or null for an empty message line
     */
    private static WebClient.Response assertFormOfKind(WebClient.Response page, String number, String balance,
            String confirmation, String message, String expectedKind, String focus) {
        return assertSentAt("01/15/24", "08:30:00",
                assertFieldsOfForm(page, number, balance, confirmation, message, expectedKind, focus));
    }

    /**
     * Asserts the date and the time in the header of a page of the form: those of the moment
     * the page was sent at (COBIL00C POPULATE-HEADER-INFO, performed by every send).
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    private static WebClient.Response assertSentAt(String date, String time, WebClient.Response page) {
        String state = "the send with '" + shown(page, "ERRMSG") + "'";
        assertEquals(date, shown(page, "CURDATE"), state + ": date in the header");
        assertEquals(time, shown(page, "CURTIME"), state + ": time in the header");
        return page;
    }

    /**
     * Asserts everything of one send of the form but the date and the time of its header, as
     * {@link #assertFormOfKind} describes it.
     */
    private static WebClient.Response assertFieldsOfForm(WebClient.Response page, String number, String balance,
            String confirmation, String message, String expectedKind, String focus) {
        String state = "'" + message + "' with ACTIDIN '" + number + "'";
        assertEquals(200, page.status(), state);
        assertEquals("COBIL00C", page.program(), state + ": Bill Payment is shown");
        assertEquals("CB00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());

        String numberInput = tag(page, "ACTIDIN");
        String confirmInput = tag(page, "CONFIRM");
        assertEquals(number, valueOf(numberInput), state + ": what ACTIDIN shows");
        assertEquals(balance, shown(page, "CURBAL"), state + ": what CURBAL shows");
        assertEquals(confirmation, valueOf(confirmInput), state + ": what CONFIRM shows");
        assertEquals(message, shown(page, "ERRMSG"), state + ": ERRMSG");

        for (String input : List.of(numberInput, confirmInput)) {
            assertTrue(isInput(input), state + ": not an input: " + input);
            assertFalse(has(input, "readonly") || has(input, "disabled"), state + ": cannot be typed into: " + input);
            assertFalse(has(input, "hidden") || "password".equalsIgnoreCase(attribute(input, "type"))
                    || "hidden".equalsIgnoreCase(attribute(input, "type")), state + ": kept from sight: " + input);
            assertFalse("true".equals(attribute(input, "aria-invalid")), state + ": marked in error: " + input);
            assertFalse(has(input, "required") || has(input, "pattern") || "number".equalsIgnoreCase(attribute(input, "type")),
                    state + ": the page itself checks the field: " + input);
        }
        assertEquals("11", attribute(numberInput, "maxlength"), "ACTIDIN holds eleven characters");
        assertEquals("1", attribute(confirmInput, "maxlength"), "CONFIRM holds one character");
        for (String field : List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "CURBAL", "ERRMSG")) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(has(shownAs, "hidden"), state + ": " + field + " is kept from sight");
        }
        assertFalse(isInput(tag(page, "ERRMSG")), "ERRMSG is an input");
        assertFalse(isInput(tag(page, "PGMNAME")), "PGMNAME is an input");

        String kind = attribute(tag(page, "ERRMSG"), "data-message-kind");
        if (message.isEmpty()) {
            assertNull(kind, state + ": an empty message line has a kind");
        } else {
            assertEquals(expectedKind, kind, state + ": kind of the message");
        }

        assertEquals("ACTIDIN".equals(focus), has(numberInput, "autofocus"), state + ": cursor in ACTIDIN");
        assertEquals("CONFIRM".equals(focus), has(confirmInput, "autofocus"), state + ": cursor in CONFIRM");
        Matcher withCursor = Pattern.compile("<(input|select|textarea)\\b[^>]*\\sautofocus(?=[\\s=>/])").matcher(page.body());
        int cursors = 0;
        while (withCursor.find()) {
            cursors++;
        }
        assertEquals(1, cursors, state + ": fields with the cursor");
        return page;
    }

    private static String valueOf(String input) {
        String value = attribute(input, "value");
        return value == null ? "" : value.stripTrailing();
    }

    /** The form as an arrival shows it: the three fields empty, no message, the cursor in the account number. */
    private static WebClient.Response assertEmptyForm(WebClient.Response page) {
        return assertForm(page, "", "", "", "", "ACTIDIN");
    }

    /** The page that asks for the confirmation, the cursor in the confirmation. */
    private static WebClient.Response assertLookupPage(WebClient.Response page, String number, String balance) {
        return assertForm(page, number, balance, "", CONFIRM_REQUEST, "CONFIRM");
    }

    /** The page a payment answers with. */
    private static WebClient.Response assertPaidPage(WebClient.Response page, String message) {
        return assertForm(page, "", "", "", message, "ACTIDIN");
    }

    private static void assertSentToSignOn(WebClient.Response answer, String when) {
        assertTrue(answer.isRedirect(), when + ": answered with status " + answer.status());
        assertEquals(SIGN_ON, path(answer.location()), when + ": not sent to sign-on");
    }

    /** Sends a page back with a key and what was typed over it, whatever the page carries for the server. */
    private static WebClient.Response sendBack(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        form.putAll(typed);
        form.put("key", key);
        return client.send("POST", BILL, WebClient.encode(form));
    }

    /**
     * Asserts that the conversation ended with the page just shown, as the original's task ends
     * there with no next transaction and no communication area: nobody is signed on any more.
     * Every key sent from that page, and from any other page of the form the browser still
     * holds, is the transaction started with that key and nothing carried over, which sign-on
     * answers: Enter with 'Please enter User ID ...', F4 and F5 with 'Invalid key pressed. Please
     * see below...', F3 with the sign-off text. Nothing is looked up, cleared or paid and F3
     * shows no menu; the form and the menu asked for by their addresses lead to sign-on as well.
     */
    private static void assertTheConversationIsOver(WebClient client, WebClient.Response... kept) {
        for (WebClient.Response page : kept) {
            assertSignOn(client, sendBack(client, page, "ENTER", Map.of("ACTIDIN", ACCOUNT_2, "CONFIRM", "Y")),
                    "Please enter User ID ...");
            assertSignOn(client, sendBack(client, page, "F4", Map.of()), "Invalid key pressed. Please see below...");
            assertSignOn(client, sendBack(client, page, "F5", Map.of()), "Invalid key pressed. Please see below...");
            WebClient.Response left = sendBack(client, page, "F3", Map.of());
            assertSentToSignOn(left, "F3 after the conversation ended");
            assertNull(followed(client, left).program(), "F3 after the conversation ended shows a screen");
        }
        assertSentToSignOn(client.get(BILL), "the address of the form after the conversation ended");
        assertSentToSignOn(client.get(MENU), "the address of the menu after the conversation ended");
    }

    // ------------------------------------------------------------------ what a browser sends

    /** Signs a user on at the sign-on screen; the answer is the transfer to the user's menu, not followed. */
    private static WebClient.Response signOn(WebClient client, String userId) {
        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("USERID", userId, "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(taken.isRedirect(), "the sign-on screen did not take " + userId + " on (status " + taken.status() + ")");
        return taken;
    }

    /** Signs a regular user on and takes option 10 of the main menu: the form as it arrives from COMEN01C. */
    private static WebClient.Response openBillPayment(WebClient client, String userId) {
        return assertEmptyForm(takeOptionTen(client, userId));
    }

    /** Signs a regular user on and takes option 10 of the main menu; the page that answers, whatever it shows. */
    private static WebClient.Response takeOptionTen(WebClient client, String userId) {
        WebClient.Response menu = assertMainMenu(client, signOn(client, userId));
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "10", "key", "ENTER"));
        WebClient.Response transfer = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(transfer.isRedirect(), "option 10 does not transfer (status " + transfer.status() + ")");
        assertEquals(BILL, path(transfer.location()), "option 10 leads to Bill Payment");
        return followed(client, transfer);
    }

    private static WebClient.Response openBillPayment(WebClient client) {
        return openBillPayment(client, "USER0001");
    }

    /**
     * Sends a page of the form back as a browser does: every input as the page shows it, what
     * was typed over it, the page's state and the key (none when {@code key} is null). The
     * answer is returned as it comes, a redirect not followed.
     */
    private static WebClient.Response answer(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        assertFalse(form.getOrDefault("state", "").isEmpty(), "the page carries no state to send back");
        form.putAll(typed);
        if (key != null) {
            form.put("key", key);
        }
        return client.send("POST", BILL, WebClient.encode(form));
    }

    /** Types an account number on a page of the form and sends it with Enter. */
    private static WebClient.Response lookUp(WebClient client, WebClient.Response page, String number) {
        return answer(client, page, "ENTER", Map.of("ACTIDIN", number));
    }

    /** Types a confirmation on a page of the form and sends it with Enter. */
    private static WebClient.Response confirm(WebClient client, WebClient.Response page, String confirmation) {
        return answer(client, page, "ENTER", Map.of("CONFIRM", confirmation));
    }

    /** Types an account number and a confirmation on a page of the form and sends them with Enter. */
    private static WebClient.Response send(WebClient client, WebClient.Response page, String number, String confirmation) {
        return answer(client, page, "ENTER", Map.of("ACTIDIN", number, "CONFIRM", confirmation));
    }

    /** Sends a page back with a key and nothing typed. */
    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return answer(client, page, key, Map.of());
    }

    /** The page that asks for the confirmation of account 1, reached from the menu. */
    private static WebClient.Response lookupPageOfAccount1(WebClient client) {
        return assertLookupPage(lookUp(client, openBillPayment(client), ACCOUNT_1), ACCOUNT_1, BALANCE_1);
    }

    // ------------------------------------------------------------------ access

    /**
     * With no signed-on session the address is not open: GET, PUT, PATCH, DELETE, HEAD and
     * OPTIONS, and a POST that carries an account number and Y, are each sent to the sign-on
     * screen; no account is read and nothing is paid.
     */
    @Test
    void withNoSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient.Response answer = browser().send(method, BILL, null);
            assertTrue(answer.isRedirect(), method + " is not redirected (status " + answer.status() + ")");
            assertEquals(SIGN_ON, path(answer.location()), method + " is not sent to sign-on");
        }
        WebClient.Response answer = browser().send("POST", BILL,
                WebClient.encode(Map.of("ACTIDIN", ACCOUNT_1, "CONFIRM", "Y", "key", "ENTER")));
        assertTrue(answer.isRedirect(), "POST is not redirected (status " + answer.status() + ")");
        assertEquals(SIGN_ON, path(answer.location()), "POST is not sent to sign-on");
        assertNothingPaid();
    }

    /**
     * A request with no session is the transaction started with nothing carried over: the
     * program hands over to sign-on before it looks at the key, and sign-on answers the key.
     * GET and a POST of key=ENTER and nothing else: the sign-on screen with 'Please enter User
     * ID ...'. A POST of key=F3: the text 'Thank you for using CardDemo application...' and no
     * screen. Any other key: the sign-on screen with 'Invalid key pressed. Please see
     * below...'.
     */
    @Test
    void aKeyPostedWithNoSessionIsAnsweredBySignOnAsTheKeyOfTheTask() {
        WebClient client = browser();
        assertSignOn(client, client.get(BILL), "Please enter User ID ...");

        client = browser();
        assertSignOn(client, client.send("POST", BILL, WebClient.encode(Map.of("key", "ENTER"))), "Please enter User ID ...");

        client = browser();
        WebClient.Response left = followed(client, client.send("POST", BILL, WebClient.encode(Map.of("key", "F3"))));
        assertEquals(200, left.status());
        assertNull(left.program(), "a screen is shown after F3");
        Matcher text = Pattern.compile("<\\w+\\b[^>]*data-plain-text[^>]*>([^<]*)<").matcher(left.body());
        assertTrue(text.find(), "the page carries no plain text");
        assertEquals("Thank you for using CardDemo application...", unescape(text.group(1)).strip());

        for (String key : List.of("F4", "F5", "F12", "CLEAR", "PA1", "PA2")) {
            client = browser();
            assertSignOn(client, client.send("POST", BILL, WebClient.encode(Map.of("key", key))),
                    "Invalid key pressed. Please see below...");
        }
        assertNothingPaid();
    }

    /**
     * After the session ended with F3 on the main menu, a page of the form that was kept and is
     * posted with Y is answered like any request with no session: sent to sign-on, nothing
     * paid.
     */
    @Test
    void aKeptPagePostedAfterTheSessionEndedPaysNothing() {
        WebClient client = browser();
        WebClient.Response kept = lookupPageOfAccount1(client);
        Map<String, String> menu = inputs(client.get(MENU));
        menu.put("key", "F3");
        client.send("POST", MENU, WebClient.encode(menu));

        WebClient.Response answer = confirm(client, kept, "Y");

        assertTrue(answer.isRedirect(), "the kept page is answered (status " + answer.status() + ")");
        assertEquals(SIGN_ON, path(answer.location()), "the kept page is not sent to sign-on");
        assertNothingPaid();
    }

    /**
     * The program tests no user type and the route is no administrators' route: an
     * administrator who opens the address gets the same empty form, looks an account up and
     * pays it.
     */
    @Test
    void anAdministratorWhoOpensTheAddressGetsTheFormAndMayPay() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = assertEmptyForm(followed(client, client.get(BILL)));
        page = assertLookupPage(lookUp(client, page, ACCOUNT_1), ACCOUNT_1, BALANCE_1);
        assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);

        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertEquals("0000001940{", amountStored(FIRST_NEW_ID));
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the payment an administrator made");
    }

    /**
     * A signed-on user who opens the address (typed, bookmarked, reloaded, the back button)
     * arrives as from the menu: the empty form with no message, not 'Acct ID can NOT be
     * empty...', whatever the form showed before. Parameters of a GET look nothing up and pay
     * nothing. From the form opened that way a lookup and a payment work.
     */
    @Test
    void aSignedOnUserWhoOpensTheAddressArrivesAsFromTheMenu() {
        WebClient client = browser();
        signOn(client, "USER0001");

        WebClient.Response page = assertEmptyForm(client.get(BILL));
        assertLookupPage(lookUp(client, page, ACCOUNT_1), ACCOUNT_1, BALANCE_1);

        assertEmptyForm(client.get(BILL));
        assertEmptyForm(client.get(BILL + "?ACTIDIN=00000000001&CONFIRM=Y&key=ENTER"));
        assertNothingPaid();

        page = assertEmptyForm(client.get(BILL));
        assertPaidPage(send(client, page, ACCOUNT_2, "Y"), PAID_FIRST);
        assertEquals("00000000000{", balanceStored(ACCOUNT_2));
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001580{", CARD_2, " ".repeat(20))), List.of(ACCOUNT_2),
                "after the payment from the form opened by its address");
    }

    /**
     * A POST that brings back no page of this conversation is an arrival as well, whatever it
     * carries: with no state, with an altered state, with the state of another user's page or
     * of another screen, a number and Y with Enter pay nothing and show the empty form; F3
     * transfers nowhere; F5 gets no invalid-key message.
     */
    @Test
    void aPostWithoutAPageOfThisConversationIsAnArrival() {
        WebClient client = browser();
        WebClient.Response own = lookupPageOfAccount1(client);
        String ownState = inputs(own).get("state");
        WebClient other = browser();
        String otherUsersState = inputs(assertLookupPage(lookUp(other, openBillPayment(other, "USER0002"), ACCOUNT_1),
                ACCOUNT_1, BALANCE_1)).get("state");
        String menuState = inputs(client.get(MENU)).get("state");
        String altered = ownState.substring(0, ownState.length() - 1) + (ownState.endsWith("A") ? "B" : "A");

        Map<String, String> states = new LinkedHashMap<>();
        states.put("no state", null);
        states.put("an empty state", "");
        states.put("an altered state", altered);
        states.put("the state of another user's page", otherUsersState);
        states.put("the state of another screen", menuState);
        for (Map.Entry<String, String> state : states.entrySet()) {
            for (String key : List.of("ENTER", "F3", "F5")) {
                Map<String, String> form = new LinkedHashMap<>();
                form.put("ACTIDIN", ACCOUNT_1);
                form.put("CONFIRM", "Y");
                form.put("key", key);
                if (state.getValue() != null) {
                    form.put("state", state.getValue());
                }
                WebClient.Response answer = client.send("POST", BILL, WebClient.encode(form));
                assertFalse(answer.isRedirect() && !BILL.equals(path(answer.location())),
                        key + " with " + state.getKey() + " transfers to " + answer.location());
                assertEmptyForm(followed(client, answer));
            }
        }
        assertEmptyForm(followed(client, client.send("POST", BILL, "")));
        assertNothingPaid();
    }

    // ------------------------------------------------------------------ transfers

    /**
     * F3 on a form that was opened by its address: such a page has no calling program, and the
     * program then names the main menu. A regular user and an administrator are both sent to
     * the main menu, which shows itself as on a first entry.
     */
    @Test
    void f3OnAFormOpenedByItsAddressLeadsToTheMainMenu() {
        for (String user : List.of("USER0001", "ADMIN001")) {
            WebClient client = browser();
            signOn(client, user);
            WebClient.Response page = assertEmptyForm(followed(client, client.get(BILL)));

            assertMainMenu(client, press(client, page, "F3"));
        }
    }

    /**
     * The transfers of the form: F3 redirects to the main menu and carries nothing of the form,
     * so the menu shows no message and Account View taken next asks for a number. Every other
     * answer is the form itself, with status 200 and no redirect: the lookup, a refusal, the
     * payment.
     */
    @Test
    void f3TransfersToTheMenuAndEveryOtherAnswerIsTheFormItself() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        WebClient.Response refused = press(client, page, "ENTER");
        assertEquals(200, refused.status(), "a refusal is not answered with the form itself");
        page = assertForm(refused, "", "", "", EMPTY_ACCOUNT, "ACTIDIN");
        WebClient.Response lookup = lookUp(client, page, ACCOUNT_1);
        assertEquals(200, lookup.status(), "a lookup is not answered with the form itself");
        page = assertLookupPage(lookup, ACCOUNT_1, BALANCE_1);
        WebClient.Response paid = confirm(client, page, "Y");
        assertEquals(200, paid.status(), "a payment is not answered with the form itself");
        page = assertPaidPage(paid, PAID_FIRST);

        WebClient.Response menu = assertMainMenu(client, press(client, lookUp(client, page, ACCOUNT_2), "F3"));
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "01", "key", "ENTER"));
        WebClient.Response view = followed(client, client.send("POST", MENU, WebClient.encode(form)));
        assertEquals("COACTVWC", view.program());
        assertEquals("", shown(view, "ACCTSID"), "Account View shows a number handed over");
        assertEquals("", shown(view, "ACURBAL"));
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after one payment, a lookup and the transfer to the menu");
    }

    // ------------------------------------------------------------------ the conversation travels with the page

    /**
     * Two pages of one session each keep their own account: with account 1 looked up in one tab
     * and account 2 in another, an invalid key in the first shows the first's number and
     * balance; Y in the first pays account 1 and leaves account 2; Y in the second then pays
     * account 2.
     */
    @Test
    void twoTabsEachPayTheirOwnAccount() {
        WebClient client = browser();
        WebClient.Response tabA = lookupPageOfAccount1(client);
        WebClient.Response tabB = assertLookupPage(lookUp(client, assertEmptyForm(client.get(BILL)), ACCOUNT_2), ACCOUNT_2,
                BALANCE_2);

        tabA = assertForm(press(client, tabA, "F5"), ACCOUNT_1, BALANCE_1, "", INVALID_KEY, "ACTIDIN");

        assertPaidPage(confirm(client, tabA, "Y"), PAID_FIRST);
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertUnpaid(ACCOUNT_2, "00000001580{");
        assertEquals(CARD_1, stored(ScreenData.File.TRANSACT, FIRST_NEW_ID).substring(262, 278));

        assertPaidPage(confirm(client, tabB, "Y"), PAID_SECOND);
        assertEquals("00000000000{", balanceStored(ACCOUNT_2));
        assertEquals(CARD_2, stored(ScreenData.File.TRANSACT, SECOND_NEW_ID).substring(262, 278));
        assertEquals("0000001580{", amountStored(SECOND_NEW_ID));
        Map<String, String> payments = new LinkedHashMap<>();
        payments.put(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)));
        payments.put(SECOND_NEW_ID, paymentRecord(SECOND_NEW_ID, "0000001580{", CARD_2, " ".repeat(20)));
        assertOnlyThesePaymentsAreOnFile(asWritten, payments, List.of(ACCOUNT_1, ACCOUNT_2), "after each tab paid its account");
    }

    /**
     * A repeated submit pays once: the confirming form sent twice is answered first with the
     * paid page and then, from the balance the first left, with 'You have nothing to pay...',
     * the number, '+0000000000.00' and the Y. One transaction is written, not two.
     */
    @Test
    void aRepeatedSubmitPaysOnce() {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);
        WebClient.Response second = confirm(client, page, "Y");

        assertForm(second, ACCOUNT_1, "+0000000000.00", "Y", NOTHING_TO_PAY, "ACTIDIN");
        assertEquals(301, transactions(), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, SECOND_NEW_ID), "a second transaction was written");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the confirming form was sent twice");
    }

    /**
     * Two conversations may look the same account up at the same time and both get the page;
     * when both confirm, the first pays and the second reads the balance the first left: 'You
     * have nothing to pay...'. One transaction, not two.
     */
    @Test
    void twoConversationsThatConfirmTheSameAccountPayItOnce() {
        WebClient first = browser();
        WebClient second = browser();
        WebClient.Response pageOfFirst = lookupPageOfAccount1(first);
        WebClient.Response pageOfSecond = assertLookupPage(
                lookUp(second, openBillPayment(second, "USER0002"), ACCOUNT_1), ACCOUNT_1, BALANCE_1);

        assertPaidPage(confirm(first, pageOfFirst, "Y"), PAID_FIRST);
        assertForm(confirm(second, pageOfSecond, "Y"), ACCOUNT_1, "+0000000000.00", "Y", NOTHING_TO_PAY, "ACTIDIN");

        assertEquals(301, transactions(), "records on TRANSACT");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after two conversations confirmed the same account");
    }

    /**
     * Values posted for protected fields are ignored. A posted balance is not the amount: the
     * page of account 1 posted with Y and CURBAL=+0000000001.00 pays 194.00. It is not what is
     * shown again either: the page of account 2 posted with F5 and another balance shows
     * '+0000000158.00'. An account that owes nothing posted with Y and a balance of 500.00 has
     * nothing to pay. Texts posted for the header and the message line are not shown.
     */
    @Test
    void aPostedBalanceIsNeitherPaidNorShown() throws Exception {
        setBalance("00000000003", "0.00");
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        page = assertPaidPage(answer(client, page, "ENTER", Map.of("CONFIRM", "Y", "CURBAL", "+0000000001.00")), PAID_FIRST);
        assertEquals("0000001940{", amountStored(FIRST_NEW_ID));

        page = assertLookupPage(lookUp(client, page, ACCOUNT_2), ACCOUNT_2, BALANCE_2);
        Map<String, String> tampered = new LinkedHashMap<>();
        tampered.put("CURBAL", "+9999999999.99");
        tampered.put("ERRMSG", "hello");
        tampered.put("PGMNAME", "COSGN00C");
        tampered.put("TRNNAME", "ZZZZ");
        tampered.put("TITLE01", "hello");
        tampered.put("TITLE02", "hello");
        tampered.put("CURDATE", "12/31/99");
        tampered.put("CURTIME", "23:59:59");
        page = assertForm(answer(client, page, "F5", tampered), ACCOUNT_2, BALANCE_2, "", INVALID_KEY, "ACTIDIN");

        Map<String, String> owesNothing = Map.of("ACTIDIN", "00000000003", "CONFIRM", "Y", "CURBAL", "+0000000500.00");
        assertForm(answer(client, page, "ENTER", owesNothing), "00000000003", "+0000000000.00", "Y", NOTHING_TO_PAY,
                "ACTIDIN");
        assertEquals(301, transactions(), "records on TRANSACT");
        assertOnlyThesePaymentsAreOnFile(before,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the posts with balances, a header and a message of their own");
    }

    // ------------------------------------------------------------------ input a terminal cannot send

    /**
     * A value longer than its field is what the field can hold: of twelve digits the first
     * eleven are the account number, twelve letters are not found and shown cut to eleven; of
     * 'OK' the O is the invalid value, 'NO' clears and 'YES' pays.
     */
    @Test
    void aValueLongerThanItsFieldIsCutToTheFieldsLength() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        page = assertLookupPage(lookUp(client, page, "000000000019"), ACCOUNT_1, BALANCE_1);
        page = assertForm(lookUp(client, page, "ABCDEFGHIJKL"), "ABCDEFGHIJK", BALANCE_1, "", NOT_FOUND, "ACTIDIN");
        page = assertForm(send(client, page, ACCOUNT_1, "OK"), ACCOUNT_1, BALANCE_1, "O", INVALID_CONFIRMATION, "CONFIRM");
        page = assertEmptyForm(send(client, page, ACCOUNT_1, "NO"));
        assertNothingPaid();

        assertPaidPage(send(client, page, ACCOUNT_1, "YES"), PAID_FIRST);
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the payment confirmed with 'YES'");
    }

    /**
     * A key that is missing, empty or unknown is neither Enter, F3 nor F4: with a looked-up
     * account and Y on the page the answer is 'Invalid key pressed. Please see below...' over
     * the page as received, and nothing is paid.
     */
    @Test
    void aMissingOrUnknownKeyIsAnInvalidKeyAndPaysNothing() {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        page = assertForm(answer(client, page, null, Map.of("CONFIRM", "Y")), ACCOUNT_1, BALANCE_1, "Y", INVALID_KEY,
                "ACTIDIN");
        for (String key : List.of("", "F25", "enter", "PF3", "F0", "ENTER ")) {
            page = assertForm(press(client, page, key), ACCOUNT_1, BALANCE_1, "Y", INVALID_KEY, "ACTIDIN");
        }
        assertNothingPaid();
    }

    /**
     * A field missing from the form holds nothing: without the account number the answer is
     * 'Acct ID can NOT be empty...' with the balance the page carried; without the confirmation
     * it is the lookup. Parameters the form does not have are ignored.
     */
    @Test
    void aMissingFieldIsAFieldThatHoldsNothing() {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        Map<String, String> form = inputs(page);
        form.remove("ACTIDIN");
        form.put("key", "ENTER");
        page = assertForm(client.send("POST", BILL, WebClient.encode(form)), "", BALANCE_1, "", EMPTY_ACCOUNT, "ACTIDIN");

        form = inputs(page);
        form.remove("CONFIRM");
        form.put("ACTIDIN", ACCOUNT_2);
        form.put("NOSUCHFIELD", "Y");
        form.put("AMOUNT", "1.00");
        form.put("key", "ENTER");
        assertLookupPage(client.send("POST", BILL, WebClient.encode(form)), ACCOUNT_2, BALANCE_2);
        assertNothingPaid();
    }

    /**
     * No input makes the route fail. Hostile values for every field with every key, sent as
     * answers to the empty form and to the page that asks for the confirmation, each get a page
     * of the application. Characters a terminal cannot send are data: in the account number
     * they are a key no account has, 'Account ID NOT found...'; in the confirmation they are
     * 'Invalid value. Valid values are (Y/N)...'. A field posted twice does not fail.
     */
    @Test
    void noInputIsAnsweredWithAServerError() {
        HostileInput.assertEveryAnswerGetsAPage("COBIL00C", BILL,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", BILL));
        HostileInput.assertEveryAnswerGetsAPage("COBIL00C", BILL, () -> {
            WebClient client = browser();
            signOn(client, "USER0001");
            WebClient.Response page = followed(client, client.get(BILL));
            return new HostileInput.Shown(client, lookUp(client, page, "00000000004"));
        });
        writeRecords(data -> {});

        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);
        for (String text : List.of("\u65e5\u672c\u8a9e", "\u00e9\u00fc\u00f1", "\u0007", "1\t2", "\u20ac600", "\ud83d\ude00")) {
            WebClient.Response answer = lookUp(client, page, text);
            assertEquals(200, answer.status(), "status for an account number of " + text);
            assertEquals("COBIL00C", answer.program());
            assertEquals(NOT_FOUND, shown(answer, "ERRMSG"), "message for an account number of " + text);
            assertEquals("", shown(answer, "CURBAL"));
        }
        for (String text : List.of("\u65e5", "\u00e9", "\u0007", "\t", "\u20ac")) {
            WebClient.Response answer = send(client, page, ACCOUNT_1, text);
            assertEquals(200, answer.status(), "status for a confirmation of " + text);
            assertEquals(INVALID_CONFIRMATION, shown(answer, "ERRMSG"), "message for a confirmation of " + text);
        }
        String twice = WebClient.encode(Map.of("state", inputs(page).get("state"), "key", "ENTER"))
                + "&ACTIDIN=00000000001&ACTIDIN=00000000002&CONFIRM=&CONFIRM=";
        WebClient.Response answer = client.send("POST", BILL, twice);
        assertEquals(200, answer.status(), "status for a field posted twice");
        assertEquals("COBIL00C", answer.program());
        assertNothingPaid();
    }

    /**
     * Every redisplay shows what was typed, as typed: a short number is not filled with zeros,
     * a leading blank is kept, lower case stays lower case, a refused y stays, and characters
     * of HTML are shown as text.
     */
    @Test
    void aRefusedValueComesBackExactlyAsTyped() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        page = assertForm(lookUp(client, page, "1"), "1", "", "", NOT_FOUND, "ACTIDIN");
        page = assertForm(send(client, page, "abc", "y"), "abc", "", "y", NOT_FOUND, "ACTIDIN");
        page = assertForm(send(client, page, " 0000000001", ""), " 0000000001", "", "", NOT_FOUND, "ACTIDIN");
        assertEquals(" 0000000001", attribute(tag(page, "ACTIDIN"), "value"), "the blank in front");
        page = assertForm(lookUp(client, page, "<b>1</b>"), "<b>1</b>", "", "", NOT_FOUND, "ACTIDIN");
        assertFalse(page.body().contains("<b>1</b>"), "typed HTML is part of the page");
        assertForm(send(client, page, "\"><i>x", "<"), "\"><i>x", "", "<", INVALID_CONFIRMATION, "CONFIRM");
        assertNothingPaid();
    }

    // ------------------------------------------------------------------ the page

    /**
     * The kind of each message and the field with the cursor, answer by answer: no kind on the
     * empty form; "error" for the request for the confirmation, which the map shows in red like
     * every refusal, with the cursor in the confirmation; the cursor in the confirmation after
     * the invalid value too, and in the account number on every other page; "success" for the
     * message of a payment alone, and "error" again for the invalid key that follows it. No
     * field is ever hidden or marked in error.
     */
    @Test
    void theKindOfEachMessageAndTheFieldWithTheCursor() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        page = assertForm(press(client, page, "ENTER"), "", "", "", EMPTY_ACCOUNT, "ACTIDIN");
        page = assertForm(lookUp(client, page, "99999999999"), "99999999999", "", "", NOT_FOUND, "ACTIDIN");
        page = assertForm(lookUp(client, page, ACCOUNT_1), ACCOUNT_1, BALANCE_1, "", CONFIRM_REQUEST, "CONFIRM");
        page = assertForm(confirm(client, page, "X"), ACCOUNT_1, BALANCE_1, "X", INVALID_CONFIRMATION, "CONFIRM");
        page = assertForm(press(client, page, "F5"), ACCOUNT_1, BALANCE_1, "X", INVALID_KEY, "ACTIDIN");
        page = assertForm(confirm(client, page, "Y"), "", "", "", PAID_FIRST, "ACTIDIN");
        page = assertForm(press(client, page, "F6"), "", "", "", INVALID_KEY, "ACTIDIN");
        page = assertForm(send(client, page, ACCOUNT_1, "Y"), ACCOUNT_1, "+0000000000.00", "Y", NOTHING_TO_PAY, "ACTIDIN");
        page = assertForm(press(client, page, "F4"), "", "", "", "", "ACTIDIN");
        page = assertForm(send(client, page, ACCOUNT_2, "N"), "", "", "", "", "ACTIDIN");

        Map<String, String> onlyTheKey = new LinkedHashMap<>();
        onlyTheKey.put("state", inputs(page).get("state"));
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            onlyTheKey.put("key", key);
            assertForm(client.send("POST", BILL, WebClient.encode(onlyTheKey)), "", "", "", INVALID_KEY, "ACTIDIN");
        }
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after one payment among the answers");
    }

    /**
     * What the page holds: the ten fields of the map, each one element; the literals of the map
     * as text; buttons for Enter, F3 and F4 and for no other key; a label a person can read for
     * each of the two inputs. Checked on the empty form and on the page that asks for the
     * confirmation.
     *
     * <p>The three buttons are the ones that stand outside the group of other keys every screen
     * carries. The legend of the map names Enter, F3 and F4; it forbids no key, and the program
     * answers every other function key with 'Invalid key pressed. Please see below...'. So
     * inside that group F1, F2 and F5 to F24 have one button each, which sends that key as the
     * form's key, and no other key has one.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response empty = openBillPayment(client);
        WebClient.Response lookup = assertLookupPage(lookUp(client, empty, ACCOUNT_1), ACCOUNT_1, BALANCE_1);

        for (WebClient.Response page : List.of(empty, lookup)) {
            MapConformance.assertPage("COBIL00C", page.body());
            for (String field : List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ACTIDIN",
                    "CURBAL", "CONFIRM", "ERRMSG")) {
                Matcher element = Pattern.compile("data-field=\"" + field + "\"").matcher(page.body());
                int elements = 0;
                while (element.find()) {
                    elements++;
                }
                assertEquals(1, elements, "elements for " + field);
            }
            String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                    .replaceAll("\\s+", " ");
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Bill Payment", "Enter Acct ID:",
                    "-".repeat(70), "Your current balance is:", "Do you want to pay your balance now. Please confirm:",
                    "(Y/N)", "ENTER=Continue", "F3=Back", "F4=Clear")) {
                assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
            }
            Matcher group = Pattern.compile("<details\\b[^>]*\\bclass=\"[^\"]*\\bother-keys\\b[^\"]*\"").matcher(page.body());
            assertTrue(group.find(), "the page has no group of other keys");
            int otherKeysFrom = group.start();
            int otherKeysTo = page.body().indexOf("</details>", otherKeysFrom);
            List<String> otherKeys = new ArrayList<>();
            Matcher button = Pattern.compile("<button\\b[^>]*data-key=\"([^\"]*)\"").matcher(page.body());
            List<String> keys = new ArrayList<>();
            while (button.find()) {
                if (button.start() > otherKeysFrom && button.start() < otherKeysTo) {
                    String key = button.group(1);
                    String opening = page.body().substring(button.start(), page.body().indexOf('>', button.start()) + 1);
                    assertEquals("key", attribute(opening, "name"), "the form field the button for " + key + " sends");
                    assertEquals(key, attribute(opening, "value"), "the key the button for " + key + " sends");
                    otherKeys.add(key);
                    continue;
                }
                keys.add(button.group(1));
            }
            keys.sort(null);
            assertEquals(List.of("ENTER", "F3", "F4"), keys, "the keys the page has buttons for");
            List<String> answeredAsInvalid = new ArrayList<>(List.of("F1", "F2"));
            for (int number = 5; number <= 24; number++) {
                answeredAsInvalid.add("F" + number);
            }
            answeredAsInvalid.sort(null);
            otherKeys.sort(null);
            assertEquals(answeredAsInvalid, otherKeys, "the keys with a button in the group of other keys");
            for (String input : List.of("ACTIDIN", "CONFIRM")) {
                String id = attribute(tag(page, input), "id");
                assertNotNull(id, input + " has no id for its label");
                Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + Pattern.quote(id) + "\"[^>]*>(.*?)</label>",
                        Pattern.DOTALL).matcher(page.body());
                assertTrue(label.find(), input + " has no label");
                String words = label.group(1).replaceAll("<[^>]*>", " ").strip();
                assertFalse(words.isEmpty() || words.contains(input), "the label of " + input + " is '" + words + "'");
            }
        }
    }

    /**
     * No answer of the form starts, ends or changes the session: after the arrival, a lookup, a
     * refusal, a payment, an invalid key, Clear and the transfer to the menu the session is the
     * one sign-on issued, no address carried a session id, and the menu still opens.
     */
    @Test
    void noAnswerOfTheFormChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);
        String issued = session(client);
        assertNotNull(issued, "sign-on issued no session");

        page = assertLookupPage(lookUp(client, page, ACCOUNT_1), ACCOUNT_1, BALANCE_1);
        assertEquals(issued, session(client), "after a lookup");
        page = assertForm(confirm(client, page, "X"), ACCOUNT_1, BALANCE_1, "X", INVALID_CONFIRMATION, "CONFIRM");
        assertEquals(issued, session(client), "after a refusal");
        page = assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);
        assertEquals(issued, session(client), "after a payment");
        page = assertForm(press(client, page, "F6"), "", "", "", INVALID_KEY, "ACTIDIN");
        assertEquals(issued, session(client), "after an invalid key");
        Map<String, String> onlyTheKey = new LinkedHashMap<>();
        onlyTheKey.put("state", inputs(page).get("state"));
        onlyTheKey.put("key", "CLEAR");
        page = assertForm(client.send("POST", BILL, WebClient.encode(onlyTheKey)), "", "", "", INVALID_KEY, "ACTIDIN");
        assertEquals(issued, session(client), "after Clear");

        WebClient.Response transfer = press(client, page, "F3");
        assertFalse(transfer.location().toLowerCase().contains("jsessionid"), "the transfer carries a session id");
        assertMainMenu(client, transfer);
        assertEquals(issued, session(client), "after F3");
        assertEquals("COMEN01C", client.get(MENU).program(), "the menu no longer opens");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after one payment among the answers");
    }

    /**
     * A file message of a task that returns leaves the session as it was: with the account file
     * not there, Y on the page that asks for the confirmation is answered 'Unable to lookup
     * Account...', F4 on that page shows the blank form, and the session is the one sign-on
     * issued; the menu still opens.
     */
    @Test
    void aFileMessageOfATaskThatReturnsLeavesTheSession() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        String issued = session(client);
        assertNotNull(issued, "sign-on issued no session");
        Files.delete(ScreenData.File.ACCTDAT.in(dir));

        page = assertForm(confirm(client, page, "Y"), ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Account...", "ACTIDIN");
        assertEquals(issued, session(client), "after the file message");

        assertEmptyForm(press(client, page, "F4"));
        assertEquals(issued, session(client), "after F4");
        assertEquals("COMEN01C", client.get(MENU).program(), "the menu no longer opens");
        assertNoRecordChangedIn("after a payment with no account file", ScreenData.File.TRANSACT, ScreenData.File.CCXREF,
                ScreenData.File.CARDDAT, ScreenData.File.CUSTDAT, ScreenData.File.USRSEC);
    }

    // ---------------------------------- more answers held to the program's source

    /**
     * The account number emptied after the program showed content in it holds nothing: on the
     * page that asks for the confirmation the answer is 'Acct ID can NOT be empty...' with the
     * number empty and the balance read before still on the page; after 'Account ID NOT
     * found...' it is the same message, not the not-found message again. An empty number is
     * refused before any file is read: every record of every file is as it was after each of
     * the two answers.
     */
    @Test
    void anAccountNumberEmptiedAfterTheProgramShowedItHoldsNothing() {
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        page = assertForm(lookUp(client, page, ""), "", BALANCE_1, "", EMPTY_ACCOUNT, "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed when the number was emptied on the page of the lookup");

        page = assertForm(lookUp(client, page, "99999999999"), "99999999999", BALANCE_1, "", NOT_FOUND, "ACTIDIN");
        assertForm(lookUp(client, page, ""), "", BALANCE_1, "", EMPTY_ACCOUNT, "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed when the number was emptied after it was not found");
        assertNothingPaid();
    }

    /**
     * The confirmation emptied after the program showed content in it holds nothing. After
     * 'Invalid value. Valid values are (Y/N)...' with the X shown the answer is the lookup, not
     * the invalid value again; after an X beside a number no account has it is 'Account ID NOT
     * found...'; after 'You have nothing to pay...' with the Y shown it is the same refusal with
     * the confirmation empty. An empty confirmation reads the account and writes nothing: every
     * record of every file is as it was after each of the three answers.
     */
    @Test
    void aConfirmationEmptiedAfterTheProgramShowedItHoldsNothing() throws Exception {
        setBalance(ACCOUNT_2, "0.00");
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        page = assertForm(confirm(client, page, "X"), ACCOUNT_1, BALANCE_1, "X", INVALID_CONFIRMATION, "CONFIRM");
        page = assertLookupPage(confirm(client, page, ""), ACCOUNT_1, BALANCE_1);
        assertEquals(before, allRecords(), "a record changed when the confirmation was emptied after the invalid value");

        page = assertForm(send(client, page, "99999999999", "X"), "99999999999", BALANCE_1, "X", INVALID_CONFIRMATION,
                "CONFIRM");
        page = assertForm(confirm(client, page, ""), "99999999999", BALANCE_1, "", NOT_FOUND, "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed when the confirmation was emptied beside a number not found");

        page = assertForm(send(client, page, ACCOUNT_2, "Y"), ACCOUNT_2, "+0000000000.00", "Y", NOTHING_TO_PAY, "ACTIDIN");
        assertForm(confirm(client, page, ""), ACCOUNT_2, "+0000000000.00", "", NOTHING_TO_PAY, "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed when the confirmation was emptied after nothing to pay");
        assertEquals(300, transactions(), "records on TRANSACT");
    }

    /**
     * An account number of exactly ten digits is the account whose number is those ten digits
     * followed by 0: the field arrives as ten digits and a blank, and the blank in the last
     * position of the key is read as 0. '0000000006' is not found; '0000000001' shows the balance
     * of account 00000000010 beside the ten digits as typed, with the cursor in the confirmation,
     * and Y pays that account with its card and leaves account 00000000001.
     */
    @Test
    void tenDigitsReachTheAccountWhoseNumberEndsInZero() {
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        page = assertForm(lookUp(client, page, "0000000006"), "0000000006", "", "", NOT_FOUND, "ACTIDIN");
        page = assertLookupPage(lookUp(client, page, "0000000001"), "0000000001", "+0000000159.00");
        assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);

        assertEquals("00000000000{", balanceStored("00000000010"));
        assertEquals("0000001590{", amountStored(FIRST_NEW_ID));
        assertEquals("3260763612337560", stored(ScreenData.File.TRANSACT, FIRST_NEW_ID).substring(262, 278), "TRAN-CARD-NUM");
        assertUnpaid(ACCOUNT_1, "00000001940{");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001590{", "3260763612337560", " ".repeat(20))),
                List.of("00000000010"), "after the payment of the ten digits '0000000001'");
    }

    /**
     * The last character of an account number of eleven is read as the digit its code ends in,
     * in the character set of the original's files, and the field keeps the character. A to I
     * and J to R are 1 to 9, S to Z are 2 to 9, in either case; a hyphen and both braces are 0.
     * So 'A', 'a' and 'J' behind ten zeros are account 1, 'S' and 's' account 2, 'X' account 7,
     * 'I' and 'Z' account 9, and '0000000001' followed by a hyphen or a brace is account 10. A
     * dollar sign and a number sign end in no digit and are not found, as are a hyphen and a
     * brace behind ten zeros, whose key is eleven zeros. With Y the account read is the one
     * paid, and paid as any other: '0000000001-' pays account 10 and '0000000000X' account 7,
     * each with a transaction that holds every field of a payment, all 350 bytes, with the
     * amount and the card of that account; each of the two accounts has only its balance
     * changed; every other transaction, every other account and the four other files are as
     * they were.
     */
    @Test
    void theLastCharacterOfTheNumberIsReadAsTheDigitItsCodeEndsIn() {
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        for (String number : List.of("0000000000-", "0000000000}", "0000000000$", "0000000000#", "0000000006A")) {
            page = assertForm(lookUp(client, page, number), number, "", "", NOT_FOUND, "ACTIDIN");
        }
        Map<String, String> balances = new LinkedHashMap<>();
        balances.put("0000000000A", "+0000000194.00");
        balances.put("0000000000a", "+0000000194.00");
        balances.put("0000000000I", "+0000000560.00");
        balances.put("0000000000J", "+0000000194.00");
        balances.put("0000000000S", "+0000000158.00");
        balances.put("0000000000s", "+0000000158.00");
        balances.put("0000000000X", "+0000000193.00");
        balances.put("0000000000Z", "+0000000560.00");
        balances.put("0000000001}", "+0000000159.00");
        balances.put("0000000001{", "+0000000159.00");
        balances.put("0000000001-", "+0000000159.00");
        for (Map.Entry<String, String> shown : balances.entrySet()) {
            page = assertLookupPage(lookUp(client, page, shown.getKey()), shown.getKey(), shown.getValue());
        }
        assertNothingPaid();

        page = assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);
        assertEquals("00000000000{", balanceStored("00000000010"));
        assertEquals("3260763612337560", stored(ScreenData.File.TRANSACT, FIRST_NEW_ID).substring(262, 278), "TRAN-CARD-NUM");

        assertPaidPage(send(client, page, "0000000000X", "Y"), PAID_SECOND);
        assertEquals("00000000000{", balanceStored("00000000007"));
        assertEquals("0000001930{", amountStored(SECOND_NEW_ID));
        assertEquals("4859452612877065", stored(ScreenData.File.TRANSACT, SECOND_NEW_ID).substring(262, 278), "TRAN-CARD-NUM");
        assertUnpaid(ACCOUNT_1, "00000001940{");
        assertUnpaid(ACCOUNT_2, "00000001580{");

        Map<String, String> payments = new LinkedHashMap<>();
        payments.put(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001590{", "3260763612337560", " ".repeat(20)));
        payments.put(SECOND_NEW_ID, paymentRecord(SECOND_NEW_ID, "0000001930{", "4859452612877065", " ".repeat(20)));
        assertOnlyThesePaymentsAreOnFile(before, payments, List.of("00000000010", "00000000007"),
                "after '0000000001-' and '0000000000X' were paid");
    }

    /**
     * Asserts the answer to a payment for which no next id can be worked out: the form with
     * 'Unable to lookup Transaction...' in red, the number, the balance and the Y, the cursor in
     * the account number, status 200; no line in the log, no file request having been refused;
     * and every record of every file as it was before the request.
     */
    private static WebClient.Response assertNoNextIdAndNothingPaid(WebClient client, WebClient.Response lookupPage,
            String highest) {
        Map<String, Map<String, String>> before = allRecords();
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, lookupPage, "Y"));

        assertResponseLines(logged, "a highest id of '" + highest + "'");
        assertEquals(200, answer[0].status(), "after a highest id of '" + highest + "'");
        WebClient.Response page = assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...",
                "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed after a highest id of '" + highest + "'");
        assertEquals(301, transactions(), "records on TRANSACT");
        for (String id : List.of("9999999912000001", "9999999999000001", "9999999999999992", FIRST_NEW_ID)) {
            assertNull(stored(ScreenData.File.TRANSACT, id), "after a highest id of '" + highest + "' a transaction " + id);
        }
        assertUnpaid(ACCOUNT_1, "00000001940{");
        return page;
    }

    /**
     * The highest id ends in spaces: '9999999999' and six spaces. The source defines no next id
     * for an id that is not sixteen digits, and none is worked out: nothing is paid. The answer
     * is the form with 'Unable to lookup Transaction...' over the number, the balance and the Y;
     * the transaction file holds its 301 records and no other, and the account is as it was,
     * every byte. The conversation goes on: F4 shows the blank form in the same session. With
     * that record deleted the same payment is made under 0000000996722788.
     */
    @Test
    void aHighestIdThatEndsInSpacesGivesNoNextIdAndNothingIsPaid() throws Exception {
        String highest = "9999999999      ";
        byte[] odd = Cobil00cConversation.purchase(highest);
        writeRecords(data -> data.add(ScreenData.File.TRANSACT, odd));
        WebClient client = browser();
        WebClient.Response lookup = lookupPageOfAccount1(client);
        String issued = session(client);

        WebClient.Response refused = assertNoNextIdAndNothingPaid(client, lookup, highest);
        assertEquals(new String(odd, StandardCharsets.ISO_8859_1), stored(ScreenData.File.TRANSACT, highest));

        WebClient.Response blank = assertEmptyForm(press(client, refused, "F4"));
        assertEquals(issued, session(client), "after the refusal and F4");

        try (VsamSqliteFile transactionFile = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            transactionFile.openIO("TRANSACT");
            transactionFile.readAt(highest.getBytes(StandardCharsets.ISO_8859_1));
            transactionFile.delete(highest.getBytes(StandardCharsets.ISO_8859_1));
        }
        Map<String, Map<String, String>> withoutThatRecord = allRecords();
        assertPaidPage(send(client, blank, ACCOUNT_1, "Y"), PAID_FIRST);
        assertEquals("0000001940{", amountStored(FIRST_NEW_ID));
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertOnlyThesePaymentsAreOnFile(withoutThatRecord,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the payment made once the record with the spaces was deleted");
    }

    /**
     * The highest id holds a letter or a mark of which no digit is made: '99999999AB000000' and
     * '99999999JS000000', letters before the last position; '9999999999999.99', a mark before
     * it; and '999999999999999.', a last character whose code ends in no digit. For each no
     * next id is worked out and nothing is paid: the form with 'Unable to lookup
     * Transaction...' over the number, the balance and the Y; no transaction under any id made
     * of the characters, the record with the odd id unchanged, the account as it was, every
     * byte. The conversation goes on: another number typed over the first, with the Y blanked,
     * is looked up.
     */
    @Test
    void aHighestIdWithLettersOrMarksGivesNoNextIdAndNothingIsPaid() {
        for (String highest : List.of("99999999AB000000", "99999999JS000000", "9999999999999.99", "999999999999999.")) {
            byte[] odd = Cobil00cConversation.purchase(highest);
            writeRecords(data -> data.add(ScreenData.File.TRANSACT, odd));
            WebClient client = browser();
            WebClient.Response lookup = lookupPageOfAccount1(client);

            WebClient.Response refused = assertNoNextIdAndNothingPaid(client, lookup, highest);
            assertEquals(new String(odd, StandardCharsets.ISO_8859_1), stored(ScreenData.File.TRANSACT, highest));

            assertLookupPage(send(client, refused, ACCOUNT_2, ""), ACCOUNT_2, BALANCE_2);
            assertNothingPaidBeside(301);
            assertNoRecordChanged("after a highest id of '" + highest + "' and the lookup of account 2");
        }
    }

    /**
     * The highest id is fifteen digits and a last character that is no digit but whose code, in
     * the character set of the original's files, ends in a digit: that character is read as the
     * digit before one is added, and the payment is made. A is 1 and J is 1, so the new id is
     * 9999999999999992; X is 7, and the new id is 9999999999999998; I is 9, and sixteen nines
     * and one more give 0000000000000000; a blank is 0, and the new id is 9999999999999991. For
     * each: the paid page in green, no line in the log, the transaction under that id with every
     * field of a payment and the unused end of the record read backward, the record with the
     * odd id and every other transaction unchanged, no record 0000000996722788, the account at
     * 0.00 with every other byte as it was, and every other account and the four other files
     * unchanged.
     */
    @Test
    void aLastCharacterThatIsNoDigitInTheHighestIdIsReadAsItsDigitBeforeOneIsAdded() {
        Map<String, String> next = new LinkedHashMap<>();
        next.put("999999999999999A", "9999999999999992");
        next.put("999999999999999J", "9999999999999992");
        next.put("999999999999999X", "9999999999999998");
        next.put("999999999999999I", "0000000000000000");
        next.put("999999999999999 ", "9999999999999991");
        for (Map.Entry<String, String> ids : next.entrySet()) {
            String highest = ids.getKey();
            byte[] odd = Cobil00cConversation.purchase(highest);
            System.arraycopy("KEPT-FROM-THE-LAST-1".getBytes(StandardCharsets.ISO_8859_1), 0, odd, 330, 20);
            writeRecords(data -> data.add(ScreenData.File.TRANSACT, odd));
            Map<String, Map<String, String>> before = allRecords();
            String accountBefore = stored(ScreenData.File.ACCTDAT, ACCOUNT_1);
            WebClient client = browser();
            WebClient.Response page = lookupPageOfAccount1(client);
            WebClient.Response[] answer = new WebClient.Response[1];

            List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

            String when = "after a highest id of '" + highest + "'";
            assertResponseLines(logged, when);
            assertEquals(200, answer[0].status(), when);
            assertPaidPage(answer[0], "Payment successful.  Your Transaction ID is " + ids.getValue() + ".");
            assertEquals(ids.getValue() + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE" + " ".repeat(79)
                    + "0000001940{" + MERCHANT_CARD_AND_TIMESTAMPS + "KEPT-FROM-THE-LAST-1",
                    stored(ScreenData.File.TRANSACT, ids.getValue()), when + ": the new transaction");
            assertEquals(new String(odd, StandardCharsets.ISO_8859_1), stored(ScreenData.File.TRANSACT, highest), when);
            assertNull(stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), when + ": the id behind the sample's last was used");
            assertEquals(302, transactions(), when + ": records on TRANSACT");
            assertEquals("00000000001Y" + "00000000000{" + accountBefore.substring(24),
                    stored(ScreenData.File.ACCTDAT, ACCOUNT_1), when + ": the account");
            assertOnlyThesePaymentsAreOnFile(before,
                    Map.of(ids.getValue(), paymentRecord(ids.getValue(), "0000001940{", CARD_1, "KEPT-FROM-THE-LAST-1")),
                    List.of(ACCOUNT_1), when);
        }
    }

    /**
     * The next payment after an id that was completed from a letter. The file then holds
     * '999999999999999A' and '9999999999999992'; in the key sequence of the original's file a
     * digit stands behind a letter, so the id read backward is 9999999999999992 and the second
     * payment is made under 9999999999999993. Both answers are the paid page in green with no
     * line in the log. Both transactions are on file whole: type, category, source,
     * description, merchant and timestamps of a payment, each with the amount and the card of
     * its own account and the unused end of the record read before it. Both accounts are at 0.00
     * with every other byte as it was; no other transaction, no other account and none of the
     * four other files changed.
     */
    @Test
    void theNextPaymentAfterAnIdCompletedFromALetterGetsTheIdBehindIt() {
        byte[] odd = Cobil00cConversation.purchase("999999999999999A");
        System.arraycopy("KEPT-FROM-THE-LAST-1".getBytes(StandardCharsets.ISO_8859_1), 0, odd, 330, 20);
        writeRecords(data -> data.add(ScreenData.File.TRANSACT, odd));
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response lookup = lookupPageOfAccount1(client);
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, lookup, "Y"));
        assertResponseLines(logged, "the payment after a highest id of '999999999999999A'");
        assertEquals(200, answer[0].status());
        WebClient.Response paid = assertPaidPage(answer[0], "Payment successful.  Your Transaction ID is 9999999999999992.");

        logged = responseLinesLoggedBy(() -> answer[0] = send(client, paid, ACCOUNT_2, "Y"));
        assertResponseLines(logged, "the second payment");
        assertEquals(200, answer[0].status());
        assertPaidPage(answer[0], "Payment successful.  Your Transaction ID is 9999999999999993.");

        Map<String, String> written = new LinkedHashMap<>();
        written.put("9999999999999992", "9999999999999992" + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE"
                + " ".repeat(79) + "0000001940{" + "999999999" + "BILL PAYMENT" + " ".repeat(38) + "N/A" + " ".repeat(47)
                + "N/A" + " ".repeat(7) + "9680294154603697" + "2024-01-15 08:30:00.000000" + "2024-01-15 08:30:00.000000"
                + "KEPT-FROM-THE-LAST-1");
        written.put("9999999999999993", "9999999999999993" + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE"
                + " ".repeat(79) + "0000001580{" + "999999999" + "BILL PAYMENT" + " ".repeat(38) + "N/A" + " ".repeat(47)
                + "N/A" + " ".repeat(7) + "0923877193247330" + "2024-01-15 08:30:00.000000" + "2024-01-15 08:30:00.000000"
                + "KEPT-FROM-THE-LAST-1");
        assertOnlyThesePaymentsAreOnFile(before, written, List.of(ACCOUNT_1, ACCOUNT_2), "after the two payments");
        assertEquals(new String(odd, StandardCharsets.ISO_8859_1), stored(ScreenData.File.TRANSACT, "999999999999999A"));
        assertEquals(303, transactions(), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "the id behind the sample's last was used");
    }

    /**
     * An account with two cards. The read through the alternate index meets a second record
     * with the same account and answers with a condition the program does not name, which is
     * written to the log with its numbers 15 and 140; 'Unable to lookup XREF AIX file...' is
     * sent and replaced, because the program goes on with the first of the two records: the
     * paid page with the success message, the balance 0.00, and the transaction with the lower
     * card number.
     */
    @Test
    void anAccountWithTwoCardsIsPaidWithTheCardOfItsFirstCrossReference() {
        writeRecords(data -> data.add(ScreenData.File.CCXREF,
                Cobil00cConversation.crossReference("4000000000000001", "000000001", ACCOUNT_1)));
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        List<String> logged = responseLinesLoggedBy(() -> assertPaidPage(send(client, page, ACCOUNT_1, "Y"), PAID_FIRST));

        assertResponseLines(logged, "the read of the cross-reference of an account with two cards", response(15, 140));
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertEquals("4000000000000001", stored(ScreenData.File.TRANSACT, FIRST_NEW_ID).substring(262, 278), "TRAN-CARD-NUM");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", "4000000000000001", " ".repeat(20))),
                List.of(ACCOUNT_1), "after the payment of an account with two cards");
    }

    /**
     * The backward read for the highest id fails in a browse that started: the block of the
     * transaction file that holds the last transactions cannot be read, the others can. What
     * the source defines: the read's response is written to the log, once, with the numbers of
     * an input error, 17 and 120 (a browse that could not start would leave two lines, as for a
     * file that is not there); and the form is sent with 'Unable to lookup Transaction...' in
     * red, the number, the balance and the Y, the cursor in the account number, with status
     * 200.
     */
    @Test
    void aBackwardReadThatFailsInAStartedBrowseShowsItsMessage() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        byte[] intact = damageTheBlockOfTheHighestTransaction();
        try {
            WebClient.Response[] answer = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

            assertResponseLines(logged, "the backward read of a block that cannot be read", response(17, 120));
            assertEquals(200, answer[0].status());
            assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...", "ACTIDIN");
        } finally {
            Files.write(ScreenData.File.TRANSACT.in(dir), intact);
        }
        assertNoRecordChanged("after a backward read that failed, with the transaction file put back");
    }

    /**
     * After a backward read that failed no id is worked out: nothing is written and the
     * conversation goes on. The transaction file is looked at as the request left it, with its
     * unreadable block: not a byte of it changed; the account is as it was, every byte. F4 on
     * the page that answered shows the blank form in the same session, and with the file
     * readable again the payment is made under 0000000996722788: its transaction whole, the
     * account with only its balance changed, and every other record of every file as it was
     * before the read failed.
     */
    @Test
    void afterABackwardReadThatFailedNothingIsWrittenAndTheConversationGoesOn() throws IOException {
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response kept = lookupPageOfAccount1(client);
        String issued = session(client);
        String accountBefore = stored(ScreenData.File.ACCTDAT, ACCOUNT_1);
        Path file = ScreenData.File.TRANSACT.in(dir);
        byte[] intact = damageTheBlockOfTheHighestTransaction();
        WebClient.Response refused;
        try {
            byte[] damaged = Files.readAllBytes(file);
            refused = assertForm(confirm(client, kept, "Y"), ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...",
                    "ACTIDIN");
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");
            assertEquals(accountBefore, stored(ScreenData.File.ACCTDAT, ACCOUNT_1), "the account record changed");

            assertEmptyForm(press(client, refused, "F4"));
            assertEquals(issued, session(client), "after the refusal and F4");
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");
        } finally {
            Files.write(file, intact);
        }
        assertNothingPaid();

        assertPaidPage(confirm(client, kept, "Y"), PAID_FIRST);
        assertEquals("0000001940{", amountStored(FIRST_NEW_ID));
        assertOnlyThesePaymentsAreOnFile(before,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the payment made once the file could be read again");
    }

    /**
     * Every file outcome reaches the user as the program's message on the form, with status
     * 200, and a response the program does not name is written to the log with its numbers, 19
     * and 60 for a file that is not there. A transaction file that is not there: the start of
     * the browse and the read that follows it each leave their line, and the form shows 'Unable
     * to lookup Transaction...' with nothing written. An account file that is not there: one
     * line, 'Unable to lookup Account...'. A cross-reference that is not there: one line, and
     * the payment completed with the success message.
     */
    @Test
    void aFileThatIsNotThereIsAnsweredOnTheFormWithItsMessage() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        WebClient.Response[] answer = new WebClient.Response[1];

        Files.delete(ScreenData.File.TRANSACT.in(dir));
        List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));
        assertResponseLines(logged, "a transaction file that is not there", response(19, 60), response(19, 60));
        assertEquals(200, answer[0].status());
        assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...", "ACTIDIN");
        assertUnpaid(ACCOUNT_1, "00000001940{");

        writeRecords(data -> {});
        WebClient second = browser();
        WebClient.Response pageOfSecond = lookupPageOfAccount1(second);
        Files.delete(ScreenData.File.ACCTDAT.in(dir));
        logged = responseLinesLoggedBy(() -> answer[0] = confirm(second, pageOfSecond, "Y"));
        assertResponseLines(logged, "an account file that is not there", response(19, 60));
        assertEquals(200, answer[0].status());
        assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Account...", "ACTIDIN");
        assertEquals(300, transactions(), "records on TRANSACT");

        writeRecords(data -> {});
        WebClient third = browser();
        WebClient.Response pageOfThird = lookupPageOfAccount1(third);
        Files.delete(ScreenData.File.CCXREF.in(dir));
        Files.deleteIfExists(dir.resolve("cxacaix.sqlite"));
        logged = responseLinesLoggedBy(() -> answer[0] = confirm(third, pageOfThird, "Y"));
        assertResponseLines(logged, "a cross-reference that is not there", response(19, 60));
        assertEquals(200, answer[0].status());
        assertPaidPage(answer[0], PAID_FIRST);
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
    }

    /**
     * After the page of a browse that could not start the conversation is over. The task of the
     * original ends abnormally when it ends a browse that never started, behind its last send:
     * it names no next transaction and keeps no communication area, and with that the signed-on
     * user is gone. So the page with 'Unable to lookup Transaction...' is the answer, with
     * status 200, and every key sent from it, from the page the payment was confirmed from or
     * from a page of a second tab is a start with nothing carried over, answered by sign-on;
     * nothing is paid, with the file back in place too. Signing on again and option 10 show the
     * form, a lookup works and so does a payment: its transaction whole, the account with only
     * its balance changed, every other record of every file as the fixture wrote it.
     */
    @Test
    void afterABrowseThatCouldNotStartTheConversationIsOver() throws IOException {
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response kept = lookupPageOfAccount1(client);
        WebClient.Response secondTab = assertLookupPage(lookUp(client, assertEmptyForm(client.get(BILL)), ACCOUNT_2),
                ACCOUNT_2, BALANCE_2);
        Files.delete(ScreenData.File.TRANSACT.in(dir));
        WebClient.Response answer = confirm(client, kept, "Y");
        assertEquals(200, answer.status(), "the page of the ended task is the answer itself");
        WebClient.Response last = assertForm(answer, ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...", "ACTIDIN");
        assertNoRecordChangedIn("after a payment whose browse could not start", ScreenData.File.ACCTDAT,
                ScreenData.File.CCXREF, ScreenData.File.CARDDAT, ScreenData.File.CUSTDAT, ScreenData.File.USRSEC);
        writeRecords(data -> {});

        assertTheConversationIsOver(client, last, kept, secondTab);
        assertNothingPaid();

        WebClient.Response again = assertLookupPage(lookUp(client, openBillPayment(client), ACCOUNT_1), ACCOUNT_1, BALANCE_1);
        assertPaidPage(confirm(client, again, "Y"), PAID_FIRST);
        assertOnlyThesePaymentsAreOnFile(before,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after the payment of the new conversation");
    }

    /**
     * The start of the browse answers "not found". The program sends 'Transaction ID NOT
     * found...' and goes on: the backward read has no browse to read in and is refused, which
     * is written to the log with its numbers, 16 and 41, and its message replaces the first;
     * the start itself, a response the program names, leaves no line. The answer is the form
     * with 'Unable to lookup Transaction...' in red, the number, the balance and the Y, the
     * cursor in the account number, with status 200. Nothing is written, and the conversation
     * is over as after every browse that could not start.
     */
    @Test
    void aBrowseStartThatFindsNothingEndsThePaymentWithTheMessageOfTheRead() {
        WebClient client = browserOfTheApplicationWithAnswers();
        WebClient.Response kept = lookupPageOfAccount1(client);
        Map<String, Map<String, String>> before = allRecords();
        WebClient.Response[] answer = new WebClient.Response[1];
        List<String> logged;
        Cobil00cTransactionFileAnswers.answerNext(Cobil00cTransactionFileAnswers.Answer.START_NOT_FOUND);
        try {
            logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, kept, "Y"));
        } finally {
            Cobil00cTransactionFileAnswers.answerNext(Cobil00cTransactionFileAnswers.Answer.AS_THE_FILE);
        }

        assertResponseLines(logged, "a browse start that finds nothing and the read behind it", response(16, 41));
        assertEquals(200, answer[0].status(), "the page of the ended task is the answer itself");
        WebClient.Response last = assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to lookup Transaction...", "ACTIDIN");
        assertEquals(before, allRecords(), "a record changed");

        assertTheConversationIsOver(client, last, kept);
        assertNothingPaid();
    }

    /**
     * The write of the new transaction answers DUPKEY. The program names that response beside
     * the one for a key that is on file and answers both alike: 'Tran ID already exist...' in
     * red over the number, the balance and the Y, with the cursor in the account number and no
     * line in the log. No transaction is written, yet the amount is taken off and the account
     * is rewritten: its balance is 0.00 and every other byte of its record is as it was; no
     * other account and no other file changes. The conversation goes on: Enter with nothing
     * touched is 'You have nothing to pay...' and changes no record.
     */
    @Test
    void aWriteAnsweredWithADuplicateKeyIsRefusedLikeAnIdThatIsOnFile() {
        WebClient client = browserOfTheApplicationWithAnswers();
        WebClient.Response kept = lookupPageOfAccount1(client);
        Map<String, Map<String, String>> before = allRecords();
        Map<String, String> transactionsBefore = before.get("TRANSACT");
        String accountBefore = stored(ScreenData.File.ACCTDAT, ACCOUNT_1);
        assertEquals("00000000001Y" + "00000001940{", accountBefore.substring(0, 24), "the account before the payment");
        WebClient.Response[] answer = new WebClient.Response[1];
        List<String> logged;
        Cobil00cTransactionFileAnswers.answerNext(Cobil00cTransactionFileAnswers.Answer.WRITE_DUPLICATE_KEY);
        try {
            logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, kept, "Y"));
        } finally {
            Cobil00cTransactionFileAnswers.answerNext(Cobil00cTransactionFileAnswers.Answer.AS_THE_FILE);
        }

        assertResponseLines(logged, "a write answered with a duplicate key");
        assertEquals(200, answer[0].status());
        WebClient.Response refused = assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Tran ID already exist...", "ACTIDIN");
        Map<String, Map<String, String>> after = allRecords();
        assertEquals(transactionsBefore, after.get("TRANSACT"), "the transaction file changed");
        assertEquals("00000000001Y" + "00000000000{" + accountBefore.substring(24),
                stored(ScreenData.File.ACCTDAT, ACCOUNT_1), "the account rewritten");
        Map<String, String> accountsBeside = new LinkedHashMap<>(after.get("ACCTDAT"));
        accountsBeside.remove(hex(ACCOUNT_1));
        Map<String, String> accountsBesideBefore = new LinkedHashMap<>(before.get("ACCTDAT"));
        accountsBesideBefore.remove(hex(ACCOUNT_1));
        assertEquals(accountsBesideBefore, accountsBeside, "another account changed");
        for (String file : List.of("CCXREF", "CARDDAT", "CUSTDAT", "USRSEC")) {
            assertEquals(before.get(file), after.get(file), file + " changed");
        }

        assertForm(press(client, refused, "ENTER"), ACCOUNT_1, "+0000000000.00", "Y", NOTHING_TO_PAY, "ACTIDIN");
        assertEquals(after, allRecords(), "a record changed on the Enter that followed");
    }

    // ------------------------------------------------------------------ a payment that fails half way

    /**
     * A rewrite that fails after the transaction was written: the account file can be read and
     * cannot be written. The answer is the form with 'Unable to Update Account...' over the
     * fields the write blanked, with the cursor in the account number, and in the green the
     * write moved before its own message: the kind is "success" although the text is a refusal.
     * The response of the rewrite is written to the log, 16 and 20. The transaction is on file
     * and the account keeps its balance. The next key is answered from a new page, in red.
     */
    @Test
    void aRewriteThatFailsAfterTheWriteIsShownInTheGreenOfThePayment() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        makeReadOnly(ScreenData.File.ACCTDAT);
        try {
            WebClient.Response[] answer = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

            assertResponseLines(logged, "the rewrite of an account file that cannot be written", response(16, 20));
            assertEquals(200, answer[0].status());
            WebClient.Response failed = assertFormOfKind(answer[0], "", "", "", "Unable to Update Account...", "success",
                    "ACTIDIN");
            assertEquals("0000001940{", amountStored(FIRST_NEW_ID));
            assertUnpaid(ACCOUNT_1, "00000001940{");

            assertForm(press(client, failed, "F5"), "", "", "", INVALID_KEY, "ACTIDIN");
            assertForm(press(client, failed, "ENTER"), "", "", "", EMPTY_ACCOUNT, "ACTIDIN");

            WebClient.Response again = assertFormOfKind(send(client, failed, ACCOUNT_1, "Y"), "", "", "",
                    "Unable to Update Account...", "success", "ACTIDIN");
            assertEquals("0000001940{", amountStored(SECOND_NEW_ID));
            assertEquals(302, transactions(), "records on TRANSACT");
            assertLookupPage(lookUp(client, again, ACCOUNT_1), ACCOUNT_1, BALANCE_1);
            Map<String, String> payments = new LinkedHashMap<>();
            payments.put(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)));
            payments.put(SECOND_NEW_ID, paymentRecord(SECOND_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)));
            assertOnlyThesePaymentsAreOnFile(asWritten, payments, List.of(),
                    "after two payments whose rewrite failed: both transactions and no account changed");
        } finally {
            makeWritable(ScreenData.File.ACCTDAT);
        }
    }

    /**
     * A rewrite that finds the account gone after the transaction was written. The payment
     * waits for the transaction file, which another holder has in use; meanwhile the account is
     * deleted; then the file is free. The read for update was made before, so the payment goes
     * on: the transaction is written and the rewrite answers "not found". The answer is the form
     * with 'Account ID NOT found...' over the fields the write blanked, with the cursor in the
     * account number, in the green the write moved: kind "success". The program names this
     * response and writes no line to the log. The transaction is on file; the account is not.
     * Nothing is undone and nothing else is written: the transaction holds every field of a
     * payment, all 350 bytes; the 300 other transactions, the 49 other accounts and the four
     * other files are as they were.
     */
    @Test
    void aRewriteThatFindsTheAccountGoneAfterTheWriteIsShownInTheGreenOfThePayment() throws Exception {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        Map<String, Map<String, String>> before = allRecords();
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(() -> {
            try (Connection holder = DriverManager.getConnection("jdbc:sqlite:" + ScreenData.File.TRANSACT.in(dir));
                    Statement holding = holder.createStatement()) {
                holding.execute("BEGIN EXCLUSIVE");
                CompletableFuture<WebClient.Response> payment = CompletableFuture.supplyAsync(() -> confirm(client, page, "Y"));
                Thread.sleep(1000);
                try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
                    accounts.openIO("ACCTDAT");
                    accounts.readAt(ACCOUNT_1.getBytes(StandardCharsets.ISO_8859_1));
                    accounts.delete(ACCOUNT_1.getBytes(StandardCharsets.ISO_8859_1));
                }
                holding.execute("COMMIT");
                answer[0] = payment.get(30, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        assertResponseLines(logged, "a rewrite that finds the account gone");
        assertEquals(200, answer[0].status());
        assertFormOfKind(answer[0], "", "", "", "Account ID NOT found...", "success", "ACTIDIN");
        assertEquals("0000001940{", amountStored(FIRST_NEW_ID));
        assertEquals(CARD_1, stored(ScreenData.File.TRANSACT, FIRST_NEW_ID).substring(262, 278), "TRAN-CARD-NUM");
        assertNull(stored(ScreenData.File.ACCTDAT, ACCOUNT_1), "the deleted account is on file again");
        assertEquals(301, transactions(), "records on TRANSACT");

        Map<String, Map<String, String>> after = allRecords();
        Map<String, String> transactionsBeside = new LinkedHashMap<>(after.get("TRANSACT"));
        assertEquals(paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)),
                text(transactionsBeside.remove(hex(FIRST_NEW_ID))), "the transaction written before the rewrite");
        assertEquals(new LinkedHashMap<>(before.get("TRANSACT")), transactionsBeside, "another transaction changed");
        Map<String, String> accountsBesideBefore = new LinkedHashMap<>(before.get("ACCTDAT"));
        assertEquals("00000000001Y" + "00000001940{", text(accountsBesideBefore.remove(hex(ACCOUNT_1))).substring(0, 24),
                "the account before the payment");
        assertEquals(accountsBesideBefore, new LinkedHashMap<>(after.get("ACCTDAT")),
                "the account file holds another record than the 49 beside the deleted one, or one of them changed");
        for (String file : List.of("CCXREF", "CARDDAT", "CUSTDAT", "USRSEC")) {
            assertEquals(before.get(file), after.get(file), file + " changed");
        }
    }

    /**
     * A rewrite that fails after a write that was refused: neither file can be written. The
     * refused write clears no field and moves no color, so the message of the rewrite, 'Unable
     * to Update Account...', is shown in red, kind "error", over the number, the balance and
     * the Y, with the cursor in the account number. Both responses are written to the log, 16
     * and 20 each. Nothing is written to either file. The kind and the fields follow from
     * whether the write was made, not from the text of the message.
     */
    @Test
    void aRewriteThatFailsAfterARefusedWriteIsShownInRedOverTheFieldsKept() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        makeReadOnly(ScreenData.File.TRANSACT);
        makeReadOnly(ScreenData.File.ACCTDAT);
        try {
            WebClient.Response[] answer = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

            assertResponseLines(logged, "the write and the rewrite when neither file can be written", response(16, 20),
                    response(16, 20));
            assertEquals(200, answer[0].status());
            assertFormOfKind(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to Update Account...", "error", "ACTIDIN");
            assertNothingPaid();
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
            makeWritable(ScreenData.File.ACCTDAT);
        }
    }

    /**
     * A write that is refused for a response the program does not name: the transaction file can
     * be browsed and cannot be written. 'Unable to Add Bill pay Transaction...' in red over the
     * number, the balance and the Y; the response is written to the log, 16 and 20; no
     * transaction is written and the account's balance is 0.00 all the same.
     */
    @Test
    void aWriteThatIsRefusedIsShownInRedAndStillClearsTheDebt() throws IOException {
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        makeReadOnly(ScreenData.File.TRANSACT);
        try {
            WebClient.Response[] answer = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

            assertResponseLines(logged, "the write to a transaction file that cannot be written", response(16, 20));
            assertEquals(200, answer[0].status());
            assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Unable to Add Bill pay Transaction...", "ACTIDIN");
            assertEquals(300, transactions(), "records on TRANSACT");
            assertEquals("00000000000{", balanceStored(ACCOUNT_1));
            assertOnlyThesePaymentsAreOnFile(asWritten, Map.of(), List.of(ACCOUNT_1), "after a write that was refused");
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
        }
    }

    /**
     * An id that is on file already: 'Tran ID already exist...' in red over the number, the
     * balance and the Y, with the cursor in the account number; no transaction is written and
     * the account's balance is 0.00. The program names this response, the one a write gives for
     * a key that is on file, and writes nothing to the log for it. Every transaction is as it
     * was, the account has only its balance changed, and every other account and the four
     * other files are as they were.
     */
    @Test
    void anIdThatIsOnFileAlreadyIsShownInRedAndLeavesNoLineInTheLog() {
        writeRecords(data -> {
            data.add(ScreenData.File.TRANSACT, Cobil00cConversation.purchase("9999999999999999"));
            data.add(ScreenData.File.TRANSACT, Cobil00cConversation.purchase("0000000000000000"));
        });
        Map<String, Map<String, String>> before = allRecords();
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(() -> answer[0] = confirm(client, page, "Y"));

        assertResponseLines(logged, "a write whose key is on file");
        assertEquals(200, answer[0].status());
        assertForm(answer[0], ACCOUNT_1, BALANCE_1, "Y", "Tran ID already exist...", "ACTIDIN");
        assertEquals(302, transactions(), "records on TRANSACT");
        assertEquals("00000000000{", balanceStored(ACCOUNT_1));
        assertOnlyThesePaymentsAreOnFile(before, Map.of(), List.of(ACCOUNT_1), "after a write whose key is on file");
    }

    /**
     * The responses the program names leave no line in the log: a lookup, a number no account
     * has, an account with nothing to pay, a payment, a payment of an account with no
     * cross-reference, an invalid key and F4 are answered without one.
     */
    @Test
    void answersToResponsesTheProgramNamesLeaveNoLineInTheLog() throws Exception {
        setBalance("00000000003", "0.00");
        WebClient client = browser();
        WebClient.Response opened = openBillPayment(client);
        try (VsamSqliteFile byCard = new VsamSqliteFile(ScreenData.File.CCXREF.in(dir).toString())) {
            byCard.openIO("CCXREF");
            byCard.readAt(CARD_2.getBytes(StandardCharsets.ISO_8859_1));
            byCard.delete(CARD_2.getBytes(StandardCharsets.ISO_8859_1));
        }

        List<String> logged = responseLinesLoggedBy(() -> {
            WebClient.Response page = assertLookupPage(lookUp(client, opened, ACCOUNT_1), ACCOUNT_1, BALANCE_1);
            page = assertForm(lookUp(client, page, "99999999999"), "99999999999", BALANCE_1, "", NOT_FOUND, "ACTIDIN");
            page = assertForm(lookUp(client, page, "00000000003"), "00000000003", "+0000000000.00", "", NOTHING_TO_PAY,
                    "ACTIDIN");
            page = assertPaidPage(send(client, page, ACCOUNT_1, "Y"), PAID_FIRST);
            page = assertPaidPage(send(client, page, ACCOUNT_2, "Y"), PAID_SECOND);
            page = assertForm(press(client, page, "F5"), "", "", "", INVALID_KEY, "ACTIDIN");
            assertEmptyForm(press(client, page, "F4"));
        });

        assertResponseLines(logged, "answers to responses the program names");
        assertEquals("00000000000{", balanceStored(ACCOUNT_2));
    }

    // ------------------------------------------------------------------ the bytes a payment stores

    /**
     * The transaction of a payment as stored, all 350 bytes: the amount is signed zoned decimal
     * with the sign in its last byte, 194.00 as '0000001940{', and the unused end is blank like
     * that of the record read before it. The account's balance of 0.00 is stored as
     * '00000000000{' and every other byte of the account is as it was.
     */
    @Test
    void theRecordsOfAPaymentAsStored() {
        String accountBefore = stored(ScreenData.File.ACCTDAT, ACCOUNT_1);
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);

        assertEquals("0000000996722788" + "02" + "0002" + "POS TERM  " + "BILL PAYMENT - ONLINE" + " ".repeat(79)
                + "0000001940{" + MERCHANT_CARD_AND_TIMESTAMPS + " ".repeat(20), stored(ScreenData.File.TRANSACT, FIRST_NEW_ID));
        assertEquals("00000000001Y" + "00000000000{" + accountBefore.substring(24), stored(ScreenData.File.ACCTDAT, ACCOUNT_1));
        assertEquals("00000000001Y" + "00000001940{", accountBefore.substring(0, 24), "the account before the payment");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20))), List.of(ACCOUNT_1),
                "after one payment");
    }

    /**
     * The sign byte of the amount for each last digit that is paid here: 0.01 is stored as
     * '0000000000A', 1234.56 as '0000012345F', 500.05 as '0000005000E', 999999999.99 as
     * '9999999999I', and 250.75 as '0000002507E'; each balance afterward is '00000000000{'.
     */
    @Test
    void theAmountIsStoredWithItsSignInTheLastByte() throws Exception {
        setBalance("00000000001", "0.01");
        setBalance("00000000002", "1234.56");
        setBalance("00000000003", "500.05");
        setBalance("00000000004", "999999999.99");
        setBalance("00000000005", "250.75");
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);
        Map<String, String> amounts = new LinkedHashMap<>();
        amounts.put("0000000996722788", "0000000000A");
        amounts.put("0000000996722789", "0000012345F");
        amounts.put("0000000996722790", "0000005000E");
        amounts.put("0000000996722791", "9999999999I");
        amounts.put("0000000996722792", "0000002507E");

        int account = 1;
        for (Map.Entry<String, String> payment : amounts.entrySet()) {
            String number = "0000000000" + account++;
            page = assertPaidPage(send(client, page, number, "Y"),
                    "Payment successful.  Your Transaction ID is " + payment.getKey() + ".");
            assertEquals(payment.getValue(), amountStored(payment.getKey()), "amount of the payment of account " + number);
            assertEquals("00000000000{", balanceStored(number), "balance of account " + number);
        }
    }

    /**
     * A balance of 1234567890.12 as stored after its payment: the amount keeps nine digits
     * before the point, '2345678901B', and the balance keeps the billion,
     * '10000000000{'; a further payment stores an amount of zero, '0000000000{', and leaves the
     * balance.
     */
    @Test
    void aBalanceOfTenDigitsAsStoredAfterItsPayment() throws Exception {
        setBalance(ACCOUNT_1, "1234567890.12");
        WebClient client = browser();
        WebClient.Response page = openBillPayment(client);

        page = assertPaidPage(send(client, page, ACCOUNT_1, "Y"), PAID_FIRST);
        assertEquals("2345678901B", amountStored(FIRST_NEW_ID));
        assertEquals("10000000000{", balanceStored(ACCOUNT_1));

        page = assertLookupPage(lookUp(client, page, ACCOUNT_1), ACCOUNT_1, "+1000000000.00");
        assertPaidPage(confirm(client, page, "Y"), PAID_SECOND);
        assertEquals("0000000000{", amountStored(SECOND_NEW_ID));
        assertEquals("10000000000{", balanceStored(ACCOUNT_1));
    }

    // ------------------------------------------------------------------ the moment of each send and of each payment

    /**
     * A clock the test moves. An application started with this class among its sources takes
     * it in place of its own, so that two requests of one conversation happen at two moments.
     */
    static class MovableClock {

        private static final AtomicReference<Instant> NOW = new AtomicReference<>();

        static void moveTo(String moment) {
            NOW.set(Instant.parse(moment));
        }

        @Bean
        @Primary
        Clock clockTheTestMoves() {
            return new Clock() {
                @Override
                public ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Clock withZone(ZoneId zone) {
                    return this;
                }

                @Override
                public Instant instant() {
                    return NOW.get();
                }
            };
        }
    }

    /**
     * The header shows the date and the time of each send, and a payment is stamped with its
     * own moment, not with that of the arrival or of the lookup: the program takes the current
     * date anew in POPULATE-HEADER-INFO, which every send performs, asks for the time again in
     * GET-CURRENT-TIMESTAMP when it pays, and keeps neither between two keys. In one
     * conversation, with the clock moved between the keys: the form arrives two seconds before
     * the end of 2024 and shows 12/31/24 and 23:59:58; the lookup of account 1, five seconds
     * later, shows 01/01/25 and 00:00:03; a confirmation of X is refused under 00:00:41; F5 in
     * the afternoon shows 13:05:09; nothing is written so far. The payment confirmed on 7
     * March is answered under 03/07/25 and 08:04:05 and both timestamps of its transaction are
     * '2025-03-07 08:04:05.000000'; account 2, paid a second later from the page that answered,
     * is stamped '2025-03-07 08:04:06.000000' under 08:04:06; F4 in the last second of 2025
     * shows 12/31/25 and 23:59:59. Every answer is otherwise the answer of that key; the two
     * transactions are on file whole, the two accounts have only their balance changed, and
     * nothing else is written.
     */
    @Test
    void everyAnswerShowsTheMomentOfItsSendAndAPaymentIsStampedWithItsOwn() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            Map<String, Map<String, String>> before = allRecords();
            WebClient.Response page = assertSentAt("12/31/24", "23:59:58",
                    assertFieldsOfForm(takeOptionTen(client, "USER0001"), "", "", "", "", null, "ACTIDIN"));

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = assertSentAt("01/01/25", "00:00:03", assertFieldsOfForm(lookUp(client, page, ACCOUNT_1),
                    ACCOUNT_1, BALANCE_1, "", CONFIRM_REQUEST, "error", "CONFIRM"));

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = assertSentAt("01/01/25", "00:00:41", assertFieldsOfForm(confirm(client, page, "X"),
                    ACCOUNT_1, BALANCE_1, "X", INVALID_CONFIRMATION, "error", "CONFIRM"));

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = assertSentAt("01/01/25", "13:05:09", assertFieldsOfForm(press(client, page, "F5"),
                    ACCOUNT_1, BALANCE_1, "X", INVALID_KEY, "error", "ACTIDIN"));
            assertEquals(before, allRecords(), "a record changed before the payment was confirmed");

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = assertSentAt("03/07/25", "08:04:05", assertFieldsOfForm(confirm(client, page, "Y"),
                    "", "", "", PAID_FIRST, "success", "ACTIDIN"));
            assertEquals(paymentRecordOf("2025-03-07 08:04:05.000000", FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)),
                    stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "the transaction of the payment of 7 March, 08:04:05");

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            page = assertSentAt("03/07/25", "08:04:06", assertFieldsOfForm(send(client, page, ACCOUNT_2, "Y"),
                    "", "", "", PAID_SECOND, "success", "ACTIDIN"));

            MovableClock.moveTo("2025-12-31T23:59:59Z");
            assertSentAt("12/31/25", "23:59:59",
                    assertFieldsOfForm(press(client, page, "F4"), "", "", "", "", null, "ACTIDIN"));

            Map<String, String> payments = new LinkedHashMap<>();
            payments.put(FIRST_NEW_ID,
                    paymentRecordOf("2025-03-07 08:04:05.000000", FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20)));
            payments.put(SECOND_NEW_ID,
                    paymentRecordOf("2025-03-07 08:04:06.000000", SECOND_NEW_ID, "0000001580{", CARD_2, " ".repeat(20)));
            assertOnlyThesePaymentsAreOnFile(before, payments, List.of(ACCOUNT_1, ACCOUNT_2),
                    "after two payments at two moments");
        }
    }

    // ------------------------------------------------------------------ bytes the program gives no value

    /**
     * A payment made without a cross-reference writes every byte the program defines. The
     * program goes on when the read of the cross-reference finds no record or cannot be made
     * (COBIL00C READ-CXACAIX-FILE 410-435 sets nothing but the message), and moves a card
     * number no read has filled to the transaction (225): those sixteen bytes are storage the
     * program gives no value. Everything else is that of any payment. Twice, each on files
     * written anew: with the cross-reference of account 1 removed, and with the cross-reference
     * file not there. Each time Y on the page that asks for the confirmation is answered with
     * the paid page, 'Payment successful.  Your Transaction ID is 0000000996722788.', and the
     * transaction holds, in its 350 bytes, the id, type '02', category '0002', source 'POS
     * TERM', the description, the amount 194.00 as '0000001940{', the merchant, both
     * timestamps and the blank unused end of the record read before it; the account has only
     * its balance changed, to '00000000000{'; every other record of every file is as it was.
     * The card number is asserted as sixteen blanks: that is what this application leaves
     * where the program defines nothing, not a value the program requires.
     */
    @Test
    void aPaymentWithoutACrossReferenceKeepsEveryDefinedRecordByte() throws Exception {
        String payment = paymentRecord(FIRST_NEW_ID, "0000001940{", " ".repeat(16), " ".repeat(20));

        try (VsamSqliteFile byCard = new VsamSqliteFile(ScreenData.File.CCXREF.in(dir).toString())) {
            byCard.openIO("CCXREF");
            byCard.readAt(CARD_1.getBytes(StandardCharsets.ISO_8859_1));
            byCard.delete(CARD_1.getBytes(StandardCharsets.ISO_8859_1));
        }
        Map<String, Map<String, String>> withoutTheCard = allRecords();
        assertNull(stored(ScreenData.File.CCXREF, CARD_1), "the cross-reference of account 1 is still on file");
        WebClient client = browser();
        assertPaidPage(confirm(client, lookupPageOfAccount1(client), "Y"), PAID_FIRST);
        assertEquals(payment, stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "the transaction of an account with no card");
        assertOnlyThesePaymentsAreOnFile(withoutTheCard, Map.of(FIRST_NEW_ID, payment), List.of(ACCOUNT_1),
                "after the payment of an account with no card");

        writeRecords(data -> {});
        WebClient second = browser();
        WebClient.Response pageOfSecond = lookupPageOfAccount1(second);
        Path crossReferences = ScreenData.File.CCXREF.in(dir);
        Path crossReferencesByAccount = dir.resolve("cxacaix.sqlite");
        byte[] crossReferencesKept = Files.readAllBytes(crossReferences);
        byte[] crossReferencesByAccountKept = Files.readAllBytes(crossReferencesByAccount);
        Files.delete(crossReferences);
        Files.delete(crossReferencesByAccount);
        try {
            assertPaidPage(confirm(second, pageOfSecond, "Y"), PAID_FIRST);
            assertTrue(allRecords().getOrDefault("CCXREF", Map.of()).isEmpty(), "a cross-reference was written");
        } finally {
            Files.write(crossReferences, crossReferencesKept);
            Files.write(crossReferencesByAccount, crossReferencesByAccountKept);
        }
        assertEquals(payment, stored(ScreenData.File.TRANSACT, FIRST_NEW_ID), "the transaction made with no cross-reference file");
        assertOnlyThesePaymentsAreOnFile(asWritten, Map.of(FIRST_NEW_ID, payment), List.of(ACCOUNT_1),
                "after the payment made with no cross-reference file, the file put back");
    }

    /** Leaves the transaction file with no record in it. */
    private static void emptyTheTransactionFile() throws Exception {
        String file = ScreenData.File.TRANSACT.in(dir).toString();
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(file)) {
            admin.deleteCluster("TRANSACT");
            admin.defineCluster(VsamClusterDefinition.builder("TRANSACT").primaryKey("pk", 0, 16).build());
        }
    }

    /**
     * Payments on a transaction file with no record. The first gets the id 0000000000000001:
     * no record was read backward, so the unused end of its record (bytes 330-349, which
     * INITIALIZE leaves alone) is storage the program gives no value. The second reads the
     * first backward and gets 0000000000000002, and its unused end is that of the first, as
     * after every read (COBIL00C 214-218). Account 1 and then account 2 are paid from the same
     * form: each answer is the paid page with its own id; the file holds precisely those two
     * records, each whole, with 194.00 as '0000001940{' and card 9680294154603697, and with
     * 158.00 as '0000001580{' and card 0923877193247330; both accounts have only their balance
     * changed, to '00000000000{'; every other record of every file is as it was. The unused
     * end of the first record is asserted as twenty blanks: that is what this application
     * leaves where the program defines nothing, not a value the program requires. That the
     * second record carries the same twenty bytes is the program's.
     */
    @Test
    void paymentsOnAnEmptyTransactionFileKeepTheFirstPaymentsUnusedEnd() throws Exception {
        emptyTheTransactionFile();
        Map<String, Map<String, String>> emptied = allRecords();
        assertEquals(0, transactions(), "records on TRANSACT before the first payment");
        WebClient client = browser();
        WebClient.Response page = lookupPageOfAccount1(client);

        page = assertPaidPage(confirm(client, page, "Y"), "Payment successful.  Your Transaction ID is 0000000000000001.");
        String first = paymentRecord("0000000000000001", "0000001940{", CARD_1, " ".repeat(20));
        assertEquals(first, stored(ScreenData.File.TRANSACT, "0000000000000001"), "the first transaction of the file");
        assertEquals(1, transactions(), "records on TRANSACT after the first payment");

        assertPaidPage(send(client, page, ACCOUNT_2, "Y"), "Payment successful.  Your Transaction ID is 0000000000000002.");
        String second = paymentRecord("0000000000000002", "0000001580{", CARD_2, " ".repeat(20));
        assertEquals(second, stored(ScreenData.File.TRANSACT, "0000000000000002"), "the second transaction of the file");
        assertEquals(stored(ScreenData.File.TRANSACT, "0000000000000001").substring(330),
                stored(ScreenData.File.TRANSACT, "0000000000000002").substring(330),
                "the unused end of the second record is not that of the first");
        assertEquals(2, transactions(), "records on TRANSACT after the second payment");

        Map<String, String> payments = new LinkedHashMap<>();
        payments.put("0000000000000001", first);
        payments.put("0000000000000002", second);
        assertOnlyThesePaymentsAreOnFile(emptied, payments, List.of(ACCOUNT_1, ACCOUNT_2),
                "after two payments on a transaction file that held no record");
    }

    // ------------------------------------------------------------------ the moments within one payment

    /**
     * A transaction file whose work takes time. An application started with this class and
     * {@link MovableClock} among its sources moves the clock while a payment is made, when told
     * to: to one moment when the record of the new transaction is asked for, behind the
     * backward read for the highest id, and to another as soon as that record is made, before
     * it is written.
     */
    static class TransactionFileThatTakesTime {

        private static final AtomicReference<String[]> MOMENTS = new AtomicReference<>();

        /** Tells the file the two moments of the next payment. */
        static void take(String whenTheRecordIsAskedFor, String whenItIsWritten) {
            MOMENTS.set(new String[] {whenTheRecordIsAskedFor, whenItIsWritten});
        }

        @Bean
        @Primary
        TransactionRepository transactionFileThatTakesTime(DataFiles files) {
            return new TransactionRepository(files) {
                @Override
                public AddNextResult addNext(Function<String, TransactionRecord> record) {
                    String[] moments = MOMENTS.getAndSet(null);
                    if (moments == null) {
                        return super.addNext(record);
                    }
                    return super.addNext(id -> {
                        MovableClock.moveTo(moments[0]);
                        TransactionRecord made = record.apply(id);
                        MovableClock.moveTo(moments[1]);
                        return made;
                    });
                }
            };
        }
    }

    /**
     * Within one payment the program reads the clock twice, and each reading is its own: the
     * two timestamps are taken when the record is filled, behind the backward read for the
     * highest id and before the write (COBIL00C PROCESS-ENTER-KEY 230, between 215 and 233);
     * the date and the time of the header are taken by the send that answers, after the write
     * and the rewrite of the account (POPULATE-HEADER-INFO 321, performed at 291). Neither is
     * the moment the key arrived. Account 1 is looked up at 23:40:00 on the last day of 2024.
     * The confirming Enter arrives at 23:59:57; the record is filled at 23:59:59; the write
     * and what follows it happen two seconds into 2025. Both timestamps of the transaction are
     * '2024-12-31 23:59:59.000000' and the paid page is answered under 01/01/25 and 00:00:02.
     * The transaction is otherwise that of any payment, the account has only its balance
     * changed, and nothing else is written.
     */
    @Test
    void aPaymentIsStampedWhenItsRecordIsFilledAndAnsweredUnderTheMomentOfItsSend() {
        MovableClock.moveTo("2024-12-31T23:40:00Z");
        String sources = MovableClock.class.getName() + "," + TransactionFileThatTakesTime.class.getName();
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", sources))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = assertSentAt("12/31/24", "23:40:00", assertFieldsOfForm(
                    lookUp(client, takeOptionTen(client, "USER0001"), ACCOUNT_1), ACCOUNT_1, BALANCE_1, "", CONFIRM_REQUEST,
                    "error", "CONFIRM"));
            assertNoRecordChanged("after the lookup");

            MovableClock.moveTo("2024-12-31T23:59:57Z");
            TransactionFileThatTakesTime.take("2024-12-31T23:59:59Z", "2025-01-01T00:00:02Z");
            assertSentAt("01/01/25", "00:00:02", assertFieldsOfForm(confirm(client, page, "Y"),
                    "", "", "", PAID_FIRST, "success", "ACTIDIN"));

            String payment = paymentRecordOf("2024-12-31 23:59:59.000000", FIRST_NEW_ID, "0000001940{", CARD_1, " ".repeat(20));
            assertEquals(payment, stored(ScreenData.File.TRANSACT, FIRST_NEW_ID),
                    "the transaction of a payment whose record was filled at 23:59:59 and written after midnight");
            assertOnlyThesePaymentsAreOnFile(asWritten, Map.of(FIRST_NEW_ID, payment), List.of(ACCOUNT_1),
                    "after a payment that began in one year and was answered in the next");
        }
    }

    // ------------------------------------------------------------------ what a payment leaves of the account

    /** Writes text over part of a record, byte for character. */
    private static void overwrite(byte[] record, int from, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(bytes, 0, record, from, bytes.length);
    }

    /**
     * A payment rewrites the account record it read with a new balance and leaves every other
     * byte as it was read, whatever it holds (COBIL00C 345-354 reads ACCOUNT-RECORD, 234
     * computes ACCT-CURR-BAL alone, 379-385 rewrites the same area). Account 00000000060 owes
     * 250.75 and its other amounts are no ordinary numbers: the credit limit is a zero with a
     * negative sign, '00000000000}'; the cash credit limit is twelve blanks; the debits of the
     * cycle are the text '00000012.50-'. It is looked up, which shows '+0000000250.75', and
     * paid: the paid page; the transaction whole, with '0000002507E' and the card of the
     * account; the account with a balance of '00000000000{' and every byte outside the balance
     * as before, the three amounts among them, not written anew as numbers; every other record
     * of every file as it was.
     */
    @Test
    void amountsOfTheAccountThatAreNoOrdinaryNumbersAreRewrittenAsTheyWereRead() {
        String number = Cobil00cConversation.ACCOUNT_60;
        String card = Cobil00cConversation.CARD_60;
        byte[] account = Cobil00cConversation.account(number, "250.75");
        overwrite(account, 24, "00000000000}");
        overwrite(account, 36, " ".repeat(12));
        overwrite(account, 90, "00000012.50-");
        writeRecords(data -> {
            data.add(ScreenData.File.ACCTDAT, account);
            data.add(ScreenData.File.CCXREF, Cobil00cConversation.crossReference(card, "000000060", number));
        });
        String before = stored(ScreenData.File.ACCTDAT, number);
        assertEquals(new String(account, StandardCharsets.ISO_8859_1), before, "the account as the fixture wrote it");
        assertEquals("00000000060Y" + "00000002507E" + "00000000000}" + " ".repeat(12), before.substring(0, 48),
                "number, status, balance, credit limit and cash credit limit before the payment");
        assertEquals("00000012.50-", before.substring(90, 102), "the debits of the cycle before the payment");

        WebClient client = browser();
        WebClient.Response page = assertLookupPage(lookUp(client, openBillPayment(client), number), number, "+0000000250.75");
        assertNoRecordChanged("after the lookup of an account with such amounts");
        assertPaidPage(confirm(client, page, "Y"), PAID_FIRST);

        String after = stored(ScreenData.File.ACCTDAT, number);
        assertEquals("00000000060Y" + "00000000000{" + before.substring(24), after, "the account after the payment");
        assertEquals("00000000000}", after.substring(24, 36), "the credit limit after the payment");
        assertEquals(" ".repeat(12), after.substring(36, 48), "the cash credit limit after the payment");
        assertEquals("00000012.50-", after.substring(90, 102), "the debits of the cycle after the payment");
        assertOnlyThesePaymentsAreOnFile(asWritten,
                Map.of(FIRST_NEW_ID, paymentRecord(FIRST_NEW_ID, "0000002507E", card, " ".repeat(20))), List.of(number),
                "after the payment of an account whose other amounts are no ordinary numbers");
    }
}
