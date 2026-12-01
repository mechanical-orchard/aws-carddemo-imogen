package carddemo.screens.cotrn02c;

import static carddemo.screens.cotrn02c.Cotrn02cConversation.ACCOUNT_1;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ACCOUNT_2;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ACCOUNT_LOOKUP_FAILED;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ACCOUNT_NOT_FOUND;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ACCOUNT_NOT_NUMERIC;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.AMOUNT_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.AMOUNT_FORMAT;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CARD_1;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CARD_2;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CARD_LOOKUP_FAILED;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CARD_NOT_FOUND;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CARD_NOT_NUMERIC;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CATEGORY_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CATEGORY_NOT_NUMERIC;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.CONFIRM_REQUEST;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.DATA_FIELDS;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.DESCRIPTION_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ENTER_USER_ID;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.FIRST_NEW_ID;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ID_ALREADY_EXISTS;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.INVALID_CONFIRMATION;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.INVALID_KEY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.MERCHANT_CITY_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.MERCHANT_ID_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.MERCHANT_ID_NOT_NUMERIC;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.MERCHANT_NAME_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.MERCHANT_ZIP_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.NO_ACCOUNT_AND_NO_CARD;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.NO_SUCH_ACCOUNT;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.NO_SUCH_CARD;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ORIG_DATE_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ORIG_DATE_FORMAT;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.ORIG_DATE_INVALID;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.PROC_DATE_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.PROC_DATE_FORMAT;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.PROC_DATE_INVALID;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.PROTECTED_FIELDS;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.SECOND_NEW_ID;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.SOURCE_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.TRANSACTION;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.TRANSACTION_LOOKUP_FAILED;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.TYPED_FIELDS;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.TYPE_EMPTY;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.TYPE_NOT_NUMERIC;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.UNABLE_TO_ADD;
import static carddemo.screens.cotrn02c.Cotrn02cConversation.added;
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
import carddemo.web.data.Browse;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.data.FileResult;
import carddemo.web.data.ReadResult;
import carddemo.web.data.TransactionRepository;
import carddemo.web.records.CardCrossReferenceRecord;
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
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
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
 * What Transaction Add (COTRN02C) must do as a web page and a terminal never shows: that its
 * address needs a signed-on session, what a request without a page of the form is, that two
 * pages of one session each add their own transaction, that nothing posted for the header or
 * for an id decides anything, the cursor and the kind of each message, the bytes an add stores,
 * and what is made of input a terminal cannot send and of file states held to the program's
 * source. Expected texts and states are those of the COBOL program, of map
 * COTRN2A and of the record layout CVTRA05Y.
 */
