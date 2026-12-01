package carddemo.screens.cousr00c;

import static carddemo.screens.cousr00c.Cousr00cConversation.ALREADY_AT_BOTTOM;
import static carddemo.screens.cousr00c.Cousr00cConversation.ALREADY_AT_TOP;
import static carddemo.screens.cousr00c.Cousr00cConversation.FIRST_PAGE;
import static carddemo.screens.cousr00c.Cousr00cConversation.INVALID_KEY;
import static carddemo.screens.cousr00c.Cousr00cConversation.INVALID_SELECTION;
import static carddemo.screens.cousr00c.Cousr00cConversation.LOOKUP_FAILED;
import static carddemo.screens.cousr00c.Cousr00cConversation.NOTHING_FROM_HERE;
import static carddemo.screens.cousr00c.Cousr00cConversation.NO_MESSAGE;
import static carddemo.screens.cousr00c.Cousr00cConversation.REACHED_BOTTOM;
import static carddemo.screens.cousr00c.Cousr00cConversation.REACHED_TOP;
import static carddemo.screens.cousr00c.Cousr00cConversation.SAMPLE_USERS;
import static carddemo.screens.cousr00c.Cousr00cConversation.SECOND_PAGE;
import static carddemo.screens.cousr00c.Cousr00cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.cousr00c.Cousr00cConversation.emptyPage;
import static carddemo.screens.cousr00c.Cousr00cConversation.listOf;
import static carddemo.screens.cousr00c.Cousr00cConversation.page;
import static carddemo.screens.cousr00c.Cousr00cConversation.people;
import static carddemo.screens.cousr00c.Cousr00cConversation.personOf;
import static carddemo.screens.cousr00c.Cousr00cConversation.sel;
import static carddemo.screens.cousr00c.Cousr00cConversation.user;
import static carddemo.screens.cousr00c.Cousr00cConversation.users;
import static carddemo.screens.cousr00c.Cousr00cConversation.usersOnFile;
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
import carddemo.screens.cousr00c.Cousr00cConversation.Person;
import carddemo.screens.cousr00c.Cousr00cConversation.Shown;
import carddemo.web.HostileInput;
import carddemo.web.data.Browse;
import carddemo.web.data.DataFiles;
import carddemo.web.data.UserRepository;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.ListPosition;
import carddemo.web.navigation.Navigation;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.yaml.snakeyaml.Yaml;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * What the list of users (COUSR00C) must do as a web page and a terminal never shows: which
 * requests reach it at all, what a request brings back of the page it answers, against which
 * rows a selection is resolved, what is made of input a browser can send and a terminal
 * cannot, the cursor and the kind of each message, what the end of a task that found no record
 * leaves of the session, the line a file error leaves in the log, and the answers of the paths
 * that are held to the program's source. Expected texts and states
 * are those of the COBOL program and of map COUSR0A.
 */
