package carddemo.screens.cotrn01c;

import static carddemo.screens.cotrn01c.Cotrn01cConversation.DETAIL_FIELDS;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.EMPTY_ID;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.INVALID_KEY;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.NOT_FOUND;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.NO_SUCH_ID;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.RECORD_1;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.RECORD_14;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.RECORD_2;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.RECORD_3;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.UNABLE_TO_LOOKUP;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.purchase;
import static carddemo.screens.cotrn01c.Cotrn01cConversation.purchaseShown;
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
import carddemo.screens.cotrn01c.Cotrn01cConversation.Details;
import carddemo.web.HostileInput;
import carddemo.web.navigation.Navigation;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.yaml.snakeyaml.Yaml;

/**
 * What the transaction view (COTRN01C) must do as a web page and a terminal never shows: which
 * requests reach it at all, what an arrival by address is, that the calling program and the
 * list's position travel with the page, what is made of input a browser can send and a terminal
 * cannot, where F3 and F5 are sent and what they carry, the cursor and the kind of each
 * message. Expected texts and states are those of the COBOL program and of map COTRN1A.
 */
class Cotrn01cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String LIST = ScreenCatalog.get().url("COTRN00C");
    private static final String VIEW = ScreenCatalog.get().url("COTRN01C");
    private static final String ACCOUNT_VIEW = ScreenCatalog.get().url("COACTVWC");

    /** The 21 named fields of map COTRN1A. */
    private static final List<String> FIELDS = List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02",
            "CURTIME", "TRNIDIN", "TRNID", "CARDNUM", "TTYPCD", "TCATCD", "TRNSRC", "TDESC", "TRNAMT", "TORIGDT",
            "TPROCDT", "MID", "MNAME", "MCITY", "MZIP", "ERRMSG");

    /** The fields of map COTRN0A of the transaction list that can be typed into: the search field and the ten marks. */
    private static final List<String> LIST_INPUTS = List.of("TRNIDIN", "SEL0001", "SEL0002", "SEL0003", "SEL0004",
            "SEL0005", "SEL0006", "SEL0007", "SEL0008", "SEL0009", "SEL0010");

    /** The 59 named fields of map COTRN0A: header, page number, search field, ten rows of five, message line. */
    private static final List<String> LIST_FIELDS = fieldsOfTheList();

    private static Path dir;
    private static WebApp app;

    private static List<String> fieldsOfTheList() {
        List<String> fields = new ArrayList<>(List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02",
                "CURTIME", "PAGENUM", "TRNIDIN"));
        for (int row = 1; row <= 10; row++) {
            fields.add(String.format("SEL%04d", row));
            fields.add(String.format("TRNID%02d", row));
            fields.add(String.format("TDATE%02d", row));
            fields.add(String.format("TDESC%02d", row));
            fields.add(String.format("TAMT%03d", row));
        }
        fields.add("ERRMSG");
        return List.copyOf(fields);
    }

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cotrn01c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        records(Cotrn01cConversation::sampleFile);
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
        records(Cotrn01cConversation::sampleFile);
    }

    /** Writes the six data files anew with the given records. */
    private static void records(Consumer<ScreenData> records) {
        ScreenData data = new ScreenData(dir);
        records.accept(data);
        data.write();
    }

    private static byte[] key(String transactionId) {
        return String.format("%-16s", transactionId).getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void rewriteTransaction(TransactionRecord record) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            file.openIO("TRANSACT");
            file.readAt(key(record.getId()));
            file.rewrite(record.encode());
        }
    }

    private static void deleteTransaction(String transactionId) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.TRANSACT.in(dir).toString())) {
            file.openIO("TRANSACT");
            file.readAt(key(transactionId));
            file.delete(key(transactionId));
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
     * of any other element. Blanks in front count, blanks behind do not.
     */
    private static String shown(WebClient.Response page, String field) {
        String element = tag(page, field);
        if (isInput(element)) {
            String value = attribute(element, "value");
            return value == null ? "" : value.stripTrailing();
        }
        Matcher m = Pattern.compile("data-field=\"" + field + "\"[^>]*>([^<]*)").matcher(page.body());
        assertTrue(m.find(), "the page has no element for " + field);
        return unescape(m.group(1)).stripTrailing();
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

    /** The address a redirect names, as a browser asks for it: path and query. */
    private static String address(WebClient.Response redirect) {
        String location = redirect.location();
        if (location.startsWith("http")) {
            URI address = URI.create(location);
            location = address.getRawPath() + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
        }
        return location;
    }

    /** Follows an answer the way a browser does, each redirect with everything its address carries. */
    private static WebClient.Response followed(WebClient client, WebClient.Response answer) {
        WebClient.Response page = answer;
        for (int hop = 0; hop < 5 && page.isRedirect(); hop++) {
            page = client.get(address(page));
        }
        return page;
    }

    /**
     * The view page an answer is, as every send of the view looks: CT01 and COTRN01C in the
     * header with the two titles, date and time, what the id field shows, the whole message,
     * and the thirteen detail fields: those of the transaction, or all blank when {@code
     * transaction} is null. The answer must be the page itself: the view never redirects to
     * itself. Every page also has the state of map COTRN1A ({@link #assertPageState}).
     */
    private static WebClient.Response viewPage(WebClient.Response answer, String idField, String message,
            Details transaction, String when) {
        return viewPageAt(answer, USUAL_MOMENT, idField, message, transaction, when);
    }

    /**
     * A date and a time of day as the header shows them.
     *
     * @param date CURDATE, MM/DD/YY
     * @param time CURTIME, HH:MM:SS
     */
    private record HeaderMoment(String date, String time) {}

    /** What the header shows at the moment the application of this class is started with: 15 January 2024, 08:30:00. */
    private static final HeaderMoment USUAL_MOMENT = new HeaderMoment("01/15/24", "08:30:00");

    /** The view page sent at another moment than the usual one: as {@link #viewPage}, with the header's date and time. */
    private static WebClient.Response viewPageAt(WebClient.Response answer, HeaderMoment sentAt, String idField,
            String message, Details transaction, String when) {
        assertEquals(200, answer.status(), when + ": the view is answered with a page");
        assertEquals("COTRN01C", answer.program(), when + ": the view is shown");
        assertEquals("CT01", shown(answer, "TRNNAME").strip(), when);
        assertEquals("AWS Mainframe Modernization", shown(answer, "TITLE01").strip(), when);
        assertEquals("CardDemo", shown(answer, "TITLE02").strip(), when);
        assertEquals(sentAt.date(), shown(answer, "CURDATE").strip(), when + ": date of the send");
        assertEquals(sentAt.time(), shown(answer, "CURTIME").strip(), when + ": time of the send");
        assertEquals(message, shown(answer, "ERRMSG"), when + ": message line");
        assertEquals(idField, shown(answer, "TRNIDIN"), when + ": what the id field shows");
        for (int i = 0; i < DETAIL_FIELDS.size(); i++) {
            assertEquals(transaction == null ? "" : transaction.values().get(i), shown(answer, DETAIL_FIELDS.get(i)),
                    when + ": " + DETAIL_FIELDS.get(i));
        }
        assertPageState(answer, message);
        return answer;
    }

    /** The view with nothing in it: no id, no transaction, no message. */
    private static WebClient.Response emptyView(WebClient.Response answer, String when) {
        return viewPage(answer, "", "", null, when);
    }

    /** The view showing a transaction: its id in the id field, its thirteen fields, no message. */
    private static WebClient.Response showing(WebClient.Response answer, Details transaction, String when) {
        return viewPage(answer, transaction.id(), "", transaction, when);
    }

    /**
     * The state of a view page, which is that of map COTRN1A in every answer: each of the 21
     * fields on the page once; the id field the one input that can be typed into, never marked
     * in error; every other field protected; no field hidden; the cursor in the id field and
     * nowhere else. The message line is bright red by the map and the program moves no color,
     * so each of its four messages is an error; an empty message line has no kind.
     */
    private static void assertPageState(WebClient.Response page, String message) {
        assertMapState(page, message, FIELDS, List.of("TRNIDIN"));
    }

    /**
     * The state of a page whose program moves no attribute and no color and places the cursor
     * in TRNIDIN on every send, as the view and the transaction list both do: each field of the
     * map on the page once; the fields the map leaves unprotected the only ones that can be
     * typed into, none marked in error; no field hidden; the cursor in TRNIDIN and nowhere
     * else; a message an error, since both maps make the message line red, and an empty
     * message line without a kind.
     */
    private static void assertMapState(WebClient.Response page, String message, List<String> fields,
            List<String> unprotected) {
        String state = "'" + message + "'";
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
            String shownAs = tag(page, field);
            boolean typeable = isInput(shownAs) && !has(shownAs, "readonly") && !has(shownAs, "disabled");
            assertEquals(unprotected.contains(field), typeable,
                    state + ": " + field + (typeable ? " can be typed into" : " cannot be typed into"));
            String type = attribute(shownAs, "type");
            assertFalse(has(shownAs, "hidden") || "hidden".equalsIgnoreCase(type) || "password".equalsIgnoreCase(type),
                    state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
            assertEquals(field.equals("TRNIDIN"), Pattern.compile("(?<![\\w-])autofocus\\b").matcher(shownAs).find(),
                    state + ": the cursor " + (field.equals("TRNIDIN") ? "is not in TRNIDIN" : "is in " + field));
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

    // ------------------------------------------------------------------ what a list page shows

    /** A transaction of "a file of N" as a row of the list shows it: id, date, description and amount. */
    private record Row(String id, String date, String description, String amount) {

        /** A row of the list with nothing in it. */
        static final Row BLANK = new Row("", "", "", "");

        /**
         * Transaction number k of "a file of N", a purchase of k.00 on 5 November 2023: the date
         * as month, day and year of two digits each, the amount with its sign and eight digits
         * before the point (COTRN00C POPULATE-TRAN-DATA).
         */
        static Row ofTransaction(int k) {
            return new Row(Cotrn01cConversation.id(k), "11/05/23", "Transaction number " + k,
                    String.format("+%08d.00", k));
        }
    }

    /** The row of a list page at a position from 1 to 10, as the page shows its four fields. */
    private static Row row(WebClient.Response list, int position) {
        return new Row(shown(list, String.format("TRNID%02d", position)),
                shown(list, String.format("TDATE%02d", position)), shown(list, String.format("TDESC%02d", position)),
                shown(list, String.format("TAMT%03d", position)));
    }

    /**
     * The page of the transaction list an answer leads to (COTRN00C, map COTRN0A), on "a file
     * of N": CT00 in the header with the two titles, date and time; page '00000001'; nothing in
     * the search field; the whole message; the transactions numbered {@code first} to {@code
     * last} in the rows from the first down, each with id, date, description and amount, every
     * row below them blank, and no row marked (none shown when {@code last} is below {@code
     * first}). The page has the state of map COTRN0A: the search field and the ten selection
     * fields are the only ones that can be typed into, no field is hidden, the cursor is in the
     * search field and a message is an error.
     */
    private static WebClient.Response listPage(WebClient client, WebClient.Response answer, String message,
            int first, int last, String when) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), when + ": the list is answered with a page");
        assertEquals("COTRN00C", page.program(), when + ": the list is shown");
        assertEquals("CT00", shown(page, "TRNNAME").strip(), when);
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip(), when);
        assertEquals("CardDemo", shown(page, "TITLE02").strip(), when);
        assertEquals("01/15/24", shown(page, "CURDATE").strip(), when);
        assertEquals("08:30:00", shown(page, "CURTIME").strip(), when);
        assertEquals("00000001", shown(page, "PAGENUM"), when + ": page number");
        assertEquals("", shown(page, "TRNIDIN"), when + ": the search field");
        assertEquals(message, shown(page, "ERRMSG"), when + ": message line");
        for (int position = 1; position <= 10; position++) {
            int transaction = first + position - 1;
            assertEquals(transaction <= last ? Row.ofTransaction(transaction) : Row.BLANK, row(page, position),
                    when + ": row " + position);
            assertEquals("", shown(page, String.format("SEL%04d", position)), when + ": mark of row " + position);
        }
        assertMapState(page, message, LIST_FIELDS, LIST_INPUTS);
        return page;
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

    /** Takes an option of the main menu page; the answer is the transfer, not followed. */
    private static WebClient.Response takeOption(WebClient client, WebClient.Response menu, String option) {
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", option, "key", "ENTER"));
        return client.send("POST", MENU, WebClient.encode(form));
    }

    /** Signs USER0001 on and takes option 7 of the main menu: the view as it arrives from the menu. */
    private static WebClient.Response arriveFromTheMenu(WebClient client) {
        return arriveFromTheMenuAs(client, "USER0001");
    }

    private static WebClient.Response arriveFromTheMenuAs(WebClient client, String userId) {
        WebClient.Response menu = followed(client, signOn(client, userId));
        WebClient.Response taken = takeOption(client, menu, "07");
        assertTrue(taken.isRedirect() && VIEW.equals(path(taken.location())),
                "option 7 does not transfer to the view (status " + taken.status() + ", to " + taken.location() + ")");
        return emptyView(followed(client, taken), "the view as the menu opens it");
    }

    /** Takes option 6 of the main menu of a signed-on session: a page of the transaction list. */
    private static WebClient.Response openList(WebClient client) {
        WebClient.Response page = followed(client, takeOption(client, client.get(MENU), "06"));
        assertEquals("COTRN00C", page.program(), "the list is shown");
        return page;
    }

    /** Sends a list page back with a key and what was typed over it; the answer is not followed. */
    private static WebClient.Response answerList(WebClient client, WebClient.Response list, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(list);
        form.putAll(typed);
        form.put("key", key);
        return client.send("POST", LIST, WebClient.encode(form));
    }

    /** Marks a row of a list page with 'S' and sends it with Enter: the transfer to the view, not followed. */
    private static WebClient.Response select(WebClient client, WebClient.Response list, int row) {
        WebClient.Response taken = answerList(client, list, "ENTER", Map.of(String.format("SEL%04d", row), "S"));
        assertTrue(taken.isRedirect() && VIEW.equals(path(taken.location())),
                "the selection does not transfer to the view (status " + taken.status() + ", to " + taken.location() + ")");
        return taken;
    }

    /**
     * Sends a page of the view back as a browser does: every input as the page shows it, what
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
        return client.send("POST", VIEW, WebClient.encode(form));
    }

    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return answer(client, page, key, Map.of());
    }

    private static WebClient.Response fetch(WebClient client, WebClient.Response page, String transactionId) {
        return answer(client, page, "ENTER", Map.of("TRNIDIN", transactionId));
    }

    /** Sends Clear, PA1 or PA2 from a page: the key and the page's state, and no field of the map. */
    private static WebClient.Response attention(WebClient client, WebClient.Response page, String key) {
        return client.send("POST", VIEW, WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key)));
    }

    private static <T> T partOfTheApplication(Class<T> type) {
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            return ((ApplicationContext) held.get(app)).getBean(type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal: the hand-over. A browser cannot read it; the test does, to see what the view really
     * hands over.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> handover(WebClient.Response transfer, String program, String userId) {
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = transfer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + transfer.location());
        String sealed = transfer.location().substring(at + parameter.length());
        String text = partOfTheApplication(PageSeal.class).open(sealed).orElse(null);
        assertNotNull(text, "the hand-over was not sealed by this application: " + sealed);
        Map<String, Object> sent = (Map<String, Object>) new Yaml().load(text);
        assertEquals(program, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        return (Map<String, Object>) sent.get("handover");
    }

    private static void assertSentTo(String url, WebClient.Response answer, String what) {
        assertTrue(answer.isRedirect() && url.equals(path(answer.location())),
                what + " is not sent to " + url + " (status " + answer.status() + ", to " + answer.location() + ")");
    }

    /**
     * Asserts the transfer to the transaction list: a redirect to its address that hands over
     * COTRN01C as the calling program, the key that was pressed, no selection, and the given
     * position of the list (null for none).
     */
    private static void assertTransfersToTheList(WebClient.Response answer, String key, Object position, String when) {
        assertSentTo(LIST, answer, when);
        Map<String, Object> handed = handover(answer, "COTRN00C", "USER0001");
        assertEquals("COTRN01C", handed.get("fromProgram"), when + ": program handing over");
        assertEquals(key, handed.get("key"), when + ": key of the task");
        assertEquals(position, handed.get("position"), when + ": the position of the list");
    }

    // ------------------------------------------------------------------ access

    /**
     * With no signed-on session every method is sent to the sign-on screen and nothing of the
     * view runs: GET, PUT, PATCH, DELETE, HEAD and OPTIONS, and a POST that carries an id and a
     * key.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            assertSentTo(SIGN_ON, browser().send(method, VIEW, null), method + " with no session");
        }
        for (String key : List.of("ENTER", "F4", "F5")) {
            assertSentTo(SIGN_ON, browser().send("POST", VIEW, WebClient.encode(
                            Map.of("TRNIDIN", RECORD_1.id(), "key", key))),
                    "POST of an id and " + key + " with no session");
        }
    }

    /**
     * A POST with no session that carries a key and nothing else is the transaction started
     * with that key: the view hands over to sign-on, which answers Enter with 'Please enter
     * User ID ...', F3 with the sign-off text, and F4, F5, F6, Clear, PA1 and PA2 with 'Invalid
     * key pressed. Please see below...'. No view is shown and nobody is signed on.
     */
    @Test
    void aKeyAloneWithoutASessionIsAnsweredBySignOn() {
        WebClient withEnter = browser();
        WebClient.Response page = followed(withEnter, withEnter.send("POST", VIEW, WebClient.encode(Map.of("key", "ENTER"))));
        assertEquals("COSGN00C", page.program(), "Enter: the sign-on screen");
        assertEquals("Please enter User ID ...", shown(page, "ERRMSG"));
        assertSentTo(SIGN_ON, withEnter.get(VIEW), "the view after a start with Enter");

        WebClient withF3 = browser();
        page = followed(withF3, withF3.send("POST", VIEW, WebClient.encode(Map.of("key", "F3"))));
        assertEquals(200, page.status());
        assertTrue(page.body().contains("data-plain-text"), "F3: the sign-off text page");
        assertTrue(page.body().contains("Thank you for using CardDemo application..."), "F3: the sign-off text");
        assertNull(page.program(), "F3: no screen is shown");
        assertSentTo(SIGN_ON, withF3.get(VIEW), "the view after a start with F3");

        for (String key : List.of("F4", "F5", "F6", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            page = followed(client, client.send("POST", VIEW, WebClient.encode(Map.of("key", key))));
            assertEquals("COSGN00C", page.program(), key + ": the sign-on screen");
            assertEquals(INVALID_KEY, shown(page, "ERRMSG"), key);
            assertEquals("", shown(page, "USERID"), key);
            assertSentTo(SIGN_ON, client.get(VIEW), "the view after a start with " + key);
        }
    }

    /**
     * After the session ended (F3 on the main menu) a view page kept in the browser is answered
     * like a request with no session: sent to the sign-on screen, nothing fetched.
     */
    @Test
    void aKeptViewPageIsSentToSignOnOnceTheSessionEnded() {
        WebClient client = browser();
        WebClient.Response kept = showing(fetch(client, arriveFromTheMenu(client), RECORD_1.id()), RECORD_1, "a fetch");
        WebClient.Response left = press(client, kept, "F3");
        assertSentTo(MENU, left, "F3 on the view");
        Map<String, String> form = inputs(followed(client, left));
        form.put("key", "F3");
        client.send("POST", MENU, WebClient.encode(form));

        assertSentTo(SIGN_ON, press(client, kept, "ENTER"), "a kept view page after the session ended");
        assertSentTo(SIGN_ON, press(client, kept, "F5"), "F5 on a kept view page after the session ended");
        assertSentTo(SIGN_ON, client.get(VIEW), "the view after the session ended");
    }

    /**
     * The view tests no user type: an administrator's session that opens its address gets the
     * empty view and a fetched transaction; F5 leads to the list, and F3 to the main menu, the
     * menu that offers the view, which that session is shown.
     */
    @Test
    void anAdministratorsSessionGetsTheViewAndReturnsToTheMainMenu() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = emptyView(client.get(VIEW), "an administrator opens the address");
        page = showing(fetch(client, page, RECORD_1.id()), RECORD_1, "an administrator fetches");

        assertSentTo(LIST, press(client, page, "F5"), "F5 of an administrator");
        WebClient.Response left = press(client, page, "F3");
        assertSentTo(MENU, left, "F3 of an administrator");
        assertEquals("COMEN01C", followed(client, left).program(), "the main menu is shown to the administrator");
    }

    /**
     * A session with no user id gets the view too: Account View started with F3 and nobody
     * signed on transfers to the main menu, and option 7 there opens the empty view, where a
     * transaction is fetched and F3 leads back to the menu.
     */
    @Test
    void aSessionWithNoUserIdGetsTheView() {
        WebClient client = browser();
        WebClient.Response menu = followed(client, client.send("POST", ACCOUNT_VIEW, WebClient.encode(Map.of("key", "F3"))));
        assertEquals("COMEN01C", menu.program(), "Account View started with F3 ends on the main menu");

        WebClient.Response taken = takeOption(client, menu, "07");
        assertSentTo(VIEW, taken, "option 7 with nobody signed on");
        WebClient.Response page = emptyView(followed(client, taken), "the view with nobody signed on");
        page = showing(fetch(client, page, RECORD_1.id()), RECORD_1, "a fetch with nobody signed on");
        viewPage(press(client, page, "F6"), RECORD_1.id(), INVALID_KEY, null, "F6 with nobody signed on");
        assertSentTo(MENU, press(client, page, "F3"), "F3 with nobody signed on");
    }

    // ------------------------------------------------------------------ arrivals

    /**
     * A signed-on session that opens the view by its address arrives as from the menu: the
     * empty view with no message, not 'Tran ID can NOT be empty...'. After a fetch, after a
     * refusal and after an invalid key, opening the address again shows the empty view, with
     * no id, no transaction and no message. Parameters in the address fetch nothing and
     * transfer nowhere.
     */
    @Test
    void openingTheViewByItsAddressIsAnArrival() {
        WebClient client = browser();
        signOn(client, "USER0001");
        WebClient.Response page = emptyView(client.get(VIEW), "the address opened");

        showing(fetch(client, page, RECORD_1.id()), RECORD_1, "a fetch");
        emptyView(client.get(VIEW), "the address opened after a fetch");

        viewPage(press(client, page, "ENTER"), "", EMPTY_ID, null, "an empty id");
        emptyView(client.get(VIEW), "the address opened after a refusal");

        viewPage(answer(client, page, "F6", Map.of("TRNIDIN", RECORD_2.id())), RECORD_2.id(), INVALID_KEY, null,
                "an invalid key");
        emptyView(client.get(VIEW), "the address opened after an invalid key");

        for (String query : List.of("?TRNIDIN=0000000000683580&key=ENTER", "?key=F5", "?key=F3",
                "?TRNID=0000000000683580")) {
            emptyView(client.get(VIEW + query), "the address opened with " + query);
        }
    }

    /**
     * A POST that brings back no view page of this user is the same arrival, whatever else it
     * carries: with no page state, with an empty one, with a state that was altered, with the
     * state of the main menu's page and with the state of another user's view page. An id with
     * Enter fetches nothing, F3 and F5 transfer nowhere, F6 gets no invalid-key message and F4
     * no other page: each time the empty view.
     */
    @Test
    void aPostThatBringsBackNoViewPageOfThisUserIsAnArrival() {
        WebClient client = browser();
        WebClient.Response own = showing(fetch(client, arriveFromTheMenu(client), RECORD_1.id()), RECORD_1, "a fetch");
        String ownState = inputs(own).get("state");
        String menuState = inputs(client.get(MENU)).get("state");
        assertNotNull(menuState, "the main menu's page carries a state");
        WebClient other = browser();
        signOn(other, "USER0002");
        String othersState = inputs(emptyView(other.get(VIEW), "another user's view")).get("state");
        assertNotNull(othersState, "the other user's page carries a state");

        List<Map<String, String>> requests = List.of(
                Map.of("key", "ENTER", "TRNIDIN", RECORD_2.id()), Map.of("key", "F3"), Map.of("key", "F5"),
                Map.of("key", "F6"), Map.of("key", "F4"), Map.of("TRNIDIN", RECORD_2.id()), Map.of());
        List<String> states = new ArrayList<>();
        states.add(null);
        states.add("");
        states.add(ownState.substring(0, ownState.length() - 2) + (ownState.endsWith("AA") ? "BB" : "AA"));
        states.add(menuState);
        states.add(othersState);
        for (String state : states) {
            for (Map<String, String> request : requests) {
                Map<String, String> form = new LinkedHashMap<>(request);
                if (state != null) {
                    form.put("state", state);
                }
                emptyView(client.send("POST", VIEW, WebClient.encode(form)), "a POST of " + form.keySet());
            }
        }
    }

    /**
     * The address the list redirected to is a first entry from the list each time it is
     * opened: the selected id is read anew. Opened once and again it shows the third record;
     * the id the program put into the field, sent back empty, is an empty id; with the record
     * deleted the address shows 'Transaction ID NOT found...' with the selected id, and with the
     * file gone 'Unable to lookup Transaction...', each as the view page with status 200.
     */
    @Test
    void theAddressTheListRedirectedToFetchesTheSelectedIdAnew() throws Exception {
        WebClient client = browser();
        signOn(client, "USER0001");
        String arrival = address(select(client, openList(client), 3));

        WebClient.Response page = showing(client.get(arrival), RECORD_3, "the address the list redirected to");
        showing(client.get(arrival), RECORD_3, "that address opened again");
        viewPage(fetch(client, page, ""), "", EMPTY_ID, null, "the selected id sent back empty");

        deleteTransaction(RECORD_3.id());
        viewPage(client.get(arrival), RECORD_3.id(), NOT_FOUND, null, "that address once the record is gone");

        removeTransactionFile();
        viewPage(client.get(arrival), RECORD_3.id(), UNABLE_TO_LOOKUP, null, "that address once the file is gone");
    }

    // ------------------------------------------------------------------ the page carries the conversation

    /**
     * Two tabs each return to their own caller, because each page carries the program that
     * opened it. Tab A was opened from the list on the third record, tab B from the menu with
     * the first record fetched. Enter in A still shows the third record, and an invalid key in
     * A shows A's id with blank details, never the first record. F3 in B leads to the menu and
     * F3 in A to the list, in either order.
     */
    @Test
    void twoTabsEachReturnToTheirOwnCaller() {
        WebClient client = browser();
        signOn(client, "USER0001");
        WebClient.Response tabA = showing(followed(client, select(client, openList(client), 3)), RECORD_3, "tab A");
        WebClient.Response taken = takeOption(client, client.get(MENU), "07");
        WebClient.Response tabB = showing(fetch(client, emptyView(followed(client, taken), "tab B"), RECORD_1.id()),
                RECORD_1, "tab B fetches");

        showing(press(client, tabA, "ENTER"), RECORD_3, "Enter in tab A after tab B fetched");
        viewPage(press(client, tabA, "F6"), RECORD_3.id(), INVALID_KEY, null, "an invalid key in tab A");

        assertSentTo(MENU, press(client, tabB, "F3"), "F3 in tab B");
        assertSentTo(LIST, press(client, tabA, "F3"), "F3 in tab A");
        assertSentTo(MENU, press(client, tabB, "F3"), "F3 in tab B after tab A left");
        Map<String, Object> handed = handover(press(client, tabA, "F3"), "COTRN00C", "USER0001");
        assertEquals("COTRN01C", handed.get("fromProgram"), "tab A hands over to the list as the view");
        assertEquals("F3", handed.get("key"), "tab A hands over the key that was pressed");
    }

    /**
     * An old page sent again is answered from what it carries and from the file as it is then:
     * the page of the first record sent twice with Enter shows the record twice, and sent a
     * third time after the record was rewritten it shows the new description and amount.
     */
    @Test
    void anOldPageSentAgainIsAnsweredFromWhatItCarries() throws Exception {
        WebClient client = browser();
        WebClient.Response old = showing(fetch(client, arriveFromTheMenu(client), RECORD_1.id()), RECORD_1, "a fetch");

        showing(press(client, old, "ENTER"), RECORD_1, "the page sent again");
        showing(press(client, old, "ENTER"), RECORD_1, "the page sent a third time");

        rewriteTransaction(purchase(RECORD_1.id(), "Changed while it was shown", "-1.50"));
        showing(press(client, old, "ENTER"),
                purchaseShown(RECORD_1.id(), "Changed while it was shown", "-00000001.50"), "the page sent after a rewrite");
    }

    // ------------------------------------------------------------------ protected fields and odd input

    /**
     * Values sent for protected fields are ignored. With the first record's id in the id field
     * and another id, amount, description and card number sent for the detail fields, the first
     * record is shown with its true values. An invalid key with text sent for all thirteen
     * detail fields shows them blank. An empty id field with an id sent for TRNID is 'Tran ID
     * can NOT be empty...'. Text sent for the message line and the header shows the true header
     * and message.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);

        showing(answer(client, page, "ENTER", Map.of("TRNIDIN", RECORD_1.id(), "TRNID", RECORD_2.id(), "TRNAMT",
                "+99999999.99", "TDESC", "Tampered", "CARDNUM", "1111222233334444")), RECORD_1,
                "detail fields sent with a fetch");

        Map<String, String> tampered = new LinkedHashMap<>();
        for (String field : DETAIL_FIELDS) {
            tampered.put(field, "Tampered");
        }
        tampered.put("TRNIDIN", RECORD_1.id());
        viewPage(answer(client, page, "F6", tampered), RECORD_1.id(), INVALID_KEY, null,
                "detail fields sent with an invalid key");

        viewPage(answer(client, page, "ENTER", Map.of("TRNIDIN", "", "TRNID", RECORD_1.id())), "", EMPTY_ID, null,
                "an id sent for the protected id field");

        viewPage(answer(client, page, "ENTER", Map.of("TRNIDIN", NO_SUCH_ID, "ERRMSG", "All is well", "PGMNAME",
                "COTRN00C", "TRNNAME", "XXXX", "TITLE01", "Tampered", "CURDATE", "12/31/99")), NO_SUCH_ID, NOT_FOUND,
                null, "header and message sent with a fetch");
    }

    /**
     * An id longer than the sixteen characters of its field is cut to them: the first record's
     * id followed by an 'X' or by a '9' shows the first record, with its sixteen characters in
     * the id field, and seventeen letters are 'Transaction ID NOT found...' with the first
     * sixteen shown. An id sent twice is taken once and gets a page.
     */
    @Test
    void anIdLongerThanTheFieldIsCutToSixteenCharacters() {
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);

        showing(fetch(client, page, "0000000000683580X"), RECORD_1, "seventeen characters, the last a letter");
        showing(fetch(client, page, "00000000006835809"), RECORD_1, "seventeen digits");
        viewPage(fetch(client, page, "ABCDEFGHIJKLMNOPQ"), "ABCDEFGHIJKLMNOP", NOT_FOUND, null, "seventeen letters");

        String twice = "state=" + URLEncoder.encode(inputs(page).get("state"), StandardCharsets.UTF_8)
                + "&key=ENTER&TRNIDIN=" + RECORD_1.id() + "&TRNIDIN=" + RECORD_1.id();
        showing(client.send("POST", VIEW, twice), RECORD_1, "the id sent twice");
    }

    /**
     * A key that is missing, empty or no key name is the any-other-key arm, and so is every
     * key name the program does not handle: 'Invalid key pressed. Please see below...' with
     * the id as sent and no transaction. A key name in another case or with a blank is no key
     * name: 'enter' fetches nothing and 'F3 ' leaves nothing.
     */
    @Test
    void aMissingEmptyOrUnknownKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = showing(fetch(client, arriveFromTheMenu(client), RECORD_1.id()), RECORD_1, "a fetch");

        List<String> keys = new ArrayList<>(List.of("", "F25", "F0", "ENTER ", "enter", "PF5", "F3 ", "f4", "F1", "F2",
                "F6", "F7", "F8", "F12", "F15", "F16", "F17", "F24"));
        keys.add(null);
        for (String key : keys) {
            viewPage(press(client, page, key), RECORD_1.id(), INVALID_KEY, null, "key '" + key + "'");
        }
    }

    /**
     * An id field missing from the form is a field nothing was typed into: a page that shows a
     * transaction, sent back with its state and Enter and no id field, is 'Tran ID can NOT be
     * empty...', not the transaction again. F4, F3 and F5 sent that way do what they do and
     * judge nothing. Parameters the page does not have are ignored.
     */
    @Test
    void anIdMissingFromTheFormIsAnUntouchedField() {
        WebClient client = browser();
        WebClient.Response page = showing(fetch(client, arriveFromTheMenu(client), RECORD_1.id()), RECORD_1, "a fetch");
        String state = inputs(page).get("state");

        viewPage(client.send("POST", VIEW, WebClient.encode(Map.of("state", state, "key", "ENTER"))), "", EMPTY_ID,
                null, "Enter with no id field");
        emptyView(client.send("POST", VIEW, WebClient.encode(Map.of("state", state, "key", "F4"))),
                "F4 with no id field");
        assertSentTo(MENU, client.send("POST", VIEW, WebClient.encode(Map.of("state", state, "key", "F3"))),
                "F3 with no id field");
        assertSentTo(LIST, client.send("POST", VIEW, WebClient.encode(Map.of("state", state, "key", "F5"))),
                "F5 with no id field");

        showing(answer(client, page, "ENTER", Map.of("TRNIDIN", RECORD_2.id(), "NOSUCHFIELD", "x", "SEL0001", "S")),
                RECORD_2, "parameters the page does not have");
    }

    /**
     * Characters a terminal cannot send are looked up as the id they are, and the id field
     * comes back as it was received: nothing is moved to it on the way to 'Transaction ID NOT
     * found...'. An accented letter is shown again as it was sent. A tab, a bell character and
     * a line break are part of the id that is looked up, so a record stored under 'a b' is not
     * found by 'a', a tab and 'b'; in the field each such character is shown as a blank, as a
     * terminal shows a character it cannot print. A character with no place in the one byte a
     * position of the field holds is received as '?', one for each. Every answer is the view
     * page with the whole message, no transaction and the page state of the map.
     */
    @Test
    void charactersATerminalCannotSendAreLookedUpAsTheyAre() {
        records(data -> {
            Cotrn01cConversation.sampleFile(data);
            data.add(ScreenData.File.TRANSACT, purchase("a b", "Keyed with a blank", "3.00").encode());
        });
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);

        viewPage(fetch(client, page, "caf\u00e9"), "caf\u00e9", NOT_FOUND, null, "an accented letter");
        viewPage(fetch(client, page, "a\tb"), "a b", NOT_FOUND, null, "a tab");
        viewPage(fetch(client, page, "a\u0007b"), "a b", NOT_FOUND, null, "a bell character");
        viewPage(fetch(client, page, "x\r\ny"), "x  y", NOT_FOUND, null, "a line break");
        viewPage(fetch(client, page, "ab\u65e5\u672c"), "ab??", NOT_FOUND, null, "two Japanese characters");
        viewPage(fetch(client, page, "ab\u20ac"), "ab?", NOT_FOUND, null, "a euro sign");
        showing(fetch(client, page, "a b"), purchaseShown("a b", "Keyed with a blank", "+00000003.00"),
                "the id with a blank typed as it is stored");
    }

    /**
     * No answer to a page of the view gets a server error or a page that is not the
     * application's: every key with every kind of text in every field, sent as the answer to
     * the empty view, to the page of a transaction and to the page of a refusal.
     */
    @Test
    void hostileAnswersToAPageOfTheViewGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COTRN01C", VIEW,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", VIEW));
        HostileInput.assertEveryAnswerGetsAPage("COTRN01C", VIEW,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", VIEW).get()
                        .answer(VIEW, "ENTER", Map.of("TRNIDIN", RECORD_1.id())));
        HostileInput.assertEveryAnswerGetsAPage("COTRN01C", VIEW,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", VIEW).get()
                        .answer(VIEW, "ENTER", Map.of("TRNIDIN", NO_SUCH_ID)));
    }

    // ------------------------------------------------------------------ file outcomes and the log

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
     * A file that cannot be opened is answered with the view page and 'Unable to lookup
     * Transaction...', not with an error page: the id is kept, the thirteen detail fields are
     * blank and status is 200. The response numbers go to the log, one line 'RESP:' and 'REAS:'
     * with 19 and 60 for a file that is not open, as the program's DISPLAY writes them; none is
     * on the page. A fetch that finds a record and one that finds none log no such line. The
     * conversation goes on: F4 clears and F3 transfers to the menu.
     */
    @Test
    void aFileThatCannotBeOpenedIsAnsweredWithTheViewAndItsMessage() throws Exception {
        WebClient client = browser();
        WebClient.Response empty = arriveFromTheMenu(client);
        WebClient.Response[] page = new WebClient.Response[1];
        assertEquals(List.of(), responseLinesLoggedBy(() -> {
            viewPage(fetch(client, empty, NO_SUCH_ID), NO_SUCH_ID, NOT_FOUND, null, "an id no record has");
            page[0] = showing(fetch(client, empty, RECORD_1.id()), RECORD_1, "a fetch");
        }), "a fetch or a record not found logged response numbers");

        removeTransactionFile();
        WebClient.Response[] refused = new WebClient.Response[1];
        List<String> logged = responseLinesLoggedBy(() -> refused[0] = viewPage(press(client, page[0], "ENTER"),
                RECORD_1.id(), UNABLE_TO_LOOKUP, null, "Enter with the file gone"));
        assertEquals(1, logged.size(), "lines with the response numbers in the log: " + logged);
        assertTrue(Pattern.compile("RESP:[ +]*0*19(?!\\d).*REAS:[ +]*0*60(?!\\d)").matcher(logged.get(0)).find(),
                "the log line does not carry RESP 19 and REAS 60: " + logged.get(0));
        assertFalse(refused[0].body().contains("RESP"), "a response number is on the page");
        assertFalse(refused[0].body().contains("REAS"), "a response number is on the page");

        emptyView(press(client, refused[0], "F4"), "F4 after the file error");
        assertSentTo(MENU, press(client, refused[0], "F3"), "F3 after the file error");
    }

    // ------------------------------------------------------------------ page state and structure

    /**
     * Every message is an error and the cursor is always in the id field: the empty view, a
     * transaction shown and the view after F4 have no message and no kind; 'Tran ID can NOT be
     * empty...', 'Transaction ID NOT found...', 'Invalid key pressed. Please see below...',
     * also after Clear, PA1 and PA2, and 'Unable to lookup Transaction...' are each shown as an
     * error. On every one of these pages the id field is the one field that can be typed into
     * and the only one with the cursor, no field is hidden and none is marked in error.
     */
    @Test
    void everyMessageIsAnErrorAndTheCursorIsAlwaysInTheIdField() throws Exception {
        WebClient client = browser();
        WebClient.Response empty = arriveFromTheMenu(client);
        WebClient.Response found = showing(fetch(client, empty, RECORD_1.id()), RECORD_1, "a transaction shown");

        viewPage(press(client, empty, "ENTER"), "", EMPTY_ID, null, "an empty id");
        viewPage(fetch(client, found, NO_SUCH_ID), NO_SUCH_ID, NOT_FOUND, null, "an id no record has");
        viewPage(press(client, found, "F6"), RECORD_1.id(), INVALID_KEY, null, "an invalid key");
        emptyView(press(client, found, "F4"), "F4");
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            viewPage(attention(client, found, key), "", INVALID_KEY, null, key);
        }

        removeTransactionFile();
        viewPage(press(client, found, "ENTER"), RECORD_1.id(), UNABLE_TO_LOOKUP, null, "the file gone");
    }

    /**
     * The page holds what the map holds: each of its 21 fields once and each of its literals as
     * text, on the empty view and with a transaction shown. The id field takes sixteen
     * characters and has a label a person can read. The keys with a button are those the
     * program handles and, in the group of other keys that every screen carries, keys it answers
     * with 'Invalid key pressed. Please see below...': of F1, F2 and F6 to F24 each may have its
     * button there, and none of them is required. The buttons outside that group are those the
     * program handles, each with the caption of the legend: Enter 'Fetch', F3 'Back', F4
     * 'Clear', F5 'Browse Tran.'; there is none for Clear, PA1 or PA2.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);
        MapConformance.assertPage("COTRN01C", page.body());
        MapConformance.assertPage("COTRN01C",
                showing(fetch(client, page, RECORD_1.id()), RECORD_1, "a transaction shown").body());

        String input = tag(page, "TRNIDIN");
        assertEquals("16", attribute(input, "maxlength"), "length of the id field");
        String id = attribute(input, "id");
        assertNotNull(id, "the id field has no id for a label");
        assertTrue(Pattern.compile("<label\\b[^>]*\\bfor=\"" + Pattern.quote(id) + "\"").matcher(page.body()).find(),
                "the id field has no label");
        for (String field : FIELDS) {
            assertFalse(Pattern.compile(">[^<]*\\b" + field + "\\b[^<]*<").matcher(page.body()).find(),
                    "the name " + field + " is visible text");
        }

        Matcher group = Pattern.compile("<details\\b[^>]*\\bclass=\"[^\"]*\\bother-keys\\b[^\"]*\"").matcher(page.body());
        int otherKeysFrom = group.find() ? group.start() : -1;
        int otherKeysTo = otherKeysFrom < 0 ? -1 : page.body().indexOf("</details>", otherKeysFrom);
        List<String> otherKeys = new ArrayList<>();
        Map<String, String> captions = new LinkedHashMap<>();
        Matcher button = Pattern.compile("<button\\b[^>]*\\bdata-key=\"([^\"]*)\"[^>]*>([^<]*)").matcher(page.body());
        while (button.find()) {
            if (button.start() > otherKeysFrom && button.start() < otherKeysTo) {
                otherKeys.add(button.group(1));
                continue;
            }
            captions.put(button.group(1), unescape(button.group(2)).strip());
        }
        assertEquals(List.of("ENTER", "F3", "F4", "F5"), captions.keySet().stream().sorted().toList(),
                "the keys with a button");
        assertTrue(captions.get("ENTER").endsWith("Fetch"), "caption of Enter: " + captions.get("ENTER"));
        assertTrue(captions.get("F3").endsWith("Back"), "caption of F3: " + captions.get("F3"));
        assertTrue(captions.get("F4").endsWith("Clear"), "caption of F4: " + captions.get("F4"));
        assertTrue(captions.get("F5").endsWith("Browse Tran."), "caption of F5: " + captions.get("F5"));

        List<String> answeredAsInvalid = new ArrayList<>(List.of("F1", "F2"));
        for (int number = 6; number <= 24; number++) {
            answeredAsInvalid.add("F" + number);
        }
        for (String key : otherKeys) {
            assertTrue(answeredAsInvalid.contains(key), "the group of other keys has a button for " + key);
        }
        assertEquals(otherKeys.stream().distinct().toList(), otherKeys, "a key has two buttons among the other keys");
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*=\"" + key + "\"", Pattern.CASE_INSENSITIVE).matcher(page.body())
                    .find(), "the page has a button for " + key);
        }
    }

    /**
     * What was typed and what is stored come back with their blanks and their marks. A refused
     * id with a blank in front and in lower case, ' ab-1', is in the id field again exactly so,
     * after Enter and after an invalid key. Stored text that begins with blanks is in the page
     * from its first position: the description with its two blanks, merchant name, city, source
     * and ZIP with their one. Stored text with the characters < > & " and ' is shown character
     * for character and no part of it is markup of the page.
     */
    @Test
    void whatWasTypedAndWhatIsStoredComeBackWithTheirBlanks() {
        records(data -> {
            Cotrn01cConversation.sampleFile(data);
            TransactionRecord blanks = purchase("BLANKS0000000001", "  two blanks in front", "7.00");
            blanks.setMerchantName(" Leading & Co");
            blanks.setMerchantCity(" Springfield");
            blanks.setSource(" WEB");
            blanks.setMerchantZip(" 1234");
            data.add(ScreenData.File.TRANSACT, blanks.encode());
            TransactionRecord marks = purchase("MARKS00000000001", "<b>5 & 6</b> \"quoted\" it's", "6.00");
            marks.setMerchantName("O'Brien & Sons <Ltd>");
            marks.setSource("web <x>");
            data.add(ScreenData.File.TRANSACT, marks.encode());
        });
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);

        WebClient.Response refused = viewPage(fetch(client, page, " ab-1"), " ab-1", NOT_FOUND, null, "' ab-1'");
        viewPage(press(client, refused, "F6"), " ab-1", INVALID_KEY, null, "an invalid key over ' ab-1'");
        viewPage(fetch(client, page, "txn000000000000a"), "txn000000000000a", NOT_FOUND, null, "a lower-case id");
        viewPage(fetch(client, page, "683580"), "683580", NOT_FOUND, null, "a short number");

        showing(fetch(client, page, "BLANKS0000000001"), new Details("BLANKS0000000001", "4111000000000011", "01",
                "0005", " WEB", "  two blanks in front", "+00000007.00", "2023-11-05", "2023-12-01", "800000001",
                " Leading & Co", " Springfield", " 1234"), "stored text that begins with blanks");

        WebClient.Response marked = showing(fetch(client, page, "MARKS00000000001"), new Details("MARKS00000000001",
                "4111000000000011", "01", "0005", "web <x>", "<b>5 & 6</b> \"quoted\" it's", "+00000006.00",
                "2023-11-05", "2023-12-01", "800000001", "O'Brien & Sons <Ltd>", "Seattle", "98101"),
                "stored text with marks");
        assertFalse(marked.body().contains("<b>5"), "the stored <b> is markup of the page");
        assertFalse(marked.body().contains("<Ltd>"), "the stored <Ltd> is markup of the page");
        assertFalse(marked.body().contains("<x>"), "the stored <x> is markup of the page");
    }

    // ------------------------------------------------------------------ transfers and side effects

    /**
     * F3 transfers to the calling program and F5 to the list, each with the key that was
     * pressed. On a view the menu opened, in every state (empty, a transaction shown, an id
     * typed and not sent, after a refusal), F3 redirects to the main menu, which shows itself
     * fresh, and F5 redirects to the list handing over COTRN01C as the calling program, F5 as
     * the key, no selection and no position of a list: the menu handed none. The id typed or
     * shown is in neither address.
     */
    @Test
    void f3AndF5TransferToTheCallerAndToTheListWithTheKeyPressed() {
        WebClient client = browser();
        WebClient.Response empty = arriveFromTheMenu(client);
        WebClient.Response found = showing(fetch(client, empty, RECORD_1.id()), RECORD_1, "a transaction shown");
        WebClient.Response refused = viewPage(press(client, empty, "ENTER"), "", EMPTY_ID, null, "an empty id");

        Map<String, WebClient.Response> states = new LinkedHashMap<>();
        states.put("the empty view", empty);
        states.put("a transaction shown", found);
        states.put("a refusal", refused);
        for (Map.Entry<String, WebClient.Response> state : states.entrySet()) {
            for (Map<String, String> typed : List.of(Map.<String, String>of(), Map.of("TRNIDIN", RECORD_14.id()))) {
                String when = state.getKey() + (typed.isEmpty() ? "" : " with an id typed");
                WebClient.Response toMenu = answer(client, state.getValue(), "F3", typed);
                assertSentTo(MENU, toMenu, "F3 on " + when);
                assertFalse(toMenu.location().contains(RECORD_14.id()), "the typed id is in the address");

                WebClient.Response toList = answer(client, state.getValue(), "F5", typed);
                assertTransfersToTheList(toList, "F5", null, "F5 on " + when);
                assertEquals("", handover(toList, "COTRN00C", "USER0001").get("selected"), "nothing is selected");
                assertFalse(toList.location().contains(RECORD_14.id()), "the typed id is in the address");
                assertFalse(toList.location().contains(RECORD_1.id()), "the id shown is in the address");
            }
        }

        WebClient.Response menu = followed(client, press(client, found, "F3"));
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        assertEquals("", shown(menu, "OPTION"));
        assertEquals("", shown(menu, "ERRMSG"), "the main menu has no message");
    }

    /**
     * The transfer back to the list carries its position unchanged. The list hands the view
     * the place it stands at with a selection on its second page; whatever happens on the view
     * since, another fetch, F4 or a refusal, F3 and F5 hand that same position back, with
     * COTRN01C as the calling program and the key that was pressed.
     */
    @Test
    @SuppressWarnings("unchecked")
    void theTransferBackToTheListCarriesItsPositionUnchanged() {
        WebClient client = browser();
        signOn(client, "USER0001");
        WebClient.Response second = followed(client, answerList(client, openList(client), "F8", Map.of()));
        assertEquals("00000002", shown(second, "PAGENUM"), "the list's second page");
        WebClient.Response selection = select(client, second, 4);
        Map<String, Object> handed = handover(selection, "COTRN01C", "USER0001");
        assertEquals("COTRN00C", handed.get("fromProgram"), "program handing over");
        assertEquals(RECORD_14.id(), handed.get("selected"), "the id handed over");
        Map<String, Object> position = (Map<String, Object>) handed.get("position");
        assertNotNull(position, "the list hands its position over");
        assertEquals("0000000025430891", position.get("firstKey"), "first id of the list's page");
        assertEquals(2, position.get("pageNumber"), "page number of the list");

        WebClient.Response page = showing(followed(client, selection), RECORD_14, "the selected transaction");
        assertTransfersToTheList(press(client, page, "F3"), "F3", position, "F3 right after the selection");
        assertTransfersToTheList(press(client, page, "F5"), "F5", position, "F5 right after the selection");

        WebClient.Response other = showing(fetch(client, page, RECORD_1.id()), RECORD_1, "another fetch");
        assertTransfersToTheList(press(client, other, "F3"), "F3", position, "F3 after another fetch");
        assertTransfersToTheList(press(client, other, "F5"), "F5", position, "F5 after another fetch");

        WebClient.Response cleared = emptyView(press(client, other, "F4"), "F4");
        WebClient.Response refused = viewPage(press(client, cleared, "ENTER"), "", EMPTY_ID, null, "an empty id");
        assertTransfersToTheList(press(client, refused, "F3"), "F3", position, "F3 after F4 and a refusal");
        assertTransfersToTheList(press(client, refused, "F5"), "F5", position, "F5 after F4 and a refusal");
    }

    /**
     * A view the menu opened hands the list no position, and the list's F8 shows it. On a file
     * of exactly ten, F5 on the empty view transfers to the list with no position; the list
     * shows the second to the tenth in nine rows, its tenth row empty, so it keeps no last id.
     * F7 is refused and turns paging forward on. F8 then starts behind the last record of the
     * file, where nothing can be read: 'Unable to lookup transaction...' over the same nine
     * rows, page '00000001', and paging forward is off again, so the next F8 is refused with
     * 'You are already at the bottom of the page...', the nine rows still shown.
     *
     * <p>Through a view the list opened the same keys end elsewhere: the list held the tenth as
     * its last id before the selection and gets it back, so its F8 reads on from the tenth and
     * shows an empty page with 'You have reached the bottom of the page...'.
     */
    @Test
    void f8OnTheListReachedThroughAViewTheMenuOpenedCannotLookUp() {
        records(data -> Cotrn01cConversation.fileOf(data, 10));
        Map<String, Map<String, String>> onFile = DataDump.of(dir);

        WebClient client = browser();
        WebClient.Response toList = press(client, arriveFromTheMenu(client), "F5");
        assertTransfersToTheList(toList, "F5", null, "F5 on a view the menu opened");
        WebClient.Response list = listPage(client, toList, "You have reached the bottom of the page...", 2, 10,
                "the list after F5 on a view the menu opened");
        assertEquals(new Row("0000000000000200", "11/05/23", "Transaction number 2", "+00000002.00"), row(list, 1),
                "the first row");
        assertEquals(new Row("0000000000001000", "11/05/23", "Transaction number 10", "+00000010.00"), row(list, 9),
                "the ninth row");

        WebClient.Response top = listPage(client, answerList(client, list, "F7", Map.of()),
                "You are already at the top of the page...", 2, 10, "F7 on that list");

        WebClient.Response behind = listPage(client, answerList(client, top, "F8", Map.of()),
                "Unable to lookup transaction...", 2, 10, "F8 on that list");
        assertEquals(new Row("0000000000000200", "11/05/23", "Transaction number 2", "+00000002.00"), row(behind, 1),
                "the first row after F8");
        assertEquals(new Row("0000000000001000", "11/05/23", "Transaction number 10", "+00000010.00"),
                row(behind, 9), "the ninth row after F8");
        assertEquals(Row.BLANK, row(behind, 10), "the tenth row after F8");

        listPage(client, answerList(client, behind, "F8", Map.of()),
                "You are already at the bottom of the page...", 2, 10, "F8 once more");
        assertEquals("COMEN01C", client.get(MENU).program(), "the user is still signed on");

        WebClient other = browser();
        signOn(other, "USER0001");
        WebClient.Response whole = listPage(other, openList(other), "You have reached the bottom of the page...", 1,
                10, "the list as the menu opens it");
        WebClient.Response selected = followed(other, select(other, whole, 1));
        showing(selected, purchaseShown("0000000000000100", "Transaction number 1", "+00000001.00"),
                "the first transaction selected");
        WebClient.Response back = listPage(other, press(other, selected, "F5"),
                "You have reached the bottom of the page...", 2, 10, "the list after F5 on a view the list opened");
        back = listPage(other, answerList(other, back, "F7", Map.of()), "You are already at the top of the page...",
                2, 10, "F7 on that list");
        listPage(other, answerList(other, back, "F8", Map.of()), "You have reached the bottom of the page...", 1, 0,
                "F8 on that list");

        assertEquals(onFile, DataDump.of(dir), "a data file changed");
    }

    /**
     * The view writes nothing and neither starts nor ends a session: after fetches, refusals,
     * an invalid key, Clear, F4 and the transfers to the list and to the menu every record of
     * every data file is what it was and the session cookie is the one sign-on issued; a file
     * error leaves the session as it is too, and no address carries a session id.
     */
    @Test
    void theViewChangesNoRecordAndNoSession() throws Exception {
        Map<String, Map<String, String>> before = DataDump.of(dir);
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);
        Map<String, String> cookies = new LinkedHashMap<>(client.cookies());

        page = showing(fetch(client, emptyView(client.get(VIEW), "the address opened"), RECORD_1.id()), RECORD_1, "a fetch");
        showing(fetch(client, page, RECORD_2.id()), RECORD_2, "a negative amount");
        viewPage(fetch(client, page, NO_SUCH_ID), NO_SUCH_ID, NOT_FOUND, null, "an id no record has");
        viewPage(press(client, page, "F6"), RECORD_1.id(), INVALID_KEY, null, "an invalid key");
        viewPage(attention(client, page, "CLEAR"), "", INVALID_KEY, null, "Clear");
        emptyView(press(client, page, "F4"), "F4");
        WebClient.Response toList = press(client, page, "F5");
        assertSentTo(LIST, toList, "F5");
        WebClient.Response toMenu = press(client, page, "F3");
        assertSentTo(MENU, toMenu, "F3");
        for (WebClient.Response transfer : List.of(toList, toMenu)) {
            assertFalse(transfer.location().toLowerCase().contains("jsessionid"), "a session id is in an address");
        }

        assertEquals(before, DataDump.of(dir), "a data file changed");
        assertEquals(cookies, client.cookies(), "the session changed");

        removeTransactionFile();
        viewPage(press(client, page, "ENTER"), RECORD_1.id(), UNABLE_TO_LOOKUP, null, "the file gone");
        assertEquals(cookies, client.cookies(), "the session changed with a file error");
        assertEquals("COMEN01C", client.get(MENU).program(), "the session still opens the menu");
        emptyView(client.get(VIEW), "the session still opens the view");
    }

    /**
     * An id the program showed in the field and the user emptied is received empty: after
     * 'Transaction ID NOT found...' with the id kept, and after a transaction was fetched, the
     * id field sent back with nothing in it is 'Tran ID can NOT be empty...' with the thirteen
     * detail fields blank; the old id is neither refused again nor fetched again.
     */
    @Test
    void anIdEmptiedAfterTheProgramShowedItIsReceivedEmpty() {
        WebClient client = browser();
        WebClient.Response page = arriveFromTheMenu(client);

        WebClient.Response refused = viewPage(fetch(client, page, NO_SUCH_ID), NO_SUCH_ID, NOT_FOUND, null,
                "an id no record has");
        viewPage(fetch(client, refused, ""), "", EMPTY_ID, null, "the refused id emptied");

        WebClient.Response found = showing(fetch(client, page, RECORD_1.id()), RECORD_1, "a fetch");
        viewPage(fetch(client, found, ""), "", EMPTY_ID, null, "the fetched id emptied");
        viewPage(fetch(client, found, "   "), "", EMPTY_ID, null, "the fetched id overtyped with spaces");
    }

    /**
     * Two sessions show the same transaction at the same time and neither holds it: each gets
     * the record, and it can be rewritten and deleted at once while both pages are open; the
     * next Enter of each shows the new content, then 'Transaction ID NOT found...'.
     */
    @Test
    void twoSessionsShowTheSameTransactionAndNeitherHoldsIt() throws Exception {
        WebClient first = browser();
        WebClient second = browser();
        WebClient.Response firstPage = showing(fetch(first, arriveFromTheMenu(first), RECORD_1.id()), RECORD_1,
                "the first session");
        WebClient.Response secondPage = showing(fetch(second, arriveFromTheMenuAs(second, "USER0002"), RECORD_1.id()),
                RECORD_1, "the second session");
        showing(press(first, firstPage, "ENTER"), RECORD_1, "the first session again");

        rewriteTransaction(purchase(RECORD_1.id(), "Changed while it was shown", "-1.50"));
        Details changed = purchaseShown(RECORD_1.id(), "Changed while it was shown", "-00000001.50");
        showing(press(first, firstPage, "ENTER"), changed, "the first session after the rewrite");
        showing(press(second, secondPage, "ENTER"), changed, "the second session after the rewrite");

        deleteTransaction(RECORD_1.id());
        viewPage(press(first, firstPage, "ENTER"), RECORD_1.id(), NOT_FOUND, null, "the first session after the delete");
        viewPage(press(second, secondPage, "ENTER"), RECORD_1.id(), NOT_FOUND, null, "the second session after the delete");
    }

    // ------------------------------------------------------------------ the moment of each send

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
     * The header shows the date and the time of each send, not those of the arrival: every
     * send performs POPULATE-HEADER-INFO, which takes the current date anew, and nothing of it
     * is kept between two keys. In one conversation on the view, with the clock moved between
     * the keys: the view arrives two seconds before the end of 2024 and shows 12/31/24 and
     * 23:59:58; Enter with nothing typed, five seconds later, is refused under 01/01/25 and
     * 00:00:03; the first record is fetched under 00:00:41; an invalid key in the afternoon
     * shows 13:05:09; an id no record has is refused on 7 March under 03/07/25 and 08:04:05; F4
     * a second later shows 08:04:06; Clear in the last second of 2025 shows 12/31/25 and
     * 23:59:59; the second record fetched at midnight shows 01/01/26 and 00:00:00; and with the
     * file gone the refusal of the next day's Enter shows 01/02/26 and 09:10:11. Every answer is
     * otherwise the answer of that key: its whole message, the id field, the thirteen detail
     * fields and the page state of the map.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() throws Exception {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response menu = followed(client, signOn(client, "USER0001"));
            assertEquals("12/31/24", shown(menu, "CURDATE").strip(), "date on the main menu, where the clock stands");
            assertEquals("23:59:58", shown(menu, "CURTIME").strip(), "time on the main menu, where the clock stands");
            WebClient.Response taken = takeOption(client, menu, "07");
            assertSentTo(VIEW, taken, "option 7");
            WebClient.Response page = viewPageAt(followed(client, taken), new HeaderMoment("12/31/24", "23:59:58"), "",
                    "", null, "the arrival");

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = viewPageAt(press(client, page, "ENTER"), new HeaderMoment("01/01/25", "00:00:03"), "", EMPTY_ID,
                    null, "an empty id after midnight");

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = viewPageAt(fetch(client, page, RECORD_1.id()), new HeaderMoment("01/01/25", "00:00:41"),
                    RECORD_1.id(), "", RECORD_1, "a fetch");

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = viewPageAt(press(client, page, "F6"), new HeaderMoment("01/01/25", "13:05:09"), RECORD_1.id(),
                    INVALID_KEY, null, "an invalid key in the afternoon");

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = viewPageAt(fetch(client, page, NO_SUCH_ID), new HeaderMoment("03/07/25", "08:04:05"), NO_SUCH_ID,
                    NOT_FOUND, null, "an id no record has, in March");

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            page = viewPageAt(press(client, page, "F4"), new HeaderMoment("03/07/25", "08:04:06"), "", "", null,
                    "F4 a second later");

            MovableClock.moveTo("2025-12-31T23:59:59Z");
            viewPageAt(attention(client, page, "CLEAR"), new HeaderMoment("12/31/25", "23:59:59"), "", INVALID_KEY,
                    null, "Clear in the last second of the year");

            MovableClock.moveTo("2026-01-01T00:00:00Z");
            page = viewPageAt(fetch(client, page, RECORD_2.id()), new HeaderMoment("01/01/26", "00:00:00"),
                    RECORD_2.id(), "", RECORD_2, "a fetch at midnight");

            removeTransactionFile();
            MovableClock.moveTo("2026-01-02T09:10:11Z");
            viewPageAt(press(client, page, "ENTER"), new HeaderMoment("01/02/26", "09:10:11"), RECORD_2.id(),
                    UNABLE_TO_LOOKUP, null, "the file gone, the next day");
        }
    }
}
