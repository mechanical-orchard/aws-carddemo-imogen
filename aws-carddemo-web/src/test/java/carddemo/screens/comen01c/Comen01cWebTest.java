package carddemo.screens.comen01c;

import static carddemo.screens.comen01c.Comen01cConversation.INVALID_KEY;
import static carddemo.screens.comen01c.Comen01cConversation.INVALID_OPTION;
import static carddemo.screens.comen01c.Comen01cConversation.NOT_INSTALLED;
import static carddemo.screens.comen01c.Comen01cConversation.OPTION_LINES;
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
 * What the main menu (COMEN01C) must do as a web page and a terminal never shows: which
 * requests reach it at all, the session F3 ends and nothing else changes, where each option is
 * sent and what it carries, the cursor and the kind of each message, and what is made of input
 * a browser can send and a terminal cannot. Expected texts and states are those of the COBOL
 * program, of map COMEN1A and of the option table COMEN02Y.
 */
class Comen01cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");

    /** The program each option number from 1 to 10 transfers to (COMEN02Y). */
    private static final List<String> TARGETS = List.of(
            "COACTVWC", "COACTUPC", "COCRDLIC", "COCRDSLC", "COCRDUPC",
            "COTRN00C", "COTRN01C", "COTRN02C", "CORPT00C", "COBIL00C");

    /** The nineteen fields of map COMEN1A that are ASKIP: nothing can be typed into them in any state. */
    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME",
            "OPTN001", "OPTN002", "OPTN003", "OPTN004", "OPTN005", "OPTN006",
            "OPTN007", "OPTN008", "OPTN009", "OPTN010", "OPTN011", "OPTN012", "ERRMSG");

    /** The administration programs: the administration menu and the four user screens behind it. */
    private static final List<String> ADMINISTRATION = List.of("COADM01C", "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    /** How OPTION was presented on the menu each browser first arrived on, its value left out. */
    private static final Map<WebClient, String> OPTION_AS_ARRIVED = new WeakHashMap<>();

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "comen01c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        writeUsers();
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
    void usersOnFile() {
        writeUsers();
    }

    /**
     * The menu writes nothing (COMEN01C has no WRITE, REWRITE or DELETE and no queue): whatever
     * a test sent, every record of every data file is what it was before.
     */
    @AfterEach
    void noRecordChanged() {
        assertNoRecordChanged("at the end of the test");
    }

    /**
     * Writes the six data files anew: the users, and the accounts, customers, cards and
     * transactions every test of the menu starts with.
     */
    private static void writeUsers() {
        ScreenData data = new ScreenData(dir);
        Comen01cConversation.records(data);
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
     * does: the target, the user the session belongs to, COMEN01C as the program handing over
     * with Enter as the key of the task, and nothing selected.
     */
    private static void assertTransfersTo(WebClient.Response answer, String toProgram, String userId) {
        assertHandsOver(answer, toProgram, userId, "COMEN01C", "ENTER");
    }

    /**
     * Asserts a transfer and what it carries, as the communication area of the original does:
     * the address of the target program, the user id handed on, the program handing over, the
     * key of the task, and no account, card or selection.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsOver(WebClient.Response answer, String toProgram, String userId,
            String fromProgram, String key) {
        assertTrue(answer.isRedirect(), "no transfer to " + toProgram + " (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url(toProgram), path(answer.location()), "address of " + toProgram);
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals(toProgram, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals(fromProgram, handover.get("fromProgram"), "program handing over");
        assertEquals(key, handover.get("key"), "key of the task");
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

    // ------------------------------------------------------------------ what a browser sends

    /** Signs a user on at the sign-on screen; the answer is the transfer to the user's menu, not followed. */
    private static WebClient.Response signOn(WebClient client, String userId) {
        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("USERID", userId, "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(taken.isRedirect(), "the sign-on screen did not take " + userId + " on (status " + taken.status() + ")");
        return taken;
    }

    /** Signs a regular user on and follows the transfer: the menu as it arrives. */
    private static WebClient.Response arriveOnTheMenu(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(MENU, path(taken.location()), userId + " is sent to the main menu");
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

    /**
     * The menu page an answer leads to, as every send of the menu looks: CM00 and COMEN01C in
     * the header, the eleven option lines and the empty twelfth, what OPTION shows and the whole
     * message. Fails when the answer is another page.
     *
     * <p>The program moves nothing to an attribute, color or highlight of the map and places
     * no cursor of its own, so every send also has the state of the page: OPTION the one field
     * that can be typed into, with the cursor, presented as on the menu this browser arrived on;
     * the nineteen other fields protected; nothing hidden; a message an error and no message no
     * kind of message ({@link #assertPageState}). And the program writes nothing: no record of
     * any data file has changed when the page is shown.
     */
    private static WebClient.Response menuPage(WebClient client, WebClient.Response answer, String option,
            String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COMEN01C", page.program(), "the menu is shown");
        assertEquals("CM00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
        for (int line = 1; line <= OPTION_LINES.size(); line++) {
            assertEquals(OPTION_LINES.get(line - 1), shown(page, String.format("OPTN%03d", line)), "option line " + line);
        }
        assertEquals("", shown(page, "OPTN012"), "the twelfth line is empty");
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
     * The state of a page of the menu, which is that of map COMEN1A in every answer: each of the
     * twenty fields on the page once; OPTION an input that can be typed into, shown, not marked
     * in error, and the one field with the cursor (ATTRB=(FSET,IC,NORM,NUM,UNPROT)); the six
     * header fields, the twelve option lines and the message line protected and shown (ASKIP,
     * none of them DRK); the message line an error when it shows a message (COLOR=RED, and the
     * one color the program moves is DFHRED) and of no kind when it shows none.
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

        assertEquals(message.isEmpty() ? null : "error", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                state + ": kind of the message");
    }

    /** The menu as an arrival shows it: nothing in OPTION, no message and no kind of message, the cursor in OPTION. */
    private static WebClient.Response freshMenu(WebClient client, WebClient.Response answer) {
        WebClient.Response page = menuPage(client, answer, "", "");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
        assertTrue(hasFocus(tag(page, "OPTION")), "the cursor is in OPTION");
        OPTION_AS_ARRIVED.putIfAbsent(client, presentation(tag(page, "OPTION")));
        return page;
    }

    private static boolean opensTheMenu(WebClient client) {
        WebClient.Response page = client.get(MENU);
        return page.status() == 200 && "COMEN01C".equals(page.program());
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
    }

    // ------------------------------------------------------------------ which requests reach the menu

    /**
     * The menu needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen with nothing
     * handed over, and the option and key it carries select nothing: the user who then signs on
     * arrives on the menu, not on the transaction list.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOn() {
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, MENU, "OPTION=06&key=ENTER")
                    : client.send(method, MENU + "?OPTION=06&key=ENTER", null);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertFalse(answer.location().contains(Navigation.PARAMETER + "="),
                    method + ": the menu hands something over to sign-on: " + answer.location());
            assertFalse(opensTheMenu(client), method + " opened the menu");

            arriveOnTheMenu(client, "USER0001");
        }
    }

    /**
     * A key sent to the menu with no session is not looked at, as the program started with no
     * communication area looks at no key: Enter, F3, F5, Clear, PA1 and PA2 each end on the
     * first sign-on screen with no message; F3 does not show the sign-off text. The user who
     * signs on there arrives on the menu, where F5 is then the menu's invalid key.
     */
    @Test
    void aKeySentWithoutASessionEndsOnTheFirstSignOnScreen() {
        for (String key : List.of("ENTER", "F3", "F5", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", MENU, "key=" + key);

            assertLeavesForTheFirstSignOnScreen(client, answer);
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");
            if (key.equals("F5")) {
                menuPage(client, answer(client, page, key, Map.of()), "", INVALID_KEY);
            }
        }
    }

    /**
     * A session nobody signed on in is no signed-on session: having opened the sign-on screen
     * does not open the menu. Once a user has signed on in it, the menu opens.
     */
    @Test
    void aSessionNobodySignedOnInDoesNotOpenTheMenu() {
        WebClient client = browser();
        client.get(SIGN_ON);

        assertLeavesForTheFirstSignOnScreen(client, client.get(MENU));
        assertLeavesForTheFirstSignOnScreen(client, client.send("POST", MENU, "OPTION=06&key=ENTER"));

        arriveOnTheMenu(client, "USER0001");
        assertTrue(opensTheMenu(client), "a signed-on session does not open the menu");
    }

    /**
     * A regular user who signs on arrives on the menu with no message, nothing in OPTION and
     * the cursor in OPTION; the Enter of the sign-on is not an Enter on the menu.
     */
    @Test
    void aSignOnArrivesOnTheMenuWithNoMessage() {
        WebClient client = browser();

        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                "exactly one field has the cursor");
    }

    /**
     * A signed-on session that opens the menu by its address arrives anew: the menu with no
     * message and an empty OPTION. A reload after a refused number shows neither the message
     * nor the number, and parameters in the address select nothing.
     */
    @Test
    void openingTheMenuByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        freshMenu(client, client.get(MENU));

        menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
        freshMenu(client, client.get(MENU));

        WebClient.Response withParameters = client.get(MENU + "?OPTION=06&key=ENTER");
        assertEquals(200, withParameters.status(), "parameters in the address must select nothing");
        freshMenu(client, withParameters);
        assertTrue(opensTheMenu(client), "the session goes on");
    }

    /**
     * A request that brings back no page of the menu is an arrival, whatever it carries: with
     * no page state, with an altered state, with the state of another user's menu page or of
     * another screen's page. Option 06 with Enter does not transfer, F3 does not leave and does
     * not end the session, F5 gets no invalid-key message.
     */
    @Test
    void aRequestThatBringsBackNoMenuPageIsAnArrival() {
        WebClient other = browser();
        String ofAnotherUser = inputs(arriveOnTheMenu(other, "USER0002")).get("state");

        for (String key : List.of("ENTER", "F3", "F5")) {
            WebClient client = browser();
            String own = inputs(arriveOnTheMenu(client, "USER0001")).get("state");
            String altered = own.substring(0, own.length() - 1) + (own.endsWith("A") ? "B" : "A");
            String ofAnotherScreen = inputs(client.get(SIGN_ON)).get("state");
            Map<String, String> states = new LinkedHashMap<>();
            states.put("no state", null);
            states.put("an empty state", "");
            states.put("an altered state", altered);
            states.put("the state of another user's page", ofAnotherUser);
            states.put("the state of another screen", ofAnotherScreen);

            for (Map.Entry<String, String> state : states.entrySet()) {
                Map<String, String> form = new LinkedHashMap<>();
                form.put("OPTION", "06");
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

    // ------------------------------------------------------------------ the keys

    /**
     * Each option from 1 to 10 transfers to the address of its program and hands over the menu
     * as the calling program, the user of the session and nothing else: no account, no card,
     * no selection. A single digit is the same option.
     */
    @Test
    void eachOptionTransfersToItsProgramAndHandsOverOnlyTheMenu() {
        for (int option = 1; option <= TARGETS.size(); option++) {
            List<String> forms = option < 10
                    ? List.of(String.format("%02d", option), Integer.toString(option))
                    : List.of(Integer.toString(option));
            for (String typed : forms) {
                WebClient client = browser();
                WebClient.Response page = arriveOnTheMenu(client, "USER0001");

                WebClient.Response answer = choose(client, page, typed);

                assertTransfersTo(answer, TARGETS.get(option - 1), "USER0001");
                assertTrue(opensTheMenu(client), "option " + typed + " ended the session");
            }
        }
    }

    /**
     * Option 11 names a program this application does not have: the menu answers with 'This
     * option Pending Authorization View is not installed...' as an error, OPTION '11' with the
     * cursor, and no transfer; the same on the next Enter with nothing touched.
     */
    @Test
    void optionElevenIsAnsweredOnTheMenu() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        WebClient.Response answer = choose(client, page, "11");

        assertTrue(answer.status() < 500, "option 11 is answered with " + answer.status());
        WebClient.Response refused = menuPage(client, answer, "11", NOT_INSTALLED);
        assertEquals("error", attribute(tag(refused, "ERRMSG"), "data-message-kind"));
        assertTrue(hasFocus(tag(refused, "OPTION")), "the cursor is in OPTION");
        menuPage(client, answer(client, refused, "ENTER", Map.of()), "11", NOT_INSTALLED);
    }

    /**
     * F3 transfers to the sign-on program with nothing handed over, whatever OPTION holds: a
     * hand-over naming the menu and F3 would make sign-on show its sign-off text. The first
     * sign-on screen is shown instead.
     */
    @Test
    void f3LeavesForTheFirstSignOnScreenWithNothingHandedOver() {
        for (String typed : List.of("", "06", "ZZ")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");

            WebClient.Response answer = answer(client, page, "F3", Map.of("OPTION", typed));

            assertLeavesForTheFirstSignOnScreen(client, answer);
        }
    }

    /**
     * F3 ends the session: the cookie the user had no longer opens the menu or any other screen
     * that needs a sign-on, and a page of the menu sent back with it selects nothing.
     */
    @Test
    void f3EndsTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on user has a session");

        assertTrue(sentToSignOn(answer(client, page, "F3", Map.of())), "F3 leaves for the sign-on screen");

        WebClient old = browserWith(cookie);
        assertTrue(sentToSignOn(old.get(MENU)), "the old session still opens the menu");
        for (String program : List.of("COTRN00C", "COTRN01C", "COTRN02C", "COBIL00C", "CORPT00C")) {
            assertTrue(sentToSignOn(old.get(ScreenCatalog.get().url(program))),
                    "the old session still opens " + program);
        }
        assertTrue(sentToSignOn(answer(old, page, "ENTER", Map.of("OPTION", "06"))),
                "a menu page of the ended session still selects");
    }

    /**
     * Nothing else on the menu starts, ends or changes the session: after a refused number, an
     * invalid key, Clear and a transfer by option 6 the session id is the one the sign-on gave,
     * it still opens the menu, and it still does not open an administration screen.
     */
    @Test
    void nothingButF3ChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        String id = session(client).getValue();

        page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
        assertEquals(id, session(client).getValue(), "session id after a refused number");
        page = menuPage(client, answer(client, page, "F5", Map.of()), "12", INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after an invalid key");
        page = menuPage(client, client.send("POST", MENU,
                WebClient.encode(Map.of("state", inputs(page).get("state"), "key", "CLEAR"))), "", INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after Clear");
        assertTransfersTo(choose(client, page, "06"), "COTRN00C", "USER0001");
        assertEquals(id, session(client).getValue(), "session id after a transfer");

        assertTrue(opensTheMenu(client), "the session still opens the menu");
        WebClient.Response admin = client.get(ScreenCatalog.get().url("COADM01C"));
        assertTrue(admin.isRedirect() && MENU.equals(path(admin.location())),
                "a regular user's session opens the admin menu (status " + admin.status() + ")");
    }

    /**
     * The menu is no administration screen and has no test of the user type on entry: an
     * administrator's session that opens it gets the menu, and its options transfer as for
     * anyone.
     */
    @Test
    void anAdministratorWhoOpensTheMenuGetsItAndItsOptions() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = freshMenu(client, client.get(MENU));

        assertTransfersTo(choose(client, page, "08"), "COTRN02C", "ADMIN001");
        page = freshMenu(client, client.get(MENU));
        menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
    }

    /** A user whose stored type is 'X' gets the menu, and option 8 transfers for that user too. */
    @Test
    void aUserOfAnotherTypeGetsTheMenuAndItsOptions() {
        WebClient client = browser();

        WebClient.Response page = arriveOnTheMenu(client, "TYPEX001");

        assertTransfersTo(choose(client, page, "08"), "COTRN02C", "TYPEX001");
    }

    /**
     * No option number is answered 'No access - Admin Only option...'. The program asks on every
     * Enter whether the user is of type 'U' and the entry of the chosen number has user type 'A'
     * (PROCESS-ENTER-KEY, 136-137); each of the eleven entries of the option table (COMEN02Y)
     * has type 'U', and a number without an entry has no type. So for a regular user 0 and every
     * number from 12 to 99 get 'Please enter a valid option number...' and nothing after it,
     * OPTION showing the number; 11 gets 'This option Pending Authorization View is not
     * installed...'; every number from 1 to 10 transfers to its program. Users of the types 'u'
     * and 'X' and an administrator get the same answers.
     */
    @Test
    void noOptionNumberIsAnsweredAsReservedForAdministrators() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        String id = session(client).getValue();

        page = menuPage(client, choose(client, page, "00"), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "11"), "11", NOT_INSTALLED);
        for (int number = 12; number <= 99; number++) {
            String typed = Integer.toString(number);
            page = menuPage(client, choose(client, page, typed), typed, INVALID_OPTION);
        }
        assertEquals(id, session(client).getValue(), "session id after the refused numbers");
        for (int number = 1; number <= TARGETS.size(); number++) {
            assertTransfersTo(choose(client, page, String.format("%02d", number)), TARGETS.get(number - 1), "USER0001");
            page = freshMenu(client, client.get(MENU));
        }

        for (String userId : List.of("TYPELOWU", "TYPEX001", "ADMIN001")) {
            WebClient other = browser();
            if (userId.equals("ADMIN001")) {
                signOn(other, userId);
                page = freshMenu(other, other.get(MENU));
            } else {
                page = arriveOnTheMenu(other, userId);
            }
            page = menuPage(other, choose(other, page, "00"), "00", INVALID_OPTION);
            page = menuPage(other, choose(other, page, "12"), "12", INVALID_OPTION);
            page = menuPage(other, choose(other, page, "99"), "99", INVALID_OPTION);
            page = menuPage(other, choose(other, page, "11"), "11", NOT_INSTALLED);
            assertTransfersTo(choose(other, page, "08"), "COTRN02C", userId);
        }
    }

    /**
     * A regular user who asks for an administration screen is sent to the menu and sees it as
     * an arrival: no administration screen, no message, still signed on.
     */
    @Test
    void aRegularUserRefusedAnAdministrationScreenLandsOnTheMenuWithNoMessage() {
        for (String program : List.of("COADM01C", "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C")) {
            WebClient client = browser();
            arriveOnTheMenu(client, "USER0001");

            WebClient.Response answer = client.get(ScreenCatalog.get().url(program));

            assertTrue(answer.isRedirect() && MENU.equals(path(answer.location())),
                    program + " is not refused to a regular user (status " + answer.status() + ")");
            freshMenu(client, answer);
            assertTrue(opensTheMenu(client), "the user is still signed on");
        }
    }

    /**
     * The menu reached from Account View started with F3 and no session: the hand-over opens
     * the menu although nobody signed on, and option 6 transfers from it as for a regular user
     * without a user id.
     */
    @Test
    void theMenuReachedFromAccountViewWithoutSignOnIsShownAndWorks() {
        WebClient client = browser();

        WebClient.Response page = freshMenu(client, client.send("POST", ScreenCatalog.get().url("COACTVWC"), "key=F3"));

        WebClient.Response answer = choose(client, page, "06");
        assertTrue(answer.isRedirect(), "option 6 does not transfer (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url("COTRN00C"), path(answer.location()));
    }

    /**
     * Account View started with nobody signed on hands the menu a blank user id and the user
     * type of a regular user, by F3 as its first key and by F3 on its own screen: the menu and
     * its transfers carry no user id, and no administration screen opens.
     */
    @Test
    void theMenuReachedFromAccountViewBelongsToARegularUserWithoutAUserId() {
        assertTheMenuBelongsToARegularUserWithoutAUserId("COACTVWC");
    }

    /**
     * Account Update started with nobody signed on hands the menu a blank user id and the user
     * type of a regular user, by F3 as its first key and by F3 on its own screen: the menu and
     * its transfers carry no user id, and no administration screen opens.
     */
    @Test
    void theMenuReachedFromAccountUpdateBelongsToARegularUserWithoutAUserId() {
        assertTheMenuBelongsToARegularUserWithoutAUserId("COACTUPC");
    }

    /**
     * The card list started with nobody signed on hands the menu a blank user id and the user
     * type of a regular user, by F3 as its first key and by F3 on its own screen: the menu and
     * its transfers carry no user id, and no administration screen opens.
     */
    @Test
    void theMenuReachedFromTheCardListBelongsToARegularUserWithoutAUserId() {
        assertTheMenuBelongsToARegularUserWithoutAUserId("COCRDLIC");
    }

    /**
     * Card View started with nobody signed on hands the menu a blank user id and the user type
     * of a regular user, by F3 as its first key and by F3 on its own screen: the menu and its
     * transfers carry no user id, and no administration screen opens.
     */
    @Test
    void theMenuReachedFromCardViewBelongsToARegularUserWithoutAUserId() {
        assertTheMenuBelongsToARegularUserWithoutAUserId("COCRDSLC");
    }

    /**
     * Card Update started with nobody signed on hands the menu a blank user id and the user
     * type of a regular user, by F3 as its first key and by F3 on its own screen: the menu and
     * its transfers carry no user id, and no administration screen opens.
     */
    @Test
    void theMenuReachedFromCardUpdateBelongsToARegularUserWithoutAUserId() {
        assertTheMenuBelongsToARegularUserWithoutAUserId("COCRDUPC");
    }

    /**
     * What one of the five programs that run with nobody signed on hands the menu, and what the
     * menu makes of it. Started with no communication area, the program fills one in before its
     * F3 transfers: itself as the calling program, CDEMO-USER-ID spaces, CDEMO-USER-TYPE 'U'.
     * So, for F3 as the first key and for F3 on the program's own screen:
     *
     * <ul>
     *   <li>the transfer to the menu names the program and F3 and carries a blank user id;
     *   <li>the menu arrives with no message, and its page is made for a blank user id;
     *   <li>options 6 and 8 transfer with the menu as the calling program and a blank user id,
     *       and a refused number is answered on a menu page that is still nobody's;
     *   <li>the user is a regular one: no administration screen opens, by GET or by POST.
     * </ul>
     */
    private static void assertTheMenuBelongsToARegularUserWithoutAUserId(String program) {
        String address = ScreenCatalog.get().url(program);
        for (boolean ownScreenFirst : List.of(false, true)) {
            String way = program + (ownScreenFirst ? " started with Enter, then F3" : " started with F3");
            WebClient client = browser();
            WebClient.Response handed;
            if (ownScreenFirst) {
                WebClient.Response started = client.get(address);
                assertEquals(200, started.status(), way);
                assertEquals(program, started.program(), way + ": its own screen is shown first");
                Map<String, String> form = inputs(started);
                form.put("key", "F3");
                handed = client.send("POST", address, WebClient.encode(form));
            } else {
                handed = client.send("POST", address, "key=F3");
            }

            assertHandsOver(handed, "COMEN01C", "", program, "F3");
            WebClient.Response page = freshMenu(client, handed);
            assertEquals("", unsealed(inputs(page).get("state")).get("user"), way + ": the menu page is made for a user id");

            assertTransfersTo(choose(client, page, "06"), "COTRN00C", "");
            assertTransfersTo(choose(client, page, "8"), "COTRN02C", "");
            page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
            assertEquals("", unsealed(inputs(page).get("state")).get("user"),
                    way + ": the menu page that refuses a number is made for a user id");

            for (String administration : ADMINISTRATION) {
                String refusedAddress = ScreenCatalog.get().url(administration);
                for (WebClient.Response refused : List.of(client.get(refusedAddress),
                        client.send("POST", refusedAddress, "key=ENTER"))) {
                    assertTrue(refused.isRedirect(),
                            way + ": " + administration + " is answered with status " + refused.status());
                    assertTrue(List.of(MENU, SIGN_ON).contains(path(refused.location())),
                            way + ": " + administration + " sends the user to " + refused.location());
                }
            }
        }
    }

    /**
     * Every function key that is neither Enter nor F3 is answered on the menu with 'Invalid key
     * pressed. Please see below...' as an error; the valid option sent with it is shown again
     * and selects nothing.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        for (int key = 1; key <= 24; key++) {
            if (key == 3) {
                continue;
            }

            page = menuPage(client, answer(client, page, "F" + key, Map.of("OPTION", "06")), "06", INVALID_KEY);

            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), "F" + key);
        }
        assertTransfersTo(answer(client, page, "ENTER", Map.of()), "COTRN00C", "USER0001");
    }

    /**
     * A page sent back with no key at all, a blank key or a key that is no key is answered as
     * any other key: the invalid-key message, OPTION showing the '06' that came with it, no
     * transfer.
     */
    @Test
    void aMissingBlankOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        for (String key : Arrays.asList(null, "", "   ", "F0", "F25", "F99", "<script>")) {
            String sent = key == null ? "no key" : "key '" + key + "'";
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");

            WebClient.Response answer = answer(client, page, key, Map.of("OPTION", "06"));

            assertFalse(answer.isRedirect(), sent + " transferred to " + answer.location());
            WebClient.Response refused = menuPage(client, answer, "06", INVALID_KEY);
            assertEquals("error", attribute(tag(refused, "ERRMSG"), "data-message-kind"), sent);
        }
    }

    /**
     * Clear, PA1 and PA2 have no button on the page. Sent as a terminal sends them, the key and
     * no field of the screen, each is answered with the invalid-key message and an empty
     * OPTION, on the menu as it arrived and after a refused number alike.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneAreInvalidKeys() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");
            assertFalse(Pattern.compile("data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);

            page = menuPage(client, client.send("POST", MENU,
                    WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key))), "", INVALID_KEY);
            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), key);

            page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
            page = menuPage(client, client.send("POST", MENU,
                    WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key))), "", INVALID_KEY);
            assertTransfersTo(choose(client, page, "06"), "COTRN00C", "USER0001");
        }
    }

    // ------------------------------------------------------------------ the message, the cursor, the field

    /**
     * Each of the three messages of the menu is an error and leaves the cursor in OPTION, the
     * only field that has it; the menu as it arrives has no message and no kind of message.
     */
    @Test
    void everyMessageIsAnErrorAndTheCursorStaysInTheOption() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        List<WebClient.Response> answers = new ArrayList<>();

        answers.add(page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION));
        answers.add(page = menuPage(client, answer(client, page, "F5", Map.of()), "12", INVALID_KEY));
        answers.add(page = menuPage(client, choose(client, page, "11"), "11", NOT_INSTALLED));

        for (WebClient.Response answer : answers) {
            String message = shown(answer, "ERRMSG");
            assertEquals("error", attribute(tag(answer, "ERRMSG"), "data-message-kind"), message);
            assertTrue(hasFocus(tag(answer, "OPTION")), message + ": the cursor is not in OPTION");
            assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(answer.body()).results().count(),
                    message + ": exactly one field has the cursor");
        }
    }

    /**
     * No message marks OPTION in error: after each answer the field is presented exactly as on
     * the menu that arrived, apart from the value it shows, and carries no aria-invalid.
     */
    @Test
    void noMessageMarksTheOptionInError() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        String asArrived = tag(page, "OPTION").replaceAll("\\svalue=\"[^\"]*\"", "");
        assertNull(attribute(asArrived, "aria-invalid"), "OPTION is marked on the menu as it arrives");
        List<WebClient.Response> answers = new ArrayList<>();

        answers.add(page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "AB"), "AB", INVALID_OPTION));
        answers.add(page = menuPage(client, choose(client, page, "11"), "11", NOT_INSTALLED));
        answers.add(page = menuPage(client, answer(client, page, "F5", Map.of()), "11", INVALID_KEY));

        for (WebClient.Response answer : answers) {
            String message = shown(answer, "ERRMSG") + " with OPTION '" + shown(answer, "OPTION") + "'";
            String field = tag(answer, "OPTION");
            assertNull(attribute(field, "aria-invalid"), message + ": OPTION is marked invalid");
            assertEquals(asArrived, field.replaceAll("\\svalue=\"[^\"]*\"", ""),
                    message + ": OPTION is not presented as on the menu that arrived");
        }
    }

    /**
     * The page carries every field of map COMEN1A once, the empty twelfth line and the empty
     * message line included, and every literal of the map as text; OPTION is the one input,
     * with a label a person can read and room for two characters; nothing is a password field;
     * there is a button for Enter, for F3 and for every other function key.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        MapConformance.assertPage("COMEN01C", page.body());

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
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Main Menu", "Please select an option :",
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
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        Map<String, String> form = inputs(page);
        form.remove("OPTION");
        form.put("key", "ENTER");
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "", INVALID_OPTION);
    }

    /**
     * An option erased after the program had put a value in the field is a field with nothing
     * in it, whatever it showed: erased after a refused 12 it is refused as an empty field and
     * OPTION is empty, not '12'; erased after option 11's answer it gets 'Please enter a valid
     * option number...', not the not-installed message again.
     */
    @Test
    void anOptionErasedAfterTheProgramPutAValueInItIsNoOption() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        page = menuPage(client, choose(client, page, "0"), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, ""), "", INVALID_OPTION);

        page = menuPage(client, choose(client, page, "11"), "11", NOT_INSTALLED);
        menuPage(client, choose(client, page, ""), "", INVALID_OPTION);
    }

    /**
     * Spaces in OPTION are read as zeros: two spaces, one space, and a typed option blanked
     * with spaces each come back as '00' with 'Please enter a valid option number...'; nothing
     * of an option typed before is left.
     */
    @Test
    void spacesInTheOptionAreReadAsZero() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, choose(client, page, "  "), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, " "), "00", INVALID_OPTION);

        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "06")), "06", INVALID_KEY);
        menuPage(client, choose(client, page, "  "), "00", INVALID_OPTION);
    }

    /**
     * Letters are no option number: 'A', 'AB', 'a', 'ZZ' and 'X' are each refused with 'Please
     * enter a valid option number...' and no transfer, and OPTION shows the two characters the
     * program read, a single letter moved to the right behind a zero.
     */
    @Test
    void lettersAreRefusedAndShownAsTheProgramReadThem() {
        Map<String, String> read = new LinkedHashMap<>();
        read.put("A", "0A");
        read.put("AB", "AB");
        read.put("a", "0a");
        read.put("ZZ", "ZZ");
        read.put("X", "0X");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        for (Map.Entry<String, String> letters : read.entrySet()) {
            WebClient.Response answer = choose(client, page, letters.getKey());

            assertFalse(answer.isRedirect(), "'" + letters.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, letters.getValue(), INVALID_OPTION);
        }
    }

    /**
     * A valid digit beside a letter selects nothing, whichever position holds the letter:
     * '1A', 'A1' and '6x' are refused and shown as typed; Account View is not opened.
     */
    @Test
    void aDigitBesideALetterIsRefused() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        for (String typed : List.of("1A", "A1", "6x")) {
            WebClient.Response answer = choose(client, page, typed);

            assertFalse(answer.isRedirect(), "'" + typed + "' transferred to " + answer.location());
            page = menuPage(client, answer, typed, INVALID_OPTION);
        }
    }

    /**
     * Signs, decimal points and other marks are no part of an option number, before or behind a
     * digit or alone: each is refused and shown as the program read it; '-1' is not option 1,
     * '.5' not option 5, '$6' not option 6.
     */
    @Test
    void signsAndMarksAreRefused() {
        Map<String, String> read = new LinkedHashMap<>();
        read.put("-1", "-1");
        read.put("+1", "+1");
        read.put(".5", ".5");
        read.put("1.", "1.");
        read.put("1-", "1-");
        read.put("$6", "$6");
        read.put("6,", "6,");
        read.put("-", "0-");
        read.put(".", "0.");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        for (Map.Entry<String, String> marks : read.entrySet()) {
            WebClient.Response answer = choose(client, page, marks.getKey());

            assertFalse(answer.isRedirect(), "'" + marks.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, marks.getValue(), INVALID_OPTION);
        }
    }

    /**
     * A short value reaches the program moved to the right and filled with zeros, and an
     * invalid key shows it that way: '6' sent with F5 comes back as '06' and '0' as '00'. The
     * '06' is then there for Enter, which transfers to the transaction list.
     */
    @Test
    void aSingleDigitSentWithAnInvalidKeyComesBackAsTwoDigits() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "0")), "00", INVALID_KEY);
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "6")), "06", INVALID_KEY);

        assertTransfersTo(answer(client, page, "ENTER", Map.of()), "COTRN00C", "USER0001");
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
        onFile.put("USRSEC", 6);
        onFile.put("ACCTDAT", 2);
        onFile.put("CARDDAT", 3);
        onFile.put("CCXREF", 3);
        onFile.put("CUSTDAT", 2);
        onFile.put("TRANSACT", 3);
        for (Map.Entry<String, Integer> file : onFile.entrySet()) {
            assertNotNull(recordsOnFile.get(file.getKey()), file.getKey() + " is not among the data files");
            assertEquals(file.getValue(), recordsOnFile.get(file.getKey()).size(), "records of " + file.getKey());
        }
        Map<String, String> read = new LinkedHashMap<>();
        read.put("  ", "00");
        read.put(" ", "00");
        read.put("12", "12");
        read.put("", "");
        read.put("A", "0A");
        read.put("AB", "AB");
        read.put("a", "0a");
        read.put("ZZ", "ZZ");
        read.put("X", "0X");
        read.put("1A", "1A");
        read.put("6x", "6x");
        read.put("1.", "1.");
        read.put("1-", "1-");
        read.put("6,", "6,");
        read.put("-", "0-");
        read.put(".", "0.");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        for (Map.Entry<String, String> option : read.entrySet()) {
            WebClient.Response answer = choose(client, page, option.getKey());

            assertNoRecordChanged("when '" + option.getKey() + "' was sent");
            assertFalse(answer.isRedirect(), "'" + option.getKey() + "' transferred to " + answer.location());
            page = menuPage(client, answer, option.getValue(), INVALID_OPTION);
        }
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "6")), "06", INVALID_KEY);
        assertNoRecordChanged("when '6' was sent with F5");
        page = menuPage(client, answer(client, page, "F5", Map.of("OPTION", "0")), "00", INVALID_KEY);
        assertNoRecordChanged("when '0' was sent with F5");

        assertLeavesForTheFirstSignOnScreen(client, answer(client, page, "F3", Map.of()));
        assertNoRecordChanged("after the exit to sign-on");
    }

    /**
     * A value longer than the field is cut to its first two characters before the program sees
     * it: '123' is refused as 12, '006' as 00, and '061' is option 6.
     */
    @Test
    void anOptionLongerThanTwoCharactersIsCutToTwo() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, choose(client, page, "123"), "12", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "006"), "00", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "9".repeat(5000)), "99", INVALID_OPTION);

        assertTransfersTo(choose(client, page, "061"), "COTRN00C", "USER0001");
    }

    /**
     * Characters a terminal cannot send are data that is not a number: each is refused with
     * 'Please enter a valid option number...' on a page, with no transfer.
     */
    @Test
    void charactersATerminalCannotSendAreRefused() {
        for (String typed : List.of("\u65e5\u672c", "\u03a9\u20ac", "\ud83d\ude00", "1\u0007", "\u001b6", "\u00e9\u00fc")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");

            WebClient.Response answer = choose(client, page, typed);

            assertTrue(answer.status() < 500, "the characters are answered with " + answer.status());
            WebClient.Response refused = followed(client, answer);
            assertEquals("COMEN01C", refused.program(), "the menu is shown");
            assertEquals(INVALID_OPTION, shown(refused, "ERRMSG"));
        }
    }

    // ------------------------------------------------------------------ what a page may bring back

    /**
     * Only OPTION is taken from a page that comes back. Values sent for the header, the option
     * lines and the message are ignored: the answer shows COMEN01C, the eleven lines of the
     * table, an empty twelfth line and the program's own message.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("TRNNAME", "CA00");
        typed.put("PGMNAME", "COADM01C");
        typed.put("TITLE01", "Another title");
        typed.put("TITLE02", "Another title");
        typed.put("CURDATE", "12/31/99");
        typed.put("CURTIME", "23:59:59");
        typed.put("OPTN001", "99. Anything");
        typed.put("OPTN011", "11. Transaction List");
        typed.put("OPTN012", "12. More");
        typed.put("ERRMSG", "anything");
        typed.put("OPTION", "12");

        WebClient.Response answer = answer(client, page, "ENTER", typed);

        WebClient.Response refused = menuPage(client, answer, "12", INVALID_OPTION);
        assertEquals("COMEN01C", shown(refused, "PGMNAME"));
    }

    /**
     * The option is resolved against the program's table, never against text of the page: a
     * page whose sixth line was altered still leads to the transaction list for 06, and one
     * whose twelfth line was filled still refuses 12.
     */
    @Test
    void anOptionIsResolvedAgainstTheTableNotThePage() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        page = menuPage(client, answer(client, page, "ENTER", Map.of("OPTION", "12", "OPTN012", "12. Account View")),
                "12", INVALID_OPTION);

        assertTransfersTo(answer(client, page, "ENTER", Map.of("OPTION", "06", "OPTN006", "06. User List (Security)")),
                "COTRN00C", "USER0001");
    }

    /**
     * Two pages of the menu in one session are independent: a number refused in one leaves the
     * other as it was. Option 6 sent from the other still transfers, and Enter with nothing
     * touched on the first still answers for its own 12.
     */
    @Test
    void twoPagesOfTheMenuInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheMenu(client, "USER0001");
        WebClient.Response second = freshMenu(client, client.get(MENU));

        first = menuPage(client, choose(client, first, "12"), "12", INVALID_OPTION);

        assertTransfersTo(choose(client, second, "06"), "COTRN00C", "USER0001");
        menuPage(client, answer(client, first, "ENTER", Map.of()), "12", INVALID_OPTION);
        menuPage(client, answer(client, second, "ENTER", Map.of()), "", INVALID_OPTION);
    }

    /**
     * Parameters the screen does not have are ignored, an empty request is answered with the
     * menu as an arrival, and the same page sent twice gets the same answer twice: 12 is
     * refused twice, 06 transfers twice.
     */
    @Test
    void unknownParametersAnEmptyRequestAndARepeatedSubmitAreAnsweredAsUsual() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0001");

        assertTransfersTo(answer(client, page, "ENTER", Map.of("OPTION", "06", "NOSUCHFIELD", "x", "id", "1")),
                "COTRN00C", "USER0001");

        freshMenu(client, client.send("POST", MENU, ""));

        Map<String, String> form = inputs(page);
        form.putAll(Map.of("OPTION", "12", "key", "ENTER"));
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "12", INVALID_OPTION);
        menuPage(client, client.send("POST", MENU, WebClient.encode(form)), "12", INVALID_OPTION);

        form.put("OPTION", "06");
        assertTransfersTo(client.send("POST", MENU, WebClient.encode(form)), "COTRN00C", "USER0001");
        assertTransfersTo(client.send("POST", MENU, WebClient.encode(form)), "COTRN00C", "USER0001");
    }

    /**
     * A page of the menu sent with PUT, PATCH or DELETE selects nothing: the option 06 it
     * carries does not transfer, the answer is no server error, and the user stays signed on.
     */
    @Test
    void aPageSentWithAnotherMethodSelectsNothing() {
        for (String method : List.of("PUT", "PATCH", "DELETE")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheMenu(client, "USER0001");
            Map<String, String> form = inputs(page);
            form.putAll(Map.of("OPTION", "06", "key", "ENTER"));

            WebClient.Response answer = client.send(method, MENU, WebClient.encode(form));

            assertTrue(answer.status() < 500, method + " is answered with " + answer.status());
            assertFalse(answer.isRedirect() && ScreenCatalog.get().url("COTRN00C").equals(path(answer.location())),
                    method + " selected option 6");
            assertTrue(opensTheMenu(client), method + " ended the session");
        }
    }

    /**
     * Whatever is sent back as the answer to a page of the menu gets a page of the application:
     * to the menu as it arrives and to the menu a refused number left.
     */
    @Test
    void hostileAnswersToAPageOfTheMenuGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COMEN01C", MENU,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", MENU));
        HostileInput.assertEveryAnswerGetsAPage("COMEN01C", MENU,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", MENU).get()
                        .answer(MENU, "ENTER", Map.of("OPTION", "12")));
    }

    /**
     * The menu reads no file: with the signed-on user's record deleted from the user file
     * between two requests it answers as before and its options still transfer.
     */
    @Test
    void theUsersRecordDeletedBetweenTwoRequestsChangesNothing() throws Exception {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheMenu(client, "USER0002");
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dir).toString())) {
            users.openIO("USRSEC");
            byte[] key = "USER0002".getBytes(StandardCharsets.ISO_8859_1);
            users.readAt(key);
            users.delete(key);
        }
        recordsOnFile = DataDump.of(dir);
        assertEquals(5, recordsOnFile.get("USRSEC").size(), "one of the six users is gone from the user file");

        page = menuPage(client, answer(client, page, "ENTER", Map.of()), "", INVALID_OPTION);
        page = menuPage(client, choose(client, page, "12"), "12", INVALID_OPTION);
        page = menuPage(client, answer(client, page, "F5", Map.of()), "12", INVALID_KEY);

        assertTransfersTo(choose(client, page, "06"), "COTRN00C", "USER0002");
        assertNotNull(session(client), "the session goes on");
        assertTrue(opensTheMenu(client), "the user is sent away from the menu");
    }
}
