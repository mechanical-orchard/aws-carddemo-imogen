package carddemo.screens.cousr03c;

import static carddemo.screens.cousr03c.Cousr03cConversation.ENTER_USER_ID;
import static carddemo.screens.cousr03c.Cousr03cConversation.INVALID_KEY;
import static carddemo.screens.cousr03c.Cousr03cConversation.NOT_FOUND;
import static carddemo.screens.cousr03c.Cousr03cConversation.PRESS_F5;
import static carddemo.screens.cousr03c.Cousr03cConversation.PROTECTED_FIELDS;
import static carddemo.screens.cousr03c.Cousr03cConversation.SAMPLE_USERS;
import static carddemo.screens.cousr03c.Cousr03cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.cousr03c.Cousr03cConversation.UNABLE_TO_LOOKUP;
import static carddemo.screens.cousr03c.Cousr03cConversation.UNABLE_TO_UPDATE;
import static carddemo.screens.cousr03c.Cousr03cConversation.USER0002_DELETED;
import static carddemo.screens.cousr03c.Cousr03cConversation.USER0003_DELETED;
import static carddemo.screens.cousr03c.Cousr03cConversation.USER_ID_EMPTY;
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
import carddemo.screens.cousr03c.Cousr03cConversation.Person;
import carddemo.web.HostileInput;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.yaml.snakeyaml.Yaml;

/**
 * What the form that deletes a user (COUSR03C) must do as a web page and a terminal never
 * shows: which requests reach it at all, what a page must bring back to be received, which
 * request deletes and which never does, two pages of the form in one session, the user id
 * emptied after the page showed one, values sent for the fields that only show a user, the
 * password that is read with the record and written into no page, the session no answer
 * changes, the cursor and the kind of each message, and what is made of input a browser can
 * send and a terminal cannot. Expected texts and states are those of the COBOL program, of map
 * COUSR3A and of the record layout CSUSR01Y.
 */
