package carddemo.screens.coadm01c;

import static carddemo.screens.coadm01c.Coadm01cConversation.EMPTY_LINES;
import static carddemo.screens.coadm01c.Coadm01cConversation.INVALID_KEY;
import static carddemo.screens.coadm01c.Coadm01cConversation.INVALID_OPTION;
import static carddemo.screens.coadm01c.Coadm01cConversation.NOT_INSTALLED;
import static carddemo.screens.coadm01c.Coadm01cConversation.OPTION_LINES;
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
import carddemo.web.navigation.Navigation;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.yaml.snakeyaml.Yaml;

/**
 * What the menu for administrators (COADM01C) must do as a web page and a terminal never
 * shows: which requests reach it at all, the session F3 ends and nothing else changes, where
 * each option is sent and what it carries, the page that comes back after the not-installed
 * answer, the cursor and the kind of each message, and what is made of input a browser can
 * send and a terminal cannot. Expected texts and states are those of the COBOL program, of map
 * COADM1A and of the option table COADM02Y.
 */
class Coadm01cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String MENU = ScreenCatalog.get().url("COADM01C");

    /** The program each option number from 1 to 4 transfers to (COADM02Y). */
    private static final List<String> TARGETS = List.of("COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C");

    /** The nineteen fields of map COADM1A that are ASKIP: nothing can be typed into them in any state. */
    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME",
            "OPTN001", "OPTN002", "OPTN003", "OPTN004", "OPTN005", "OPTN006",
            "OPTN007", "OPTN008", "OPTN009", "OPTN010", "OPTN011", "OPTN012", "ERRMSG");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    /** How OPTION was presented on the menu each browser first arrived on, its value left out. */
    private static final Map<WebClient, String> OPTION_AS_ARRIVED = new WeakHashMap<>();

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "coadm01c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        writeRecords();
        app = WebApp.start(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
    }

    @BeforeEach
    void recordsOnFile() {
        writeRecords();
    }

    /**
     * The menu writes nothing (COADM01C has no WRITE, REWRITE or DELETE and no queue): whatever
     * a test sent, every record of every data file is what it was before.
     */
    @AfterEach
    void noRecordChanged() {
        assertNoRecordChanged("at the end of the test");
    }

    /**
     * Writes the six data files anew: the two administrators, the twelve regular users and the
     * other records every test of the menu starts with, and three users whose stored type is
     * neither that of an administrator nor that of a regular user.
     */
    private static void writeRecords() {
        ScreenData data = new ScreenData(dir);
        Coadm01cConversation.records(data);
        data.add(ScreenData.File.USRSEC, Coadm01cConversation.user("TYPEX001", "Xavier", "Other", "X"));
        data.add(ScreenData.File.USRSEC, Coadm01cConversation.user("TYPEBLNK", "Blanche", "Other", " "));
        data.add(ScreenData.File.USRSEC, Coadm01cConversation.user("TYPELOWA", "Lowell", "Other", "a"));
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    private static void assertNoRecordChanged(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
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

    /** How a field is presented, whatever value it shows: its opening tag without the value. */
    private static String presentation(String tag) {
        return tag.replaceAll("\\svalue=\"[^\"]*\"", "");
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

    /** The name and value of the session cookie a browser holds, or null. */
    private static Map.Entry<String, String> session(WebClient client) {
        return client.cookies().entrySet().stream()
                .filter(c -> c.getKey().toUpperCase().contains("SESSION"))
                .map(c -> Map.entry(c.getKey(), c.getValue()))
                .findFirst().orElse(null);
    }

    /** A browser that holds nothing but the given session cookie. */
    private static WebClient browserWith(Map.Entry<String, String> session) {
        WebClient client = browser();
        client.cookies().put(session.getKey(), session.getValue());
        return client;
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

    // ------------------------------------------------------------------ what the application seals

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what an option really hands over.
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
     * Asserts what an option hands to its program, as the communication area of the original
     * does: the address of the target program, the user the session belongs to, COADM01C as the
     * program handing over with Enter as the key of the task, and no account, card or selection.
     */
    @SuppressWarnings("unchecked")
    private static void assertTransfersTo(WebClient.Response answer, String toProgram, String userId) {
        assertTrue(answer.isRedirect(), "no transfer to " + toProgram + " (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url(toProgram), path(answer.location()), "address of " + toProgram);
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals(toProgram, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COADM01C", handover.get("fromProgram"), "program handing over");
        assertEquals("ENTER", handover.get("key"), "key of the task");
        assertEquals("", handover.get("accountId"), "no account is handed over");
        assertEquals("", handover.get("cardNumber"), "no card is handed over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
    }

    /**
     * Asserts the exit to the sign-on program: a transfer to its address that carries nothing,
     * after which the first sign-on screen is shown with an empty user id and no message, not
     * the sign-off text.
     */
    private static void assertLeavesForTheFirstSignOnScreen(WebClient client, WebClient.Response answer) {
        assertTrue(answer.isRedirect(), "no transfer to the sign-on screen (status " + answer.status() + ")");
        assertEquals(SIGN_ON, path(answer.location()));
        assertFalse(answer.location().contains(Navigation.PARAMETER + "="),
                "the transfer to sign-on carries a hand-over: " + answer.location());
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COSGN00C", page.program(), "the sign-on screen is shown");
        assertEquals("", shown(page, "USERID"), "the user id is empty");
        assertEquals("", shown(page, "ERRMSG"), "the sign-on screen has no message");
        assertFalse(page.body().contains("data-plain-text"), "the sign-off text is shown");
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
        assertEquals("", shown(page, "OPTION"), what + ": the main menu has nothing in OPTION");
        WebClient.Response again = client.get(MAIN_MENU);
        assertTrue(again.status() == 200 && "COMEN01C".equals(again.program()), what + ": the user is no longer signed on");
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

    /** Signs an administrator on and follows the transfer: the menu as it arrives. */
    private static WebClient.Response arriveOnTheMenu(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(MENU, path(taken.location()), userId + " is sent to the menu for administrators");
        return freshMenu(client, taken);
    }

    /**
     * Sends a page of the menu back as a browser does: every input as the page shows it, what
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
        return client.send("POST", MENU, WebClient.encode(form));
    }

    /** Types an option on a page of the menu and sends it with Enter. */
    private static WebClient.Response choose(WebClient client, WebClient.Response page, String option) {
        return answer(client, page, "ENTER", Map.of("OPTION", option));
    }

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and the page's state, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        return client.send("POST", MENU, WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key)));
    }

    /**
     * The menu page an answer leads to, as every send of the menu looks: CA00 and COADM01C in
     * the header, the six option lines and the six empty lines below them, what OPTION shows
     * and the whole message. Fails when the answer is another page.
     *
     * <p>The program moves nothing to an attribute or highlight of the map and places no cursor
     * of its own, so every send also has the state of the page: OPTION the one field that can
     * be typed into, with the cursor, presented as on the menu this browser arrived on; the
     * nineteen other fields protected; nothing hidden; the kind of the message that of its
     * color ({@link #assertPageState}). And the program writes nothing: no record of any data
     * file has changed when the page is shown.
     */
    private static WebClient.Response menuPage(WebClient client, WebClient.Response answer, String option,
            String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COADM01C", page.program(), "the menu is shown");
        assertEquals("CA00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
        for (int line = 1; line <= OPTION_LINES.size(); line++) {
            assertEquals(OPTION_LINES.get(line - 1), shown(page, String.format("OPTN%03d", line)), "option line " + line);
        }
        for (String line : EMPTY_LINES) {
            assertEquals("", shown(page, line), line + " is empty");
        }
        assertEquals(option, shown(page, "OPTION"), "what OPTION shows");
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        String state = "'" + message + "' with OPTION '" + option + "'";
        assertPageState(page, message, state);
        String arrived = OPTION_AS_ARRIVED.get(client);
        if (arrived != null) {
            assertEquals(arrived, presentation(tag(page, "OPTION")),
                    state + ": OPTION is not presented as on the menu that arrived");
        }
        assertNoRecordChanged("when the menu answered " + state);
        return page;
    }

    /**
     * The state of a page of the menu, which is that of map COADM1A in every answer: each of the
     * twenty fields on the page once; OPTION an input that can be typed into, shown, not marked
     * in error, and the one field with the cursor (ATTRB=(FSET,IC,NORM,NUM,UNPROT)); the six
     * header fields, the twelve option lines and the message line protected and shown (ASKIP,
     * none of them DRK). The message line is red by the map, so 'Please enter a valid option
     * number...' and 'Invalid key pressed. Please see below...' are errors; 'This option is not
     * installed ...' is sent in green (PGMIDERR-ERR-PARA moves DFHGREEN to ERRMSGC) and is no
     * error; an empty message line has no kind.
     */
    private static void assertPageState(WebClient.Response page, String message, String state) {
        List<String> fields = new ArrayList<>(PROTECTED_FIELDS);
        fields.add("OPTION");
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
        }

        String option = tag(page, "OPTION");
        assertTrue(isInput(option), state + ": OPTION is no input");
        assertFalse(has(option, "readonly") || has(option, "disabled"), state + ": OPTION cannot be typed into");
        assertFalse(isHidden(option), state + ": OPTION is hidden");
        assertNull(attribute(option, "aria-invalid"), state + ": OPTION is marked in error");
        assertTrue(hasFocus(option), state + ": the cursor is not in OPTION");
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");

        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(isHidden(shownAs), state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
        }

        String kind = message.isEmpty() ? null : message.equals(NOT_INSTALLED) ? "success" : "error";
        assertEquals(kind, attribute(tag(page, "ERRMSG"), "data-message-kind"), state + ": kind of the message");
    }

    /** The menu as an arrival shows it: nothing in OPTION, no message and no kind of message, the cursor in OPTION. */
    private static WebClient.Response freshMenu(WebClient client, WebClient.Response answer) {
        WebClient.Response page = menuPage(client, answer, "", "");
        OPTION_AS_ARRIVED.putIfAbsent(client, presentation(tag(page, "OPTION")));
        return page;
    }

    private static boolean opensTheMenu(WebClient client) {
        WebClient.Response page = client.get(MENU);
        return page.status() == 200 && "COADM01C".equals(page.program());
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
    }

    // ------------------------------------------------------------------ which requests reach the menu

    /**
     * The menu needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen with nothing
     * handed over, and the option and key it carries select nothing: the administrator who then
     * signs on arrives on the menu, not on the user list.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, MENU, "OPTION=01&key=ENTER")
                    : client.send(method, MENU + "?OPTION=01&key=ENTER", null);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertFalse(answer.location().contains(Navigation.PARAMETER + "="),
                    method + ": the menu hands something over to sign-on: " + answer.location());
            assertFalse(opensTheMenu(client), method + " opened the menu");

            arriveOnTheMenu(client, "ADMIN001");
        }
    }

    /**
     * A key sent to the menu with no session is not looked at, as the program started with no
     * communication area looks at no key: Enter, F3, F5, Clear, PA1 and PA2 each end on the
     * first sign-on screen with no message; F3 does not show the sign-off text. The
     * administrator who signs on there arrives on the menu, where F5 is then the menu's invalid
     * key.
     */
    @Test
    void aKeySentWithoutASessionEndsOnTheFirstSignOnScreen() {
        for (String key : List.of("ENTER", "F3", "F5", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", MENU, "key=" + key);

            assertLeavesForTheFirstSignOnScreen(client, answer);
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
            if (key.equals("F5")) {
                menuPage(client, answer(client, page, key, Map.of()), "", INVALID_KEY);
            }
        }
    }

    /**
     * A session nobody signed on in is no signed-on session: having opened the sign-on screen
     * does not open the menu. Once an administrator has signed on in it, the menu opens.
     */
    @Test
    void aSessionNobodySignedOnInDoesNotOpenTheMenu() {
        WebClient client = browser();
        client.get(SIGN_ON);

        assertLeavesForTheFirstSignOnScreen(client, client.get(MENU));
        assertLeavesForTheFirstSignOnScreen(client, client.send("POST", MENU, "OPTION=01&key=ENTER"));

        arriveOnTheMenu(client, "ADMIN001");
        assertTrue(opensTheMenu(client), "a signed-on session does not open the menu");
    }

    /**
     * The menu is for administrators only, whatever the method: a regular user's session that
     * asks for it by GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the main menu,
     * where the sign-on program puts such a user, and sees it as an arrival with no message.
     * Nothing of the admin menu runs: option 1 sent with Enter opens no user list, and F3 does
     * not end the session. The same request from an administrator's session is the menu's:
     * option 1 sent from the administrator's page transfers to the user list.
     */
    @Test
    void aRegularUsersSessionIsSentToTheMainMenuByEveryMethod() {
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, MENU, "OPTION=01&key=ENTER")
                    : client.send(method, MENU + "?OPTION=01&key=ENTER", null);

            assertSentToTheMainMenu(client, answer, method + " by a regular user");
            assertFalse(opensTheMenu(client), method + " opened the admin menu for a regular user");
        }

        WebClient client = browser();
        signOn(client, "USER0001");
        assertSentToTheMainMenu(client, client.send("POST", MENU, "key=F3"), "F3 sent by a regular user");

        WebClient administrator = browser();
        WebClient.Response page = arriveOnTheMenu(administrator, "ADMIN001");
        assertTransfersTo(choose(administrator, page, "01"), "COUSR00C", "ADMIN001");
    }

    /**
     * A user whose stored type is neither 'A' nor 'U' is no administrator either: for the types
     * 'X', a space and a lower-case 'a' the sign-on leads to the main menu, and the admin menu
     * asked for by GET or sent an option by POST leads there again, also with the state of an
     * administrator's page of the menu. Only the stored type 'A' opens the menu.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedLikeARegularUser() {
        WebClient administrator = browser();
        String ofAnAdministrator = inputs(arriveOnTheMenu(administrator, "ADMIN001")).get("state");

        for (String userId : List.of("TYPEX001", "TYPEBLNK", "TYPELOWA")) {
            WebClient client = browser();
            assertEquals(MAIN_MENU, path(signOn(client, userId).location()), userId + " is sent to the main menu");

            assertSentToTheMainMenu(client, client.get(MENU), "GET by " + userId);
            assertSentToTheMainMenu(client, client.send("POST", MENU, "OPTION=01&key=ENTER"), "POST by " + userId);
            assertSentToTheMainMenu(client, client.send("POST", MENU, WebClient.encode(
                    Map.of("OPTION", "01", "key", "ENTER", "state", ofAnAdministrator))),
                    "POST by " + userId + " with an administrator's page");
            assertFalse(opensTheMenu(client), userId + " opened the admin menu");
        }
        assertTrue(opensTheMenu(administrator), "the administrator's session no longer opens the menu");
    }

    /**
     * The session without a user id that Account View starts when it is used with nobody signed
     * on belongs to a regular user: the admin menu asked for from it leads to the main menu.
     */
    @Test
    void theSessionWithoutAUserIdIsRefusedLikeARegularUser() {
        WebClient client = browser();
        WebClient.Response handed = client.send("POST", ScreenCatalog.get().url("COACTVWC"), "key=F3");
        assertTrue(handed.isRedirect() && MAIN_MENU.equals(path(handed.location())),
                "Account View started with F3 does not hand over to the main menu (status " + handed.status() + ")");
        followed(client, handed);

        assertSentToTheMainMenu(client, client.get(MENU), "GET with no user id");
        assertSentToTheMainMenu(client, client.send("POST", MENU, "OPTION=01&key=ENTER"), "POST with no user id");
    }

    /**
     * A page of the admin menu kept from an administrator's session selects nothing once a
     * regular user has signed on in the same browser: sent back with option 1 and Enter, or
     * with F3, it leads to the main menu, and the regular user stays signed on.
     */
    @Test
    void aPageKeptFromAnAdministratorIsRefusedOnceARegularUserHasSignedOn() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheMenu(client, "ADMIN001");
        assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

        assertSentToTheMainMenu(client, choose(client, kept, "01"), "the kept page with option 1");
        assertSentToTheMainMenu(client, answer(client, kept, "F3", Map.of()), "the kept page with F3");
        assertFalse(opensTheMenu(client), "the regular user opened the admin menu");
    }

    /**
     * An administrator who signs on arrives on the menu with no message, nothing in OPTION and
     * the cursor in OPTION; the Enter of the sign-on is not an Enter on the menu. The same for
     * the second administrator.
     */
    @Test
    void anAdministratorsSignOnArrivesOnTheMenuWithNoMessage() {
        for (String userId : List.of("ADMIN001", "ADMIN002")) {
            WebClient client = browser();

            WebClient.Response page = arriveOnTheMenu(client, userId);

            assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
            assertTrue(hasFocus(tag(page, "OPTION")), "the cursor is in OPTION");
            assertEquals(userId, unsealed(inputs(page).get("state")).get("user"), "the page is made for the administrator");
        }
    }

    /**
     * An administrator's session that opens the menu by its address arrives anew: the menu with
     * no message and an empty OPTION. A reload after a refused number shows neither the message
     * nor the number, a reload after the not-installed answer neither, and parameters in the
     * address select nothing.
     */
    @Test
    void openingTheMenuByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        freshMenu(client, client.get(MENU));

        menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        freshMenu(client, client.get(MENU));

        menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED);
        page = freshMenu(client, client.get(MENU));

        WebClient.Response withParameters = client.get(MENU + "?OPTION=01&key=ENTER");
        assertEquals(200, withParameters.status(), "parameters in the address must select nothing");
        freshMenu(client, withParameters);
        assertTrue(opensTheMenu(client), "the session goes on");
        assertTransfersTo(choose(client, page, "01"), "COUSR00C", "ADMIN001");
    }

    /**
     * A request that brings back no page of the menu is an arrival, whatever it carries: with
     * no page state, with an empty or altered state, with the state of another administrator's
     * menu page or of another screen's page. Option 01 with Enter does not transfer, F3 does
     * not leave and does not end the session, F5 gets no invalid-key message.
     */
    @Test
    void aRequestThatBringsBackNoMenuPageIsAnArrival() {
        WebClient other = browser();
        String ofAnotherUser = inputs(arriveOnTheMenu(other, "ADMIN002")).get("state");

        for (String key : List.of("ENTER", "F3", "F5")) {
            WebClient client = browser();
            String own = inputs(arriveOnTheMenu(client, "ADMIN001")).get("state");
            String altered = own.substring(0, own.length() - 1) + (own.endsWith("A") ? "B" : "A");
            String ofAnotherScreen = inputs(client.get(SIGN_ON)).get("state");
            Map<String, String> states = new LinkedHashMap<>();
            states.put("no state", null);
            states.put("an empty state", "");
            states.put("an altered state", altered);
            states.put("the state of another administrator's page", ofAnotherUser);
            states.put("the state of another screen", ofAnotherScreen);

            for (Map.Entry<String, String> state : states.entrySet()) {
                Map<String, String> form = new LinkedHashMap<>();
                form.put("OPTION", "01");
                form.put("key", key);
                if (state.getValue() != null) {
                    form.put("state", state.getValue());
                }

                WebClient.Response answer = client.send("POST", MENU, WebClient.encode(form));

                freshMenu(client, answer);
                assertTrue(opensTheMenu(client), key + " with " + state.getKey() + " ended the session");
            }
        }
    }

    /**
     * The page of 'This option is not installed ...' is not a page whose key the menu receives:
     * the program returned with the context of a first entry, so whatever comes back from it is
     * an arrival. Sent back with Enter and option 1, with Enter and nothing touched, with F3,
     * with F5, with Clear, PA1 or PA2, or with no key at all, it shows the menu anew with no
     * message: no transfer, no exit, no invalid-key message, and the session goes on. Sent a
     * second time it gets the same answer. The page shown anew is the menu's again: option 1
     * sent from it transfers. The same after option 6.
     */
    @Test
    void thePageOfTheNotInstalledAnswerComesBackAsAnArrival() {
        for (String option : List.of("05", "06")) {
            for (String key : Arrays.asList("ENTER", "F3", "F5", "F12", "CLEAR", "PA1", "PA2", null)) {
                String sent = "the page of option " + option + " sent back with " + (key == null ? "no key" : key);
                WebClient client = browser();
                WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
                String id = session(client).getValue();
                WebClient.Response notInstalled = menuPage(client, choose(client, page, option), option, NOT_INSTALLED);

                boolean alone = key != null && List.of("CLEAR", "PA1", "PA2").contains(key);
                WebClient.Response answer = alone
                        ? keyAlone(client, notInstalled, key)
                        : answer(client, notInstalled, key, Map.of("OPTION", "01"));

                assertFalse(answer.isRedirect() && !MENU.equals(path(answer.location())),
                        sent + " led to " + answer.location());
                WebClient.Response anew = freshMenu(client, answer);
                assertEquals(id, session(client).getValue(), sent + ": session id");
                assertTrue(opensTheMenu(client), sent + " ended the session");

                freshMenu(client, answer(client, notInstalled, "ENTER", Map.of()));
                assertTransfersTo(choose(client, anew, "01"), "COUSR00C", "ADMIN001");
            }
        }
    }

    /**
     * Option 5 chosen again and again answers with the message and with the menu anew in turn,
     * each page sent back as the one before showed it; a refused number typed over the '05' is
     * not checked on that key and is refused on the next.
     */
    @Test
    void optionFiveChosenRepeatedlyAnswersWithTheMessageAndTheMenuInTurn() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED);
        page = freshMenu(client, choose(client, page, "05"));
        page = menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED);
        page = freshMenu(client, choose(client, page, "07"));
        menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
    }

    // ------------------------------------------------------------------ the keys

    /**
     * Each option from 1 to 4 transfers to the address of its program and hands over the menu
     * as the calling program, the administrator of the session and nothing else: no account,
     * no card, no selection. A single digit is the same option, and the session goes on.
     */
    @Test
    void eachOptionTransfersToItsProgramAndHandsOverOnlyTheMenu() {
        for (int option = 1; option <= TARGETS.size(); option++) {
            for (String typed : List.of("0" + option, Integer.toString(option))) {
                for (String userId : List.of("ADMIN001", "ADMIN002")) {
                    WebClient client = browser();
                    WebClient.Response page = arriveOnTheMenu(client, userId);

                    WebClient.Response answer = choose(client, page, typed);

                    assertTransfersTo(answer, TARGETS.get(option - 1), userId);
                    assertTrue(opensTheMenu(client), "option " + typed + " ended the session");
                }
            }
        }
    }

    /**
     * Options 5 and 6 name programs this application does not have: each is answered on the
     * menu with 'This option is not installed ...' in green, which is no error, OPTION showing
     * the number as two digits with the cursor, and no transfer; never a missing page and never
     * a server error. A single digit gets the same answer.
     */
    @Test
    void optionsFiveAndSixAreAnsweredOnTheMenu() {
        for (String typed : List.of("05", "5", "06", "6")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

            WebClient.Response answer = choose(client, page, typed);

            assertEquals(200, answer.status(), "option " + typed + " is answered with " + answer.status());
            WebClient.Response notInstalled = menuPage(client, answer, "0" + typed.charAt(typed.length() - 1), NOT_INSTALLED);
            assertEquals("success", attribute(tag(notInstalled, "ERRMSG"), "data-message-kind"), "option " + typed);
            assertTrue(hasFocus(tag(notInstalled, "OPTION")), "the cursor is in OPTION");
            assertTrue(opensTheMenu(client), "option " + typed + " ended the session");
        }
    }

    /**
     * F3 transfers to the sign-on program with nothing handed over, whatever OPTION holds: a
     * hand-over naming the menu and F3 would make sign-on show its sign-off text. The first
     * sign-on screen is shown instead.
     */
    @Test
    void f3LeavesForTheFirstSignOnScreenWithNothingHandedOver() {
        for (String typed : List.of("", "01", "ZZ")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

            WebClient.Response answer = answer(client, page, "F3", Map.of("OPTION", typed));

            assertLeavesForTheFirstSignOnScreen(client, answer);
        }

        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        assertLeavesForTheFirstSignOnScreen(client, answer(client, page, "F3", Map.of()));
    }

    /**
     * F3 ends the session: the cookie the administrator had no longer opens the menu or any
     * other screen that needs a sign-on, and a page of the menu sent back with it selects
     * nothing.
     */
    @Test
    void f3EndsTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on administrator has a session");

        assertTrue(sentToSignOn(answer(client, page, "F3", Map.of())), "F3 leaves for the sign-on screen");

        WebClient old = browserWith(cookie);
        assertTrue(sentToSignOn(old.get(MENU)), "the old session still opens the menu");
        for (String program : List.of("COMEN01C", "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C", "COTRN00C")) {
            assertTrue(sentToSignOn(old.get(ScreenCatalog.get().url(program))),
                    "the old session still opens " + program);
        }
        assertTrue(sentToSignOn(answer(old, page, "ENTER", Map.of("OPTION", "01"))),
                "a menu page of the ended session still selects");

        arriveOnTheMenu(client, "ADMIN001");
    }

    /**
     * Nothing else on the menu starts, ends or changes the session: after a refused number, an
     * invalid key, Clear, the not-installed answer, F3 sent from the page of that answer, and a
     * transfer by option 1, the session id is the one the sign-on gave, and the session still
     * opens the menu and is not sent away from the other administration screens.
     */
    @Test
    void nothingButF3ChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        String id = session(client).getValue();

        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        assertEquals(id, session(client).getValue(), "session id after a refused number");
        page = menuPage(client, answer(client, page, "F5", Map.of()), "07", INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after an invalid key");
        page = menuPage(client, keyAlone(client, page, "CLEAR"), "", INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after Clear");
        page = menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED);
        assertEquals(id, session(client).getValue(), "session id after the not-installed answer");
        page = freshMenu(client, answer(client, page, "F3", Map.of()));
        assertEquals(id, session(client).getValue(), "session id after F3 on the page of the not-installed answer");
        assertTransfersTo(choose(client, page, "01"), "COUSR00C", "ADMIN001");
        assertEquals(id, session(client).getValue(), "session id after a transfer");

        assertTrue(opensTheMenu(client), "the session still opens the menu");
        for (String program : TARGETS) {
            WebClient.Response administration = client.get(ScreenCatalog.get().url(program));
            assertFalse(administration.isRedirect() && List.of(SIGN_ON, MAIN_MENU).contains(path(administration.location())),
                    "the administrator is sent away from " + program + " to " + administration.location());
        }
    }

    /**
     * Every function key that is neither Enter nor F3 is answered on the menu with 'Invalid key
     * pressed. Please see below...' as an error; the valid option sent with it is shown again
     * and selects nothing, until Enter takes it.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        for (int key = 1; key <= 24; key++) {
            if (key == 3) {
                continue;
            }

            page = menuPage(client, answer(client, page, "F" + key, Map.of("OPTION", "01")), "01", INVALID_KEY);

            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), "F" + key);
        }
        assertTransfersTo(answer(client, page, "ENTER", Map.of()), "COUSR00C", "ADMIN001");
    }

    /**
     * A page sent back with no key at all, a blank key or a key that is no key is answered as
     * any other key: the invalid-key message, OPTION showing the '01' that came with it, no
     * transfer.
     */
    @Test
    void aMissingBlankOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        for (String key : Arrays.asList(null, "", "   ", "F0", "F25", "F99", "enter", "<script>")) {
            String sent = key == null ? "no key" : "key '" + key + "'";
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

            WebClient.Response answer = answer(client, page, key, Map.of("OPTION", "01"));

            assertFalse(answer.isRedirect(), sent + " transferred to " + answer.location());
            WebClient.Response refused = menuPage(client, answer, "01", INVALID_KEY);
            assertEquals("error", attribute(tag(refused, "ERRMSG"), "data-message-kind"), sent);
        }
    }

    /**
     * Clear, PA1 and PA2 have no button on the page. Sent as a terminal sends them, the key and
     * no field of the screen, each is answered with the invalid-key message and an empty
     * OPTION, on the menu as it arrived and after a refused number alike; an option sent
     * afterward is taken.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneAreInvalidKeys() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
            assertFalse(Pattern.compile("data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);

            page = menuPage(client, keyAlone(client, page, key), "", INVALID_KEY);
            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), key);

            page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
            page = menuPage(client, keyAlone(client, page, key), "", INVALID_KEY);
            assertTransfersTo(choose(client, page, "01"), "COUSR00C", "ADMIN001");
        }
    }

    // ------------------------------------------------------------------ the message, the cursor, the field

    /**
     * The kind of each message follows its color, and the cursor stays in OPTION: the menu as
     * it arrives has no message and no kind; 'Please enter a valid option number...' and
     * 'Invalid key pressed. Please see below...' are errors; 'This option is not installed ...'
     * is sent in green and is a success, never an error; the menu shown anew after it has no
     * kind, and a number refused after that is an error again.
     */
    @Test
    void theKindOfEachMessageFollowsItsColorAndTheCursorStaysInTheOption() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        assertKindAndCursor(page, null);

        assertKindAndCursor(page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION), "error");
        assertKindAndCursor(page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION), "error");
        assertKindAndCursor(page = menuPage(client, answer(client, page, "F5", Map.of()), "07", INVALID_KEY), "error");
        assertKindAndCursor(page = menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED), "success");
        assertKindAndCursor(page = freshMenu(client, answer(client, page, "ENTER", Map.of())), null);
        assertKindAndCursor(page = menuPage(client, choose(client, page, "06"), "06", NOT_INSTALLED), "success");
        assertKindAndCursor(page = freshMenu(client, answer(client, page, "ENTER", Map.of())), null);
        assertKindAndCursor(menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION), "error");
    }

    /** Asserts the kind of the message a page shows, none when {@code kind} is null, and that OPTION alone has the cursor. */
    private static void assertKindAndCursor(WebClient.Response page, String kind) {
        String message = "'" + shown(page, "ERRMSG") + "'";
        assertEquals(kind, attribute(tag(page, "ERRMSG"), "data-message-kind"), message);
        assertTrue(hasFocus(tag(page, "OPTION")), message + ": the cursor is not in OPTION");
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                message + ": exactly one field has the cursor");
    }

    /**
     * No message marks OPTION in error: after each answer the field is presented exactly as on
     * the menu that arrived, apart from the value it shows, and carries no aria-invalid.
     */
    @Test
    void noMessageMarksTheOptionInError() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        String asArrived = presentation(tag(page, "OPTION"));
        assertNull(attribute(asArrived, "aria-invalid"), "OPTION is marked on the menu as it arrives");
        List<WebClient.Response> answers = new ArrayList<>();

        answers.add(page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "AB"), "AB", INVALID_OPTION));
        answers.add(page = menuPage(client, answer(client, page, "F5", Map.of()), "AB", INVALID_KEY));
        answers.add(menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED));

        for (WebClient.Response answer : answers) {
            String message = shown(answer, "ERRMSG") + " with OPTION '" + shown(answer, "OPTION") + "'";
            String field = tag(answer, "OPTION");
            assertNull(attribute(field, "aria-invalid"), message + ": OPTION is marked invalid");
            assertEquals(asArrived, presentation(field), message + ": OPTION is not presented as on the menu that arrived");
        }
    }

    /**
     * The page carries every field of map COADM1A once, the six empty lines and the empty
     * message line included, and every literal of the map as text; OPTION is the one input,
     * with a label a person can read and room for two characters; nothing is a password field;
     * there is a button for Enter, for F3 and for every other function key.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        MapConformance.assertPage("COADM01C", page.body());

        List<String> fields = new ArrayList<>(List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME"));
        for (int line = 1; line <= 12; line++) {
            fields.add(String.format("OPTN%03d", line));
        }
        fields.addAll(List.of("OPTION", "ERRMSG"));
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    field + " is on the page once");
            boolean input = tag(page, field).toLowerCase().startsWith("<input");
            assertEquals(field.equals("OPTION"), input, field + (input ? " is an input" : " is no input"));
        }
        assertFalse(page.body().contains("type=\"password\""), "the menu has no hidden field");

        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Admin Menu", "Please select an option :",
                "ENTER=Continue F3=Exit")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        List<String> keys = new ArrayList<>(List.of("ENTER"));
        for (int n = 1; n <= 24; n++) {
            keys.add("F" + n);
        }
        for (String key : keys) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
        String option = tag(page, "OPTION");
        Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(option, "id") + "\"[^>]*>([^<]*)")
                .matcher(page.body());
        assertTrue(label.find(), "OPTION has no label");
        assertFalse(label.group(1).isBlank(), "OPTION has an empty label");
        assertFalse(label.group(1).contains("OPTION"), "OPTION is labeled with its map name");
        assertEquals("2", attribute(option, "maxlength"), "OPTION holds two characters");
    }

    // ------------------------------------------------------------------ what OPTION may hold

    /**
     * A page that comes back with nothing in OPTION, or without OPTION at all, is a field with
     * nothing in it: 'Please enter a valid option number...', OPTION still empty.
     */
    @Test
    void anEmptyOrMissingOptionIsAFieldWithNothingInIt() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        Map<String, String> form = inputs(page);
        form.remove("OPTION");
        form.put("key", "ENTER");
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "", INVALID_OPTION);
    }

    /**
     * An option erased after the program had put a value in the field is a field with nothing
     * in it, whatever it showed: erased after a refused 07 it is refused as an empty field and
     * OPTION is empty, not '07'; the same after a refused 00; and a '01' still shown after an
     * invalid key, erased, is refused and does not open the user list.
     */
    @Test
    void anOptionErasedAfterTheProgramPutAValueInItIsNoOption() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        page = menuPage(client, choose(client, page, "0"), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "01")), "01", INVALID_KEY);
        WebClient.Response answer = choose(client, page, "");
        assertFalse(answer.isRedirect(), "the erased '01' transferred to " + answer.location());
        menuPage(client, answer, "", INVALID_OPTION);
    }

    /**
     * Spaces in OPTION are read as zeros: two spaces, one space, an option typed and blanked
     * with spaces and a refused number blanked with spaces each come back as '00' with 'Please
     * enter a valid option number...'; nothing of an option typed before is left and option 1
     * is not taken.
     */
    @Test
    void spacesInTheOptionAreReadAsZero() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, choose(client, page, "  "), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, " "), "00", INVALID_OPTION);

        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "01")), "01", INVALID_KEY);
        WebClient.Response answer = choose(client, page, "  ");
        assertFalse(answer.isRedirect(), "the blanked '01' transferred to " + answer.location());
        page = menuPage(client, answer, "00", INVALID_OPTION);

        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        menuPage(client, choose(client, page, "  "), "00", INVALID_OPTION);
    }

    /**
     * Letters are no option number: 'A', 'AB', 'a', 'ZZ', 'X', 'D' and 'E' are each refused
     * with 'Please enter a valid option number...' and no transfer, and OPTION shows the two
     * characters the program read, a single letter moved to the right behind a zero.
     */
    @Test
    void lettersAreRefusedAndShownAsTheProgramReadThem() {
        Map<String, String> read = new LinkedHashMap<>();
        read.put("A", "0A");
        read.put("AB", "AB");
        read.put("a", "0a");
        read.put("ZZ", "ZZ");
        read.put("X", "0X");
        read.put("D", "0D");
        read.put("E", "0E");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        for (Map.Entry<String, String> letters : read.entrySet()) {
            WebClient.Response answer = choose(client, page, letters.getKey());

            assertFalse(answer.isRedirect(), "'" + letters.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, letters.getValue(), INVALID_OPTION);
        }
    }

    /**
     * A valid digit beside a letter selects nothing, whichever position holds the letter:
     * '1A', 'A1' and '4x' are refused and shown as typed; neither the user list nor User Delete
     * is opened.
     */
    @Test
    void aDigitBesideALetterIsRefused() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        for (String typed : List.of("1A", "A1", "4x", "5E")) {
            WebClient.Response answer = choose(client, page, typed);

            assertFalse(answer.isRedirect(), "'" + typed + "' transferred to " + answer.location());
            page = menuPage(client, answer, typed, INVALID_OPTION);
        }
    }

    /**
     * Signs, decimal points and other marks are no part of an option number, before or behind a
     * digit or alone: each is refused and shown as the program read it; '-1' and '1-' are not
     * option 1, '.5' not option 5, '$4' and '4,' not option 4.
     */
    @Test
    void signsAndMarksAreRefused() {
        Map<String, String> read = new LinkedHashMap<>();
        read.put("-1", "-1");
        read.put("+1", "+1");
        read.put(".5", ".5");
        read.put("$4", "$4");
        read.put("1.", "1.");
        read.put("1-", "1-");
        read.put("4,", "4,");
        read.put("-", "0-");
        read.put(".", "0.");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        for (Map.Entry<String, String> marks : read.entrySet()) {
            WebClient.Response answer = choose(client, page, marks.getKey());

            assertFalse(answer.isRedirect(), "'" + marks.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, marks.getValue(), INVALID_OPTION);
        }
    }

    /**
     * A short value reaches the program moved to the right and filled with zeros, and an
     * invalid key shows it that way: '0' sent with F5 comes back as '00' and '1' as '01'. The
     * '01' is then there for Enter, which transfers to the user list.
     */
    @Test
    void aSingleDigitSentWithAnInvalidKeyComesBackAsTwoDigits() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "0")), "00", INVALID_KEY);
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "1")), "01", INVALID_KEY);

        assertTransfersTo(answer(client, page, "ENTER", Map.of()), "COUSR00C", "ADMIN001");
    }

    /**
     * A single space is a short value as well: sent with an invalid key it reaches the program
     * as a zero and a space, and OPTION shows the zero. Left in the field for Enter it is read
     * as 00 and refused with 'Please enter a valid option number...'.
     */
    @Test
    void aSingleSpaceSentWithAnInvalidKeyComesBackAsAZero() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        WebClient.Response answer = answer(client, page, "F5", Map.of("OPTION", " "));
        assertFalse(answer.isRedirect(), "the space transferred to " + answer.location());
        page = menuPage(client, answer, "0", INVALID_KEY);

        menuPage(client, answer(client, page, "ENTER", Map.of()), "00", INVALID_OPTION);
    }

    /**
     * An option that is no number changes no record either: after spaces, an option erased
     * behind a refused number, letters, a letter or a mark beside a digit, a mark alone and a
     * single digit sent with an invalid key, every record of the user, account, card,
     * cross-reference, customer and transaction files is byte for byte what it was.
     */
    @Test
    void anOptionThatIsNoNumberChangesNoRecord() {
        Map<String, Integer> onFile = new LinkedHashMap<>();
        onFile.put("USRSEC", 17);
        onFile.put("ACCTDAT", 1);
        onFile.put("CARDDAT", 1);
        onFile.put("CCXREF", 1);
        onFile.put("CUSTDAT", 1);
        onFile.put("TRANSACT", 1);
        for (Map.Entry<String, Integer> file : onFile.entrySet()) {
            assertNotNull(recordsOnFile.get(file.getKey()), file.getKey() + " is not among the data files");
            assertEquals(file.getValue(), recordsOnFile.get(file.getKey()).size(), "records of " + file.getKey());
        }
        Map<String, String> read = new LinkedHashMap<>();
        read.put("  ", "00");
        read.put(" ", "00");
        read.put("07", "07");
        read.put("", "");
        read.put("A", "0A");
        read.put("AB", "AB");
        read.put("a", "0a");
        read.put("ZZ", "ZZ");
        read.put("X", "0X");
        read.put("1A", "1A");
        read.put("4x", "4x");
        read.put("1.", "1.");
        read.put("1-", "1-");
        read.put("4,", "4,");
        read.put("-", "0-");
        read.put(".", "0.");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        for (Map.Entry<String, String> option : read.entrySet()) {
            WebClient.Response answer = choose(client, page, option.getKey());

            assertNoRecordChanged("when '" + option.getKey() + "' was sent");
            assertFalse(answer.isRedirect(), "'" + option.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, option.getValue(), INVALID_OPTION);
        }
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "1")), "01", INVALID_KEY);
        assertNoRecordChanged("when '1' was sent with F5");
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "0")), "00", INVALID_KEY);
        assertNoRecordChanged("when '0' was sent with F5");

        assertLeavesForTheFirstSignOnScreen(client, answer(client, page, "F3", Map.of()));
        assertNoRecordChanged("after the exit to sign-on");
    }

    /**
     * A value longer than the field is cut to its first two characters before the program sees
     * it: '123' is refused as 12, '006' as 00, '051' is answered as option 5, and '011' is
     * option 1.
     */
    @Test
    void anOptionLongerThanTwoCharactersIsCutToTwo() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, choose(client, page, "123"), "12", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "006"), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "9".repeat(5000)), "99", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "051"), "05", NOT_INSTALLED);
        page = freshMenu(client, answer(client, page, "ENTER", Map.of()));

        assertTransfersTo(choose(client, page, "011"), "COUSR00C", "ADMIN001");
    }

    /**
     * Characters a terminal cannot send are data that is not a number: each is refused with
     * 'Please enter a valid option number...' on a page, with no transfer.
     */
    @Test
    void charactersATerminalCannotSendAreRefused() {
        for (String typed : List.of("\u65e5\u672c", "\u03a9\u20ac", "\ud83d\ude00", "1\u0007", "\u001b4", "\u00e9\u00fc")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

            WebClient.Response answer = choose(client, page, typed);

            assertTrue(answer.status() < 500, "the characters are answered with " + answer.status());
            assertFalse(answer.isRedirect(), "the characters transferred to " + answer.location());
            WebClient.Response refused = followed(client, answer);
            assertEquals("COADM01C", refused.program(), "the menu is shown");
            assertEquals(INVALID_OPTION, shown(refused, "ERRMSG"));
        }
    }

    // ------------------------------------------------------------------ what a page may bring back

    /**
     * Only OPTION is taken from a page that comes back. Values sent for the header, the option
     * lines and the message are ignored: the answer shows CA00 and COADM01C, the six lines of
     * the table, the seventh to twelfth lines empty and the program's own message.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("TRNNAME", "CM00");
        typed.put("PGMNAME", "COMEN01C");
        typed.put("TITLE01", "Another title");
        typed.put("TITLE02", "Another title");
        typed.put("CURDATE", "12/31/99");
        typed.put("CURTIME", "23:59:59");
        typed.put("OPTN001", "99. Anything");
        typed.put("OPTN007", "07. More");
        typed.put("OPTN012", "12. More");
        typed.put("ERRMSG", "anything");
        typed.put("OPTION", "07");

        WebClient.Response answer = answer(client, page, "ENTER", typed);

        WebClient.Response refused = menuPage(client, answer, "07", INVALID_OPTION);
        assertEquals("COADM01C", shown(refused, "PGMNAME"));
    }

    /**
     * No protected field is taken from a shown page of the menu, in any state of it. A changed
     * value is sent for each of the nineteen, the six header fields, all twelve option lines
     * and the message line, together with the state of the page that was shown, and every
     * answer is the ordinary one: after a refused number, an invalid key, Enter with nothing in
     * OPTION and the not-installed answer the page shows CA00 and COADM01C, the two titles, the
     * date and time of the moment, the six lines of the table, the seventh to twelfth lines
     * empty and the program's own message, with all nineteen fields protected and no record
     * changed. The page of the not-installed answer comes back as an arrival all the same.
     * Option 5 is not taken for the user list although its line said so, option 2 transfers to
     * User Add although its line named another program, and F3 leaves for the sign-on screen.
     */
    @Test
    void aChangedValueForEveryProtectedFieldOfAShownPageIsIgnored() {
        Map<String, String> changed = new LinkedHashMap<>();
        changed.put("TRNNAME", "CM00");
        changed.put("TITLE01", "Another first title");
        changed.put("CURDATE", "12/31/99");
        changed.put("PGMNAME", "COMEN01C");
        changed.put("TITLE02", "Another second title");
        changed.put("CURTIME", "23:59:59");
        changed.put("OPTN001", "01. User Delete (Security)");
        changed.put("OPTN002", "02. User Update (Security)");
        changed.put("OPTN003", "03. User List (Security)");
        changed.put("OPTN004", "04. User Add (Security)");
        changed.put("OPTN005", "05. User List (Security)");
        changed.put("OPTN006", "06. User Add (Security)");
        changed.put("OPTN007", "07. User List (Security)");
        changed.put("OPTN008", "08. User Add (Security)");
        changed.put("OPTN009", "09. User Update (Security)");
        changed.put("OPTN010", "10. User Delete (Security)");
        changed.put("OPTN011", "11. User List (Security)");
        changed.put("OPTN012", "12. User Add (Security)");
        changed.put("ERRMSG", "A message of the page");
        assertEquals(PROTECTED_FIELDS.size(), changed.size(), "a changed value for each protected field");
        assertTrue(changed.keySet().containsAll(PROTECTED_FIELDS), "a changed value for each protected field");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
        for (String field : PROTECTED_FIELDS) {
            assertFalse(changed.get(field).equals(shown(page, field).strip()), field + " is sent as the page shows it");
        }

        page = menuPage(client, answer(client, page, "ENTER", with(changed, "07")), "07", INVALID_OPTION);
        page = menuPage(client, answer(client, page, "F5", changed), "07", INVALID_KEY);
        page = menuPage(client, answer(client, page, "ENTER", with(changed, "")), "", INVALID_OPTION);
        page = menuPage(client, answer(client, page, "ENTER", with(changed, "05")), "05", NOT_INSTALLED);
        page = freshMenu(client, answer(client, page, "ENTER", with(changed, "01")));

        assertTransfersTo(answer(client, page, "ENTER", with(changed, "02")), "COUSR01C", "ADMIN001");
        assertNoRecordChanged("when option 2 was sent with changed protected fields");
        page = freshMenu(client, client.get(MENU));
        assertLeavesForTheFirstSignOnScreen(client, answer(client, page, "F3", changed));
    }

    /** The given values and what is typed into OPTION, as one set of fields to send. */
    private static Map<String, String> with(Map<String, String> values, String option) {
        Map<String, String> sent = new LinkedHashMap<>(values);
        sent.put("OPTION", option);
        return sent;
    }

    /**
     * The option is resolved against the program's table, never against text of the page: a
     * page whose first line was altered still leads to the user list for 01, and one whose
     * seventh line was filled still refuses 07.
     */
    @Test
    void anOptionIsResolvedAgainstTheTableNotThePage() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        page = menuPage(client, answer(client, page, "ENTER", Map.of("OPTION", "07", "OPTN007", "07. User List (Security)")),
                "07", INVALID_OPTION);

        assertTransfersTo(answer(client, page, "ENTER", Map.of("OPTION", "01", "OPTN001", "01. User Delete (Security)")),
                "COUSR00C", "ADMIN001");
    }

    /**
     * Two pages of the menu in one session are independent: a number refused in one leaves the
     * other as it was, and Enter with nothing touched on the first still answers for its own
     * 07. The not-installed answer in one page does not make the other page's next key an
     * arrival: option 1 sent from the other still transfers, while the page of the answer
     * itself comes back as an arrival.
     */
    @Test
    void twoPagesOfTheMenuInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheMenu(client, "ADMIN001");
        WebClient.Response second = freshMenu(client, client.get(MENU));

        first = menuPage(client, choose(client, first, "07"), "07", INVALID_OPTION);

        assertTransfersTo(choose(client, second, "01"), "COUSR00C", "ADMIN001");
        menuPage(client, answer(client, first, "ENTER", Map.of()), "07", INVALID_OPTION);
        menuPage(client, answer(client, second, "ENTER", Map.of()), "", INVALID_OPTION);

        WebClient.Response notInstalled = menuPage(client, choose(client, first, "05"), "05", NOT_INSTALLED);

        assertTransfersTo(choose(client, second, "01"), "COUSR00C", "ADMIN001");
        menuPage(client, answer(client, first, "ENTER", Map.of()), "07", INVALID_OPTION);
        freshMenu(client, choose(client, notInstalled, "01"));
    }

    /**
     * Parameters the screen does not have are ignored, an empty request is answered with the
     * menu as an arrival, and the same page sent twice gets the same answer twice: 07 is
     * refused twice, 01 transfers twice, 05 is answered twice.
     */
    @Test
    void unknownParametersAnEmptyRequestAndARepeatedSubmitAreAnsweredAsUsual() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");

        assertTransfersTo(answer(client, page, "ENTER", Map.of("OPTION", "01", "NOSUCHFIELD", "x", "id", "1")),
                "COUSR00C", "ADMIN001");

        freshMenu(client, client.send("POST", MENU, ""));

        Map<String, String> form = inputs(page);
        form.putAll(Map.of("OPTION", "07", "key", "ENTER"));
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "07", INVALID_OPTION);
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "07", INVALID_OPTION);

        form.put("OPTION", "01");
        assertTransfersTo(client.send("POST", MENU, WebClient.encode(form)), "COUSR00C", "ADMIN001");
        assertTransfersTo(client.send("POST", MENU, WebClient.encode(form)), "COUSR00C", "ADMIN001");

        form.put("OPTION", "05");
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "05", NOT_INSTALLED);
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "05", NOT_INSTALLED);
    }

    /**
     * A page of the menu sent with PUT, PATCH or DELETE selects nothing: the option 01 it
     * carries does not transfer, the answer is no server error, and the administrator stays
     * signed on.
     */
    @Test
    void aPageSentWithAnotherMethodSelectsNothing() {
        for (String method : List.of("PUT", "PATCH", "DELETE")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "ADMIN001");
            Map<String, String> form = inputs(page);
            form.putAll(Map.of("OPTION", "01", "key", "ENTER"));

            WebClient.Response answer = client.send(method, MENU, WebClient.encode(form));

            assertTrue(answer.status() < 500, method + " is answered with " + answer.status());
            assertFalse(answer.isRedirect() && ScreenCatalog.get().url("COUSR00C").equals(path(answer.location())),
                    method + " selected option 1");
            assertTrue(opensTheMenu(client), method + " ended the session");
        }
    }

    /**
     * Whatever is sent back as the answer to a page of the menu gets a page of the application:
     * to the menu as it arrives, to the menu a refused number left, and to the page of the
     * not-installed answer.
     */
    @Test
    void hostileAnswersToAPageOfTheMenuGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COADM01C", MENU,
                HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", MENU));
        HostileInput.assertEveryAnswerGetsAPage("COADM01C", MENU,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", MENU).get()
                        .answer(MENU, "ENTER", Map.of("OPTION", "07")));
        HostileInput.assertEveryAnswerGetsAPage("COADM01C", MENU,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", MENU).get()
                        .answer(MENU, "ENTER", Map.of("OPTION", "05")));
    }

    /**
     * The menu reads no file: with the signed-on administrator's record deleted from the user
     * file between two requests it answers as before and its options still transfer.
     */
    @Test
    void theAdministratorsRecordDeletedBetweenTwoRequestsChangesNothing() throws Exception {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN002");
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dir).toString())) {
            users.openIO("USRSEC");
            byte[] key = "ADMIN002".getBytes(StandardCharsets.ISO_8859_1);
            users.readAt(key);
            users.delete(key);
        }
        recordsOnFile = DataDump.of(dir);
        assertEquals(16, recordsOnFile.get("USRSEC").size(), "one of the seventeen users is gone from the user file");

        page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        page = menuPage(client, answer(client, page, "F5", Map.of()), "07", INVALID_KEY);
        page = menuPage(client, choose(client, page, "05"), "05", NOT_INSTALLED);
        page = freshMenu(client, answer(client, page, "ENTER", Map.of()));

        assertTransfersTo(choose(client, page, "01"), "COUSR00C", "ADMIN002");
        assertNotNull(session(client), "the session goes on");
        assertTrue(opensTheMenu(client), "the administrator is sent away from the menu");
    }

    /**
     * Nor is the user type read again: with the signed-on administrator's record rewritten as
     * that of a regular user between two requests, the menu answers as before, its options
     * still transfer, and nobody is sent to the main menu.
     */
    @Test
    void theAdministratorsTypeChangedBetweenTwoRequestsChangesNothing() throws Exception {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "ADMIN002");
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dir).toString())) {
            users.openIO("USRSEC");
            UserRecord record = UserRecord.decode(users.readAt("ADMIN002".getBytes(StandardCharsets.ISO_8859_1)));
            record.setType("U");
            users.rewrite(record.encode());
        }
        recordsOnFile = DataDump.of(dir);

        page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "07"), "07", INVALID_OPTION);
        page = menuPage(client, answer(client, page, "F5", Map.of()), "07", INVALID_KEY);

        assertTransfersTo(choose(client, page, "02"), "COUSR01C", "ADMIN002");
        assertTrue(opensTheMenu(client), "the administrator is sent away from the menu");
    }
}
