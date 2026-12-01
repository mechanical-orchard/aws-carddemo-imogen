package carddemo.screens.cosgn00c;

import static carddemo.screens.cosgn00c.Cosgn00cConversation.ENTER_PASSWORD;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.ENTER_USER_ID;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.INVALID_KEY;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.UNABLE_TO_VERIFY;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.USER_NOT_FOUND;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.WRONG_PASSWORD;
import static carddemo.screens.cosgn00c.Cosgn00cConversation.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.ScreenCatalog;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.harness.contract.WebClient;
import carddemo.web.HostileInput;
import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.catalina.Container;
import org.apache.catalina.Context;
import org.apache.catalina.Session;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.yaml.snakeyaml.Yaml;

/**
 * What the sign-on screen (COSGN00C) must do as a web page and a terminal never shows: which
 * requests it receives at all, the session it starts and ends, where a successful sign-on is
 * sent and what it carries, the cursor and the kind of each message, and that the password
 * never appears in a page. Expected texts and states are those of the COBOL program and of
 * map COSGN0A.
 */
class Cosgn00cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");

    /**
     * What every page holds in the dark field: nine underscores, one more than the field takes,
     * so that nothing typed can equal it. It is not the field's content. Sent back, it says the
     * field was not touched.
     */
    private static final String UNTOUCHED = "_________";

    /** The programs that transfer to the sign-on program with a communication area when started without one. */
    private static final List<String> SCREENS_HANDING_OVER = List.of(
            "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C", "COTRN00C", "COTRN01C", "COTRN02C", "COBIL00C",
            "CORPT00C");

    /** A small e with an acute accent, a letter outside a to z. */
    private static final String SMALL_E_ACUTE = "\u00e9";

    /** The capital of that letter. */
    private static final String CAPITAL_E_ACUTE = "\u00c9";

    /** The sharp s, a letter with no capital of one character. */
    private static final String SHARP_S = "\u00df";

    private static Path dir;
    private static WebApp app;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cosgn00c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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

    private static void writeUsers() {
        new ScreenData(dir)
                .add(ScreenData.File.USRSEC, user("ADMIN001", "PASSWORD", "A"))
                .add(ScreenData.File.USRSEC, user("USER0001", "PASSWORD", "U"))
                .add(ScreenData.File.USRSEC, user("TYPEX001", "PASSWORD", "X"))
                .add(ScreenData.File.USRSEC, user("TYPEBLNK", "PASSWORD", " "))
                .add(ScreenData.File.USRSEC, user("TYPELOWA", "PASSWORD", "a"))
                .add(ScreenData.File.USRSEC, user("USER0002", "________", "U"))
                .add(ScreenData.File.USRSEC, user("SECRET01", "S3CR3T99", "U"))
                .add(ScreenData.File.USRSEC, user("ADMIN", "ABC", "A"))
                .add(ScreenData.File.USRSEC, user("USER0003", "        ", "U"))
                .add(ScreenData.File.USRSEC, user("PINUSER1", "PIN12345", "U"))
                .add(ScreenData.File.USRSEC, user("ANDR" + SMALL_E_ACUTE, "PASSWORD", "U"))
                .add(ScreenData.File.USRSEC, user("REN" + CAPITAL_E_ACUTE, "PASSWORD", "U"))
                .add(ScreenData.File.USRSEC, user("STRA" + SHARP_S + "E", "PASSWORD", "U"))
                .add(ScreenData.File.USRSEC, user("CAFEUSR1", "CAF" + SMALL_E_ACUTE, "U"))
                .add(ScreenData.File.USRSEC, user("CAFEUSR2", "CAF" + CAPITAL_E_ACUTE, "U"))
                .add(ScreenData.File.USRSEC, user("A[B]C^D", "PASSWORD", "U"))
                .add(ScreenData.File.USRSEC, user("BRACKET1", "P[Q]R^S", "U"))
                .write();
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

    private static boolean hasFocus(WebClient.Response page, String field) {
        return Pattern.compile("(?<![\\w-])autofocus\\b").matcher(tag(page, field)).find();
    }

    private static String unescape(String text) {
        return text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
                .replace("&amp;", "&");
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

    /** The text of a page that is not a mapped screen, or null when the page has none. */
    private static String plainText(WebClient.Response page) {
        Matcher m = Pattern.compile("<\\w+\\b[^>]*data-plain-text[^>]*>([^<]*)").matcher(page.body());
        return m.find() ? unescape(m.group(1)).strip() : null;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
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

    // ------------------------------------------------------------------ what the application seals

    /** The running application behind the address the tests talk to. */
    private static ServletWebServerApplicationContext application() {
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            return (ServletWebServerApplicationContext) held.get(app);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * What the running application sealed into a page's state or into a transfer, read back
     * with the application's own seal. A browser cannot read it; the test does, to see what a
     * sign-on really carries.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> unsealed(String sealed) {
        String text = application().getBean(PageSeal.class).open(sealed).orElse(null);
        assertNotNull(text, "the value was not sealed by this application: " + sealed);
        return (Map<String, Object>) new Yaml().load(text);
    }

    /** The user the server holds for a session cookie: CDEMO-USER-ID and CDEMO-USER-TYPE of the original. */
    private static Optional<SignedOnUser> sessionUser(Map.Entry<String, String> cookie) {
        try {
            TomcatWebServer server = (TomcatWebServer) application().getWebServer();
            for (Container web : server.getTomcat().getHost().findChildren()) {
                Session held = ((Context) web).getManager().findSession(cookie.getValue());
                if (held == null || !held.isValid()) {
                    continue;
                }
                for (String name : java.util.Collections.list(held.getSession().getAttributeNames())) {
                    if (held.getSession().getAttribute(name) instanceof SignedOnUser user) {
                        return Optional.of(user);
                    }
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The user id the session of a browser is signed on with, empty when nobody is signed on. */
    private static String signedOnUserId(WebClient client) {
        WebClient.Response page = client.get(SIGN_ON);
        assertEquals("COSGN00C", page.program(), "the sign-on screen is shown");
        return String.valueOf(unsealed(inputs(page).get("state")).get("user"));
    }

    /**
     * Asserts what a transfer hands over, as the communication area of the original does: the
     * target program, the user id the session now belongs to, the program handing over, the key
     * of the task, and nothing else.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsOver(WebClient.Response answer, String toProgram, String userId,
            String fromProgram, String key) {
        assertTrue(answer.isRedirect(), "no transfer (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url(toProgram), path(answer.location()));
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

    // ------------------------------------------------------------------ what a browser sends

    /**
     * Sends a page of the sign-on screen back as a browser does: every input as the page shows
     * it, what was typed over it, the page's state and the key (none when {@code key} is null).
     * The answer is returned as it comes, a redirect not followed.
     */
    private static WebClient.Response answer(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        return answer(client, SIGN_ON, page, key, typed);
    }

    /** The same for a page of any screen, sent back to that screen's address. */
    private static WebClient.Response answer(WebClient client, String url, WebClient.Response page, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        assertFalse(form.getOrDefault("state", "").isEmpty(), "the page carries no state to send back");
        form.putAll(typed);
        if (key != null) {
            form.put("key", key);
        }
        return client.send("POST", url, WebClient.encode(form));
    }

    /** Follows a transfer the way a browser does, with everything its address carries. */
    private static WebClient.Response arrive(WebClient client, WebClient.Response transfer) {
        assertTrue(transfer.isRedirect(), "no transfer (status " + transfer.status() + ")");
        String location = transfer.location();
        if (location.startsWith("http")) {
            URI address = URI.create(location);
            location = address.getRawPath() + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
        }
        return client.get(location);
    }

    /** Opens the sign-on screen and sends it back with a user id, a password and Enter. */
    private static WebClient.Response signOn(WebClient client, String userId, String password) {
        return answer(client, client.get(SIGN_ON), "ENTER", Map.of("USERID", userId, "PASSWD", password));
    }

    /** The sign-on page an answer leads to, with its whole message; fails when it is another page. */
    private static WebClient.Response signOnPage(WebClient client, WebClient.Response answer, String message) {
        WebClient.Response page = client.follow(answer);
        assertEquals(200, page.status());
        assertEquals("COSGN00C", page.program(), "the sign-on screen is shown");
        assertEquals(message, page.field("ERRMSG"), "message line");
        return page;
    }

    private static void assertFirstScreen(WebClient client, WebClient.Response answer) {
        WebClient.Response page = signOnPage(client, answer, "");
        assertEquals("", page.field("USERID"), "the user id is empty");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
        assertTrue(hasFocus(page, "USERID"), "the cursor is on the user id");
        assertNull(plainText(page), "the sign-off text is not shown");
    }

    private static void assertNotSignedOn(WebClient client) {
        assertTrue(sentToSignOn(client.get(MAIN_MENU)), "the session opens the main menu");
        assertTrue(sentToSignOn(client.get(ADMIN_MENU)), "the session opens the admin menu");
    }

    // ------------------------------------------------------------------ which requests are received

    /**
     * A request that brings back no page of this screen is a start with no communication area:
     * the first screen is shown and nothing the request carries is looked at, not F3 (no
     * sign-off text), not another key (no invalid-key message), not a right user id and
     * password (nobody is signed on).
     */
    @Test
    void aRequestThatBringsBackNoPageOfTheScreenShowsTheFirstScreenWhateverItCarries() {
        for (String key : List.of("ENTER", "F3", "F5")) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", SIGN_ON,
                    WebClient.encode(Map.of("key", key, "USERID", "USER0001", "PASSWD", "PASSWORD")));
            assertFirstScreen(client, answer);
            assertNotSignedOn(client);
        }
    }

    /** A page whose state was altered on the way back is not a page of this screen either. */
    @Test
    void aPageWithAlteredStateIsAnsweredWithTheFirstScreen() {
        WebClient client = browser();
        Map<String, String> form = inputs(client.get(SIGN_ON));
        String state = form.get("state");
        assertNotNull(state, "the page carries no state to send back");
        form.put("state", (state.charAt(0) == 'A' ? 'B' : 'A') + state.substring(1));
        form.putAll(Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "PASSWORD"));

        WebClient.Response answer = client.send("POST", SIGN_ON, WebClient.encode(form));

        assertFirstScreen(client, answer);
        assertNotSignedOn(client);
    }

    /**
     * A sign-on page made for a signed-on user and sent back by someone who is not signed on is
     * not received: the first screen, and nobody signed on.
     */
    @Test
    void aPageMadeForAnotherUserIsAnsweredWithTheFirstScreen() {
        WebClient owner = browser();
        assertTrue(signOn(owner, "ADMIN001", "PASSWORD").isRedirect(), "the administrator is signed on");
        Map<String, String> form = inputs(owner.get(SIGN_ON));
        form.putAll(Map.of("key", "ENTER", "USERID", "ADMIN001", "PASSWD", "PASSWORD"));

        WebClient other = browser();
        WebClient.Response answer = other.send("POST", SIGN_ON, WebClient.encode(form));

        assertFirstScreen(other, answer);
        assertNotSignedOn(other);
    }

    /**
     * Only POST sends a page back. The same form sent with another method signs nobody on and is
     * not answered with a server error.
     */
    @Test
    void aFormSentWithAnotherMethodSignsNobodyOn() {
        for (String method : List.of("PUT", "PATCH", "DELETE")) {
            WebClient client = browser();
            WebClient.Response shown = client.get(SIGN_ON);
            assertEquals("COSGN00C", shown.program(), "the sign-on screen is shown");
            Map<String, String> form = inputs(shown);
            form.putAll(Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "PASSWORD"));

            WebClient.Response answer = client.send(method, SIGN_ON, WebClient.encode(form));

            assertTrue(answer.status() < 500, method + " answered " + answer.status());
            assertNotSignedOn(client);
        }
    }

    /**
     * The sign-on screen is open to everyone: the root address leads to it, and it is shown
     * without a session. A signed-on user who opens it sees the same first screen and stays
     * signed on, because a start with no communication area reads and ends nothing.
     */
    @Test
    void theSignOnScreenIsOpenAndOpeningItEndsNoSession() {
        WebClient visitor = browser();
        WebClient.Response root = visitor.get("/");
        assertTrue(sentToSignOn(root), "the root address leads to " + root.location());
        assertFirstScreen(visitor, visitor.get(SIGN_ON));

        WebClient user = browser();
        assertTrue(signOn(user, "USER0001", "PASSWORD").isRedirect(), "the user is signed on");
        assertFirstScreen(user, user.get(SIGN_ON));
        assertFalse(sentToSignOn(user.get(MAIN_MENU)), "opening the sign-on screen ended the session");
    }

    // ------------------------------------------------------------------ arrival from other programs

    /**
     * The menus transfer to the sign-on program without a communication area when they are
     * started without one: whoever asks for a menu without being signed on gets the first
     * sign-on screen, with no message.
     */
    @Test
    void aMenuAskedForWithoutSignOnLeadsToTheFirstSignOnScreen() {
        for (String menu : List.of(MAIN_MENU, ADMIN_MENU)) {
            WebClient client = browser();
            WebClient.Response answer = client.get(menu);
            assertTrue(sentToSignOn(answer), menu + " without sign-on answered " + answer.status());
            assertFalse(answer.location().contains("?"), menu + " hands something over: " + answer.location());
            assertFirstScreen(client, answer);
        }
    }

    /**
     * The nine other screens that need a sign-on transfer WITH a communication area when they
     * are started without one: to COSGN00C, from their own program, with the key of the task and
     * no user. The sign-on program then runs the arm of the key although nothing was received:
     * started with Enter, each of them ends on the sign-on screen with 'Please enter User ID
     * ...', the cursor on the empty user id, and nobody signed on.
     */
    @Test
    void aScreenThatHandsOverItsStartWithoutSignOnEndsOnTheUserIdMessage() {
        for (String program : SCREENS_HANDING_OVER) {
            WebClient client = browser();
            WebClient.Response answer = client.get(ScreenCatalog.get().url(program));
            assertHandsOver(answer, "COSGN00C", "", program, "ENTER");

            WebClient.Response page = signOnPage(client, answer, ENTER_USER_ID);

            assertEquals("", page.field("USERID"), program + ": the user id is empty");
            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), program);
            assertTrue(hasFocus(page, "USERID"), program + ": the cursor is on the user id");
            assertNotSignedOn(client);
        }
    }

    /**
     * Started with F3, the same nine hand over a task whose key is F3: the sign-on program
     * sends the sign-off text and no sign-on screen.
     */
    @Test
    void aScreenThatHandsOverAStartWithF3EndsOnTheSignOffText() {
        for (String program : SCREENS_HANDING_OVER) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", ScreenCatalog.get().url(program),
                    WebClient.encode(Map.of("key", "F3")));
            assertHandsOver(answer, "COSGN00C", "", program, "F3");

            WebClient.Response page = client.follow(answer);

            assertEquals(200, page.status());
            assertEquals(SIGN_OFF_TEXT, plainText(page), program);
            assertNull(page.program(), program + ": no screen is shown with the sign-off text");
        }
    }

    /**
     * Started with any other key, they end on the sign-on screen with the invalid-key message.
     */
    @Test
    void aScreenThatHandsOverAStartWithAnotherKeyEndsOnTheInvalidKeyMessage() {
        for (String program : SCREENS_HANDING_OVER) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", ScreenCatalog.get().url(program),
                    WebClient.encode(Map.of("key", "F5")));
            assertHandsOver(answer, "COSGN00C", "", program, "F5");

            WebClient.Response page = signOnPage(client, answer, INVALID_KEY);

            assertEquals("", page.field("USERID"), program + ": the user id is empty");
            assertNotSignedOn(client);
        }
    }

    // ------------------------------------------------------------------ sign-on and the session

    /**
     * A regular user with the right password is transferred to the main menu as the original
     * does it: target COMEN01C, handed over by COSGN00C on Enter with nothing else, for the user
     * id of the record in upper case although it was typed in lower case. The session did not
     * exist before: its id is new, the id from before the sign-on opens nothing, it belongs to
     * USER0001, opens the main menu and is refused by the admin menu.
     */
    @Test
    void aRegularUserIsSentToTheMainMenuInANewSession() {
        WebClient client = browser();
        signOnPage(client, signOn(client, "USER0001", "WRONGPWD"), WRONG_PASSWORD);
        Map.Entry<String, String> before = session(client);

        WebClient.Response answer = signOn(client, "user0001", "password");

        assertHandsOver(answer, "COMEN01C", "USER0001", "COSGN00C", "ENTER");
        assertEquals("USER0001", signedOnUserId(client), "the session belongs to the user id of the record");
        Map.Entry<String, String> after = session(client);
        assertNotNull(after, "signing on starts a session");
        if (before != null) {
            assertNotEquals(before.getValue(), after.getValue(), "the session id from before sign-on is still in use");
            assertNotSignedOn(browserWith(before));
        }
        assertFalse(sentToSignOn(client.get(MAIN_MENU)), "the new session does not open the main menu");
        WebClient.Response admin = client.get(ADMIN_MENU);
        assertTrue(admin.isRedirect(), "a regular user is let into the admin menu (status " + admin.status() + ")");
        assertNotEquals("COADM01C", client.follow(admin).program());
    }

    /**
     * An administrator with the right password is transferred to the admin menu: target
     * COADM01C, handed over by COSGN00C on Enter with nothing else, for ADMIN001 in upper case
     * although typed in mixed case. The session belongs to ADMIN001 and is accepted by the
     * administrator routes.
     */
    @Test
    void anAdministratorIsSentToTheAdminMenu() {
        WebClient client = browser();

        WebClient.Response answer = signOn(client, "Admin001", "PassWord");

        assertHandsOver(answer, "COADM01C", "ADMIN001", "COSGN00C", "ENTER");
        assertEquals("ADMIN001", signedOnUserId(client), "the session belongs to the user id of the record");
        assertNotNull(session(client), "signing on starts a session");
        WebClient.Response admin = client.get(ADMIN_MENU);
        assertFalse(admin.isRedirect() && List.of(SIGN_ON, MAIN_MENU).contains(path(admin.location())),
                "the administrator's session is turned away from the admin menu, to " + admin.location());
        assertFalse(sentToSignOn(client.get(MAIN_MENU)), "the administrator's session does not open the main menu");
    }

    /**
     * Only type 'A' is an administrator: a user of type 'X' is transferred to the main menu
     * under its own user id and is refused by the admin menu.
     */
    @Test
    void aUserOfAnotherTypeIsSentToTheMainMenuAndIsNoAdministrator() {
        WebClient client = browser();

        WebClient.Response answer = signOn(client, "typex001", "PASSWORD");

        assertHandsOver(answer, "COMEN01C", "TYPEX001", "COSGN00C", "ENTER");
        assertEquals("TYPEX001", signedOnUserId(client), "the session belongs to the user id of the record");
        WebClient.Response admin = client.get(ADMIN_MENU);
        assertTrue(admin.isRedirect(), "a user of type X is let into the admin menu (status " + admin.status() + ")");
        assertNotEquals("COADM01C", client.follow(admin).program());
    }

    /**
     * The user id handed on is the key the record was read with, eight characters: a user id of
     * five characters typed in lower case is carried as 'ADMIN' followed by three spaces, and its
     * record of type 'A' leads to the admin menu.
     */
    @Test
    void aShortUserIdIsHandedOnAsTheEightCharacterKeyOfItsRecord() {
        WebClient client = browser();

        WebClient.Response answer = signOn(client, "admin", "abc");

        assertHandsOver(answer, "COADM01C", "ADMIN   ", "COSGN00C", "ENTER");
        assertEquals("ADMIN   ", signedOnUserId(client), "the session belongs to the user id of the record");
    }

    /**
     * A refused sign-on grants nothing: after a missing user id, a missing password, a wrong
     * password, an unknown user and an invalid key the session still opens no screen that
     * needs a sign-on and belongs to nobody, although the program had put the typed user id into
     * its communication area before the lookup.
     */
    @Test
    void aRefusedSignOnGrantsNothing() {
        Map<String, Map<String, String>> refusals = new LinkedHashMap<>();
        refusals.put(ENTER_USER_ID, Map.of("key", "ENTER", "USERID", "", "PASSWD", "PASSWORD"));
        refusals.put(ENTER_PASSWORD, Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "   "));
        refusals.put(WRONG_PASSWORD, Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "WRONGPWD"));
        refusals.put(USER_NOT_FOUND, Map.of("key", "ENTER", "USERID", "NOSUCHID", "PASSWD", "PASSWORD"));
        refusals.put(INVALID_KEY, Map.of("key", "F5", "USERID", "USER0001", "PASSWD", "PASSWORD"));
        for (Map.Entry<String, Map<String, String>> refusal : refusals.entrySet()) {
            WebClient client = browser();
            Map<String, String> typed = new LinkedHashMap<>(refusal.getValue());
            String key = typed.remove("key");

            signOnPage(client, answer(client, client.get(SIGN_ON), key, typed), refusal.getKey());

            assertNotSignedOn(client);
            assertEquals("", signedOnUserId(client), refusal.getKey() + ": the session has a user id");
        }
    }

    /**
     * When the user file cannot be read the answer is 'Unable to verify the User ...' as an
     * error, the user id kept and the cursor on it, and nobody is signed on although the user
     * id and password are right. The password typed stays out of that page and of the pages
     * that follow it.
     */
    @Test
    void aUserFileThatCannotBeReadRefusesTheSignOn() throws Exception {
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dir).toString())) {
            admin.deleteCluster("USRSEC");
        }
        WebClient client = browser();

        WebClient.Response page = signOnPage(client, signOn(client, "USER0001", "PASSWORD"), UNABLE_TO_VERIFY);

        assertEquals("USER0001", page.field("USERID"));
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));
        assertTrue(hasFocus(page, "USERID"), "the cursor is on the user id");
        assertFalse(hasFocus(page, "PASSWD"), "only one field has the cursor");
        assertNotSignedOn(client);
        assertEquals("", signedOnUserId(client), "the session has a user id");

        for (String typed : List.of("S3CR3T99", "T0PS3CR7")) {
            WebClient other = browser();
            WebClient.Response refused = signOnPage(other, signOn(other, "SECRET01", typed), UNABLE_TO_VERIFY);
            assertPasswordStaysDark(refused, UNABLE_TO_VERIFY);
            assertPasswordStaysDark(signOnPage(other, answer(other, refused, "ENTER", Map.of()), UNABLE_TO_VERIFY),
                    UNABLE_TO_VERIFY + ", next Enter");
            assertPasswordStaysDark(signOnPage(other, answer(other, refused, "F9", Map.of()), INVALID_KEY),
                    UNABLE_TO_VERIFY + ", next invalid key");
        }
    }

    /**
     * F3 on the sign-on screen answers with the sign-off text on a page that is not a screen and
     * ends the session: the old cookie then opens nothing, and the sign-on address shows the
     * first screen again. A right user id and password sent with F3 sign nobody on.
     */
    @Test
    void f3ShowsTheSignOffTextAndEndsTheSession() {
        WebClient client = browser();
        assertTrue(signOn(client, "USER0001", "PASSWORD").isRedirect(), "the user is signed on");
        Map.Entry<String, String> signedOn = session(client);
        assertNotNull(signedOn, "signing on starts a session");

        WebClient.Response page = client.follow(answer(client, client.get(SIGN_ON), "F3",
                Map.of("USERID", "ADMIN001", "PASSWD", "PASSWORD")));

        assertEquals(200, page.status());
        assertEquals(SIGN_OFF_TEXT, plainText(page));
        assertNull(page.program(), "no screen is shown with the sign-off text");
        assertNotSignedOn(browserWith(signedOn));
        assertNotSignedOn(client);
        assertEquals("", signedOnUserId(browserWith(signedOn)), "the ended session still belongs to a user");
        assertFirstScreen(client, client.get(SIGN_ON));
    }

    /**
     * Signing on from a sign-on page while the browser already holds a signed-on session replaces
     * the user: the administrator's browser signs USER0001 on, gets the main menu's address and a
     * new session id, is refused by the admin menu, and the administrator's session id opens
     * nothing any more.
     */
    @Test
    void signingOnOverASignedOnSessionReplacesTheUser() {
        WebClient client = browser();
        assertEquals(ADMIN_MENU, path(signOn(client, "ADMIN001", "PASSWORD").location()));
        Map.Entry<String, String> administrator = session(client);
        assertNotNull(administrator, "signing on starts a session");

        WebClient.Response answer = signOn(client, "USER0001", "PASSWORD");

        assertHandsOver(answer, "COMEN01C", "USER0001", "COSGN00C", "ENTER");
        assertEquals("USER0001", signedOnUserId(client), "the session still belongs to the administrator");
        assertNotEquals(administrator.getValue(), session(client).getValue(), "the session id did not change");
        WebClient.Response admin = client.get(ADMIN_MENU);
        assertTrue(admin.isRedirect(), "the regular user is let into the admin menu (status " + admin.status() + ")");
        assertNotEquals("COADM01C", client.follow(admin).program());
        assertNotSignedOn(browserWith(administrator));
    }

    // ------------------------------------------------------------------ the page in each state

    /**
     * Every message of this screen is an error (the map's message line is bright red and the
     * program never changes it), an empty message line has no kind, and exactly one of the two
     * fields has the cursor: the user id on the first screen, after 'Please enter User ID ...',
     * 'User not found. Try again ...' and an invalid key; the password after 'Please enter
     * Password ...' and 'Wrong Password. Try again ...'.
     */
    @Test
    void everyMessageIsAnErrorAndTheCursorIsWhereTheProgramPutsIt() {
        WebClient first = browser();
        WebClient.Response opened = first.get(SIGN_ON);
        assertFirstScreen(first, opened);
        assertFalse(hasFocus(opened, "PASSWD"), "only one field has the cursor");

        record Case(String key, String userId, String password, String message, String cursor) {}
        List<Case> cases = List.of(
                new Case("ENTER", "", "PASSWORD", ENTER_USER_ID, "USERID"),
                new Case("ENTER", "USER0001", "   ", ENTER_PASSWORD, "PASSWD"),
                new Case("ENTER", "USER0001", "WRONGPWD", WRONG_PASSWORD, "PASSWD"),
                new Case("ENTER", "NOSUCHID", "PASSWORD", USER_NOT_FOUND, "USERID"),
                new Case("F5", "USER0001", "PASSWORD", INVALID_KEY, "USERID"));
        for (Case c : cases) {
            WebClient client = browser();
            WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), c.key(),
                    Map.of("USERID", c.userId(), "PASSWD", c.password())), c.message());

            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), c.message());
            String other = c.cursor().equals("USERID") ? "PASSWD" : "USERID";
            assertTrue(hasFocus(page, c.cursor()), c.message() + ": the cursor is not on " + c.cursor());
            assertFalse(hasFocus(page, other), c.message() + ": the cursor is on " + other + " as well");
        }
    }

    /**
     * Fails when the page shows the password field undisguised, holds anything but the nine
     * underscores in it, or contains one of the two passwords of these tests.
     */
    private static void assertPasswordStaysDark(WebClient.Response page, String where) {
        assertEquals("password", attribute(tag(page, "PASSWD"), "type"), where + ": the password field is not dark");
        assertEquals(UNTOUCHED, attribute(tag(page, "PASSWD"), "value"), where + ": what the page holds in the dark field");
        for (String password : List.of("T0PS3CR7", "S3CR3T99")) {
            assertFalse(page.body().contains(password), where + ": the page contains the password " + password);
        }
    }

    /**
     * The password field is dark in every state, holds the same nine underscores in every page,
     * and no password ever reaches a page: on the first screen and after a missing user id, a
     * missing password, a wrong password, an unknown user and an invalid key, the page contains
     * neither the password that was typed nor the one on file (SECRET01's is S3CR3T99; it is
     * also tried as the typed one). The same holds for the page that answers the next Enter with
     * nothing touched and the next invalid key.
     */
    @Test
    void noPasswordAppearsInAnyPage() {
        assertPasswordStaysDark(browser().get(SIGN_ON), "first screen");

        record Case(String key, String userId, String typed, String message, String afterUntouchedEnter) {}
        List<Case> cases = List.of(
                new Case("ENTER", "", "T0PS3CR7", ENTER_USER_ID, ENTER_USER_ID),
                new Case("ENTER", "", "S3CR3T99", ENTER_USER_ID, ENTER_USER_ID),
                new Case("ENTER", "SECRET01", "   ", ENTER_PASSWORD, ENTER_PASSWORD),
                new Case("ENTER", "SECRET01", "T0PS3CR7", WRONG_PASSWORD, WRONG_PASSWORD),
                new Case("ENTER", "NOSUCHID", "T0PS3CR7", USER_NOT_FOUND, USER_NOT_FOUND),
                new Case("ENTER", "NOSUCHID", "S3CR3T99", USER_NOT_FOUND, USER_NOT_FOUND),
                new Case("F5", "SECRET01", "T0PS3CR7", INVALID_KEY, ENTER_USER_ID),
                new Case("F5", "SECRET01", "S3CR3T99", INVALID_KEY, ENTER_USER_ID));
        for (Case c : cases) {
            String where = c.message() + " (typed '" + c.typed() + "')";
            WebClient client = browser();
            WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), c.key(),
                    Map.of("USERID", c.userId(), "PASSWD", c.typed())), c.message());
            assertPasswordStaysDark(page, where);

            WebClient.Response again = signOnPage(client, answer(client, page, "ENTER", Map.of()),
                    c.afterUntouchedEnter());
            assertPasswordStaysDark(again, where + ", next Enter");

            WebClient.Response other = signOnPage(client, answer(client, page, "F9", Map.of()), INVALID_KEY);
            assertPasswordStaysDark(other, where + ", next invalid key");
        }
    }

    /**
     * What the dark field holds in a page tells nothing about what was typed: after a wrong
     * password of eight characters and after one of two, after a missing user id and an unknown
     * user with either, and for a user whose password on file is eight underscores, the page
     * holds the same nine underscores.
     */
    @Test
    void whatThePasswordFieldHoldsInAPageIsTheSameWhateverWasTyped() {
        record Case(String userId, String message) {}
        for (Case c : List.of(new Case("SECRET01", WRONG_PASSWORD), new Case("", ENTER_USER_ID),
                new Case("NOSUCHID", USER_NOT_FOUND))) {
            WebClient one = browser();
            WebClient.Response eight = signOnPage(one, signOn(one, c.userId(), "T0PS3CR7"), c.message());
            WebClient two = browser();
            WebClient.Response couple = signOnPage(two, signOn(two, c.userId(), "XY"), c.message());

            assertEquals(UNTOUCHED, attribute(tag(eight, "PASSWD"), "value"), c.message() + ", eight typed");
            assertEquals(UNTOUCHED, attribute(tag(couple, "PASSWD"), "value"), c.message() + ", two typed");
        }
        WebClient client = browser();
        WebClient.Response underscores = signOnPage(client, signOn(client, "USER0002", "XY"), WRONG_PASSWORD);
        assertEquals(UNTOUCHED, attribute(tag(underscores, "PASSWD"), "value"), "a user whose password is underscores");
    }

    /**
     * Only the user id and the password are taken from a page that comes back. Values sent for
     * the protected fields are ignored: the header and the message are the program's, and a
     * program name of COADM01C sends nobody to the admin menu.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        Map<String, String> forged = new LinkedHashMap<>();
        for (String field : List.of("TRNNAME", "TITLE01", "TITLE02", "CURDATE", "CURTIME", "APPLID", "SYSID", "ERRMSG")) {
            forged.put(field, "FORGED");
        }
        forged.put("PGMNAME", "COADM01C");

        WebClient client = browser();
        Map<String, String> wrong = new LinkedHashMap<>(forged);
        wrong.putAll(Map.of("USERID", "USER0001", "PASSWD", "WRONGPWD"));
        WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), "ENTER", wrong), WRONG_PASSWORD);
        assertEquals("CC00", page.field("TRNNAME"));
        assertEquals("AWS Mainframe Modernization", page.field("TITLE01"));
        assertEquals("CardDemo", page.field("TITLE02"));
        assertEquals("01/15/24", page.field("CURDATE"));
        assertEquals("08:30:00", page.field("CURTIME"));
        assertEquals("CARDDEMO", page.field("APPLID"));
        assertEquals("CICS", page.field("SYSID"));
        assertFalse(page.body().contains("FORGED"), "a forged value is shown");

        Map<String, String> right = new LinkedHashMap<>(forged);
        right.putAll(Map.of("USERID", "USER0001", "PASSWD", "PASSWORD"));
        WebClient.Response answer = answer(client, client.get(SIGN_ON), "ENTER", right);
        assertTrue(answer.isRedirect(), "a successful sign-on leaves the screen (status " + answer.status() + ")");
        assertEquals(MAIN_MENU, path(answer.location()));
    }

    /**
     * The page carries every field of map COSGN0A once and every literal of the map as text, a
     * button for Enter and F3 and for every other function key, and labels a person can read
     * on the two inputs.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient.Response page = browser().get(SIGN_ON);
        MapConformance.assertPage("COSGN00C", page.body());

        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of(
                "This is a Credit Card Demo Application for Mainframe Modernization",
                "+========================================+",
                "|%%%%%%% NATIONAL RESERVE NOTE %%%%%%%%|",
                "|%(1) THE UNITED STATES OF KICSLAND (1)%|",
                "|%$$ ___ ******** $$%|",
                "|%$ {x} (o o) $%|",
                "|%$ ****** ( V ) O N E $%|",
                "|%(1) ---m-m--- (1)%|",
                "|%%~~~~~~~~~~~ ONE DOLLAR ~~~~~~~~~~~~~%%|",
                "Type your User ID and Password, then press ENTER:",
                "(8 Char)",
                "ENTER=Sign-on F3=Exit")) {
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
        for (String field : List.of("USERID", "PASSWD")) {
            String id = attribute(tag(page, field), "id");
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + id + "\"[^>]*>([^<]*)").matcher(page.body());
            assertTrue(label.find(), field + " has no label");
            assertFalse(label.group(1).isBlank(), field + " has an empty label");
            assertFalse(label.group(1).contains(field), field + " is labeled with its map name");
            assertEquals("8", attribute(tag(page, field), "maxlength"), field + " holds eight characters");
        }
    }

    // ------------------------------------------------------------------ input a terminal cannot send

    /**
     * A user id and a password longer than eight characters are cut to the field length before
     * the program sees them: 'USER00019' with 'PASSWORD9' signs USER0001 on.
     */
    @Test
    void valuesLongerThanTheFieldAreCutToEightCharacters() {
        WebClient client = browser();

        WebClient.Response answer = signOn(client, "USER00019", "PASSWORD9");

        assertTrue(answer.isRedirect(), "a successful sign-on leaves the screen (status " + answer.status() + ")");
        assertEquals(MAIN_MENU, path(answer.location()));
    }

    /**
     * Characters outside Latin-1 and control characters in the user id are data: the user is
     * looked up and not found.
     */
    @Test
    void charactersATerminalCannotSendAreLookedUpAsData() {
        for (String userId : List.of("\u65e5\u672c\u8a9e", "\u03a9\u20ac", "\ud83d\ude00", "A\u0007\u001bB")) {
            WebClient client = browser();

            signOnPage(client, signOn(client, userId, "PASSWORD"), USER_NOT_FOUND);

            assertNotSignedOn(client);
        }
    }

    /**
     * A page that comes back without one of its fields is a page on which that field was not
     * touched: without the user id it is asked for; without the password the field of a first
     * screen delivers the map's underscores, a wrong password for USER0001. Parameters the
     * screen does not have are ignored.
     */
    @Test
    void aFieldMissingFromTheRequestIsAnUntouchedField() {
        WebClient client = browser();
        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.remove("USERID");
        form.putAll(Map.of("key", "ENTER", "PASSWD", "PASSWORD"));
        signOnPage(client, client.send("POST", SIGN_ON, WebClient.encode(form)), ENTER_USER_ID);

        form = inputs(client.get(SIGN_ON));
        form.remove("PASSWD");
        form.putAll(Map.of("key", "ENTER", "USERID", "USER0001"));
        signOnPage(client, client.send("POST", SIGN_ON, WebClient.encode(form)), WRONG_PASSWORD);

        form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "PASSWORD", "NOSUCHFIELD", "x", "id", "1"));
        WebClient.Response answer = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(answer.isRedirect(), "a successful sign-on leaves the screen (status " + answer.status() + ")");
        assertEquals(MAIN_MENU, path(answer.location()));
    }

    /**
     * An empty request and the same page sent twice are answered with a page: the empty one with
     * the first screen, the repeated wrong password with the same refusal both times.
     */
    @Test
    void anEmptyRequestAndARepeatedSubmitAreAnsweredWithAPage() {
        WebClient client = browser();
        assertFirstScreen(client, client.send("POST", SIGN_ON, ""));

        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("key", "ENTER", "USERID", "USER0001", "PASSWD", "WRONGPWD"));
        signOnPage(client, client.send("POST", SIGN_ON, WebClient.encode(form)), WRONG_PASSWORD);
        signOnPage(client, client.send("POST", SIGN_ON, WebClient.encode(form)), WRONG_PASSWORD);
        assertNotSignedOn(client);
    }

    /**
     * Whatever is sent back as the answer to a page of this screen gets a page of the
     * application: to the first screen and to the screen a refused sign-on left.
     */
    @Test
    void hostileAnswersToAPageOfTheScreenGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COSGN00C", SIGN_ON, HostileInput.anonymous(app.baseUrl(), SIGN_ON));
        HostileInput.assertEveryAnswerGetsAPage("COSGN00C", SIGN_ON,
                () -> HostileInput.anonymous(app.baseUrl(), SIGN_ON).get()
                        .answer(SIGN_ON, "ENTER", Map.of("USERID", "USER0001", "PASSWD", "WRONGPWD")));
    }

    /**
     * A page sent back with a key that is not Enter or F1 to F24 is answered as any other key:
     * the invalid-key message, nothing validated or looked up, nobody signed on.
     */
    @Test
    void aKeyThatIsNoKeyIsAnsweredAsAnInvalidKey() {
        for (String key : List.of("F25", "F99", "F0", "PA1", "CLEAR", "<script>")) {
            WebClient client = browser();

            WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), key,
                    Map.of("USERID", "USER0001", "PASSWD", "PASSWORD")), INVALID_KEY);

            assertEquals("", page.field("USERID"), key + ": the typed user id is shown again");
            assertNotSignedOn(client);
        }
    }

    /**
     * A page sent back with no key at all, or with a blank one, is answered as any other key: the
     * invalid-key message as an error, the typed user id not shown again, the cursor on the user
     * id. The right user id and password it carries sign nobody on.
     */
    @Test
    void aPageSentBackWithoutAKeyIsAnsweredAsAnInvalidKey() {
        for (String key : Arrays.asList(null, "", "   ")) {
            String sent = key == null ? "no key" : "key '" + key + "'";
            WebClient client = browser();

            WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), key,
                    Map.of("USERID", "USER0001", "PASSWD", "PASSWORD")), INVALID_KEY);

            assertEquals("", page.field("USERID"), sent + ": the typed user id is shown again");
            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), sent);
            assertTrue(hasFocus(page, "USERID"), sent + ": the cursor is not on the user id");
            assertNotSignedOn(client);
            assertEquals("", signedOnUserId(client), sent + ": the session has a user id");
        }
    }

    /**
     * What a password field that comes back empty or untouched delivers. Untouched on the first
     * screen it holds the map's eight underscores: a wrong password for USER0001. Emptied, it is
     * no password, whatever the screen had put there. The screen then goes out with nothing in
     * the field, so the underscores are back: untouched again, a wrong password.
     */
    @Test
    void anEmptiedPasswordFieldIsNoPasswordAndTheUnderscoresReturnAfterIt() {
        WebClient client = browser();

        WebClient.Response untouched = signOnPage(client,
                answer(client, client.get(SIGN_ON), "ENTER", Map.of("USERID", "USER0001")), WRONG_PASSWORD);
        assertTrue(hasFocus(untouched, "PASSWD"), "the cursor is not on the password");

        WebClient.Response emptied = signOnPage(client,
                answer(client, untouched, "ENTER", Map.of("PASSWD", "")), ENTER_PASSWORD);
        assertEquals("USER0001", emptied.field("USERID"));
        assertTrue(hasFocus(emptied, "PASSWD"), "the cursor is not on the password");

        signOnPage(client, answer(client, emptied, "ENTER", Map.of()), WRONG_PASSWORD);

        WebClient fresh = browser();
        signOnPage(fresh, answer(fresh, fresh.get(SIGN_ON), "ENTER", Map.of("USERID", "USER0001", "PASSWD", "")),
                ENTER_PASSWORD);
    }

    /**
     * The password an error answer kept in the dark field is sent again as long as the field is
     * not touched, and is gone once the field is emptied. After 'User not found' with the right
     * password typed: the user id corrected and the password emptied is a missing password, and
     * the next untouched Enter meets the underscores, a wrong password; the same page answered
     * with only the user id corrected signs USER0001 on.
     */
    @Test
    void aKeptPasswordIsSentAgainUntilTheFieldIsEmptied() {
        WebClient client = browser();
        WebClient.Response kept = signOnPage(client, signOn(client, "NOSUCHID", "PASSWORD"), USER_NOT_FOUND);

        WebClient.Response emptied = signOnPage(client,
                answer(client, kept, "ENTER", Map.of("USERID", "USER0001", "PASSWD", "")), ENTER_PASSWORD);
        signOnPage(client, answer(client, emptied, "ENTER", Map.of()), WRONG_PASSWORD);
        assertNotSignedOn(client);

        assertHandsOver(answer(client, kept, "ENTER", Map.of("USERID", "USER0001")),
                "COMEN01C", "USER0001", "COSGN00C", "ENTER");
    }

    /** Sends a page back with Enter and without one of its fields, as a request made by hand can. */
    private static WebClient.Response answerWithout(WebClient client, WebClient.Response page, String missing,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        assertFalse(form.getOrDefault("state", "").isEmpty(), "the page carries no state to send back");
        assertNotNull(form.remove(missing), "the page has no input for " + missing);
        form.putAll(typed);
        form.put("key", "ENTER");
        return client.send("POST", SIGN_ON, WebClient.encode(form));
    }

    /**
     * A page that comes back without its password field delivers what the field held when the
     * page was made, on every page and not only on the first one. After 'User not found' with
     * the right password typed, the user id corrected signs USER0001 on with the kept password.
     * After a wrong password for USER0002, whose password is eight underscores, the kept wrong
     * one is sent again, not the underscores of a first screen. After a password of spaces the
     * spaces are sent again and the password is asked for.
     */
    @Test
    void aPasswordFieldMissingFromTheRequestDeliversWhatTheFieldHeld() {
        WebClient client = browser();
        WebClient.Response kept = signOnPage(client, signOn(client, "NOSUCHID", "PASSWORD"), USER_NOT_FOUND);
        assertHandsOver(answerWithout(client, kept, "PASSWD", Map.of("USERID", "USER0001")),
                "COMEN01C", "USER0001", "COSGN00C", "ENTER");
        assertEquals("USER0001", signedOnUserId(client), "the session belongs to the corrected user id");

        WebClient second = browser();
        WebClient.Response wrong = signOnPage(second, signOn(second, "USER0002", "PASSWORD"), WRONG_PASSWORD);
        WebClient.Response wrongAgain =
                signOnPage(second, answerWithout(second, wrong, "PASSWD", Map.of()), WRONG_PASSWORD);
        assertEquals("USER0002", wrongAgain.field("USERID"));
        assertTrue(hasFocus(wrongAgain, "PASSWD"), "the cursor is not on the password");
        assertNotSignedOn(second);

        WebClient third = browser();
        WebClient.Response spaces = signOnPage(third, signOn(third, "USER0001", "   "), ENTER_PASSWORD);
        WebClient.Response asked = signOnPage(third, answerWithout(third, spaces, "PASSWD", Map.of()), ENTER_PASSWORD);
        assertEquals("USER0001", asked.field("USERID"));
        assertEquals("error", attribute(tag(asked, "ERRMSG"), "data-message-kind"));
        assertTrue(hasFocus(asked, "PASSWD"), "the cursor is not on the password");
        assertNotSignedOn(third);
    }

    /**
     * The page that asks for the user id, which it returns: the field empty, the message an
     * error, the cursor on the user id, nobody signed on.
     */
    private static WebClient.Response assertUserIdAskedFor(WebClient client, WebClient.Response answer,
            String after) {
        WebClient.Response page = signOnPage(client, answer, ENTER_USER_ID);
        assertEquals("", page.field("USERID"), after + ": the user id is not empty");
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), after);
        assertTrue(hasFocus(page, "USERID"), after + ": the cursor is not on the user id");
        assertNotSignedOn(client);
        assertEquals("", signedOnUserId(client), after + ": the session has a user id");
        return page;
    }

    /**
     * A user id field that comes back empty was erased and is no user id, whatever the page had
     * shown in it: 'Please enter User ID ...', the field empty, nobody looked up or signed on.
     * On the first screen with the right password typed. On the pages that had kept a user id:
     * after a wrong password with the right password now typed (the user id the page showed is
     * not put back, although the two belong together), after an unknown user, after a missing
     * password, and after the user file could not be read. The password the first of these
     * pages received stays in its field: the user id typed again alone then signs on. This is
     * what the program's source gives (PROCESS-ENTER-KEY, the first blank check).
     */
    @Test
    void anEmptiedUserIdIsNoUserIdWhateverThePageShowedInIt() throws Exception {
        WebClient first = browser();
        assertUserIdAskedFor(first,
                answer(first, first.get(SIGN_ON), "ENTER", Map.of("USERID", "", "PASSWD", "PASSWORD")),
                "the first screen");

        WebClient client = browser();
        WebClient.Response wrong = signOnPage(client, signOn(client, "USER0001", "WRONGPWD"), WRONG_PASSWORD);
        assertEquals("USER0001", wrong.field("USERID"));
        WebClient.Response asked = assertUserIdAskedFor(client,
                answer(client, wrong, "ENTER", Map.of("USERID", "", "PASSWD", "PASSWORD")), "after a wrong password");
        assertHandsOver(answer(client, asked, "ENTER", Map.of("USERID", "USER0001")),
                "COMEN01C", "USER0001", "COSGN00C", "ENTER");

        client = browser();
        WebClient.Response unknown = signOnPage(client, signOn(client, "NOSUCHID", "PASSWORD"), USER_NOT_FOUND);
        assertEquals("NOSUCHID", unknown.field("USERID"));
        assertUserIdAskedFor(client, answer(client, unknown, "ENTER", Map.of("USERID", "")), "after an unknown user");

        client = browser();
        WebClient.Response noPassword = signOnPage(client, signOn(client, "USER0001", "   "), ENTER_PASSWORD);
        assertEquals("USER0001", noPassword.field("USERID"));
        assertUserIdAskedFor(client, answer(client, noPassword, "ENTER", Map.of("USERID", "")),
                "after a missing password");

        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dir).toString())) {
            admin.deleteCluster("USRSEC");
        }
        client = browser();
        WebClient.Response unread = signOnPage(client, signOn(client, "USER0001", "PASSWORD"), UNABLE_TO_VERIFY);
        assertEquals("USER0001", unread.field("USERID"));
        assertUserIdAskedFor(client, answer(client, unread, "ENTER", Map.of("USERID", "")),
                "after a user file that could not be read");
    }

    /**
     * A password of spaces is received as spaces and the screen is sent from the area it was
     * received into (PROCESS-ENTER-KEY, SEND-SIGNON-SCREEN), so the field holds the spaces: every
     * further Enter with nothing touched asks for the password again, on a fresh screen and over
     * a password an earlier error had kept. The message expected is the one the program's
     * source gives.
     */
    @Test
    void aPasswordOfSpacesStaysInTheFieldAndIsRefusedOnEveryUntouchedEnter() {
        WebClient client = browser();
        WebClient.Response page = signOnPage(client, signOn(client, "USER0001", "   "), ENTER_PASSWORD);
        for (int enter = 2; enter <= 3; enter++) {
            page = signOnPage(client, answer(client, page, "ENTER", Map.of()), ENTER_PASSWORD);
            assertEquals("USER0001", page.field("USERID"));
            assertTrue(hasFocus(page, "PASSWD"), "the cursor is not on the password");
        }

        WebClient other = browser();
        WebClient.Response wrong = signOnPage(other, signOn(other, "USER0001", "WRONGPWD"), WRONG_PASSWORD);
        WebClient.Response spaces = signOnPage(other,
                answer(other, wrong, "ENTER", Map.of("PASSWD", "        ")), ENTER_PASSWORD);
        signOnPage(other, answer(other, spaces, "ENTER", Map.of()), ENTER_PASSWORD);
    }

    /**
     * The session carries the user id and the user type as they are on file (CDEMO-USER-ID,
     * CDEMO-USER-TYPE): 'A' and 'U', and also 'X', a space and a lower-case 'a', which are not
     * turned into 'U'. Only 'A' is transferred to the admin menu.
     */
    @Test
    void theSessionCarriesTheUserIdAndTheUserTypeAsStored() {
        record Case(String userId, char type, String menu) {}
        for (Case c : List.of(
                new Case("ADMIN001", 'A', "COADM01C"),
                new Case("USER0001", 'U', "COMEN01C"),
                new Case("TYPEX001", 'X', "COMEN01C"),
                new Case("TYPEBLNK", ' ', "COMEN01C"),
                new Case("TYPELOWA", 'a', "COMEN01C"))) {
            WebClient client = browser();

            WebClient.Response answer = signOn(client, c.userId().toLowerCase(), "PASSWORD");

            assertHandsOver(answer, c.menu(), c.userId(), "COSGN00C", "ENTER");
            SignedOnUser user = sessionUser(session(client)).orElse(null);
            assertNotNull(user, c.userId() + ": the session belongs to nobody");
            assertEquals(c.userId(), user.id(), "user id of the session");
            assertEquals(c.type(), user.type().code(), c.userId() + ": user type of the session");
        }
    }

    /**
     * A session that nobody signed on in has no user: before a sign-on, after a refused one and
     * after F3 on the sign-on screen.
     */
    @Test
    void aSessionWithoutASignOnBelongsToNobody() {
        WebClient client = browser();
        signOnPage(client, signOn(client, "USER0001", "WRONGPWD"), WRONG_PASSWORD);
        if (session(client) != null) {
            assertTrue(sessionUser(session(client)).isEmpty(), "a refused sign-on left a user in the session");
        }

        assertTrue(signOn(client, "USER0001", "PASSWORD").isRedirect(), "the user is signed on");
        Map.Entry<String, String> signedOn = session(client);
        assertEquals("USER0001", sessionUser(signedOn).map(SignedOnUser::id).orElse(null));

        client.follow(answer(client, client.get(SIGN_ON), "F3", Map.of()));
        assertTrue(sessionUser(signedOn).isEmpty(), "the session survived F3 on the sign-on screen");
    }

    /**
     * F3 on the main menu transfers to the sign-on program with nothing handed over, and the
     * signed-on state ends there and then: before any key is pressed on the sign-on screen the
     * old session cookie opens neither the menus nor the transaction list, and belongs to nobody.
     */
    @Test
    void f3OnTheMainMenuEndsTheSession() {
        assertF3OnTheMenuEndsTheSession("USER0001", "COMEN01C", "COTRN00C");
    }

    /**
     * F3 on the admin menu does the same for an administrator: the old cookie opens neither the
     * menus nor the user list.
     */
    @Test
    void f3OnTheAdminMenuEndsTheSession() {
        assertF3OnTheMenuEndsTheSession("ADMIN001", "COADM01C", "COUSR00C");
    }

    private static void assertF3OnTheMenuEndsTheSession(String userId, String menuProgram, String anotherProgram) {
        String menuUrl = ScreenCatalog.get().url(menuProgram);
        WebClient client = browser();
        WebClient.Response menu = arrive(client, signOn(client, userId, "PASSWORD"));
        assertEquals(200, menu.status());
        assertEquals(menuProgram, menu.program(), "the menu is shown");
        Map.Entry<String, String> signedOn = session(client);
        assertEquals(userId, sessionUser(signedOn).map(SignedOnUser::id).orElse(null));

        WebClient.Response left = answer(client, menuUrl, menu, "F3", Map.of());

        assertTrue(sentToSignOn(left), "F3 on the menu answered " + left.status() + " " + left.location());
        assertFalse(left.location().contains("?"), "the menu hands something over: " + left.location());
        assertTrue(sessionUser(signedOn).isEmpty(), "the session still has its user");
        WebClient old = browserWith(signedOn);
        assertNotSignedOn(old);
        assertTrue(sentToSignOn(old.get(ScreenCatalog.get().url(anotherProgram))),
                "the old session still opens " + anotherProgram);
        assertEquals("", signedOnUserId(browserWith(signedOn)), "the old session still belongs to a user");
        assertFirstScreen(client, left);
    }

    /**
     * How the password field is read when a page comes back. The nine underscores of the page,
     * or no password at all, mean the field was not touched. Anything else was typed: eight
     * underscores typed over a kept password are a password of eight underscores. USER0002's
     * password is eight underscores: refused with PASSWORD, it signs on when eight underscores
     * are typed, and is refused again when the page comes back untouched, because the kept
     * PASSWORD is sent again.
     */
    @Test
    void eightUnderscoresTypedAreAPasswordAndTheNineOfThePageAreAnUntouchedField() {
        WebClient client = browser();
        WebClient.Response kept = signOnPage(client, signOn(client, "USER0002", "PASSWORD"), WRONG_PASSWORD);

        signOnPage(client, answer(client, kept, "ENTER", Map.of("PASSWD", UNTOUCHED)), WRONG_PASSWORD);
        signOnPage(client, answer(client, kept, "ENTER", Map.of()), WRONG_PASSWORD);
        assertNotSignedOn(client);

        assertHandsOver(answer(client, kept, "ENTER", Map.of("PASSWD", "________")),
                "COMEN01C", "USER0002", "COSGN00C", "ENTER");

        WebClient fresh = browser();
        assertHandsOver(answer(fresh, fresh.get(SIGN_ON), "ENTER", Map.of("USERID", "USER0002", "PASSWD", UNTOUCHED)),
                "COMEN01C", "USER0002", "COSGN00C", "ENTER");
    }

    /**
     * Eight underscores typed over a kept right password are not the kept password: after 'User
     * not found' with PASSWORD typed, the user id corrected to USER0001 and eight underscores
     * typed give a wrong password, while the same page with only the user id corrected signs
     * on.
     */
    @Test
    void eightUnderscoresTypedOverAKeptRightPasswordAreAWrongPassword() {
        WebClient client = browser();
        WebClient.Response kept = signOnPage(client, signOn(client, "NOSUCHID", "PASSWORD"), USER_NOT_FOUND);

        WebClient.Response typed = signOnPage(client,
                answer(client, kept, "ENTER", Map.of("USERID", "USER0001", "PASSWD", "________")), WRONG_PASSWORD);
        assertTrue(hasFocus(typed, "PASSWD"), "the cursor is not on the password");
        assertNotSignedOn(client);

        assertHandsOver(answer(client, kept, "ENTER", Map.of("USERID", "USER0001", "PASSWD", UNTOUCHED)),
                "COMEN01C", "USER0001", "COSGN00C", "ENTER");
    }

    // ------------------------------------------------------------------ Clear, PA1 and PA2

    /**
     * What a browser sends for Clear, PA1 or PA2 on a page: the key and what the page carries
     * for the server, and no field of the screen.
     */
    private static WebClient.Response answerWithTheKeyAlone(WebClient client, WebClient.Response page, String key) {
        Map<String, String> form = new LinkedHashMap<>();
        Matcher input = Pattern.compile("<input\\b[^>]*>").matcher(page.body());
        while (input.find()) {
            String name = attribute(input.group(), "name");
            if (name != null && !name.equals("key") && "hidden".equals(attribute(input.group(), "type"))
                    && attribute(input.group(), "data-field") == null) {
                form.put(name, String.valueOf(attribute(input.group(), "value")));
            }
        }
        assertFalse(form.getOrDefault("state", "").isEmpty(), "the page carries no state to send back");
        assertFalse(form.containsKey("USERID") || form.containsKey("PASSWD"), "a field of the screen is sent: " + form);
        form.put("key", key);
        return client.send("POST", SIGN_ON, WebClient.encode(form));
    }

    /**
     * Clear, PA1 and PA2 have no button on the page. Sent with no field of the screen, each is
     * answered as any other key: the invalid-key message as an error, an empty user id with the
     * cursor on it, and the dark field holding the map's underscores again. The right password
     * an unknown-user answer had kept is lost with it: the user id corrected on the page that
     * answers the key meets a wrong password, and nobody is signed on.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneAreAnsweredAsInvalidKeys() {
        WebClient.Response first = browser().get(SIGN_ON);
        assertEquals("COSGN00C", first.program(), "the sign-on screen is shown");
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            Pattern button = Pattern.compile("data-key=\"" + key + "\"", Pattern.CASE_INSENSITIVE);
            assertFalse(button.matcher(first.body()).find(), "the page has a button for " + key);

            WebClient client = browser();
            WebClient.Response kept = signOnPage(client, signOn(client, "NOSUCHID", "PASSWORD"), USER_NOT_FOUND);

            WebClient.Response page = signOnPage(client, answerWithTheKeyAlone(client, kept, key), INVALID_KEY);

            assertEquals("", page.field("USERID"), key + ": the user id is shown again");
            assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), key);
            assertTrue(hasFocus(page, "USERID"), key + ": the cursor is not on the user id");
            assertEquals(UNTOUCHED, attribute(tag(page, "PASSWD"), "value"),
                    key + ": what the page holds in the dark field");
            assertNotSignedOn(client);

            signOnPage(client, answer(client, page, "ENTER", Map.of("USERID", "USER0001")), WRONG_PASSWORD);
            assertNotSignedOn(client);
        }
    }

    /**
     * Clear, PA1 or PA2 in a request that brings back no page of this screen starts the
     * conversation like any other key: the first screen with no message, and nobody signed on
     * although the request carries a right user id and password.
     */
    @Test
    void clearPa1AndPa2ThatBringBackNoPageShowTheFirstScreen() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            assertFirstScreen(client, client.send("POST", SIGN_ON, WebClient.encode(Map.of("key", key))));

            WebClient other = browser();
            assertFirstScreen(other, other.send("POST", SIGN_ON,
                    WebClient.encode(Map.of("key", key, "USERID", "USER0001", "PASSWD", "PASSWORD"))));
            assertNotSignedOn(other);
        }
    }

    // ------------------------------------------------------------------ upper case

    /** Signs on from a fresh browser and returns the answer, a redirect not followed. */
    private static WebClient.Response freshSignOn(String userId, String password) {
        return signOn(browser(), userId, password);
    }

    /**
     * Only the letters a to z are put in upper case; a letter outside them stays as it was
     * typed, in the user id and in the password. 'andr' with a small e acute finds the record
     * stored with the small e acute and is handed on that way; 'ren' with a small e acute does
     * not find the record stored with the capital, which the capital typed finds. The sharp s
     * stays one character. A password stored with the small e acute matches the small one typed
     * and not the capital; one stored with the capital matches the capital typed and not the
     * small one. This is fixed here from the program's source (PROCESS-ENTER-KEY, FUNCTION
     * UPPER-CASE); see
     * docs/programs/COSGN00C/README.md.
     */
    @Test
    void aLetterOutsideAToZIsNotPutInUpperCase() {
        assertHandsOver(freshSignOn("andr" + SMALL_E_ACUTE, "password"),
                "COMEN01C", "ANDR" + SMALL_E_ACUTE + "   ", "COSGN00C", "ENTER");

        WebClient client = browser();
        WebClient.Response refused =
                signOnPage(client, signOn(client, "ren" + SMALL_E_ACUTE, "PASSWORD"), USER_NOT_FOUND);
        assertEquals("ren" + SMALL_E_ACUTE, attribute(tag(refused, "USERID"), "value"),
                "the user id is shown as typed");
        assertNotSignedOn(client);
        assertHandsOver(freshSignOn("ren" + CAPITAL_E_ACUTE, "password"),
                "COMEN01C", "REN" + CAPITAL_E_ACUTE + "    ", "COSGN00C", "ENTER");

        assertHandsOver(freshSignOn("stra" + SHARP_S + "e", "password"),
                "COMEN01C", "STRA" + SHARP_S + "E  ", "COSGN00C", "ENTER");

        assertHandsOver(freshSignOn("cafeusr1", "caf" + SMALL_E_ACUTE), "COMEN01C", "CAFEUSR1", "COSGN00C", "ENTER");
        client = browser();
        signOnPage(client, signOn(client, "cafeusr1", "caf" + CAPITAL_E_ACUTE), WRONG_PASSWORD);
        assertNotSignedOn(client);

        assertHandsOver(freshSignOn("cafeusr2", "caf" + CAPITAL_E_ACUTE), "COMEN01C", "CAFEUSR2", "COSGN00C", "ENTER");
        client = browser();
        signOnPage(client, signOn(client, "cafeusr2", "caf" + SMALL_E_ACUTE), WRONG_PASSWORD);
        assertNotSignedOn(client);
    }

    /**
     * Square brackets and a circumflex are data like every other punctuation mark, in the user
     * id and in the password: 'a[b]c^d' finds the record stored as 'A[B]C^D' and is handed on
     * that way; with one of the three typed as a brace, a parenthesis or a tilde no record is
     * found and the user id is shown as typed. The password 'p[q]r^s' matches the stored
     * 'P[Q]R^S'; typed with braces and a tilde it is wrong. This is fixed here from the
     * program's source
     * (PROCESS-ENTER-KEY, FUNCTION UPPER-CASE; READ-USER-SEC-FILE); see
     * docs/programs/COSGN00C/README.md.
     */
    @Test
    void squareBracketsAndACircumflexAreDataInTheUserIdAndThePassword() {
        assertHandsOver(freshSignOn("a[b]c^d", "password"), "COMEN01C", "A[B]C^D ", "COSGN00C", "ENTER");

        for (String typed : List.of("a{b]c^d", "a[b)c^d", "a[b]c~d", "a[b]c^e")) {
            WebClient client = browser();
            WebClient.Response refused = signOnPage(client, signOn(client, typed, "PASSWORD"), USER_NOT_FOUND);
            assertEquals(typed, attribute(tag(refused, "USERID"), "value"), "the user id is shown as typed");
            assertTrue(hasFocus(refused, "USERID"), typed + ": the cursor is not on the user id");
            assertNotSignedOn(client);
        }

        assertHandsOver(freshSignOn("bracket1", "p[q]r^s"), "COMEN01C", "BRACKET1", "COSGN00C", "ENTER");
        WebClient client = browser();
        WebClient.Response refused = signOnPage(client, signOn(client, "bracket1", "p{q}r~s"), WRONG_PASSWORD);
        assertEquals("bracket1", refused.field("USERID"), "the user id is kept");
        assertTrue(hasFocus(refused, "PASSWD"), "the cursor is not on the password");
        assertNotSignedOn(client);
    }

    /**
     * Upper case does not depend on the language the server runs in: with Turkish as the
     * language, whose own capital of 'i' is a dotted one, 'admin001' is still looked up as
     * ADMIN001 and 'pin12345' still matches the stored PIN12345.
     */
    @Test
    void upperCaseDoesNotDependOnTheLanguageOfTheServer() {
        Locale usual = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertHandsOver(freshSignOn("admin001", "password"), "COADM01C", "ADMIN001", "COSGN00C", "ENTER");
            assertHandsOver(freshSignOn("pinuser1", "pin12345"), "COMEN01C", "PINUSER1", "COSGN00C", "ENTER");
        } finally {
            Locale.setDefault(usual);
        }
    }

    // ------------------------------------------------------------------ a stored password of spaces

    /**
     * A user whose stored password is eight spaces cannot be signed on by anything a page can
     * send back. A password of spaces and an emptied password field are refused with 'Please
     * enter Password ...' before the user is looked up; an untouched field of a first screen
     * delivers the map's underscores, and a typed password is compared as typed: both are wrong.
     */
    @Test
    void aStoredPasswordOfSpacesIsMatchedByNothingAPageCanSendBack() {
        record Case(String sent, String password, String message) {}
        for (Case c : List.of(
                new Case("eight spaces", "        ", ENTER_PASSWORD),
                new Case("one space", " ", ENTER_PASSWORD),
                new Case("an emptied field", "", ENTER_PASSWORD),
                new Case("an untouched field", UNTOUCHED, WRONG_PASSWORD),
                new Case("a typed password", "PASSWORD", WRONG_PASSWORD))) {
            WebClient client = browser();

            WebClient.Response page = signOnPage(client, signOn(client, "USER0003", c.password()), c.message());

            assertEquals("USER0003", page.field("USERID"), c.sent() + ": the user id is kept");
            assertTrue(hasFocus(page, "PASSWD"), c.sent() + ": the cursor is not on the password");
            assertNotSignedOn(client);
        }
    }

    // ------------------------------------------------------------------ no field is marked in error

    /** Elements that have no content and therefore no closing tag. */
    private static final Set<String> EMPTY_ELEMENTS = Set.of("input", "meta", "link", "br", "hr", "img");

    /** The opening tag of the label of a field of the map. */
    private static String labelTag(WebClient.Response page, String field) {
        String id = attribute(tag(page, field), "id");
        assertNotNull(id, field + " has no id for a label to name");
        Matcher label = Pattern.compile("<label\\b[^>]*\\bfor=\"" + Pattern.quote(id) + "\"[^>]*>")
                .matcher(page.body());
        assertTrue(label.find(), "the page has no label for " + field);
        return label.group();
    }

    /** The opening tag of the element that directly contains a field of the map. */
    private static String containerTag(WebClient.Response page, String field) {
        int fieldAt = page.body().indexOf(tag(page, field));
        Deque<String> open = new ArrayDeque<>();
        Matcher element = Pattern.compile("<!--.*?-->|<(/?)([a-zA-Z][\\w-]*)\\b[^>]*>", Pattern.DOTALL)
                .matcher(page.body());
        while (element.find() && element.start() < fieldAt) {
            boolean comment = element.group(2) == null;
            if (comment || element.group().endsWith("/>")
                    || EMPTY_ELEMENTS.contains(element.group(2).toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (element.group(1).isEmpty()) {
                open.push(element.group());
            } else if (!open.isEmpty()) {
                open.pop();
            }
        }
        assertFalse(open.isEmpty(), field + " stands in no element");
        return open.peek();
    }

    /**
     * How a field is presented on a page: the class and the style of its own element, of its
     * label and of the element that directly contains it.
     */
    private static List<String> presentation(WebClient.Response page, String field) {
        List<String> presentation = new ArrayList<>();
        for (String element : List.of(tag(page, field), labelTag(page, field), containerTag(page, field))) {
            presentation.add("class " + attribute(element, "class"));
            presentation.add("style " + attribute(element, "style"));
        }
        return presentation;
    }

    /**
     * Fails when a page flags the user id or the password as invalid, presents one of them in
     * another way than the first screen does, or uses the style sheet's mark of a field in error
     * (the class in-error) anywhere.
     */
    private static void assertNoFieldIsMarked(WebClient.Response firstScreen, WebClient.Response page, String where) {
        assertFalse(Pattern.compile("(?<![\\w-])in-error(?![\\w-])").matcher(page.body()).find(),
                where + ": the page uses the mark of a field in error");
        for (String field : List.of("USERID", "PASSWD")) {
            assertFalse(Pattern.compile("(?<![\\w-])aria-invalid\\b").matcher(tag(page, field)).find(),
                    where + ": " + field + " is flagged as invalid");
            assertEquals(presentation(firstScreen, field), presentation(page, field),
                    where + ": " + field + " is not presented as on the first screen");
        }
    }

    /**
     * No field is ever marked in error: the program moves no attribute, color or highlight to
     * the map, so the user id and the password are presented after each of its six messages
     * exactly as on the first screen, where nothing is wrong. Neither is flagged as invalid and
     * neither changes its style after 'Please enter User ID ...', 'Please enter Password ...',
     * 'Wrong Password. Try again ...', 'User not found. Try again ...', 'Invalid key pressed.
     * Please see below...' and 'Unable to verify the User ...', nor on the page that answers the
     * next Enter with nothing touched. The cursor alone shows which field a message is about.
     */
    @Test
    void noMessageMarksTheUserIdOrThePasswordInError() throws Exception {
        WebClient opener = browser();
        WebClient.Response first = opener.get(SIGN_ON);
        assertFirstScreen(opener, first);
        assertNoFieldIsMarked(first, first, "first screen");

        record Case(String key, String userId, String password, String message, String cursor, String next) {}
        List<Case> cases = List.of(
                new Case("ENTER", "", "PASSWORD", ENTER_USER_ID, "USERID", ENTER_USER_ID),
                new Case("ENTER", "USER0001", "        ", ENTER_PASSWORD, "PASSWD", ENTER_PASSWORD),
                new Case("ENTER", "USER0001", "WRONGPWD", WRONG_PASSWORD, "PASSWD", WRONG_PASSWORD),
                new Case("ENTER", "NOSUCHID", "PASSWORD", USER_NOT_FOUND, "USERID", USER_NOT_FOUND),
                new Case("F5", "USER0001", "PASSWORD", INVALID_KEY, "USERID", ENTER_USER_ID),
                new Case("ENTER", "USER0001", "PASSWORD", UNABLE_TO_VERIFY, "USERID", UNABLE_TO_VERIFY));
        for (Case c : cases) {
            if (c.message().equals(UNABLE_TO_VERIFY)) {
                try (VsamSqliteClusterAdmin admin =
                        VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dir).toString())) {
                    admin.deleteCluster("USRSEC");
                }
            }
            WebClient client = browser();
            WebClient.Response page = signOnPage(client, answer(client, client.get(SIGN_ON), c.key(),
                    Map.of("USERID", c.userId(), "PASSWD", c.password())), c.message());

            assertNoFieldIsMarked(first, page, c.message());
            String other = c.cursor().equals("USERID") ? "PASSWD" : "USERID";
            assertTrue(hasFocus(page, c.cursor()), c.message() + ": the cursor is not on " + c.cursor());
            assertFalse(hasFocus(page, other), c.message() + ": the cursor is on " + other + " as well");

            WebClient.Response again = signOnPage(client, answer(client, page, "ENTER", Map.of()), c.next());
            assertNoFieldIsMarked(first, again, c.message() + ", next Enter");
        }
    }
}