class Cousr00cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");
    private static final String LIST = ScreenCatalog.get().url("COUSR00C");

    private static final String ENTER_USER_ID = "Please enter User ID ...";

    /** The 48 fields of map COUSR0A that are ASKIP: nothing can be typed into them in any state. */
    private static final List<String> PROTECTED_FIELDS = protectedFields();

    /** The eleven fields that can be typed into: the search id and the selection field of each row. */
    private static final List<String> INPUT_FIELDS = inputFields();

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the test left it on purpose, before the list was asked anything more. */
    private static Map<String, Map<String, String>> recordsOnFile;

    private static List<String> protectedFields() {
        List<String> fields = new ArrayList<>(List.of(
                "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENUM", "ERRMSG"));
        for (int row = 1; row <= 10; row++) {
            String nn = String.format("%02d", row);
            fields.addAll(List.of("USRID" + nn, "FNAME" + nn, "LNAME" + nn, "UTYPE" + nn));
        }
        return fields;
    }

    private static List<String> inputFields() {
        List<String> fields = new ArrayList<>(List.of("USRIDIN"));
        for (int row = 1; row <= 10; row++) {
            fields.add(sel(row));
        }
        return fields;
    }

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cousr00c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        seed(usersOnFile(23));
        app = WebApp.start(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
    }

    /** Every test starts with ADMIN001 and USER0001 to USER0022 on file: three pages of the list. */
    @BeforeEach
    void twentyThreeUsersOnFile() {
        seed(usersOnFile(23));
    }

    /**
     * The list writes nothing (COUSR00C has no WRITE, REWRITE or DELETE and no queue): whatever
     * a test sent, every record of every data file is what the test itself left there.
     */
    @AfterEach
    void noRecordChanged() {
        assertNoRecordChanged("at the end of the test");
    }

    /** Writes the six data files anew. */
    private static void seed(Consumer<ScreenData> records) {
        ScreenData data = new ScreenData(dir);
        records.accept(data);
        data.write();
        recordsOnFile = filesNow();
    }

    /** Changes the user file from under the running application, as another conversation would. */
    private static void behindTheList(Runnable change) {
        assertNoRecordChanged("before the file was changed behind the list");
        change.run();
        recordsOnFile = filesNow();
    }

    private static void assertNoRecordChanged(String when) {
        assertEquals(recordsOnFile, filesNow(), "a data file changed " + when);
    }

    /**
     * Every record of every data file as it is now. A user file with an unreadable block has no
     * records to list; it is then held byte for byte instead, with the other files.
     */
    private static Map<String, Map<String, String>> filesNow() {
        try {
            return DataDump.of(dir);
        } catch (IllegalStateException unreadable) {
            Map<String, Map<String, String>> bytes = new LinkedHashMap<>();
            for (ScreenData.File file : ScreenData.File.values()) {
                try {
                    bytes.put(file.name(), Map.of("", HexFormat.of().formatHex(Files.readAllBytes(file.in(dir)))));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
            return bytes;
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

    private static boolean hasFocus(String tag) {
        return Pattern.compile("(?<![\\w-])autofocus\\b").matcher(tag).find();
    }

    /** Whether an opening tag carries an attribute by that name, with or without a value. */
    private static boolean has(String tag, String name) {
        return Pattern.compile("\\s" + name + "(?=[\\s=>/])").matcher(tag).find();
    }

    private static boolean isInput(String tag) {
        return tag.toLowerCase().matches("(?s)<(input|select|textarea)\\b.*");
    }

    /** Whether a field is kept from sight: an element that is hidden, or an input that is hidden or shows no characters. */
    private static boolean isHidden(String tag) {
        String type = attribute(tag, "type");
        return has(tag, "hidden") || "hidden".equalsIgnoreCase(type) || "password".equalsIgnoreCase(type);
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

    /** The state a page carries for the server, which the browser brings back untouched. */
    private static String stateOf(WebClient.Response page) {
        String state = inputs(page).getOrDefault("state", "");
        assertFalse(state.isEmpty(), "the page carries no state to send back");
        return state;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    private static String plainText(WebClient.Response page) {
        Matcher m = Pattern.compile("<\\w+\\b[^>]*data-plain-text[^>]*>([^<]*)").matcher(page.body());
        return m.find() ? unescape(m.group(1)).strip() : null;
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

    // ------------------------------------------------------------------ what the application hands over

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what a transfer really hands over.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> unsealed(String sealed) {
        String text = partOfTheApplication(PageSeal.class).open(sealed).orElse(null);
        assertNotNull(text, "the value was not sealed by this application: " + sealed);
        return (Map<String, Object>) new Yaml().load(text);
    }

    /** A part of the running application, for what a browser cannot see or do from outside. */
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
     * Asserts a transfer as the communication area of the original describes it: the address of
     * the target program, the user the session belongs to, COUSR00C as the program handing over,
     * the key of the task, the id of the selected row or none, and no account or card.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsOver(WebClient.Response answer, String toProgram, String userId, String key,
            String selected) {
        assertTrue(answer.isRedirect(), "no transfer to " + toProgram + " (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url(toProgram), path(answer.location()), "address of " + toProgram);
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals(toProgram, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COUSR00C", handover.get("fromProgram"), "program handing over");
        assertEquals(key, handover.get("key"), "key of the task");
        assertEquals("", handover.get("accountId"), "no account is handed over");
        assertEquals("", handover.get("cardNumber"), "no card is handed over");
        if (selected != null) {
            assertEquals(selected, String.valueOf(handover.get("selected")).stripTrailing(), "id of the selected row");
        }
        assertNoRecordChanged("when the list transferred to " + toProgram);
    }

    /** The transfer of a selection U or u: to the update screen, by Enter, with the id the row showed. */
    private static void assertSelectsForUpdate(WebClient.Response answer, String selected) {
        assertHandsOver(answer, "COUSR02C", "ADMIN001", "ENTER", selected);
    }

    /** The transfer of a selection D or d: to the delete screen, by Enter, with the id the row showed. */
    private static void assertSelectsForDelete(WebClient.Response answer, String selected) {
        assertHandsOver(answer, "COUSR03C", "ADMIN001", "ENTER", selected);
    }

    /**
     * Asserts the answer to a request that no signed-on session sent: the transfer to the
     * sign-on program that the list makes when it is started with no communication area, from
     * COUSR00C, with the key of the request and nobody as the user.
     */
    private static void assertSentToSignOn(WebClient.Response answer, String key, String what) {
        assertTrue(answer.isRedirect() && SIGN_ON.equals(path(answer.location())),
                what + " is not sent to the sign-on screen (status " + answer.status() + ", to " + answer.location() + ")");
        assertHandsOver(answer, "COSGN00C", "", key, "");
    }

    /**
     * Asserts the refusal of a session that is not an administrator's: sent to the main menu,
     * which is shown as an arrival with no message, and the user is still signed on.
     */
    private static void assertSentToTheMainMenu(WebClient client, WebClient.Response answer, String what) {
        assertTrue(answer.isRedirect() && MAIN_MENU.equals(path(answer.location())),
                what + " is not sent to the main menu (status " + answer.status() + ", to " + answer.location() + ")");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), what);
        assertEquals("COMEN01C", page.program(), what + ": the main menu is shown");
        assertEquals("", shown(page, "ERRMSG"), what + ": the main menu has no message");
        for (String id : List.of("ADMIN001", "USER0002", "USER0009")) {
            assertFalse(page.body().contains(id), what + ": the answer names the user " + id);
        }
        WebClient.Response again = client.get(MAIN_MENU);
        assertTrue(again.status() == 200 && "COMEN01C".equals(again.program()), what + ": the user is no longer signed on");
    }

    /** The menu for administrators as an arrival shows it, after the transfer the list made with F3. */
    private static void assertLeavesForTheAdminMenu(WebClient client, WebClient.Response answer) {
        assertHandsOver(answer, "COADM01C", "ADMIN001", "F3", null);
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COADM01C", page.program(), "the menu for administrators is shown");
        assertEquals("CA00", shown(page, "TRNNAME"));
        assertEquals("", shown(page, "OPTION"), "the menu has nothing in OPTION");
        assertEquals("", shown(page, "ERRMSG"), "the menu has no message");
    }

    /**
     * The last page of a conversation whose browse found no record at its start: the answer is
     * that page itself, with status 200 and no redirect in its place, as the send before the
     * end of the task left it.
     */
    private static WebClient.Response lastPage(WebClient client, WebClient.Response answer, Shown expected,
            String message) {
        assertEquals(200, answer.status(), "the page of the ended task is the answer itself");
        return listPage(client, answer, expected, message);
    }

    /**
     * Asserts that the conversation ended with the page just shown, as the original's task ends
     * with no next transaction and no communication area: the session is signed on nowhere any
     * more. Every key sent from that page, and from any other page of the list the browser
     * still holds, is handed to the sign-on program as a start with that key; nothing is
     * searched, paged or selected and F3 shows no menu; the list and the menu for
     * administrators asked for by their addresses lead to sign-on as well. No record changed.
     */
    private static void assertTheConversationIsOver(WebClient client, WebClient.Response... kept) {
        for (WebClient.Response page : kept) {
            assertSentToSignOn(press(client, page, "F8"), "F8", "F8 after the conversation ended");
            assertSentToSignOn(press(client, page, "F7"), "F7", "F7 after the conversation ended");
            assertSentToSignOn(press(client, page, "F3"), "F3", "F3 after the conversation ended");
            assertSentToSignOn(press(client, page, "F5"), "F5", "F5 after the conversation ended");
            assertSentToSignOn(answer(client, page, "ENTER", Map.of("USRIDIN", "USER0001", sel(1), "D")), "ENTER",
                    "Enter with a search id and a selection after the conversation ended");
        }
        assertSentToSignOn(client.get(LIST), "ENTER", "the list asked for after the conversation ended");
        WebClient.Response menu = client.get(ADMIN_MENU);
        assertTrue(menu.isRedirect() && SIGN_ON.equals(path(menu.location())),
                "the menu for administrators opens after the conversation ended (status " + menu.status() + ")");
        assertNoRecordChanged("after the conversation ended");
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

    /** Signs an administrator on and takes option 1 of the menu; the answer is the transfer to the list, not followed. */
    private static WebClient.Response takeOptionOne(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(ADMIN_MENU, path(taken.location()), userId + " is sent to the menu for administrators");
        WebClient.Response menu = followed(client, taken);
        assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "01", "key", "ENTER"));
        WebClient.Response transfer = client.send("POST", ADMIN_MENU, WebClient.encode(form));
        assertTrue(transfer.isRedirect() && LIST.equals(path(transfer.location())),
                "option 1 does not transfer to the list (status " + transfer.status() + ", to " + transfer.location() + ")");
        return transfer;
    }

    /** Signs ADMIN001 on, takes option 1 and follows the transfer: the first page of 23 users as it arrives. */
    private static WebClient.Response arriveOnTheList(WebClient client) {
        return listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", FIRST_PAGE), NO_MESSAGE);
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
        return answer(client, page, key, Map.of());
    }

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and the page's state, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        return client.send("POST", LIST, WebClient.encode(Map.of("state", stateOf(page), "key", key)));
    }

    /**
     * The page of the list an answer leads to, as every send of the list looks: CU00 and
     * COUSR00C in the header with the titles, the date and the time, the page number, the
     * search id, the ten rows with the id, names and type of the user each shows or nothing,
     * the ten selection fields and the whole message. Fails when the answer is another page.
     *
     * <p>The program moves nothing to an attribute of the map and places the cursor in the
     * search id before every send, so every page also has the state of {@link
     * #assertPageState}. And the program writes nothing: no record of any data file has changed
     * when the page is shown.
     */
    private static WebClient.Response listPage(WebClient client, WebClient.Response answer, Shown expected,
            String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COUSR00C", page.program(), "the list is shown");
        assertEquals("CU00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
        String state = "'" + message + "' on page '" + expected.pageNumber() + "'";
        assertEquals(expected.pageNumber(), shown(page, "PAGENUM"), state + ": page number");
        assertEquals(expected.searchId(), shown(page, "USRIDIN"), state + ": search id");
        for (int row = 1; row <= 10; row++) {
            String id = row <= expected.rows().size() ? expected.rows().get(row - 1) : "";
            Person p = id.isEmpty() ? new Person("", "", "", "") : personOf(id);
            String nn = String.format("%02d", row);
            assertEquals(p.id(), shown(page, "USRID" + nn), state + ": user id of row " + row);
            assertEquals(p.firstName(), shown(page, "FNAME" + nn), state + ": first name of row " + row);
            assertEquals(p.lastName(), shown(page, "LNAME" + nn), state + ": last name of row " + row);
            assertEquals(p.type().strip(), shown(page, "UTYPE" + nn), state + ": type of row " + row);
            assertEquals(expected.selections().getOrDefault(row, ""), shown(page, sel(row)),
                    state + ": selection field of row " + row);
        }
        assertEquals(message, shown(page, "ERRMSG"), state + ": message line");
        assertPageState(page, message, state);
        assertNoRecordChanged("when the list answered " + state);
        return page;
    }

    /**
     * The state of a page of the list, which is that of map COUSR0A in every answer: each of the
     * 59 fields on the page once; the search id and the ten selection fields inputs that can be
     * typed into, shown and not marked in error (ATTRB=(FSET,NORM,UNPROT)); the header, the page
     * number, the forty fields of the rows and the message line protected and shown (ASKIP, none
     * DRK); the cursor in the search id and nowhere else (-1 is moved to USRIDINL before every
     * send and to no other length). The message line is bright red by the map and the program
     * moves no color, so each of the eight messages is an error; an empty line has no kind.
     */
    private static void assertPageState(WebClient.Response page, String message, String state) {
        List<String> all = new ArrayList<>(PROTECTED_FIELDS);
        all.addAll(INPUT_FIELDS);
        assertEquals(59, all.size());
        for (String field : all) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
        }
        for (String field : INPUT_FIELDS) {
            String input = tag(page, field);
            assertTrue(isInput(input), state + ": " + field + " is no input");
            assertFalse(has(input, "readonly") || has(input, "disabled"), state + ": " + field + " cannot be typed into");
            assertFalse(isHidden(input), state + ": " + field + " is hidden");
            assertNull(attribute(input, "aria-invalid"), state + ": " + field + " is marked in error");
            assertEquals(field.equals("USRIDIN"), hasFocus(input), state + ": cursor in " + field);
        }
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(isHidden(shownAs), state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
        }
        assertEquals(message.isEmpty() ? null : "error", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                state + ": kind of the message");
    }

    private static boolean opensTheList(WebClient client) {
        WebClient.Response page = client.get(LIST);
        return page.status() == 200 && "COUSR00C".equals(page.program());
    }

    // ------------------------------------------------------------------ which requests reach the list

    /**
     * The list needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen as the
     * program started with no communication area transfers there, from COUSR00C with the key of
     * the request, and runs nothing of the list: the search id and the D it carries search and
     * select nothing, and the sign-on screen asks for the user id.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, LIST, "USRIDIN=USER0003&SEL0001=D&key=ENTER")
                    : client.send(method, LIST + "?USRIDIN=USER0003&SEL0001=D&key=ENTER", null);

            assertSentToSignOn(answer, "ENTER", method + " with no session");
            WebClient.Response page = followed(client, answer);
            assertEquals(200, page.status(), method);
            assertEquals("COSGN00C", page.program(), method + ": the sign-on screen is shown");
            assertEquals(ENTER_USER_ID, shown(page, "ERRMSG"), method + ": the sign-on screen asks for the user id");
            assertFalse(page.body().contains("USER0003"), method + ": the answer shows a user of the file");
            assertFalse(opensTheList(client), method + " opened the list");
        }
    }

    /**
     * Each key sent with no session is answered by the sign-on program for that key, as when the
     * list's transaction is started with it: Enter with 'Please enter User ID ...'; F7, F8, F5,
     * Clear, PA1 and PA2 with the sign-on screen's 'Invalid key pressed. Please see below...',
     * so F7 and F8 do not page and no message of the list is shown. Clear, PA1 and PA2 are
     * handed over as a key that is neither Enter nor a function key. Nobody is signed on, and
     * the administrator who signs on there arrives on the menu, not on the list.
     */
    @Test
    void aKeySentWithoutASessionIsAnsweredBySignOnForThatKey() {
        for (String key : List.of("ENTER", "F7", "F8", "F5", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", LIST, "key=" + key);

            if (key.startsWith("F") || key.equals("ENTER")) {
                assertSentToSignOn(answer, key.startsWith("F") || key.equals("ENTER") ? key : "UNKNOWN", key + " with no session");
            } else {
                assertSentToSignOn(answer, key, key + " with no session");
            }
            WebClient.Response page = followed(client, answer);
            assertEquals("COSGN00C", page.program(), key + ": the sign-on screen is shown");
            assertEquals("CC00", shown(page, "TRNNAME"), key);
            assertEquals(key.equals("ENTER") ? ENTER_USER_ID : INVALID_KEY, shown(page, "ERRMSG"), key + ": message");
            assertEquals("", shown(page, "USERID"), key + ": the user id is empty");
            assertFalse(opensTheList(client), key + " signed somebody on");

            WebClient.Response taken = signOn(client, "ADMIN001");
            assertEquals(ADMIN_MENU, path(taken.location()), key + ": a sign-on leads to the menu, not to the list");
        }
    }

    /**
     * The list's transaction started with F3 and nobody signed on: the transfer to the sign-on
     * program is made before the key is looked at, so F3 does not lead to the menu for
     * administrators; the sign-on program answers the F3 of the task with the text 'Thank you
     * for using CardDemo application...' on a page that is no screen. No list, no menu and no
     * sign-on screen is shown, nobody is signed on, and the user file is not read.
     */
    @Test
    void theListStartedWithF3AndNobodySignedOnEndsOnTheSignOffText() {
        WebClient client = browser();

        WebClient.Response answer = client.send("POST", LIST, "key=F3");

        assertSentToSignOn(answer, "F3", "F3 with no session");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals(SIGN_OFF_TEXT, plainText(page), "the sign-off text");
        assertNull(page.program(), "a screen is shown with the sign-off text");
        assertFalse(page.body().contains("data-field=\"USRIDIN\""), "the list is shown");
        assertFalse(page.body().contains("data-field=\"OPTION\""), "a menu is shown");
        assertFalse(page.body().contains("ADMIN001"), "a user of the file is shown");
        assertFalse(opensTheList(client), "F3 with no session signed somebody on");
        assertTrue(client.get(ADMIN_MENU).isRedirect(), "the menu for administrators opens with nobody signed on");

        removeUserFileBehindTheList();
        WebClient other = browser();
        WebClient.Response withoutTheFile = followed(other, other.send("POST", LIST, "key=F3"));
        assertEquals(SIGN_OFF_TEXT, plainText(withoutTheFile), "the answer does not depend on the user file");
    }

    /**
     * A session nobody signed on in is no signed-on session, and neither is one that was ended:
     * having opened the sign-on screen does not open the list, and a page of the list kept from
     * a session that F3 on the menu has ended pages nowhere.
     */
    @Test
    void aSessionNobodySignedOnInOrThatWasEndedDoesNotOpenTheList() {
        WebClient client = browser();
        client.get(SIGN_ON);
        assertSentToSignOn(client.get(LIST), "ENTER", "GET in a session nobody signed on in");
        assertSentToSignOn(client.send("POST", LIST, "SEL0001=D&key=ENTER"), "ENTER", "POST in such a session");

        WebClient administrator = browser();
        WebClient.Response kept = arriveOnTheList(administrator);
        WebClient.Response menu = followed(administrator, press(administrator, kept, "F3"));
        Map<String, String> form = inputs(menu);
        form.put("key", "F3");
        WebClient.Response left = administrator.send("POST", ADMIN_MENU, WebClient.encode(form));
        assertTrue(left.isRedirect() && SIGN_ON.equals(path(left.location())), "F3 on the menu does not leave for sign-on");
        followed(administrator, left);

        assertSentToSignOn(press(administrator, kept, "F8"), "F8", "the kept page sent with F8 after the session ended");
        assertSentToSignOn(answer(administrator, kept, "ENTER", Map.of(sel(2), "D")), "ENTER",
                "the kept page sent with a selection after the session ended");
    }

    /**
     * The list is for administrators only, whatever the method: a regular user's session that
     * asks for it by GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the main menu,
     * where the sign-on program puts such a user. Nothing of the list runs: no user id or name
     * is in the answer, D against the first row reaches no delete screen. The same request from
     * an administrator's page is the list's.
     */
    @Test
    void aRegularUsersSessionIsSentToTheMainMenuByEveryMethod() {
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, LIST, "SEL0001=D&key=ENTER")
                    : client.send(method, LIST + "?SEL0001=D&key=ENTER", null);

            assertSentToTheMainMenu(client, answer, method + " by a regular user");
            assertFalse(opensTheList(client), method + " opened the list for a regular user");
        }

        WebClient administrator = browser();
        WebClient.Response page = arriveOnTheList(administrator);
        assertSelectsForDelete(answer(administrator, page, "ENTER", Map.of(sel(1), "D")), "ADMIN001");
    }

    /**
     * A user whose stored type is neither 'A' nor 'U' is no administrator either: for the types
     * 'X', a space and a lower-case 'a' the sign-on leads to the main menu, and the list asked
     * for by GET or sent a selection by POST leads there again, also with the state of an
     * administrator's page of the list.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedLikeARegularUser() {
        seed(data -> {
            usersOnFile(23).accept(data);
            data.add(ScreenData.File.USRSEC, user("TYPEX001", "Xavier", "Other", "X"));
            data.add(ScreenData.File.USRSEC, user("TYPEBLNK", "Blanche", "Other", " "));
            data.add(ScreenData.File.USRSEC, user("TYPELOWA", "Lowell", "Other", "a"));
        });
        WebClient administrator = browser();
        WebClient.Response transfer = takeOptionOne(administrator, "ADMIN001");
        WebClient.Response ofAnAdministrator = followed(administrator, transfer);
        assertEquals("COUSR00C", ofAnAdministrator.program(), "the administrator's list");

        for (String userId : List.of("TYPEX001", "TYPEBLNK", "TYPELOWA")) {
            WebClient client = browser();
            assertEquals(MAIN_MENU, path(signOn(client, userId).location()), userId + " is sent to the main menu");

            assertSentToTheMainMenu(client, client.get(LIST), "GET by " + userId);
            assertSentToTheMainMenu(client, client.send("POST", LIST, "SEL0001=D&key=ENTER"), "POST by " + userId);
            assertSentToTheMainMenu(client, client.send("POST", LIST, WebClient.encode(
                    Map.of(sel(1), "D", "key", "ENTER", "state", stateOf(ofAnAdministrator)))),
                    "POST by " + userId + " with an administrator's page");
            assertFalse(opensTheList(client), userId + " opened the list");
        }
        assertTrue(opensTheList(administrator), "the administrator's session no longer opens the list");
    }

    /**
     * The session without a user id that Account View starts when it is used with nobody signed
     * on belongs to a regular user: the list asked for from it leads to the main menu.
     */
    @Test
    void theSessionWithoutAUserIdIsRefusedLikeARegularUser() {
        WebClient client = browser();
        WebClient.Response handed = client.send("POST", ScreenCatalog.get().url("COACTVWC"), "key=F3");
        assertTrue(handed.isRedirect() && MAIN_MENU.equals(path(handed.location())),
                "Account View started with F3 does not hand over to the main menu (status " + handed.status() + ")");
        followed(client, handed);

        assertSentToTheMainMenu(client, client.get(LIST), "GET with no user id");
        assertSentToTheMainMenu(client, client.send("POST", LIST, "SEL0001=D&key=ENTER"), "POST with no user id");
    }

    /**
     * A page of the list kept from an administrator's session selects nobody and pages nowhere
     * once a regular user has signed on in the same browser: sent back with a selection, with
     * F8 or with F3 it leads to the main menu.
     */
    @Test
    void aPageKeptFromAnAdministratorIsRefusedOnceARegularUserHasSignedOn() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheList(client);
        assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

        assertSentToTheMainMenu(client, answer(client, kept, "ENTER", Map.of(sel(2), "D")), "the kept page with a selection");
        assertSentToTheMainMenu(client, press(client, kept, "F8"), "the kept page with F8");
        assertSentToTheMainMenu(client, press(client, kept, "F3"), "the kept page with F3");
        assertFalse(opensTheList(client), "the regular user opened the list");
    }

    // ------------------------------------------------------------------ arrivals

    /**
     * An administrator's session that opens the list by its address arrives as from the menu:
     * page 1 from the first user, nothing selected, no search id, the message of the listing.
     * A reload on page 2 shows page 1; parameters in the address search nothing, select nobody
     * and do not page.
     */
    @Test
    void openingTheListByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        listPage(client, client.get(LIST), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, client.get(LIST + "?USRIDIN=USER0003&key=ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, client.get(LIST + "?SEL0001=D&key=ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, client.get(LIST + "?key=F8"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, client.get(LIST + "?key=F3"), page("00000001", FIRST_PAGE), NO_MESSAGE);

        seed(people(SAMPLE_USERS));
        listPage(client, client.get(LIST), page("00000001", SAMPLE_USERS), REACHED_BOTTOM);
    }

    /**
     * A request that brings back no page of the list is an arrival, whatever it carries: with
     * F8 it shows page 1 and skips no user, with F7 it shows no top-of-list message, with F3 it
     * does not leave, with a search id it does not search and with a selection it selects
     * nobody. The same for a state that was altered and for the state of a page of another
     * screen.
     */
    @Test
    void aRequestThatBringsBackNoPageOfTheListIsAnArrival() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        for (String sent : List.of("key=F8", "key=F7", "key=F3", "key=ENTER", "key=F5", "key=CLEAR",
                "USRIDIN=USER0003&key=ENTER", "SEL0002=D&USRID02=USER0001&key=ENTER", "")) {
            listPage(client, client.send("POST", LIST, sent), page("00000001", FIRST_PAGE), NO_MESSAGE);
        }

        String state = stateOf(second);
        char last = state.charAt(state.length() - 1);
        String altered = state.substring(0, state.length() - 1) + (last == 'A' ? 'B' : 'A');
        listPage(client, client.send("POST", LIST, WebClient.encode(Map.of("state", altered, "key", "F8"))),
                page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, client.send("POST", LIST, WebClient.encode(Map.of("state", "", "key", "F8"))),
                page("00000001", FIRST_PAGE), NO_MESSAGE);

        String ofTheMenu = stateOf(client.get(ADMIN_MENU));
        listPage(client, client.send("POST", LIST, WebClient.encode(Map.of("state", ofTheMenu, "key", "F8"))),
                page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * The state of another administrator's page of the list is no page of one's own: sent with
     * F8 by ADMIN002, the second page ADMIN001 was shown leads to no third page; ADMIN002
     * arrives on page 1.
     */
    @Test
    void thePageOfAnotherAdministratorIsAnArrival() {
        seed(data -> {
            usersOnFile(23).accept(data);
            data.add(ScreenData.File.USRSEC, user("ADMIN002"));
        });
        List<String> firstPage = new ArrayList<>(List.of("ADMIN001", "ADMIN002"));
        firstPage.addAll(users(1, 8));
        WebClient one = browser();
        WebClient.Response first = listPage(one, takeOptionOne(one, "ADMIN001"), page("00000001", firstPage), NO_MESSAGE);
        WebClient.Response second = listPage(one, press(one, first, "F8"), page("00000002", users(9, 18)), NO_MESSAGE);
        WebClient two = browser();
        listPage(two, takeOptionOne(two, "ADMIN002"), page("00000001", firstPage), NO_MESSAGE);

        listPage(two, two.send("POST", LIST, WebClient.encode(Map.of("state", stateOf(second), "key", "F8"))),
                page("00000001", firstPage), NO_MESSAGE);
        listPage(two, two.send("POST", LIST, WebClient.encode(
                Map.of("state", stateOf(second), "key", "ENTER", sel(1), "D"))), page("00000001", firstPage), NO_MESSAGE);

        listPage(one, press(one, second, "F8"), page("00000003", users(19, 22)), REACHED_BOTTOM);
    }

    // ------------------------------------------------------------------ the position travels with the page

    /**
     * What the list keeps between two keys travels with the page: paging works from the page
     * that was sent, not from the page last served. With page 2 open in one tab and page 1 in
     * another, F8 from page 1 shows page 2, F8 from page 2 then page 3, F7 from page 2 page 1;
     * the same F8 sent twice from page 1 shows page 2 both times, and a search in one tab does
     * not move the other.
     */
    @Test
    void pagingWorksFromThePageThatWasSent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM);
        listPage(client, press(client, second, "F7"), page("00000001", FIRST_PAGE), REACHED_TOP);
        listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0015")), page("00000001", users(15, 22)),
                REACHED_BOTTOM);
        listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM);
        listPage(client, press(client, first, "F7"), page("00000001", FIRST_PAGE), ALREADY_AT_TOP);
    }

    /**
     * The answers that list nothing show the rows and the page number of the page that was
     * sent, whatever was served since: with page 3 served last, an invalid key sent from page 2
     * shows page 2 again, and so does F7 sent from page 1 with its already-at-the-top message.
     */
    @Test
    void theRowsShownAgainAreThoseOfThePageThatWasSent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        WebClient.Response third = listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);

        listPage(client, answer(client, second, "F5", Map.of("USRIDIN", "USER0003", sel(4), "U")),
                page("00000002", SECOND_PAGE).search("USER0003").selected(4, "U"), INVALID_KEY);
        listPage(client, answer(client, first, "F7", Map.of("USRIDIN", "USER0002", sel(4), "D")),
                page("00000001", FIRST_PAGE).search("USER0002").selected(4, "D"), ALREADY_AT_TOP);
        listPage(client, answer(client, third, "F8", Map.of("USRIDIN", "USER0002", sel(2), "U")),
                page("00000003", users(20, 22)).search("USER0002").selected(2, "U"), ALREADY_AT_BOTTOM);
    }

    // ------------------------------------------------------------------ selections

    /**
     * A selection transfers with the id the row showed and the list as the program handing
     * over: U and u to the update screen, D and d to the delete screen, each by Enter, for the
     * signed-on administrator, with no account and no card. The first marked row decides, and a
     * search id sent along is not looked at.
     */
    @Test
    void aSelectionTransfersWithTheIdTheRowShowed() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(1), "U")), "ADMIN001");
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(6), "u")), "USER0005");
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(10), "D")), "USER0009");
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(7), "d")), "USER0006");
        assertSelectsForUpdate(answer(client, second, "ENTER", Map.of(sel(3), "U")), "USER0012");

        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(2), "D", sel(7), "U")), "USER0001");
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(1), "U", sel(10), "D")), "ADMIN001");
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(2), "U", "USRIDIN", "USER0015")), "USER0001");
    }

    /**
     * A selection is resolved against the rows of the page that was sent: the id is the one
     * that page showed in the row, not a value sent for the row's protected id field, not the
     * user who is in that place of the file by now, and not the row of a page served since.
     */
    @Test
    void aSelectionIsResolvedAgainstTheRowsOfThePageThatWasSent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(2), "U", "USRID02", "USER0015")), "USER0001");
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(3), "D", "USRID03", "ADMIN001", "USRID01", "")),
                "USER0002");

        listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(3), "D")), "USER0002");

        behindTheList(() -> {
            Cousr00cConversation.deleteUsers(dir, List.of("USER0001"));
            Cousr00cConversation.addUser(dir, "AAAA0001");
        });
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(2), "U")), "USER0001");
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(1), "D")), "ADMIN001");
    }

    /**
     * A character beside a row that showed no user selects nobody, although an id is sent for
     * the row's protected field: on a list of three users U in row 5 with USRID05 sent as
     * ADMIN001 leaves the list as it is, with the U still in its field and no refusal.
     */
    @Test
    void aSelectionBesideARowThatShowedNoUserSelectsNobody() {
        seed(usersOnFile(3));
        WebClient client = browser();
        WebClient.Response page = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", listOf(3)),
                REACHED_BOTTOM);

        listPage(client, answer(client, page, "ENTER", Map.of(sel(5), "U", "USRID05", "ADMIN001")),
                page("00000001", listOf(3)).selected(5, "U"), REACHED_BOTTOM);
        listPage(client, answer(client, page, "ENTER", Map.of(sel(10), "D", "USRID10", "USER0001")),
                page("00000001", listOf(3)).selected(10, "D"), REACHED_BOTTOM);
        listPage(client, answer(client, page, "ENTER", Map.of(sel(4), "X", "USRID04", "USER0002")),
                page("00000001", listOf(3)).selected(4, "X"), REACHED_BOTTOM);
    }

    /**
     * Any other character against a row that showed a user is refused with 'Invalid selection.
     * Valid values are U and D': the first page is listed again from the search id or the first
     * user, the character stays in its field, the cursor is in the search id and no field is
     * marked in error. On a file that ends within the page the bottom-of-list message replaces
     * the refusal.
     */
    @Test
    void anyOtherCharacterIsRefusedAndTheListReadAgain() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        for (String character : List.of("X", "S", "A", "1", "?", "*", "/", "Y", "x")) {
            listPage(client, answer(client, first, "ENTER", Map.of(sel(3), character)),
                    page("00000001", FIRST_PAGE).selected(3, character), INVALID_SELECTION);
        }
        listPage(client, answer(client, second, "ENTER", Map.of(sel(4), "X")),
                page("00000001", FIRST_PAGE).selected(4, "X"), INVALID_SELECTION);
        listPage(client, answer(client, first, "ENTER", Map.of(sel(1), "X", sel(2), "U")),
                page("00000001", FIRST_PAGE).selected(1, "X").selected(2, "U"), INVALID_SELECTION);
        listPage(client, answer(client, first, "ENTER", Map.of(sel(2), "X", "USRIDIN", "USER0005")),
                page("00000001", users(5, 14)).selected(2, "X"), INVALID_SELECTION);

        seed(usersOnFile(10));
        WebClient.Response onePage = listPage(client, client.get(LIST), page("00000001", FIRST_PAGE), REACHED_BOTTOM);
        listPage(client, answer(client, onePage, "ENTER", Map.of(sel(1), "X")),
                page("00000001", FIRST_PAGE).selected(1, "X"), REACHED_BOTTOM);
    }

    // ------------------------------------------------------------------ what the fields may bring back

    /**
     * A search id or a selection field that comes back empty, or does not come back at all, is
     * a field with nothing in it, whatever the page showed in it: a search id an invalid key had
     * left in the field, emptied before Enter, starts the list at the first user and not at
     * that id; a refused character emptied before Enter is no selection and gets no refusal.
     */
    @Test
    void aFieldEmptiedAfterThePageShowedContentInItHoldsNothing() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        WebClient.Response kept = listPage(client, answer(client, first, "F5", Map.of("USRIDIN", "USER0003")),
                page("00000001", FIRST_PAGE).search("USER0003"), INVALID_KEY);
        listPage(client, press(client, kept, "ENTER"), page("00000001", users(3, 12)), NO_MESSAGE);
        listPage(client, answer(client, kept, "ENTER", Map.of("USRIDIN", "")), page("00000001", FIRST_PAGE), NO_MESSAGE);
        Map<String, String> withoutTheSearchId = inputs(kept);
        withoutTheSearchId.remove("USRIDIN");
        withoutTheSearchId.put("key", "ENTER");
        listPage(client, client.send("POST", LIST, WebClient.encode(withoutTheSearchId)), page("00000001", FIRST_PAGE),
                NO_MESSAGE);

        WebClient.Response refused = listPage(client, answer(client, first, "ENTER", Map.of(sel(3), "X")),
                page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);
        listPage(client, press(client, refused, "ENTER"), page("00000001", FIRST_PAGE).selected(3, "X"), INVALID_SELECTION);
        listPage(client, answer(client, refused, "ENTER", Map.of(sel(3), "")), page("00000001", FIRST_PAGE), NO_MESSAGE);
        Map<String, String> withoutTheSelection = inputs(refused);
        withoutTheSelection.remove(sel(3));
        withoutTheSelection.put("key", "ENTER");
        listPage(client, client.send("POST", LIST, WebClient.encode(withoutTheSelection)), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
    }

    /**
     * Spaces are no search id and no selection: eight spaces, one space and a search id of
     * spaces with a selection field of one space each list from the first user with no
     * message; a search id with a leading space is a key lower than every id on file.
     */
    @Test
    void spacesAreNeitherASearchIdNorASelection() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response searched = listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0005")),
                page("00000001", users(5, 14)), NO_MESSAGE);

        for (String spaces : List.of("        ", " ", "   ")) {
            listPage(client, answer(client, searched, "ENTER", Map.of("USRIDIN", spaces)), page("00000001", FIRST_PAGE),
                    NO_MESSAGE);
        }
        listPage(client, answer(client, searched, "ENTER", Map.of(sel(2), " ", sel(9), " ")), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
        listPage(client, answer(client, searched, "ENTER", Map.of("USRIDIN", " USER003")), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
    }

    /**
     * A value longer than its field is cut to the field: a search id of nine characters is its
     * first eight, a selection of two characters its first, so 'UD' selects for update and a
     * space followed by U is no selection.
     */
    @Test
    void aValueLongerThanItsFieldIsCutToTheField() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER00031")), page("00000001", users(3, 12)),
                NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0015" + "9".repeat(4000))),
                page("00000001", users(15, 22)), REACHED_BOTTOM);
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(2), "UD")), "USER0001");
        assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(2), "DU")), "USER0001");
        listPage(client, answer(client, first, "ENTER", Map.of(sel(2), " U")), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of(sel(2), "XU")),
                page("00000001", FIRST_PAGE).selected(2, "X"), INVALID_SELECTION);
    }

    /**
     * Only the search id and the selection fields are taken from a page that comes back: a
     * changed value sent for each of the 48 protected fields is ignored, and the answers that
     * show the rows and the page number again show what the page really held, with their own
     * message.
     */
    @Test
    void aChangedValueForEveryProtectedFieldIsIgnored() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        Map<String, String> changed = new LinkedHashMap<>();
        for (String field : PROTECTED_FIELDS) {
            changed.put(field, field.startsWith("UTYPE") ? "Z" : field.equals("PAGENUM") ? "00000009" : "CHANGED");
            assertFalse(changed.get(field).equals(shown(second, field)), field + " already shows the changed value");
        }
        assertEquals(48, changed.size());

        listPage(client, answer(client, second, "F5", changed), page("00000002", SECOND_PAGE), INVALID_KEY);
        listPage(client, answer(client, first, "F7", changed), page("00000001", FIRST_PAGE), ALREADY_AT_TOP);
        listPage(client, answer(client, second, "F8", changed), page("00000003", users(20, 22)), REACHED_BOTTOM);
        listPage(client, answer(client, second, "F7", changed), page("00000001", FIRST_PAGE), REACHED_TOP);
        listPage(client, answer(client, second, "ENTER", changed), page("00000001", FIRST_PAGE), NO_MESSAGE);
        Map<String, String> withASelection = new LinkedHashMap<>(changed);
        withASelection.put(sel(4), "U");
        assertSelectsForUpdate(answer(client, second, "ENTER", withASelection), "USER0013");
    }

    // ------------------------------------------------------------------ keys

    /**
     * F3 transfers to the menu for administrators from every state, with the list as the
     * program handing over, and looks at nothing that was typed: from page 1, from page 2 with
     * a selection and a search id, and after a message. The menu is shown anew and the session
     * is the same one, still the administrator's.
     */
    @Test
    void f3TransfersToTheMenuForAdministratorsAndKeepsTheSession() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        Map.Entry<String, String> session = session(client);
        assertNotNull(session, "the browser holds no session");

        assertLeavesForTheAdminMenu(client, press(client, first, "F3"));
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        assertLeavesForTheAdminMenu(client, answer(client, second, "F3", Map.of(sel(2), "D", "USRIDIN", "USER0005")));
        WebClient.Response afterAMessage = listPage(client, press(client, second, "F5"), page("00000002", SECOND_PAGE),
                INVALID_KEY);
        assertLeavesForTheAdminMenu(client, press(client, afterAMessage, "F3"));

        assertEquals(session, session(client), "a request to the list changed the session");
        assertTrue(opensTheList(client), "the administrator is no longer signed on");
    }

    /**
     * Every function key but F3, F7 and F8 is an invalid key on a page of the list, and so is
     * a key that is missing, blank or unknown: 'Invalid key pressed. Please see below...' on the
     * page as it was sent, with what was typed.
     */
    @Test
    void everyOtherKeyAndAMissingOrUnknownKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        Map<String, String> typed = Map.of("USRIDIN", "USER0003", sel(4), "U");
        Shown expected = page("00000002", SECOND_PAGE).search("USER0003").selected(4, "U");

        for (int key = 1; key <= 24; key++) {
            if (key == 3 || key == 7 || key == 8) {
                continue;
            }
            listPage(client, answer(client, second, "F" + key, typed), expected, INVALID_KEY);
        }
        for (String key : List.of("", " ", "F0", "F25", "F99", "PF5", "enter", "f8", "ESC", "<script>")) {
            listPage(client, answer(client, second, key, typed), expected, INVALID_KEY);
        }
        listPage(client, answer(client, second, null, typed), expected, INVALID_KEY);
    }

    /**
     * Clear, PA1 and PA2 have no button; sent as a terminal sends them, the key and no field of
     * the screen, each is answered with the invalid-key message on a page that shows no row, no
     * page number, no search id and no selection. The position is untouched: F8 from that page
     * shows page 3, F7 page 1, and Enter page 1 from the first user.
     */
    @Test
    void clearPa1AndPa2EmptyThePageAndKeepThePosition() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(second.body()).find(),
                    "the page has a button for " + key);

            WebClient.Response emptied = listPage(client, keyAlone(client, second, key), emptyPage(""), INVALID_KEY);

            listPage(client, press(client, emptied, "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM);
            listPage(client, press(client, emptied, "F7"), page("00000001", FIRST_PAGE), REACHED_TOP);
            listPage(client, press(client, emptied, "ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
            listPage(client, press(client, emptied, "F5"), emptyPage(""), INVALID_KEY);
        }

        WebClient.Response third = listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);
        WebClient.Response emptied = listPage(client, keyAlone(client, third, "CLEAR"), emptyPage(""), INVALID_KEY);
        listPage(client, press(client, emptied, "F8"), emptyPage(""), ALREADY_AT_BOTTOM);
    }

    // ------------------------------------------------------------------ messages, cursor, structure

    /**
     * Each of the eight messages of the list is shown in the map's bright red: the message
     * line carries the kind of an error with every one of them and no kind when it is empty;
     * the cursor is in the search id on every page, after a refused selection too, and no field
     * is marked in error.
     */
    @Test
    void everyMessageIsAnErrorAndTheCursorStaysInTheSearchId() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        listPage(client, press(client, first, "F5"), page("00000001", FIRST_PAGE), INVALID_KEY);
        listPage(client, answer(client, first, "ENTER", Map.of(sel(1), "X")),
                page("00000001", FIRST_PAGE).selected(1, "X"), INVALID_SELECTION);
        listPage(client, press(client, first, "F7"), page("00000001", FIRST_PAGE), ALREADY_AT_TOP);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        WebClient.Response third = listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);
        listPage(client, press(client, third, "F8"), page("00000003", users(20, 22)), ALREADY_AT_BOTTOM);
        listPage(client, press(client, second, "F7"), page("00000001", FIRST_PAGE), REACHED_TOP);

        removeUserFileBehindTheList();
        listPage(client, press(client, second, "F8"), page("00000002", SECOND_PAGE), LOOKUP_FAILED);

        seed(usersOnFile(23));
        lastPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ")),
                page("00000001", FIRST_PAGE).search("ZZZZZZZZ"), NOTHING_FROM_HERE);
    }

    /**
     * Every page of the list carries the 59 fields of map COUSR0A once, the empty rows
     * included, and every literal of the map as text; the search id and the ten selection
     * fields are the only inputs, each with a label a person can read and room for eight
     * characters and for one; nothing is a password field; there is a button for Enter, F3, F7
     * and F8, the keys the program handles.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        seed(usersOnFile(3));
        WebClient client = browser();
        WebClient.Response page = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", listOf(3)),
                REACHED_BOTTOM);
        MapConformance.assertPage("COUSR00C", page.body());

        assertFalse(page.body().contains("type=\"password\""), "the list has no hidden field");
        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "List Users", "Page:", "Search User ID:", "Sel",
                "User ID", "First Name", "Last Name", "Type",
                "Type 'U' to Update or 'D' to Delete a User from the list",
                "ENTER=Continue F3=Back F7=Backward F8=Forward")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        for (String key : List.of("ENTER", "F3", "F7", "F8")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
        for (String field : INPUT_FIELDS) {
            String input = tag(page, field);
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                    .matcher(page.body());
            assertTrue(label.find(), field + " has no label");
            assertFalse(label.group(1).isBlank(), field + " has an empty label");
            assertFalse(label.group(1).contains(field) || label.group(1).contains("SEL00"),
                    field + " is labeled with its map name");
            assertEquals(field.equals("USRIDIN") ? "8" : "1", attribute(input, "maxlength"), "room in " + field);
        }
    }

    /**
     * The password read with each record is written nowhere into a page: with every user given
     * a password of its own, no element, hidden input, attribute or state of the pages of the
     * list contains any of them, on arrival, after paging, after a search and after each kind
     * of message.
     */
    @Test
    void noPageOfTheListContainsAPassword() {
        seed(data -> {
            data.add(ScreenData.File.USRSEC, user("ADMIN001", "MARGARET", "GOLD", "PASSWORD", "A"));
            for (String id : users(1, 22)) {
                Person p = personOf(id);
                data.add(ScreenData.File.USRSEC, user(id, p.firstName(), p.lastName(), "S3CR" + id.substring(4), "U"));
            }
            Cousr00cConversation.otherFiles(data);
        });
        WebClient client = browser();
        List<WebClient.Response> pages = new ArrayList<>();
        WebClient.Response first = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
        pages.add(first);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        pages.add(second);
        pages.add(listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM));
        pages.add(listPage(client, press(client, second, "F7"), page("00000001", FIRST_PAGE), REACHED_TOP));
        pages.add(listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0004")),
                page("00000001", users(4, 13)), NO_MESSAGE));
        pages.add(listPage(client, answer(client, first, "ENTER", Map.of(sel(2), "X")),
                page("00000001", FIRST_PAGE).selected(2, "X"), INVALID_SELECTION));
        pages.add(listPage(client, press(client, second, "F5"), page("00000002", SECOND_PAGE), INVALID_KEY));

        for (WebClient.Response page : pages) {
            assertFalse(page.body().contains("S3CR"), "a page of the list contains a user's password");
            assertFalse(page.body().contains("PASSWORD"), "a page of the list contains the administrator's password");
        }
    }

    // ------------------------------------------------------------------ robustness

    /**
     * No input makes the list answer with a server error: every key with every kind of text in
     * every field of a page of the list, also the protected ones, gets a page of the
     * application.
     */
    @Test
    void hostileAnswersToAPageOfTheListGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COUSR00C", LIST,
                HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", LIST));
    }

    /**
     * Characters a terminal cannot send are data: in a selection field an accented letter, a
     * character outside Latin-1 and a control character are each a refused character; in the
     * search id they are a key no user has, answered with a page of the list whether a user
     * follows that key or none does. Unknown parameters are ignored, and a page sent twice is
     * answered the same twice.
     */
    @Test
    void charactersATerminalCannotSendUnknownParametersAndARepeatedSubmit() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        for (String character : List.of("\u00e9", "\u65e5", "\u0007")) {
            WebClient.Response page = followed(client, answer(client, first, "ENTER", Map.of(sel(3), character)));
            assertEquals(200, page.status());
            assertEquals("COUSR00C", page.program(), "the list is shown");
            assertEquals(INVALID_SELECTION, shown(page, "ERRMSG"), "a character no terminal sends is a refused selection");
            assertEquals("ADMIN001", shown(page, "USRID01"));
            assertEquals("00000001", shown(page, "PAGENUM"));
        }
        for (String id : List.of("USER\u00e9001", "\u65e5\u672c\u8a9e", "US\u0007R0001", "\u20ac")) {
            WebClient other = browser();
            WebClient.Response page = answer(other, arriveOnTheList(other), "ENTER", Map.of("USRIDIN", id));
            assertEquals(200, page.status(), "search id " + id);
            assertEquals("COUSR00C", page.program(), "the list is shown for search id " + id);
            assertPageState(page, shown(page, "ERRMSG"), "search id " + id);
        }

        listPage(client, answer(client, first, "F8", Map.of("NOSUCHFIELD", "x", "SEL0011", "D", "OPTION", "01")),
                page("00000002", SECOND_PAGE), NO_MESSAGE);
        for (int time = 1; time <= 2; time++) {
            listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0015")), page("00000001", users(15, 22)),
                    REACHED_BOTTOM);
            assertSelectsForDelete(answer(client, first, "ENTER", Map.of(sel(5), "D")), "USER0004");
        }
    }

    // ------------------------------------------------------------------ the file, changed or gone

    /**
     * Every file outcome the program handles reaches the user as its message on a page of the
     * list, status 200: with the user file not available the list arrives with 'Unable to
     * lookup User...' on an empty page with no page number, and Enter, F8 and F7 from a page
     * shown before answer the same over that page, a typed search id kept; the message carries
     * no response number. F7 after such an Enter says already at the top, because the page
     * number the program keeps is 0 by then.
     */
    @Test
    void anUnavailableUserFileIsAnsweredWithItsMessageOnTheList() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        removeUserFileBehindTheList();

        listPage(client, client.get(LIST), emptyPage(""), LOOKUP_FAILED);
        Map<String, String> typed = Map.of("USRIDIN", "USER0003");
        WebClient.Response afterEnter = listPage(client, answer(client, second, "ENTER", typed),
                page("00000002", SECOND_PAGE).search("USER0003"), LOOKUP_FAILED);
        listPage(client, answer(client, second, "F8", typed), page("00000002", SECOND_PAGE).search("USER0003"),
                LOOKUP_FAILED);
        listPage(client, answer(client, second, "F7", typed), page("00000002", SECOND_PAGE).search("USER0003"),
                LOOKUP_FAILED);
        listPage(client, press(client, afterEnter, "F7"), page("00000002", SECOND_PAGE).search("USER0003"), ALREADY_AT_TOP);

        seed(usersOnFile(23));
        listPage(client, press(client, afterEnter, "ENTER"), page("00000001", users(3, 12)), NO_MESSAGE);
        listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM);
    }

    /**
     * An empty user file: the start of the browse finds no record and the list arrives with
     * 'You are at the top of the page...', no row, an empty search id and no page number at
     * all, as the page sent with the message. The answer is that page with status 200, and the
     * conversation ends with it. After signing on again the list shows what the file holds
     * then.
     */
    @Test
    void anEmptyUserFileShowsTheTopMessageAndEndsTheConversation() {
        WebClient client = browser();
        WebClient.Response transfer = takeOptionOne(client, "ADMIN001");
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, listOf(23)));

        WebClient.Response arrived = client.get(transfer.location().substring(transfer.location().indexOf(LIST)));
        WebClient.Response page = lastPage(client, arrived, emptyPage(""), NOTHING_FROM_HERE);

        assertTheConversationIsOver(client, page);
        seed(usersOnFile(23));
        arriveOnTheList(client);
    }

    /**
     * Enter on a page of the list after the file was emptied: the same message over the page
     * that was sent, its ten rows and its page number, and the conversation ends.
     */
    @Test
    void enterOnAFileEmptiedMeanwhileShowsTheTopMessageOverThePageSent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, listOf(23)));

        WebClient.Response page = lastPage(client, press(client, second, "ENTER"), page("00000002", SECOND_PAGE),
                NOTHING_FROM_HERE);

        assertTheConversationIsOver(client, page, first);
    }

    /**
     * A search id higher than every user id: the start of the browse finds no record. The
     * message is 'You are at the top of the page...' over the page that was sent: the users it
     * showed, its page number and the search id still in its field, not 00000000 and not a
     * blank search id. The answer is that page with status 200, and the conversation ends with
     * it: every key sent from it or from another page of the list the browser holds leads to
     * sign-on, nothing is paged or selected, and the administrator reaches the list again by
     * signing on again.
     */
    @Test
    void aSearchIdAboveEveryUserShowsTheTopMessageAndEndsTheConversation() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        Map.Entry<String, String> session = session(client);

        WebClient.Response beyond = lastPage(client, answer(client, second, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ")),
                page("00000002", SECOND_PAGE).search("ZZZZZZZZ"), NOTHING_FROM_HERE);

        assertTheConversationIsOver(client, beyond, first, second);
        WebClient old = browser();
        old.cookies().put(session.getKey(), session.getValue());
        assertSentToSignOn(old.get(LIST), "ENTER", "the cookie of the ended session");
        arriveOnTheList(client);
    }

    /**
     * The same answer for a search id just above the last user, and with a refused selection
     * sent in the same Enter: the message of the start replaces 'Invalid selection. Valid
     * values are U and D', and the X stays in its field.
     */
    @Test
    void aSearchIdAboveEveryUserWithARefusedSelectionShowsTheTopMessage() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response page = lastPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0023")),
                page("00000001", FIRST_PAGE).search("USER0023"), NOTHING_FROM_HERE);
        assertTheConversationIsOver(client, page);

        WebClient other = browser();
        WebClient.Response own = arriveOnTheList(other);
        WebClient.Response refused = lastPage(other,
                answer(other, own, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ", sel(1), "X")),
                page("00000001", FIRST_PAGE).search("ZZZZZZZZ").selected(1, "X"), NOTHING_FROM_HERE);
        assertTheConversationIsOver(other, refused);
    }

    /**
     * F8 when the last user shown and every user behind it are gone: the browse cannot start,
     * the read that should drop the last row fails, and the list says 'Unable to lookup User...'
     * over the rows and the page number of the page sent, a typed search id still in its field
     * because the listing never blanks it. The conversation ends with that page.
     */
    @Test
    void f8WhenTheLastUserShownAndAllBehindItAreGone() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, users(19, 22)));

        WebClient.Response failed = lastPage(client, answer(client, second, "F8", Map.of("USRIDIN", "USER0003")),
                page("00000002", SECOND_PAGE).search("USER0003"), LOOKUP_FAILED);

        assertTheConversationIsOver(client, failed, first);
        arriveOnTheList(client);
    }

    /**
     * F7 when the first user shown and every user behind it are gone: the browse cannot start
     * and the read backward fails: 'Unable to lookup User...' over the three rows of page 3 as
     * the page showed them, the page number unchanged and a typed search id kept. The
     * conversation ends with that page.
     */
    @Test
    void f7WhenTheFirstUserShownAndAllBehindItAreGone() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        WebClient.Response third = listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, users(20, 22)));

        WebClient.Response failed = lastPage(client, answer(client, third, "F7", Map.of("USRIDIN", "USER0003")),
                page("00000003", users(20, 22)).search("USER0003"), LOOKUP_FAILED);

        assertTheConversationIsOver(client, failed, second);
        arriveOnTheList(client);
    }

    /**
     * F7 when the first user shown is gone but later users exist: the browse starts on the
     * next higher user, and a read backward directly after a start on a key no record has
     * finds nothing: 'Unable to lookup User...' over the rows of page 2 as the page showed
     * them, USER0010 included, with page number 00000002. F7 again answers the same, Enter
     * lists page 1, and F8 from page 1 shows the users behind USER0009 as they are now.
     */
    @Test
    void f7WhenTheFirstUserShownIsGoneCannotLookUp() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, List.of("USER0010")));

        WebClient.Response failed = listPage(client, press(client, second, "F7"), page("00000002", SECOND_PAGE),
                LOOKUP_FAILED);

        listPage(client, press(client, failed, "F7"), page("00000002", SECOND_PAGE), LOOKUP_FAILED);
        listPage(client, press(client, failed, "ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, press(client, first, "F8"), page("00000002", users(11, 20)), NO_MESSAGE);
    }

    /**
     * Users that vanished between two requests give the answers of the program, never an error
     * page: fewer than ten users before the first row leave the top rows empty with the
     * top-of-list message and the page number unchanged; the last user shown gone makes F8 skip
     * the user behind it; every user behind the last one gone gives an empty page 1 with the
     * bottom-of-list message.
     */
    @Test
    void usersThatVanishedBetweenTwoRequestsGiveTheAnswersOfTheProgram() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);

        behindTheList(() -> Cousr00cConversation.deleteUsers(dir,
                List.of("ADMIN001", "USER0001", "USER0002", "USER0003", "USER0004")));
        listPage(client, press(client, second, "F7"),
                page("00000002", List.of("", "", "", "", "", "USER0005", "USER0006", "USER0007", "USER0008", "USER0009")),
                REACHED_TOP);

        seed(usersOnFile(23));
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, List.of("USER0009")));
        listPage(client, press(client, first, "F8"), page("00000002", users(11, 20)), NO_MESSAGE);

        seed(usersOnFile(23));
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, users(10, 22)));
        listPage(client, press(client, first, "F8"), emptyPage("00000001"), REACHED_BOTTOM);
    }

    /**
     * F7 at the top, then F8, on a list shorter than a page. No tenth row was ever filled, so
     * F8 starts the browse behind the last record, and the read that should drop the last row
     * shown, coming directly after such a start, finds no record: 'Unable to lookup User...',
     * not 'You have reached the bottom of the page...'. The three rows stay, the page number
     * stays 00000001, a typed search id is blanked and a typed selection stays; the listing
     * turned paging forward off, so F8 again says already at the bottom; F7 and F8 once more
     * give the same answer, and Enter lists the three users with the bottom-of-list message.
     * The same when the file was emptied in between.
     */
    @Test
    void f7AtTheTopThenF8OnAShortListCannotLookUp() {
        seed(usersOnFile(3));
        WebClient client = browser();
        WebClient.Response arrived = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", listOf(3)),
                REACHED_BOTTOM);
        WebClient.Response top = listPage(client, press(client, arrived, "F7"), page("00000001", listOf(3)), ALREADY_AT_TOP);

        WebClient.Response failed = listPage(client, press(client, top, "F8"), page("00000001", listOf(3)), LOOKUP_FAILED);
        listPage(client, answer(client, top, "F8", Map.of("USRIDIN", "USER0001", sel(5), "U")),
                page("00000001", listOf(3)).selected(5, "U"), LOOKUP_FAILED);

        listPage(client, press(client, failed, "F8"), page("00000001", listOf(3)), ALREADY_AT_BOTTOM);
        WebClient.Response topAgain = listPage(client, press(client, failed, "F7"), page("00000001", listOf(3)),
                ALREADY_AT_TOP);
        listPage(client, press(client, topAgain, "F8"), page("00000001", listOf(3)), LOOKUP_FAILED);
        listPage(client, press(client, failed, "ENTER"), page("00000001", listOf(3)), REACHED_BOTTOM);

        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, listOf(3)));
        listPage(client, press(client, top, "F8"), page("00000001", listOf(3)), LOOKUP_FAILED);
    }

    /**
     * The same read after an arrival that could not read the file: no last id was kept, and
     * with the file readable again F7 then F8 start behind the last record and find nothing to
     * drop: 'Unable to lookup User...' over ten empty rows, with the page number 00000000 that
     * the arrival left and this listing is the first to show.
     */
    @Test
    void f7ThenF8AfterAnArrivalThatCouldNotReadTheFileShowsPageNumberZero() {
        WebClient client = browser();
        WebClient.Response transfer = takeOptionOne(client, "ADMIN001");
        removeUserFileBehindTheList();
        WebClient.Response arrived = listPage(client, transfer, emptyPage(""), LOOKUP_FAILED);
        seed(usersOnFile(23));

        WebClient.Response top = listPage(client, press(client, arrived, "F7"), emptyPage(""), ALREADY_AT_TOP);
        WebClient.Response failed = listPage(client, press(client, top, "F8"), emptyPage("00000000"), LOOKUP_FAILED);

        listPage(client, press(client, failed, "F8"), emptyPage("00000000"), ALREADY_AT_BOTTOM);
        listPage(client, press(client, failed, "ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * A file whose ids mix lower-case letters, upper-case letters and digits is listed in the
     * key sequence of the original's file, in which lower-case letters come first, upper-case
     * letters next and digits last: user0001, then ADMIN001 to ADMIN005 and USER0001 to
     * USER0005, then 12345678. The search id is compared in that sequence and as typed: user0001
     * starts the list at that user and is not taken for USER0001; 12345678 is the last user; a
     * single upper-case Z is below every digit and above every letter; a 9 is above every id
     * and finds no record. Paging forward and back follows the same sequence.
     */
    @Test
    void aFileMixingLowerCaseUpperCaseAndDigitsIsListedInTheSequenceOfTheOriginalsFile() {
        List<String> inSequence = new ArrayList<>(List.of("user0001"));
        inSequence.addAll(SAMPLE_USERS);
        inSequence.add("12345678");
        seed(people(inSequence));
        List<String> firstPage = inSequence.subList(0, 10);
        List<String> secondPage = inSequence.subList(10, 12);
        assertEquals(List.of("USER0005", "12345678"), secondPage);
        WebClient client = browser();

        WebClient.Response first = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", firstPage),
                NO_MESSAGE);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", secondPage),
                REACHED_BOTTOM);
        listPage(client, press(client, second, "F7"), page("00000001", firstPage), REACHED_TOP);

        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "user0001")), page("00000001", firstPage),
                NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "u")), page("00000001", firstPage), NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "user0002")), page("00000001", inSequence.subList(1, 11)),
                NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0001")), page("00000001", inSequence.subList(6, 12)),
                REACHED_BOTTOM);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "A")), page("00000001", inSequence.subList(1, 11)),
                NO_MESSAGE);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "12345678")), page("00000001", List.of("12345678")),
                REACHED_BOTTOM);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "Z")), page("00000001", List.of("12345678")),
                REACHED_BOTTOM);
        listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "1")), page("00000001", List.of("12345678")),
                REACHED_BOTTOM);
        assertSelectsForUpdate(answer(client, first, "ENTER", Map.of(sel(1), "U")), "user0001");
        assertSelectsForDelete(answer(client, second, "ENTER", Map.of(sel(2), "D")), "12345678");

        lastPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "9")), page("00000001", firstPage).search("9"),
                NOTHING_FROM_HERE);
    }

    /**
     * A character an answer left in a selection field, sent back empty or not sent back, is no
     * selection, in each of the ten rows: an X refused in the row and a D kept by an invalid
     * key are each gone when the field comes back empty, and the list is read again with no
     * message and no transfer; a space in the field does the same; sent back untouched, the D
     * selects the user of that row for delete and the X is refused again.
     */
    @Test
    void aKeptSelectionSentBackEmptyIsNoSelectionInAnyRow() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        for (int row = 1; row <= 10; row++) {
            WebClient.Response refused = listPage(client, answer(client, first, "ENTER", Map.of(sel(row), "X")),
                    page("00000001", FIRST_PAGE).selected(row, "X"), INVALID_SELECTION);
            listPage(client, press(client, refused, "ENTER"), page("00000001", FIRST_PAGE).selected(row, "X"),
                    INVALID_SELECTION);
            listPage(client, answer(client, refused, "ENTER", Map.of(sel(row), "")), page("00000001", FIRST_PAGE), NO_MESSAGE);
            listPage(client, answer(client, refused, "ENTER", Map.of(sel(row), " ")), page("00000001", FIRST_PAGE),
                    NO_MESSAGE);
            Map<String, String> withoutTheField = inputs(refused);
            withoutTheField.remove(sel(row));
            withoutTheField.put("key", "ENTER");
            listPage(client, client.send("POST", LIST, WebClient.encode(withoutTheField)), page("00000001", FIRST_PAGE),
                    NO_MESSAGE);

            WebClient.Response kept = listPage(client, answer(client, first, "F5", Map.of(sel(row), "D")),
                    page("00000001", FIRST_PAGE).selected(row, "D"), INVALID_KEY);
            assertSelectsForDelete(press(client, kept, "ENTER"), FIRST_PAGE.get(row - 1));
            listPage(client, answer(client, kept, "ENTER", Map.of(sel(row), "")), page("00000001", FIRST_PAGE), NO_MESSAGE);
            listPage(client, answer(client, kept, "ENTER", Map.of(sel(row), " ")), page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ a read that fails right behind the start

    /**
     * Sends a request and makes the block of USER0042 to USER0083 unreadable between the first
     * file request of its answer and the second: the start of the browse finds the file whole,
     * and every read behind it finds the block damaged. No file state a test can prepare does
     * that, because the start of a browse reads the record it starts on; so the damage is done
     * from inside, in the turn the application's own exclusion of file requests gives to
     * whoever waits between two requests. A file request is held back first, the answer queues
     * its start behind it, the damage queues behind the start, and the reads of the answer
     * queue behind the damage.
     *
     * <p>What the files must hold when the answer comes is taken while the answer cannot go on:
     * the six files are read in the turn of the damage, once before it and once behind it and
     * the change counter. Neither image depends on what the answer did afterward, so the
     * caller can hold the start of the browse to the first and the failed read to the second.
     */
    private static DamagedBehindTheStart answeredWithTheFileDamagedBehindTheStart(Supplier<WebClient.Response> request) {
        assertNoRecordChanged("before the file was damaged behind the start of a browse");
        DataFiles files = partOfTheApplication(DataFiles.class);
        ReentrantLock exclusion;
        try {
            Field held = DataFiles.class.getDeclaredField("exclusion");
            held.setAccessible(true);
            exclusion = (ReentrantLock) held.get(files);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the data files no longer take turns through 'exclusion'", e);
        }
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        byte[][] intact = new byte[1][];
        List<Map<String, Map<String, String>>> behindTheStart = new ArrayList<>();
        List<Map<String, Map<String, String>>> behindTheDamage = new ArrayList<>();
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> files.unitOfWork(unit -> {
            held.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return null;
        }));
        try {
            assertTrue(held.await(10, TimeUnit.SECONDS), "the file requests could not be held back");
            CompletableFuture<WebClient.Response> answer = CompletableFuture.supplyAsync(request);
            waitFor(() -> exclusion.getQueueLength() >= 1, "the answer made no file request");
            CompletableFuture<Void> damage = CompletableFuture.runAsync(() -> files.unitOfWork(unit -> {
                behindTheStart.add(filesNow());
                intact[0] = Cousr00cConversation.damageUsers(dir, "USER0042", "USER0083");
                letOpenFilesSeeTheChange();
                behindTheDamage.add(filesNow());
                return null;
            }));
            waitFor(() -> exclusion.getQueueLength() >= 2, "the damage did not queue behind the start of the browse");
            release.countDown();
            WebClient.Response answered = answer.get(30, TimeUnit.SECONDS);
            damage.get(30, TimeUnit.SECONDS);
            holder.get(30, TimeUnit.SECONDS);
            return new DamagedBehindTheStart(answered, intact[0], behindTheStart.get(0), behindTheDamage.get(0));
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            throw new IllegalStateException("the request was not answered", e);
        } finally {
            release.countDown();
        }
    }

    /**
     * A request answered with the user file damaged behind the start of its browse.
     *
     * @param answer the answer to the request
     * @param intact the bytes of the user file before the damage, to be put back
     * @param filesBeforeTheDamage every data file when the browse had started and nothing was damaged yet
     * @param filesBehindTheDamage every data file with the damage done and no read of the answer made yet
     */
    private record DamagedBehindTheStart(WebClient.Response answer, byte[] intact,
            Map<String, Map<String, String>> filesBeforeTheDamage, Map<String, Map<String, String>> filesBehindTheDamage) {}

    private static void waitFor(BooleanSupplier reached, String otherwise) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        while (!reached.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < deadline, otherwise);
            Thread.sleep(5);
        }
    }

    /**
     * Advances the change counter in the header of the user file, so that a browse that has
     * the file open reads its blocks anew instead of the copies it holds.
     */
    private static void letOpenFilesSeeTheChange() {
        Path file = ScreenData.File.USRSEC.in(dir);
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
     * Enter whose browse starts normally and whose first read of the fill fails: the start
     * finds USER0042, the rows are cleared, and the read of that same user fails. All ten rows
     * are empty, not those of the page that was sent; the page number is the 00000000 the Enter
     * set, because no row was filled to raise it; the search id is blank; the message is
     * 'Unable to lookup User...', written to the log with its response numbers once. The
     * listing turned paging forward off: F8 from that page says already at the bottom and F7
     * already at the top, each over the empty rows and 00000000; with the file readable again
     * Enter lists page 1. No byte of the files is changed by any of it: the files are what the
     * test seeded when the browse has started, and from the damage on they are, at the failed
     * answer and at each key after it, the image taken with the damage before the answer could
     * read.
     */
    @Test
    void enterWhoseFirstReadFailsBehindANormalStartShowsAnEmptyPageNumberedZero() {
        seed(usersOnFile(121));
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        Map<String, Map<String, String>> seeded = recordsOnFile;
        DamagedBehindTheStart[] damaged = new DamagedBehindTheStart[1];
        try {
            List<String> logged = responseLinesLoggedBy(() -> damaged[0] = answeredWithTheFileDamagedBehindTheStart(
                    () -> answer(client, second, "ENTER", Map.of("USRIDIN", "USER0042"))));
            assertNotNull(damaged[0].intact(), "the file was not damaged behind the start of the browse");
            assertEquals(seeded, damaged[0].filesBeforeTheDamage(), "a data file changed when the browse started");
            assertFalse(seeded.equals(damaged[0].filesBehindTheDamage()), "the damage left the user file as it was");
            recordsOnFile = damaged[0].filesBehindTheDamage();
            assertNoRecordChanged("when the first read behind the start of the browse failed");

            WebClient.Response failed = listPage(client, damaged[0].answer(), emptyPage("00000000"), LOOKUP_FAILED);
            assertOneResponseLine(logged, 17, 120, "the first read of the fill behind a normal start");

            listPage(client, press(client, failed, "F8"), emptyPage("00000000"), ALREADY_AT_BOTTOM);
            listPage(client, press(client, failed, "F7"), emptyPage("00000000"), ALREADY_AT_TOP);
            listPage(client, press(client, failed, "F5"), emptyPage("00000000"), INVALID_KEY);
            assertNoRecordChanged("before the user file was put back");
        } finally {
            if (damaged[0] != null && damaged[0].intact() != null) {
                Cousr00cConversation.restoreUserFile(dir, damaged[0].intact());
                recordsOnFile = filesNow();
            }
        }
        assertEquals(seeded, recordsOnFile, "the files put back are not the files the test seeded");
        listPage(client, press(client, second, "F8"), page("00000003", users(20, 29)), NO_MESSAGE);
        listPage(client, answer(client, second, "ENTER", Map.of("USRIDIN", "USER0042")), page("00000001", users(42, 51)),
                NO_MESSAGE);
    }

    // ------------------------------------------------------------------ the job log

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
     * @param reason the RESP2 value, or null where the original's value is not known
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
     * response numbers to the job log and shows 'Unable to lookup User...' without them. The
     * application logs that line once for each such answer: 19 and 60 when the user file is
     * not there, for an arrival, Enter, F8 and F7 alike; 13 and 80 for the read backward that
     * directly follows a start on a key no record has, and for the read that follows a start
     * behind the last record; 16 for a read with no browse started; 17 and 120 for a record
     * that cannot be read, in the start of a browse, in a read forward and in a read backward.
     * A listing that ends normally, at the end of the file, at its beginning or with a start
     * that finds no record logs no such line.
     */
    @Test
    void aFileErrorIsWrittenToTheLogWithItsResponseNumbers() {
        WebClient client = browser();
        WebClient.Response[] pages = new WebClient.Response[2];
        List<String> none = responseLinesLoggedBy(() -> {
            pages[0] = arriveOnTheList(client);
            pages[1] = listPage(client, press(client, pages[0], "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
            listPage(client, press(client, pages[1], "F8"), page("00000003", users(20, 22)), REACHED_BOTTOM);
            listPage(client, press(client, pages[1], "F7"), page("00000001", FIRST_PAGE), REACHED_TOP);
            listPage(client, press(client, pages[0], "F5"), page("00000001", FIRST_PAGE), INVALID_KEY);
            listPage(client, answer(client, pages[0], "ENTER", Map.of(sel(1), "X")),
                    page("00000001", FIRST_PAGE).selected(1, "X"), INVALID_SELECTION);
        });
        assertEquals(List.of(), none, "a listing with no file error logged response numbers");
        WebClient.Response second = pages[1];

        removeUserFileBehindTheList();
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, client.get(LIST), emptyPage(""), LOOKUP_FAILED)),
                19, 60, "arrival with no user file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, press(client, second, "ENTER"),
                page("00000002", SECOND_PAGE), LOOKUP_FAILED)), 19, 60, "Enter with no user file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, press(client, second, "F8"),
                page("00000002", SECOND_PAGE), LOOKUP_FAILED)), 19, 60, "F8 with no user file");
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, press(client, second, "F7"),
                page("00000002", SECOND_PAGE), LOOKUP_FAILED)), 19, 60, "F7 with no user file");

        seed(usersOnFile(23));
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, List.of("USER0010")));
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client, press(client, second, "F7"),
                page("00000002", SECOND_PAGE), LOOKUP_FAILED)), 13, 80, "F7 when the first user shown is gone");

        seed(usersOnFile(23));
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, users(19, 22)));
        WebClient forward = browser();
        WebClient.Response ownSecond = listPage(forward, press(forward, arriveOnTheList(forward), "F8"),
                page("00000002", users(10, 18)), REACHED_BOTTOM);
        assertEquals(List.of(), responseLinesLoggedBy(() -> lastPage(forward,
                answer(forward, ownSecond, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ")),
                page("00000002", users(10, 18)).search("ZZZZZZZZ"), NOTHING_FROM_HERE)),
                "a start that finds no record logged response numbers");
        assertOneResponseLine(responseLinesLoggedBy(() -> lastPage(client, press(client, second, "F8"),
                page("00000002", SECOND_PAGE), LOOKUP_FAILED)), 16, null, "F8 with no browse started");

        seed(usersOnFile(23));
        WebClient backward = browser();
        WebClient.Response ownFirst = arriveOnTheList(backward);
        WebClient.Response ownMiddle = listPage(backward, press(backward, ownFirst, "F8"), page("00000002", SECOND_PAGE),
                NO_MESSAGE);
        WebClient.Response ownThird = listPage(backward, press(backward, ownMiddle, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, users(20, 22)));
        assertOneResponseLine(responseLinesLoggedBy(() -> lastPage(backward, press(backward, ownThird, "F7"),
                page("00000003", users(20, 22)), LOOKUP_FAILED)), 16, null, "F7 with no browse started");

        seed(usersOnFile(3));
        WebClient shortList = browser();
        WebClient.Response top = listPage(shortList, press(shortList,
                listPage(shortList, takeOptionOne(shortList, "ADMIN001"), page("00000001", listOf(3)), REACHED_BOTTOM), "F7"),
                page("00000001", listOf(3)), ALREADY_AT_TOP);
        assertOneResponseLine(responseLinesLoggedBy(() -> listPage(shortList, press(shortList, top, "F8"),
                page("00000001", listOf(3)), LOOKUP_FAILED)), 13, 80, "F8 behind the last record");
    }

    /**
     * A record that cannot be read fails the read that reaches it, and the list shows what it
     * had read until then with 'Unable to lookup User...': three rows of a search that starts
     * three users before the unreadable ones, a full page whose look ahead fails, the rows read
     * backward from the bottom up; a search that would start on an unreadable user keeps the
     * page. Each answer logs its response numbers once, 17 and 120, and changes no byte of the
     * files.
     */
    @Test
    void anUnreadableRecordFailsTheReadThatReachesItAndIsLogged() {
        seed(usersOnFile(121));
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response high = listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0077")),
                page("00000001", users(77, 86)), NO_MESSAGE);
        WebClient.Response higher = listPage(client, press(client, high, "F8"), page("00000002", users(87, 96)), NO_MESSAGE);
        WebClient.Response low = listPage(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0032")),
                page("00000001", users(32, 41)), NO_MESSAGE);
        byte[][] intact = new byte[1][];
        behindTheList(() -> intact[0] = Cousr00cConversation.damageUsers(dir, "USER0042", "USER0083"));
        try {
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, first, "ENTER", Map.of("USRIDIN", "USER0039")), page("00000001", users(39, 41)),
                    LOOKUP_FAILED)), 17, 120, "a read forward inside the fill");
            WebClient.Response full = followed(client, answer(client, first, "ENTER", Map.of("USRIDIN", "USER0032")));
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, first, "ENTER", Map.of("USRIDIN", "USER0032")), page("00000001", users(32, 41)),
                    LOOKUP_FAILED)), 17, 120, "the read behind a full page");
            listPage(client, press(client, full, "F8"), page("00000001", users(32, 41)), ALREADY_AT_BOTTOM);
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, low, "F8", Map.of("USRIDIN", "USER0003")), emptyPage("00000001"), LOOKUP_FAILED)),
                    17, 120, "the first read of the fill after F8");
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, higher, "ENTER", Map.of("USRIDIN", "USER0050")),
                    page("00000002", users(87, 96)).search("USER0050"), LOOKUP_FAILED)), 17, 120, "the start of a browse");
            assertOneResponseLine(responseLinesLoggedBy(() -> listPage(client,
                    answer(client, higher, "F7", Map.of("USRIDIN", "USER0003")),
                    page("00000002", List.of("", "", "", "", "", "", "", "USER0084", "USER0085", "USER0086"))
                            .search("USER0003"), LOOKUP_FAILED)), 17, 120, "a read backward inside the fill");
        } finally {
            if (intact[0] != null) {
                behindTheList(() -> Cousr00cConversation.restoreUserFile(dir, intact[0]));
            }
        }
        listPage(client, press(client, higher, "F7"), page("00000001", users(77, 86)), NO_MESSAGE);
    }

    private static void removeUserFileBehindTheList() {
        behindTheList(() -> Cousr00cConversation.removeUserFile(dir));
    }

    // ------------------------------------------------------------------ the position goes out and comes back

    /**
     * Asserts the position of the list in a transfer, as CDEMO-CU00-INFO stands in the
     * communication area at the XCTL: the id of the first row, the id kept of a tenth row, the
     * page number, and whether F8 may read on.
     */
    @SuppressWarnings("unchecked")
    private static void assertPositionHandedOver(WebClient.Response answer, String firstId, String lastId, int pageNumber,
            boolean nextPage) {
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        Map<String, Object> position = (Map<String, Object>) ((Map<String, Object>) sent.get("handover")).get("position");
        assertNotNull(position, "the transfer carries no position of the list");
        String where = " handed over with page " + pageNumber;
        assertEquals(firstId, idOf(position.get("firstKey")), "id of the first row" + where);
        assertEquals(lastId, idOf(position.get("lastKey")), "id kept of a tenth row" + where);
        assertEquals(pageNumber, ((Number) position.get("pageNumber")).intValue(), "page number handed over");
        assertEquals(nextPage, position.get("nextPage"), "whether F8 may read on," + where);
    }

    /** An id of the position as text: nothing for an id that is not set. */
    private static String idOf(Object id) {
        return id == null ? "" : id.toString().strip();
    }

    /**
     * The address the user update or the user delete program transfers to with F3 when the list
     * called it: the list, handed the communication area as that program holds it. Both
     * programs declare the list's position behind the common part (CDEMO-CU02-INFO,
     * CDEMO-CU03-INFO), read the selected id and move nothing to the rest, so the area they
     * pass back (RETURN-TO-PREV-SCREEN) holds the position the list handed them, and the
     * selected id still. The hand-over is sealed with the application's own seal, as every
     * transfer is, for ADMIN001.
     */
    private static String backToTheList(String fromProgram, String selected, ListPosition position) {
        JsonMapper json = partOfTheApplication(JsonMapper.class);
        ObjectNode sent = json.createObjectNode();
        sent.put("to", "COUSR00C");
        sent.put("user", "ADMIN001");
        /*
         * The area is handed over whole: the program that hands over and its key, no account,
         * customer or card number, the selected id, the position, and last CDEMO-LAST-MAPSET
         * (COCOM01Y), to which only the account and card programs move a name. From sign-on
         * through the menu, the list and the update or the delete program nobody does, so it
         * holds none: the empty eighth part below. Without that part the hand-over would not
         * be the whole area.
         */
        sent.set("handover", json.valueToTree(new Handover(fromProgram, FunctionKey.F3, "", "", "", selected, position, "")));
        return LIST + "?" + Navigation.PARAMETER + "=" + partOfTheApplication(PageSeal.class).seal(json.writeValueAsString(sent));
    }

    /**
     * Every transfer the list makes hands over its position as it stands at that moment, with
     * the communication area: from page 1 of 23 users ADMIN001, USER0009, page 1 and F8
     * allowed; from page 2 USER0010, USER0019 and page 2, for a selection and for F3 alike;
     * from page 3, whose tenth row is empty, USER0020 with the USER0019 of the page before,
     * page 3 and F8 not allowed. On a file of three users no tenth row was ever filled: no last
     * id, and F8 not allowed until F7, which allows it although it stays on the page.
     */
    @Test
    void everyTransferHandsOverThePositionOfTheList() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);

        WebClient.Response update = answer(client, first, "ENTER", Map.of(sel(3), "U"));
        assertSelectsForUpdate(update, "USER0002");
        assertPositionHandedOver(update, "ADMIN001", "USER0009", 1, true);

        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        WebClient.Response delete = answer(client, second, "ENTER", Map.of(sel(1), "D"));
        assertSelectsForDelete(delete, "USER0010");
        assertPositionHandedOver(delete, "USER0010", "USER0019", 2, true);
        WebClient.Response menu = press(client, second, "F3");
        assertHandsOver(menu, "COADM01C", "ADMIN001", "F3", null);
        assertPositionHandedOver(menu, "USER0010", "USER0019", 2, true);

        WebClient.Response third = listPage(client, press(client, second, "F8"), page("00000003", users(20, 22)),
                REACHED_BOTTOM);
        WebClient.Response fromTheLastPage = answer(client, third, "ENTER", Map.of(sel(2), "u"));
        assertSelectsForUpdate(fromTheLastPage, "USER0021");
        assertPositionHandedOver(fromTheLastPage, "USER0020", "USER0019", 3, false);

        seed(usersOnFile(3));
        WebClient other = browser();
        WebClient.Response only = listPage(other, takeOptionOne(other, "ADMIN001"), page("00000001", listOf(3)),
                REACHED_BOTTOM);
        WebClient.Response fromTheOnlyPage = answer(other, only, "ENTER", Map.of(sel(2), "D"));
        assertSelectsForDelete(fromTheOnlyPage, "USER0001");
        assertPositionHandedOver(fromTheOnlyPage, "ADMIN001", "", 1, false);
        WebClient.Response atTheTop = listPage(other, press(other, only, "F7"), page("00000001", listOf(3)), ALREADY_AT_TOP);
        WebClient.Response afterF7 = answer(other, atTheTop, "ENTER", Map.of(sel(2), "D"));
        assertSelectsForDelete(afterF7, "USER0001");
        assertPositionHandedOver(afterF7, "ADMIN001", "", 1, true);
    }

    /**
     * Back from the delete screen the list starts from the position it handed over, and its
     * first listing replaces the last id only when the tenth row is filled. With the ten sample
     * users, D beside USER0003 hands over ADMIN001, USER0005, page 1 and F8 not allowed; the
     * user is deleted and F3 hands the same position back. The list shows the nine users left
     * as page 1 with 'You have reached the bottom of the page...'; its tenth row is empty, so
     * the last id is still USER0005. F7 says 'You are already at the top of the page...' and
     * allows F8, and F8 then reads on behind USER0005: that user is read and dropped, the rows
     * are cleared and the next read meets the end of the file. Ten empty rows, page 00000001
     * and 'You have reached the bottom of the page...', not the 'Unable to lookup User...' of a
     * list that kept no last id. A selection made after the F7 hands the kept position on.
     */
    @Test
    void backFromTheDeleteScreenF8ReadsOnFromTheLastIdHandedBack() {
        seed(people(SAMPLE_USERS));
        WebClient client = browser();
        WebClient.Response all = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", SAMPLE_USERS),
                REACHED_BOTTOM);
        WebClient.Response selected = answer(client, all, "ENTER", Map.of(sel(8), "D"));
        assertSelectsForDelete(selected, "USER0003");
        assertPositionHandedOver(selected, "ADMIN001", "USER0005", 1, false);

        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, List.of("USER0003")));
        List<String> left = List.of(
                "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002", "USER0004", "USER0005");
        WebClient.Response back = listPage(client,
                client.get(backToTheList("COUSR03C", "USER0003", new ListPosition("ADMIN001", "USER0005", 1, false))),
                page("00000001", left), REACHED_BOTTOM);

        WebClient.Response atTheTop = listPage(client, press(client, back, "F7"), page("00000001", left), ALREADY_AT_TOP);
        listPage(client, press(client, atTheTop, "F8"), emptyPage("00000001"), REACHED_BOTTOM);

        listPage(client, press(client, back, "F8"), page("00000001", left), ALREADY_AT_BOTTOM);
        WebClient.Response again = answer(client, atTheTop, "ENTER", Map.of(sel(1), "U"));
        assertSelectsForUpdate(again, "ADMIN001");
        assertPositionHandedOver(again, "ADMIN001", "USER0005", 1, true);
    }

    /**
     * Back from the update screen while the user file cannot be read, the list keeps the
     * position it was handed: the start of the browse fails, so the first listing replaces
     * nothing but the page number, which the entry set to 0. From page 1 of 23 users U beside
     * USER0001 hands over ADMIN001, USER0009, page 1 and F8 allowed; the file is taken away and
     * F3 hands that position back. The list shows ten empty rows, no page number and 'Unable to
     * lookup User...'. With the file back, F8 from that page is still allowed and reads on
     * behind USER0009: USER0010 to USER0019, counted as page 00000001 from the 0 of the entry,
     * not the 'You are already at the bottom of the page...' of a list that arrived with no
     * position; Enter from that page lists from the first user.
     */
    @Test
    void backFromTheUpdateScreenWithNoUserFileTheListKeepsThePositionHandedBack() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response selected = answer(client, first, "ENTER", Map.of(sel(2), "U"));
        assertSelectsForUpdate(selected, "USER0001");
        assertPositionHandedOver(selected, "ADMIN001", "USER0009", 1, true);

        removeUserFileBehindTheList();
        WebClient.Response failed = listPage(client,
                client.get(backToTheList("COUSR02C", "USER0001", new ListPosition("ADMIN001", "USER0009", 1, true))),
                emptyPage(""), LOOKUP_FAILED);

        seed(usersOnFile(23));
        listPage(client, press(client, failed, "F8"), page("00000001", SECOND_PAGE), NO_MESSAGE);
        listPage(client, press(client, failed, "ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
    }

    /**
     * The last id handed back names a user who is gone, with no user behind it: D beside
     * USER0005 in row 10 hands over ADMIN001, USER0005, page 1 and F8 not allowed; the user is
     * deleted and F3 hands the position back. The nine users left are page 1 with the
     * bottom-of-list message and F8 is refused. After F7, F8 with USER0002 typed starts the
     * browse at USER0005 and finds no record; the read that follows has no browse and is
     * answered 'Unable to lookup User...' over the nine rows as they were shown, the search id
     * kept, and the conversation ends with that page. A list that held no last id would blank
     * the search id and go on.
     */
    @Test
    void backFromTheDeleteScreenF8FromALastIdThatIsGoneEndsTheConversation() {
        seed(people(SAMPLE_USERS));
        WebClient client = browser();
        WebClient.Response all = listPage(client, takeOptionOne(client, "ADMIN001"), page("00000001", SAMPLE_USERS),
                REACHED_BOTTOM);
        WebClient.Response selected = answer(client, all, "ENTER", Map.of(sel(10), "D"));
        assertSelectsForDelete(selected, "USER0005");
        assertPositionHandedOver(selected, "ADMIN001", "USER0005", 1, false);

        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, List.of("USER0005")));
        List<String> left = List.of(
                "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005", "USER0001", "USER0002", "USER0003", "USER0004");
        WebClient.Response back = listPage(client,
                client.get(backToTheList("COUSR03C", "USER0005", new ListPosition("ADMIN001", "USER0005", 1, false))),
                page("00000001", left), REACHED_BOTTOM);
        listPage(client, press(client, back, "F8"), page("00000001", left), ALREADY_AT_BOTTOM);
        WebClient.Response atTheTop = listPage(client, press(client, back, "F7"), page("00000001", left), ALREADY_AT_TOP);

        WebClient.Response[] last = new WebClient.Response[1];
        assertOneResponseLine(responseLinesLoggedBy(() -> last[0] = lastPage(client,
                answer(client, atTheTop, "F8", Map.of("USRIDIN", "USER0002")), page("00000001", left).search("USER0002"),
                LOOKUP_FAILED)), 16, null, "F8 from a last id that is gone");

        assertTheConversationIsOver(client, last[0], atTheTop, back);
    }

    // ------------------------------------------------------------------ the date and the time of each send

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
     * A page of the list sent at a moment of its own: everything {@link #listPage} asserts,
     * with the date and the time the header must show for that send.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    private static WebClient.Response listPageAt(WebClient client, WebClient.Response answer, String date, String time,
            Shown expected, String message) {
        WebClient.Response page = followed(client, answer);
        String state = "'" + message + "' on page '" + expected.pageNumber() + "' at " + date + " " + time;
        assertEquals(200, page.status(), state);
        assertEquals("COUSR00C", page.program(), state + ": the list is shown");
        assertEquals("CU00", shown(page, "TRNNAME"), state);
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip(), state);
        assertEquals("CardDemo", shown(page, "TITLE02").strip(), state);
        assertEquals(date, shown(page, "CURDATE"), state + ": date of the send");
        assertEquals(time, shown(page, "CURTIME"), state + ": time of the send");
        assertEquals(expected.pageNumber(), shown(page, "PAGENUM"), state + ": page number");
        assertEquals(expected.searchId(), shown(page, "USRIDIN"), state + ": search id");
        for (int row = 1; row <= 10; row++) {
            String id = row <= expected.rows().size() ? expected.rows().get(row - 1) : "";
            Person p = id.isEmpty() ? new Person("", "", "", "") : personOf(id);
            String nn = String.format("%02d", row);
            assertEquals(p.id(), shown(page, "USRID" + nn), state + ": user id of row " + row);
            assertEquals(p.firstName(), shown(page, "FNAME" + nn), state + ": first name of row " + row);
            assertEquals(p.lastName(), shown(page, "LNAME" + nn), state + ": last name of row " + row);
            assertEquals(p.type().strip(), shown(page, "UTYPE" + nn), state + ": type of row " + row);
            assertEquals(expected.selections().getOrDefault(row, ""), shown(page, sel(row)),
                    state + ": selection field of row " + row);
        }
        assertEquals(message, shown(page, "ERRMSG"), state + ": message line");
        assertPageState(page, message, state);
        assertNoRecordChanged("when the list answered " + state);
        return page;
    }

    /**
     * The header shows the date and the time of each send, not those of the arrival: every
     * send performs POPULATE-HEADER-INFO, which takes the current date anew, and nothing of it
     * is kept between two keys. In one conversation, with the clock moved between the keys:
     * the list arrives two seconds before the end of 2024 under 12/31/24 and 23:59:58; F8,
     * five seconds later, shows page 2 under 01/01/25 and 00:00:03; F5 is refused at 00:00:41;
     * F7 shows page 1 at 13:05:09; F7 again is refused on 7 March under 03/07/25 and 08:04:05;
     * a selection X is refused a second later at 08:04:06; Clear empties the page at 18:45:10;
     * and Enter lists again in the last second of 2025, under 12/31/25 and 23:59:59. Each
     * answer is otherwise the answer of its key, and no record is changed.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = listPageAt(client, takeOptionOne(client, "ADMIN001"), "12/31/24", "23:59:58",
                    page("00000001", FIRST_PAGE), NO_MESSAGE);

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = listPageAt(client, press(client, page, "F8"), "01/01/25", "00:00:03", page("00000002", SECOND_PAGE),
                    NO_MESSAGE);

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = listPageAt(client, press(client, page, "F5"), "01/01/25", "00:00:41", page("00000002", SECOND_PAGE),
                    INVALID_KEY);

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = listPageAt(client, press(client, page, "F7"), "01/01/25", "13:05:09", page("00000001", FIRST_PAGE),
                    REACHED_TOP);

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = listPageAt(client, press(client, page, "F7"), "03/07/25", "08:04:05", page("00000001", FIRST_PAGE),
                    ALREADY_AT_TOP);

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            page = listPageAt(client, answer(client, page, "ENTER", Map.of(sel(1), "X")), "03/07/25", "08:04:06",
                    page("00000001", FIRST_PAGE).selected(1, "X"), INVALID_SELECTION);

            MovableClock.moveTo("2025-03-07T18:45:10Z");
            page = listPageAt(client, keyAlone(client, page, "CLEAR"), "03/07/25", "18:45:10", emptyPage(""), INVALID_KEY);

            MovableClock.moveTo("2025-12-31T23:59:59Z");
            listPageAt(client, press(client, page, "ENTER"), "12/31/25", "23:59:59", page("00000001", FIRST_PAGE),
                    NO_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ a name from its first character

    /** What the element of a field holds from its first character on, without the blanks behind it. */
    private static String exactly(WebClient.Response page, String field) {
        String element = tag(page, field);
        if (isInput(element)) {
            String value = attribute(element, "value");
            return value == null ? "" : value.stripTrailing();
        }
        Matcher text = Pattern.compile(Pattern.quote(element) + "([^<]*)").matcher(page.body());
        assertTrue(text.find(), "the element of " + field + " has no text");
        return unescape(text.group(1)).stripTrailing();
    }

    /**
     * The page of the three users of {@link #aBlankInFrontOfAStoredNameIsOnThePage}, every row
     * read from its first character: the header, page 00000001, an empty search id, ADMIN001,
     * then BLANKS01 with ' Ann' and ' Lead Space', then BLANKS02 with '  Zoe' and a last name of
     * twenty characters that begins with a blank, seven empty rows, the selection fields, the
     * whole message, the state of the page and the records.
     */
    private static WebClient.Response pageOfNamesWithBlanks(WebClient client, WebClient.Response answer,
            Map<Integer, String> selections, String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), message);
        assertEquals("COUSR00C", page.program(), message + ": the list is shown");
        assertEquals("CU00", shown(page, "TRNNAME"), message);
        assertEquals("01/15/24", shown(page, "CURDATE"), message);
        assertEquals("08:30:00", shown(page, "CURTIME"), message);
        assertEquals("00000001", exactly(page, "PAGENUM"), message + ": page number");
        assertEquals("", exactly(page, "USRIDIN"), message + ": search id");
        List<List<String>> rows = List.of(
                List.of("ADMIN001", "MARGARET", "GOLD", "A"),
                List.of("BLANKS01", " Ann", " Lead Space", "U"),
                List.of("BLANKS02", "  Zoe", " bcdefghijklmnopqrst", "A"));
        for (int row = 1; row <= 10; row++) {
            List<String> user = row <= rows.size() ? rows.get(row - 1) : List.of("", "", "", "");
            String nn = String.format("%02d", row);
            String where = message + ": row " + row;
            assertEquals(user.get(0), exactly(page, "USRID" + nn), where + ", user id from its first character");
            assertEquals(user.get(1), exactly(page, "FNAME" + nn), where + ", first name from its first character");
            assertEquals(user.get(2), exactly(page, "LNAME" + nn), where + ", last name from its first character");
            assertEquals(user.get(3), exactly(page, "UTYPE" + nn), where + ", type");
            assertEquals(selections.getOrDefault(row, ""), exactly(page, sel(row)), where + ", selection field");
        }
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, message, "'" + message + "' over names with blanks in front");
        assertNoRecordChanged("when the list answered '" + message + "' over names with blanks in front");
        return page;
    }

    /**
     * A name is shown as stored, from the first of its twenty characters: POPULATE-USER-DATA
     * moves SEC-USR-FNAME and SEC-USR-LNAME to the row unchanged. The first name ' Ann' and the
     * last name ' Lead Space' keep the blank in front of them, '  Zoe' keeps two, and a last name
     * of a blank and nineteen letters is shown whole: on arrival, on the page an invalid key
     * keeps, under 'You are already at the top of the page...', beside a selection X, after
     * which the rows are read anew and the end of the file, met inside the page, puts its own
     * message in place of the refusal, and after Enter. U beside the first of them hands over
     * its id. No record is changed.
     */
    @Test
    void aBlankInFrontOfAStoredNameIsOnThePage() {
        seed(data -> {
            data.add(ScreenData.File.USRSEC, user("ADMIN001", "MARGARET", "GOLD", "A"));
            data.add(ScreenData.File.USRSEC, user("BLANKS01", " Ann", " Lead Space", "U"));
            data.add(ScreenData.File.USRSEC, user("BLANKS02", "  Zoe", " bcdefghijklmnopqrst", "A"));
            Cousr00cConversation.otherFiles(data);
        });
        WebClient client = browser();

        WebClient.Response page = pageOfNamesWithBlanks(client, takeOptionOne(client, "ADMIN001"), Map.of(), REACHED_BOTTOM);
        page = pageOfNamesWithBlanks(client, press(client, page, "F5"), Map.of(), INVALID_KEY);
        page = pageOfNamesWithBlanks(client, press(client, page, "F7"), Map.of(), ALREADY_AT_TOP);
        page = pageOfNamesWithBlanks(client, answer(client, page, "ENTER", Map.of(sel(2), "X")), Map.of(2, "X"),
                REACHED_BOTTOM);
        page = pageOfNamesWithBlanks(client, answer(client, page, "ENTER", Map.of(sel(2), "")), Map.of(), REACHED_BOTTOM);

        assertSelectsForUpdate(answer(client, page, "ENTER", Map.of(sel(2), "U")), "BLANKS01");
    }

    // ------------------------------------------------------------------ time that passes while a key is answered

    /**
     * A user file whose browse the test can hold. Told a place, the next browse of the file
     * waits there, and the request it answers with it, until the test lets it go on. An
     * application started with this class among its sources reads its users through it; a
     * browse nobody holds is the browse of the user file as it is.
     */
    static class UserFileThatWaits {

        /** Where a browse can be held. */
        enum Place {
            /** The key has arrived and its page is received; STARTBR is not asked for. */
            BEFORE_THE_START,
            /** STARTBR has answered; no READNEXT or READPREV is asked for and nothing is sent. */
            BEHIND_THE_START
        }

        /**
         * One browse to be held.
         *
         * @param place where it waits
         * @param reached counted down when the browse waits there
         * @param released counted down to let it go on
         */
        record Hold(Place place, CountDownLatch reached, CountDownLatch released) {}

        private static final AtomicReference<Hold> NEXT = new AtomicReference<>();

        /** Has the next browse of the user file wait at that place. */
        static Hold holdTheNextBrowse(Place place) {
            Hold hold = new Hold(place, new CountDownLatch(1), new CountDownLatch(1));
            NEXT.set(hold);
            return hold;
        }

        /** Holds nothing any more. */
        static void holdNothing() {
            NEXT.set(null);
        }

        private static void waitAt(Place place) {
            Hold hold = NEXT.get();
            if (hold == null || hold.place() != place || !NEXT.compareAndSet(hold, null)) {
                return;
            }
            hold.reached().countDown();
            try {
                if (!hold.released().await(30, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("the browse held " + place + " was never let go on");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }

        @Bean
        @Primary
        UserRepository userFileThatWaits(DataFiles files) {
            return new UserRepository(files) {
                @Override
                public Browse<UserRecord> browse(String key) {
                    waitAt(Place.BEFORE_THE_START);
                    Browse<UserRecord> browse = super.browse(key);
                    waitAt(Place.BEHIND_THE_START);
                    return browse;
                }
            };
        }
    }

    /** An application whose clock the test moves and whose user file the test can hold in a browse. */
    private static WebApp startedWithAClockThatMovesAndAUserFileThatWaits() {
        return WebApp.start(dir, Map.of("spring.main.sources",
                MovableClock.class.getName() + "," + UserFileThatWaits.class.getName()));
    }

    /**
     * Sends a request and holds the browse of its answer at a place. While the browse waits
     * there, the request being unanswered, {@code meanwhile} happens; then the browse goes on,
     * and the answer is returned as it comes, a redirect not followed. Fails when the request
     * starts no browse of the user file, or is answered before it is let go on.
     */
    private static WebClient.Response answeredWhileItsBrowseWaits(UserFileThatWaits.Place place,
            Supplier<WebClient.Response> request, Runnable meanwhile) {
        UserFileThatWaits.Hold hold = UserFileThatWaits.holdTheNextBrowse(place);
        CompletableFuture<WebClient.Response> answer = CompletableFuture.supplyAsync(request);
        try {
            assertTrue(hold.reached().await(10, TimeUnit.SECONDS), "the request started no browse of the user file");
            meanwhile.run();
            assertFalse(answer.isDone(), "the request was answered while its browse waited " + place);
            hold.released().countDown();
            return answer.get(30, TimeUnit.SECONDS);
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            throw new IllegalStateException("the request was not answered", e);
        } finally {
            hold.released().countDown();
            UserFileThatWaits.holdNothing();
        }
    }

    /** A request during whose browse, held at a place, the clock moves on to a moment. */
    private static WebClient.Response answeredWhileTheClockMovesTo(String moment, UserFileThatWaits.Place place,
            Supplier<WebClient.Response> request) {
        return answeredWhileItsBrowseWaits(place, request, () -> MovableClock.moveTo(moment));
    }

    /**
     * The header shows the moment of the send, not the moment the key arrived: SEND-USRLST-SCREEN
     * performs POPULATE-HEADER-INFO, which takes the current date, behind every file request
     * the key asked for. In one conversation the clock stands still between the keys and moves
     * only while a browse of the user file waits, before its start or between its start and
     * its first read. Option 1 is taken two seconds before the end of 2024, and its listing is
     * sent in the new year: page 1 under 01/01/25 and 00:00:03. F8 arrives at 00:00:03 and
     * shows page 2 under 00:00:41; F8 again shows the last three users with the
     * bottom-of-list message under 13:05:09, which is the time of both sends of that key. F7
     * arrives on 1 January and shows page 2 under 03/07/25 and 08:04:05; F7 again shows page 1
     * with the top-of-list message under 18:45:10. F5 asks no file, and its refusal has the
     * moment the key arrived, still 18:45:10. Enter with the search id USER0020 lists from
     * that user under 12/31/25 and 23:59:57, and Enter with a search id above every user,
     * whose start finds no record, is answered by the send of that start under 23:59:59. Each
     * answer is otherwise the answer of its key: rows, page number, search id, selection
     * fields, the whole message, what can be typed into, the cursor, and no record changed.
     */
    @Test
    void theHeaderShowsTheMomentOfTheSendNotTheMomentTheKeyArrived() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = startedWithAClockThatMovesAndAUserFileThatWaits()) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response transfer = takeOptionOne(client, "ADMIN001");

            WebClient.Response first = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-01-01T00:00:03Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> followed(client, transfer)),
                    "01/01/25", "00:00:03", page("00000001", FIRST_PAGE), NO_MESSAGE);

            WebClient.Response second = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-01-01T00:00:41Z", UserFileThatWaits.Place.BEFORE_THE_START,
                            () -> press(client, first, "F8")),
                    "01/01/25", "00:00:41", page("00000002", SECOND_PAGE), NO_MESSAGE);

            WebClient.Response third = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-01-01T13:05:09Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> press(client, second, "F8")),
                    "01/01/25", "13:05:09", page("00000003", users(20, 22)), REACHED_BOTTOM);

            WebClient.Response secondAgain = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-03-07T08:04:05Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> press(client, third, "F7")),
                    "03/07/25", "08:04:05", page("00000002", SECOND_PAGE), NO_MESSAGE);

            WebClient.Response firstAgain = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-03-07T18:45:10Z", UserFileThatWaits.Place.BEFORE_THE_START,
                            () -> press(client, secondAgain, "F7")),
                    "03/07/25", "18:45:10", page("00000001", FIRST_PAGE), REACHED_TOP);

            WebClient.Response refused = listPageAt(client, press(client, firstAgain, "F5"), "03/07/25", "18:45:10",
                    page("00000001", FIRST_PAGE), INVALID_KEY);

            WebClient.Response searched = listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-12-31T23:59:57Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> answer(client, refused, "ENTER", Map.of("USRIDIN", "USER0020"))),
                    "12/31/25", "23:59:57", page("00000001", users(20, 22)), REACHED_BOTTOM);

            listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-12-31T23:59:59Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> answer(client, searched, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ"))),
                    "12/31/25", "23:59:59", page("00000001", users(20, 22)).search("ZZZZZZZZ"), NOTHING_FROM_HERE);
        }
    }

    /**
     * A file error met after time has passed is shown under the moment of its own send: each
     * of the three file paragraphs sends the map from its WHEN OTHER arm, and that send takes
     * the current date like every other. The list of 121 users arrives at 23:59:58 on 31
     * December 2024. F8 arrives in the old year; before its browse starts the year ends and
     * the user file is taken away: the start fails, and 'Unable to lookup User...' stands over
     * the ten rows as they came, page 00000001, under 01/01/25 and 00:00:03, with 19 and 60 in
     * the log once. With the file back, Enter with the search id USER0042 arrives on 1
     * January and its browse starts normally; before its first read the clock moves on to 7
     * March and the block of that user becomes unreadable: the read fails, and the message
     * stands over ten empty rows, page 00000000 and a blank search id, under 03/07/25 and
     * 08:04:05, with 17 and 120 in the log once. With the file whole again Enter lists page 1
     * with no message under 12/31/25 and 23:59:59. Every page has the state of the map and the
     * cursor in the search id, and no byte of the files is changed by any answer.
     */
    @Test
    void aFileErrorMetAfterTimePassedIsShownUnderTheMomentOfItsSend() {
        seed(usersOnFile(121));
        Map<String, Map<String, String>> seeded = recordsOnFile;
        byte[][] intact = new byte[1][];
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = startedWithAClockThatMovesAndAUserFileThatWaits()) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response first = listPageAt(client, takeOptionOne(client, "ADMIN001"), "12/31/24", "23:59:58",
                    page("00000001", FIRST_PAGE), NO_MESSAGE);

            WebClient.Response[] answered = new WebClient.Response[1];
            List<String> logged = responseLinesLoggedBy(() -> answered[0] = answeredWhileItsBrowseWaits(
                    UserFileThatWaits.Place.BEFORE_THE_START, () -> press(client, first, "F8"), () -> {
                        MovableClock.moveTo("2025-01-01T00:00:03Z");
                        removeUserFileBehindTheList();
                    }));
            WebClient.Response notStarted = listPageAt(client, answered[0], "01/01/25", "00:00:03",
                    page("00000001", FIRST_PAGE), LOOKUP_FAILED);
            assertOneResponseLine(logged, 19, 60, "a start that fails after the year has ended");

            seed(usersOnFile(121));
            assertEquals(seeded, recordsOnFile, "the files put back are not the files the test seeded");
            logged = responseLinesLoggedBy(() -> answered[0] = answeredWhileItsBrowseWaits(
                    UserFileThatWaits.Place.BEHIND_THE_START,
                    () -> answer(client, notStarted, "ENTER", Map.of("USRIDIN", "USER0042")), () -> {
                        MovableClock.moveTo("2025-03-07T08:04:05Z");
                        assertNoRecordChanged("when the browse had started and nothing was damaged");
                        intact[0] = Cousr00cConversation.damageUsers(dir, "USER0042", "USER0083");
                        letOpenFilesSeeTheChange();
                        recordsOnFile = filesNow();
                    }));
            assertNotNull(intact[0], "the file was not damaged behind the start of the browse");
            assertFalse(seeded.equals(recordsOnFile), "the damage left the user file as it was");
            WebClient.Response notRead = listPageAt(client, answered[0], "03/07/25", "08:04:05", emptyPage("00000000"),
                    LOOKUP_FAILED);
            assertOneResponseLine(logged, 17, 120, "a first read that fails after the clock has moved on");

            Cousr00cConversation.restoreUserFile(dir, intact[0]);
            intact[0] = null;
            recordsOnFile = filesNow();
            assertEquals(seeded, recordsOnFile, "the files put back are not the files the test seeded");
            listPageAt(client,
                    answeredWhileTheClockMovesTo("2025-12-31T23:59:59Z", UserFileThatWaits.Place.BEHIND_THE_START,
                            () -> press(client, notRead, "ENTER")),
                    "12/31/25", "23:59:59", page("00000001", FIRST_PAGE), NO_MESSAGE);
        } finally {
            if (intact[0] != null) {
                Cousr00cConversation.restoreUserFile(dir, intact[0]);
                recordsOnFile = filesNow();
            }
        }
    }

    // ------------------------------------------------------------------ the page of an ended task, sent back

    /**
     * The last page of a task that ended at ENDBR carries no position: the task returned no
     * communication area. Sent back once the administrator has signed on again, it is control
     * coming to the program from elsewhere, like every request that brings back no page the
     * program returned from: MAIN-PARA starts from an empty map and lists from the first user
     * as page 1 with no message, and the page gets an answer, never an error page. Here the
     * task ended on Enter over a file emptied meanwhile, so the page kept holds the ten users
     * of page 2 and no search id. With the 23 users back and the administrator signed on
     * again, every key sent from it is that arrival: F8 pages nowhere and skips no user, F7
     * shows no top-of-list message, F3 does not leave, F5 is no invalid key, Enter lists and
     * Clear empties nothing. The conversation goes on from the page of that answer: F8 shows
     * page 2.
     */
    @Test
    void theLastPageOfAnEndedTaskSentBackAfterSigningOnAgainIsAnArrival() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        behindTheList(() -> Cousr00cConversation.deleteUsers(dir, listOf(23)));
        WebClient.Response last = lastPage(client, press(client, second, "ENTER"), page("00000002", SECOND_PAGE),
                NOTHING_FROM_HERE);
        assertSentToSignOn(press(client, last, "F8"), "F8", "F8 after the conversation ended");

        seed(usersOnFile(23));
        arriveOnTheList(client);

        for (String key : List.of("F8", "F7", "F3", "ENTER", "F5")) {
            listPage(client, press(client, last, key), page("00000001", FIRST_PAGE), NO_MESSAGE);
        }
        listPage(client, keyAlone(client, last, "CLEAR"), page("00000001", FIRST_PAGE), NO_MESSAGE);

        WebClient.Response arrived = listPage(client, press(client, last, "F8"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, press(client, arrived, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
    }

    /**
     * What the last page of an ended task carries is not looked at when it is sent back after
     * signing on again: on a first entry MAIN-PARA moves LOW-VALUES to the map and receives
     * nothing, so PROCESS-ENTER-KEY finds no search id and no selection. The task ended on a
     * search for ZZZZZZZZ, and the page kept still holds that id in its field. Sent back with
     * Enter or F8 it is not searched for again: the list arrives as page 1 from the first
     * user with no message and an empty search id, and the administrator stays signed on. A
     * search id typed over it is not searched for either, and a D beside the first row
     * selects nobody and stays in no field.
     */
    @Test
    void whatTheLastPageOfAnEndedTaskHoldsIsNotLookedAtWhenItIsSentBack() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheList(client);
        WebClient.Response second = listPage(client, press(client, first, "F8"), page("00000002", SECOND_PAGE), NO_MESSAGE);
        WebClient.Response last = lastPage(client, answer(client, second, "ENTER", Map.of("USRIDIN", "ZZZZZZZZ")),
                page("00000002", SECOND_PAGE).search("ZZZZZZZZ"), NOTHING_FROM_HERE);
        assertSentToSignOn(press(client, last, "ENTER"), "ENTER", "Enter after the conversation ended");

        arriveOnTheList(client);

        listPage(client, press(client, last, "ENTER"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, press(client, last, "F8"), page("00000001", FIRST_PAGE), NO_MESSAGE);
        listPage(client, answer(client, last, "ENTER", Map.of("USRIDIN", "USER0003")), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
        listPage(client, answer(client, last, "ENTER", Map.of("USRIDIN", "", sel(1), "D")), page("00000001", FIRST_PAGE),
                NO_MESSAGE);
        assertTrue(opensTheList(client), "the administrator is no longer signed on");
    }
}