class Cotrn02cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String FORM = ScreenCatalog.get().url("COTRN02C");

    /** Bytes 16 to 131 and 143 to 349 of the record of the complete form for card 9680294154603697 on the sample file. */
    private static final String BEFORE_THE_AMOUNT = "01" + "0001" + "POS TERM  " + "Test purchase" + " ".repeat(87);

    private static final String BEHIND_THE_AMOUNT = "123456789" + "Test Merchant" + " ".repeat(37) + "Seattle"
            + " ".repeat(43) + "98101     " + CARD_1 + "2024-01-15" + " ".repeat(16) + "2024-01-16" + " ".repeat(16)
            + " ".repeat(20);

    private static Path dir;
    private static WebApp app;

    /** The application with a transaction file that answers as told; started when a test first asks for it. */
    private static WebApp appWithAnswers;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cotrn02c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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
        recordsOnFile = DataDump.of(dir);
    }

    // ------------------------------------------------------------------ the records on file

    private static String hex(String key) {
        return HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** A transaction as the file holds it now, one character for each byte, or null when no record has the id. */
    private static String stored(String id) {
        String record = DataDump.of(dir).getOrDefault("TRANSACT", Map.of()).get(hex(id));
        return record == null ? null : new String(HexFormat.of().parseHex(record), StandardCharsets.ISO_8859_1);
    }

    private static int transactions() {
        return DataDump.of(dir).getOrDefault("TRANSACT", Map.of()).size();
    }

    /** Asserts that no record of any data file has changed since the fixture wrote them. */
    private static void assertNothingWritten(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
    }

    /**
     * Asserts that nothing on file changed since the fixture but the transactions added under
     * these ids, and that each of them is the whole record given.
     */
    private static void assertOnlyAdded(Map<String, String> recordsById) {
        Map<String, Map<String, String>> now = DataDump.of(dir);
        Map<String, String> transactionsBeside = new LinkedHashMap<>(now.get("TRANSACT"));
        recordsById.forEach((id, record) -> {
            String written = transactionsBeside.remove(hex(id));
            assertNotNull(written, "transaction " + id + " is not on file");
            assertEquals(record, new String(HexFormat.of().parseHex(written), StandardCharsets.ISO_8859_1),
                    "the 350 bytes of transaction " + id);
        });
        assertEquals(recordsOnFile.get("TRANSACT"), transactionsBeside, "the transactions that were on file before");
        for (String other : List.of("ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "USRSEC")) {
            assertEquals(recordsOnFile.get(other), now.get(other), other);
        }
    }

    /** The record of the complete form as an add stores it: +123.45 as 0000001234E, the sign in the last byte. */
    private static String recordOfTheCompleteForm(String id) {
        return id + BEFORE_THE_AMOUNT + "0000001234E" + BEHIND_THE_AMOUNT;
    }

    private static void addTransaction(byte[] record) {
        try (VsamSqliteFile transactions = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            transactions.openIO("TRANSACT");
            transactions.write(record);
        } catch (Exception e) {
            throw new IllegalStateException("could not add a transaction", e);
        }
    }

    private static void dropTable(Path file, String table) {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(file.toString())) {
            if (admin.clusterExists(table)) {
                admin.deleteCluster(table);
            }
        } catch (Exception e) {
            throw new IllegalStateException("could not take " + table + " away", e);
        }
    }

    /** Takes the transaction file away: a request on it finds nothing to open. */
    private static void takeAwayTheTransactionFile() {
        dropTable(ScreenData.File.TRANSACT.in(dir), "TRANSACT");
    }

    /** Asserts that the transaction file that was taken away is still not there: no request made it anew. */
    private static void assertNoTransactionFile(String when) {
        assertFalse(DataDump.of(dir).containsKey("TRANSACT") && !DataDump.of(dir).get("TRANSACT").isEmpty(),
                "the transaction file holds records " + when);
    }

    /** Takes the cross-reference away, with the file it is read from by account. */
    private static void takeAwayTheCrossReference() {
        dropTable(ScreenData.File.CCXREF.in(dir), "CCXREF");
        dropTable(dir.resolve("cxacaix.sqlite"), "CXACAIX");
    }

    /** Leaves the transaction file with no record in it. */
    private static void emptyTheTransactionFile() {
        takeAwayTheTransactionFile();
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.TRANSACT.in(dir).toString())) {
            admin.defineCluster(VsamClusterDefinition.builder("TRANSACT").primaryKey("pk", 0, 16).build());
        } catch (Exception e) {
            throw new IllegalStateException("could not empty the transaction file", e);
        }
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

    /** Asserts one line of the log as DISPLAY 'RESP:' WS-RESP-CD 'REAS:' WS-REAS-CD writes it. */
    private static void assertOneResponseLine(List<String> lines, String when, int resp, int reason) {
        assertEquals(1, lines.size(), when + ": lines with response numbers in the log: " + lines);
        String numbers = "RESP:[ +]*0*" + resp + "(?!\\d).*REAS:[ +]*0*" + reason + "(?!\\d)";
        assertTrue(Pattern.compile(numbers).matcher(lines.get(0)).find(),
                when + ": the line of the log does not carry RESP " + resp + " and REAS " + reason + ": " + lines.get(0));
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

    private static String unescape(String text) {
        return text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
                .replace("&amp;", "&");
    }

    /** What a field of a page shows, from its first position, without the blanks behind it. */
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

    /** The name and value of the session cookie a browser holds, or null. */
    private static Map.Entry<String, String> session(WebClient client) {
        return client.cookies().entrySet().stream()
                .filter(c -> c.getKey().toUpperCase().contains("SESSION"))
                .map(c -> Map.entry(c.getKey(), c.getValue()))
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

    /** What the fourteen fields of a page hold: pairs of a field and its value; every field not named is empty. */
    private static Map<String, String> holding(String... fieldsAndValues) {
        Map<String, String> held = new LinkedHashMap<>();
        for (String field : TYPED_FIELDS) {
            held.put(field, "");
        }
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            assertTrue(held.containsKey(fieldsAndValues[i]), fieldsAndValues[i] + " is no field that can be typed into");
            held.put(fieldsAndValues[i], fieldsAndValues[i + 1]);
        }
        return held;
    }

    /**
     * What a field of the map holds of the characters given. Every field of COTRN02 is one
     * byte for each character (PIC X in the map's copybook; RECEIVE-TRNADD-SCREEN reads and
     * SEND-TRNADD-SCREEN sends those bytes), so a character that has no byte there, any beyond
     * U+00FF, cannot come back as itself: a '?' stands in its place, on the page as in the
     * record. Every other character stands as given.
     */
    private static String asItsFieldHoldsIt(String characters) {
        StringBuilder held = new StringBuilder();
        characters.codePoints().forEach(character -> held.appendCodePoint(character > 0xFF ? '?' : character));
        return held.toString();
    }

    /**
     * {@link #holding(String...)} with one field named: the page holds in it what
     * {@link #asItsFieldHoldsIt its field holds} of the characters given, which is those
     * characters themselves unless one of them is beyond U+00FF.
     */
    private static Map<String, String> holding(String field, String characters) {
        return holding(new String[] {field, asItsFieldHoldsIt(characters)});
    }

    /** The complete form of the tests with more or other values: account 00000000001 and the eleven fields of the transaction. */
    private static Map<String, String> completeForm(String... fieldsAndValues) {
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("ACTIDIN", ACCOUNT_1);
        typed.putAll(TRANSACTION);
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            typed.put(fieldsAndValues[i], fieldsAndValues[i + 1]);
        }
        return typed;
    }

    /** The complete form as a page shows it once the card was looked up, with more or other values. */
    private static Map<String, String> lookedUp(String... fieldsAndValues) {
        Map<String, String> held = holding();
        held.putAll(completeForm("CARDNIN", CARD_1));
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            held.put(fieldsAndValues[i], fieldsAndValues[i + 1]);
        }
        return held;
    }

    /**
     * {@link #lookedUp(String...)} with one more or other field named: the page holds in it
     * what {@link #asItsFieldHoldsIt its field holds} of the characters given.
     */
    private static Map<String, String> lookedUp(String field, String characters) {
        return lookedUp(new String[] {field, asItsFieldHoldsIt(characters)});
    }

    /** The field the program places the cursor in with each message (MOVE -1 TO ...L before the send). */
    private static String cursorWith(String message) {
        return switch (message) {
            case CARD_NOT_NUMERIC, CARD_NOT_FOUND, CARD_LOOKUP_FAILED -> "CARDNIN";
            case TYPE_EMPTY, TYPE_NOT_NUMERIC -> "TTYPCD";
            case CATEGORY_EMPTY, CATEGORY_NOT_NUMERIC -> "TCATCD";
            case SOURCE_EMPTY -> "TRNSRC";
            case DESCRIPTION_EMPTY -> "TDESC";
            case AMOUNT_EMPTY, AMOUNT_FORMAT -> "TRNAMT";
            case ORIG_DATE_EMPTY, ORIG_DATE_FORMAT, ORIG_DATE_INVALID -> "TORIGDT";
            case PROC_DATE_EMPTY, PROC_DATE_FORMAT, PROC_DATE_INVALID -> "TPROCDT";
            case MERCHANT_ID_EMPTY, MERCHANT_ID_NOT_NUMERIC -> "MID";
            case MERCHANT_NAME_EMPTY -> "MNAME";
            case MERCHANT_CITY_EMPTY -> "MCITY";
            case MERCHANT_ZIP_EMPTY -> "MZIP";
            case CONFIRM_REQUEST, INVALID_CONFIRMATION -> "CONFIRM";
            default -> "ACTIDIN";
        };
    }

    /**
     * The page of the form an answer leads to, as every send of the form looks: status 200,
     * CT02 and COTRN02C in the header, the titles, date and time, what each of the fourteen
     * fields holds, character for character, and the whole message.
     *
     * <p>The program moves no attribute of the map but the color of the message, so every
     * send also has the same state: the fourteen fields are inputs that can be typed into, none
     * of them hides what is typed, the seven other fields are no inputs; exactly one input has
     * the cursor, the one the program placed it in; the message is a success when it is that
     * of an add, an error otherwise, and of no kind when the line is empty; and no field is
     * marked in error.
     */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Map<String, String> held,
            String message) {
        return formPageAt(client, answer, "01/15/24", "08:30:00", held, message);
    }

    /**
     * {@link #formPage} for a send at another moment than the usual one.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    private static WebClient.Response formPageAt(WebClient client, WebClient.Response answer, String date, String time,
            Map<String, String> held, String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), "status of the page");
        assertEquals("COTRN02C", page.program(), "the form is shown");
        assertEquals("CT02", shown(page, "TRNNAME"), "TRNNAME");
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip(), "TITLE01");
        assertEquals("CardDemo", shown(page, "TITLE02").strip(), "TITLE02");
        assertEquals(date, shown(page, "CURDATE"), "CURDATE");
        assertEquals(time, shown(page, "CURTIME"), "CURTIME");
        held.forEach((field, value) -> assertEquals(value, shown(page, field), field));
        assertEquals(message, shown(page, "ERRMSG"), "ERRMSG");
        for (String field : TYPED_FIELDS) {
            String input = tag(page, field);
            assertTrue(input.toLowerCase().startsWith("<input"), field + " is no input");
            assertFalse(has(input, "readonly") || has(input, "disabled"), field + " cannot be typed into");
            assertFalse("password".equals(attribute(input, "type")), field + " hides what is typed");
            assertFalse(has(input, "aria-invalid"), field + " is marked in error");
            assertEquals(field.equals(cursorWith(message)), has(input, "autofocus"), "the cursor in " + field);
        }
        for (String field : PROTECTED_FIELDS) {
            assertFalse(tag(page, field).toLowerCase().matches("(?s)<(input|select|textarea)\\b.*"), field + " is an input");
        }
        String kind = attribute(tag(page, "ERRMSG"), "data-message-kind");
        if (message.isEmpty()) {
            assertNull(kind, "an empty message line has a kind");
        } else {
            assertEquals(message.startsWith("Transaction added successfully.") ? "success" : "error", kind,
                    "kind of '" + message + "'");
        }
        return page;
    }

    /** The form as an arrival, F4 and an add leave it: the fourteen fields empty and no message. */
    private static WebClient.Response freshForm(WebClient client, WebClient.Response answer) {
        return formPage(client, answer, holding(), "");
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

    /** Signs USER0001 on and walks to the form by option 8 of the main menu: the form as it arrives. */
    private static WebClient.Response arriveOnTheForm(WebClient client) {
        return freshForm(client, takeOptionEight(client));
    }

    /** Signs USER0001 on and takes option 8 of the main menu; the answer is the transfer to the form, not followed. */
    private static WebClient.Response takeOptionEight(WebClient client) {
        WebClient.Response taken = signOn(client, "USER0001");
        assertEquals(MENU, path(taken.location()), "USER0001 is sent to the main menu");
        WebClient.Response menu = followed(client, taken);
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "08", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "option 8 does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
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
        return client.send("POST", FORM, WebClient.encode(form));
    }

    /** Arrives on the form, sends the complete form with Enter and returns the page that asks for the confirmation. */
    private static WebClient.Response checkPage(WebClient client) {
        WebClient.Response page = arriveOnTheForm(client);
        return formPage(client, answer(client, page, "ENTER", completeForm()), lookedUp(), CONFIRM_REQUEST);
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
    }

    private static boolean opensTheForm(WebClient client) {
        WebClient.Response page = client.get(FORM);
        return page.status() == 200 && "COTRN02C".equals(page.program());
    }

    /** The sign-on screen an answer leads to, with that whole message. */
    private static void assertSignOnScreen(WebClient client, WebClient.Response answer, String message, String what) {
        assertTrue(sentToSignOn(answer), what + " is not sent to the sign-on screen (status " + answer.status() + ")");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), what);
        assertEquals("COSGN00C", page.program(), what + ": the sign-on screen is shown");
        assertEquals(message, shown(page, "ERRMSG"), what + ": message of the sign-on screen");
        assertEquals("", shown(page, "USERID"), what + ": the user id is empty");
    }

    /** The main menu an answer leads to, shown as an arrival shows it, with the user still signed on. */
    private static void assertSentToTheMainMenu(WebClient client, WebClient.Response answer, String what) {
        assertTrue(answer.isRedirect() && MENU.equals(path(answer.location())),
                what + " is not sent to the main menu (status " + answer.status() + ", to " + answer.location() + ")");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), what);
        assertEquals("COMEN01C", page.program(), what + ": the main menu is shown");
        assertEquals("", shown(page, "OPTION"), what + ": the option is empty");
        assertEquals("", shown(page, "ERRMSG"), what + ": the main menu has no message");
    }

    // ------------------------------------------------------------------ which requests reach the form

    /**
     * The form needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen and adds
     * nothing although it carries the complete form, a Y and Enter. The user who then signs on
     * arrives on the main menu, not on the form.
     */
    @Test
    void withNoSessionEveryMethodIsSentToSignOnAndNothingIsAdded() {
        String sent = WebClient.encode(completeForm("CONFIRM", "Y", "key", "ENTER"));
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body ? client.send(method, FORM, sent) : client.send(method, FORM + "?" + sent, null);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertNothingWritten("after " + method + " with no session");
            assertFalse(opensTheForm(client), method + " opened the form");
            assertEquals(MENU, path(signOn(client, "USER0001").location()), "the user arrives on the main menu");
        }
    }

    /**
     * Asked for with no session, the form hands its start to the sign-on program, which answers
     * the key of the request: the address opened and Enter end on 'Please enter User ID ...';
     * F4, F5, F12, Clear, PA1 and PA2 on the sign-on screen's 'Invalid key pressed. Please see
     * below...'. The form is never shown, F4 blanks nothing, F5 reads nothing, and nothing is
     * added.
     */
    @Test
    void aKeyPostedWithNoSessionIsAnsweredBySignOnAsTheKeyOfTheTask() {
        WebClient opened = browser();
        assertSignOnScreen(opened, opened.get(FORM), ENTER_USER_ID, "the address opened");

        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("ENTER", ENTER_USER_ID);
        for (String key : List.of("F4", "F5", "F12", "CLEAR", "PA1", "PA2")) {
            answers.put(key, INVALID_KEY);
        }
        for (Map.Entry<String, String> expected : answers.entrySet()) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", FORM, "key=" + expected.getKey());

            assertSignOnScreen(client, answer, expected.getValue(), expected.getKey() + " with no session");
            assertFalse(opensTheForm(client), expected.getKey() + " opened the form");
        }
        assertNothingWritten("after keys sent with no session");
    }

    /**
     * F3 sent to the form with no session does not lead to the main menu: the sign-on program
     * answers the key with the sign-off text on an otherwise empty page, no sign-on screen and
     * no form, and nobody is signed on afterward.
     */
    @Test
    void f3PostedWithNoSessionEndsOnTheSignOffText() {
        WebClient client = browser();

        WebClient.Response page = followed(client, client.send("POST", FORM, "key=F3"));

        assertEquals(200, page.status());
        Matcher text = Pattern.compile("<[^>]*data-plain-text[^>]*>([^<]*)").matcher(page.body());
        assertTrue(text.find(), "the page carries no plain text");
        assertEquals("Thank you for using CardDemo application...", unescape(text.group(1)).strip());
        assertNull(page.program(), "a screen is shown beside the sign-off text");
        assertFalse(opensTheForm(client), "F3 with no session opened the form");
        assertNothingWritten("after F3 with no session");
    }

    /**
     * A page kept from a session that has ended adds nothing: after F3 on the form and F3 on
     * the main menu the old cookie is sent to the sign-on screen, and the page that asks for
     * the confirmation, kept from that session and sent back with Y, writes no record.
     */
    @Test
    void aKeptPagePostedAfterTheSessionEndedAddsNothing() {
        WebClient client = browser();
        WebClient.Response kept = checkPage(client);
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on user has a session");
        WebClient.Response menu = followed(client, answer(client, kept, "F3", Map.of()));
        assertEquals("COMEN01C", menu.program(), "F3 leads to the main menu");
        Map<String, String> leave = inputs(menu);
        leave.put("key", "F3");
        assertTrue(sentToSignOn(client.send("POST", MENU, WebClient.encode(leave))), "F3 on the menu leaves for sign-on");

        WebClient old = browser();
        old.cookies().put(cookie.getKey(), cookie.getValue());
        assertTrue(sentToSignOn(old.get(FORM)), "the ended session still opens the form");
        WebClient.Response answer = answer(old, kept, "ENTER", Map.of("CONFIRM", "Y"));

        assertTrue(sentToSignOn(answer), "the kept page is not sent to the sign-on screen (status " + answer.status() + ")");
        assertNothingWritten("after a kept page was sent with no session");
    }

    /**
     * The program tests no user type: an administrator who opens the address gets the empty
     * form and may add, the record is the same as any other user's, and F3 from there leads to
     * the main menu, the program the form names when nobody called it.
     */
    @Test
    void anAdministratorWhoOpensTheAddressGetsTheFormAndMayAdd() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = freshForm(client, client.get(FORM));
        assertNothingWritten("by opening the form");

        page = formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), holding(),
                added(FIRST_NEW_ID));
        assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));

        assertSentToTheMainMenu(client, answer(client, page, "F3", Map.of()), "F3 on a form nobody called");
    }

    /**
     * Opening the form by its address is an arrival: a signed-on user who asks for the address
     * gets the empty form with no message, nothing is read or judged, and F3 from that page
     * leads to the main menu although no program handed the user over.
     */
    @Test
    void openingTheFormByItsAddressIsAnArrivalAndF3LeadsToTheMainMenu() {
        WebClient client = browser();
        signOn(client, "USER0001");

        WebClient.Response page = freshForm(client, client.get(FORM));
        assertNothingWritten("by opening the form");

        assertSentToTheMainMenu(client, answer(client, page, "F3", Map.of()), "F3 on a form opened by its address");
        assertTrue(opensTheForm(client), "the user is no longer signed on");
    }

    /**
     * A request that brings back no page of this user's conversation with the form is an
     * arrival, whatever it carries: the complete form with Y and Enter and no page state, the
     * same with F5, with a state that was altered and with the state of another user's page
     * each get the empty form, and nothing is judged, read or added.
     */
    @Test
    void aPostWithoutAPageOfThisConversationIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String state = inputs(page).get("state");
        WebClient other = browser();
        signOn(other, "USER0002");
        String stateOfAnotherUser = inputs(freshForm(other, other.get(FORM))).get("state");

        freshForm(client, client.send("POST", FORM, WebClient.encode(completeForm("CONFIRM", "Y", "key", "ENTER"))));
        freshForm(client, client.send("POST", FORM, WebClient.encode(completeForm("CONFIRM", "Y", "key", "F5"))));
        freshForm(client, client.send("POST", FORM,
                WebClient.encode(completeForm("CONFIRM", "Y", "key", "ENTER", "state", state + "x"))));
        freshForm(client, client.send("POST", FORM,
                WebClient.encode(completeForm("CONFIRM", "Y", "key", "ENTER", "state", stateOfAnotherUser))));
        freshForm(client, client.send("POST", FORM, ""));
        assertNothingWritten("by requests that bring back no page of the conversation");

        formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));
    }

    // ------------------------------------------------------------------ the conversation travels with the page

    /**
     * Two pages of the form in one session are independent: one asks for the confirmation of a
     * purchase for account 00000000001, the other of a refund for account 00000000002. Y on
     * the first adds its transaction for card 9680294154603697 under the next id; Y on the
     * second then adds its own for card 0923877193247330 under the id behind it. Neither
     * changes the other's record, and nothing of a page is kept on the server.
     */
    @Test
    void twoPagesOfOneSessionEachAddTheirOwnTransaction() {
        WebClient client = browser();
        WebClient.Response first = checkPage(client);
        Map<String, String> refund = completeForm("ACTIDIN", ACCOUNT_2, "TTYPCD", "03", "TDESC", "Refund",
                "TRNAMT", "-00000050.00");
        Map<String, String> refundShown = lookedUp("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TTYPCD", "03", "TDESC",
                "Refund", "TRNAMT", "-00000050.00");
        WebClient.Response second = formPage(client, answer(client, freshForm(client, client.get(FORM)), "ENTER", refund),
                refundShown, CONFIRM_REQUEST);

        formPage(client, answer(client, first, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));
        formPage(client, answer(client, second, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(SECOND_NEW_ID));

        String refundRecord = SECOND_NEW_ID + "03" + "0001" + "POS TERM  " + "Refund" + " ".repeat(94) + "0000000500}"
                + BEHIND_THE_AMOUNT.replace(CARD_1, CARD_2);
        assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID), SECOND_NEW_ID, refundRecord));
    }

    /**
     * A repeated submit adds again: the page that asks for the confirmation sent twice with Y
     * gets two added pages, the first naming 0000000996722788 and the second 0000000996722789,
     * and the two records are equal in every byte but the id. Neither answer is an error page.
     */
    @Test
    void aRepeatedSubmitAddsAgainUnderTheNextId() {
        WebClient client = browser();
        WebClient.Response kept = checkPage(client);

        formPage(client, answer(client, kept, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));
        formPage(client, answer(client, kept, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(SECOND_NEW_ID));

        assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID), SECOND_NEW_ID,
                recordOfTheCompleteForm(SECOND_NEW_ID)));
    }

    /**
     * The id is worked out from the file as it is at the Enter that adds: with a transaction
     * 0000000996722788 written by someone else after the page asked for the confirmation, Y
     * adds under 0000000996722789 and leaves the other record as it is.
     */
    @Test
    void theIdOfAnAddIsWorkedOutWhenTheYIsSent() {
        WebClient client = browser();
        WebClient.Response kept = checkPage(client);
        byte[] other = Cotrn02cConversation.transaction(FIRST_NEW_ID).encode();
        addTransaction(other);

        formPage(client, answer(client, kept, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(SECOND_NEW_ID));

        assertOnlyAdded(Map.of(FIRST_NEW_ID, new String(other, StandardCharsets.ISO_8859_1), SECOND_NEW_ID,
                recordOfTheCompleteForm(SECOND_NEW_ID)));
    }

    /**
     * Nothing sent for the header, the message line or an id decides anything: with a program
     * name, a transaction name, a title, a date, a time and a message of the sender's own, and
     * transaction ids under several names, the Y adds under the highest id plus one, the
     * answer carries the program's header and message, and no record 0000000000000001 exists.
     */
    @Test
    void aPostedHeaderMessageOrIdDecidesNothing() {
        WebClient client = browser();
        WebClient.Response kept = checkPage(client);
        Map<String, String> sent = new LinkedHashMap<>();
        sent.put("CONFIRM", "Y");
        sent.put("PGMNAME", "COSGN00C");
        sent.put("TRNNAME", "XXXX");
        sent.put("TITLE01", "Mine");
        sent.put("TITLE02", "Mine");
        sent.put("CURDATE", "12/31/99");
        sent.put("CURTIME", "23:59:59");
        sent.put("ERRMSG", "hello");
        sent.put("TRNID", "0000000000000001");
        sent.put("TRAN-ID", "0000000000000001");
        sent.put("id", "0000000000000001");

        formPage(client, answer(client, kept, "ENTER", sent), holding(), added(FIRST_NEW_ID));

        assertNull(stored("0000000000000001"), "a transaction was written under an id that was sent");
        assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));
    }

    // ------------------------------------------------------------------ what a browser can send and a terminal cannot

    /**
     * A value longer than its field is cut to the field's length before anything is judged, as
     * a terminal cannot type more: an account number of twelve digits is its first eleven, an
     * amount with three decimals its first twelve characters, a date with a time its first
     * ten, YES in the confirmation is Y, and every text is cut at 10, 60, 30, 25 and 10
     * characters. The page that comes back and the record hold the values so cut.
     */
    @Test
    void aValueLongerThanItsFieldIsCutToTheFieldsLength() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> sent = new LinkedHashMap<>();
        sent.put("ACTIDIN", "000000000019");
        sent.put("CARDNIN", "");
        sent.put("TTYPCD", "019");
        sent.put("TCATCD", "00019");
        sent.put("TRNSRC", "S23456789Tx");
        sent.put("TDESC", "D".repeat(60) + "x");
        sent.put("TRNAMT", "+00000123.456");
        sent.put("TORIGDT", "2024-01-15T10:00");
        sent.put("TPROCDT", "2024-01-16 02:00:00");
        sent.put("MID", "1234567899");
        sent.put("MNAME", "N".repeat(30) + "x");
        sent.put("MCITY", "C".repeat(25) + "x");
        sent.put("MZIP", "Z23456789Tx");
        sent.put("CONFIRM", "NO");

        page = formPage(client, answer(client, page, "ENTER", sent),
                holding("ACTIDIN", ACCOUNT_1, "CARDNIN", CARD_1, "TTYPCD", "01", "TCATCD", "0001", "TRNSRC", "S23456789T",
                        "TDESC", "D".repeat(60), "TRNAMT", "+00000123.45", "TORIGDT", "2024-01-15", "TPROCDT",
                        "2024-01-16", "MID", "123456789", "MNAME", "N".repeat(30), "MCITY", "C".repeat(25), "MZIP",
                        "Z23456789T", "CONFIRM", "N"),
                CONFIRM_REQUEST);
        assertNothingWritten("by a page that asked for the confirmation");

        formPage(client, answer(client, page, "ENTER", Map.of("CONFIRM", "YES")), holding(), added(FIRST_NEW_ID));
        assertOnlyAdded(Map.of(FIRST_NEW_ID, FIRST_NEW_ID + "01" + "0001" + "S23456789T" + "D".repeat(60) + " ".repeat(40)
                + "0000001234E" + "123456789" + "N".repeat(30) + " ".repeat(20) + "C".repeat(25) + " ".repeat(25)
                + "Z23456789T" + CARD_1 + "2024-01-15" + " ".repeat(16) + "2024-01-16" + " ".repeat(16) + " ".repeat(20)));
    }

    /**
     * A card number longer than its field is cut to the field's sixteen characters before it
     * is judged or looked up, as a terminal cannot type more. The seventeen digits
     * 96802941546036979 sent with no account number are card 9680294154603697: the page asks
     * for the confirmation with that card beside its account 00000000001 and adds nothing.
     * Sent again with the account number emptied and Y, the same seventeen digits add the
     * transaction for card 9680294154603697 and change no other record. The value is neither
     * refused for its length nor read from its end: its last sixteen digits,
     * 6802941546036979, are no card on file and are answered with 'Card Number NOT found...'.
     */
    @Test
    void aCardNumberLongerThanItsFieldIsItsFirstSixteenDigits() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> sent = completeForm("ACTIDIN", "", "CARDNIN", "96802941546036979");
        Map<String, String> found = holding("ACTIDIN", "00000000001", "CARDNIN", "9680294154603697", "TTYPCD", "01",
                "TCATCD", "0001", "TRNSRC", "POS TERM", "TDESC", "Test purchase", "TRNAMT", "+00000123.45", "TORIGDT",
                "2024-01-15", "TPROCDT", "2024-01-16", "MID", "123456789", "MNAME", "Test Merchant", "MCITY", "Seattle",
                "MZIP", "98101", "CONFIRM", "");

        WebClient.Response check = formPage(client, answer(client, page, "ENTER", sent), found,
                "Confirm to add this transaction...");
        assertEquals("16", attribute(tag(check, "CARDNIN"), "maxlength"), "characters CARDNIN holds");
        assertNothingWritten("by seventeen digits in the card number and no confirmation");

        Map<String, String> lastSixteen = new LinkedHashMap<>(found);
        lastSixteen.put("ACTIDIN", "");
        lastSixteen.put("CARDNIN", "6802941546036979");
        formPage(client, answer(client, check, "ENTER", Map.of("ACTIDIN", "", "CARDNIN", "6802941546036979")), lastSixteen,
                "Card Number NOT found...");
        assertNothingWritten("by the last sixteen of the seventeen digits");

        formPage(client, answer(client, check, "ENTER", Map.of("ACTIDIN", "", "CARDNIN", "96802941546036979", "CONFIRM",
                "Y")), holding(), "Transaction added successfully.  Your Tran ID is 0000000996722788.");
        String record = stored("0000000996722788");
        assertNotNull(record, "the transaction is not on file");
        assertEquals("9680294154603697", record.substring(262, 278), "TRAN-CARD-NUM");
        assertOnlyAdded(Map.of("0000000996722788", "0000000996722788" + "01" + "0001" + "POS TERM  " + "Test purchase"
                + " ".repeat(87) + "0000001234E" + "123456789" + "Test Merchant" + " ".repeat(37) + "Seattle"
                + " ".repeat(43) + "98101     " + "9680294154603697" + "2024-01-15" + " ".repeat(16) + "2024-01-16"
                + " ".repeat(16) + " ".repeat(20)));
    }

    /**
     * A field missing from a page that comes back is a field with nothing in it: the page's
     * state and Enter alone are answered with 'Account or Card Number must be entered...';
     * with the account number alone the type is asked for; a parameter the form does not know
     * is ignored. Nothing is added.
     */
    @Test
    void aMissingFieldIsAFieldThatHoldsNothing() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String state = inputs(page).get("state");

        formPage(client, client.send("POST", FORM, WebClient.encode(Map.of("state", state, "key", "ENTER"))), holding(),
                NO_ACCOUNT_AND_NO_CARD);
        formPage(client,
                client.send("POST", FORM,
                        WebClient.encode(Map.of("state", state, "key", "ENTER", "ACTIDIN", ACCOUNT_1, "unknown", "x"))),
                holding("ACTIDIN", ACCOUNT_1, "CARDNIN", CARD_1), TYPE_EMPTY);
        assertNothingWritten("by pages with fields missing");
    }

    /**
     * A key that is missing, empty or unknown on a page of the conversation, and every
     * function key but F3, F4 and F5, is the any-other-key arm: 'Invalid key pressed. Please
     * see below...' with the page as it was sent, the card not looked up, and nothing added
     * although the page is complete and carries a Y.
     */
    @Test
    void aMissingOrUnknownKeyIsAnInvalidKeyAndAddsNothing() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> sent = completeForm("CONFIRM", "Y");
        Map<String, String> kept = holding();
        kept.putAll(sent);

        formPage(client, answer(client, page, null, sent), kept, INVALID_KEY);
        for (String key : List.of("", "F25", "enter", "PF5", "F0", "F1", "F2", "F6", "F7", "F8", "F9", "F10", "F11",
                "F12", "F13", "F14", "F15", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24")) {
            formPage(client, answer(client, page, key, sent), kept, INVALID_KEY);
        }
        assertNothingWritten("by invalid keys");
    }

    /**
     * Clear, PA1 and PA2 have no button on the page; sent alone with the page's state, as a
     * terminal sends them with no field, each is answered with the invalid-key message over an
     * empty form, and nothing is added.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneEmptyTheForm() {
        WebClient client = browser();
        WebClient.Response page = checkPage(client);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("data-key=\"" + key + "\"").matcher(page.body()).find(), "a button for " + key);

            formPage(client,
                    client.send("POST", FORM, WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key))),
                    holding(), INVALID_KEY);
        }
        assertNothingWritten("by Clear, PA1 and PA2");
    }

    /**
     * No input gives a server error: letters, marks, a control character and characters
     * outside Latin-1 in a field with a rule get that rule's refusal, and in the five texts
     * they are data; whatever is sent back as the answer to a page of the form, on arrival,
     * after a refusal and on the page that asks for the confirmation, gets a page of the
     * application.
     *
     * <p>What comes back of the three characters sent to a field is what the field holds of
     * them, one byte for each: the e with an acute accent as itself, the control character as
     * a blank, and the character beyond U+00FF as '?', never as itself.
     */
    @Test
    void noInputIsAnsweredWithAServerError() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String odd = "\u00e9\u0007\u65e5";

        WebClient.Response account =
                formPage(client, answer(client, page, "ENTER", Map.of("ACTIDIN", odd)), holding("ACTIDIN", "\u00e9 \u65e5"),
                        ACCOUNT_NOT_NUMERIC);
        assertEquals("\u00e9 ?", shown(account, "ACTIDIN"), "what ACTIDIN holds of the three characters sent");
        WebClient.Response card =
                formPage(client, answer(client, page, "ENTER", Map.of("CARDNIN", odd)), holding("CARDNIN", "\u00e9 \u65e5"),
                        CARD_NOT_NUMERIC);
        assertEquals("\u00e9 ?", shown(card, "CARDNIN"), "what CARDNIN holds of the three characters sent");
        formPage(client, answer(client, page, "ENTER", completeForm("TTYPCD", "\u00e9\u00e9")),
                lookedUp("TTYPCD", "\u00e9\u00e9"), TYPE_NOT_NUMERIC);
        WebClient.Response amount =
                formPage(client, answer(client, page, "ENTER", completeForm("TRNAMT", odd)), lookedUp("TRNAMT", "\u00e9 \u65e5"),
                        AMOUNT_FORMAT);
        assertEquals("\u00e9 ?", shown(amount, "TRNAMT"), "what TRNAMT holds of the three characters sent");
        WebClient.Response origin =
                formPage(client, answer(client, page, "ENTER", completeForm("TORIGDT", odd)),
                        lookedUp("TORIGDT", "\u00e9 \u65e5"), ORIG_DATE_FORMAT);
        assertEquals("\u00e9 ?", shown(origin, "TORIGDT"), "what TORIGDT holds of the three characters sent");
        WebClient.Response merchant =
                formPage(client, answer(client, page, "ENTER", completeForm("MID", odd)), lookedUp("MID", "\u00e9 \u65e5"),
                        MERCHANT_ID_NOT_NUMERIC);
        assertEquals("\u00e9 ?", shown(merchant, "MID"), "what MID holds of the three characters sent");
        formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "\u00e9")), lookedUp("CONFIRM", "\u00e9"),
                INVALID_CONFIRMATION);
        assertNothingWritten("by characters a terminal cannot send");

        formPage(client, answer(client, page, "ENTER", completeForm("TDESC", "Caf\u00e9 \u65e5", "MNAME", "M\u00fc\u00f1oz",
                "CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));
        String record = stored(FIRST_NEW_ID);
        assertNotNull(record, "the transaction is not on file");
        assertEquals("Caf\u00e9 ?" + " ".repeat(94), record.substring(32, 132), "TRAN-DESC, one byte for each character");
        assertEquals("M\u00fc\u00f1oz" + " ".repeat(45), record.substring(152, 202), "TRAN-MERCHANT-NAME");

        HostileInput.assertEveryAnswerGetsAPage("COTRN02C", FORM,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM));
        HostileInput.assertEveryAnswerGetsAPage("COTRN02C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", Map.of("ACTIDIN", "ABC")));
        HostileInput.assertEveryAnswerGetsAPage("COTRN02C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", completeForm()));
    }

    /**
     * A page of the form sent with PUT, PATCH or DELETE adds nothing, and neither does HEAD or
     * OPTIONS with the complete form and a Y in the address: the answer is no server error and
     * the user stays signed on.
     */
    @Test
    void aPageSentWithAnotherMethodAddsNothing() {
        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client);
            Map<String, String> form = inputs(page);
            form.putAll(completeForm("CONFIRM", "Y"));
            form.put("key", "ENTER");
            boolean body = List.of("PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, FORM, WebClient.encode(form))
                    : client.send(method, FORM + "?" + WebClient.encode(form), null);

            assertTrue(answer.status() < 500, method + " is answered with " + answer.status());
            assertNothingWritten("by " + method);
            assertTrue(opensTheForm(client), method + " ended the session");
        }
    }

    // ------------------------------------------------------------------ the page

    /**
     * The kind of each message and the field with the cursor, answer by answer: no message and
     * the cursor in the account number on arrival; an error with the cursor in the field it
     * names for a refusal of the account number, of the card number, of each of the eleven
     * fields and of the confirmation, the request for the confirmation included; an error with
     * the cursor in the account number for an invalid key and for an id that is on file; the
     * one success, with the cursor in the account number, for an add; an error again for the
     * refusal after it; and no message and no kind after F4. No field is ever marked in error
     * and none hides what is typed.
     */
    @Test
    void theKindOfEachMessageAndTheFieldWithTheCursor() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, answer(client, page, "ENTER", Map.of()), holding(), NO_ACCOUNT_AND_NO_CARD);
        formPage(client, answer(client, page, "ENTER", Map.of("ACTIDIN", "ABC")), holding("ACTIDIN", "ABC"),
                ACCOUNT_NOT_NUMERIC);
        formPage(client, answer(client, page, "ENTER", Map.of("ACTIDIN", NO_SUCH_ACCOUNT)),
                holding("ACTIDIN", NO_SUCH_ACCOUNT), ACCOUNT_NOT_FOUND);
        formPage(client, answer(client, page, "ENTER", Map.of("CARDNIN", "1234")), holding("CARDNIN", "1234"),
                CARD_NOT_NUMERIC);
        formPage(client, answer(client, page, "ENTER", Map.of("CARDNIN", NO_SUCH_CARD)), holding("CARDNIN", NO_SUCH_CARD),
                CARD_NOT_FOUND);

        String[] empty = {TYPE_EMPTY, CATEGORY_EMPTY, SOURCE_EMPTY, DESCRIPTION_EMPTY, AMOUNT_EMPTY, ORIG_DATE_EMPTY,
            PROC_DATE_EMPTY, MERCHANT_ID_EMPTY, MERCHANT_NAME_EMPTY, MERCHANT_CITY_EMPTY, MERCHANT_ZIP_EMPTY};
        for (int i = 0; i < DATA_FIELDS.size(); i++) {
            String field = DATA_FIELDS.get(i);
            formPage(client, answer(client, page, "ENTER", completeForm(field, "")), lookedUp(field, ""), empty[i]);
        }
        Map<String, String> wrong = new LinkedHashMap<>();
        wrong.put("TTYPCD", TYPE_NOT_NUMERIC);
        wrong.put("TCATCD", CATEGORY_NOT_NUMERIC);
        wrong.put("TRNAMT", AMOUNT_FORMAT);
        wrong.put("TORIGDT", ORIG_DATE_FORMAT);
        wrong.put("TPROCDT", PROC_DATE_FORMAT);
        wrong.put("MID", MERCHANT_ID_NOT_NUMERIC);
        wrong.forEach((field, message) -> formPage(client, answer(client, page, "ENTER", completeForm(field, "?")),
                lookedUp(field, "?"), message));
        formPage(client, answer(client, page, "ENTER", completeForm("TORIGDT", "2024-02-30")),
                lookedUp("TORIGDT", "2024-02-30"), ORIG_DATE_INVALID);
        formPage(client, answer(client, page, "ENTER", completeForm("TPROCDT", "2024-02-30")),
                lookedUp("TPROCDT", "2024-02-30"), PROC_DATE_INVALID);
        formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "X")), lookedUp("CONFIRM", "X"),
                INVALID_CONFIRMATION);
        WebClient.Response check = formPage(client, answer(client, page, "ENTER", completeForm()), lookedUp(),
                CONFIRM_REQUEST);
        formPage(client, answer(client, check, "F12", Map.of()), lookedUp(), INVALID_KEY);

        WebClient.Response addedPage = formPage(client, answer(client, check, "ENTER", Map.of("CONFIRM", "Y")), holding(),
                added(FIRST_NEW_ID));
        assertEquals("success", attribute(tag(addedPage, "ERRMSG"), "data-message-kind"), "kind of the message of an add");
        WebClient.Response refusal = formPage(client, answer(client, addedPage, "ENTER", Map.of()), holding(),
                NO_ACCOUNT_AND_NO_CARD);
        assertEquals("error", attribute(tag(refusal, "ERRMSG"), "data-message-kind"), "kind of the refusal after the add");
        WebClient.Response cleared = formPage(client, answer(client, refusal, "F4", Map.of()), holding(), "");
        assertNull(attribute(tag(cleared, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
        assertFalse(cleared.body().contains("data-message-kind=\"info\""), "a message of the form is marked as information");
    }

    /**
     * The page carries what the map carries: each of the twenty-one named fields once, inputs
     * for the fourteen fields that can be typed into and for no other, each with a label a
     * person can read and the length of its field; the literals as text, with the two hints
     * for the dates and the key legend; and buttons for Enter, F3, F4 and F5, the keys the
     * program handles. The same on the page that asks for the confirmation and after an add.
     *
     * <p>These four are the buttons the page offers as its own. Every other function key is
     * answered by the program too, with 'Invalid key pressed. Please see below...' (MAIN-PARA,
     * WHEN OTHER), and may have a button where the page folds its other keys away. Clear, PA1
     * and PA2 have no button anywhere on the page.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response fresh = arriveOnTheForm(client);
        WebClient.Response check = formPage(client, answer(client, fresh, "ENTER", completeForm()), lookedUp(),
                CONFIRM_REQUEST);
        WebClient.Response addedPage = formPage(client, answer(client, check, "ENTER", Map.of("CONFIRM", "Y")), holding(),
                added(FIRST_NEW_ID));
        Map<String, String> lengths = new LinkedHashMap<>();
        String[] sizes = {"11", "16", "2", "4", "10", "60", "12", "10", "10", "9", "30", "25", "10", "1"};
        for (int i = 0; i < TYPED_FIELDS.size(); i++) {
            lengths.put(TYPED_FIELDS.get(i), sizes[i]);
        }

        for (WebClient.Response page : List.of(fresh, check, addedPage)) {
            MapConformance.assertPage("COTRN02C", page.body());
            String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                    .replaceAll("\\s+", " ");
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Add Transaction", "Enter Acct #:", "(or)",
                    "Card #:", "Type CD:", "Category CD:", "Source:", "Description:", "Amount:", "Orig Date:",
                    "Proc Date:", "(-99999999.99)", "(YYYY-MM-DD)", "Merchant ID:", "Merchant Name:", "Merchant City:",
                    "Merchant Zip:", "You are about to add this transaction. Please confirm :", "(Y/N)",
                    "ENTER=Continue F3=Back F4=Clear F5=Copy Last Tran.")) {
                assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
            }
            assertEquals(2, text.split("\\(YYYY-MM-DD\\)", -1).length - 1, "'(YYYY-MM-DD)' beside each of the two dates");
            for (String key : List.of("ENTER", "F3", "F4", "F5")) {
                assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                        "no button for " + key);
            }
            assertTheButtonsOf(page);
            for (String field : TYPED_FIELDS) {
                String input = tag(page, field);
                Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                        .matcher(page.body());
                assertTrue(label.find(), field + " has no label");
                assertFalse(label.group(1).isBlank(), field + " has an empty label");
                assertFalse(label.group(1).contains(field), field + " is labeled with its map name");
                assertEquals(lengths.get(field), attribute(input, "maxlength"), "characters " + field + " holds");
            }
            assertEquals(0, Pattern.compile("type=\"password\"").matcher(page.body()).results().count(),
                    "fields that hide what is typed");
        }
    }

    /**
     * The buttons of a page of the form. Outside the group in which the page folds its other
     * keys away stand exactly four, for Enter, F3, F4 and F5: the keys of the map's last line,
     * 'ENTER=Continue  F3=Back  F4=Clear  F5=Copy Last Tran.', which are the keys MAIN-PARA
     * handles. Inside the group a button is for a function key the program answers with
     * 'Invalid key pressed. Please see below...' (WHEN OTHER), F1, F2 or one of F6 to F24, and
     * no key has two. Clear, PA1 and PA2 have no button, inside the group or outside it.
     */
    private static void assertTheButtonsOf(WebClient.Response whole) {
        String body = whole.body();
        Matcher group = Pattern.compile("<details\\b[^>]*\\bclass=\"[^\"]*\\bother-keys\\b[^\"]*\"").matcher(body);
        int from = group.find() ? group.start() : body.length();
        int closed = body.indexOf("</details>", from);
        int to = closed < 0 ? body.length() : closed;
        assertFalse(group.find(), "the page has two groups of other keys");
        WebClient.Response page = new WebClient.Response(whole.status(), whole.headers(),
                body.substring(0, from) + body.substring(to));

        assertEquals(4, Pattern.compile("<button\\b[^>]*data-key=").matcher(page.body()).results().count(),
                "buttons for keys");
        assertEquals(List.of("ENTER", "F3", "F4", "F5"), keysWithAButton(page.body()).stream().sorted().toList(),
                "the keys with a button of the page's own");

        List<String> answeredAsInvalid = List.of("F1", "F2", "F6", "F7", "F8", "F9", "F10", "F11", "F12", "F13", "F14",
                "F15", "F16", "F17", "F18", "F19", "F20", "F21", "F22", "F23", "F24");
        List<String> otherKeys = keysWithAButton(body.substring(from, to));
        for (String key : otherKeys) {
            assertTrue(answeredAsInvalid.contains(key), "the group of other keys has a button for " + key);
        }
        assertEquals(otherKeys.stream().distinct().toList(), otherKeys, "a key has two buttons among the other keys");
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*=\"" + key + "\"", Pattern.CASE_INSENSITIVE).matcher(body).find(),
                    "the page has a button for " + key);
        }
    }

    /** The keys the buttons of a piece of a page are for, in the order of the buttons. */
    private static List<String> keysWithAButton(String html) {
        return Pattern.compile("<button\\b[^>]*\\bdata-key=\"([^\"]*)\"").matcher(html).results()
                .map(button -> button.group(1)).toList();
    }

    /**
     * A redisplay shows each field as the original shows it, character for character: spaces
     * in front and inside are kept, lower case is not raised, a refused value comes back as
     * typed, and the characters of HTML are text, in the page and in the record.
     */
    @Test
    void aRefusedValueComesBackExactlyAsTypedAndHtmlIsText() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String script = "<script>alert(1)</script> & \"x\"";

        WebClient.Response refused = formPage(client,
                answer(client, page, "ENTER",
                        completeForm("TTYPCD", "A<", "TDESC", script, "MNAME", "<b>A&B</b>", "MCITY", "  st. john's")),
                lookedUp("TTYPCD", "A<", "TDESC", script, "MNAME", "<b>A&B</b>", "MCITY", "  st. john's"),
                TYPE_NOT_NUMERIC);
        assertFalse(refused.body().contains("<script>alert(1)"), "the description is written into the page as markup");
        assertFalse(refused.body().contains("<b>A&B</b>"), "the merchant name is written into the page as markup");

        formPage(client, answer(client, page, "ENTER", Map.of("ACTIDIN", " 0000000001")),
                holding("ACTIDIN", " 0000000001"), ACCOUNT_NOT_NUMERIC);
        formPage(client, answer(client, page, "ENTER", completeForm("TRNAMT", " +0000600.00")),
                lookedUp("TRNAMT", " +0000600.00"), AMOUNT_FORMAT);

        formPage(client, answer(client, refused, "ENTER", Map.of("TTYPCD", "01", "CONFIRM", "Y")), holding(),
                added(FIRST_NEW_ID));
        String record = stored(FIRST_NEW_ID);
        assertNotNull(record, "the transaction is not on file");
        assertEquals(script + " ".repeat(100 - script.length()), record.substring(32, 132), "TRAN-DESC");
        assertEquals("<b>A&B</b>" + " ".repeat(40), record.substring(152, 202), "TRAN-MERCHANT-NAME");
        assertEquals("  st. john's" + " ".repeat(38), record.substring(202, 252), "TRAN-MERCHANT-CITY");
    }

    /**
     * No answer of the form starts, ends or changes the session: the session cookie is the
     * same after arrival, a refusal, the request for the confirmation, an add, an invalid key,
     * F4, a message of a file that cannot be opened and F3, and the main menu then opens for
     * the same user.
     */
    @Test
    void noAnswerOfTheFormChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map.Entry<String, String> session = session(client);
        assertNotNull(session, "the browser holds no session");

        page = formPage(client, answer(client, page, "ENTER", Map.of()), holding(), NO_ACCOUNT_AND_NO_CARD);
        assertEquals(session, session(client), "the session after a refusal");
        page = formPage(client, answer(client, page, "ENTER", completeForm()), lookedUp(), CONFIRM_REQUEST);
        assertEquals(session, session(client), "the session after the request for the confirmation");
        page = formPage(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));
        assertEquals(session, session(client), "the session after an add");
        page = formPage(client, answer(client, page, "F9", Map.of()), holding(), INVALID_KEY);
        assertEquals(session, session(client), "the session after an invalid key");
        page = formPage(client, answer(client, page, "F4", Map.of()), holding(), "");
        assertEquals(session, session(client), "the session after F4");
        takeAwayTheTransactionFile();
        page = formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), lookedUp("CONFIRM", "Y"),
                TRANSACTION_LOOKUP_FAILED);
        assertEquals(session, session(client), "the session after a file message");

        assertSentToTheMainMenu(client, answer(client, page, "F3", Map.of()), "F3 on the form");
        assertEquals(session, session(client), "the session after F3");
        assertTrue(opensTheForm(client), "the user is no longer signed on");
    }

    // ------------------------------------------------------------------ the header at each send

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
     * The header shows the date and the time of each send, not those of the arrival: the
     * program takes the current date anew in POPULATE-HEADER-INFO, which every send performs,
     * and keeps none between two keys. In one conversation on the form, with the clock moved
     * between the keys: the form arrives two seconds before the end of 2024 and shows 12/31/24
     * and 23:59:58; Enter with nothing typed, five seconds later, is refused under 01/01/25 and
     * 00:00:03; the complete form is asked to be confirmed at 00:00:41; F12 in the afternoon is
     * an invalid key at 13:05:09; the Y on 7 March adds under 03/07/25 and 08:04:05; Enter a
     * second later is refused at 08:04:06; F4 blanks at 08:04:07; and F5 at midnight copies
     * the transaction just added under 03/08/25 and 00:00:00. Every answer is otherwise the
     * answer of its key, and the one record written carries the two dates typed and nothing of
     * any of these moments.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = formPageAt(client, takeOptionEight(client), "12/31/24", "23:59:58", holding(), "");

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of()), "01/01/25", "00:00:03", holding(),
                    NO_ACCOUNT_AND_NO_CARD);

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = formPageAt(client, answer(client, page, "ENTER", completeForm()), "01/01/25", "00:00:41", lookedUp(),
                    CONFIRM_REQUEST);

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = formPageAt(client, answer(client, page, "F12", Map.of()), "01/01/25", "13:05:09", lookedUp(),
                    INVALID_KEY);
            assertNothingWritten("before the Y was sent");

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), "03/07/25", "08:04:05",
                    holding(), added(FIRST_NEW_ID));
            assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of()), "03/07/25", "08:04:06", holding(),
                    NO_ACCOUNT_AND_NO_CARD);

            MovableClock.moveTo("2025-03-07T08:04:07Z");
            page = formPageAt(client, answer(client, page, "F4", Map.of()), "03/07/25", "08:04:07", holding(), "");

            MovableClock.moveTo("2025-03-08T00:00:00Z");
            formPageAt(client, answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_2)), "03/08/25", "00:00:00",
                    lookedUp("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2), CONFIRM_REQUEST);
            assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));
        }
    }

    // ------------------------------------------------------------------ the header behind the files of one key

    /**
     * Files that take time. An application started with this class among its sources, beside
     * {@link MovableClock}, reads the cross-reference and reads and writes the transaction
     * file as they are. Told a moment for one of their requests, the file moves the clock to
     * that moment when it has answered the next request of that kind, once: the request ends
     * later than the key arrived, and what the program does behind it happens at the later
     * moment.
     */
    static class FilesThatTakeTime {

        /** The file requests of Transaction Add that can be told when they end. */
        enum Request {
            /** READ of the cross-reference, by account (READ-CXACAIX-FILE) or by card (READ-CCXREF-FILE). */
            CROSS_REFERENCE_READ,
            /** STARTBR of the transaction file, for the next id of an add or for the copy of F5. */
            TRANSACTION_BROWSE,
            /** WRITE of the new transaction (WRITE-TRANSACT-FILE). */
            TRANSACTION_WRITE
        }

        private static final Map<Request, String> ENDS_AT = new ConcurrentHashMap<>();

        /** Tells the files that their next request of that kind ends at that moment. */
        static void endsAt(Request request, String moment) {
            ENDS_AT.put(request, moment);
        }

        /** Whether every request that was told a moment has been made since. */
        static boolean allMade() {
            return ENDS_AT.isEmpty();
        }

        private static void made(Request request) {
            String moment = ENDS_AT.remove(request);
            if (moment != null) {
                MovableClock.moveTo(moment);
            }
        }

        @Bean
        @Primary
        CardCrossReferenceRepository crossReferenceThatTakesTime(DataFiles files) {
            return new CardCrossReferenceRepository(files) {
                @Override
                public ReadResult<CardCrossReferenceRecord> read(String cardNumber) {
                    ReadResult<CardCrossReferenceRecord> read = super.read(cardNumber);
                    made(Request.CROSS_REFERENCE_READ);
                    return read;
                }

                @Override
                public ReadResult<CardCrossReferenceRecord> readByAccount(String accountId) {
                    ReadResult<CardCrossReferenceRecord> read = super.readByAccount(accountId);
                    made(Request.CROSS_REFERENCE_READ);
                    return read;
                }
            };
        }

        @Bean
        @Primary
        TransactionRepository transactionFileThatTakesTime(DataFiles files) {
            return new TransactionRepository(files) {
                @Override
                public Browse<TransactionRecord> browse(String key) {
                    Browse<TransactionRecord> browse = super.browse(key);
                    made(Request.TRANSACTION_BROWSE);
                    return browse;
                }

                @Override
                public FileResult write(TransactionRecord record) {
                    FileResult written = super.write(record);
                    made(Request.TRANSACTION_WRITE);
                    return written;
                }
            };
        }
    }

    /**
     * The header shows the moment of the send, not the moment the key arrived: the program
     * takes the current date in POPULATE-HEADER-INFO, which SEND-TRNADD-SCREEN performs behind
     * every read and write the key asked for. In one conversation the clock stands still
     * between the keys and moves only while a file is at work. The form arrives at 23:59:57 on
     * 31 December 2024, and Enter with nothing typed, which asks no file, is refused at that
     * same second. The complete form is asked to be confirmed under 23:59:58, the second in
     * which the cross-reference answered; an account no cross-reference has is refused under
     * 23:59:59. The Y arrives in the old year and its write ends at midnight: the transaction
     * is added under 01/01/25 and 00:00:00, and the record carries the two dates typed and
     * nothing of either moment. F5 reads the cross-reference until 00:00:01 and the last
     * transaction until 08:04:05 on 7 March: its copy is shown under 03/07/25 and 08:04:05,
     * the moment behind the last of its file requests. Date and time of a header are always
     * one moment.
     */
    @Test
    void theHeaderShowsTheMomentBehindTheFileRequestsOfItsKey() {
        MovableClock.moveTo("2024-12-31T23:59:57Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources",
                MovableClock.class.getName() + "," + FilesThatTakeTime.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = formPageAt(client, takeOptionEight(client), "12/31/24", "23:59:57", holding(), "");

            page = formPageAt(client, answer(client, page, "ENTER", Map.of()), "12/31/24", "23:59:57", holding(),
                    "Account or Card Number must be entered...");

            FilesThatTakeTime.endsAt(FilesThatTakeTime.Request.CROSS_REFERENCE_READ, "2024-12-31T23:59:58Z");
            page = formPageAt(client, answer(client, page, "ENTER", completeForm()), "12/31/24", "23:59:58", lookedUp(),
                    "Confirm to add this transaction...");
            assertTrue(FilesThatTakeTime.allMade(), "the cross-reference was not read for the complete form");

            FilesThatTakeTime.endsAt(FilesThatTakeTime.Request.CROSS_REFERENCE_READ, "2024-12-31T23:59:59Z");
            formPageAt(client, answer(client, page, "ENTER", Map.of("ACTIDIN", "99999999999")), "12/31/24", "23:59:59",
                    lookedUp("ACTIDIN", "99999999999"), "Account ID NOT found...");
            assertTrue(FilesThatTakeTime.allMade(), "the cross-reference was not read for account 99999999999");
            assertNothingWritten("before the Y was sent");

            FilesThatTakeTime.endsAt(FilesThatTakeTime.Request.TRANSACTION_WRITE, "2025-01-01T00:00:00Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), "01/01/25", "00:00:00",
                    holding(), "Transaction added successfully.  Your Tran ID is 0000000996722788.");
            assertTrue(FilesThatTakeTime.allMade(), "the transaction was not written");
            String record = stored("0000000996722788");
            assertNotNull(record, "the transaction is not on file");
            assertEquals("2024-01-15" + " ".repeat(16), record.substring(278, 304), "TRAN-ORIG-TS");
            assertEquals("2024-01-16" + " ".repeat(16), record.substring(304, 330), "TRAN-PROC-TS");
            assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));

            FilesThatTakeTime.endsAt(FilesThatTakeTime.Request.CROSS_REFERENCE_READ, "2025-01-01T00:00:01Z");
            FilesThatTakeTime.endsAt(FilesThatTakeTime.Request.TRANSACTION_BROWSE, "2025-03-07T08:04:05Z");
            formPageAt(client, answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_2)), "03/07/25", "08:04:05",
                    lookedUp("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2), "Confirm to add this transaction...");
            assertTrue(FilesThatTakeTime.allMade(), "F5 did not read the cross-reference and the last transaction");
            assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));
        } finally {
            FilesThatTakeTime.ENDS_AT.clear();
        }
    }

    // ------------------------------------------------------------------ the bytes an add stores

    /**
     * The record of an add as stored, all 350 bytes: the id, the type, the category, the
     * source, the description, the amount as eleven digits with its sign in the last byte
     * (+123.45 as 0000001234E), the merchant, the card of the account, the two dates typed
     * with sixteen spaces behind each, and the unused end as that of the last sample
     * transaction, spaces. No other record of any file changes.
     */
    @Test
    void theRecordOfAnAddAsStored() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), holding(), added(FIRST_NEW_ID));

        assertOnlyAdded(Map.of(FIRST_NEW_ID, recordOfTheCompleteForm(FIRST_NEW_ID)));
    }

    /**
     * The amount is stored to the cent with its sign in the last byte, in the form of the
     * original's files: a positive last digit 0 to 9 as { and A to I, a negative one as } and
     * J to R. -0.00 is stored as a positive zero.
     */
    @Test
    void theAmountIsStoredWithItsSignInTheLastByte() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> storedAs = new LinkedHashMap<>();
        storedAs.put("+00000123.45", "0000001234E");
        storedAs.put("-00000123.45", "0000001234N");
        storedAs.put("+00000600.00", "0000006000{");
        storedAs.put("-00000050.00", "0000000500}");
        storedAs.put("+99999999.99", "0999999999I");
        storedAs.put("-99999999.99", "0999999999R");
        storedAs.put("+00000000.01", "0000000000A");
        storedAs.put("-00000000.01", "0000000000J");
        storedAs.put("+00000000.00", "0000000000{");
        storedAs.put("-00000000.00", "0000000000{");
        Map<String, String> records = new LinkedHashMap<>();
        long id = 996722788L;

        for (Map.Entry<String, String> amount : storedAs.entrySet()) {
            String newId = String.format("%016d", id++);
            formPage(client, answer(client, page, "ENTER", completeForm("TRNAMT", amount.getKey(), "CONFIRM", "Y")),
                    holding(), added(newId));
            records.put(newId, newId + BEFORE_THE_AMOUNT + amount.getValue() + BEHIND_THE_AMOUNT);
        }

        assertOnlyAdded(records);
    }

    // ------------------------------------------------------------------ fields emptied after the page showed them

    /**
     * A field emptied after the page showed content in it holds nothing, like a field erased
     * on a terminal. On the page that asks for the confirmation: the account number emptied
     * and the card changed is a lookup by card; both numbers emptied is 'Account or Card Number
     * must be entered...'; the card emptied is filled in again by the account; each of the
     * eleven fields emptied in turn is that field's 'can NOT be empty...' with the cursor in
     * it. A refused X emptied asks for the confirmation, and a refused account number emptied
     * leaves neither number. Nothing is added by any of them.
     */
    @Test
    void aFieldEmptiedAfterThePageShowedItHoldsNothing() {
        WebClient client = browser();
        WebClient.Response check = checkPage(client);

        formPage(client, answer(client, check, "ENTER", Map.of("ACTIDIN", "", "CARDNIN", CARD_2)),
                lookedUp("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2), CONFIRM_REQUEST);
        formPage(client, answer(client, check, "ENTER", Map.of("ACTIDIN", "", "CARDNIN", "")),
                lookedUp("ACTIDIN", "", "CARDNIN", ""), NO_ACCOUNT_AND_NO_CARD);
        formPage(client, answer(client, check, "ENTER", Map.of("CARDNIN", "")), lookedUp(), CONFIRM_REQUEST);

        String[] empty = {TYPE_EMPTY, CATEGORY_EMPTY, SOURCE_EMPTY, DESCRIPTION_EMPTY, AMOUNT_EMPTY, ORIG_DATE_EMPTY,
            PROC_DATE_EMPTY, MERCHANT_ID_EMPTY, MERCHANT_NAME_EMPTY, MERCHANT_CITY_EMPTY, MERCHANT_ZIP_EMPTY};
        for (int i = 0; i < DATA_FIELDS.size(); i++) {
            String field = DATA_FIELDS.get(i);
            formPage(client, answer(client, check, "ENTER", Map.of(field, "", "CONFIRM", "Y")),
                    lookedUp(field, "", "CONFIRM", "Y"), empty[i]);
        }

        WebClient.Response refusedX = formPage(client, answer(client, check, "ENTER", Map.of("CONFIRM", "X")),
                lookedUp("CONFIRM", "X"), INVALID_CONFIRMATION);
        formPage(client, answer(client, refusedX, "ENTER", Map.of("CONFIRM", "")), lookedUp(), CONFIRM_REQUEST);

        WebClient.Response refusedAccount = formPage(client,
                answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("ACTIDIN", "ABC")),
                holding("ACTIDIN", "ABC"), ACCOUNT_NOT_NUMERIC);
        formPage(client, answer(client, refusedAccount, "ENTER", Map.of("ACTIDIN", "")), holding(),
                NO_ACCOUNT_AND_NO_CARD);
        assertNothingWritten("by fields emptied after the page showed them");
    }

    // ------------------------------------------------------------------ file states the original cannot be given

    /**
     * An account with two cards cannot be used by its number: the read of the cross-reference
     * by account is answered with a duplicate key, which the program takes as any other
     * response: 'Unable to lookup Acct in XREF AIX file...', the card not filled in, nothing
     * added and one line with the response numbers 15 and 140 in the log. By the number of
     * either card with a Y the transaction is added for that card. By the card without a Y the
     * page asks for the confirmation with the account filled in, and the Y then sent goes by
     * the account and is refused; F5 by the card is refused the same way with the fields of
     * the last transaction on the page.
     */
    @Test
    void anAccountWithTwoCardsCannotBeUsedByItsNumber() {
        writeRecords(data -> data.add(ScreenData.File.CCXREF,
                Cotrn02cConversation.crossReference("4000000000000001", "000000001", ACCOUNT_1)));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> byNumber = holding();
        byNumber.putAll(completeForm("CONFIRM", "Y"));
        WebClient.Response[] refused = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(
                () -> refused[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
        formPage(client, refused[0], byNumber, ACCOUNT_LOOKUP_FAILED);
        assertOneResponseLine(logged, "a read by account that finds two cards", 15, 140);
        assertNothingWritten("by an account with two cards");

        WebClient.Response check = formPage(client,
                answer(client, page, "ENTER", completeForm("ACTIDIN", "", "CARDNIN", "4000000000000001")),
                lookedUp("CARDNIN", "4000000000000001"), CONFIRM_REQUEST);
        formPage(client, answer(client, check, "ENTER", Map.of("CONFIRM", "Y")),
                lookedUp("CARDNIN", "4000000000000001", "CONFIRM", "Y"), ACCOUNT_LOOKUP_FAILED);
        Map<String, String> copied = holding("ACTIDIN", ACCOUNT_1, "CARDNIN", "4000000000000001", "TTYPCD", "01", "TCATCD",
                "0001", "TRNSRC", "POS TERM", "TDESC", "Purchase at Kilback LLC", "TRNAMT", "+00000603.22", "TORIGDT",
                "2022-06-10", "MID", "800000000", "MNAME", "Kilback LLC", "MCITY", "Cummeratamouth", "MZIP", "53200-7529");
        formPage(client, answer(client, page, "F5", Map.of("CARDNIN", "4000000000000001")), copied, ACCOUNT_LOOKUP_FAILED);
        assertNothingWritten("by an account with two cards");

        formPage(client,
                answer(client, page, "ENTER", completeForm("ACTIDIN", "", "CARDNIN", "4000000000000001", "CONFIRM", "Y")),
                holding(), added(FIRST_NEW_ID));
        assertOnlyAdded(Map.of(FIRST_NEW_ID,
                recordOfTheCompleteForm(FIRST_NEW_ID).replace(CARD_1, "4000000000000001")));
    }

    /**
     * A browser of the application whose transaction file can be told how its next request
     * ends ({@link Cotrn02cTransactionFileAnswers}); it works on the same data files.
     */
    private static WebClient browserOfTheApplicationWithAnswers() {
        if (appWithAnswers == null) {
            appWithAnswers = WebApp.start(dir, Map.of("spring.main.sources", Cotrn02cTransactionFileAnswers.class.getName()));
        }
        return new WebClient(appWithAnswers.baseUrl());
    }

    /**
     * The start of the browse answers "not found": 'Transaction ID NOT found...' in red over
     * the fields as they were judged and the Y, with the cursor in the account number and
     * status 200. A response the program names leaves no line in the log; nothing is read
     * backward and nothing is written, and the conversation goes on: F4 blanks the form.
     */
    @Test
    void aBrowseStartThatFindsNothingIsAnsweredWithItsMessage() {
        WebClient client = browserOfTheApplicationWithAnswers();
        WebClient.Response page = arriveOnTheForm(client);
        WebClient.Response[] answer = new WebClient.Response[1];
        List<String> logged;
        Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.START_NOT_FOUND);
        try {
            logged = responseLinesLoggedBy(() -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
        } finally {
            Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.AS_THE_FILE);
        }

        WebClient.Response refused = formPage(client, answer[0], lookedUp("CONFIRM", "Y"), "Transaction ID NOT found...");
        assertEquals(List.of(), logged, "lines with response numbers in the log");
        assertNothingWritten("by a browse that could not start");
        freshForm(client, answer(client, refused, "F4", Map.of()));
    }

    /**
     * The start of the browse of F5 answers "not found": the key fields were judged before it,
     * so the account typed has its card beside it; nothing is copied, the description and the
     * amount typed and the Y stay as they were sent and the other fields stay empty, under
     * 'Transaction ID NOT found...' in red with the cursor in the account number and status
     * 200. No line is written to the log and no record changes. The conversation goes on: the
     * same page sent with F5 again, the file answering as it is, copies the last transaction,
     * and F4 blanks the form.
     */
    @Test
    void aBrowseStartOfF5ThatFindsNothingCopiesNothingAndIsAnsweredWithItsMessage() {
        WebClient client = browserOfTheApplicationWithAnswers();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> typed = Map.of("ACTIDIN", ACCOUNT_2, "TDESC", "kept", "TRNAMT", "+00000001.00", "CONFIRM", "Y");
        WebClient.Response[] answer = new WebClient.Response[1];
        List<String> logged;
        Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.START_NOT_FOUND);
        try {
            logged = responseLinesLoggedBy(() -> answer[0] = answer(client, page, "F5", typed));
        } finally {
            Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.AS_THE_FILE);
        }

        WebClient.Response refused = formPage(client, answer[0],
                holding("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TDESC", "kept", "TRNAMT", "+00000001.00", "CONFIRM", "Y"),
                "Transaction ID NOT found...");
        assertEquals(List.of(), logged, "lines with response numbers in the log");
        assertNothingWritten("by a browse of F5 that could not start");

        formPage(client, answer(client, refused, "F5", Map.of()),
                holding("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TTYPCD", "01", "TCATCD", "0001", "TRNSRC", "POS TERM",
                        "TDESC", "Purchase at Kilback LLC", "TRNAMT", "+00000603.22", "TORIGDT", "2022-06-10", "MID",
                        "800000000", "MNAME", "Kilback LLC", "MCITY", "Cummeratamouth", "MZIP", "53200-7529", "CONFIRM", "Y"),
                PROC_DATE_EMPTY);
        assertNothingWritten("by F5 on the sample file");
        freshForm(client, answer(client, refused, "F4", Map.of()));
    }

    /**
     * The write of the new record answers DUPKEY. The program names that response beside the
     * one for an id that is on file and answers both alike: 'Tran ID already exist...' in red
     * over the fields as they were judged and the Y, the cursor in the account number, no line
     * in the log and nothing written.
     */
    @Test
    void aWriteAnsweredWithADuplicateKeyIsRefusedLikeAnIdThatIsOnFile() {
        WebClient client = browserOfTheApplicationWithAnswers();
        WebClient.Response page = arriveOnTheForm(client);
        WebClient.Response[] answer = new WebClient.Response[1];
        List<String> logged;
        Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.WRITE_DUPLICATE_KEY);
        try {
            logged = responseLinesLoggedBy(() -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
        } finally {
            Cotrn02cTransactionFileAnswers.answerNext(Cotrn02cTransactionFileAnswers.Answer.AS_THE_FILE);
        }

        formPage(client, answer[0], lookedUp("CONFIRM", "Y"), ID_ALREADY_EXISTS);
        assertEquals(List.of(), logged, "lines with response numbers in the log");
        assertNothingWritten("by a write answered with a duplicate key");
    }

    /**
     * An id that is on file already, as a file state gives it: with 9999999999999999 and
     * 0000000000000000 both on file the add is refused with 'Tran ID already exist...', an
     * error over the fields kept, with no line in the log and no record changed.
     */
    @Test
    void anIdThatIsOnFileAlreadyIsShownInRedAndLeavesNoLineInTheLog() {
        writeRecords(data -> {
            data.add(ScreenData.File.TRANSACT, Cotrn02cConversation.transaction("9999999999999999").encode());
            data.add(ScreenData.File.TRANSACT, Cotrn02cConversation.transaction("0000000000000000").encode());
        });
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> logged = responseLinesLoggedBy(
                () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));

        formPage(client, answer[0], lookedUp("CONFIRM", "Y"), ID_ALREADY_EXISTS);
        assertEquals(List.of(), logged, "lines with response numbers in the log");
        assertNothingWritten("by an id that is on file already");
    }

    /**
     * The last character of the highest id is completed to the digit its code in the
     * original's files ends in before one is added: the letter X is read as 7 and the new id
     * is 9999999999999998; the letter J is read as 1 and the new id is 9999999999999992; A is
     * read as 1, I as 9, with the seventeenth digit of the sum dropped, and a space as 0. The
     * record with the letter stays as it is, and the new record is whole.
     */
    @Test
    void aLetterThatEndsTheHighestIdIsReadAsTheDigitOfTheOriginalsCode() {
        Map<String, String> next = new LinkedHashMap<>();
        next.put("999999999999999X", "9999999999999998");
        next.put("999999999999999J", "9999999999999992");
        next.put("999999999999999A", "9999999999999992");
        next.put("999999999999999I", "0000000000000000");
        next.put("999999999999999 ", "9999999999999991");
        for (Map.Entry<String, String> ids : next.entrySet()) {
            writeRecords(data -> data.add(ScreenData.File.TRANSACT,
                    Cotrn02cConversation.transaction(ids.getKey()).encode()));
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client);

            formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), holding(),
                    added(ids.getValue()));

            assertOnlyAdded(Map.of(ids.getValue(), recordOfTheCompleteForm(ids.getValue())));
        }
    }

    /**
     * A highest id of which the move into the numeric item leaves no number gives no next id:
     * spaces, letters or marks in its first fifteen places, or a last character that stands
     * for no digit. Nothing is written; the answer is the form with 'Unable to lookup
     * Transaction...' in red, the fields as they were judged and the Y, the cursor in the
     * account number, status 200 and no line in the log, since no file request was refused.
     * F4 then blanks the form, F5 still copies such a record like any other, and with that
     * record gone the same Enter adds under 0000000996722788.
     */
    @Test
    void aHighestIdThatIsNoNumberGivesNoIdAndNothingIsAdded() {
        for (String highest : List.of("9999999999      ", "99999999AB000000", "99999999JS000000", "9999999999999.99",
                "999999999999999.")) {
            writeRecords(data -> data.add(ScreenData.File.TRANSACT, Cotrn02cConversation.transaction(highest).encode()));
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client);
            WebClient.Response[] answer = new WebClient.Response[1];

            List<String> logged = responseLinesLoggedBy(
                    () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));

            WebClient.Response refused = formPage(client, answer[0], lookedUp("CONFIRM", "Y"), TRANSACTION_LOOKUP_FAILED);
            assertEquals(List.of(), logged, "lines with response numbers in the log after '" + highest + "'");
            assertNothingWritten("after the highest id '" + highest + "'");
            assertEquals(301, transactions(), "records on TRANSACT");

            formPage(client, answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_2)),
                    holding("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TTYPCD", "03", "TCATCD", "0005", "TRNSRC", "OPERATOR",
                            "TDESC", "Refund at Harbour Books", "TRNAMT", "-00000050.00", "TORIGDT", "2022-06-10",
                            "TPROCDT", "2022-06-11", "MID", "800000001", "MNAME", "Harbour Books", "MCITY", "Tacoma",
                            "MZIP", "98402-1234"),
                    CONFIRM_REQUEST);
            freshForm(client, answer(client, refused, "F4", Map.of()));
            assertNothingWritten("after the highest id '" + highest + "'");
        }

        writeRecords(data -> {});
        WebClient client = browser();
        formPage(client, answer(client, arriveOnTheForm(client), "ENTER", completeForm("CONFIRM", "Y")), holding(),
                added(FIRST_NEW_ID));
    }

    /**
     * F5 on a transaction file with no record has nothing to copy: the eleven fields of the
     * transaction are shown empty, whatever was typed in them, beside the account, its card
     * and the Y, and the answer is the first refusal of an empty page, 'Type CD can NOT be
     * empty...', with the cursor in the type. The file stays empty; the complete form with Y
     * then adds the first transaction under 0000000000000001.
     */
    @Test
    void f5OnAnEmptyTransactionFileShowsTheElevenFieldsEmpty() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        emptyTheTransactionFile();

        formPage(client, answer(client, page, "F5", completeForm("CONFIRM", "Y")),
                holding("ACTIDIN", ACCOUNT_1, "CARDNIN", CARD_1, "CONFIRM", "Y"), TYPE_EMPTY);
        assertEquals(0, transactions(), "records on TRANSACT");

        formPage(client, answer(client, page, "ENTER", completeForm("CONFIRM", "Y")), holding(),
                added("0000000000000001"));
        String record = stored("0000000000000001");
        assertNotNull(record, "the first transaction is not on file");
        assertEquals(recordOfTheCompleteForm("0000000000000001").substring(0, 330), record.substring(0, 330),
                "bytes 0 to 329 of the first transaction");
        assertEquals(1, transactions(), "records on TRANSACT");
    }

    // ------------------------------------------------------------------ file messages and the log

    /**
     * Every file outcome reaches the user as the program's message on the form, with status
     * 200, and the response of a request the program does not name is written to the log with
     * its two numbers and never to the page. The cross-reference taken away: by account
     * 'Unable to lookup Acct in XREF AIX file...', by card 'Unable to lookup Card # in XREF
     * file...'. The transaction file taken away: 'Unable to lookup Transaction...' for Enter
     * with Y and for F5. One line in the log for each, 'RESP:' and 'REAS:' each followed by its
     * number, 19 and 60 for a file that is not there; none for a number that is not found.
     * Nothing is written to any file, and after each the conversation goes on.
     */
    @Test
    void aFileThatIsNotThereIsAnsweredOnTheFormAndItsResponseIsLogged() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        WebClient.Response[] answer = new WebClient.Response[1];

        List<String> notFound = responseLinesLoggedBy(
                () -> answer[0] = answer(client, page, "ENTER", Map.of("ACTIDIN", NO_SUCH_ACCOUNT)));
        formPage(client, answer[0], holding("ACTIDIN", NO_SUCH_ACCOUNT), ACCOUNT_NOT_FOUND);
        assertEquals(List.of(), notFound, "lines with response numbers in the log for a number not found");

        takeAwayTheTransactionFile();
        List<String> browse = responseLinesLoggedBy(
                () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
        WebClient.Response refused = formPage(client, answer[0], lookedUp("CONFIRM", "Y"), TRANSACTION_LOOKUP_FAILED);
        assertOneResponseLine(browse, "the start of a browse on a transaction file that is not there", 19, 60);
        assertNoTransactionFile("after Enter with Y");
        assertFalse(Pattern.compile("RESP|REAS|\\d{2,}").matcher(shown(refused, "ERRMSG")).find(),
                "the message carries a response number");
        List<String> copy = responseLinesLoggedBy(
                () -> answer[0] = answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_2, "TDESC", "kept")));
        formPage(client, answer[0], holding("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TDESC", "kept"),
                TRANSACTION_LOOKUP_FAILED);
        assertOneResponseLine(copy, "the start of the browse of F5 on a transaction file that is not there", 19, 60);
        assertNoTransactionFile("after F5");

        takeAwayTheCrossReference();
        Map<String, String> typed = holding();
        typed.putAll(completeForm("CONFIRM", "Y"));
        List<String> byAccount = responseLinesLoggedBy(
                () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
        formPage(client, answer[0], typed, ACCOUNT_LOOKUP_FAILED);
        assertOneResponseLine(byAccount, "the read by account of a cross-reference that is not there", 19, 60);
        typed.put("ACTIDIN", "");
        typed.put("CARDNIN", CARD_1);
        List<String> byCard = responseLinesLoggedBy(() -> answer[0] = answer(client, page, "ENTER",
                completeForm("ACTIDIN", "", "CARDNIN", CARD_1, "CONFIRM", "Y")));
        WebClient.Response last = formPage(client, answer[0], typed, CARD_LOOKUP_FAILED);
        assertOneResponseLine(byCard, "the read by card of a cross-reference that is not there", 19, 60);
        assertFalse(Pattern.compile("RESP|REAS|\\d{2,}").matcher(shown(last, "ERRMSG")).find(),
                "the message carries a response number");
        for (String other : List.of("ACCTDAT", "CARDDAT", "CUSTDAT", "USRSEC")) {
            assertEquals(recordsOnFile.get(other), DataDump.of(dir).get(other), other);
        }

        freshForm(client, answer(client, last, "F4", Map.of()));
    }

    /**
     * A transaction file that can be browsed and not written: 'Unable to Add Transaction...'
     * in red over the fields as they were judged and the Y, the cursor in the account number,
     * one line in the log, 'RESP:' and 'REAS:' with the numbers of the refused write, 16 and
     * 20, and no record changed.
     */
    @Test
    void aWriteThatIsRefusedIsShownInRedAndLogged() throws IOException {
        Path file = ScreenData.File.TRANSACT.in(dir);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("r--r--r--"));
        try (WebApp fresh = WebApp.start(dir)) {
            WebClient client = new WebClient(fresh.baseUrl());
            WebClient.Response page = arriveOnTheForm(client);
            WebClient.Response[] answer = new WebClient.Response[1];

            List<String> logged = responseLinesLoggedBy(
                    () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));

            formPage(client, answer[0], lookedUp("CONFIRM", "Y"), UNABLE_TO_ADD);
            assertOneResponseLine(logged, "the write to a transaction file that cannot be written", 16, 20);
            assertNothingWritten("by a write that was refused");
        } finally {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--r--"));
        }
    }

    /**
     * A backward read that fails in a browse that started: with the block of the file that
     * holds the record of the highest transaction unreadable, while the keys of the file can
     * be read, the browse starts and its read fails: Enter with Y and F5 are each answered with
     * 'Unable to lookup Transaction...', one line in the log each, 'RESP:' and 'REAS:' with
     * the numbers of the read that failed, 17 and 120, and not a byte of the file changes. The
     * conversation goes on.
     */
    @Test
    void aBackwardReadThatFailsIsShownInRedAndLogged() throws IOException {
        Path file = ScreenData.File.TRANSACT.in(dir);
        byte[] intact = Files.readAllBytes(file);
        byte[] wanted = ("0000000996722787" + "01" + "0001" + "POS TERM").getBytes(StandardCharsets.ISO_8859_1);
        int blockSize = ((intact[16] & 0xFF) << 8) | (intact[17] & 0xFF);
        int at = -1;
        for (int i = blockSize; i <= intact.length - wanted.length && at < 0; i++) {
            if (Arrays.equals(intact, i, i + wanted.length, wanted, 0, wanted.length)) {
                at = i;
            }
        }
        assertTrue(at >= 0, "the record of the highest transaction is stored behind the first block");
        byte[] damaged = intact.clone();
        int block = at / blockSize;
        Arrays.fill(damaged, block * blockSize, (block + 1) * blockSize, (byte) 0);
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Files.write(file, damaged);
        try {
            WebClient.Response[] answer = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(
                    () -> answer[0] = answer(client, page, "ENTER", completeForm("CONFIRM", "Y")));
            WebClient.Response refused = formPage(client, answer[0], lookedUp("CONFIRM", "Y"), TRANSACTION_LOOKUP_FAILED);
            assertOneResponseLine(logged, "the backward read of a record that cannot be read", 17, 120);

            List<String> copy = responseLinesLoggedBy(
                    () -> answer[0] = answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_2, "TDESC", "kept")));
            formPage(client, answer[0], holding("ACTIDIN", ACCOUNT_2, "CARDNIN", CARD_2, "TDESC", "kept"),
                    TRANSACTION_LOOKUP_FAILED);
            assertOneResponseLine(copy, "the backward read of F5 of a record that cannot be read", 17, 120);
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");
            freshForm(client, answer(client, refused, "F4", Map.of()));
        } finally {
            Files.write(file, intact);
        }
        assertNothingWritten("by a backward read that failed");
    }

    /**
     * F5 shows a record through the fields of the form and with Y adds what the page then
     * holds: an amount of nine digits before the point without its first, the first 60, 30 and
     * 25 characters of description, merchant name and city, and timestamps of the date alone;
     * the amount of the new record is the amount shown, +23456789.01, stored as 0234567890A.
     */
    @Test
    void theCopyOfF5IsAddedAsThePageHoldsIt() {
        TransactionRecord large = Cotrn02cConversation.transaction("0000000996722790");
        large.setAmount(new BigDecimal("123456789.01"));
        large.setDescription("D".repeat(59) + "E" + "F".repeat(40));
        large.setMerchantName("N".repeat(29) + "O" + "P".repeat(20));
        large.setMerchantCity("C".repeat(24) + "D" + "E".repeat(25));
        writeRecords(data -> data.add(ScreenData.File.TRANSACT, large.encode()));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, answer(client, page, "F5", Map.of("ACTIDIN", ACCOUNT_1, "CONFIRM", "Y")), holding(),
                added("0000000996722791"));

        assertOnlyAdded(Map.of("0000000996722791", "0000000996722791" + "03" + "0005" + "OPERATOR  " + "D".repeat(59)
                + "E" + " ".repeat(40) + "0234567890A" + "800000001" + "N".repeat(29) + "O" + " ".repeat(20)
                + "C".repeat(24) + "D" + " ".repeat(25) + "98402-1234" + CARD_1 + "2022-06-10" + " ".repeat(16)
                + "2022-06-11" + " ".repeat(16) + " ".repeat(20)));
    }
}
