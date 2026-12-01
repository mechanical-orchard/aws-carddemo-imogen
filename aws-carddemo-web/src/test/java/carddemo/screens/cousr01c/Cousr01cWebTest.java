package carddemo.screens.cousr01c;

import static carddemo.screens.cousr01c.Cousr01cConversation.ALREADY_EXISTS;
import static carddemo.screens.cousr01c.Cousr01cConversation.ENTER_USER_ID;
import static carddemo.screens.cousr01c.Cousr01cConversation.FIRST_NAME_EMPTY;
import static carddemo.screens.cousr01c.Cousr01cConversation.INVALID_KEY;
import static carddemo.screens.cousr01c.Cousr01cConversation.LAST_NAME_EMPTY;
import static carddemo.screens.cousr01c.Cousr01cConversation.NEWUSR01_ADDED;
import static carddemo.screens.cousr01c.Cousr01cConversation.PASSWORD_EMPTY;
import static carddemo.screens.cousr01c.Cousr01cConversation.PROTECTED_FIELDS;
import static carddemo.screens.cousr01c.Cousr01cConversation.SAMPLE_USERS;
import static carddemo.screens.cousr01c.Cousr01cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.cousr01c.Cousr01cConversation.TYPED_FIELDS;
import static carddemo.screens.cousr01c.Cousr01cConversation.UNABLE_TO_ADD;
import static carddemo.screens.cousr01c.Cousr01cConversation.USER_ID_EMPTY;
import static carddemo.screens.cousr01c.Cousr01cConversation.USER_TYPE_EMPTY;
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
import carddemo.screens.cousr01c.Cousr01cConversation.Person;
import carddemo.web.HostileInput;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.yaml.snakeyaml.Yaml;

/**
 * What the form that adds a user (COUSR01C) must do as a web page and a terminal never shows:
 * which requests reach it at all, what a page must bring back to be received, the password
 * that is kept across redisplays without ever being written into a page, fields emptied after
 * the page showed content in them, two pages of the form in one session, the session no
 * answer changes, the cursor and the kind of each message, and what is made of input a browser
 * can send and a terminal cannot. Expected texts and states are those of the COBOL program, of
 * map COUSR1A and of the record layout CSUSR01Y.
 */