class Cousr03cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String MENU = ScreenCatalog.get().url("COADM01C");
    private static final String LIST = ScreenCatalog.get().url("COUSR00C");
    private static final String FORM = ScreenCatalog.get().url("COUSR03C");

    /** A user whose stored type is neither that of an administrator nor that of a regular user. */
    private static final Person OTHER_TYPE = new Person("TYPEX001", "Xavier", "Other", "PASSWORD", "X");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cousr03c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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
     * form starts with, one user of another type, and these users besides them.
     */
    private static void writeRecords(Person... others) {
        ScreenData data = new ScreenData(dir);
        List<Person> users = new ArrayList<>(SAMPLE_USERS);
        users.add(OTHER_TYPE);
        users.addAll(List.of(others));
        Cousr03cConversation.records(data, users);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Asserts that no record of any data file has changed since the fixture wrote them. */
    private static void assertNobodyDeleted(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
    }

    private static String keyOf(String userId) {
        return HexFormat.of().formatHex(Cousr03cConversation.padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1));
    }

    /**
     * Asserts that the user file holds the users of the fixture except those named, each of the
     * others unchanged byte for byte, and that the other files are unchanged.
     */
    private static void assertDeleted(String... userIds) {
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        recordsOnFile.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        for (String userId : userIds) {
            assertNotNull(expected.get("USRSEC").remove(keyOf(userId)), userId + " was not in the fixture");
        }
        assertEquals(expected, DataDump.of(dir), "the data files after the delete of " + List.of(userIds));
    }

    /**
     * Asserts that the data files are those of the fixture but for the record of one user, which
     * is this one byte for byte.
     */
    private static void assertOnlyRewritten(Person person) {
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        recordsOnFile.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        assertNotNull(
                expected.get("USRSEC").put(keyOf(person.id()), HexFormat.of().formatHex(Cousr03cConversation.user(person))),
                person.id() + " was not in the fixture");
        assertEquals(expected, DataDump.of(dir), "the data files with the record of " + person.id() + " rewritten");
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

    /**
     * What the element of a field holds, character for character from its first position: a blank
     * in front of the text is part of it, the blanks behind it are not.
     */
    private static String exactly(WebClient.Response page, String field) {
        String element = tag(page, field);
        if (element.toLowerCase().startsWith("<input")) {
            String value = attribute(element, "value");
            return value == null ? "" : value.stripTrailing();
        }
        Matcher text = Pattern.compile(Pattern.quote(element) + "([^<]*)").matcher(page.body());
        assertTrue(text.find(), "the element of " + field + " has no text");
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

    private static Map<String, String> with(Map<String, String> values, String... namesAndValues) {
        Map<String, String> all = new LinkedHashMap<>(values);
        for (int i = 0; i < namesAndValues.length; i += 2) {
            all.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return all;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    /** The address a transfer leads to, with everything it carries, as a browser asks for it. */
    private static String address(WebClient.Response transfer) {
        String location = transfer.location();
        if (location.startsWith("http")) {
            URI address = URI.create(location);
            location = address.getRawPath() + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
        }
        return location;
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
     * What the running application sealed, read back with the application's own seal. A browser
     * cannot read it; the test does, to see what a page or a transfer really carries.
     */
    private static String unsealedText(String sealed) {
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            String text = ((ApplicationContext) held.get(app)).getBean(PageSeal.class).open(sealed).orElse(null);
            assertNotNull(text, "the value was not sealed by this application: " + sealed);
            return text;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What a transfer hands over, or null when its address carries nothing. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> handedOver(WebClient.Response transfer) {
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = transfer.location().indexOf(parameter);
        return at < 0 ? null
                : (Map<String, Object>) new Yaml().load(unsealedText(transfer.location().substring(at + parameter.length())));
    }

    // ------------------------------------------------------------------ the form as a page

    /**
     * What a page of the form is expected to hold in its four fields.
     *
     * @param userId what USRIDIN shows from its first position, empty for nothing
     * @param firstName what FNAME shows
     * @param lastName what LNAME shows
     * @param userType what USRTYPE shows
     */
    private record Held(String userId, String firstName, String lastName, String userType) {

        Held withId(String id) {
            return new Held(id, firstName, lastName, userType);
        }
    }

    /** The form with nothing in its fields. */
    private static final Held BLANK = new Held("", "", "", "");

    private static final Held AJITH_KUMAR = new Held("USER0002", "AJITH", "KUMAR", "U");
    private static final Held LAURITZ_ALME = new Held("USER0003", "LAURITZ", "ALME", "U");

    private static Held idOnly(String userId) {
        return new Held(userId, "", "", "");
    }

    /**
     * The kind of a message by the color the program sends it in: 'Press PF5 key to delete
     * this user ...' in the neutral color (DFHNEUTR, READ-USER-SEC-FILE), 'User ... has been
     * deleted ...' in green (DFHGREEN, DELETE-USER-SEC-FILE), every other message in the red of
     * the map; an empty message line has no kind.
     */
    private static String kindOf(String message) {
        if (message.isEmpty()) {
            return null;
        }
        if (message.equals(PRESS_F5)) {
            return "info";
        }
        return message.startsWith("User ") && message.endsWith(" has been deleted ...") ? "success" : "error";
    }

    /**
     * The page of the form an answer leads to, as every send of the form looks: CU03 and
     * COUSR03C in the header, the titles, date and time, what the four fields show and the
     * whole message, of the kind its color gives it. Fails when the answer is another page.
     */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Held held, String message) {
        return formPage(client, answer, held, message, kindOf(message));
    }

    /** {@link #formPage(WebClient, WebClient.Response, Held, String)} for a message sent in another color than usual. */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Held held, String message,
            String kind) {
        WebClient.Response page = followed(client, answer);
        assertHeader(page);
        assertEquals(held.userId(), shown(page, "USRIDIN"), "what USRIDIN shows");
        assertEquals(held.firstName(), shown(page, "FNAME"), "what FNAME shows");
        assertEquals(held.lastName(), shown(page, "LNAME"), "what LNAME shows");
        assertEquals(held.userType(), shown(page, "USRTYPE"), "what USRTYPE shows");
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, message, kind);
        return page;
    }

    /** A page of the form by its header: CU03 and COUSR03C, the two titles, date and time. */
    private static void assertHeader(WebClient.Response page) {
        assertEquals(200, page.status());
        assertEquals("COUSR03C", page.program(), "the form is shown");
        assertEquals("CU03", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
    }

    /**
     * {@link #formPage(WebClient, WebClient.Response, Held, String)} with the four fields read
     * character for character: a blank in front of a name is expected where {@code held} has one
     * and nowhere else.
     */
    private static WebClient.Response formPageExactly(WebClient client, WebClient.Response answer, Held held,
            String message) {
        WebClient.Response page = followed(client, answer);
        assertHeader(page);
        assertEquals(held.userId(), exactly(page, "USRIDIN"), "USRIDIN from its first position");
        assertEquals(held.firstName(), exactly(page, "FNAME"), "FNAME from its first position");
        assertEquals(held.lastName(), exactly(page, "LNAME"), "LNAME from its first position");
        assertEquals(held.userType(), exactly(page, "USRTYPE"), "USRTYPE from its first position");
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, message, kindOf(message));
        return page;
    }

    /**
     * The state of a page of the form, which is that of map COUSR3A in every answer: each of
     * the eleven fields on the page once; the user id an input that can be typed into, shows
     * its content and has the cursor (the program moves -1 to USRIDINL or leaves the cursor
     * where the map puts it, and the user id is the first field of the map); first name, last
     * name and type, the six header fields and the message line protected and shown. Nothing on
     * the page hides its content: the map has no dark field. No field is marked in error: the
     * program moves no attribute of a field.
     */
    private static void assertPageState(WebClient.Response page, String message, String kind) {
        String state = "'" + message + "'";
        List<String> fields = new ArrayList<>(PROTECTED_FIELDS);
        fields.add("USRIDIN");
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
        }
        String id = tag(page, "USRIDIN");
        assertTrue(isInput(id), state + ": USRIDIN is no input");
        assertFalse(has(id, "readonly") || has(id, "disabled"), state + ": USRIDIN cannot be typed into");
        assertFalse(has(id, "hidden") || "hidden".equalsIgnoreCase(attribute(id, "type")), state + ": USRIDIN is not on show");
        assertTrue(has(id, "autofocus"), state + ": the cursor is not in USRIDIN");
        assertNull(attribute(id, "aria-invalid"), state + ": USRIDIN is marked in error");
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(has(shownAs, "hidden"), state + ": " + field + " is hidden");
            assertNull(attribute(shownAs, "aria-invalid"), state + ": " + field + " is marked in error");
        }
        assertFalse(Pattern.compile("type=\"password\"").matcher(page.body()).find(), state + ": a field hides what it holds");
        assertFalse(page.body().contains("aria-invalid"), state + ": something on the page is marked in error");
        assertEquals(kind, attribute(tag(page, "ERRMSG"), "data-message-kind"), state + ": kind of the message");
    }

    /** The form as an arrival shows it: nothing in its fields, no message, the cursor in the user id. */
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

    /** Signs an administrator on; the menu for administrators as it arrives. */
    private static WebClient.Response arriveOnTheMenu(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(MENU, path(taken.location()), userId + " is sent to the menu for administrators");
        WebClient.Response menu = followed(client, taken);
        assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
        return menu;
    }

    /** Signs an administrator on and takes option 4 of the menu; the answer is the transfer to the form, not followed. */
    private static WebClient.Response takeOptionFour(WebClient client, String userId) {
        Map<String, String> form = inputs(arriveOnTheMenu(client, userId));
        form.putAll(Map.of("OPTION", "04", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "option 4 does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
    }

    /** Signs an administrator on and walks to the form by option 4 of the menu: the form as it arrives. */
    private static WebClient.Response arriveOnTheForm(WebClient client, String userId) {
        return freshForm(client, takeOptionFour(client, userId));
    }

    /** {@link #arriveOnTheForm}, then USER0002 typed and Enter: the form showing AJITH KUMAR with the fetch message. */
    private static WebClient.Response arriveAndFetchUser0002(WebClient client, String userId) {
        WebClient.Response page = arriveOnTheForm(client, userId);
        return formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
    }

    /**
     * Signs an administrator on, opens the list of users and sends D in the selection field of
     * the row that shows a user; the answer is the transfer to the form, not followed. The users
     * of these tests are listed ADMIN001 to ADMIN005, TYPEX001, USER0001 to USER0004, so USER0002
     * is in row 8.
     */
    private static WebClient.Response selectOnTheList(WebClient client, String userId, int row, String shownInRow) {
        Map<String, String> menu = inputs(arriveOnTheMenu(client, userId));
        menu.putAll(Map.of("OPTION", "01", "key", "ENTER"));
        WebClient.Response list = followed(client, client.send("POST", MENU, WebClient.encode(menu)));
        assertEquals("COUSR00C", list.program(), "the list of users is shown");
        assertEquals(shownInRow, shown(list, String.format("USRID%02d", row)), "the user in row " + row + " of the list");
        Map<String, String> form = inputs(list);
        form.putAll(Map.of(Cousr03cConversation.sel(row), "D", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", LIST, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "D on a row does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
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

    /** Presses a key on a page with nothing typed. */
    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return answer(client, page, key, Map.of());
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
        return page.status() == 200 && "COUSR03C".equals(page.program());
    }

    /** The sign-on screen an answer leads to, with that whole message. */
    private static void assertSignOnScreen(WebClient client, WebClient.Response answer, String message, String what) {
        assertTrue(sentToSignOn(answer), what + " is not sent to the sign-on screen (status " + answer.status() + ")");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), what);
        assertEquals("COSGN00C", page.program(), what + ": the sign-on screen is shown");
        assertEquals(message, shown(page, "ERRMSG"), what + ": message of the sign-on screen");
        assertEquals("", shown(page, "USERID"), what + ": the user id is empty");
        for (String text : List.of("AJITH", "KUMAR", "LAURITZ", "MARGARET")) {
            assertFalse(page.body().contains(text), what + ": the answer names a user of the file");
        }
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
        for (String text : List.of("MARGARET", "GOLD")) {
            assertFalse(page.body().contains(text), what + ": the answer shows the user asked for");
        }
        WebClient.Response again = client.get(MAIN_MENU);
        assertTrue(again.status() == 200 && "COMEN01C".equals(again.program()), what + ": the user is no longer signed on");
    }

    /** A request by any method, with its fields in the body where the method has one and in the address otherwise. */
    private static WebClient.Response sendBy(WebClient client, String method, String fields) {
        boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);
        return body ? client.send(method, FORM, fields) : client.send(method, FORM + "?" + fields, null);
    }

    private static final List<String> METHODS = List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");

    // ------------------------------------------------------------------ which requests reach the form

    /**
     * The form needs a signed-on session, whatever the method: a request with no session by GET,
     * POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen and deletes nobody
     * although it carries USER0002 and F5. The administrator who then signs on arrives on the menu,
     * not on the form.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOnAndNobodyIsDeleted() {
        String sent = WebClient.encode(with(Map.of("USRIDIN", "USER0002"), "key", "F5"));
        for (String method : METHODS) {
            WebClient client = browser();

            WebClient.Response answer = sendBy(client, method, sent);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertFalse(answer.body().contains("AJITH"), method + ": the answer shows the user asked for");
            assertNobodyDeleted("after " + method + " with no session");
            assertFalse(opensTheForm(client), method + " opened the form");
            assertEquals(MENU, path(signOn(client, "ADMIN001").location()), "the administrator arrives on the menu");
        }
    }

    /**
     * Asked for with no session, the form hands its start to the sign-on program, which answers the
     * key of the request: a page opened by its address and Enter end on 'Please enter User ID ...';
     * F4, F5, F12, F1, Clear, PA1 and PA2 on the sign-on screen's 'Invalid key pressed. Please see
     * below...'. The form is never shown, F5 deletes nobody although the request names USER0002, and
     * no name of a user is in the answer.
     */
    @Test
    void aKeySentWithoutASessionIsAnsweredBySignOn() {
        WebClient opened = browser();
        assertSignOnScreen(opened, opened.get(FORM), ENTER_USER_ID, "the address opened");

        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("ENTER", ENTER_USER_ID);
        for (String key : List.of("F4", "F5", "F12", "F1", "CLEAR", "PA1", "PA2")) {
            answers.put(key, INVALID_KEY);
        }
        for (Map.Entry<String, String> expected : answers.entrySet()) {
            WebClient alone = browser();
            assertSignOnScreen(alone, alone.send("POST", FORM, "key=" + expected.getKey()), expected.getValue(),
                    expected.getKey() + " alone with no session");
            assertFalse(opensTheForm(alone), expected.getKey() + " opened the form");

            WebClient withAnId = browser();
            assertSignOnScreen(withAnId, withAnId.send("POST", FORM, "USRIDIN=USER0002&key=" + expected.getKey()),
                    expected.getValue(), expected.getKey() + " and a user id with no session");
        }
        assertNobodyDeleted("after keys sent with no session");
    }

    /**
     * F3 sent to the form with no session does not go back to a menu: the sign-on program answers the
     * key with the sign-off text on an otherwise empty page, no sign-on screen and no form, and
     * nobody is signed on afterward.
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
        assertNobodyDeleted("after F3 with no session");
    }

    /**
     * A session nobody signed on in is no signed-on session: having opened the sign-on screen does
     * not open the form, and USER0002 with F5 posted from it deletes nobody. Once an administrator
     * has signed on in it, the form opens.
     */
    @Test
    void aSessionNobodySignedOnInDoesNotOpenTheForm() {
        WebClient client = browser();
        client.get(SIGN_ON);

        assertSignOnScreen(client, client.get(FORM), ENTER_USER_ID, "GET in a session nobody signed on in");
        assertSignOnScreen(client, client.send("POST", FORM, "USRIDIN=USER0002&key=F5"), INVALID_KEY,
                "F5 in a session nobody signed on in");
        assertNobodyDeleted("from a session nobody signed on in");

        arriveOnTheForm(client, "ADMIN001");
        assertTrue(opensTheForm(client), "a signed-on administrator does not open the form");
    }

    /**
     * A session that was ended no longer reaches the form: after F3 on the menu for administrators
     * the old cookie is sent to the sign-on screen, and a page of the form kept from that session,
     * showing USER0002, deletes nobody when it is sent back with F5.
     */
    @Test
    void anEndedSessionDoesNotReachTheForm() {
        WebClient client = browser();
        WebClient.Response kept = arriveAndFetchUser0002(client, "ADMIN001");
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on administrator has a session");
        WebClient.Response menu = followed(client, press(client, kept, "F3"));
        assertEquals("COADM01C", menu.program(), "F3 leads to the menu for administrators");
        Map<String, String> leave = inputs(menu);
        leave.put("key", "F3");
        assertTrue(sentToSignOn(client.send("POST", MENU, WebClient.encode(leave))), "F3 on the menu leaves for sign-on");

        WebClient old = browserWith(cookie);
        assertTrue(sentToSignOn(old.get(FORM)), "the ended session still opens the form");
        assertTrue(sentToSignOn(press(old, kept, "F5")), "a page of the ended session is still received");
        assertNobodyDeleted("from an ended session");
    }

    /**
     * The form is for administrators only, whatever the method: a regular user's session that asks
     * for it by GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the main menu, where the
     * sign-on program puts such a user. Nothing of the form runs: ADMIN001 with F5 deletes nobody, so
     * a regular user cannot remove an administrator, and ADMIN001 with Enter shows nothing of that
     * user.
     */
    @Test
    void aRegularUsersSessionIsSentToTheMainMenuByEveryMethod() {
        for (String key : List.of("F5", "ENTER")) {
            String sent = WebClient.encode(with(Map.of("USRIDIN", "ADMIN001"), "key", key));
            for (String method : METHODS) {
                WebClient client = browser();
                assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

                WebClient.Response answer = sendBy(client, method, sent);

                assertSentToTheMainMenu(client, answer, method + " with " + key + " by a regular user");
                assertFalse(opensTheForm(client), method + ": a regular user opened the form");
                assertNobodyDeleted("after " + method + " with " + key + " by a regular user");
            }
        }
    }

    /**
     * A user whose stored type is neither A nor U is refused like a regular user: sent to the main
     * menu, no form, nobody deleted.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedLikeARegularUser() {
        WebClient client = browser();
        assertEquals(MAIN_MENU, path(signOn(client, "TYPEX001").location()), "a user of type X is sent to the main menu");

        assertSentToTheMainMenu(client, client.get(FORM), "GET by a user of type X");
        assertSentToTheMainMenu(client, client.send("POST", FORM, "USRIDIN=USER0002&key=F5"), "F5 by a user of type X");
        assertNobodyDeleted("by a user of type X");
    }

    /**
     * The session without a user id that Account View starts when it is used with nobody signed on
     * belongs to a regular user: the form asked for from it leads to the main menu and deletes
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
        assertSentToTheMainMenu(client, client.send("POST", FORM, "USRIDIN=USER0002&key=F5"), "F5 with no user id");
        assertNobodyDeleted("by the session without a user id");
    }

    /**
     * A page of the form kept from an administrator's session deletes nobody once a regular user has
     * signed on in the same browser: showing USER0002 and sent back with F5, with Enter or with F3,
     * it leads to the main menu, and the regular user stays signed on.
     */
    @Test
    void aPageKeptFromAnAdministratorIsRefusedOnceARegularUserHasSignedOn() {
        WebClient client = browser();
        WebClient.Response kept = arriveAndFetchUser0002(client, "ADMIN001");
        assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

        assertSentToTheMainMenu(client, press(client, kept, "F5"), "the kept page with F5");
        assertSentToTheMainMenu(client, press(client, kept, "ENTER"), "the kept page with Enter");
        assertSentToTheMainMenu(client, press(client, kept, "F3"), "the kept page with F3");
        assertFalse(opensTheForm(client), "the regular user opened the form");
        assertNobodyDeleted("by a page kept from an administrator");
    }

    // ------------------------------------------------------------------ arriving and coming back

    /**
     * An administrator's session that opens the form by its address arrives anew: the empty form with
     * no message, nobody fetched, nothing deleted. USER0002 and F5 given as parameters of the address
     * fetch nobody and delete nothing. A reload after a fetch shows neither the user nor the message;
     * a reload after a refusal neither; and a reload after a delete shows the empty form and deletes
     * nothing again.
     */
    @Test
    void openingTheFormByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        freshForm(client, client.get(FORM));
        WebClient.Response withParameters = client.get(FORM + "?USRIDIN=USER0002&key=F5");
        assertEquals(200, withParameters.status(), "parameters in the address");
        freshForm(client, withParameters);
        assertNobodyDeleted("when the form was opened by its address");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        freshForm(client, client.get(FORM));

        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        freshForm(client, client.get(FORM));
        assertNobodyDeleted("by reloads");

        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        freshForm(client, client.get(FORM));
        freshForm(client, client.get(FORM + "?USRIDIN=USER0003&key=F5"));
        assertDeleted("USER0002");
    }

    /**
     * F3 on a form opened by its address in an administrator's session leads to the menu for
     * administrators, the menu such a session comes from; nothing is deleted.
     */
    @Test
    void f3OnAFormOpenedByItsAddressLeadsToTheAdminMenu() {
        WebClient client = browser();
        arriveOnTheMenu(client, "ADMIN001");
        WebClient.Response page = freshForm(client, client.get(FORM));

        WebClient.Response left = answer(client, page, "F3", Map.of("USRIDIN", "USER0002"));

        assertTrue(left.isRedirect(), "F3 does not transfer (status " + left.status() + ")");
        assertEquals(MENU, path(left.location()), "F3 leads to the menu for administrators");
        assertEquals("COADM01C", followed(client, left).program(), "the menu for administrators is shown");
        assertNobodyDeleted("by F3 on a form opened by its address");
    }

    /**
     * A request that brings back no page of the form is an arrival, whatever it carries: with no page
     * state, with an empty or altered state, or with the state of another screen's page. USER0002
     * with F5 deletes nobody, with Enter fetches nobody, F3 does not leave and F1 gets no invalid-key
     * message; each time the empty form is shown.
     */
    @Test
    void aRequestThatBringsBackNoPageOfTheFormIsAnArrival() {
        for (String key : List.of("F5", "ENTER", "F3", "F1")) {
            WebClient client = browser();
            String own = inputs(arriveAndFetchUser0002(client, "ADMIN001")).get("state");
            String altered = own.substring(0, own.length() - 1) + (own.endsWith("A") ? "B" : "A");
            String ofAnotherScreen = inputs(client.get(MENU)).get("state");
            Map<String, String> states = new LinkedHashMap<>();
            states.put("no state", null);
            states.put("an empty state", "");
            states.put("an altered state", altered);
            states.put("the state of another screen", ofAnotherScreen);

            for (Map.Entry<String, String> state : states.entrySet()) {
                Map<String, String> form = with(Map.of("USRIDIN", "USER0002"), "key", key);
                if (state.getValue() != null) {
                    form.put("state", state.getValue());
                }

                WebClient.Response answer = client.send("POST", FORM, WebClient.encode(form));

                freshForm(client, answer);
                assertNobodyDeleted("by " + key + " with " + state.getKey());
                assertTrue(opensTheForm(client), key + " with " + state.getKey() + " ended the session");
            }
        }
    }

    /**
     * An address written by hand selects nobody: parameters named like the selection of the list or
     * like the id field, and a hand-over that was not made by the application, each give the empty
     * form with nobody fetched.
     */
    @Test
    void anAddressWrittenByHandSelectsNobody() {
        WebClient client = browser();
        arriveOnTheForm(client, "ADMIN001");

        for (String query : List.of("selected=USER0003", "USRIDIN=USER0003", Navigation.PARAMETER + "=USER0003",
                Navigation.PARAMETER + "=" + "A".repeat(80))) {
            WebClient.Response page = client.get(FORM + "?" + query);
            assertEquals(200, page.status(), query);
            freshForm(client, page);
        }
        assertNobodyDeleted("by addresses written by hand");
    }

    // ------------------------------------------------------------------ which request deletes

    /**
     * Only F5 on a page of the form deletes. The HTTP methods PUT, PATCH, DELETE, HEAD and OPTIONS
     * sent by an administrator with USER0002, F5 and the state of a page that shows USER0002 change
     * no record and give no server error: the method named DELETE is not the delete key. A page sent
     * back with Enter, F3, F4, F12 or an invalid key deletes nothing whatever id it carries. Then F5
     * on that page deletes USER0002 and nobody else.
     */
    @Test
    void onlyF5OnAPageOfTheFormDeletes() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        String sent = WebClient.encode(with(inputs(page), "USRIDIN", "USER0002", "key", "F5"));

        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS", "GET")) {
            WebClient.Response answer = sendBy(client, method, sent);
            assertTrue(answer.status() < 500, method + " is answered with a server error (" + answer.status() + ")");
            assertFalse(answer.body().contains("has been deleted"), method + " is answered as a delete");
            assertNobodyDeleted("after " + method + " with USER0002 and F5");
        }
        for (String key : List.of("ENTER", "F4", "F1", "F17", "F3", "F12")) {
            WebClient.Response answer = answer(client, page, key, Map.of("USRIDIN", "USER0003"));
            assertTrue(answer.status() < 500, key + " is answered with a server error");
            assertNobodyDeleted("after " + key + " with USER0003");
        }
        assertTrue(opensTheForm(client), "the administrator is no longer signed on");

        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /**
     * What a delete removes is the user whose id the request carries in USRIDIN, as a terminal user
     * may type another id over the fetched one: the page that shows USER0002, sent back with USER0003
     * and F5, answers 'User USER0003 has been deleted ...' and USER0002 is unchanged. One F5 removes
     * exactly one record.
     */
    @Test
    void theIdSentWithF5DecidesWhoIsDeleted() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "USER0003")), BLANK, USER0003_DELETED);

        assertDeleted("USER0003");
    }

    /**
     * Two pages of the form in one session are independent: the first fetches USER0002, the second
     * then fetches USER0003; F5 on the first deletes USER0002 and leaves USER0003 byte for byte; an
     * invalid key on the second shows USER0003 LAURITZ ALME and nothing of the first; F5 on the
     * second deletes USER0003.
     */
    @Test
    void twoPagesOfTheFormInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = arriveAndFetchUser0002(client, "ADMIN001");
        WebClient.Response second = formPage(client,
                answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("USRIDIN", "USER0003")),
                LAURITZ_ALME, PRESS_F5);

        formPage(client, press(client, first, "F1"), AJITH_KUMAR, INVALID_KEY);
        formPage(client, press(client, first, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");

        second = formPage(client, press(client, second, "F1"), LAURITZ_ALME, INVALID_KEY);
        formPage(client, press(client, second, "F5"), BLANK, USER0003_DELETED);
        assertDeleted("USER0002", "USER0003");
    }

    /**
     * Two pages that both show USER0002: the second deletes the user; F5 on the first is then
     * answered 'Unable to Update User...' with USER0002 AJITH KUMAR U as that page showed them, and
     * nothing more is deleted. The request of a delete sent a second time is answered the same way: a
     * delete pressed twice deletes once.
     */
    @Test
    void aUserDeletedFromAnotherPageIsNotDeletedOrReportedAgain() {
        WebClient client = browser();
        WebClient.Response first = arriveAndFetchUser0002(client, "ADMIN001");
        WebClient.Response second = formPage(client,
                answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("USRIDIN", "USER0002")),
                AJITH_KUMAR, PRESS_F5);

        formPage(client, press(client, second, "F5"), BLANK, USER0002_DELETED);
        formPage(client, press(client, first, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE);
        formPage(client, press(client, second, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE);
        formPage(client, press(client, first, "ENTER"), idOnly("USER0002"), NOT_FOUND);

        assertDeleted("USER0002");
    }

    /**
     * A fetched user is not reserved for the administrator who fetched it: ADMIN001 and ADMIN002,
     * each in a session of their own, both show USER0002; ADMIN002 deletes the user at once, and
     * ADMIN001's F5 is answered 'Unable to Update User...' with the page as it was. The file lost one
     * record, not two.
     */
    @Test
    void twoAdministratorsDeleteTheSameUserAndOneRecordGoes() {
        WebClient one = browser();
        WebClient two = browser();
        WebClient.Response pageOfOne = arriveAndFetchUser0002(one, "ADMIN001");
        WebClient.Response pageOfTwo = arriveAndFetchUser0002(two, "ADMIN002");

        formPage(two, press(two, pageOfTwo, "F5"), BLANK, USER0002_DELETED);
        formPage(one, press(one, pageOfOne, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE);

        assertDeleted("USER0002");
    }

    // ------------------------------------------------------------------ the user id emptied, the fields that only show

    /**
     * A user id emptied after the page showed one is no user id for Enter: the page that shows
     * USER0002, sent back with the field empty, is refused with 'User ID can NOT be empty...', the id
     * empty and AJITH, KUMAR and U as the page showed them; USER0002 is not fetched again.
     */
    @Test
    void aUserIdEmptiedAfterThePageShowedOneIsNoUserIdForEnter() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        formPage(client, press(client, page, "ENTER"), AJITH_KUMAR.withId(""), USER_ID_EMPTY);

        assertNobodyDeleted("by Enter with the user id emptied");
    }

    /**
     * A user id emptied after the page showed one is no user id for F5: the page that shows USER0002,
     * sent back with the field empty and F5, is refused with 'User ID can NOT be empty...' and the
     * user the page showed is not deleted. The same when the request carries no USRIDIN at all.
     */
    @Test
    void aUserIdEmptiedAfterThePageShowedOneIsNoUserIdForF5() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        assertNobodyDeleted("by F5 with the user id emptied");

        Map<String, String> withoutTheField = inputs(page);
        withoutTheField.remove("USRIDIN");
        withoutTheField.put("key", "F5");
        formPage(client, client.send("POST", FORM, WebClient.encode(withoutTheField)), AJITH_KUMAR.withId(""),
                USER_ID_EMPTY);
        withoutTheField.put("key", "ENTER");
        formPage(client, client.send("POST", FORM, WebClient.encode(withoutTheField)), AJITH_KUMAR.withId(""),
                USER_ID_EMPTY);
        assertNobodyDeleted("by a request without the user id");
    }

    /**
     * Only the user id is read from a request. Values sent for first name, last name and type, for
     * the header fields and for the message line are ignored: under an invalid key the page shows
     * AJITH, KUMAR and U as it showed them, the header of the program and the message of the answer,
     * and the record of USER0002 is unchanged. The same request with F5 deletes USER0002 and nothing
     * else.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Map<String, String> tampered = new LinkedHashMap<>();
        tampered.put("FNAME", "HACKED");
        tampered.put("LNAME", "X");
        tampered.put("USRTYPE", "A");
        tampered.put("PGMNAME", "COSGN00C");
        tampered.put("TRNNAME", "XXXX");
        tampered.put("TITLE01", "Mine");
        tampered.put("TITLE02", "Mine");
        tampered.put("CURDATE", "99/99/99");
        tampered.put("CURTIME", "99:99:99");
        tampered.put("ERRMSG", "hello");

        WebClient.Response shownAgain = formPage(client, answer(client, page, "F1", tampered), AJITH_KUMAR, INVALID_KEY);
        assertFalse(shownAgain.body().contains("HACKED"), "a value sent for a protected field is shown");
        formPage(client, answer(client, page, "ENTER", with(tampered, "USRIDIN", "")), AJITH_KUMAR.withId(""),
                USER_ID_EMPTY);
        formPage(client, answer(client, page, "F5", with(tampered, "USRIDIN", "NOUSER01")),
                AJITH_KUMAR.withId("NOUSER01"), UNABLE_TO_UPDATE);
        formPage(client, answer(client, page, "ENTER", tampered), AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted("by values sent for protected fields");

        formPage(client, answer(client, page, "F5", tampered), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /**
     * The three display values travel with the page: an answer that does not store into them shows
     * what its own page showed, whatever another page of the session shows meanwhile. The page
     * showing USER0002, sent with USER0003 typed and an invalid key, shows USER0003 beside AJITH
     * KUMAR U; sent with F4 it is blank; sent with Clear and no field it shows nothing.
     */
    @Test
    void theNamesShownComeFromThePageThatIsSentBack() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        formPage(client, answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("USRIDIN", "ADMIN003")),
                new Held("ADMIN003", "RAYMOND", "WHITMORE", "A"), PRESS_F5);

        WebClient.Response beside = formPage(client, answer(client, page, "F9", Map.of("USRIDIN", "USER0003")),
                AJITH_KUMAR.withId("USER0003"), INVALID_KEY);
        formPage(client, press(client, beside, "F6"), AJITH_KUMAR.withId("USER0003"), INVALID_KEY);
        formPage(client, press(client, beside, "F4"), BLANK, "");
        formPage(client, keyAlone(client, beside, "CLEAR"), BLANK, INVALID_KEY);
        formPage(client, keyAlone(client, beside, "PA1"), BLANK, INVALID_KEY);
        formPage(client, keyAlone(client, beside, "PA2"), BLANK, INVALID_KEY);
        assertNobodyDeleted("by keys that delete nothing");
    }

    // ------------------------------------------------------------------ the password, and values as text

    /**
     * The password is read with the record and written into no page: with USER0002 stored under the
     * password S3CR3T!!, the page of the fetch, the pages of an invalid key, of a refusal and of the
     * delete, the state each page carries and the address of the transfer of F3 hold nothing of it.
     * The page has no field that hides its content.
     */
    @Test
    void thePasswordOfTheUserShownIsInNoPageAndNoPageState() {
        writeRecords();
        Cousr03cConversation.rewriteUser(dir, new Person("USER0002", "AJITH", "KUMAR", "S3CR3T!!", "U"));
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        List<WebClient.Response> pages = new ArrayList<>(List.of(page));

        pages.add(formPage(client, press(client, page, "F1"), AJITH_KUMAR, INVALID_KEY));
        pages.add(formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""),
                USER_ID_EMPTY));
        WebClient.Response left = press(client, page, "F3");
        assertFalse(left.location().contains("S3CR3T"), "the transfer of F3 carries the password");
        Map<String, Object> handed = handedOver(left);
        assertFalse(String.valueOf(handed).contains("S3CR3T"), "the hand-over of F3 carries the password");
        pages.add(formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED));

        for (WebClient.Response shownPage : pages) {
            String message = shown(shownPage, "ERRMSG");
            assertFalse(shownPage.body().contains("S3CR3T"), "a page carries the password: " + message);
            assertFalse(unsealedText(inputs(shownPage).get("state")).contains("S3CR3T"),
                    "the state of a page carries the password: " + message);
        }
    }

    /**
     * Values are text. An id typed as {@code <script>} is shown as those characters under 'User ID
     * NOT found...'; the record stored under {@code <b>x</b>} shows its first name {@code
     * <i>&"q"</i>} and its last name O'NEIL as text, and its delete is reported as 'User {@code
     * <b>x</b>} has been deleted ...', the id as text in the message. No such value reaches the page
     * as markup.
     */
    @Test
    void charactersThatMeanSomethingInHtmlAreText() {
        writeRecords(new Person("<b>x</b>", "<i>&\"q\"</i>", "O'NEIL", "PASSWORD", "U"));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "<script>")), idOnly("<script>"), NOT_FOUND);
        assertFalse(page.body().contains("<script>\""), "the id typed is written into the page as markup");
        assertFalse(Pattern.compile("value=\"[^\"]*<script>").matcher(page.body()).find(),
                "the id typed is written into the page unescaped");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "<b>x</b>")),
                new Held("<b>x</b>", "<i>&\"q\"</i>", "O'NEIL", "U"), PRESS_F5);
        assertFalse(page.body().contains("<b>x</b>"), "the id is written into the page as markup");
        assertFalse(page.body().contains("<i>&"), "the first name is written into the page as markup");

        page = formPage(client, press(client, page, "F5"), BLANK, "User <b>x</b> has been deleted ...");
        assertFalse(page.body().contains("<b>x</b>"), "the id is written into the message as markup");
        assertDeleted("<b>x</b>");
    }

    // ------------------------------------------------------------------ input a terminal cannot send

    /**
     * An id longer than the field is cut to its first eight characters before anything else, as the
     * field of the terminal would have held it: USER00029 with Enter shows USER0002 AJITH KUMAR; an
     * id of five thousand characters is looked up by its first eight and not found; USER00029 with F5
     * deletes USER0002.
     */
    @Test
    void anIdLongerThanTheFieldIsCutToItsFirstEightCharacters() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER00029")), AJITH_KUMAR, PRESS_F5);
        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "NOUSER01" + "9".repeat(4992))),
                idOnly("NOUSER01"), NOT_FOUND);
        assertNobodyDeleted("by ids longer than the field");

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "USER00029")), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /**
     * Characters a terminal cannot send are data of the id: an accented letter is part of the key, so
     * the record stored under ANDR and E acute is fetched and deleted by that id; a control character
     * and a character outside Latin-1 make an id that is not blank, is looked up and is not found,
     * with a page of the form as the answer.
     */
    @Test
    void charactersATerminalCannotSendAreDataOfTheId() {
        writeRecords(new Person("ANDR\u00c9", "ANDRE", "ACCENT", "PASSWORD", "U"));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "ANDR\u00c9")),
                new Held("ANDR\u00c9", "ANDRE", "ACCENT", "U"), PRESS_F5);
        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "ANDRE")), idOnly("ANDRE"), NOT_FOUND);

        for (String id : List.of("a\u0007b", "\u65e5\u672c", "\u20ac1")) {
            WebClient.Response looked = followed(client, answer(client, page, "ENTER", Map.of("USRIDIN", id)));
            assertEquals(200, looked.status(), "Enter with an id a terminal cannot send");
            assertEquals("COUSR03C", looked.program());
            assertEquals(NOT_FOUND, shown(looked, "ERRMSG"), "Enter with an id a terminal cannot send");

            WebClient.Response refused = followed(client, answer(client, page, "F5", Map.of("USRIDIN", id)));
            assertEquals(200, refused.status(), "F5 with an id a terminal cannot send");
            assertEquals(UNABLE_TO_UPDATE, shown(refused, "ERRMSG"), "F5 with an id a terminal cannot send");
        }
        assertNobodyDeleted("by ids a terminal cannot send");

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "ANDR\u00c9")), BLANK,
                "User ANDR\u00c9 has been deleted ...");
        assertDeleted("ANDR\u00c9");
    }

    /**
     * A request without a key never passes for Enter or for a delete: a missing, blank or unknown key
     * is answered 'Invalid key pressed. Please see below...' with the page as it was sent, nobody
     * fetched and nobody deleted although an id is sent. Lower-case names of keys and the method
     * names of HTTP are unknown keys.
     */
    @Test
    void aMissingBlankOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        List<String> keys = new ArrayList<>(List.of("", " ", "F25", "F0", "f5", "enter", "PF5", "5", "DELETE", "<script>"));
        keys.add(null);

        for (String key : keys) {
            formPage(client, answer(client, page, key, Map.of("USRIDIN", "USER0002")), idOnly("USER0002"), INVALID_KEY);
            assertNobodyDeleted("by the key '" + key + "'");
        }
    }

    /**
     * Every function key the program does not name is answered as an invalid key, each with a full
     * page: F1, F2, F6 to F11 and F13 to F24 show the fetched user again with 'Invalid key pressed.
     * Please see below...'; none goes back, clears or deletes.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        for (int n = 1; n <= 24; n++) {
            if (List.of(3, 4, 5, 12).contains(n)) {
                continue;
            }
            formPage(client, press(client, page, "F" + n), AJITH_KUMAR, INVALID_KEY);
        }
        assertNobodyDeleted("by keys the program does not name");
    }

    /**
     * Clear, PA1 and PA2 have no button, and sent as a terminal sends them, with no field of the
     * screen, each shows the form with nothing in its fields and the invalid-key message. The user
     * the page showed is neither fetched again nor deleted by the next key: Enter and F5 on that page
     * are refused with 'User ID can NOT be empty...'.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndSentAloneEmptyTheForm() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);
            WebClient.Response emptied = formPage(client, keyAlone(client, page, key), BLANK, INVALID_KEY);
            formPage(client, press(client, emptied, "ENTER"), BLANK, USER_ID_EMPTY);
            formPage(client, press(client, emptied, "F5"), BLANK, USER_ID_EMPTY);
        }
        assertNobodyDeleted("by Clear, PA1 and PA2");
    }

    /**
     * No input makes the route answer with a server error: every kind of hostile text in every field,
     * with every key, sent as the answer to the form as it arrives, to the form with a user fetched
     * and to the form after a delete, gets a page of the application.
     */
    @Test
    void hostileAnswersToAPageOfTheFormGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COUSR03C", FORM,
                HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM));
        HostileInput.assertEveryAnswerGetsAPage("COUSR03C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", Map.of("USRIDIN", "USER0004")));
        HostileInput.assertEveryAnswerGetsAPage("COUSR03C", FORM, () -> {
            writeRecords();
            return HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                    .answer(FORM, "F5", Map.of("USRIDIN", "USER0005"));
        });
    }

    // ------------------------------------------------------------------ messages, cursor, structure

    /**
     * The kind of each message and the cursor: 'Press PF5 key to delete this user ...' is
     * information, 'User USER0002 has been deleted ...' the one success; 'User ID can NOT be
     * empty...' of Enter and of F5, 'User ID NOT found...', 'Unable to Update User...' after a read
     * that found nothing and the invalid-key message are errors; the form as it arrives and after F4
     * has no message and no kind. The cursor is in the user id on every page, and no field is marked
     * in error on any.
     */
    @Test
    void theKindOfEachMessageAndTheCursor() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");

        page = formPage(client, press(client, page, "ENTER"), BLANK, USER_ID_EMPTY);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));
        page = formPage(client, press(client, page, "F5"), BLANK, USER_ID_EMPTY);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));
        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), NOT_FOUND);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));
        page = formPage(client, press(client, page, "F5"), idOnly("NOUSER01"), UNABLE_TO_UPDATE);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));
        page = formPage(client, press(client, page, "F1"), idOnly("NOUSER01"), INVALID_KEY);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"));

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        assertEquals("info", attribute(tag(page, "ERRMSG"), "data-message-kind"), "kind of the fetch message");
        page = formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertEquals("success", attribute(tag(page, "ERRMSG"), "data-message-kind"), "kind of the success message");
        page = formPage(client, press(client, page, "ENTER"), BLANK, USER_ID_EMPTY);
        assertEquals("error", attribute(tag(page, "ERRMSG"), "data-message-kind"), "kind of the refusal after the success");
        page = formPage(client, press(client, page, "F4"), BLANK, "");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
    }

    /**
     * The page carries what the map carries: each of the eleven named fields once, the user id the
     * one input, eight characters long, with a label a person can read; first name, last name and
     * type shown and not typeable; the twelve literals as text, the key legend as the map words it;
     * and buttons for Enter, F3, F4, F5 and F12, the five keys the program handles, F12 among them
     * although the legend does not name it. The same on the page of a fetched user and on the page of
     * a delete.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response fetched =
                formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        WebClient.Response deleted = formPage(client, press(client, fetched, "F5"), BLANK, USER0002_DELETED);

        for (WebClient.Response page : List.of(arrived, fetched, deleted)) {
            MapConformance.assertPage("COUSR03C", page.body());
            String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                    .replaceAll("\\s+", " ");
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Delete User", "Enter User ID:",
                    "*".repeat(70), "First Name:", "Last Name:", "User Type:", "(A=Admin, U=User)",
                    "ENTER=Fetch F3=Back F4=Clear F5=Delete")) {
                assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
            }
            for (String key : List.of("ENTER", "F3", "F4", "F5", "F12")) {
                assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                        "no button for " + key);
            }
            String input = tag(page, "USRIDIN");
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                    .matcher(page.body());
            assertTrue(label.find(), "USRIDIN has no label");
            assertFalse(label.group(1).isBlank(), "USRIDIN has an empty label");
            assertFalse(label.group(1).contains("USRIDIN"), "USRIDIN is labeled with its map name");
            assertEquals("8", attribute(input, "maxlength"), "characters USRIDIN holds");
            long typeable = Pattern.compile("<(?:input|select|textarea)\\b[^>]*data-field=\"[^\"]*\"[^>]*>")
                    .matcher(page.body()).results()
                    .filter(m -> !has(m.group(), "readonly") && !has(m.group(), "disabled")).count();
            assertEquals(1, typeable, "the user id is the one field that can be typed into");
        }
    }

    // ------------------------------------------------------------------ the file

    /**
     * File outcomes reach the user as the program's messages, on a page of the form: with the user
     * file gone, Enter is answered 'Unable to lookup User...' with the id kept and the names blank,
     * F5 'Unable to Update User...' with the page as it was sent; F4, an invalid key, F12 and F3 read
     * no file and are answered as always. No answer is a server error and none shows a response
     * number or a trace.
     */
    @Test
    void aUserFileThatCannotBeReadIsAnsweredOnTheFormPage() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Cousr03cConversation.removeUserFile(dir);

        List<WebClient.Response> answers = new ArrayList<>();
        answers.add(formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), UNABLE_TO_LOOKUP));
        answers.add(formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE));
        answers.add(formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "USER0003")),
                AJITH_KUMAR.withId("USER0003"), UNABLE_TO_UPDATE));
        answers.add(formPage(client, press(client, page, "F4"), BLANK, ""));
        answers.add(formPage(client, press(client, page, "F7"), AJITH_KUMAR, INVALID_KEY));
        for (WebClient.Response shownPage : answers) {
            assertFalse(Pattern.compile("RESP|REAS|Exception|\\bat [a-z]+\\.").matcher(shownPage.body()).find(),
                    "an answer shows a response number or a trace: " + shown(shownPage, "ERRMSG"));
        }
        assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu for administrators");
        assertEquals(MENU, path(press(client, page, "F3").location()), "F3 leads to the menu for administrators");

        writeRecords();
        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /**
     * A user who vanished between two requests and a file that shrank to nothing: Enter for a user
     * deleted since the page was shown answers 'User ID NOT found...', F5 'Unable to Update User...'
     * with nothing deleted; on an emptied file the same two answers, and the file stays empty.
     */
    @Test
    void aUserOrAFileThatVanishedIsAnsweredOnTheFormPage() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Cousr03cConversation.deleteUser(dir, "USER0002");

        formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE);
        formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), NOT_FOUND);
        assertDeleted("USER0002");

        ScreenData empty = new ScreenData(dir);
        Cousr03cConversation.otherFiles(empty);
        empty.write();
        formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), NOT_FOUND);
        formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE);
        assertEquals(List.of(), Cousr03cConversation.keysOnFileNow(dir), "users on file");
    }

    /**
     * A delete that fails although the read before it succeeded: with the user file made read-only
     * between the fetch and F5, the record is read and the delete is refused. The answer is 'Unable
     * to Update User...' with USER0002 AJITH KUMAR U as the page held them, and USER0002 is still on
     * file. The message is sent in the neutral color the read set before, where the same text after
     * a failed read is red. The response of the delete is written to the log once.
     */
    @Test
    void aDeleteThatFailsAfterAGoodReadIsAnsweredUnableToUpdateInTheNeutralColor() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Path file = ScreenData.File.USRSEC.in(dir);
        assertTrue(file.toFile().setReadOnly());
        assertTrue(dir.toFile().setReadOnly());
        List<String> logged;
        try {
            logged = responseLinesLoggedBy(
                    () -> formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE, "info"));
            formPage(client, press(client, page, "ENTER"), AJITH_KUMAR, PRESS_F5);
        } finally {
            assertTrue(dir.toFile().setWritable(true));
            assertTrue(file.toFile().setWritable(true));
        }
        assertOneResponseLine(logged, 16, "the delete of a file that may not be written");
        assertNobodyDeleted("by a delete the file refused");

        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /** The lines with response numbers the application logs while some requests are made. */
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
     */
    private static void assertOneResponseLine(List<String> lines, int response, String when) {
        assertEquals(1, lines.size(), when + ": lines with the response numbers in the log: " + lines);
        assertTrue(Pattern.compile("RESP:[ +]*0*" + response + "(?!\\d).*REAS:[ +]*\\d").matcher(lines.get(0)).find(),
                when + ": the log line does not carry RESP " + response + " and a REAS number: " + lines.get(0));
    }

    /**
     * On a file response the program does not name, it writes 'RESP:' and 'REAS:' with the two
     * response numbers to the job log and shows its message without them. The application logs that
     * line once for each such answer: for the read when the user file is not there (RESP 19); for the
     * delete that follows a read which found nothing, issued with no record read for update (RESP
     * 16); for both when F5 meets a file that is not there. A fetch, a delete, a refusal and 'User ID
     * NOT found...' log no such line.
     */
    @Test
    void aFileErrorIsWrittenToTheLogWithItsResponseNumbers() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response[] fetched = new WebClient.Response[1];

        List<String> none = responseLinesLoggedBy(() -> {
            formPage(client, press(client, arrived, "ENTER"), BLANK, USER_ID_EMPTY);
            formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), NOT_FOUND);
            fetched[0] = formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR,
                    PRESS_F5);
            formPage(client, answer(client, arrived, "F5", Map.of("USRIDIN", "USER0003")), BLANK, USER0003_DELETED);
            formPage(client, press(client, arrived, "F9"), BLANK, INVALID_KEY);
        });
        assertEquals(List.of(), none, "answers with no file error logged response numbers");

        assertOneResponseLine(responseLinesLoggedBy(() -> formPage(client,
                answer(client, arrived, "F5", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), UNABLE_TO_UPDATE)),
                16, "F5 for an id not on file");

        Cousr03cConversation.removeUserFile(dir);
        assertOneResponseLine(responseLinesLoggedBy(() -> formPage(client, press(client, fetched[0], "ENTER"),
                idOnly("USER0002"), UNABLE_TO_LOOKUP)), 19, "Enter with no user file");
        List<String> both = responseLinesLoggedBy(
                () -> formPage(client, press(client, fetched[0], "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE));
        assertEquals(2, both.size(), "F5 with no user file: one line for the read and one for the delete: " + both);
        assertTrue(Pattern.compile("RESP:[ +]*0*19(?!\\d)").matcher(both.get(0)).find(),
                "the line of the read does not carry RESP 19: " + both.get(0));
    }

    // ------------------------------------------------------------------ the session and the hand-over

    /**
     * No answer of the form starts, ends or changes the session: after the arrival, a fetch, an
     * invalid key, a refusal, a delete, F4 and Clear the session id is the one the sign-on gave, no
     * answer sets a session cookie, and no session id is in a page or an address. F12 and F3 keep the
     * session too, and the menu for administrators they lead to opens.
     */
    @Test
    void noAnswerOfTheFormChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String id = session(client).getValue();
        List<WebClient.Response> answers = new ArrayList<>();

        answers.add(answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")));
        page = formPage(client, answers.get(0), AJITH_KUMAR, PRESS_F5);
        answers.add(press(client, page, "F1"));
        answers.add(answer(client, page, "ENTER", Map.of("USRIDIN", "")));
        answers.add(press(client, page, "F4"));
        answers.add(keyAlone(client, page, "CLEAR"));
        answers.add(press(client, page, "F5"));
        formPage(client, answers.get(answers.size() - 1), BLANK, USER0002_DELETED);
        WebClient.Response byF12 = press(client, page, "F12");
        WebClient.Response byF3 = press(client, page, "F3");
        answers.add(byF12);
        answers.add(byF3);

        for (WebClient.Response answer : answers) {
            assertEquals(id, session(client).getValue(), "session id");
            assertTrue(answer.headers().getOrDefault("set-cookie", List.of()).stream()
                    .noneMatch(cookie -> cookie.toUpperCase().contains("SESSION")), "an answer of the form sets a session cookie");
            assertFalse(answer.body().contains(id) || answer.location().contains(id),
                    "the session id is in a page or an address");
            assertFalse(answer.location().toLowerCase().contains("jsessionid"), "a session id is in an address");
        }
        assertEquals(MENU, path(byF12.location()), "F12 leads to the menu for administrators");
        assertEquals(MENU, path(byF3.location()), "F3 leads to the menu for administrators");
        assertEquals("COADM01C", followed(client, byF3).program(), "the administrator is still signed on");
        assertTrue(opensTheForm(client), "the administrator no longer opens the form");
    }

    /**
     * An administrator who deletes the own record keeps the session: ADMIN001 deletes ADMIN001, the
     * session id is unchanged, the form still opens and fetches, and the menu for administrators
     * still opens. From the next sign-on the user is unknown.
     */
    @Test
    void deletingTheOwnRecordEndsNoSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String id = session(client).getValue();

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "ADMIN001")), BLANK, "User ADMIN001 has been deleted ...");
        assertDeleted("ADMIN001");
        assertEquals(id, session(client).getValue(), "session id after deleting the own record");
        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.status() == 200 && "COADM01C".equals(menu.program()), "the menu for administrators no longer opens");

        WebClient next = browser();
        Map<String, String> form = inputs(next.get(SIGN_ON));
        form.putAll(Map.of("USERID", "ADMIN001", "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response refused = followed(next, next.send("POST", SIGN_ON, WebClient.encode(form)));
        assertEquals("COSGN00C", refused.program(), "the deleted administrator is signed on again");
        assertEquals("User not found. Try again ...", shown(refused, "ERRMSG"));
    }

    /**
     * F12 and F3 answer with a transfer to the menu for administrators that names COUSR03C as the
     * program handing over, with the key pressed as the key of the task, and carries nothing of the
     * form: no user id, no name and no selection, in the address or in what it seals. The menu
     * arrives afresh. Nothing is deleted.
     */
    @Test
    @SuppressWarnings("unchecked")
    void f12AndF3TransferToTheAdminMenuAndCarryNothingOfTheForm() {
        for (String key : List.of("F12", "F3")) {
            WebClient client = browser();
            WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

            WebClient.Response left = answer(client, page, key, Map.of("USRIDIN", "USER0003"));

            assertTrue(left.isRedirect(), key + " does not transfer (status " + left.status() + ")");
            assertEquals(MENU, path(left.location()), key + " leads to the menu for administrators");
            Map<String, Object> sent = handedOver(left);
            assertNotNull(sent, "the transfer carries no hand-over: " + left.location());
            assertEquals("COADM01C", sent.get("to"), "target program");
            assertEquals("ADMIN001", sent.get("user"), "the signed-on user");
            Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
            assertEquals("COUSR03C", handover.get("fromProgram"), "program handing over");
            assertEquals(key, handover.get("key"), "key of the task");
            assertEquals("", handover.get("selected"), "no selection is handed over");
            for (String ofTheForm : List.of("USER0002", "USER0003", "AJITH", "KUMAR")) {
                assertFalse(left.location().contains(ofTheForm) || sent.toString().contains(ofTheForm),
                        "the transfer carries '" + ofTheForm + "' of the form");
            }

            WebClient.Response menu = followed(client, left);
            assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
            assertEquals("", shown(menu, "OPTION"), "the menu has nothing in OPTION");
            assertEquals("", shown(menu, "ERRMSG"), "the menu has no message");
            assertNobodyDeleted("by " + key);
        }
    }

    /**
     * Option 4 of the menu hands the form the menu as the program handing over and no selection: the
     * form arrives empty with no message, and nobody is fetched.
     */
    @Test
    @SuppressWarnings("unchecked")
    void theMenuHandsTheFormNothingButItself() {
        WebClient client = browser();

        WebClient.Response handed = takeOptionFour(client, "ADMIN001");

        Map<String, Object> sent = handedOver(handed);
        assertNotNull(sent, "the transfer carries no hand-over: " + handed.location());
        assertEquals("COUSR03C", sent.get("to"), "target program");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COADM01C", handover.get("fromProgram"), "program handing over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
        freshForm(client, handed);
        assertNobodyDeleted("on arrival");
    }

    /**
     * D on a row of the list of users transfers to the form carrying, sealed, the list as the program
     * handing over and the selected id: the form shows USER0002 AJITH KUMAR with the fetch message
     * and deletes nothing. The plain address opened afterward shows the empty form. F3 on the page
     * the selection led to transfers to the list, F12 to the menu for administrators; F5 on it
     * deletes the selected user.
     */
    @Test
    @SuppressWarnings("unchecked")
    void theListHandsTheFormTheSelectedUser() {
        WebClient client = browser();

        WebClient.Response handed = selectOnTheList(client, "ADMIN001", 8, "USER0002");

        Map<String, Object> sent = handedOver(handed);
        assertNotNull(sent, "the transfer carries no hand-over: " + handed.location());
        assertEquals("COUSR03C", sent.get("to"), "target program");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COUSR00C", handover.get("fromProgram"), "program handing over");
        assertEquals("USER0002", String.valueOf(handover.get("selected")).stripTrailing(), "the selected user");
        WebClient.Response page = formPage(client, handed, AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted("on arrival from the list");

        freshForm(client, client.get(FORM));
        WebClient.Response fromTheMenu = freshForm(client, client.get(FORM));
        assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list");
        assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu for administrators");
        assertEquals(MENU, path(press(client, fromTheMenu, "F3").location()),
                "F3 on a form opened from the menu leads to the menu");
        assertNobodyDeleted("by F3 and F12");

        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
    }

    /**
     * The address the transfer of the list leads to, asked for again, is the same arrival again,
     * as the list would hand the same id over again: USER0002 is read anew and shown as on file at
     * that moment with 'Press PF5 key to delete this user ...'; once the record has been changed,
     * with the changed names and type; once it has been deleted, as the id alone under 'User ID NOT
     * found...'; once it is on file again, as the user again. No such request deletes or changes a
     * record, however often it is made. F3 on each page it gives returns to the list, F12 leads to
     * the menu for administrators, and F5 on such a page deletes the user.
     */
    @Test
    void theAddressOfTheListsTransferAskedForAgainIsTheSameArrivalAgain() {
        WebClient client = browser();
        String arrival = address(selectOnTheList(client, "ADMIN001", 8, "USER0002"));

        for (int time = 1; time <= 3; time++) {
            WebClient.Response page = formPage(client, client.get(arrival), AJITH_KUMAR, PRESS_F5);
            assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list, arrival " + time);
            assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu, arrival " + time);
            assertNobodyDeleted("by arrival " + time + " from the same address");
        }

        Person changed = new Person("USER0002", "CHANGED", "SINCE", "PASSWORD", "A");
        Held asChanged = new Held("USER0002", "CHANGED", "SINCE", "A");
        Cousr03cConversation.rewriteUser(dir, changed);
        formPage(client, client.get(arrival), asChanged, PRESS_F5);
        WebClient.Response page = formPage(client, client.get(arrival), asChanged, PRESS_F5);
        assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list from the changed user");
        assertOnlyRewritten(changed);

        Cousr03cConversation.deleteUser(dir, "USER0002");
        formPage(client, client.get(arrival), idOnly("USER0002"), NOT_FOUND);
        page = formPage(client, client.get(arrival), idOnly("USER0002"), NOT_FOUND);
        assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list from the id not found");
        assertDeleted("USER0002");

        Cousr03cConversation.addUser(dir, Cousr03cConversation.sampleUser("USER0002"));
        page = formPage(client, client.get(arrival), AJITH_KUMAR, PRESS_F5);
        assertNobodyDeleted("by the arrival after the user was put back");

        formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED);
        assertDeleted("USER0002");
        formPage(client, client.get(arrival), idOnly("USER0002"), NOT_FOUND);
        assertDeleted("USER0002");
    }

    /**
     * Names are shown as stored, from the first of their twenty characters. The first name ' Ann'
     * and the last name ' Lead Space' keep the blank in front of them on the page of the fetch, on
     * the page of an invalid key, under 'Unable to Update User...' of an F5 for an id not on file
     * and under 'User ID can NOT be empty...', each of which shows the names the page before it
     * showed. A first and a last name of twenty characters are shown whole. No record is changed.
     */
    @Test
    void aBlankInFrontOfAStoredNameIsOnThePageAndANameOfTwentyCharactersIsShownWhole() {
        writeRecords(new Person("TESTUSR1", " Ann", " Lead Space", "PASSWORD", "x"),
                new Person("TESTUSR2", "Bartholomew-Maximus1", "Featherstonehaugh-Xy", "PASSWORD", "U"));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        Held asStored = new Held("TESTUSR1", " Ann", " Lead Space", "x");

        page = formPageExactly(client, answer(client, page, "ENTER", Map.of("USRIDIN", "TESTUSR1")), asStored, PRESS_F5);
        page = formPageExactly(client, press(client, page, "F2"), asStored, INVALID_KEY);
        page = formPageExactly(client, answer(client, page, "F5", Map.of("USRIDIN", "NOUSER01")),
                asStored.withId("NOUSER01"), UNABLE_TO_UPDATE);
        page = formPageExactly(client, press(client, page, "F9"), asStored.withId("NOUSER01"), INVALID_KEY);
        page = formPageExactly(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), asStored.withId(""),
                USER_ID_EMPTY);

        Held whole = new Held("TESTUSR2", "Bartholomew-Maximus1", "Featherstonehaugh-Xy", "U");
        page = formPageExactly(client, answer(client, page, "ENTER", Map.of("USRIDIN", "TESTUSR2")), whole, PRESS_F5);
        formPageExactly(client, press(client, page, "F2"), whole, INVALID_KEY);
        assertNobodyDeleted("by fetches and keys that delete nothing");
    }

    /** Asserts that a page of the form holds nothing of a text: not in its HTML and not in the state it carries. */
    private static void assertPageWithout(WebClient.Response page, String text) {
        String message = shown(page, "ERRMSG");
        assertFalse(page.body().contains(text), "a page carries '" + text + "': " + message);
        assertFalse(unsealedText(inputs(page).get("state")).contains(text),
                "the state of a page carries '" + text + "': " + message);
    }

    /** Asserts that a transfer holds nothing of a text: not in its answer, not in its address and not in what the address seals. */
    private static void assertTransferWithout(WebClient.Response transfer, String text, String what) {
        assertTrue(transfer.isRedirect(), what + " does not transfer (status " + transfer.status() + ")");
        assertFalse(transfer.body().contains(text), what + ": the answer carries '" + text + "'");
        assertFalse(transfer.location().contains(text), what + ": the address carries '" + text + "'");
        assertFalse(String.valueOf(handedOver(transfer)).contains(text), what + ": the hand-over carries '" + text + "'");
    }

    /**
     * The password stays out of an arrival from the list as well. With USER0002 stored under the
     * password S3CR3T!!, D on the row of that user hands the form the id and nothing else of the
     * record. The page that shows USER0002 AJITH KUMAR U with the fetch message, the same arrival
     * asked for again, the pages of an invalid key, of a refusal and of a fetch by Enter, the state
     * each of them carries, the transfer of F3 back to the list, the transfer of F12 to the menu
     * for administrators and the page of the delete hold nothing of it. No record changes before
     * F5, which deletes USER0002 alone.
     */
    @Test
    void thePasswordOfAUserSelectedOnTheListIsInNoPageNoPageStateAndNoTransfer() {
        Cousr03cConversation.rewriteUser(dir, new Person("USER0002", "AJITH", "KUMAR", "S3CR3T!!", "U"));
        recordsOnFile = DataDump.of(dir);
        WebClient client = browser();

        WebClient.Response handed = selectOnTheList(client, "ADMIN001", 8, "USER0002");

        assertTransferWithout(handed, "S3CR3T", "D on the row of USER0002");
        WebClient.Response page = formPage(client, handed, AJITH_KUMAR, PRESS_F5);
        List<WebClient.Response> pages = new ArrayList<>(List.of(page));
        pages.add(formPage(client, client.get(address(handed)), AJITH_KUMAR, PRESS_F5));
        pages.add(formPage(client, press(client, page, "F1"), AJITH_KUMAR, INVALID_KEY));
        pages.add(formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""),
                USER_ID_EMPTY));
        pages.add(formPage(client, press(client, page, "ENTER"), AJITH_KUMAR, PRESS_F5));
        WebClient.Response back = press(client, page, "F3");
        assertEquals(LIST, path(back.location()), "F3 returns to the list");
        assertTransferWithout(back, "S3CR3T", "F3 back to the list");
        WebClient.Response toTheMenu = press(client, page, "F12");
        assertEquals(MENU, path(toTheMenu.location()), "F12 leads to the menu for administrators");
        assertTransferWithout(toTheMenu, "S3CR3T", "F12 to the menu");
        assertNobodyDeleted("before F5");

        pages.add(formPage(client, press(client, page, "F5"), BLANK, USER0002_DELETED));
        for (WebClient.Response shownPage : pages) {
            assertPageWithout(shownPage, "S3CR3T");
        }
        assertDeleted("USER0002");
    }

    /**
     * An id a terminal cannot send is shown again as the field holds it, under the answer the
     * program gives any id that is not on file. Typed over the page that shows USER0002 AJITH
     * KUMAR U, a control character is held as it is and shown as a blank ('a', the bell character
     * and 'b' as 'a b'), and a character outside Latin-1 is held and shown as a question mark (two
     * such characters as '??', the euro sign and 1 as '?1'). Enter answers 'User ID NOT found...'
     * with that id and with first name, last name and type blank; F5 answers 'Unable to Update
     * User...' with that id beside AJITH, KUMAR and U as the page showed them; an invalid key shows
     * the id beside them too. On each answer the user id is the one field that can be typed into
     * and has the cursor, and nobody is deleted.
     */
    @Test
    void anIdATerminalCannotSendIsShownAgainAsTheFieldHoldsItUnderTheAnswerOfAnIdNotOnFile() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Map<String, String> shownAs = new LinkedHashMap<>();
        shownAs.put("a\u0007b", "a b");
        shownAs.put("\u65e5\u672c", "??");
        shownAs.put("\u20ac1", "?1");

        for (Map.Entry<String, String> id : shownAs.entrySet()) {
            formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", id.getKey())), idOnly(id.getValue()), NOT_FOUND);
            formPage(client, answer(client, page, "F5", Map.of("USRIDIN", id.getKey())),
                    AJITH_KUMAR.withId(id.getValue()), UNABLE_TO_UPDATE);
            formPage(client, answer(client, page, "F1", Map.of("USRIDIN", id.getKey())),
                    AJITH_KUMAR.withId(id.getValue()), INVALID_KEY);
            assertNobodyDeleted("by the id shown as '" + id.getValue() + "'");
        }
    }

    /**
     * An id with a blank in front is looked up and deleted as it stands, never shifted to the
     * left. ' USER00' typed on the empty form and Enter: the user id field holds ' USER00' from
     * its first position, first name, last name and type are empty, and the answer is 'User ID
     * NOT found...'; USER0001 to USER0005 are not looked up in its place and nobody is deleted.
     * ' LEADING' and Enter: the record stored under exactly that key is shown, the id with its
     * blank beside LEA, DING and U, under 'Press PF5 key to delete this user ...'; no record
     * changes. F5 then deletes that record and no other, empties the four fields and answers
     * 'User  has been deleted ...', the id named up to its first space, which is nothing.
     */
    @Test
    void anIdWithALeadingSpaceIsLookedUpAndDeletedWithoutShifting() {
        writeRecords(new Person(" LEADING", "LEA", "DING", "PASSWORD", "U"));
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPageExactly(client, answer(client, page, "ENTER", Map.of("USRIDIN", " USER00")), idOnly(" USER00"),
                NOT_FOUND);
        assertNobodyDeleted("by Enter with ' USER00'");

        page = formPageExactly(client, answer(client, page, "ENTER", Map.of("USRIDIN", " LEADING")),
                new Held(" LEADING", "LEA", "DING", "U"), PRESS_F5);
        assertNobodyDeleted("by Enter with ' LEADING'");

        formPageExactly(client, press(client, page, "F5"), BLANK, "User  has been deleted ...");
        assertDeleted(" LEADING");
    }
}
