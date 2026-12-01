package carddemo.screens.cotrn00c;

import static carddemo.screens.cotrn00c.Cotrn00cConversation.ALREADY_AT_BOTTOM;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.ALREADY_AT_TOP;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.INPUT_FIELDS;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.INVALID_KEY;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.INVALID_SELECTION;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.NOTHING_FOUND;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.NOT_NUMERIC;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.REACHED_BOTTOM;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.REACHED_TOP;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.SAMPLE;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.SAMPLE_LAST_TEN;
import static carddemo.screens.cotrn00c.Cotrn00cConversation.UNABLE_TO_LOOKUP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.ScreenCatalog;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.harness.contract.WebClient;
import carddemo.web.HostileInput;
import carddemo.web.data.DataFiles;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.yaml.snakeyaml.Yaml;

/**
 * What the transaction list (COTRN00C) must do as a web page and a terminal never shows: which
 * requests reach it at all, what an arrival by address is, that the place in the list and the
 * rows shown travel with the page, what is made of input a browser can send and a terminal
 * cannot, where a selection and F3 are sent and what they carry, the cursor and the kind of
 * each message. Expected texts and states are those of the COBOL program and of map COTRN0A.
 */
class Cotrn00cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String LIST = ScreenCatalog.get().url("COTRN00C");
    private static final String VIEW = ScreenCatalog.get().url("COTRN01C");

    private static Path dir;
    private static WebApp app;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cotrn00c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        records(Cotrn00cConversation::sampleFile);
        app = WebApp.start(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
    }

    /** Every test starts on the sample files unless it writes its own. */
    @BeforeEach
    void sampleFiles() {
        records(Cotrn00cConversation::sampleFile);
    }

    /** Writes the six data files anew with the given records. */
    private static void records(Consumer<ScreenData> records) {
        ScreenData data = new ScreenData(dir);
        records.accept(data);
        data.write();
    }

    private static void deleteTransactions(List<String> transactionIds) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            file.openIO("TRANSACT");
            for (String transactionId : transactionIds) {
                byte[] key = transactionId.getBytes(StandardCharsets.ISO_8859_1);
                file.readAt(key);
                file.delete(key);
            }
        }
    }

    private static void addTransaction(byte[] record) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            file.openIO("TRANSACT");
            file.write(record);
        }
    }

    private static void removeTransactionFile() throws Exception {
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.TRANSACT.in(dir).toString())) {
            admin.deleteCluster("TRANSACT");
        }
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

    /**
     * What a field of a page holds from its first position on: the value of an input, the text
     * of any other element read from the character behind its opening tag. Blanks in front
     * count, blanks behind do not.
     */
    private static String shown(WebClient.Response page, String field) {
        String element = tag(page, field);
        if (isInput(element)) {
            String value = attribute(element, "value");
            return value == null ? "" : value.stripTrailing();
        }
        Matcher text = Pattern.compile("data-field=\"" + field + "\"[^>]*>([^<]*)").matcher(page.body());
        assertTrue(text.find(), "the page has no element for " + field);
        return unescape(text.group(1)).stripTrailing();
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

    /** The ids the ten rows of a list page show, blank rows as empty strings. */
    private static List<String> rows(WebClient.Response page) {
        List<String> ids = new ArrayList<>();
        for (int row = 1; row <= 10; row++) {
            ids.add(shown(page, String.format("TRNID%02d", row)));
        }
        return ids;
    }

    /** Ten rows: the given ids from the first row down and blank rows below them. */
    private static List<String> tenRows(List<String> ids) {
        List<String> rows = new ArrayList<>(ids);
        while (rows.size() < 10) {
            rows.add("");
        }
        return rows;
    }

    private static List<String> sample(int first, int last) {
        return SAMPLE.subList(first - 1, last);
    }

    /** What the four fields of one row show: id, date, description and amount. */
    private record Row(String id, String date, String description, String amount) {}

    /** A row that shows no transaction. */
    private static final Row BLANK_ROW = new Row("", "", "", "");

    /** Transactions number first to last of "a file of N" as consecutive rows show them. */
    private static List<Row> numbered(int first, int last) {
        List<Row> rows = new ArrayList<>();
        for (int k = first; k <= last; k++) {
            rows.add(new Row(Cotrn00cConversation.id(k), Cotrn00cConversation.dateShown(k), "Transaction number " + k,
                    Cotrn00cConversation.amountShown(k)));
        }
        return rows;
    }

    /** What the four fields of one row of a page show. */
    private static Row row(WebClient.Response page, int row) {
        return new Row(shown(page, String.format("TRNID%02d", row)), shown(page, String.format("TDATE%02d", row)),
                shown(page, String.format("TDESC%02d", row)), shown(page, String.format("TAMT%03d", row)));
    }

    /**
     * Asserts the four fields of all ten rows of a page: the given rows from the first row
     * down, and nothing in any field of the rows below them.
     */
    private static void assertRows(WebClient.Response page, List<Row> rows, String when) {
        assertTrue(rows.size() <= 10, "a page has ten rows");
        for (int row = 1; row <= 10; row++) {
            assertEquals(row <= rows.size() ? rows.get(row - 1) : BLANK_ROW, row(page, row), when + ": row " + row);
        }
    }

    /**
     * Asserts what the ten selection fields of a page show, as one string of ten characters:
     * position n is the character in SEL000n, a blank for none.
     */
    private static void assertMarks(WebClient.Response page, String marks, String when) {
        assertEquals(10, marks.length(), "one character per row");
        StringBuilder shown = new StringBuilder();
        for (int row = 1; row <= 10; row++) {
            String mark = shown(page, String.format("SEL%04d", row));
            shown.append(mark.isEmpty() ? " " : mark);
        }
        assertEquals(marks, shown.toString(), when + ": the ten selection fields");
    }

    /**
     * Every record of the six data files as it is now, by file and by key: users, accounts,
     * cards, cross-references, customers and transactions.
     */
    private static Map<String, Map<String, String>> recordsOnFile() {
        Map<String, Map<String, String>> files = DataDump.of(dir);
        assertTrue(files.keySet().containsAll(List.of("USRSEC", "ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "TRANSACT")),
                "the six data files are there: " + files.keySet());
        return files;
    }

    private static Map<String, Map<String, String>> copyOf(Map<String, Map<String, String>> files) {
        Map<String, Map<String, String>> copy = new TreeMap<>();
        files.forEach((file, records) -> copy.put(file, new TreeMap<>(records)));
        return copy;
    }

    /** The records as given, with the named transactions taken out of the transaction file. */
    private static Map<String, Map<String, String>> withoutTransactions(Map<String, Map<String, String>> files,
            List<String> transactionIds) {
        Map<String, Map<String, String>> expected = copyOf(files);
        for (String transactionId : transactionIds) {
            String key = HexFormat.of().formatHex(transactionId.getBytes(StandardCharsets.ISO_8859_1));
            assertNotNull(expected.get("TRANSACT").remove(key), "transaction " + transactionId + " was on file");
        }
        return expected;
    }

    /** The records as given, with the given records added to the transaction file. */
    private static Map<String, Map<String, String>> withTransactions(Map<String, Map<String, String>> files,
            List<byte[]> transactions) {
        Map<String, Map<String, String>> expected = copyOf(files);
        for (byte[] record : transactions) {
            assertEquals(350, record.length, "length of a transaction record");
            assertNull(expected.get("TRANSACT").put(HexFormat.of().formatHex(record, 0, 16),
                    HexFormat.of().formatHex(record)), "the transaction was not on file before");
        }
        return expected;
    }

    /**
     * The list page an answer leads to, as every send of the list looks: CT00 and COTRN00C in
     * the header with the two titles, date and time, the page number, what the search field
     * shows, the whole message, and the ids of the ten rows. Fails when the answer is another
     * page.
     *
     * <p>The program moves no attribute and no color and places the cursor in the search field
     * on every send, so every page also has the state of map COTRN0A ({@link #assertPageState}).
     */
    private static WebClient.Response listPage(WebClient client, WebClient.Response answer, String pageNumber,
            String search, String message, List<String> ids) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COTRN00C", page.program(), "the list is shown");
        assertEquals("CT00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertEquals(pageNumber, shown(page, "PAGENUM"), "page number");
        assertEquals(search, shown(page, "TRNIDIN"), "what the search field shows");
        assertEquals(tenRows(ids), rows(page), "the ids of the ten rows");
        assertPageState(page, message);
        return page;
    }

    /**
     * The state of a list page, which is that of map COTRN0A in every answer: each of the 59
     * fields on the page once; the search field and the ten selection fields inputs that can be
     * typed into, shown, and never marked in error; every other field protected and shown; the
     * cursor in the search field and nowhere else. The message line is bright red by the map
     * and the program moves no color, so each of its nine messages is an error, the notices
     * that come with a page read without fault included; an empty message line has no kind.
     */
    private static void assertPageState(WebClient.Response page, String message) {
        String state = "'" + message + "'";
        List<String> fields = new ArrayList<>(List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02",
                "CURTIME", "PAGENUM", "TRNIDIN", "ERRMSG"));
        for (int row = 1; row <= 10; row++) {
            fields.add(String.format("SEL%04d", row));
            fields.add(String.format("TRNID%02d", row));
            fields.add(String.format("TDATE%02d", row));
            fields.add(String.format("TDESC%02d", row));
            fields.add(String.format("TAMT%03d", row));
        }
        assertEquals(59, fields.size());
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
            String shownAs = tag(page, field);
            boolean typeable = isInput(shownAs) && !has(shownAs, "readonly") && !has(shownAs, "disabled");
            assertEquals(INPUT_FIELDS.contains(field), typeable,
                    state + ": " + field + (typeable ? " can be typed into" : " cannot be typed into"));
            String type = attribute(shownAs, "type");
            assertFalse(has(shownAs, "hidden") || "hidden".equalsIgnoreCase(type) || "password".equalsIgnoreCase(type),
                    state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
            assertEquals(field.equals("TRNIDIN"), Pattern.compile("(?<![\\w-])autofocus\\b").matcher(shownAs).find(),
                    state + ": the cursor " + (field.equals("TRNIDIN") ? "is not in the search field" : "is in " + field));
        }
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        String kind = attribute(tag(page, "ERRMSG"), "data-message-kind");
        if (message.isEmpty()) {
            assertNull(kind, "an empty message line has no kind");
        } else {
            assertEquals("error", kind, state + " is shown in red");
        }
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

    /** Signs USER0001 on and takes option 6 of the main menu: the first page of the list as it arrives. */
    private static WebClient.Response arriveOnTheList(WebClient client) {
        return arriveOnTheListAs(client, "USER0001");
    }

    private static WebClient.Response arriveOnTheListAs(WebClient client, String userId) {
        WebClient.Response menu = followed(client, signOn(client, userId));
        assertEquals("COMEN01C", menu.program(), userId + " is on the main menu");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "06", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(taken.isRedirect() && LIST.equals(path(taken.location())),
                "option 6 does not transfer to the list (status " + taken.status() + ", to " + taken.location() + ")");
        WebClient.Response page = followed(client, taken);
        assertEquals("COTRN00C", page.program(), "the list is shown");
        return page;
    }

    /**
     * Sends a page of the list back as a browser does: every input as the page shows it, what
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
        return client.send("POST", LIST, WebClient.encode(form));
    }

    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return followed(client, answer(client, page, key, Map.of()));
    }

    /** The second page of the sample file: the list from the menu, then F8. */
    private static WebClient.Response secondPage(WebClient client) {
        return listPage(client, answer(client, arriveOnTheList(client), "F8", Map.of()), "00000002", "", "",
                sample(11, 20));
    }

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what the list really hands over.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> unsealed(String sealed) {
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            String text = ((ApplicationContext) held.get(app)).getBean(PageSeal.class).open(sealed).orElse(null);
            assertNotNull(text, "the value was not sealed by this application: " + sealed);
            return (Map<String, Object>) new Yaml().load(text);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Asserts the transfer to the transaction view: a redirect to its address that hands over
     * the selected id, COTRN00C as the program handing over and Enter as the key of the task.
     */
    @SuppressWarnings("unchecked")
    private static void assertOpensTheView(WebClient.Response answer, String transactionId) {
        assertTrue(answer.isRedirect(), "no transfer to the view (status " + answer.status() + ")");
        assertEquals(VIEW, path(answer.location()), "address of the transaction view");
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals("COTRN01C", sent.get("to"), "target program");
        assertEquals("USER0001", sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COTRN00C", handover.get("fromProgram"), "program handing over");
        assertEquals("ENTER", handover.get("key"), "key of the task");
        assertEquals(transactionId, handover.get("selected"), "the id handed over");
    }

    /**
     * The text of a page that is not a mapped screen, as the one element with data-plain-text
     * carries it, without the blanks behind it.
     */
    private static String plainText(WebClient.Response page, String when) {
        Matcher text = Pattern.compile("<\\w+\\b[^>]*\\sdata-plain-text(?=[\\s=>/])[^>]*>([^<]*)<").matcher(page.body());
        assertTrue(text.find(), when + ": the page carries no plain text");
        String shown = unescape(text.group(1)).stripTrailing();
        assertFalse(text.find(), when + ": the page carries plain text twice");
        return shown;
    }

    private static void assertSentToSignOn(WebClient.Response answer, String what) {
        assertTrue(answer.isRedirect() && SIGN_ON.equals(path(answer.location())),
                what + " is not sent to the sign-on screen (status " + answer.status() + ", to " + answer.location() + ")");
    }

    // ------------------------------------------------------------------ access

    /**
     * With no signed-on session every method is sent to the sign-on screen and nothing of the
     * list runs: GET, PUT, PATCH, DELETE, HEAD and OPTIONS, and a POST that carries a search id,
     * a mark and a key.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            assertSentToSignOn(browser().send(method, LIST, null), method + " with no session");
        }
        for (String key : List.of("ENTER", "F8", "F3")) {
            assertSentToSignOn(browser().send("POST", LIST, WebClient.encode(
                            Map.of("TRNIDIN", "0000000025430891", "SEL0001", "S", "key", key))),
                    "POST of fields and " + key + " with no session");
        }
    }

    /**
     * A POST with no session that carries a key and nothing else is the transaction started
     * with that key: the list hands over to sign-on, which answers Enter with 'Please enter
     * User ID ...', F3 with the sign-off text, and F7, F8, F5, Clear, PA1 and PA2 with 'Invalid
     * key pressed. Please see below...'. No list is shown and nobody is signed on.
     */
    @Test
    void aKeyAloneWithoutASessionIsAnsweredBySignOn() {
        WebClient withEnter = browser();
        WebClient.Response page = followed(withEnter, withEnter.send("POST", LIST, WebClient.encode(Map.of("key", "ENTER"))));
        assertEquals("COSGN00C", page.program(), "Enter: the sign-on screen");
        assertEquals("Please enter User ID ...", shown(page, "ERRMSG"));
        assertSentToSignOn(withEnter.get(LIST), "the list after a start with Enter");

        WebClient withF3 = browser();
        page = followed(withF3, withF3.send("POST", LIST, WebClient.encode(Map.of("key", "F3"))));
        assertEquals(200, page.status());
        assertTrue(page.body().contains("data-plain-text"), "F3: the sign-off text page");
        assertTrue(page.body().contains("Thank you for using CardDemo application..."), "F3: the sign-off text");
        assertNull(page.program(), "F3: no screen is shown");
        assertSentToSignOn(withF3.get(LIST), "the list after a start with F3");

        for (String key : List.of("F7", "F8", "F5", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            page = followed(client, client.send("POST", LIST, WebClient.encode(Map.of("key", key))));
            assertEquals("COSGN00C", page.program(), key + ": the sign-on screen");
            assertEquals(INVALID_KEY, shown(page, "ERRMSG"), key);
            assertEquals("", shown(page, "USERID"), key);
        }
    }

    /**
     * After the session ended (F3 on the main menu) a list page kept in the browser is answered
     * like a request with no session: sent to the sign-on screen, no page turned.
     */
    @Test
    void aKeptListPageIsSentToSignOnOnceTheSessionEnded() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheList(client);
        WebClient.Response menu = followed(client, answer(client, kept, "F3", Map.of()));
        assertEquals("COMEN01C", menu.program(), "F3 on the list shows the main menu");
        Map<String, String> form = inputs(menu);
        form.put("key", "F3");
        client.send("POST", MENU, WebClient.encode(form));

        assertSentToSignOn(answer(client, kept, "F8", Map.of()), "a kept list page after the session ended");
        assertSentToSignOn(client.get(LIST), "the list after the session ended");
    }

    /**
     * The list tests no user type: an administrator's session that opens its address gets the
     * same first page, can page it, and F3 leads to the main menu's address.
     */
    @Test
    void anAdministratorsSessionGetsTheSameList() {
        WebClient client = browser();
        followed(client, signOn(client, "ADMIN001"));

        WebClient.Response page = listPage(client, client.get(LIST), "00000001", "", "", sample(1, 10));
        page = listPage(client, answer(client, page, "F8", Map.of()), "00000002", "", "", sample(11, 20));

        WebClient.Response left = answer(client, page, "F3", Map.of());
        assertTrue(left.isRedirect() && MENU.equals(path(left.location())),
                "F3 does not transfer to the main menu (status " + left.status() + ", to " + left.location() + ")");
    }

    // ------------------------------------------------------------------ arrivals

    /**
     * A signed-on session that opens the list by its address arrives as from the menu: the
     * first page from the first record with no message. After paging to the third page, after a
     * refused search id and after an invalid selection, opening the address again shows the
     * first page with no message, no search id and no mark. Parameters in the address search,
     * select and page nothing.
     */
    @Test
    void openingTheListByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheList(client);
        page = press(client, page, "F8");
        page = listPage(client, answer(client, page, "F8", Map.of()), "00000003", "", "", sample(21, 30));
        listPage(client, client.get(LIST), "00000001", "", "", sample(1, 10));

        page = listPage(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "ABC")), "00000003", "ABC",
                NOT_NUMERIC, sample(21, 30));
        listPage(client, client.get(LIST), "00000001", "", "", sample(1, 10));

        page = listPage(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "", "SEL0003", "X")), "00000001", "",
                INVALID_SELECTION, sample(1, 10));
        assertEquals("X", shown(page, "SEL0003"));
        WebClient.Response again = listPage(client, client.get(LIST), "00000001", "", "", sample(1, 10));
        assertEquals("", shown(again, "SEL0003"), "a mark survived the arrival");

        for (String query : List.of("?TRNIDIN=0000000025430891&key=ENTER", "?SEL0001=S", "?key=F8", "?key=F3")) {
            listPage(client, client.get(LIST + query), "00000001", "", "", sample(1, 10));
        }
    }

    /**
     * A POST that brings back no list page of this user is the same arrival, whatever else it
     * carries: with no page state, with a state that was altered, with the state of the main
     * menu's page and with the state of another user's list page. F3 does not lead to the menu,
     * F8 and F7 turn no page, F5 gets no invalid-key message and skips no record, 'S' opens no
     * transaction and a search id searches nothing: each time the first page from the first
     * record with no message.
     */
    @Test
    void aPostThatBringsBackNoListPageOfThisUserIsAnArrival() {
        WebClient client = browser();
        WebClient.Response own = secondPage(client);
        String ownState = inputs(own).get("state");
        String menuState = inputs(client.get(MENU)).get("state");
        WebClient other = browser();
        followed(other, signOn(other, "USER0002"));
        String othersState = inputs(press(other, other.get(LIST), "F8")).get("state");
        assertNotNull(othersState, "the other user's page carries a state");

        List<Map<String, String>> requests = List.of(
                Map.of("key", "F3"), Map.of("key", "F8"), Map.of("key", "F7"), Map.of("key", "F5"),
                Map.of("key", "ENTER", "SEL0002", "S"), Map.of("key", "ENTER", "TRNIDIN", "0000000025430891"),
                Map.of());
        List<String> states = new ArrayList<>();
        states.add(null);
        states.add("");
        states.add(ownState.substring(0, ownState.length() - 2) + (ownState.endsWith("AA") ? "BB" : "AA"));
        assertNotNull(menuState, "the main menu's page carries a state");
        states.add(menuState);
        states.add(othersState);
        for (String state : states) {
            for (Map<String, String> request : requests) {
                Map<String, String> form = new LinkedHashMap<>(request);
                if (state != null) {
                    form.put("state", state);
                }
                WebClient.Response answered = client.send("POST", LIST, WebClient.encode(form));
                assertFalse(answered.isRedirect() && !LIST.equals(path(answered.location())),
                        form.keySet() + " left the list for " + answered.location());
                listPage(client, answered, "00000001", "", "", sample(1, 10));
            }
        }
    }

    // ------------------------------------------------------------------ the page carries the conversation

    /**
     * Two tabs page independently, because each page carries its own place in the list. Tab A
     * is on the third page; tab B, opened afterward, shows the first. F8 in B shows the second
     * page; F8 on A's page then shows the fourth and F7 on A's page the second. A refused search
     * in B, which sets the page counter of B's page back, does not make F7 on A's page answer
     * 'You are already at the top of the page...'.
     */
    @Test
    void twoTabsPageIndependently() {
        WebClient client = browser();
        WebClient.Response tabA = press(client, press(client, arriveOnTheList(client), "F8"), "F8");
        assertEquals("00000003", shown(tabA, "PAGENUM"));
        WebClient.Response tabB = listPage(client, client.get(LIST), "00000001", "", "", sample(1, 10));

        tabB = listPage(client, answer(client, tabB, "F8", Map.of()), "00000002", "", "", sample(11, 20));
        listPage(client, answer(client, tabA, "F8", Map.of()), "00000004", "", "", sample(31, 40));
        listPage(client, answer(client, tabA, "F7", Map.of()), "00000002", "", "", sample(11, 20));

        listPage(client, answer(client, tabB, "ENTER", Map.of("TRNIDIN", "ABC")), "00000002", "ABC", NOT_NUMERIC,
                sample(11, 20));
        listPage(client, answer(client, tabA, "F7", Map.of()), "00000002", "", "", sample(11, 20));
    }

    /**
     * An old page sent again answers from the state it carries, and sending a page twice gives
     * the same answer twice: the second page sent with F8 shows the third page both times, and
     * sent with F7 afterward the first.
     */
    @Test
    void anOldPageSentAgainAnswersFromTheStateItCarries() {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);

        listPage(client, answer(client, second, "F8", Map.of()), "00000003", "", "", sample(21, 30));
        listPage(client, answer(client, second, "F8", Map.of()), "00000003", "", "", sample(21, 30));
        listPage(client, answer(client, second, "F7", Map.of()), "00000001", "", REACHED_TOP, sample(1, 10));
    }

    /**
     * A selection is resolved against the rows of the page that was submitted. With a
     * transaction added below the first id after the page was shown, so that the third record
     * on file is another one, 'S' in the third row opens the view for the id the page shows in
     * its third row. With that transaction deleted instead, the view is still opened for the id
     * the row showed.
     */
    @Test
    void aSelectionIsResolvedAgainstTheRowsOfThePageSubmitted() throws Exception {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheList(client);
        addTransaction(Cotrn00cConversation.transaction("0000000000000005", "Added below the first", "12.00",
                "2023-11-05 10:15:30.000000"));

        assertOpensTheView(answer(client, kept, "ENTER", Map.of("SEL0003", "S")), "0000000006292564");

        deleteTransactions(List.of("0000000006292564"));
        assertOpensTheView(answer(client, kept, "ENTER", Map.of("SEL0003", "S")), "0000000006292564");
    }

    /**
     * The answers that keep the rows show the rows of the page that was submitted, not rows
     * read anew. With the twelfth transaction deleted after the second page was shown, an
     * invalid key, a refused search id and a search above the highest id each show the second
     * page with the deleted transaction still in its second row.
     */
    @Test
    void theAnswersThatKeepTheRowsShowTheRowsOfThePageSubmitted() throws Exception {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);
        deleteTransactions(List.of("0000000028097268"));

        WebClient.Response page = listPage(client, answer(client, second, "F5", Map.of()), "00000002", "",
                INVALID_KEY, sample(11, 20));
        assertEquals("Purchase at Wolf, Cruicksh", shown(page, "TDESC02"));
        assertEquals("+00000250.22", shown(page, "TAMT002"));
        assertEquals("06/10/22", shown(page, "TDATE02"));

        listPage(client, answer(client, second, "ENTER", Map.of("TRNIDIN", "ABC")), "00000002", "ABC", NOT_NUMERIC,
                sample(11, 20));
        listPage(client, answer(client, second, "ENTER", Map.of("TRNIDIN", "9999999999999999")), "00000002",
                "9999999999999999", NOTHING_FOUND, sample(11, 20));
    }

    // ------------------------------------------------------------------ protected means protected

    /**
     * Values sent for protected fields decide nothing. 'S' in the second row with another id
     * sent for that row opens the view for the id the page showed. An invalid key with other
     * text sent for a description, an amount, the page number, the message, the program name
     * and a title shows the true values. A page number of 9 sent with F7 on the first page is
     * refused all the same.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        assertOpensTheView(answer(client, first, "ENTER", Map.of("SEL0002", "S", "TRNID02", "0000000996722787")),
                "0000000001774260");

        Map<String, String> changed = new LinkedHashMap<>();
        changed.put("TDESC01", "Changed description");
        changed.put("TAMT001", "+99999999.99");
        changed.put("TDATE01", "01/01/01");
        changed.put("TRNID01", "0000000996722787");
        changed.put("PAGENUM", "00000009");
        changed.put("ERRMSG", "Changed message");
        changed.put("PGMNAME", "COSGN00C");
        changed.put("TRNNAME", "ZZZZ");
        changed.put("TITLE01", "Changed title");
        changed.put("CURDATE", "12/31/99");
        WebClient.Response page = listPage(client, answer(client, first, "F5", changed), "00000001", "", INVALID_KEY,
                sample(1, 10));
        assertEquals("Purchase at Abshire-Lowe", shown(page, "TDESC01"));
        assertEquals("+00000504.77", shown(page, "TAMT001"));
        assertEquals("06/10/22", shown(page, "TDATE01"));

        listPage(client, answer(client, first, "F7", Map.of("PAGENUM", "00000009")), "00000001", "", ALREADY_AT_TOP,
                sample(1, 10));
    }

    /**
     * 'S' beside a row that shows nothing selects nothing, also when an existing id is sent
     * for that row: on a list of three the list is shown again with its bottom message and the
     * mark, and no view is opened.
     */
    @Test
    void anIdSentForABlankRowSelectsNothing() {
        records(data -> Cotrn00cConversation.fileOf(data, 3));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheList(client);

        page = listPage(client, answer(client, page, "ENTER", Map.of("SEL0005", "S", "TRNID05", "0000000000000200")),
                "00000001", "", REACHED_BOTTOM, Cotrn00cConversation.ids(1, 3));
        assertEquals("S", shown(page, "SEL0005"), "the mark stays in its field");
    }

    // ------------------------------------------------------------------ robustness

    /**
     * Input longer than its field is cut to the field. Seventeen digits in the search field
     * search the first sixteen; seventeen letters are refused; 'SX' in a selection field selects
     * and 'XS' is refused.
     */
    @Test
    void inputLongerThanItsFieldIsCutToTheField() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        listPage(client, answer(client, first, "ENTER", Map.of("TRNIDIN", "00000000254308919")), "00000001", "", "",
                sample(11, 20));
        listPage(client, answer(client, first, "ENTER", Map.of("TRNIDIN", "ABCDEFGHIJKLMNOPQ")), "00000001",
                "ABCDEFGHIJKLMNOP", NOT_NUMERIC, sample(1, 10));
        assertOpensTheView(answer(client, first, "ENTER", Map.of("SEL0002", "SX")), "0000000001774260");
        WebClient.Response page = listPage(client, answer(client, first, "ENTER", Map.of("SEL0002", "XS")),
                "00000001", "", INVALID_SELECTION, sample(1, 10));
        assertEquals("X", shown(page, "SEL0002"));
    }

    /**
     * A key that is missing, empty or no key name, sent with a valid page, is answered like any
     * other key: 'Invalid key pressed. Please see below...' on the page as it was sent, the
     * search id and the mark included; no page is turned and nothing is searched.
     */
    @Test
    void aMissingEmptyOrUnknownKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);
        Map<String, String> typed = Map.of("TRNIDIN", "12AB", "SEL0003", "S");

        List<String> keys = new ArrayList<>(List.of("", "F25", "F0", "ENTER ", "enter", "PF8", "F8 ", "f8", "CLEAR "));
        keys.add(null);
        for (String key : keys) {
            WebClient.Response page = listPage(client, answer(client, second, key, typed), "00000002", "12AB",
                    INVALID_KEY, sample(11, 20));
            assertEquals("S", shown(page, "SEL0003"), "key '" + key + "'");
        }
    }

    /**
     * A field missing from the form is a field nothing was typed into: a page sent back with
     * its state and Enter and no field of the map lists from the first record with no message.
     * Parameters the page does not have are ignored.
     */
    @Test
    void aFieldMissingFromTheFormIsAnUntouchedField() {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);
        String state = inputs(second).get("state");

        listPage(client, client.send("POST", LIST, WebClient.encode(Map.of("state", state, "key", "ENTER"))),
                "00000001", "", "", sample(1, 10));
        listPage(client, client.send("POST", LIST, WebClient.encode(Map.of("state", state, "key", "F8",
                "SEL0011", "S", "TRNID", "0000000025430891", "page", "9", "unknown", "x"))),
                "00000003", "", "", sample(21, 30));
    }

    /**
     * Characters a terminal cannot send are data that is not numeric and no valid mark: a tab,
     * a control character and a character outside Latin-1 in the search field each get 'Tran ID
     * must be Numeric ...'; in the selection field of a row that shows a transaction each gets
     * 'Invalid selection. Valid value is S'. None is answered with a server error.
     */
    @Test
    void charactersATerminalCannotSendAreRefused() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        for (String typed : List.of("12\t34", "\u0001", "000000000068358\u20AC", "\u00E9\u00E9\u00E9", "\u4E2D\u6587")) {
            WebClient.Response answered = answer(client, first, "ENTER", Map.of("TRNIDIN", typed));
            assertTrue(answered.status() < 500, "status " + answered.status() + " for a search id of " + typed.length()
                    + " characters");
            WebClient.Response page = followed(client, answered);
            assertEquals("COTRN00C", page.program());
            assertEquals(NOT_NUMERIC, shown(page, "ERRMSG"));
            assertEquals(tenRows(sample(1, 10)), rows(page));
        }
        for (String typed : List.of("\t", "\u0001", "\u20AC", "\u00E9")) {
            WebClient.Response answered = answer(client, first, "ENTER", Map.of("SEL0002", typed));
            assertTrue(answered.status() < 500, "status " + answered.status() + " for a mark");
            WebClient.Response page = followed(client, answered);
            assertEquals("COTRN00C", page.program());
            assertEquals(INVALID_SELECTION, shown(page, "ERRMSG"));
        }
    }

    /**
     * No answer a browser can send to a page of the list gets a server error or an empty page:
     * to the list as it arrives, to the page of a refused search id and to the last page.
     */
    @Test
    void hostileAnswersToAPageOfTheListGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COTRN00C", LIST,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", LIST));
        HostileInput.assertEveryAnswerGetsAPage("COTRN00C", LIST,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", LIST).get()
                        .answer(LIST, "ENTER", Map.of("TRNIDIN", "ABC")));
        HostileInput.assertEveryAnswerGetsAPage("COTRN00C", LIST,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", LIST).get()
                        .answer(LIST, "ENTER", Map.of("TRNIDIN", "0000000957864065")));
    }

    /**
     * A file that cannot be opened is answered with the list page and 'Unable to lookup
     * transaction...', not with an error page; the response numbers the program writes to its
     * log are not on the page. The list as it arrives, a search, F8 and F7 each get that
     * answer.
     */
    @Test
    void aFileThatCannotBeOpenedIsAnsweredWithTheListAndItsMessage() throws Exception {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);
        removeTransactionFile();

        WebClient.Response page = listPage(client, client.get(LIST), "", "", UNABLE_TO_LOOKUP, List.of());
        assertFalse(page.body().contains("RESP"), "a response number is on the page");

        listPage(client, answer(client, second, "ENTER", Map.of("TRNIDIN", "0000000025430891")), "00000002",
                "0000000025430891", UNABLE_TO_LOOKUP, sample(11, 20));
        listPage(client, answer(client, second, "F8", Map.of("TRNIDIN", "ABC")), "00000002", "ABC",
                UNABLE_TO_LOOKUP, sample(11, 20));
        listPage(client, answer(client, second, "F7", Map.of()), "00000002", "", UNABLE_TO_LOOKUP, sample(11, 20));
    }

    /**
     * F7 when the transaction of the first row is gone and later ones exist: the browse starts
     * at the next higher record, and the read backward that follows a start on a key no record
     * has answers "not found", which the program takes as a failure: 'Unable to lookup
     * transaction...' over the rows and the number of the page as it was, the deleted
     * transaction included. Every row keeps its id, date, description and amount, because no
     * row is cleared before a record was read; a search id and marks typed with the key stay
     * as typed. The place in the list is unchanged: F7 again gets the same answer, F8 shows
     * the page behind the twentieth transaction as page '00000003', and Enter lists from the
     * first record. The program only reads: but for the eleventh transaction, which the test
     * deletes, every record of the six files is after each of these answers what it was at the
     * start.
     */
    @Test
    void f7WhenTheTransactionOfTheFirstRowIsGoneCannotLookUp() throws Exception {
        records(data -> Cotrn00cConversation.fileOf(data, 25));
        Map<String, Map<String, String>> seeded = recordsOnFile();
        assertEquals(25, seeded.get("TRANSACT").size(), "transactions on file");
        WebClient client = browser();
        WebClient.Response second = listPage(client, answer(client, arriveOnTheList(client), "F8", Map.of()),
                "00000002", "", "", Cotrn00cConversation.ids(11, 20));
        assertRows(second, numbered(11, 20), "the second page");
        deleteTransactions(List.of(Cotrn00cConversation.id(11)));
        Map<String, Map<String, String>> onFile = withoutTransactions(seeded, List.of("0000000000001100"));
        assertEquals(onFile, recordsOnFile(), "before the F7 only the eleventh transaction is gone");

        WebClient.Response page = listPage(client, answer(client, second, "F7", Map.of()), "00000002", "",
                UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20));
        assertEquals(onFile, recordsOnFile(), "F7 with the first row's transaction gone changed a record");
        assertRows(page, numbered(11, 20), "F7 with the first row's transaction gone");
        assertEquals(new Row("0000000000001100", "11/11/23", "Transaction number 11", "+00000011.11"), row(page, 1),
                "the row of the deleted transaction");
        assertEquals(new Row("0000000000002000", "11/20/23", "Transaction number 20", "-00000020.20"), row(page, 10),
                "the last row");
        assertMarks(page, "          ", "F7 with the first row's transaction gone");

        WebClient.Response typedOver = listPage(client,
                answer(client, second, "F7", Map.of("TRNIDIN", "ABC", "SEL0004", "S", "SEL0010", "x")), "00000002",
                "ABC", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20));
        assertRows(typedOver, numbered(11, 20), "F7 with a search id and marks typed");
        assertMarks(typedOver, "   S     x", "F7 with a search id and marks typed");
        assertEquals(onFile, recordsOnFile(), "F7 with a search id and marks typed changed a record");

        WebClient.Response again = listPage(client, answer(client, page, "F7", Map.of()), "00000002", "",
                UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20));
        assertRows(again, numbered(11, 20), "F7 a second time");
        assertMarks(again, "          ", "F7 a second time");
        assertEquals(onFile, recordsOnFile(), "F7 a second time changed a record");

        WebClient.Response third = listPage(client, answer(client, page, "F8", Map.of()), "00000003", "",
                REACHED_BOTTOM, Cotrn00cConversation.ids(21, 25));
        assertRows(third, numbered(21, 25), "F8 from the page that could not be looked up");
        assertEquals(onFile, recordsOnFile(), "F8 from the page that could not be looked up changed a record");

        List<String> afterward = new ArrayList<>(Cotrn00cConversation.ids(1, 10));
        WebClient.Response first = listPage(client, answer(client, page, "ENTER", Map.of()), "00000001", "", "",
                afterward);
        assertRows(first, numbered(1, 10), "Enter from the page that could not be looked up");
        assertEquals(onFile, recordsOnFile(), "Enter from the page that could not be looked up changed a record");
    }

    /**
     * F7 with a blank first id when no record has an empty id: the browse starts at the
     * beginning of the file, on a key no record has, and the read backward that follows answers
     * "not found": 'Unable to lookup transaction...' over the page as it was. The state is
     * reached as on a terminal: a file of 25 paged to its third page, the first fifteen
     * transactions deleted, F7 and F8, then four transactions, one with a blank id and one with
     * an id below it added, and F7 onto the page whose first row shows the blank id. Every row
     * of that page keeps its id, date, description and amount under the message, and a search
     * id and marks typed with the key stay as typed. The place in the list is unchanged: F7
     * again gets the same answer, and Enter lists from the first record of the file. That
     * record's id is sixteen characters X'01', which the page shows as blanks, as a terminal
     * does; 'S' in its row hands exactly that id to the transaction view, while 'S' in the row
     * of the id of sixteen spaces below it selects nothing. The program only reads: but for the
     * transactions the test deletes and adds, every record of the six files is after each of
     * these answers what it was at the start.
     */
    @Test
    void f7WithABlankFirstIdCannotLookUpWhenNoRecordHasAnEmptyId() throws Exception {
        records(data -> Cotrn00cConversation.fileOf(data, 25));
        Map<String, Map<String, String>> seeded = recordsOnFile();
        assertEquals(25, seeded.get("TRANSACT").size(), "transactions on file");
        WebClient client = browser();
        WebClient.Response page = press(client, press(client, arriveOnTheList(client), "F8"), "F8");
        assertEquals("00000003", shown(page, "PAGENUM"));
        deleteTransactions(Cotrn00cConversation.ids(1, 15));
        Map<String, Map<String, String>> firstFifteenGone = withoutTransactions(seeded, List.of(
                "0000000000000100", "0000000000000200", "0000000000000300", "0000000000000400", "0000000000000500",
                "0000000000000600", "0000000000000700", "0000000000000800", "0000000000000900", "0000000000001000",
                "0000000000001100", "0000000000001200", "0000000000001300", "0000000000001400", "0000000000001500"));
        assertEquals(firstFifteenGone, recordsOnFile(), "only the first fifteen transactions are gone");
        page = press(client, page, "F7");
        assertEquals(REACHED_TOP, shown(page, "ERRMSG"));
        page = listPage(client, answer(client, page, "F8", Map.of()), "00000004", "", REACHED_BOTTOM,
                Cotrn00cConversation.ids(21, 25));
        assertEquals(firstFifteenGone, recordsOnFile(), "paging back and forward changed a record");
        List<byte[]> added = new ArrayList<>();
        for (int k = 12; k <= 15; k++) {
            added.add(Cotrn00cConversation.transaction(k));
        }
        added.add(Cotrn00cConversation.transaction("                ", "Blank id", "5.00",
                "2023-10-02 10:15:30.000000"));
        added.add(Cotrn00cConversation.transaction("\u0001".repeat(16), "Lowest id", "6.00",
                "2023-10-01 10:15:30.000000"));
        for (byte[] record : added) {
            addTransaction(record);
        }
        Map<String, Map<String, String>> onFile = withTransactions(firstFifteenGone, added);
        assertEquals(16, onFile.get("TRANSACT").size(), "transactions on file before the F7");
        assertEquals(onFile, recordsOnFile(), "before the F7 the file holds the six added transactions as well");
        List<String> rows = new ArrayList<>(List.of(""));
        rows.addAll(Cotrn00cConversation.ids(12, 20));
        page = listPage(client, answer(client, page, "F7", Map.of()), "00000003", "", "", rows);
        assertEquals("Blank id", shown(page, "TDESC01"));
        List<Row> whole = new ArrayList<>(List.of(new Row("", "10/02/23", "Blank id", "+00000005.00")));
        whole.addAll(numbered(12, 20));
        assertRows(page, whole, "the page whose first row shows the blank id");
        assertEquals(onFile, recordsOnFile(), "F7 onto the page with the blank id changed a record");
        WebClient.Response blankFirst = page;

        page = listPage(client, answer(client, page, "F7", Map.of()), "00000003", "", UNABLE_TO_LOOKUP, rows);
        assertEquals(onFile, recordsOnFile(), "F7 with a blank first id changed a record");
        assertEquals("Blank id", shown(page, "TDESC01"));
        assertRows(page, whole, "F7 with a blank first id");
        assertEquals(new Row("0000000000001200", "11/12/23", "Transaction number 12", "-00000012.12"), row(page, 2),
                "the second row");
        assertEquals(new Row("0000000000002000", "11/20/23", "Transaction number 20", "-00000020.20"), row(page, 10),
                "the last row");
        assertMarks(page, "          ", "F7 with a blank first id");

        WebClient.Response typedOver = listPage(client,
                answer(client, blankFirst, "F7", Map.of("TRNIDIN", "ABC", "SEL0001", "S", "SEL0007", "x")),
                "00000003", "ABC", UNABLE_TO_LOOKUP, rows);
        assertRows(typedOver, whole, "F7 with a search id and marks typed");
        assertMarks(typedOver, "S     x   ", "F7 with a search id and marks typed");
        assertEquals(onFile, recordsOnFile(), "F7 with a search id and marks typed changed a record");

        WebClient.Response again = listPage(client, answer(client, page, "F7", Map.of()), "00000003", "",
                UNABLE_TO_LOOKUP, rows);
        assertRows(again, whole, "F7 a second time");
        assertMarks(again, "          ", "F7 a second time");
        assertEquals(onFile, recordsOnFile(), "F7 a second time changed a record");

        List<Row> fromTheStart = new ArrayList<>(List.of(new Row("", "10/01/23", "Lowest id", "+00000006.00"),
                new Row("", "10/02/23", "Blank id", "+00000005.00")));
        fromTheStart.addAll(numbered(12, 19));
        List<String> idsFromTheStart = List.of("", "", "0000000000001200", "0000000000001300", "0000000000001400",
                "0000000000001500", "0000000000001600", "0000000000001700", "0000000000001800", "0000000000001900");
        WebClient.Response first = listPage(client, answer(client, page, "ENTER", Map.of()), "00000001", "", "",
                idsFromTheStart);
        assertRows(first, fromTheStart, "Enter from the page that could not be looked up");
        assertMarks(first, "          ", "Enter from the page that could not be looked up");
        assertEquals(onFile, recordsOnFile(), "Enter from the page that could not be looked up changed a record");

        WebClient.Response nothingSelected = listPage(client, answer(client, first, "ENTER", Map.of("SEL0002", "S")),
                "00000001", "", "", idsFromTheStart);
        assertRows(nothingSelected, fromTheStart, "'S' in the row of the id of spaces");
        assertMarks(nothingSelected, " S        ", "'S' in the row of the id of spaces");

        assertOpensTheView(answer(client, first, "ENTER", Map.of("SEL0001", "S")),
                "\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001" + "\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001");
        assertEquals(onFile, recordsOnFile(), "a selection changed a record");
    }

    // ------------------------------------------------------------------ fields emptied in the browser

    /**
     * A field emptied in the browser is a field with nothing in it, whatever the page showed
     * there. After 'Tran ID must be Numeric ...' the refused text emptied and Enter lists from
     * the first record with no message; after 'Invalid selection. Valid value is S' the refused
     * mark emptied and Enter gives the plain list as well.
     */
    @Test
    void aFieldEmptiedAfterARefusalIsReceivedEmpty() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheList(client);

        page = listPage(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC",
                NOT_NUMERIC, sample(1, 10));
        page = listPage(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "")), "00000001", "", "",
                sample(1, 10));

        page = listPage(client, answer(client, page, "ENTER", Map.of("SEL0003", "X")), "00000001", "",
                INVALID_SELECTION, sample(1, 10));
        assertEquals("X", shown(page, "SEL0003"));
        page = listPage(client, answer(client, page, "ENTER", Map.of("SEL0003", "")), "00000001", "", "",
                sample(1, 10));
        assertEquals("", shown(page, "SEL0003"));
    }

    // ------------------------------------------------------------------ messages, cursor, the page itself

    /**
     * Each message of the list is an error by its color, the notices that come with a page
     * read without fault included, the cursor is in the search field on every page, also after a
     * refused selection and on a page with blank rows, and no field is ever marked in error:
     * walked through the nine messages and the pages without one.
     */
    @Test
    void everyMessageIsAnErrorAndTheCursorIsAlwaysInTheSearchField() throws Exception {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        assertPageState(first, "");

        listPage(client, answer(client, first, "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC", NOT_NUMERIC,
                sample(1, 10));
        listPage(client, answer(client, first, "ENTER", Map.of("SEL0004", "X")), "00000001", "", INVALID_SELECTION,
                sample(1, 10));
        listPage(client, answer(client, first, "F5", Map.of()), "00000001", "", INVALID_KEY, sample(1, 10));
        listPage(client, answer(client, first, "F7", Map.of()), "00000001", "", ALREADY_AT_TOP, sample(1, 10));
        WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "", "",
                sample(11, 20));
        listPage(client, answer(client, second, "F7", Map.of()), "00000001", "", REACHED_TOP, sample(1, 10));
        WebClient.Response last = listPage(client,
                answer(client, first, "ENTER", Map.of("TRNIDIN", "0000000974167587")), "00000001", "",
                REACHED_BOTTOM, SAMPLE_LAST_TEN.subList(5, 10));
        listPage(client, answer(client, last, "F8", Map.of()), "00000001", "", ALREADY_AT_BOTTOM,
                SAMPLE_LAST_TEN.subList(5, 10));
        WebClient another = browser();
        listPage(another, answer(another, arriveOnTheList(another), "ENTER", Map.of("TRNIDIN", "9999999999999999")),
                "00000001", "9999999999999999", NOTHING_FOUND, sample(1, 10));
        removeTransactionFile();
        listPage(client, answer(client, first, "F8", Map.of()), "00000001", "", UNABLE_TO_LOOKUP, sample(1, 10));
    }

    /**
     * The page holds what the map holds: each of its 59 fields once, the search field an input
     * of at most sixteen characters and the ten selection fields inputs of one character, each
     * with a label; the map's nineteen literals as text; a button for Enter, F3, F7 and F8 and
     * for no other key.
     *
     * <p>These four are the keys of the map's last line, 'ENTER=Continue  F3=Back  F7=Backward
     * F8=Forward', and the buttons the page offers as its own, in that order. Every other
     * function key is answered by the program too, with 'Invalid key pressed. Please see
     * below...' (MAIN-PARA, WHEN OTHER), and may have a button of its own where the page folds
     * its other keys away, behind the four: F1, F2, F4 to F6 and F9 to F24, none twice. Clear,
     * PA1 and PA2 have no button anywhere on the page.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheList(client);
        MapConformance.assertPage("COTRN00C", page.body());
        assertPageState(page, "");

        assertEquals("16", attribute(tag(page, "TRNIDIN"), "maxlength"), "length of the search field");
        for (String field : INPUT_FIELDS) {
            String input = tag(page, field);
            if (!field.equals("TRNIDIN")) {
                assertEquals("1", attribute(input, "maxlength"), "length of " + field);
            }
            String id = attribute(input, "id");
            assertNotNull(id, field + " has no id for a label");
            assertTrue(Pattern.compile("<label\\b[^>]*\\bfor=\"" + Pattern.quote(id) + "\"").matcher(page.body()).find(),
                    field + " has no label");
        }

        List<String> keys = new ArrayList<>();
        List<String> foldedAway = new ArrayList<>();
        Matcher button = Pattern.compile("<button\\b[^>]*\\bdata-key=\"([^\"]*)\"").matcher(page.body());
        while (button.find()) {
            if (isFoldedAway(page, button.start())) {
                foldedAway.add(button.group(1));
            } else {
                keys.add(button.group(1));
            }
        }
        assertEquals(List.of("ENTER", "F3", "F7", "F8"), keys.stream().sorted().toList(), "the keys with a button");
        assertEquals(List.of("ENTER", "F3", "F7", "F8"), keys, "the page's own buttons, in the order of the map's last line");
        List<String> otherKeys = new ArrayList<>();
        for (int number = 1; number <= 24; number++) {
            if (number != 3 && number != 7 && number != 8) {
                otherKeys.add("F" + number);
            }
        }
        for (String key : foldedAway) {
            assertTrue(otherKeys.contains(key), "a button folded away for " + key + ", which is no other function key");
            assertEquals(1, foldedAway.stream().filter(key::equals).count(), "buttons folded away for " + key);
        }
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*\\b(data-key|value)=\"" + key + "\"", Pattern.CASE_INSENSITIVE)
                    .matcher(page.body()).find(), "the page has a button for " + key);
        }
    }

    /**
     * Whether a position of a page lies inside a details element, which a browser shows folded
     * until it is opened: what is there is on the page and is not among what the page shows as
     * its own.
     */
    private static boolean isFoldedAway(WebClient.Response page, int position) {
        String before = page.body().substring(0, position);
        return before.lastIndexOf("<details") > before.lastIndexOf("</details>");
    }

    // ------------------------------------------------------------------ transfers and side effects

    /**
     * Enter with a valid selection transfers to the transaction view, handing over the id of
     * the marked row and COTRN00C as the calling program; a lower-case 's' does the same. F3
     * transfers to the main menu.
     */
    @Test
    void aSelectionTransfersToTheViewAndF3ToTheMenu() {
        WebClient client = browser();
        WebClient.Response second = secondPage(client);

        assertOpensTheView(answer(client, second, "ENTER", Map.of("SEL0004", "S")), "0000000032979555");
        assertOpensTheView(answer(client, second, "ENTER", Map.of("SEL0010", "s")), "0000000054727064");
        assertOpensTheView(answer(client, second, "ENTER", Map.of("SEL0001", "S", "TRNIDIN", "ABC")),
                "0000000025430891");

        WebClient.Response left = answer(client, second, "F3", Map.of("TRNIDIN", "ABC", "SEL0002", "S"));
        assertTrue(left.isRedirect() && MENU.equals(path(left.location())),
                "F3 does not transfer to the main menu (status " + left.status() + ", to " + left.location() + ")");
        WebClient.Response menu = followed(client, left);
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        assertEquals("", shown(menu, "ERRMSG"), "the main menu has no message");
        assertEquals("", shown(menu, "OPTION"));
    }

    /**
     * The list writes nothing and neither starts nor ends a session: after paging, searches,
     * refusals, an invalid key, Clear and a selection every record of every data file is what it
     * was, and the session still opens the list and the menu.
     */
    @Test
    void theListChangesNoRecordAndNoSession() {
        Map<String, Map<String, String>> before = DataDump.of(dir);
        WebClient client = browser();
        WebClient.Response page = arriveOnTheList(client);
        Map<String, String> cookies = new LinkedHashMap<>(client.cookies());

        page = press(client, page, "F8");
        page = press(client, page, "F8");
        page = press(client, page, "F7");
        page = followed(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "0000000957864065")));
        page = press(client, page, "F8");
        page = followed(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "ABC")));
        page = followed(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "", "SEL0002", "X")));
        page = press(client, page, "F5");
        WebClient.Response cleared = followed(client, client.send("POST", LIST,
                WebClient.encode(Map.of("state", inputs(page).get("state"), "key", "CLEAR"))));
        listPage(client, cleared, "", "", INVALID_KEY, List.of());
        assertOpensTheView(answer(client, page, "ENTER", Map.of("SEL0002", "S")), "0000000001774260");

        assertEquals(before, DataDump.of(dir), "a data file changed");
        assertEquals(cookies, client.cookies(), "the session changed");
        assertEquals("COTRN00C", client.get(LIST).program(), "the session still opens the list");
        assertEquals("COMEN01C", client.get(MENU).program(), "the session still opens the menu");
    }

    // ------------------------------------------------------------------ the task that ends where a browse finds no record

    /**
     * Asserts that a browser is signed on nowhere any more: the list and the main menu send it
     * to the sign-on screen, and so does every key sent from a list page it kept, with or
     * without a search id and a mark; no page is turned, nothing is searched and no transaction
     * is opened.
     */
    private static void assertSessionEnded(WebClient client, WebClient.Response kept, String when) {
        assertSentToSignOn(client.get(LIST), when + ": the list");
        assertSentToSignOn(client.get(MENU), when + ": the main menu");
        for (String key : List.of("ENTER", "F7", "F8", "F3", "F5")) {
            assertSentToSignOn(sentBack(client, kept, key, Map.of()), when + ": " + key + " from the kept page");
        }
        assertSentToSignOn(sentBack(client, kept, "ENTER", Map.of("SEL0001", "S", "TRNIDIN", "0000000025430891")),
                when + ": a selection from the kept page");
    }

    /** Sends a page back with a key and what was typed over it, whatever the page carries besides its fields. */
    private static WebClient.Response sentBack(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        form.putAll(typed);
        form.put("key", key);
        return client.send("POST", LIST, WebClient.encode(form));
    }

    /** Asserts that an answer is the page itself, with no transfer in between. */
    private static void assertAnsweredWithAPage(WebClient.Response answer, String when) {
        assertEquals(200, answer.status(), when + ": answered with the page itself");
    }

    /**
     * The request whose browse finds no record at its start is answered with the page the
     * original leaves, and with that answer the session is over, as the original's task ends
     * without handing anything on. A search id above the highest id on file, sent from the
     * first page: status 200, 'You are at the top of the page...' over the first ten
     * transactions, page '00000001' and the sixteen nines. After it every key from that page,
     * the list and the main menu lead to the sign-on screen; none of the list's own answers is
     * given. No record has changed, and signing on again and option 6 show the first page.
     */
    @Test
    void aSearchThatFindsNothingIsAnsweredWithItsPageAndEndsTheSession() {
        Map<String, Map<String, String>> before = DataDump.of(dir);
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = press(client, first, "F8");

        WebClient.Response answered = answer(client, first, "ENTER", Map.of("TRNIDIN", "9999999999999999"));
        assertAnsweredWithAPage(answered, "a search above the highest id");
        WebClient.Response last = listPage(client, answered, "00000001", "9999999999999999", NOTHING_FOUND,
                sample(1, 10));

        assertSessionEnded(client, last, "after nothing was found");
        assertSentToSignOn(answer(client, second, "F8", Map.of()), "F8 from a page kept in another tab");
        assertEquals(before, DataDump.of(dir), "a data file changed");

        listPage(client, arriveOnTheList(client), "00000001", "", "", sample(1, 10));
    }

    /**
     * An arrival on a transaction file with no record: status 200 and the list page with 'You
     * are at the top of the page...', ten blank rows, an empty search field and no page number;
     * the session is over with that answer.
     */
    @Test
    void anArrivalOnAFileWithNoRecordIsAnsweredWithItsPageAndEndsTheSession() {
        records(data -> Cotrn00cConversation.fileOf(data, 0));
        WebClient client = browser();

        WebClient.Response page = listPage(client, arriveOnTheList(client), "", "", NOTHING_FOUND, List.of());

        assertSessionEnded(client, page, "after an arrival on a file with no record");
    }

    /**
     * F8 and F7 whose browse finds no record are answered with the page as it was sent and
     * 'Unable to lookup transaction...', a typed search id kept, and end the session. F8 on the
     * second page of a file of 25 after the twentieth and all later transactions were deleted;
     * F7 on the third page after its five transactions were deleted.
     */
    @Test
    void f8AndF7WhoseBrowseFindsNoRecordAreAnsweredWithTheirPageAndEndTheSession() throws Exception {
        records(data -> Cotrn00cConversation.fileOf(data, 25));
        WebClient forward = browser();
        WebClient.Response second = listPage(forward, answer(forward, arriveOnTheList(forward), "F8", Map.of()),
                "00000002", "", "", Cotrn00cConversation.ids(11, 20));
        deleteTransactions(Cotrn00cConversation.ids(20, 25));
        WebClient.Response answered = answer(forward, second, "F8", Map.of("TRNIDIN", "ABC", "SEL0004", "S"));
        assertAnsweredWithAPage(answered, "F8 with nothing at or after the last row");
        WebClient.Response last = listPage(forward, answered, "00000002", "ABC", UNABLE_TO_LOOKUP,
                Cotrn00cConversation.ids(11, 20));
        assertEquals("S", shown(last, "SEL0004"));
        assertSessionEnded(forward, last, "after F8 found no record to start from");

        records(data -> Cotrn00cConversation.fileOf(data, 25));
        WebClient backward = browser();
        WebClient.Response third = press(backward, press(backward, arriveOnTheList(backward), "F8"), "F8");
        assertEquals("00000003", shown(third, "PAGENUM"));
        deleteTransactions(Cotrn00cConversation.ids(21, 25));
        answered = answer(backward, third, "F7", Map.of("TRNIDIN", "ABC"));
        assertAnsweredWithAPage(answered, "F7 with nothing at or after the first row");
        last = listPage(backward, answered, "00000003", "ABC", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(21, 25));
        assertSessionEnded(backward, last, "after F7 found no record to start from");
    }

    /**
     * An answer after which the original's task returns does not end the session. On a file
     * that lost every record a refused search id gets 'You are at the top of the page...' over
     * the page as it was, with the refused text kept, and the user is still signed on. Enter
     * with the field emptied then finds no record to start from: the same message over the
     * same rows, and that answer ends the session.
     */
    @Test
    void aRefusedSearchOnAnEmptiedFileKeepsTheSessionAndThePlainEnterAfterItEndsIt() throws Exception {
        records(data -> Cotrn00cConversation.fileOf(data, 3));
        WebClient client = browser();
        WebClient.Response page = listPage(client, arriveOnTheList(client), "00000001", "", REACHED_BOTTOM,
                Cotrn00cConversation.ids(1, 3));
        deleteTransactions(Cotrn00cConversation.ids(1, 3));

        page = listPage(client, answer(client, page, "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC",
                NOTHING_FOUND, Cotrn00cConversation.ids(1, 3));
        assertEquals("COMEN01C", client.get(MENU).program(), "the user is still signed on");

        WebClient.Response answered = answer(client, page, "ENTER", Map.of("TRNIDIN", ""));
        assertAnsweredWithAPage(answered, "Enter on a file with no record");
        WebClient.Response last = listPage(client, answered, "00000001", "", NOTHING_FOUND,
                Cotrn00cConversation.ids(1, 3));
        assertSessionEnded(client, last, "after Enter found no record");
    }

    /**
     * Sends a kept page back with a key that carries no field of the map, as a terminal sends
     * Clear, PA1 and PA2: the key and what the page carries besides its eleven input fields.
     */
    private static WebClient.Response sentBackWithoutFields(WebClient client, WebClient.Response page, String key) {
        Map<String, String> form = inputs(page);
        form.keySet().removeAll(INPUT_FIELDS);
        form.put("key", key);
        return client.send("POST", LIST, WebClient.encode(form));
    }

    /**
     * Asserts that nothing of the list follows a page whose browse found no record at its
     * start: nobody is signed on at the browser any more; Clear, PA1 and PA2 pressed on the
     * page, and keys the list does not use, lead to the sign-on screen like its own keys, and
     * the page they lead to is the sign-on screen, not a list with 'Invalid key pressed. Please
     * see below...'; and every record of the six files is what it was.
     */
    private static void assertNothingFollows(WebClient client, WebClient.Response last,
            Map<String, Map<String, String>> onFile, String when) {
        assertSessionEnded(client, last, when);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient.Response sent = sentBackWithoutFields(client, last, key);
            assertSentToSignOn(sent, when + ": " + key + " from the kept page");
            assertEquals("COSGN00C", followed(client, sent).program(), when + ": the screen " + key + " leads to");
        }
        for (String key : List.of("F1", "F12", "F24")) {
            WebClient.Response sent = sentBack(client, last, key, Map.of());
            assertSentToSignOn(sent, when + ": " + key + " from the kept page");
            assertEquals("COSGN00C", followed(client, sent).program(), when + ": the screen " + key + " leads to");
        }
        assertEquals(onFile, recordsOnFile(), when + ": a data file changed");
    }

    /**
     * No key is answered by the list after the page of a browse that found no record at its
     * start, on each of the four ways to such a page: a search id above the highest id sent
     * from the second page ('You are at the top of the page...' over the second page, the
     * sixteen nines kept); an arrival on a file with no record (the same message, ten blank
     * rows, no page number); F8 on the second page of a file of 25 after the twentieth and all
     * later transactions were deleted, and F7 on the third page after its five transactions
     * were deleted ('Unable to lookup transaction...' over the page as it was). On each of
     * these pages Enter, F3, F7, F8, a selection, keys the list does not use, Clear, PA1 and
     * PA2 lead to the sign-on screen; no page is turned, no transaction is opened, the main
     * menu is not shown and no record has changed. The list is reached again by signing on
     * again, and shows what the file holds then.
     */
    @Test
    void noKeyIsAnsweredByTheListAfterThePageOfABrowseThatFoundNoRecord() throws Exception {
        Map<String, Map<String, String>> onFile = recordsOnFile();
        WebClient client = browser();
        WebClient.Response answered =
                answer(client, secondPage(client), "ENTER", Map.of("TRNIDIN", "9999999999999999"));
        assertAnsweredWithAPage(answered, "a search above the highest id from the second page");
        WebClient.Response last = listPage(client, answered, "00000002", "9999999999999999", NOTHING_FOUND,
                sample(11, 20));
        assertNothingFollows(client, last, onFile, "after a search from the second page found nothing");
        listPage(client, arriveOnTheList(client), "00000001", "", "", sample(1, 10));

        records(data -> Cotrn00cConversation.fileOf(data, 0));
        onFile = recordsOnFile();
        client = browser();
        last = listPage(client, arriveOnTheList(client), "", "", NOTHING_FOUND, List.of());
        assertNothingFollows(client, last, onFile, "after an arrival on a file with no record");
        addTransaction(Cotrn00cConversation.transaction(1));
        WebClient.Response again = listPage(client, arriveOnTheList(client), "00000001", "", REACHED_BOTTOM,
                Cotrn00cConversation.ids(1, 1));
        assertRows(again, numbered(1, 1), "signed on again with one transaction on file");

        records(data -> Cotrn00cConversation.fileOf(data, 25));
        onFile = recordsOnFile();
        client = browser();
        WebClient.Response second = listPage(client, answer(client, arriveOnTheList(client), "F8", Map.of()),
                "00000002", "", "", Cotrn00cConversation.ids(11, 20));
        deleteTransactions(Cotrn00cConversation.ids(20, 25));
        onFile = withoutTransactions(onFile, Cotrn00cConversation.ids(20, 25));
        answered = answer(client, second, "F8", Map.of());
        assertAnsweredWithAPage(answered, "F8 with nothing at or after the last row");
        last = listPage(client, answered, "00000002", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20));
        assertNothingFollows(client, last, onFile, "after F8 found no record to start from");
        listPage(client, arriveOnTheList(client), "00000001", "", "", Cotrn00cConversation.ids(1, 10));

        records(data -> Cotrn00cConversation.fileOf(data, 25));
        onFile = recordsOnFile();
        client = browser();
        WebClient.Response third = press(client, press(client, arriveOnTheList(client), "F8"), "F8");
        assertEquals("00000003", shown(third, "PAGENUM"));
        deleteTransactions(Cotrn00cConversation.ids(21, 25));
        onFile = withoutTransactions(onFile, Cotrn00cConversation.ids(21, 25));
        answered = answer(client, third, "F7", Map.of());
        assertAnsweredWithAPage(answered, "F7 with nothing at or after the first row");
        last = listPage(client, answered, "00000003", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(21, 25));
        assertNothingFollows(client, last, onFile, "after F7 found no record to start from");
        listPage(client, arriveOnTheList(client), "00000001", "", "", Cotrn00cConversation.ids(1, 10));
    }

    // ------------------------------------------------------------------ the first request after such a page

    /**
     * A browser whose last answer was the page of a browse that found no record at its start,
     * with nothing requested since: that page, a list page the browser got earlier and kept in
     * another tab, and the records the files hold.
     */
    private record AfterTheLastPage(WebClient client, WebClient.Response last, WebClient.Response otherTab,
            Map<String, Map<String, String>> onFile) {}

    /** One way to such a page, walked anew with a new browser for every request that is to be the first after it. */
    @FunctionalInterface
    private interface WayToTheLastPage {
        AfterTheLastPage walk() throws Exception;
    }

    /** What the browser sends first after the last page. */
    @FunctionalInterface
    private interface FirstRequest {
        WebClient.Response send(AfterTheLastPage state);
    }

    /**
     * The requests each tried as the first one after the last page: the list's own keys, a key
     * it does not use, a selection, the three keys that carry no field, and a key and a
     * selection from the page kept in another tab.
     */
    private static Map<String, FirstRequest> firstRequests() {
        Map<String, FirstRequest> requests = new LinkedHashMap<>();
        for (String key : List.of("ENTER", "F3", "F7", "F8", "F5")) {
            requests.put(key + " from the last page", state -> sentBack(state.client(), state.last(), key, Map.of()));
        }
        requests.put("'S' in the first row of the last page with a search id and Enter", state -> sentBack(state.client(),
                state.last(), "ENTER", Map.of("SEL0001", "S", "TRNIDIN", "0000000025430891")));
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            requests.put(key + " from the last page", state -> sentBackWithoutFields(state.client(), state.last(), key));
        }
        requests.put("F8 from the page kept in another tab",
                state -> sentBack(state.client(), state.otherTab(), "F8", Map.of()));
        requests.put("'S' in the first row of the page kept in another tab and Enter",
                state -> sentBack(state.client(), state.otherTab(), "ENTER", Map.of("SEL0001", "S")));
        return requests;
    }

    /**
     * Walks to the last page once for each request of {@link #firstRequests} and sends that
     * request as the very first thing after the page, before the list, the menu or any other
     * address was asked for. Each must be sent to the sign-on screen and lead to it: it is not
     * the list, the main menu or the transaction view that answers, and nothing is paged,
     * searched or opened from the place the kept pages carry. Afterward nobody is signed on,
     * every record of the six files is what it was, and the list is reached by signing on again.
     *
     * <p>What a request leads to is the answer of sign-on to its key, because the request is
     * the transaction started with nothing carried over, which hands over to sign-on before it
     * looks at the key (COTRN00C MAIN-PARA 107-109). For F3 from the last page that answer is
     * not the sign-on screen: sign-on answers F3 with 'Thank you for using CardDemo
     * application...' as plain text, no screen, and ends (COSGN00C MAIN-PARA, WHEN DFHPF3;
     * SEND-PLAIN-TEXT). Every other request leads to the sign-on screen with no user id.
     *
     * @param signedOnAgain asserts the list a new sign-on and option 6 show
     */
    private static void assertTheFirstRequestIsNotAnsweredByTheList(String way, WayToTheLastPage wayToTheLastPage,
            Consumer<AfterTheLastPage> signedOnAgain) throws Exception {
        for (Map.Entry<String, FirstRequest> request : firstRequests().entrySet()) {
            String when = way + ", then first " + request.getKey();
            AfterTheLastPage state = wayToTheLastPage.walk();

            WebClient.Response sent = request.getValue().send(state);

            assertSentToSignOn(sent, when);
            WebClient.Response page = followed(state.client(), sent);
            assertEquals(200, page.status(), when + ": status of the page it leads to");
            if (request.getKey().equals("F3 from the last page")) {
                assertEquals("Thank you for using CardDemo application...", plainText(page, when),
                        when + ": the sign-off text");
                assertNull(page.program(), when + ": no screen is shown");
                assertFalse(page.body().contains("data-field="), when + ": the page carries a field of a map");
            } else {
                assertEquals("COSGN00C", page.program(), when + ": the screen it leads to");
                assertEquals("", shown(page, "USERID"), when + ": the user id on the sign-on screen");
            }
            assertSentToSignOn(sentBack(state.client(), state.last(), "F8", Map.of()),
                    when + ": F8 from the last page next");
            assertSentToSignOn(state.client().get(MENU), when + ": the main menu afterward");
            assertSentToSignOn(state.client().get(LIST), when + ": the list afterward");
            assertEquals(state.onFile(), recordsOnFile(), when + ": a record changed");
            signedOnAgain.accept(state);
        }
    }

    /**
     * The first request after a search that found nothing is not answered by the list. Sample
     * file, the list from the menu kept in another tab, F8, sixteen nines and Enter: 'You are
     * at the top of the page...' over the second page. Then, each as the very first request of
     * a browser that walked there, Enter, F3, F7, F8, F5, a selection, Clear, PA1 and PA2 from
     * that page and F8 and a selection from the other tab are sent to the sign-on screen: no
     * list from the first record, no next or previous page, no main menu, no transaction
     * opened, no 'Invalid key pressed. Please see below...'. No record changes, and signing on
     * again and option 6 show the first page.
     */
    @Test
    void theFirstRequestAfterASearchThatFoundNothingIsNotAnsweredByTheList() throws Exception {
        assertTheFirstRequestIsNotAnsweredByTheList("a search from the second page found nothing", () -> {
            Map<String, Map<String, String>> onFile = recordsOnFile();
            assertEquals(300, onFile.get("TRANSACT").size(), "transactions on file");
            WebClient client = browser();
            WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "", sample(1, 10));
            WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "", "",
                    sample(11, 20));
            WebClient.Response answered = answer(client, second, "ENTER", Map.of("TRNIDIN", "9999999999999999"));
            assertAnsweredWithAPage(answered, "a search above the highest id from the second page");
            WebClient.Response last = listPage(client, answered, "00000002", "9999999999999999", NOTHING_FOUND,
                    sample(11, 20));
            return new AfterTheLastPage(client, last, first, onFile);
        }, state -> listPage(state.client(), arriveOnTheList(state.client()), "00000001", "", "", sample(1, 10)));
    }

    /**
     * The first request after an arrival on a file with no record is not answered by the list.
     * A file of three, the list from the menu kept in another tab, the three transactions
     * deleted, the main menu and option 6 again: 'You are at the top of the page...' over ten
     * blank rows with no page number. Then, each as the very first request of a browser that
     * walked there, Enter, F3, F7, F8, F5, a selection, Clear, PA1 and PA2 from that page and
     * F8 and a selection from the other tab, whose first row still shows a transaction, are
     * sent to the sign-on screen. No record changes; signing on again with one transaction on
     * file shows that transaction with 'You have reached the bottom of the page...'.
     */
    @Test
    void theFirstRequestAfterAnArrivalOnAFileWithNoRecordIsNotAnsweredByTheList() throws Exception {
        assertTheFirstRequestIsNotAnsweredByTheList("an arrival on a file with no record", () -> {
            records(data -> Cotrn00cConversation.fileOf(data, 3));
            Map<String, Map<String, String>> onFile = withoutTransactions(recordsOnFile(),
                    List.of("0000000000000100", "0000000000000200", "0000000000000300"));
            WebClient client = browser();
            WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", REACHED_BOTTOM,
                    Cotrn00cConversation.ids(1, 3));
            deleteTransactions(Cotrn00cConversation.ids(1, 3));
            assertEquals(onFile, recordsOnFile(), "only the three transactions are gone");
            WebClient.Response menu = client.get(MENU);
            assertEquals("COMEN01C", menu.program(), "the main menu by its address");
            Map<String, String> form = inputs(menu);
            form.putAll(Map.of("OPTION", "06", "key", "ENTER"));
            WebClient.Response taken = client.send("POST", MENU, WebClient.encode(form));
            assertTrue(taken.isRedirect() && LIST.equals(path(taken.location())), "option 6 transfers to the list");
            WebClient.Response last = listPage(client, taken, "", "", NOTHING_FOUND, List.of());
            return new AfterTheLastPage(client, last, first, onFile);
        }, state -> {
            try {
                addTransaction(Cotrn00cConversation.transaction(1));
            } catch (Exception e) {
                throw new IllegalStateException("could not add a transaction", e);
            }
            WebClient.Response again = listPage(state.client(), arriveOnTheList(state.client()), "00000001", "",
                    REACHED_BOTTOM, List.of("0000000000000100"));
            assertRows(again, numbered(1, 1), "signed on again with one transaction on file");
        });
    }

    /**
     * The first request after an F8 that found no record to start from is not answered by the
     * list. A file of 25, the list from the menu kept in another tab, F8, the twentieth and all
     * later transactions deleted, F8: 'Unable to lookup transaction...' over the second page.
     * Then, each as the very first request of a browser that walked there, Enter, F3, F7, F8,
     * F5, a selection, Clear, PA1 and PA2 from that page and F8 and a selection from the other
     * tab are sent to the sign-on screen: F7 shows no first page, F8 gets no 'You are already
     * at the bottom of the page...'. No record changes, and signing on again and option 6 show
     * the first ten transactions.
     */
    @Test
    void theFirstRequestAfterAnF8ThatFoundNoRecordToStartFromIsNotAnsweredByTheList() throws Exception {
        assertTheFirstRequestIsNotAnsweredByTheList("F8 found no record to start from", () -> {
            records(data -> Cotrn00cConversation.fileOf(data, 25));
            Map<String, Map<String, String>> onFile = withoutTransactions(recordsOnFile(), List.of("0000000000002000",
                    "0000000000002100", "0000000000002200", "0000000000002300", "0000000000002400", "0000000000002500"));
            WebClient client = browser();
            WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "",
                    Cotrn00cConversation.ids(1, 10));
            WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "", "",
                    Cotrn00cConversation.ids(11, 20));
            deleteTransactions(Cotrn00cConversation.ids(20, 25));
            assertEquals(onFile, recordsOnFile(), "only the last six transactions are gone");
            WebClient.Response answered = answer(client, second, "F8", Map.of());
            assertAnsweredWithAPage(answered, "F8 with nothing at or after the last row");
            WebClient.Response last = listPage(client, answered, "00000002", "", UNABLE_TO_LOOKUP,
                    Cotrn00cConversation.ids(11, 20));
            return new AfterTheLastPage(client, last, first, onFile);
        }, state -> assertRows(listPage(state.client(), arriveOnTheList(state.client()), "00000001", "", "",
                Cotrn00cConversation.ids(1, 10)), numbered(1, 10), "signed on again"));
    }

    /**
     * The first request after an F7 that found no record to start from is not answered by the
     * list. A file of 25, the list from the menu kept in another tab, F8 twice, the five
     * transactions of the third page deleted, F7: 'Unable to lookup transaction...' over the
     * third page. Then, each as the very first request of a browser that walked there, Enter,
     * F3, F7, F8, F5, a selection, Clear, PA1 and PA2 from that page and F8 and a selection
     * from the other tab are sent to the sign-on screen: F7 shows no second page, F8 no page
     * behind the third. No record changes, and signing on again and option 6 show the first ten
     * transactions.
     */
    @Test
    void theFirstRequestAfterAnF7ThatFoundNoRecordToStartFromIsNotAnsweredByTheList() throws Exception {
        assertTheFirstRequestIsNotAnsweredByTheList("F7 found no record to start from", () -> {
            records(data -> Cotrn00cConversation.fileOf(data, 25));
            Map<String, Map<String, String>> onFile = withoutTransactions(recordsOnFile(), List.of("0000000000002100",
                    "0000000000002200", "0000000000002300", "0000000000002400", "0000000000002500"));
            WebClient client = browser();
            WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "",
                    Cotrn00cConversation.ids(1, 10));
            WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "", "",
                    Cotrn00cConversation.ids(11, 20));
            WebClient.Response third = listPage(client, answer(client, second, "F8", Map.of()), "00000003", "",
                    REACHED_BOTTOM, Cotrn00cConversation.ids(21, 25));
            deleteTransactions(Cotrn00cConversation.ids(21, 25));
            assertEquals(onFile, recordsOnFile(), "only the last five transactions are gone");
            WebClient.Response answered = answer(client, third, "F7", Map.of());
            assertAnsweredWithAPage(answered, "F7 with nothing at or after the first row");
            WebClient.Response last = listPage(client, answered, "00000003", "", UNABLE_TO_LOOKUP,
                    Cotrn00cConversation.ids(21, 25));
            return new AfterTheLastPage(client, last, first, onFile);
        }, state -> assertRows(listPage(state.client(), arriveOnTheList(state.client()), "00000001", "", "",
                Cotrn00cConversation.ids(1, 10)), numbered(1, 10), "signed on again"));
    }

    // ------------------------------------------------------------------ a read behind the last record

    /**
     * F8 with paging forward on and no last id kept starts its browse behind the last record,
     * and the read forward that directly follows such a start answers "not found", which the
     * program takes as a failure: 'Unable to lookup transaction...' over the rows as they were,
     * the page number unchanged and the search field emptied. On a list of three: F7 is
     * refused and turns paging forward on, F8 then gets that answer and turns it off again, so
     * the next F8 is refused. The three rows keep their id, date, description and amount and
     * the seven below them stay blank through each of these answers, and marks typed with the
     * F8 stay in their fields. The task returns: the user stays signed on. The program only
     * reads: every record of the six files is after each of these answers what it was at the
     * start.
     */
    @Test
    void f8BehindTheLastRecordOfAShortListCannotLookUp() {
        records(data -> Cotrn00cConversation.fileOf(data, 3));
        Map<String, Map<String, String>> onFile = recordsOnFile();
        assertEquals(3, onFile.get("TRANSACT").size(), "transactions on file");
        assertEquals(5, onFile.get("USRSEC").size(), "users on file");
        WebClient client = browser();
        WebClient.Response page = listPage(client, arriveOnTheList(client), "00000001", "", REACHED_BOTTOM,
                Cotrn00cConversation.ids(1, 3));
        assertRows(page, numbered(1, 3), "the list of three");
        page = listPage(client, answer(client, page, "F7", Map.of()), "00000001", "", ALREADY_AT_TOP,
                Cotrn00cConversation.ids(1, 3));
        assertRows(page, numbered(1, 3), "F7 on the first page");
        WebClient.Response top = page;

        assertEquals(onFile, recordsOnFile(), "the arrival or the refused F7 changed a record");

        page = listPage(client, answer(client, page, "F8", Map.of("TRNIDIN", "ABC")), "00000001", "",
                UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(1, 3));
        assertEquals(onFile, recordsOnFile(), "F8 behind the last record changed a record");
        assertRows(page, numbered(1, 3), "F8 behind the last record");
        assertEquals(new Row("0000000000000100", "11/01/23", "Transaction number 1", "+00000001.01"), row(page, 1),
                "the first row");
        assertEquals(new Row("0000000000000200", "11/02/23", "Transaction number 2", "-00000002.02"), row(page, 2),
                "the second row");
        assertEquals(new Row("0000000000000300", "11/03/23", "Transaction number 3", "+00000003.03"), row(page, 3),
                "the third row");
        assertMarks(page, "          ", "F8 behind the last record");

        WebClient.Response marked = listPage(client,
                answer(client, top, "F8", Map.of("TRNIDIN", "0000000000000200", "SEL0002", "S", "SEL0006", "x")),
                "00000001", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(1, 3));
        assertRows(marked, numbered(1, 3), "F8 behind the last record with marks typed");
        assertMarks(marked, " S   x    ", "F8 behind the last record with marks typed");
        assertEquals(onFile, recordsOnFile(), "F8 behind the last record with marks typed changed a record");

        WebClient.Response refused = listPage(client, answer(client, page, "F8", Map.of()), "00000001", "",
                ALREADY_AT_BOTTOM, Cotrn00cConversation.ids(1, 3));
        assertRows(refused, numbered(1, 3), "F8 once paging forward is off");
        assertMarks(refused, "          ", "F8 once paging forward is off");
        assertEquals("COMEN01C", client.get(MENU).program(), "the user is still signed on");
        assertEquals(onFile, recordsOnFile(), "F8 once paging forward is off changed a record");
    }

    // ------------------------------------------------------------------ the response numbers in the log

    /** The lines the application logged while something ran that carry the two response numbers of a file error. */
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
     * Asserts the one line a file error leaves in the log, as the program's DISPLAY 'RESP:'
     * WS-RESP-CD 'REAS:' WS-REAS-CD writes it: the two captions, each followed by its number.
     *
     * @param reason the second number, or null where it is not asserted
     */
    private static void assertOneResponseLine(List<String> lines, int response, Integer reason, String when) {
        assertEquals(1, lines.size(), when + ": lines with the response numbers in the log: " + lines);
        String numbers = "RESP:[ +]*0*" + response + "(?!\\d).*REAS:[ +]*0*" + (reason == null ? "\\d" : reason + "(?!\\d)");
        assertTrue(Pattern.compile(numbers).matcher(lines.get(0)).find(),
                when + ": the log line does not carry RESP " + response + (reason == null ? "" : " and REAS " + reason)
                        + ": " + lines.get(0));
    }

    /**
     * On a file response the program does not name, it writes 'RESP:' and 'REAS:' with the two
     * response numbers to the job log and shows 'Unable to lookup transaction...' without them.
     * The application logs that line once for each such answer: 19 and 60 when the transaction
     * file is not there, for an arrival, Enter, F8 and F7 alike; 13 and 80 for the read backward
     * that directly follows a start on a key no record has, and for the read forward that
     * follows a start behind the last record; 16 for a read with no browse started. A listing
     * that ends normally, at the end of the file, at its beginning, with a refusal or with a
     * start that finds no record logs no such line. The answers given while the file is there
     * change no record of the six files.
     */
    @Test
    void aFileErrorIsWrittenToTheLogWithItsResponseNumbers() throws Exception {
        records(data -> Cotrn00cConversation.fileOf(data, 25));
        Map<String, Map<String, String>> seeded = recordsOnFile();
        assertEquals(25, seeded.get("TRANSACT").size(), "transactions on file");
        WebClient client = browser();
        WebClient.Response[] pages = new WebClient.Response[2];
        List<String> none = responseLinesLoggedBy(() -> {
            pages[0] = arriveOnTheList(client);
            pages[1] = listPage(client, answer(client, pages[0], "F8", Map.of()), "00000002", "", "",
                    Cotrn00cConversation.ids(11, 20));
            listPage(client, answer(client, pages[1], "F8", Map.of()), "00000003", "", REACHED_BOTTOM,
                    Cotrn00cConversation.ids(21, 25));
            listPage(client, answer(client, pages[1], "F7", Map.of()), "00000001", "", REACHED_TOP,
                    Cotrn00cConversation.ids(1, 10));
            listPage(client, answer(client, pages[0], "F5", Map.of()), "00000001", "", INVALID_KEY,
                    Cotrn00cConversation.ids(1, 10));
            listPage(client, answer(client, pages[0], "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC",
                    NOT_NUMERIC, Cotrn00cConversation.ids(1, 10));
            listPage(client, answer(client, pages[0], "ENTER", Map.of("SEL0002", "X")), "00000001", "",
                    INVALID_SELECTION, Cotrn00cConversation.ids(1, 10));
        });
        assertEquals(List.of(), none, "a listing with no file error logged response numbers");
        assertEquals(seeded, recordsOnFile(), "a listing with no file error changed a record");
        WebClient.Response second = pages[1];

        deleteTransactions(List.of(Cotrn00cConversation.id(11)));
        Map<String, Map<String, String>> eleventhGone = withoutTransactions(seeded, List.of("0000000000001100"));
        assertEquals(eleventhGone, recordsOnFile(), "before the F7 only the eleventh transaction is gone");
        assertOneResponseLine(responseLinesLoggedBy(() -> assertRows(listPage(client,
                answer(client, second, "F7", Map.of()), "00000002", "", UNABLE_TO_LOOKUP,
                Cotrn00cConversation.ids(11, 20)), numbered(11, 20), "F7 when the transaction of the first row is gone")),
                13, 80, "F7 when the transaction of the first row is gone");
        assertEquals(eleventhGone, recordsOnFile(), "F7 when the transaction of the first row is gone changed a record");

        removeTransactionFile();
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, client.get(LIST), "", "",
                UNABLE_TO_LOOKUP, List.of())), 19, 60, "arrival with no transaction file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, answer(client, second, "ENTER", Map.of()),
                "00000002", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20))), 19, 60,
                "Enter with no transaction file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, answer(client, second, "F8", Map.of()),
                "00000002", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20))), 19, 60,
                "F8 with no transaction file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, answer(client, second, "F7", Map.of()),
                "00000002", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20))), 19, 60,
                "F7 with no transaction file");

        records(data -> Cotrn00cConversation.fileOf(data, 25));
        Map<String, Map<String, String>> seededAgain = recordsOnFile();
        WebClient forward = browser();
        WebClient.Response ownSecond = press(forward, arriveOnTheList(forward), "F8");
        WebClient searching = browser();
        WebClient.Response ownFirst = arriveOnTheList(searching);
        deleteTransactions(Cotrn00cConversation.ids(20, 25));
        Map<String, Map<String, String>> lastSixGone = withoutTransactions(seededAgain, List.of("0000000000002000",
                "0000000000002100", "0000000000002200", "0000000000002300", "0000000000002400", "0000000000002500"));
        assertEquals(lastSixGone, recordsOnFile(), "only the last six transactions are gone");
        assertEquals(List.of(), responseLinesLoggedBy(() -> listPage(searching,
                answer(searching, ownFirst, "ENTER", Map.of("TRNIDIN", "9999999999999999")), "00000001",
                "9999999999999999", NOTHING_FOUND, Cotrn00cConversation.ids(1, 10))),
                "a start that finds no record logged response numbers");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(forward, answer(forward, ownSecond, "F8", Map.of()),
                "00000002", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20))), 16, null,
                "F8 with no browse started");
        assertEquals(lastSixGone, recordsOnFile(), "a search or an F8 that found no record to start from changed a record");

        records(data -> Cotrn00cConversation.fileOf(data, 25));
        Map<String, Map<String, String>> seededOnceMore = recordsOnFile();
        WebClient backward = browser();
        WebClient.Response ownThird = press(backward, press(backward, arriveOnTheList(backward), "F8"), "F8");
        deleteTransactions(Cotrn00cConversation.ids(21, 25));
        Map<String, Map<String, String>> lastFiveGone = withoutTransactions(seededOnceMore, List.of(
                "0000000000002100", "0000000000002200", "0000000000002300", "0000000000002400", "0000000000002500"));
        assertEquals(lastFiveGone, recordsOnFile(), "only the last five transactions are gone");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(backward, answer(backward, ownThird, "F7", Map.of()),
                "00000003", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(21, 25))), 16, null,
                "F7 with no browse started");
        assertEquals(lastFiveGone, recordsOnFile(), "an F7 that found no record to start from changed a record");

        records(data -> Cotrn00cConversation.fileOf(data, 3));
        Map<String, Map<String, String>> three = recordsOnFile();
        assertEquals(3, three.get("TRANSACT").size(), "transactions on file");
        WebClient shortList = browser();
        WebClient.Response top = press(shortList, arriveOnTheList(shortList), "F7");
        assertEquals(ALREADY_AT_TOP, shown(top, "ERRMSG"));
        assertOneResponseLine(responseLinesLoggedBy(() -> assertRows(listPage(shortList,
                answer(shortList, top, "F8", Map.of()), "00000001", "", UNABLE_TO_LOOKUP,
                Cotrn00cConversation.ids(1, 3)), numbered(1, 3), "F8 behind the last record")), 13, 80,
                "F8 behind the last record");
        assertEquals(three, recordsOnFile(), "F8 behind the last record changed a record");
    }

    /**
     * A record that cannot be read fails the read that reaches it, and the list shows what it
     * had read until then with 'Unable to lookup transaction...': three rows of a search that
     * starts three transactions before the unreadable ones, a full page whose look ahead fails,
     * the rows read backward from the bottom up, and ten rows read backward whose look behind
     * fails, numbered '00000001'; a search that would start on an unreadable transaction keeps
     * the page. Each answer logs its response numbers once, and no byte of the files changes.
     */
    @Test
    void anUnreadableRecordFailsTheReadThatReachesItAndIsLogged() {
        records(data -> Cotrn00cConversation.fileOf(data, 60));
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response high = listPage(client,
                answer(client, first, "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(24))), "00000001", "", "",
                Cotrn00cConversation.ids(24, 33));
        WebClient.Response higher = listPage(client, answer(client, high, "F8", Map.of()), "00000002", "", "",
                Cotrn00cConversation.ids(34, 43));
        WebClient.Response fourth = press(client, press(client, listPage(client,
                answer(client, first, "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(21))), "00000001", "", "",
                Cotrn00cConversation.ids(21, 30)), "F8"), "F8");
        assertEquals("00000003", shown(fourth, "PAGENUM"));
        Map<String, Map<String, String>> before = DataDump.of(dir);
        byte[] intact = Cotrn00cConversation.damageTransactions(dir, 21, 30);
        Map<String, String> onceDamaged = filesByteForByte();
        try {
            assertOneResponseLine(responseLinesLoggedBy(() -> {
                WebClient.Response page = listPage(client,
                        answer(client, first, "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(18))), "00000001", "",
                        UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(18, 20));
                assertEquals(Cotrn00cConversation.amountShown(20), shown(page, "TAMT003"));
                assertEquals("", shown(page, "TAMT004"));
            }), 17, 120, "a read forward inside the fill");

            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, first, "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(11))), "00000001", "",
                    UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20))), 17, 120, "the look ahead behind a full page");

            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, first, "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(25))), "00000001",
                    Cotrn00cConversation.id(25), UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(1, 10))), 17, 120,
                    "a start on an unreadable transaction");

            List<String> fromTheBottomUp = new ArrayList<>(List.of("", "", "", "", "", "", ""));
            fromTheBottomUp.addAll(Cotrn00cConversation.ids(31, 33));
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, higher, "F7", Map.of("TRNIDIN", "ABC")), "00000002", "ABC", UNABLE_TO_LOOKUP,
                    fromTheBottomUp)), 17, 120, "a read backward inside the fill");

            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, answer(client, fourth, "F7", Map.of()),
                    "00000001", "", UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(31, 40))), 17, 120,
                    "the look behind ten rows read backward");
            assertEquals(onceDamaged, filesByteForByte(), "an answer changed a byte of a file");
        } finally {
            Cotrn00cConversation.restoreTransactionFile(dir, intact);
        }
        assertEquals(before, DataDump.of(dir), "a data file changed");
    }

    // ------------------------------------------------------------------ a read that fails right behind the start

    private static <T> T partOfTheApplication(Class<T> type) {
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            return ((ApplicationContext) held.get(app)).getBean(type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Every file of the data directory by name, each as the digest of its bytes. */
    private static Map<String, String> filesByteForByte() {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> names = Files.list(dir)) {
            for (Path file : names.filter(Files::isRegularFile).sorted().toList()) {
                files.put(file.getFileName().toString(),
                        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
        return files;
    }

    /** An answer given while a block of the transaction file became unreadable behind the start of its browse. */
    private record AnsweredOverDamage(WebClient.Response answer, byte[] intact, Map<String, String> filesOnceDamaged) {}

    /**
     * Sends a request and makes a block of the transaction file unreadable between the first
     * file request of its answer and the second: the start of the browse finds the file whole
     * and the read behind it finds the block damaged, as when a file fails between two
     * commands of one task. No file state prepared beforehand does that, because the start of
     * a browse reads the record it is placed on. The damage is therefore done in the turn the
     * application's own exclusion of file requests gives to whoever waits between two of them:
     * a unit of work is held open first, the answer queues its start behind it, the damage
     * queues behind the start, and the reads of the answer queue behind the damage.
     *
     * <p>The files as they are right after the damage are kept with the answer, taken while
     * the answer cannot go on, so that a test can tell whether the answer itself changed a
     * byte.
     */
    private static AnsweredOverDamage answeredWithTheFileDamagedBehindTheStart(Supplier<WebClient.Response> request,
            int firstUnreadable, int lastUnreadable) {
        DataFiles files = partOfTheApplication(DataFiles.class);
        ReentrantLock exclusion;
        try {
            Field turns = DataFiles.class.getDeclaredField("exclusion");
            turns.setAccessible(true);
            exclusion = (ReentrantLock) turns.get(files);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the data files no longer take turns through 'exclusion'", e);
        }
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        byte[][] intact = new byte[1][];
        List<Map<String, String>> onceDamaged = new ArrayList<>();
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> files.unitOfWork(unit -> {
            holding.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return null;
        }));
        try {
            assertTrue(holding.await(10, TimeUnit.SECONDS), "the file requests could not be held back");
            CompletableFuture<WebClient.Response> answer = CompletableFuture.supplyAsync(request);
            waitFor(() -> exclusion.getQueueLength() >= 1, "the answer made no file request");
            CompletableFuture<Void> damage = CompletableFuture.runAsync(() -> files.unitOfWork(unit -> {
                intact[0] = Cotrn00cConversation.damageTransactions(dir, firstUnreadable, lastUnreadable);
                letOpenFilesSeeTheChange();
                onceDamaged.add(filesByteForByte());
                return null;
            }));
            waitFor(() -> exclusion.getQueueLength() >= 2, "the damage did not queue behind the start of the browse");
            release.countDown();
            WebClient.Response answered = answer.get(30, TimeUnit.SECONDS);
            damage.get(30, TimeUnit.SECONDS);
            holder.get(30, TimeUnit.SECONDS);
            return new AnsweredOverDamage(answered, intact[0], onceDamaged.get(0));
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            if (intact[0] != null) {
                Cotrn00cConversation.restoreTransactionFile(dir, intact[0]);
            }
            throw new IllegalStateException("the request was not answered", e);
        } finally {
            release.countDown();
        }
    }

    private static void waitFor(BooleanSupplier reached, String otherwise) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        while (!reached.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < deadline, otherwise);
            Thread.sleep(5);
        }
    }

    /**
     * Advances the change counter in the header of the transaction file, so that a browse that
     * has the file open reads its blocks anew instead of the copies it holds.
     */
    private static void letOpenFilesSeeTheChange() {
        Path file = ScreenData.File.TRANSACT.in(dir);
        try {
            byte[] bytes = Files.readAllBytes(file);
            int counter = ByteBuffer.wrap(bytes, 24, 4).getInt() + 1;
            ByteBuffer.wrap(bytes, 24, 4).putInt(counter);
            ByteBuffer.wrap(bytes, 92, 4).putInt(counter);
            Files.write(file, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * F8 whose browse starts normally and whose read of the row already shown then fails: the
     * start finds the twentieth transaction, and the read of that same transaction, which is
     * read and not shown, fails. The rows stay as the page was sent, each with its id, date,
     * description and amount, because nothing was read that would clear them; the page number
     * is unchanged; the typed search id is emptied and the marks are kept; the message is 'Unable to lookup transaction...', written to the log with
     * its response numbers once; and no byte of any file is changed by the answer. Paging
     * forward is off afterward: F8 from that page is refused. F7 is refused too and turns it
     * on again, and the F8 after it cannot start on the unreadable transaction and leaves the
     * page as it is. With the file readable again that F8 shows the page behind the twentieth
     * transaction.
     */
    @Test
    void f8WhoseReadBehindANormalStartFailsKeepsTheRowsAndTurnsPagingForwardOff() {
        records(data -> Cotrn00cConversation.fileOf(data, 60));
        WebClient client = browser();
        WebClient.Response shown = listPage(client,
                answer(client, arriveOnTheList(client), "ENTER", Map.of("TRNIDIN", Cotrn00cConversation.id(11))),
                "00000001", "", "", Cotrn00cConversation.ids(11, 20));
        Map<String, Map<String, String>> before = DataDump.of(dir);
        AnsweredOverDamage[] damaged = new AnsweredOverDamage[1];
        WebClient.Response top;
        try {
            assertRows(shown, numbered(11, 20), "the page before the key");
            List<String> logged = responseLinesLoggedBy(() -> damaged[0] = answeredWithTheFileDamagedBehindTheStart(
                    () -> answer(client, shown, "F8", Map.of("TRNIDIN", "ABC", "SEL0004", "S", "SEL0009", "x")), 11,
                    20));
            assertNotNull(damaged[0], "the file was not damaged behind the start of the browse");

            WebClient.Response failed = listPage(client, damaged[0].answer(), "00000001", "", UNABLE_TO_LOOKUP,
                    Cotrn00cConversation.ids(11, 20));
            assertEquals("S", shown(failed, "SEL0004"), "the mark stays in its field");
            assertEquals("Transaction number 11", shown(failed, "TDESC01"));
            assertEquals(Cotrn00cConversation.dateShown(20), shown(failed, "TDATE10"));
            assertEquals(Cotrn00cConversation.amountShown(20), shown(failed, "TAMT010"));
            assertRows(failed, numbered(11, 20), "the read behind a normal start");
            assertEquals(new Row("0000000000001100", "11/11/23", "Transaction number 11", "+00000011.11"),
                    row(failed, 1), "the first row");
            assertEquals(new Row("0000000000002000", "11/20/23", "Transaction number 20", "-00000020.20"),
                    row(failed, 10), "the last row");
            assertMarks(failed, "   S    x ", "the read behind a normal start");
            assertOneResponseLine(logged, 17, 120, "the read behind a normal start");
            assertEquals(damaged[0].filesOnceDamaged(), filesByteForByte(), "the answer changed a byte of a file");

            WebClient.Response refused = listPage(client, answer(client, failed, "F8", Map.of()), "00000001", "",
                    ALREADY_AT_BOTTOM, Cotrn00cConversation.ids(11, 20));
            assertRows(refused, numbered(11, 20), "F8 once paging forward is off");
            assertMarks(refused, "   S    x ", "F8 once paging forward is off");
            top = listPage(client, answer(client, failed, "F7", Map.of()), "00000001", "", ALREADY_AT_TOP,
                    Cotrn00cConversation.ids(11, 20));
            assertRows(top, numbered(11, 20), "F7 on a first page");
            assertMarks(top, "   S    x ", "F7 on a first page");
            WebClient.Response unstarted = listPage(client, answer(client, top, "F8", Map.of()), "00000001", "",
                    UNABLE_TO_LOOKUP, Cotrn00cConversation.ids(11, 20));
            assertRows(unstarted, numbered(11, 20), "F8 that cannot start on the unreadable transaction");
            assertMarks(unstarted, "   S    x ", "F8 that cannot start on the unreadable transaction");
            assertEquals(damaged[0].filesOnceDamaged(), filesByteForByte(), "a later answer changed a byte of a file");
        } finally {
            if (damaged[0] != null) {
                Cotrn00cConversation.restoreTransactionFile(dir, damaged[0].intact());
            }
        }
        assertEquals(before, DataDump.of(dir), "a record changed");

        WebClient.Response next = listPage(client, answer(client, top, "F8", Map.of()), "00000002", "", "",
                Cotrn00cConversation.ids(21, 30));
        assertRows(next, numbered(21, 30), "F8 with the file readable again");
    }

    // ------------------------------------------------------------------ forms the two runs cannot share

    /**
     * A refused mark emptied in the browser is no mark, in every row: in each of the ten rows in
     * turn 'X' gets 'Invalid selection. Valid value is S' with the 'X' kept in its row; that
     * page sent back with the field emptied, and sent back without the field, each gives the
     * plain list with no message and no mark.
     */
    @Test
    void aRefusedMarkEmptiedInAnyRowIsNoMark() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        for (int row = 1; row <= 10; row++) {
            String field = String.format("SEL%04d", row);
            WebClient.Response refused = listPage(client, answer(client, first, "ENTER", Map.of(field, "X")),
                    "00000001", "", INVALID_SELECTION, sample(1, 10));
            assertEquals("X", shown(refused, field), "the refused mark stays in row " + row);

            WebClient.Response plain = listPage(client, answer(client, refused, "ENTER", Map.of(field, "")),
                    "00000001", "", "", sample(1, 10));
            assertEquals("", shown(plain, field), field + " after it was emptied");

            Map<String, String> without = inputs(refused);
            without.remove(field);
            without.put("key", "ENTER");
            plain = listPage(client, client.send("POST", LIST, WebClient.encode(without)), "00000001", "", "",
                    sample(1, 10));
            assertEquals("", shown(plain, field), field + " after it was not sent");
        }
    }

    /**
     * The date of a row is made of the characters at the year, month and day positions of the
     * origin timestamp as they are stored, whatever they are: letters at the month and day
     * positions, letters at the year positions, a timestamp of spaces and one of running text
     * are each shown between the two slashes as stored. The date of a timestamp of spaces
     * begins with its two blanks: the first slash is the third character of the field.
     */
    @Test
    void aTimestampWithNoDigitsAtTheDatePositionsIsShownAsStored() {
        records(data -> {
            Cotrn00cConversation.users(data);
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction(Cotrn00cConversation.id(1),
                    "Letters for month and day", "1.00", "2024-AB-CD 10:15:30.000000"));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction(Cotrn00cConversation.id(2),
                    "Letters for the year", "1.00", "XXXX-01-15 10:15:30.000000"));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction(Cotrn00cConversation.id(3),
                    "Running text", "1.00", "text here and more text!!"));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction(Cotrn00cConversation.id(4),
                    "No timestamp", "1.00", ""));
        });
        WebClient client = browser();

        WebClient.Response page = listPage(client, arriveOnTheList(client), "00000001", "", REACHED_BOTTOM,
                Cotrn00cConversation.ids(1, 4));

        assertEquals("AB/CD/24", shown(page, "TDATE01"));
        assertEquals("01/15/XX", shown(page, "TDATE02"));
        assertEquals("he/e /xt", shown(page, "TDATE03"));
        assertEquals("  /  /", shown(page, "TDATE04"), "the date of a timestamp of spaces, from its first character");
        assertRows(page, List.of(
                new Row("0000000000000100", "AB/CD/24", "Letters for month and day", "+00000001.00"),
                new Row("0000000000000200", "01/15/XX", "Letters for the year", "+00000001.00"),
                new Row("0000000000000300", "he/e /xt", "Running text", "+00000001.00"),
                new Row("0000000000000400", "  /  /", "No timestamp", "+00000001.00")), "the four timestamps");
    }

    /**
     * A description is shown from its first character: blanks in front of the stored text are
     * part of the 26 characters a row shows and are not taken away. Two blanks and one blank in
     * front stay in front; three blanks in front of a long text count toward the 26 characters
     * it is cut to; 25 blanks and a letter show the letter as the twenty-sixth character; 26
     * blanks in front of a text show a blank field. The blanks are there on the page as it
     * arrives, on every answer that shows the rows again (an invalid key, F7 on the first page,
     * a refused search id, F8 on the last page), on the rows read forward by F8 and by a search
     * and on the rows read backward by F7. No record changes.
     */
    @Test
    void aDescriptionIsShownFromItsFirstCharacterBlanksIncluded() {
        String origin = "2023-11-05 10:15:30.000000";
        records(data -> {
            Cotrn00cConversation.users(data);
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000100", "  Two blanks in front", "1.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000200", " One blank in front", "2.00", origin));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction("0000000000000300",
                    "   Three blanks, then a text that is cut", "3.00", origin));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction("0000000000000400",
                    "                         X marks the twenty-sixth", "4.00", origin));
            data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction("0000000000000500",
                    "                          Behind twenty-six blanks", "5.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000600", "No blank in front", "6.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000700", "Plain 7", "7.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000800", "Plain 8", "8.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000000900", "Plain 9", "9.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000001000", "Plain 10", "10.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000001100", "  Eleventh, two blanks", "11.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("0000000000001200", "Plain 12", "12.00", origin));
        });
        Map<String, Map<String, String>> onFile = recordsOnFile();
        assertEquals(12, onFile.get("TRANSACT").size(), "transactions on file");
        List<Row> all = List.of(
                new Row("0000000000000100", "11/05/23", "  Two blanks in front", "+00000001.00"),
                new Row("0000000000000200", "11/05/23", " One blank in front", "+00000002.00"),
                new Row("0000000000000300", "11/05/23", "   Three blanks, then a te", "+00000003.00"),
                new Row("0000000000000400", "11/05/23", "                         X", "+00000004.00"),
                new Row("0000000000000500", "11/05/23", "", "+00000005.00"),
                new Row("0000000000000600", "11/05/23", "No blank in front", "+00000006.00"),
                new Row("0000000000000700", "11/05/23", "Plain 7", "+00000007.00"),
                new Row("0000000000000800", "11/05/23", "Plain 8", "+00000008.00"),
                new Row("0000000000000900", "11/05/23", "Plain 9", "+00000009.00"),
                new Row("0000000000001000", "11/05/23", "Plain 10", "+00000010.00"),
                new Row("0000000000001100", "11/05/23", "  Eleventh, two blanks", "+00000011.00"),
                new Row("0000000000001200", "11/05/23", "Plain 12", "+00000012.00"));
        List<Row> firstTen = all.subList(0, 10);
        List<String> firstTenIds = firstTen.stream().map(Row::id).toList();
        List<Row> lastTwo = all.subList(10, 12);
        List<String> lastTwoIds = lastTwo.stream().map(Row::id).toList();
        WebClient client = browser();

        WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "", firstTenIds);
        assertRows(first, firstTen, "the list from the menu");
        assertEquals("  Two blanks in front", shown(first, "TDESC01"), "two blanks in front");
        assertEquals(26, shown(first, "TDESC04").length(), "the letter behind 25 blanks is the twenty-sixth character");

        assertRows(listPage(client, answer(client, first, "F5", Map.of()), "00000001", "", INVALID_KEY, firstTenIds),
                firstTen, "an invalid key");
        assertRows(listPage(client, answer(client, first, "F7", Map.of()), "00000001", "", ALREADY_AT_TOP, firstTenIds),
                firstTen, "F7 on the first page");
        assertRows(listPage(client, answer(client, first, "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC",
                NOT_NUMERIC, firstTenIds), firstTen, "a refused search id");

        WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "",
                REACHED_BOTTOM, lastTwoIds);
        assertRows(second, lastTwo, "F8");
        assertRows(listPage(client, answer(client, second, "F8", Map.of()), "00000002", "", ALREADY_AT_BOTTOM,
                lastTwoIds), lastTwo, "F8 on the last page");
        assertRows(listPage(client, answer(client, second, "F7", Map.of()), "00000001", "", REACHED_TOP, firstTenIds),
                firstTen, "F7 back onto the first page");

        List<Row> fromTheThird = all.subList(2, 12);
        WebClient.Response searched = listPage(client,
                answer(client, first, "ENTER", Map.of("TRNIDIN", "0000000000000300")), "00000001", "", REACHED_BOTTOM,
                fromTheThird.stream().map(Row::id).toList());
        assertRows(searched, fromTheThird, "a search from the third transaction");
        assertEquals("   Three blanks, then a te", shown(searched, "TDESC01"), "three blanks in front, cut to 26");

        assertEquals(onFile, recordsOnFile(), "a record changed");
    }

    /** Transactions number first to last of "a file of 25 with blanks in front" as consecutive rows show them. */
    private static List<Row> blankLed(int first, int last) {
        List<Row> rows = new ArrayList<>();
        for (int k = first; k <= last; k++) {
            rows.add(new Row(Cotrn00cConversation.BLANK_LED.get(k - 1), Cotrn00cConversation.dateShown(k),
                    "Transaction number " + k, Cotrn00cConversation.amountShown(k)));
        }
        return rows;
    }

    /**
     * An id is shown, kept and handed on as its sixteen stored characters, blanks in front
     * included. A file of 25 whose first id begins with two blanks and whose second to twelfth
     * begin with one: the rows show each id from its first character, on the page as it arrives
     * and on the answers that show the rows again (an invalid key, F7 on the first page, a
     * refused search id). F8 continues behind the last id of the first page, which begins with
     * a blank, and F7 goes back from the first id of the second page, which begins with a blank
     * too, so every transaction is on its page once. 'S' beside such a row hands exactly its id
     * to the transaction view: two blanks and fourteen digits, one blank and fifteen digits.
     * No record changes.
     */
    @Test
    void anIdThatBeginsWithABlankIsShownPagedAndHandedOnWithItsBlank() {
        records(Cotrn00cConversation::fileWithBlanksInFrontOfIds);
        Map<String, Map<String, String>> onFile = recordsOnFile();
        assertEquals(25, onFile.get("TRANSACT").size(), "transactions on file");
        List<String> firstTenIds = List.of("  00000000000001", " 000000000000200", " 000000000000300",
                " 000000000000400", " 000000000000500", " 000000000000600", " 000000000000700", " 000000000000800",
                " 000000000000900", " 000000000001000");
        List<String> secondTenIds = List.of(" 000000000001100", " 000000000001200", "0000000000001300",
                "0000000000001400", "0000000000001500", "0000000000001600", "0000000000001700", "0000000000001800",
                "0000000000001900", "0000000000002000");
        List<String> lastFiveIds = List.of("0000000000002100", "0000000000002200", "0000000000002300",
                "0000000000002400", "0000000000002500");
        WebClient client = browser();

        WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "", firstTenIds);
        assertRows(first, blankLed(1, 10), "the list from the menu");
        assertEquals(new Row("  00000000000001", "11/01/23", "Transaction number 1", "+00000001.01"), row(first, 1),
                "the id that begins with two blanks");
        assertEquals(new Row(" 000000000000200", "11/02/23", "Transaction number 2", "-00000002.02"), row(first, 2),
                "an id that begins with one blank");
        assertEquals(new Row(" 000000000001000", "11/10/23", "Transaction number 10", "-00000010.10"), row(first, 10),
                "the last row of the first page");
        assertEquals(16, shown(first, "TRNID01").length(), "the id of the first row has its sixteen characters");

        WebClient.Response invalidKey = listPage(client, answer(client, first, "F5", Map.of()), "00000001", "",
                INVALID_KEY, firstTenIds);
        assertRows(invalidKey, blankLed(1, 10), "an invalid key");
        assertRows(listPage(client, answer(client, first, "F7", Map.of()), "00000001", "", ALREADY_AT_TOP, firstTenIds),
                blankLed(1, 10), "F7 on the first page");
        assertRows(listPage(client, answer(client, first, "ENTER", Map.of("TRNIDIN", "ABC")), "00000001", "ABC",
                NOT_NUMERIC, firstTenIds), blankLed(1, 10), "a refused search id");

        WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "", "",
                secondTenIds);
        assertRows(second, blankLed(11, 20), "F8 behind an id that begins with a blank");
        assertEquals(new Row(" 000000000001100", "11/11/23", "Transaction number 11", "+00000011.11"), row(second, 1),
                "the first row of the second page");
        WebClient.Response third = listPage(client, answer(client, second, "F8", Map.of()), "00000003", "",
                REACHED_BOTTOM, lastFiveIds);
        assertRows(third, blankLed(21, 25), "F8 onto the last page");
        WebClient.Response secondAgain = listPage(client, answer(client, third, "F7", Map.of()), "00000002", "", "",
                secondTenIds);
        assertRows(secondAgain, blankLed(11, 20), "F7 back onto the second page");
        WebClient.Response firstAgain = listPage(client, answer(client, secondAgain, "F7", Map.of()), "00000001", "",
                REACHED_TOP, firstTenIds);
        assertRows(firstAgain, blankLed(1, 10), "F7 from an id that begins with a blank");
        assertRows(listPage(client, answer(client, firstAgain, "F8", Map.of()), "00000002", "", "", secondTenIds),
                blankLed(11, 20), "F8 from the first page read backward");
        assertEquals(onFile, recordsOnFile(), "paging changed a record");

        assertOpensTheView(answer(client, first, "ENTER", Map.of("SEL0001", "S")), "  00000000000001");
        assertOpensTheView(answer(client, first, "ENTER", Map.of("SEL0010", "s")), " 000000000001000");
        assertOpensTheView(answer(client, invalidKey, "ENTER", Map.of("SEL0002", "S")), " 000000000000200");
        assertOpensTheView(answer(client, secondAgain, "ENTER", Map.of("SEL0001", "S")), " 000000000001100");
        assertOpensTheView(answer(client, second, "ENTER", Map.of("SEL0003", "S")), "0000000000001300");
        assertEquals(onFile, recordsOnFile(), "a selection changed a record");
    }

    // ------------------------------------------------------------------ the key sequence of the file

    /**
     * A file whose ids are not all digits is listed in the key sequence of the original's
     * file, which puts lower-case letters before upper-case letters and both before digits.
     * Twelve transactions, two with ids in lower case, two in upper case and eight of digits:
     * the list from the menu shows the two lower-case ids, the two upper-case ids and the
     * first six ids of digits; F8 the last two ids of digits with 'You have reached the bottom
     * of the page...'; F7 the first ten again with 'You have reached the top of the page...';
     * a search for sixteen zeros starts at the first id of digits, because every id with a
     * letter lies before it, and shows the eight ids of digits. Each row is asserted with its
     * date, description and amount, and no record changes.
     */
    @Test
    void aFileWhoseIdsMixLowerCaseUpperCaseAndDigitsIsListedInTheSequenceOfTheOriginalsFile() {
        String origin = "2023-11-01 09:00:00.000000";
        records(data -> {
            Cotrn00cConversation.users(data);
            for (int k = 1; k <= 8; k++) {
                data.add(ScreenData.File.TRANSACT, Cotrn00cConversation.transaction("000000000000000" + k,
                        "Digits " + k, "1" + k + ".00", origin));
            }
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("TRAN000000000002", "Upper case two", "4.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("tran000000000002", "Lower case two", "2.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("TRAN000000000001", "Upper case one", "3.00", origin));
            data.add(ScreenData.File.TRANSACT,
                    Cotrn00cConversation.transaction("tran000000000001", "Lower case one", "1.00", origin));
        });
        Map<String, Map<String, String>> before = DataDump.of(dir);
        List<Row> firstTen = List.of(
                new Row("tran000000000001", "11/01/23", "Lower case one", "+00000001.00"),
                new Row("tran000000000002", "11/01/23", "Lower case two", "+00000002.00"),
                new Row("TRAN000000000001", "11/01/23", "Upper case one", "+00000003.00"),
                new Row("TRAN000000000002", "11/01/23", "Upper case two", "+00000004.00"),
                new Row("0000000000000001", "11/01/23", "Digits 1", "+00000011.00"),
                new Row("0000000000000002", "11/01/23", "Digits 2", "+00000012.00"),
                new Row("0000000000000003", "11/01/23", "Digits 3", "+00000013.00"),
                new Row("0000000000000004", "11/01/23", "Digits 4", "+00000014.00"),
                new Row("0000000000000005", "11/01/23", "Digits 5", "+00000015.00"),
                new Row("0000000000000006", "11/01/23", "Digits 6", "+00000016.00"));
        List<Row> lastTwo = List.of(
                new Row("0000000000000007", "11/01/23", "Digits 7", "+00000017.00"),
                new Row("0000000000000008", "11/01/23", "Digits 8", "+00000018.00"));
        List<Row> digits = new ArrayList<>(firstTen.subList(4, 10));
        digits.addAll(lastTwo);
        WebClient client = browser();

        WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "",
                firstTen.stream().map(Row::id).toList());
        assertRows(first, firstTen, "the list from the menu");

        WebClient.Response second = listPage(client, answer(client, first, "F8", Map.of()), "00000002", "",
                REACHED_BOTTOM, lastTwo.stream().map(Row::id).toList());
        assertRows(second, lastTwo, "F8");

        WebClient.Response back = listPage(client, answer(client, second, "F7", Map.of()), "00000001", "",
                REACHED_TOP, firstTen.stream().map(Row::id).toList());
        assertRows(back, firstTen, "F7");

        WebClient.Response searched = listPage(client,
                answer(client, back, "ENTER", Map.of("TRNIDIN", "0000000000000000")), "00000001", "", REACHED_BOTTOM,
                digits.stream().map(Row::id).toList());
        assertRows(searched, digits, "a search for sixteen zeros");

        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    // ------------------------------------------------------------------ a blank in front of a refused search id

    /**
     * A search id refused with 'Tran ID must be Numeric ...' comes back in the search field as
     * it was received, the blank in front of it included: the program sends the map as it came
     * in and the field has no justification. On the first page of the sample file a blank and
     * the fifteen digits 000000000683580, then a blank and the fourteen digits 00000000068358,
     * each with Enter: the value of the input begins with the blank and holds the digits
     * behind it, the message is whole, the page number is '00000001', the ten rows are the
     * first ten transactions as they arrived, the search field can be typed into, is shown and
     * has the cursor, and no record of the six files changes.
     */
    @Test
    void aRefusedSearchKeepsItsLeadingBlank() {
        Map<String, Map<String, String>> onFile = recordsOnFile();
        WebClient client = browser();
        WebClient.Response first = listPage(client, arriveOnTheList(client), "00000001", "", "", sample(1, 10));
        assertEquals(new Row("0000000000683580", "06/10/22", "Purchase at Abshire-Lowe", "+00000504.77"), row(first, 1),
                "the first row as it arrives");
        List<Row> arrived = new ArrayList<>();
        for (int row = 1; row <= 10; row++) {
            assertEquals("06/10/22", shown(first, String.format("TDATE%02d", row)), "the date of row " + row);
            arrived.add(row(first, row));
        }

        WebClient.Response fifteenDigits = listPage(client,
                answer(client, first, "ENTER", Map.of("TRNIDIN", " 000000000683580")), "00000001", " 000000000683580",
                NOT_NUMERIC, sample(1, 10));
        assertEquals(" 000000000683580", attribute(tag(fifteenDigits, "TRNIDIN"), "value"),
                "the value of the search input: a blank and fifteen digits");
        assertRows(fifteenDigits, arrived, "a blank and fifteen digits refused");
        assertEquals(new Row("0000000000683580", "06/10/22", "Purchase at Abshire-Lowe", "+00000504.77"),
                row(fifteenDigits, 1), "the first row under the refusal");
        assertMarks(fifteenDigits, "          ", "a blank and fifteen digits refused");

        WebClient.Response fourteenDigits = listPage(client,
                answer(client, fifteenDigits, "ENTER", Map.of("TRNIDIN", " 00000000068358")), "00000001",
                " 00000000068358", NOT_NUMERIC, sample(1, 10));
        String value = attribute(tag(fourteenDigits, "TRNIDIN"), "value");
        assertNotNull(value, "the search input has no value");
        assertTrue(value.length() <= 16, "the search input holds more than sixteen characters: '" + value + "'");
        assertEquals(" 00000000068358", value.stripTrailing(),
                "the value of the search input: a blank and fourteen digits, blanks behind them not counted");
        assertRows(fourteenDigits, arrived, "a blank and fourteen digits refused");
        assertMarks(fourteenDigits, "          ", "a blank and fourteen digits refused");

        assertEquals(onFile, recordsOnFile(), "a record changed");
    }
}