class Cousr01cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String MENU = ScreenCatalog.get().url("COADM01C");
    private static final String FORM = ScreenCatalog.get().url("COUSR01C");

    /**
     * What a page holds in the password field when the field holds a password: the same nine
     * underscores whatever was typed, one more than the field takes.
     */
    private static final String UNTOUCHED = "_________";

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cousr01c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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
     * Writes the six data files anew: the ten users and the other records every test of the
     * form starts with, and one user whose stored type is neither that of an administrator nor
     * that of a regular user.
     */
    private static void writeRecords() {
        ScreenData data = new ScreenData(dir);
        Cousr01cConversation.records(data, SAMPLE_USERS);
        data.add(ScreenData.File.USRSEC, Cousr01cConversation.user(new Person("TYPEX001", "Xavier", "Other", "PASSWORD", "X")));
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Asserts that no record of any data file has changed since the fixture wrote them. */
    private static void assertNobodyAdded(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
    }

    /**
     * Asserts that the user file holds the users of the fixture, each unchanged, and besides
     * them exactly the users named; the other files are unchanged.
     */
    private static void assertAdded(String... userIds) {
        Map<String, Map<String, String>> now = DataDump.of(dir);
        Map<String, String> users = new LinkedHashMap<>(now.get("USRSEC"));
        List<String> added = new ArrayList<>();
        users.keySet().removeIf(key -> {
            if (recordsOnFile.get("USRSEC").containsKey(key)) {
                return false;
            }
            added.add(new String(HexFormat.of().parseHex(key), StandardCharsets.ISO_8859_1).stripTrailing());
            return true;
        });
        List<String> expected = new ArrayList<>(List.of(userIds));
        expected.sort(null);
        added.sort(null);
        assertEquals(expected, added, "users added");
        assertEquals(recordsOnFile.get("USRSEC"), users, "the users that were on file");
        for (String file : recordsOnFile.keySet()) {
            if (!file.equals("USRSEC")) {
                assertEquals(recordsOnFile.get(file), now.get(file), file + " changed");
            }
        }
    }

    private static void assertRecord(String userId, String firstName, String lastName, String password, String type) {
        Cousr01cConversation.assertRecord(dir, userId, firstName, lastName, password, type);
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

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what a key really hands over.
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

    /** What a transfer hands over, or null when its address carries nothing. */
    private static Map<String, Object> handedOver(WebClient.Response transfer) {
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = transfer.location().indexOf(parameter);
        return at < 0 ? null : unsealed(transfer.location().substring(at + parameter.length()));
    }

    // ------------------------------------------------------------------ the form as a page

    /**
     * What a page of the form is expected to hold in its five fields.
     *
     * @param firstName what FNAME shows from its first position, empty for nothing
     * @param lastName what LNAME shows
     * @param userId what USERID shows
     * @param userType what USRTYPE shows
     * @param passwordKept whether the dark field holds a password the next key sends again
     */
    private record Held(String firstName, String lastName, String userId, String userType, boolean passwordKept) {}

    /** The form with nothing in its fields. */
    private static final Held BLANK = new Held("", "", "", "", false);

    /** The four visible values with a password kept in the dark field. */
    private static Held kept(String firstName, String lastName, String userId, String userType) {
        return new Held(firstName, lastName, userId, userType, true);
    }

    /** The four visible values with nothing in the dark field. */
    private static Held noPassword(String firstName, String lastName, String userId, String userType) {
        return new Held(firstName, lastName, userId, userType, false);
    }

    /** JOHN SMITH, NEWUSR01, type U as typed fields of a request, with the password SECRET01. */
    private static Map<String, String> completeForm() {
        return typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");
    }

    private static Map<String, String> typed(String firstName, String lastName, String userId, String password,
            String userType) {
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("FNAME", firstName);
        typed.put("LNAME", lastName);
        typed.put("USERID", userId);
        typed.put("PASSWD", password);
        typed.put("USRTYPE", userType);
        typed.values().removeIf(v -> v == null);
        return typed;
    }

    /** The field the program places the cursor in with each message (MOVE -1 TO ...L before the send). */
    private static String cursorWith(String message) {
        return switch (message) {
            case LAST_NAME_EMPTY -> "LNAME";
            case USER_ID_EMPTY -> "USERID";
            case PASSWORD_EMPTY -> "PASSWD";
            case USER_TYPE_EMPTY -> "USRTYPE";
            default -> "FNAME";
        };
    }

    private static boolean isSuccess(String message) {
        return message.startsWith("User ") && message.endsWith(" has been added ...");
    }

    /**
     * The page of the form an answer leads to, as every send of the form looks: CU01 and
     * COUSR01C in the header, the titles, date and time, what the four visible fields show and
     * the whole message. Fails when the answer is another page.
     *
     * <p>The program moves no attribute of the map but the color of the message, so every send
     * also has the state of the page ({@link #assertPageState}).
     */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Held held, String message) {
        return formPageAt(client, answer, "01/15/24", "08:30:00", held, message);
    }

    /**
     * {@link #formPage} for a send at another moment than the usual one.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    private static WebClient.Response formPageAt(WebClient client, WebClient.Response answer, String date, String time,
            Held held, String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COUSR01C", page.program(), "the form is shown");
        assertEquals("CU01", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals(date, shown(page, "CURDATE"), "date of the send with '" + message + "'");
        assertEquals(time, shown(page, "CURTIME"), "time of the send with '" + message + "'");
        assertEquals(held.firstName(), shown(page, "FNAME"), "what FNAME shows");
        assertEquals(held.lastName(), shown(page, "LNAME"), "what LNAME shows");
        assertEquals(held.userId(), shown(page, "USERID"), "what USERID shows");
        assertEquals(held.userType(), shown(page, "USRTYPE"), "what USRTYPE shows");
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, held, message);
        return page;
    }

    /**
     * The state of a page of the form, which is that of map COUSR1A in every answer: each of
     * the twelve fields on the page once; the first name, the last name, the user id and the
     * user type inputs that can be typed into and show their content; the password an input
     * that can be typed into and never shows its content (ATTRB=(DRK,FSET,UNPROT)), holding
     * the mark of an untouched field when it keeps a password and nothing otherwise; the six
     * header fields and the message line protected and shown. No field is marked in error: the
     * program only places the cursor, in the field its message names, else in the first name.
     * The message line is red by the map, so every message is an error but 'User ... has been
     * added ...', before which the program moves DFHGREEN to ERRMSGC; an empty message line has
     * no kind.
     */
    private static void assertPageState(WebClient.Response page, Held held, String message) {
        String state = "'" + message + "'";
        List<String> fields = new ArrayList<>(PROTECTED_FIELDS);
        fields.addAll(TYPED_FIELDS);
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
        }
        for (String field : TYPED_FIELDS) {
            String input = tag(page, field);
            assertTrue(isInput(input), state + ": " + field + " is no input");
            assertFalse(has(input, "readonly") || has(input, "disabled"), state + ": " + field + " cannot be typed into");
            assertNull(attribute(input, "aria-invalid"), state + ": " + field + " is marked in error");
            assertFalse(has(input, "hidden") || "hidden".equalsIgnoreCase(attribute(input, "type")),
                    state + ": " + field + " is not on show");
            assertEquals(field.equals("PASSWD"), "password".equalsIgnoreCase(attribute(input, "type")),
                    state + ": " + field + (field.equals("PASSWD") ? " shows what is typed" : " hides what is typed"));
            assertEquals(field.equals(cursorWith(message)), has(input, "autofocus"), state + ": the cursor and " + field);
        }
        String password = attribute(tag(page, "PASSWD"), "value");
        assertEquals(held.passwordKept() ? UNTOUCHED : "", password == null ? "" : password,
                state + ": what the page holds in the password field");
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(has(shownAs, "hidden") || "password".equalsIgnoreCase(attribute(shownAs, "type")),
                    state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
        }
        String kind = message.isEmpty() ? null : isSuccess(message) ? "success" : "error";
        assertEquals(kind, attribute(tag(page, "ERRMSG"), "data-message-kind"), state + ": kind of the message");
    }

    /** The form as an arrival shows it: nothing in its fields, no message, the cursor in the first name. */
    private static WebClient.Response freshForm(WebClient client, WebClient.Response answer) {
        return formPage(client, answer, BLANK, "");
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

    /** Signs an administrator on and takes option 2 of the menu; the answer is the transfer to the form, not followed. */
    private static WebClient.Response takeOptionTwo(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(MENU, path(taken.location()), userId + " is sent to the menu for administrators");
        WebClient.Response menu = followed(client, taken);
        assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "02", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "option 2 does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
    }

    /** Signs an administrator on and walks to the form by option 2 of the menu: the form as it arrives. */
    private static WebClient.Response arriveOnTheForm(WebClient client, String userId) {
        return freshForm(client, takeOptionTwo(client, userId));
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

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and the page's state, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        return client.send("POST", FORM, WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key)));
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
    }

    private static boolean opensTheForm(WebClient client) {
        WebClient.Response page = client.get(FORM);
        return page.status() == 200 && "COUSR01C".equals(page.program());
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
        WebClient.Response again = client.get(MAIN_MENU);
        assertTrue(again.status() == 200 && "COMEN01C".equals(again.program()), what + ": the user is no longer signed on");
    }

    // ------------------------------------------------------------------ which requests reach the form

    /**
     * The form needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen and adds
     * nobody although it carries the complete form and Enter. The administrator who then signs
     * on arrives on the menu, not on the form.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOnAndNobodyIsAdded() {
        String sent = WebClient.encode(with(completeForm(), "key", "ENTER"));
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body ? client.send(method, FORM, sent) : client.send(method, FORM + "?" + sent, null);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertNobodyAdded("after " + method + " with no session");
            assertFalse(opensTheForm(client), method + " opened the form");
            assertEquals(MENU, path(signOn(client, "ADMIN001").location()), "the administrator arrives on the menu");
        }
    }

    /**
     * Asked for with no session, the form hands its start to the sign-on program, which answers
     * the key of the request: a page opened by its address and Enter end on 'Please enter User
     * ID ...'; F4, F12, F5, Clear, PA1 and PA2 on the sign-on screen's 'Invalid key pressed.
     * Please see below...'. The form is never shown, F4 blanks nothing, and nobody is added.
     */
    @Test
    void aKeySentWithoutASessionIsAnsweredBySignOn() {
        WebClient opened = browser();
        assertSignOnScreen(opened, opened.get(FORM), ENTER_USER_ID, "the address opened");

        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("ENTER", ENTER_USER_ID);
        for (String key : List.of("F4", "F12", "F5", "CLEAR", "PA1", "PA2")) {
            answers.put(key, INVALID_KEY);
        }
        for (Map.Entry<String, String> expected : answers.entrySet()) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", FORM, "key=" + expected.getKey());

            assertSignOnScreen(client, answer, expected.getValue(), expected.getKey() + " with no session");
            assertFalse(opensTheForm(client), expected.getKey() + " opened the form");
        }
        assertNobodyAdded("after keys sent with no session");
    }

    /**
     * F3 sent to the form with no session does not lead to the menu for administrators: the
     * sign-on program answers the key with the sign-off text on an otherwise empty page, no
     * sign-on screen and no form, and nobody is signed on afterward.
     */
    @Test
    void f3SentWithoutASessionEndsOnTheSignOffText() {
        WebClient client = browser();

        WebClient.Response answer = client.send("POST", FORM, "key=F3");

        assertTrue(sentToSignOn(answer), "F3 with no session is not handed to the sign-on program");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertTrue(page.body().contains("data-plain-text"), "the sign-off text is not shown");
        assertTrue(page.body().contains(SIGN_OFF_TEXT), "the page does not carry '" + SIGN_OFF_TEXT + "'");
        assertNull(page.program(), "a screen is shown beside the sign-off text");
        assertTrue(sentToSignOn(client.get(FORM)), "somebody is signed on after the sign-off text");
        assertTrue(sentToSignOn(client.get(MENU)), "somebody is signed on after the sign-off text");
        assertNobodyAdded("after F3 with no session");
    }

    /**
     * A session nobody signed on in is no signed-on session: having opened the sign-on screen
     * does not open the form, and the complete form posted from it adds nobody. Once an
     * administrator has signed on in it, the form opens.
     */
    @Test
    void aSessionNobodySignedOnInDoesNotOpenTheForm() {
        WebClient client = browser();
        client.get(SIGN_ON);

        assertSignOnScreen(client, client.get(FORM), ENTER_USER_ID, "GET in a session nobody signed on in");
        assertSignOnScreen(client, client.send("POST", FORM, WebClient.encode(with(completeForm(), "key", "ENTER"))),
                ENTER_USER_ID, "POST in a session nobody signed on in");
        assertNobodyAdded("from a session nobody signed on in");

        arriveOnTheForm(client, "ADMIN001");
        assertTrue(opensTheForm(client), "a signed-on administrator does not open the form");
    }

    /**
     * A session that was ended no longer reaches the form: after F3 on the menu for
     * administrators the old cookie is sent to the sign-on screen, and a page of the form kept
     * from that session and sent back complete with Enter adds nobody.
     */
    @Test
    void anEndedSessionDoesNotReachTheForm() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheForm(client, "ADMIN001");
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on administrator has a session");
        WebClient.Response menu = followed(client, answer(client, kept, "F3", Map.of()));
        assertEquals("COADM01C", menu.program(), "F3 leads to the menu for administrators");
        Map<String, String> leave = inputs(menu);
        leave.put("key", "F3");
        assertTrue(sentToSignOn(client.send("POST", MENU, WebClient.encode(leave))), "F3 on the menu leaves for sign-on");

        WebClient old = browserWith(cookie);
        assertTrue(sentToSignOn(old.get(FORM)), "the ended session still opens the form");
        assertTrue(sentToSignOn(answer(old, kept, "ENTER", completeForm())), "a page of the ended session is still received");
        assertNobodyAdded("from an ended session");
    }

    /**
     * The form is for administrators only, whatever the method: a regular user's session that
     * asks for it by GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the main menu,
     * where the sign-on program puts such a user, and sees it as an arrival with no message.
     * Nothing of the form runs: the complete form posted with type A adds nobody, so a regular
     * user cannot make an administrator.
     */
    @Test
    void aRegularUsersSessionIsSentToTheMainMenuByEveryMethod() {
        String sent = WebClient.encode(with(typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", "A"), "key", "ENTER"));
        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");
            boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body ? client.send(method, FORM, sent) : client.send(method, FORM + "?" + sent, null);

            assertSentToTheMainMenu(client, answer, method + " by a regular user");
            assertFalse(opensTheForm(client), method + ": a regular user opened the form");
            assertNobodyAdded("after " + method + " by a regular user");
        }
    }

    /**
     * A user whose stored type is neither A nor U, one this form can create, is refused like a
     * regular user: sent to the main menu, no form, nobody added.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedLikeARegularUser() {
        WebClient client = browser();
        assertEquals(MAIN_MENU, path(signOn(client, "TYPEX001").location()), "a user of type X is sent to the main menu");

        assertSentToTheMainMenu(client, client.get(FORM), "GET by a user of type X");
        assertSentToTheMainMenu(client, client.send("POST", FORM, WebClient.encode(with(completeForm(), "key", "ENTER"))),
                "POST by a user of type X");
        assertNobodyAdded("by a user of type X");
    }

    /**
     * The session without a user id that Account View starts when it is used with nobody signed
     * on belongs to a regular user: the form asked for from it leads to the main menu and adds
     * nobody.
     */
    @Test
    void theSessionWithoutAUserIdIsRefusedLikeARegularUser() {
        WebClient client = browser();
        WebClient.Response handed = client.send("POST", ScreenCatalog.get().url("COACTVWC"), "key=F3");
        assertTrue(handed.isRedirect() && MAIN_MENU.equals(path(handed.location())),
                "Account View started with F3 does not hand over to the main menu (status " + handed.status() + ")");
        followed(client, handed);

        assertSentToTheMainMenu(client, client.get(FORM), "GET with no user id");
        assertSentToTheMainMenu(client, client.send("POST", FORM, WebClient.encode(with(completeForm(), "key", "ENTER"))),
                "POST with no user id");
        assertNobodyAdded("by the session without a user id");
    }

    /**
     * A page of the form kept from an administrator's session adds nobody once a regular user
     * has signed on in the same browser: sent back complete with Enter, or with F3, it leads to
     * the main menu, and the regular user stays signed on.
     */
    @Test
    void aPageKeptFromAnAdministratorIsRefusedOnceARegularUserHasSignedOn() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheForm(client, "ADMIN001");
        assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

        assertSentToTheMainMenu(client, answer(client, kept, "ENTER", completeForm()), "the kept page with Enter");
        assertSentToTheMainMenu(client, answer(client, kept, "F3", Map.of()), "the kept page with F3");
        assertFalse(opensTheForm(client), "the regular user opened the form");
        assertNobodyAdded("by a page kept from an administrator");
    }

    // ------------------------------------------------------------------ arriving and coming back

    /**
     * An administrator's session that opens the form by its address arrives anew: the empty
     * form with no message, nothing checked, nothing written. A reload after 'User ID already
     * exist...' shows neither the message nor the values; a reload after an add shows the empty
     * form and does not repeat the add; and the complete form given as parameters of the
     * address adds nobody.
     */
    @Test
    void openingTheFormByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        freshForm(client, client.get(FORM));
        assertNobodyAdded("when the form was opened by its address");

        formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "USER0001", "SECRET01", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
        freshForm(client, client.get(FORM));

        WebClient.Response withParameters =
                client.get(FORM + "?" + WebClient.encode(with(completeForm(), "key", "ENTER")));
        assertEquals(200, withParameters.status(), "parameters in the address must add nobody");
        freshForm(client, withParameters);
        assertNobodyAdded("when the form was opened with parameters in its address");

        formPage(client, answer(client, page, "ENTER", completeForm()), BLANK, NEWUSR01_ADDED);
        freshForm(client, client.get(FORM));
        assertAdded("NEWUSR01");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A request that brings back no page of the form is an arrival, whatever it carries: with
     * no page state, with an empty or altered state, with the state of another administrator's
     * form or of another screen's page. The complete form with Enter adds nobody, F3 does not
     * leave, F5 gets no invalid-key message; each time the empty form is shown.
     */
    @Test
    void aRequestThatBringsBackNoPageOfTheFormIsAnArrival() {
        WebClient other = browser();
        String ofAnotherUser = inputs(arriveOnTheForm(other, "ADMIN002")).get("state");

        for (String key : List.of("ENTER", "F3", "F5")) {
            WebClient client = browser();
            String own = inputs(arriveOnTheForm(client, "ADMIN001")).get("state");
            String altered = own.substring(0, own.length() - 1) + (own.endsWith("A") ? "B" : "A");
            String ofAnotherScreen = inputs(client.get(MENU)).get("state");
            Map<String, String> states = new LinkedHashMap<>();
            states.put("no state", null);
            states.put("an empty state", "");
            states.put("an altered state", altered);
            states.put("the state of another administrator's page", ofAnotherUser);
            states.put("the state of another screen", ofAnotherScreen);

            for (Map.Entry<String, String> state : states.entrySet()) {
                Map<String, String> form = with(completeForm(), "key", key);
                if (state.getValue() != null) {
                    form.put("state", state.getValue());
                }

                WebClient.Response answer = client.send("POST", FORM, WebClient.encode(form));

                freshForm(client, answer);
                assertNobodyAdded("by " + key + " with " + state.getKey());
                assertTrue(opensTheForm(client), key + " with " + state.getKey() + " ended the session");
            }
        }
    }

    /**
     * Two pages of the form in one session are independent: a refusal in the first, with its
     * values and its kept password, leaves the second as it was; an add from the second neither
     * blanks nor fills the first; F4 in the second does not drop the password the first page
     * keeps; and the first page, sent with the missing type, adds its own user with the
     * password typed into it, not the one typed into the second.
     */
    @Test
    void twoPagesOfTheFormInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response second = freshForm(client, client.get(FORM));

        first = formPage(client, answer(client, first, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", null)),
                kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        second = formPage(client, answer(client, second, "ENTER", typed("JANE", "DOE", "NEWUSR02", "OTHERPW1", "A")),
                BLANK, "User NEWUSR02 has been added ...");
        assertAdded("NEWUSR02");
        second = formPage(client, answer(client, second, "ENTER", typed("JANE", "DOE", "NEWUSR03", "THIRDPW1", null)),
                kept("JANE", "DOE", "NEWUSR03", ""), USER_TYPE_EMPTY);
        formPage(client, answer(client, second, "F4", Map.of()), BLANK, "");

        formPage(client, answer(client, first, "ENTER", Map.of("USRTYPE", "U")), BLANK, NEWUSR01_ADDED);
        assertAdded("NEWUSR01", "NEWUSR02");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertRecord("NEWUSR02", "JANE", "DOE", "OTHERPW1", "A");
    }

    /**
     * An add can never overwrite a record: the page of a successful add sent a second time, as
     * a double click or the browser's resend does, is answered with 'User ID already exist...'
     * and the values it carries, and there is one record, as the first request wrote it. The
     * same complete form sent from a second page of the session is a duplicate too.
     */
    @Test
    void aRepeatedSubmitOfAnAddIsADuplicateAndTheFirstRecordStays() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response secondPage = freshForm(client, client.get(FORM));

        formPage(client, answer(client, page, "ENTER", completeForm()), BLANK, NEWUSR01_ADDED);
        formPage(client, answer(client, page, "ENTER", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                ALREADY_EXISTS);
        formPage(client, answer(client, page, "ENTER", typed("JANE", "DOE", "NEWUSR01", "OTHERPW1", "A")),
                kept("JANE", "DOE", "NEWUSR01", "A"), ALREADY_EXISTS);
        formPage(client, answer(client, secondPage, "ENTER", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                ALREADY_EXISTS);

        assertAdded("NEWUSR01");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * What identifies the record written is the user id of the request and nothing a page
     * showed before: the page of a duplicate for USER0001, sent back with the id changed, adds
     * the user of the id sent, and USER0001 is unchanged. A user added from outside between the
     * page and its answer is not overwritten.
     */
    @Test
    void theUserOfTheIdSentIsAddedAndAnExistingRecordIsNeverOverwritten() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "USER0001", "SECRET01", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);

        page = formPage(client, answer(client, page, "ENTER", Map.of("USERID", "NEWUSR01")), BLANK, NEWUSR01_ADDED);
        assertAdded("NEWUSR01");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        assertRecord("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U");

        Cousr01cConversation.addUser(dir, new Person("NEWUSR02", "PETER", "PAN", "PASSWORD", "U"));
        formPage(client, answer(client, page, "ENTER", typed("JANE", "DOE", "NEWUSR02", "OTHERPW1", "A")),
                kept("JANE", "DOE", "NEWUSR02", "A"), ALREADY_EXISTS);
        assertRecord("NEWUSR02", "PETER", "PAN", "PASSWORD", "U");
    }

    // ------------------------------------------------------------------ the session and the hand-over

    /**
     * No answer of the form starts, ends or changes the session: after the arrival, a refusal,
     * an add, a duplicate, F4, an invalid key, F12 and Clear the session id is the one the
     * sign-on gave; F3 keeps it too, and the menu for administrators it leads to opens. The
     * user added has no session of their own.
     */
    @Test
    void noAnswerOfTheFormChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String id = session(client).getValue();

        page = formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, FIRST_NAME_EMPTY);
        assertEquals(id, session(client).getValue(), "session id after a refusal");
        page = formPage(client, answer(client, page, "ENTER", completeForm()), BLANK, NEWUSR01_ADDED);
        assertEquals(id, session(client).getValue(), "session id after an add");
        page = formPage(client, answer(client, page, "ENTER", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                ALREADY_EXISTS);
        assertEquals(id, session(client).getValue(), "session id after a duplicate");
        page = formPage(client, answer(client, page, "F4", Map.of()), BLANK, "");
        assertEquals(id, session(client).getValue(), "session id after F4");
        page = formPage(client, answer(client, page, "F5", Map.of()), BLANK, INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after an invalid key");
        page = formPage(client, answer(client, page, "F12", Map.of()), BLANK, INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after F12");
        page = formPage(client, keyAlone(client, page, "CLEAR"), BLANK, INVALID_KEY);
        assertEquals(id, session(client).getValue(), "session id after Clear");

        WebClient.Response left = answer(client, page, "F3", Map.of());
        assertEquals(MENU, path(left.location()), "F3 leads to the menu for administrators");
        assertEquals(id, session(client).getValue(), "session id after F3");
        assertEquals("COADM01C", followed(client, left).program(), "the administrator is still signed on");
        assertTrue(opensTheForm(client), "the administrator no longer opens the form");
    }

    /**
     * F3 answers with a transfer to the menu for administrators that names COUSR01C as the
     * program handing over, with F3 as the key of the task, and carries nothing of the form:
     * no name, no user id and no password, in the address or in what it seals. The menu arrives
     * afresh, with nothing in OPTION and no message. Nothing is added.
     */
    @Test
    @SuppressWarnings("unchecked")
    void f3TransfersToTheAdminMenuAndCarriesNothingOfTheForm() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "ENTER", typed("Zebedee", "Quillfeather", "NEWUSR01", "S3CR3T!!", null)),
                kept("Zebedee", "Quillfeather", "NEWUSR01", ""), USER_TYPE_EMPTY);

        WebClient.Response left = answer(client, page, "F3", with(Map.of("USRTYPE", "U"), "FNAME", "Zebedee"));

        assertTrue(left.isRedirect(), "F3 does not transfer (status " + left.status() + ")");
        assertEquals(MENU, path(left.location()), "F3 leads to the menu for administrators");
        Map<String, Object> sent = handedOver(left);
        assertNotNull(sent, "the transfer carries no hand-over: " + left.location());
        assertEquals("COADM01C", sent.get("to"), "target program");
        assertEquals("ADMIN001", sent.get("user"), "the signed-on user");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COUSR01C", handover.get("fromProgram"), "program handing over");
        assertEquals("F3", handover.get("key"), "key of the task");
        assertEquals("", handover.get("accountId"), "no account is handed over");
        assertEquals("", handover.get("cardNumber"), "no card is handed over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
        for (String typed : List.of("Zebedee", "Quillfeather", "NEWUSR01", "S3CR3T!!")) {
            assertFalse(left.location().contains(typed) || sent.toString().contains(typed),
                    "the transfer carries '" + typed + "' of the form");
        }

        WebClient.Response menu = followed(client, left);
        assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
        assertEquals("", shown(menu, "OPTION"), "the menu has nothing in OPTION");
        assertEquals("", shown(menu, "ERRMSG"), "the menu has no message");
        assertNobodyAdded("by F3");
    }

    /**
     * Option 2 of the menu hands the form the menu as the program handing over and nothing
     * else, and the form uses none of it: it arrives empty with no message.
     */
    @Test
    @SuppressWarnings("unchecked")
    void theMenuHandsTheFormNothingButItself() {
        WebClient client = browser();

        WebClient.Response handed = takeOptionTwo(client, "ADMIN001");

        Map<String, Object> sent = handedOver(handed);
        assertNotNull(sent, "the transfer carries no hand-over: " + handed.location());
        assertEquals("COUSR01C", sent.get("to"), "target program");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COADM01C", handover.get("fromProgram"), "program handing over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
        freshForm(client, handed);
        assertNobodyAdded("on arrival");
    }

    // ------------------------------------------------------------------ the password nobody sees

    /**
     * No password typed is ever written into a page: under a refusal that keeps it, under 'User
     * ID already exist...', under 'Unable to Add User...', after an invalid key, after the add
     * and after F4 the text typed is nowhere in the page, the field is a password input, and
     * what it holds is the same mark whatever was typed. Yet the password is kept: the user is
     * added with it in the end.
     */
    @Test
    void noPasswordTypedAppearsInAnyPage() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        List<WebClient.Response> pages = new ArrayList<>();

        page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "USER0001", "S3CR3T!!", null)),
                kept("JOHN", "SMITH", "USER0001", ""), USER_TYPE_EMPTY);
        pages.add(page);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USRTYPE", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
        pages.add(page);
        page = formPage(client, answer(client, page, "F5", Map.of()), kept("JOHN", "SMITH", "USER0001", "U"), INVALID_KEY);
        pages.add(page);
        Cousr01cConversation.removeUserFile(dir);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USERID", "NEWUSR01")),
                kept("JOHN", "SMITH", "NEWUSR01", "U"), UNABLE_TO_ADD);
        pages.add(page);
        writeRecords();
        WebClient.Response added = formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, NEWUSR01_ADDED);
        pages.add(added);
        pages.add(formPage(client, answer(client, page, "F4", Map.of()), BLANK, ""));

        for (WebClient.Response shownPage : pages) {
            assertFalse(shownPage.body().contains("S3CR3T!!"), "a page carries the password typed: " + shown(shownPage, "ERRMSG"));
            assertFalse(shownPage.body().contains("S3CR3T"), "a page carries part of the password typed");
        }
        assertRecord("NEWUSR01", "JOHN", "SMITH", "S3CR3T!!", "U");
    }

    /**
     * What the page holds in the password field is the same whatever was typed: eight
     * characters, one character, and eight underscores each leave the nine-underscore mark
     * under a refusal; and the field is empty, with no mark, when it holds nothing: on arrival,
     * after 'Password can NOT be empty...', after the add, after F4 and after Clear.
     */
    @Test
    void thePasswordFieldHoldsTheSameMarkWhateverWasTypedAndNothingWhenEmpty() {
        for (String password : List.of("SECRET01", "x", "________", "Pa$$w0rd")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
            assertEquals("", inputs(page).get("PASSWD"), "the password field of the form as it arrives");

            page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", password, null)),
                    kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

            assertEquals(UNTOUCHED, inputs(page).get("PASSWD"), "the password field after '" + password + "' was typed");
        }

        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", null, "U")),
                noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("PASSWD", "   ")),
                noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
        page = formPage(client, answer(client, page, "F5", Map.of("PASSWD", "SECRET01")),
                kept("JOHN", "SMITH", "NEWUSR01", "U"), INVALID_KEY);
        formPage(client, answer(client, page, "F4", Map.of()), BLANK, "");
        formPage(client, keyAlone(client, page, "CLEAR"), BLANK, INVALID_KEY);
        formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, NEWUSR01_ADDED);
    }

    /**
     * A kept password is sent again as long as the field is not touched: the page sent back
     * with the mark in the field, and the page sent back without the field at all, each add the
     * user with the password typed two requests earlier. A password typed over the mark
     * replaces it.
     */
    @Test
    void aKeptPasswordIsSentAgainUntouchedOrMissingAndReplacedWhenTyped() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response kept = formPage(client,
                answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", null)),
                kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        formPage(client, answer(client, kept, "ENTER", Map.of("USRTYPE", "U", "PASSWD", UNTOUCHED)), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");

        Map<String, String> withoutTheField = inputs(kept);
        withoutTheField.remove("PASSWD");
        withoutTheField.putAll(Map.of("USERID", "NEWUSR02", "USRTYPE", "U", "key", "ENTER"));
        formPage(client, client.send("POST", FORM, WebClient.encode(withoutTheField)), BLANK,
                "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR02", "JOHN", "SMITH", "SECRET01", "U");

        formPage(client, answer(client, kept, "ENTER", Map.of("USERID", "NEWUSR03", "USRTYPE", "U", "PASSWD", "OTHERPW1")),
                BLANK, "User NEWUSR03 has been added ...");
        assertRecord("NEWUSR03", "JOHN", "SMITH", "OTHERPW1", "U");
        assertAdded("NEWUSR01", "NEWUSR02", "NEWUSR03");
    }

    /**
     * Eight underscores typed are a password like any other, and the nine of the page are an
     * untouched field: on a page whose password field holds nothing, the mark sent back is a
     * field with nothing in it, 'Password can NOT be empty...', and eight underscores are
     * stored as the password.
     */
    @Test
    void eightUnderscoresAreAPasswordAndTheNineOfThePageAreAnUntouchedField() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", UNTOUCHED, "U")),
                noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
        assertNobodyAdded("by the mark of an untouched field");

        formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", "________", "U")), BLANK,
                NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "________", "U");
    }

    // ------------------------------------------------------------------ fields emptied after the page showed content

    /**
     * A first name emptied after the page showed it is no first name: the complete form comes
     * back under the invalid-key message with JOHN in the field; sent again with the field
     * empty it is refused with 'First Name can NOT be empty...', the other three values and the
     * password kept, and no user is added with the JOHN the page showed.
     */
    @Test
    void aFirstNameEmptiedAfterThePageShowedItIsNoFirstName() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "F5", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                INVALID_KEY);

        page = formPage(client, answer(client, page, "ENTER", Map.of("FNAME", "")),
                kept("", "SMITH", "NEWUSR01", "U"), FIRST_NAME_EMPTY);
        assertNobodyAdded("with the first name emptied");

        formPage(client, answer(client, page, "ENTER", Map.of("FNAME", "JANE")), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JANE", "SMITH", "SECRET01", "U");
    }

    /**
     * A last name emptied after the page showed it is no last name: 'Last Name can NOT be
     * empty...', the other values and the password kept, nobody added with the SMITH the page
     * showed.
     */
    @Test
    void aLastNameEmptiedAfterThePageShowedItIsNoLastName() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "F5", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                INVALID_KEY);

        page = formPage(client, answer(client, page, "ENTER", Map.of("LNAME", "")),
                kept("JOHN", "", "NEWUSR01", "U"), LAST_NAME_EMPTY);
        assertNobodyAdded("with the last name emptied");

        formPage(client, answer(client, page, "ENTER", Map.of("LNAME", "DOE")), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "DOE", "SECRET01", "U");
    }

    /**
     * A user id emptied after the page showed it is no user id: after 'User ID already
     * exist...' for USER0001, the page sent again with the field empty is refused with 'User ID
     * can NOT be empty...', not as a duplicate again; the other values and the password are
     * kept and the file is unchanged.
     */
    @Test
    void aUserIdEmptiedAfterThePageShowedItIsNoUserId() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "USER0001", "SECRET01", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);

        page = formPage(client, answer(client, page, "ENTER", Map.of("USERID", "")),
                kept("JOHN", "SMITH", "", "U"), USER_ID_EMPTY);
        assertNobodyAdded("with the user id emptied");

        formPage(client, answer(client, page, "ENTER", Map.of("USERID", "NEWUSR01")), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A password emptied after the page kept one is no password: after 'User Type can NOT be
     * empty...' with SECRET01 kept in the dark field, the page sent again with the type and an
     * empty password field is refused with 'Password can NOT be empty...'; nobody is added with
     * the password the page held, and the field holds nothing afterward: sent untouched once
     * more it is refused again.
     */
    @Test
    void aPasswordEmptiedAfterThePageKeptOneIsNoPassword() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", null)),
                kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);

        page = formPage(client, answer(client, page, "ENTER", Map.of("PASSWD", "", "USRTYPE", "U")),
                noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
        assertNobodyAdded("with the password emptied");

        page = formPage(client, answer(client, page, "ENTER", Map.of()), noPassword("JOHN", "SMITH", "NEWUSR01", "U"),
                PASSWORD_EMPTY);
        assertNobodyAdded("with the emptied password sent again");

        formPage(client, answer(client, page, "ENTER", Map.of("PASSWD", "OTHERPW1")), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "OTHERPW1", "U");
    }

    /**
     * A user type emptied after the page showed it is no user type: 'User Type can NOT be
     * empty...', the other values and the password kept, nobody added with the U the page
     * showed.
     */
    @Test
    void aUserTypeEmptiedAfterThePageShowedItIsNoUserType() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        page = formPage(client, answer(client, page, "F5", completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                INVALID_KEY);

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRTYPE", "")),
                kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
        assertNobodyAdded("with the user type emptied");

        formPage(client, answer(client, page, "ENTER", Map.of("USRTYPE", "A")), BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "A");
    }

    // ------------------------------------------------------------------ what the fields may hold

    /**
     * Only the five fields that can be typed into are taken from a page: values sent for the
     * program name, the transaction name, the titles, date, time and the message line are
     * ignored, and the answer is the ordinary one with the true header. A message sent with
     * the page is not shown and adds nobody.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        Map<String, String> tampered = new LinkedHashMap<>();
        tampered.put("PGMNAME", "COADM01C");
        tampered.put("TRNNAME", "XXXX");
        tampered.put("TITLE01", "anything");
        tampered.put("TITLE02", "anything else");
        tampered.put("CURDATE", "99/99/99");
        tampered.put("CURTIME", "99:99:99");
        tampered.put("ERRMSG", "User HACKER has been added ...");
        tampered.put("FNAME", "JOHN");

        page = formPage(client, answer(client, page, "ENTER", tampered), noPassword("JOHN", "", "", ""), LAST_NAME_EMPTY);
        assertNobodyAdded("by values sent for protected fields");

        formPage(client, answer(client, page, "ENTER", with(tampered, "LNAME", "SMITH", "USERID", "NEWUSR01",
                "PASSWD", "SECRET01", "USRTYPE", "U")), BLANK, NEWUSR01_ADDED);
        assertAdded("NEWUSR01");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A value longer than its field is cut to the field before anything else: twenty-five
     * characters of first name, ten of user id and of password and two of type add NEWUSR01
     * with the first twenty, eight, eight and one; and USER0001XX is the duplicate of USER0001.
     */
    @Test
    void valuesLongerThanTheirFieldAreCutToTheField() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER",
                        typed("ABCDEFGHIJKLMNOPQRSTUVWXY", "Zyxwvutsrqponmlkjihgfedcb", "NEWUSR0123", "SECRET0123", "UA")),
                BLANK, NEWUSR01_ADDED);
        assertRecord("NEWUSR01", "ABCDEFGHIJKLMNOPQRST", "Zyxwvutsrqponmlkjihg", "SECRET01", "U");
        assertAdded("NEWUSR01");

        formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "USER0001XX", "SECRET01", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
        assertRecord("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U");
    }

    /**
     * A redisplay shows each visible field as it was received: lower case stays lower case, a
     * leading space stays, blanks behind the text are not shown, and nothing is put in upper
     * case on the way to the file.
     */
    @Test
    void aRedisplayShowsTheCharactersReceived() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", typed(" john  ", "O'Neil", "user0001", "secret", null)),
                kept(" john", "O'Neil", "user0001", ""), USER_TYPE_EMPTY);
        assertEquals(" john", attribute(tag(page, "FNAME"), "value"), "the value of the first name input");

        formPage(client, answer(client, page, "ENTER", Map.of("USRTYPE", "u")), BLANK, "User user0001 has been added ...");
        assertRecord("user0001", " john", "O'Neil", "secret", "u");
        assertRecord("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U");
    }

    /**
     * Characters that mean something in HTML are text, in the page and in the record: a first
     * name of tags, quotation marks and an ampersand comes back as exactly those characters,
     * escaped in the markup and interpreted nowhere, and is stored as typed.
     */
    @Test
    void charactersThatMeanSomethingInHtmlAreText() {
        String name = "<b>\"A\"&B</b>";
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of("FNAME", name)), noPassword(name, "", "", ""),
                LAST_NAME_EMPTY);
        assertFalse(page.body().contains(name), "the first name is in the markup unescaped");
        assertFalse(page.body().contains("<b>"), "a tag typed into the first name is markup of the page");

        formPage(client, answer(client, page, "ENTER", typed(null, "SMITH", "NEWUSR01", "<i>&\"'/>", "U")), BLANK,
                NEWUSR01_ADDED);
        assertRecord("NEWUSR01", name, "SMITH", "<i>&\"'/>", "U");
    }

    /**
     * Characters a terminal cannot send are data: accented letters, a control character and
     * characters outside Latin-1 make a field that is not empty, the form is accepted, and the
     * record holds one byte per character, a character with no Latin-1 code as a question mark.
     * A redisplay shows a control character as a blank.
     */
    @Test
    void charactersATerminalCannotSendAreStoredAsData() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER", typed("Ren\u00e9e", "M\u00fc\u00f1oz", "\u00e9\u00fc\u00f1", "p\u00e4ss", "U")),
                BLANK, "User \u00e9\u00fc\u00f1 has been added ...");
        assertRecord("\u00e9\u00fc\u00f1", "Ren\u00e9e", "M\u00fc\u00f1oz", "p\u00e4ss", "U");

        formPage(client, answer(client, page, "ENTER", typed("\u65e5\u672c\u8a9e", "\u03a9 \u20ac", "NEWUSR02", "SECRET01", "U")),
                BLANK, "User NEWUSR02 has been added ...");
        assertRecord("NEWUSR02", "???", "? ?", "SECRET01", "U");

        page = formPage(client, answer(client, page, "F5", typed("A\u0007B", "SMITH", "NEWUSR03", "SECRET01", "U")),
                kept("A B", "SMITH", "NEWUSR03", "U"), INVALID_KEY);
        formPage(client, answer(client, page, "ENTER", Map.of("FNAME", "A\u0007B")), BLANK, "User NEWUSR03 has been added ...");
        assertRecord("NEWUSR03", "A\u0007B", "SMITH", "SECRET01", "U");
        assertAdded("\u00e9\u00fc\u00f1", "NEWUSR02", "NEWUSR03");
    }

    /**
     * A field missing from a page that comes back is a field with nothing in it, refused in
     * the order of the checks: the page's state and Enter alone ask for the first name; with
     * the first name, the last name is asked for; then the user id; then the password; then
     * the type. Unknown parameters are ignored.
     */
    @Test
    void aFieldMissingFromTheRequestIsAFieldWithNothingInIt() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String state = inputs(page).get("state");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("state", state);
        form.put("key", "ENTER");
        form.put("NOSUCHFIELD", "x");
        form.put("id", "1");

        formPage(client, client.send("POST", FORM, WebClient.encode(form)), BLANK, FIRST_NAME_EMPTY);
        form.put("FNAME", "JOHN");
        formPage(client, client.send("POST", FORM, WebClient.encode(form)), noPassword("JOHN", "", "", ""), LAST_NAME_EMPTY);
        form.put("LNAME", "SMITH");
        formPage(client, client.send("POST", FORM, WebClient.encode(form)), noPassword("JOHN", "SMITH", "", ""),
                USER_ID_EMPTY);
        form.put("USERID", "NEWUSR01");
        formPage(client, client.send("POST", FORM, WebClient.encode(form)), noPassword("JOHN", "SMITH", "NEWUSR01", ""),
                PASSWORD_EMPTY);
        form.put("PASSWD", "SECRET01");
        formPage(client, client.send("POST", FORM, WebClient.encode(form)), kept("JOHN", "SMITH", "NEWUSR01", ""),
                USER_TYPE_EMPTY);
        assertNobodyAdded("by pages that came back with fields missing");

        form.put("USRTYPE", "U");
        formPage(client, client.send("POST", FORM, WebClient.encode(form)), BLANK, NEWUSR01_ADDED);
        assertAdded("NEWUSR01");
    }

    // ------------------------------------------------------------------ keys

    /**
     * Every function key that is neither Enter, F3 nor F4 is answered on the form with 'Invalid
     * key pressed. Please see below...' as an error, F12 among them although the legend names
     * it; the complete form sent with it is shown again, the password kept, and nobody is
     * added.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        for (int n = 1; n <= 24; n++) {
            if (n == 3 || n == 4) {
                continue;
            }
            formPage(client, answer(client, page, "F" + n, completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"),
                    INVALID_KEY);
        }
        assertNobodyAdded("by invalid keys");
    }

    /**
     * A page sent back with no key, with a blank key or with a key that is no key is answered
     * as any other key: the invalid-key message, the values kept, nobody added although the
     * form is complete.
     */
    @Test
    void aMissingBlankOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        for (String key : Arrays.asList(null, "", " ", "F25", "F0", "ENTER ", "enter", "PF3", "<script>")) {
            formPage(client, answer(client, page, key, completeForm()), kept("JOHN", "SMITH", "NEWUSR01", "U"), INVALID_KEY);
        }
        assertNobodyAdded("by keys that are no keys");
    }

    /**
     * Clear, PA1 and PA2 have no button; sent alone with the page's state, as a terminal sends
     * them with no field, each is answered with the invalid-key message and the five fields
     * empty: nothing of what the page held, the kept password included, comes back, and nobody
     * is added.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneEmptyTheForm() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
            page = formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", "SECRET01", null)),
                    kept("JOHN", "SMITH", "NEWUSR01", ""), USER_TYPE_EMPTY);
            assertFalse(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);

            page = formPage(client, keyAlone(client, page, key), BLANK, INVALID_KEY);

            formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", null, "U")),
                    noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
            assertNobodyAdded("by " + key);
        }
    }

    /**
     * F4 blanks the form whatever comes with it: the complete form sent with F4 is neither
     * checked nor written, the page has no message and nothing in its fields, and the password
     * sent with it is not kept.
     */
    @Test
    void f4BlanksTheFormAndKeepsNoPassword() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "F4", completeForm()), BLANK, "");
        assertNobodyAdded("by F4");

        formPage(client, answer(client, page, "ENTER", typed("JOHN", "SMITH", "NEWUSR01", null, "U")),
                noPassword("JOHN", "SMITH", "NEWUSR01", "U"), PASSWORD_EMPTY);
        assertNobodyAdded("after F4");
    }

    // ------------------------------------------------------------------ messages, cursor, structure

    /**
     * The kind of each message and the field with the cursor: the five refusals are errors with
     * the cursor in the field each names; 'User ID already exist...', 'Unable to Add User...'
     * and the invalid-key message are errors with the cursor in the first name; 'User NEWUSR01
     * has been added ...' is the one success, cursor in the first name; the form as it arrives
     * and after F4 has no message and no kind. After the success the next refusal is an error
     * again. No field is marked in error in any of them.
     */
    @Test
    void theKindOfEachMessageAndTheFieldWithTheCursor() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, FIRST_NAME_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("FNAME", "JOHN")), noPassword("JOHN", "", "", ""),
                LAST_NAME_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("LNAME", "SMITH")),
                noPassword("JOHN", "SMITH", "", ""), USER_ID_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USERID", "USER0001")),
                noPassword("JOHN", "SMITH", "USER0001", ""), PASSWORD_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("PASSWD", "SECRET01")),
                kept("JOHN", "SMITH", "USER0001", ""), USER_TYPE_EMPTY);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USRTYPE", "U")),
                kept("JOHN", "SMITH", "USER0001", "U"), ALREADY_EXISTS);
        page = formPage(client, answer(client, page, "F9", Map.of()), kept("JOHN", "SMITH", "USER0001", "U"), INVALID_KEY);
        Cousr01cConversation.removeUserFile(dir);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USERID", "NEWUSR01")),
                kept("JOHN", "SMITH", "NEWUSR01", "U"), UNABLE_TO_ADD);
        writeRecords();
        page = formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, NEWUSR01_ADDED);
        assertEquals("success", attribute(tag(page, "ERRMSG"), "data-message-kind"), "kind of the success message");
        page = formPage(client, answer(client, page, "ENTER", Map.of()), BLANK, FIRST_NAME_EMPTY);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), "kind of the refusal after the success");
        page = formPage(client, answer(client, page, "F4", Map.of()), BLANK, "");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
        assertFalse(page.body().contains("data-message-kind=\"info\""), "a message of the form is marked as information");
    }

    /**
     * The page carries what the map carries: each of the twelve named fields once, inputs for
     * the five fields that can be typed into and for no other, each with a label a person can
     * read and the length of its field; the fourteen literals as text, the key legend with its
     * 'F12=Exit' included; and buttons for Enter, F3 and F4, the keys the program handles.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        MapConformance.assertPage("COUSR01C", page.body());

        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Add User", "First Name:", "Last Name:",
                "User ID:", "Password:", "User Type:", "(8 Char)", "(A=Admin, U=User)",
                "ENTER=Add User F3=Back F4=Clear F12=Exit")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        assertEquals(2, text.split("\\(8 Char\\)", -1).length - 1, "'(8 Char)' beside the user id and beside the password");
        for (String key : List.of("ENTER", "F3", "F4")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
        Map<String, String> lengths = Map.of("FNAME", "20", "LNAME", "20", "USERID", "8", "PASSWD", "8", "USRTYPE", "1");
        for (String field : TYPED_FIELDS) {
            String input = tag(page, field);
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                    .matcher(page.body());
            assertTrue(label.find(), field + " has no label");
            assertFalse(label.group(1).isBlank(), field + " has an empty label");
            assertFalse(label.group(1).contains(field), field + " is labeled with its map name");
            assertEquals(lengths.get(field), attribute(input, "maxlength"), "characters " + field + " holds");
        }
        assertEquals(1, Pattern.compile("type=\"password\"").matcher(page.body()).results().count(),
                "the password is the one field that hides what is typed");
    }

    // ------------------------------------------------------------------ the file

    /**
     * Every outcome of the write reaches the user as the program's message on the form page,
     * with status 200: with the user file not available the complete form is answered with
     * 'Unable to Add User...' and its values, never an error page, while the form itself still
     * opens, because it reads no file; once the file is back the same page adds the user.
     */
    @Test
    void aUserFileThatCannotBeWrittenIsAnsweredOnTheFormPage() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        Cousr01cConversation.removeUserFile(dir);

        WebClient.Response answer = answer(client, page, "ENTER", completeForm());
        assertEquals(200, answer.status(), "status of the answer when the file cannot be written");
        WebClient.Response refused = formPage(client, answer, kept("JOHN", "SMITH", "NEWUSR01", "U"), UNABLE_TO_ADD);
        freshForm(client, client.get(FORM));

        writeRecords();
        formPage(client, answer(client, refused, "ENTER", Map.of()), BLANK, NEWUSR01_ADDED);
        assertAdded("NEWUSR01");
        assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
    }

    /**
     * A user file that vanished between two requests gives the same answer: with the file
     * itself deleted, the complete form is answered with 'Unable to Add User...' on the form
     * page and status 200.
     */
    @Test
    void aUserFileThatVanishedIsAnsweredOnTheFormPage() throws IOException {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        Path file = ScreenData.File.USRSEC.in(dir);
        byte[] intact = Files.readAllBytes(file);
        Files.delete(file);
        try {
            WebClient.Response answer = answer(client, page, "ENTER", completeForm());

            assertEquals(200, answer.status(), "status of the answer when the file is gone");
            formPage(client, answer, kept("JOHN", "SMITH", "NEWUSR01", "U"), UNABLE_TO_ADD);
        } finally {
            Files.write(file, intact);
        }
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
     * The header shows the date and the time of each send, not those of the arrival: the
     * program takes the current date anew in POPULATE-HEADER-INFO, which every send performs,
     * and keeps none between two keys. In one conversation on the form, with the clock moved
     * between the keys: the form arrives two seconds before the end of 2024 and shows 12/31/24
     * and 23:59:58; Enter with nothing typed, five seconds later, is refused under 01/01/25 and
     * 00:00:03; F5 with the complete form typed shows 00:00:41; F4 in the afternoon shows
     * 13:05:09; the user added on 7 March is confirmed under 03/07/25 and 08:04:05; and the
     * same user sent again a second later is refused under 08:04:06. Every answer is otherwise
     * the answer of that key, and the one record is written.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = formPageAt(client, takeOptionTwo(client, "ADMIN001"), "12/31/24", "23:59:58",
                    BLANK, "");

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of()), "01/01/25", "00:00:03",
                    BLANK, FIRST_NAME_EMPTY);

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = formPageAt(client, answer(client, page, "F5", completeForm()), "01/01/25", "00:00:41",
                    kept("JOHN", "SMITH", "NEWUSR01", "U"), INVALID_KEY);

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = formPageAt(client, answer(client, page, "F4", Map.of()), "01/01/25", "13:05:09", BLANK, "");
            assertNobodyAdded("before the complete form was sent with Enter");

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = formPageAt(client, answer(client, page, "ENTER", completeForm()), "03/07/25", "08:04:05",
                    BLANK, NEWUSR01_ADDED);
            assertAdded("NEWUSR01");
            assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            formPageAt(client, answer(client, page, "ENTER", typed("JANE", "DOE", "NEWUSR01", "OTHERPW1", "A")),
                    "03/07/25", "08:04:06", kept("JANE", "DOE", "NEWUSR01", "A"), ALREADY_EXISTS);
            assertAdded("NEWUSR01");
            assertRecord("NEWUSR01", "JOHN", "SMITH", "SECRET01", "U");
        }
    }

    // ------------------------------------------------------------------ what a browser can send and a terminal cannot

    /**
     * A page of the form sent with PUT, PATCH or DELETE adds nobody, and neither does HEAD or
     * OPTIONS with the complete form in the address: the answer is no server error and the
     * administrator stays signed on.
     */
    @Test
    void aPageSentWithAnotherMethodAddsNobody() {
        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
            Map<String, String> form = inputs(page);
            form.putAll(completeForm());
            form.put("key", "ENTER");
            boolean body = List.of("PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, FORM, WebClient.encode(form))
                    : client.send(method, FORM + "?" + WebClient.encode(form), null);

            assertTrue(answer.status() < 500, method + " is answered with " + answer.status());
            assertNobodyAdded("by " + method);
            assertTrue(opensTheForm(client), method + " ended the session");
        }
    }

    /**
     * An empty request to the form is an arrival; and whatever is sent back as the answer to a
     * page of the form gets a page of the application: to the form as it arrives, to the form
     * a refusal left with a password kept, and to the form after an add.
     */
    @Test
    void hostileAnswersToAPageOfTheFormGetAPage() {
        WebClient client = browser();
        arriveOnTheForm(client, "ADMIN001");
        freshForm(client, client.send("POST", FORM, ""));
        assertNobodyAdded("by an empty request");

        HostileInput.assertEveryAnswerGetsAPage("COUSR01C", FORM,
                HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM));
        HostileInput.assertEveryAnswerGetsAPage("COUSR01C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", typed("JOHN", "SMITH", "USER0002", "SECRET01", null)));
        HostileInput.assertEveryAnswerGetsAPage("COUSR01C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", typed("JOHN", "SMITH", "USER0003", "SECRET01", "U")));
    }

    private static Map<String, String> with(Map<String, String> values, String... namesAndValues) {
        Map<String, String> all = new LinkedHashMap<>(values);
        for (int i = 0; i < namesAndValues.length; i += 2) {
            all.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return all;
    }
}
