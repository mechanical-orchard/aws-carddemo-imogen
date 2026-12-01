package carddemo.screens.cousr02c;

import static carddemo.screens.cousr02c.Cousr02cConversation.ENTER_USER_ID;
import static carddemo.screens.cousr02c.Cousr02cConversation.FIRST_NAME_EMPTY;
import static carddemo.screens.cousr02c.Cousr02cConversation.INVALID_KEY;
import static carddemo.screens.cousr02c.Cousr02cConversation.LAST_NAME_EMPTY;
import static carddemo.screens.cousr02c.Cousr02cConversation.NOTHING_MODIFIED;
import static carddemo.screens.cousr02c.Cousr02cConversation.NOT_FOUND;
import static carddemo.screens.cousr02c.Cousr02cConversation.PASSWORD_EMPTY;
import static carddemo.screens.cousr02c.Cousr02cConversation.PRESS_F5;
import static carddemo.screens.cousr02c.Cousr02cConversation.PROTECTED_FIELDS;
import static carddemo.screens.cousr02c.Cousr02cConversation.SAMPLE_USERS;
import static carddemo.screens.cousr02c.Cousr02cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.cousr02c.Cousr02cConversation.TYPED_FIELDS;
import static carddemo.screens.cousr02c.Cousr02cConversation.UNABLE_TO_LOOKUP;
import static carddemo.screens.cousr02c.Cousr02cConversation.UNABLE_TO_UPDATE;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER0002;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER0002_UPDATED;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER0003;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER0003_UPDATED;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER_ID_EMPTY;
import static carddemo.screens.cousr02c.Cousr02cConversation.USER_TYPE_EMPTY;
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
import carddemo.screens.cousr02c.Cousr02cConversation.Person;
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
 * What the form that updates a user (COUSR02C) must do as a web page and a terminal never
 * shows: which requests reach it at all, what a page must bring back to be received, which
 * request saves and which never does, two pages of the form in one session, a field emptied
 * after the page showed content in it, values sent for the protected fields, the password that
 * is fetched into the dark field and written into no page, the session no answer changes, the
 * cursor and the kind of each message, and what is made of input a browser can send and a
 * terminal cannot. Expected texts and states are those of the COBOL program, of map COUSR2A and
 * of the record layout CSUSR01Y.
 */
class Cousr02cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String MENU = ScreenCatalog.get().url("COADM01C");
    private static final String LIST = ScreenCatalog.get().url("COUSR00C");
    private static final String FORM = ScreenCatalog.get().url("COUSR02C");

    /** A user whose stored type is neither that of an administrator nor that of a regular user. */
    private static final Person OTHER_TYPE = new Person("TYPEX001", "Xavier", "Other", "PASSWORD", "X");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cousr02c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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
        Cousr02cConversation.records(data, users);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Asserts that no record of any data file has changed since the fixture wrote them. */
    private static void assertNothingSaved(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
    }

    private static String keyOf(String userId) {
        return HexFormat.of().formatHex(Cousr02cConversation.padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1));
    }

    /**
     * Asserts that the data files are those of the fixture but for the records of these users,
     * each of which is byte for byte as given: the id, the two names, the password and the
     * type at their full lengths and 23 spaces behind them.
     */
    private static void assertOnlyRewritten(Person... people) {
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        recordsOnFile.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        List<String> ids = new ArrayList<>();
        for (Person person : people) {
            ids.add(person.id());
            assertNotNull(
                    expected.get("USRSEC").put(keyOf(person.id()), HexFormat.of().formatHex(Cousr02cConversation.user(person))),
                    person.id() + " was not in the fixture");
        }
        assertEquals(expected, DataDump.of(dir), "the data files with the records of " + ids + " rewritten");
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

    /** What the input of the password field carries as its value: nothing, or the mark that stands for content. */
    private static String passwordInput(WebClient.Response page) {
        String value = attribute(tag(page, "PASSWD"), "value");
        return value == null ? "" : value;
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
            page = client.get(address(page));
        }
        return page;
    }

    /**
     * What the running application sealed, read back with the application's own seal. A browser
     * cannot read it; the test does, to see what a transfer really carries.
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

    /** The hand-over proper of a transfer: the calling program, the key, the selection and the position of a list. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> handoverOf(WebClient.Response transfer, String target) {
        Map<String, Object> sent = handedOver(transfer);
        assertNotNull(sent, "the transfer carries no hand-over: " + transfer.location());
        assertEquals(target, sent.get("to"), "target program");
        return (Map<String, Object>) sent.get("handover");
    }

    // ------------------------------------------------------------------ the form as a page

    /**
     * What a page of the form is expected to hold in its five fields.
     *
     * @param userId what USRIDIN shows from its first position, empty for nothing
     * @param firstName what FNAME shows
     * @param lastName what LNAME shows
     * @param userType what USRTYPE shows
     * @param password whether the dark field holds something: a fetched or a typed password
     */
    private record Held(String userId, String firstName, String lastName, String userType, boolean password) {

        Held withId(String id) {
            return new Held(id, firstName, lastName, userType, password);
        }

        Held withFirstName(String name) {
            return new Held(userId, name, lastName, userType, password);
        }

        Held withLastName(String name) {
            return new Held(userId, firstName, name, userType, password);
        }

        Held withType(String type) {
            return new Held(userId, firstName, lastName, type, password);
        }

        Held withoutPassword() {
            return new Held(userId, firstName, lastName, userType, false);
        }
    }

    /** The form with nothing in its fields. */
    private static final Held BLANK = new Held("", "", "", "", false);

    private static final Held AJITH_KUMAR = new Held("USER0002", "AJITH", "KUMAR", "U", true);
    private static final Held ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");
    private static final Held LAURITZ_ALME = new Held("USER0003", "LAURITZ", "ALME", "U", true);

    /** A user id with nothing in the four other fields. */
    private static Held idOnly(String userId) {
        return new Held(userId, "", "", "", false);
    }

    private static boolean isSuccess(String message) {
        return message.startsWith("User ") && message.endsWith(" has been updated ...");
    }

    /**
     * The kind of a message by the color the program sends it in: 'Press PF5 key to save your
     * updates ...' in the neutral color (DFHNEUTR, READ-USER-SEC-FILE), 'User ... has been
     * updated ...' in green (DFHGREEN, UPDATE-USER-SEC-FILE), every other message in the red of
     * the map or the red UPDATE-USER-INFO moves; an empty message line has no kind.
     */
    private static String kindOf(String message) {
        if (message.isEmpty()) {
            return null;
        }
        if (message.equals(PRESS_F5)) {
            return "info";
        }
        return isSuccess(message) ? "success" : "error";
    }

    /**
     * The field the cursor is in under a message: the field a refusal of F5 names; the first
     * name after a save and after 'Please modify to update ...' (UPDATE-USER-INFO moves -1 to
     * FNAMEL once the five checks pass); the user id in every other answer, 'Unable to Update
     * User...' after a read that found nothing among them (USRIDINL and FNAMEL are both -1 and
     * the user id comes first in the map).
     */
    private static String cursorOf(String message) {
        if (message.equals(FIRST_NAME_EMPTY) || message.equals(NOTHING_MODIFIED) || isSuccess(message)) {
            return "FNAME";
        }
        if (message.equals(LAST_NAME_EMPTY)) {
            return "LNAME";
        }
        if (message.equals(PASSWORD_EMPTY)) {
            return "PASSWD";
        }
        return message.equals(USER_TYPE_EMPTY) ? "USRTYPE" : "USRIDIN";
    }

    /**
     * The page of the form an answer leads to, as every send of the form looks: CU02 and
     * COUSR02C in the header, the titles, date and time, what the four visible fields show,
     * whether the dark field holds something, and the whole message, of the kind its color
     * gives it, with the cursor where the program puts it. Fails when the answer is another
     * page.
     */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Held held, String message) {
        return formPage(client, answer, held, message, kindOf(message), cursorOf(message));
    }

    /** {@link #formPage(WebClient, WebClient.Response, Held, String)} for a message sent in another color or with the cursor elsewhere than usual. */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Held held, String message,
            String kind, String cursor) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COUSR02C", page.program(), "the form is shown");
        assertEquals("CU02", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals("01/15/24", shown(page, "CURDATE"));
        assertEquals("08:30:00", shown(page, "CURTIME"));
        assertEquals(held.userId(), shown(page, "USRIDIN"), "what USRIDIN shows");
        assertEquals(held.firstName(), shown(page, "FNAME"), "what FNAME shows");
        assertEquals(held.lastName(), shown(page, "LNAME"), "what LNAME shows");
        assertEquals(held.userType(), shown(page, "USRTYPE"), "what USRTYPE shows");
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, held.password(), message, kind, cursor);
        return page;
    }

    /**
     * The state of a page of the form, which is that of map COUSR2A in every answer: each of
     * the twelve fields on the page once; the user id, the two names, the password and the type
     * inputs that can be typed into, the password the one that hides its content; the six
     * header fields and the message line protected and shown. The password input carries no
     * content: nothing when the field holds nothing, else a mark longer than the field. Exactly
     * one input has the cursor. No field is marked in error: the program moves no attribute of
     * a field.
     */
    private static void assertPageState(WebClient.Response page, boolean passwordHeld, String message, String kind,
            String cursor) {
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
            assertFalse(has(input, "hidden"), state + ": " + field + " is not on the page");
            assertEquals(field.equals("PASSWD") ? "password" : "text", attribute(input, "type"), state + ": type of " + field);
            assertEquals(field.equals(cursor), has(input, "autofocus"), state + ": the cursor in " + field);
        }
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(has(shownAs, "hidden"), state + ": " + field + " is hidden");
        }
        assertEquals(1, Pattern.compile("type=\"password\"").matcher(page.body()).results().count(),
                state + ": the password is the one field that hides what it holds");
        String mark = passwordInput(page);
        if (passwordHeld) {
            assertTrue(mark.length() > 8, state + ": a password field that holds something carries no mark: '" + mark + "'");
        } else {
            assertEquals("", mark, state + ": a password field that holds nothing carries a value");
        }
        assertFalse(page.body().contains("aria-invalid"), state + ": something on the page is marked in error");
        assertEquals(kind, attribute(tag(page, "ERRMSG"), "data-message-kind"), state + ": kind of the message");
    }

    /** The form as an arrival shows it: nothing in its fields, no message, the cursor in the user id. */
    private static WebClient.Response freshForm(WebClient client, WebClient.Response answer) {
        return formPage(client, answer, BLANK, "");
    }

    // ------------------------------------------------------------------ what a browser sends

    /** Signs a user on at the sign-on screen; the answer is the transfer to the user's menu, not followed. */
    private static WebClient.Response signOn(WebClient client, String userId, String password) {
        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("USERID", userId, "PASSWD", password, "key", "ENTER"));
        WebClient.Response taken = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(taken.isRedirect(), "the sign-on screen did not take " + userId + " on (status " + taken.status() + ")");
        return taken;
    }

    private static WebClient.Response signOn(WebClient client, String userId) {
        return signOn(client, userId, "PASSWORD");
    }

    /** Signs an administrator on; the menu for administrators as it arrives. */
    private static WebClient.Response arriveOnTheMenu(WebClient client, String userId) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(MENU, path(taken.location()), userId + " is sent to the menu for administrators");
        WebClient.Response menu = followed(client, taken);
        assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
        return menu;
    }

    /** Signs an administrator on and takes option 3 of the menu; the answer is the transfer to the form, not followed. */
    private static WebClient.Response takeOptionThree(WebClient client, String userId) {
        Map<String, String> form = inputs(arriveOnTheMenu(client, userId));
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "option 3 does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
    }

    /** Signs an administrator on and walks to the form by option 3 of the menu: the form as it arrives. */
    private static WebClient.Response arriveOnTheForm(WebClient client, String userId) {
        return freshForm(client, takeOptionThree(client, userId));
    }

    /** {@link #arriveOnTheForm}, then USER0002 typed and Enter: the form showing AJITH KUMAR with the fetch message. */
    private static WebClient.Response arriveAndFetchUser0002(WebClient client, String userId) {
        WebClient.Response page = arriveOnTheForm(client, userId);
        return formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
    }

    /**
     * Signs an administrator on, opens the list of users and sends U in the selection field of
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
        form.putAll(Map.of(Cousr02cConversation.sel(row), "U", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", LIST, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "U on a row does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
    }

    /**
     * Sends a page of the form back as a browser does: every input as the page shows it, the
     * password input with its mark or empty as the page carries it, what was typed over them,
     * the page's state and the key (none when {@code key} is null). The answer is returned as it
     * comes, a redirect not followed.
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

    /** Sends a page back without some of its fields, as a request that leaves them out. */
    private static WebClient.Response answerWithout(WebClient client, WebClient.Response page, String key,
            String... missing) {
        Map<String, String> form = inputs(page);
        for (String field : missing) {
            form.remove(field);
        }
        form.put("key", key);
        return client.send("POST", FORM, WebClient.encode(form));
    }

    private static boolean sentToSignOn(WebClient.Response answer) {
        return answer.isRedirect() && SIGN_ON.equals(path(answer.location()));
    }

    private static boolean opensTheForm(WebClient client) {
        WebClient.Response page = client.get(FORM);
        return page.status() == 200 && "COUSR02C".equals(page.program());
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
        for (String text : List.of("MARGARET", "GOLD", "AJITH")) {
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

    /** A complete save as a request names it: USER0002 with a new first name, the other fields of the record, and F5. */
    private static final Map<String, String> A_SAVE = Map.of(
            "USRIDIN", "USER0002", "FNAME", "HACKED", "LNAME", "KUMAR", "PASSWD", "NEWPASS1", "USRTYPE", "A", "key", "F5");

    // ------------------------------------------------------------------ which requests reach the form

    /**
     * The form needs a signed-on session, whatever the method: a request with no session by GET,
     * POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen and saves nothing
     * although it carries USER0002, four changed fields and F5. The administrator who then signs
     * on arrives on the menu, not on the form.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOnAndNothingIsSaved() {
        String sent = WebClient.encode(A_SAVE);
        for (String method : METHODS) {
            WebClient client = browser();

            WebClient.Response answer = sendBy(client, method, sent);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertFalse(answer.body().contains("AJITH"), method + ": the answer shows the user asked for");
            assertNothingSaved("after " + method + " with no session");
            assertFalse(opensTheForm(client), method + " opened the form");
            assertEquals(MENU, path(signOn(client, "ADMIN001").location()), "the administrator arrives on the menu");
        }
    }

    /**
     * Asked for with no session, the form hands its start to the sign-on program, which answers
     * the key of the request: a page opened by its address and Enter end on 'Please enter User
     * ID ...'; F4, F5, F12, F1, Clear, PA1 and PA2 on the sign-on screen's 'Invalid key pressed.
     * Please see below...'. The form is never shown, F5 saves nothing although the request names
     * USER0002 and four values, and no name of a user is in the answer.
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

            WebClient withFields = browser();
            assertSignOnScreen(withFields,
                    withFields.send("POST", FORM, WebClient.encode(with(A_SAVE, "key", expected.getKey()))),
                    expected.getValue(), expected.getKey() + " and five fields with no session");
        }
        assertNothingSaved("after keys sent with no session");
    }

    /**
     * F3 sent to the form with no session saves nothing and goes back to no menu: the sign-on
     * program answers the key with the sign-off text on an otherwise empty page, no sign-on
     * screen and no form, and nobody is signed on afterward.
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

        WebClient withFields = browser();
        assertTrue(sentToSignOn(withFields.send("POST", FORM, WebClient.encode(with(A_SAVE, "key", "F3")))),
                "F3 with five fields and no session is not handed to the sign-on program");
        assertNothingSaved("after F3 with no session");
    }

    /**
     * A session nobody signed on in is no signed-on session: having opened the sign-on screen
     * does not open the form, and a save posted from it writes nothing. Once an administrator
     * has signed on in it, the form opens.
     */
    @Test
    void aSessionNobodySignedOnInDoesNotOpenTheForm() {
        WebClient client = browser();
        client.get(SIGN_ON);

        assertSignOnScreen(client, client.get(FORM), ENTER_USER_ID, "GET in a session nobody signed on in");
        assertSignOnScreen(client, client.send("POST", FORM, WebClient.encode(A_SAVE)), INVALID_KEY,
                "F5 in a session nobody signed on in");
        assertNothingSaved("from a session nobody signed on in");

        arriveOnTheForm(client, "ADMIN001");
        assertTrue(opensTheForm(client), "a signed-on administrator does not open the form");
    }

    /**
     * A session that was ended no longer reaches the form: after F3 on the menu for
     * administrators the old cookie is sent to the sign-on screen, and a page of the form kept
     * from that session, showing USER0002, saves nothing when it is sent back with a new first
     * name and F5.
     */
    @Test
    void anEndedSessionDoesNotReachTheForm() {
        WebClient client = browser();
        WebClient.Response kept = arriveAndFetchUser0002(client, "ADMIN001");
        Map.Entry<String, String> cookie = session(client);
        assertNotNull(cookie, "a signed-on administrator has a session");
        WebClient.Response menu = followed(client, press(client, kept, "F12"));
        assertEquals("COADM01C", menu.program(), "F12 leads to the menu for administrators");
        Map<String, String> leave = inputs(menu);
        leave.put("key", "F3");
        assertTrue(sentToSignOn(client.send("POST", MENU, WebClient.encode(leave))), "F3 on the menu leaves for sign-on");

        WebClient old = browserWith(cookie);
        assertTrue(sentToSignOn(old.get(FORM)), "the ended session still opens the form");
        assertTrue(sentToSignOn(answer(old, kept, "F5", Map.of("FNAME", "ARJUN"))),
                "a page of the ended session is still received");
        assertTrue(sentToSignOn(answer(old, kept, "F3", Map.of("FNAME", "ARJUN"))),
                "a page of the ended session is still received with F3");
        assertNothingSaved("from an ended session");
    }

    /**
     * The form is for administrators only, whatever the method: a regular user's session that
     * asks for it by GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the main menu,
     * where the sign-on program puts such a user. Nothing of the form runs: a save that names
     * the user's own record with type A changes no record, so a regular user cannot become an
     * administrator or set a password, and ADMIN001 with Enter shows nothing of that user.
     */
    @Test
    void aRegularUsersSessionIsSentToTheMainMenuByEveryMethod() {
        List<String> requests = List.of(
                WebClient.encode(with(A_SAVE, "USRIDIN", "USER0001")),
                WebClient.encode(with(A_SAVE, "USRIDIN", "USER0001", "key", "F3")),
                WebClient.encode(Map.of("USRIDIN", "ADMIN001", "key", "ENTER")));
        for (String sent : requests) {
            for (String method : METHODS) {
                WebClient client = browser();
                assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

                WebClient.Response answer = sendBy(client, method, sent);

                assertSentToTheMainMenu(client, answer, method + " by a regular user");
                assertFalse(opensTheForm(client), method + ": a regular user opened the form");
                assertNothingSaved("after " + method + " by a regular user");
            }
        }
    }

    /**
     * A user whose stored type is neither A nor U is refused like a regular user: sent to the
     * main menu, no form, nothing saved.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedLikeARegularUser() {
        WebClient client = browser();
        assertEquals(MAIN_MENU, path(signOn(client, "TYPEX001").location()), "a user of type X is sent to the main menu");

        assertSentToTheMainMenu(client, client.get(FORM), "GET by a user of type X");
        assertSentToTheMainMenu(client, client.send("POST", FORM, WebClient.encode(with(A_SAVE, "USRIDIN", "TYPEX001"))),
                "F5 by a user of type X");
        assertNothingSaved("by a user of type X");
    }

    /**
     * The session without a user id that Account View starts when it is used with nobody signed
     * on belongs to a regular user: the form asked for from it leads to the main menu and saves
     * nothing.
     */
    @Test
    void theSessionWithoutAUserIdIsRefusedLikeARegularUser() {
        WebClient client = browser();
        WebClient.Response handed = client.send("POST", ScreenCatalog.get().url("COACTVWC"), "key=F3");
        assertTrue(handed.isRedirect() && MAIN_MENU.equals(path(handed.location())),
                "Account View started with F3 does not hand over to the main menu (status " + handed.status() + ")");
        followed(client, handed);

        assertSentToTheMainMenu(client, client.get(FORM), "GET with no user id");
        assertSentToTheMainMenu(client, client.send("POST", FORM, WebClient.encode(A_SAVE)), "F5 with no user id");
        assertNothingSaved("by the session without a user id");
    }

    /**
     * A page of the form kept from an administrator's session saves nothing once a regular user
     * has signed on in the same browser: showing USER0002 and sent back with a new first name
     * and F5, with Enter or with F3, it leads to the main menu, and the regular user stays
     * signed on.
     */
    @Test
    void aPageKeptFromAnAdministratorIsRefusedOnceARegularUserHasSignedOn() {
        WebClient client = browser();
        WebClient.Response kept = arriveAndFetchUser0002(client, "ADMIN001");
        assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "a regular user is sent to the main menu");

        assertSentToTheMainMenu(client, answer(client, kept, "F5", Map.of("FNAME", "ARJUN")), "the kept page with F5");
        assertSentToTheMainMenu(client, press(client, kept, "ENTER"), "the kept page with Enter");
        assertSentToTheMainMenu(client, answer(client, kept, "F3", Map.of("FNAME", "ARJUN")), "the kept page with F3");
        assertFalse(opensTheForm(client), "the regular user opened the form");
        assertNothingSaved("by a page kept from an administrator");
    }

    /**
     * An administrator saved as a regular user is refused the form from the next sign-on, and
     * keeps it until then: ADMIN002 saved with type U still opens the form in the session that
     * is running; signed on anew, ADMIN002 is sent to the main menu and from the form's address
     * to the main menu again.
     */
    @Test
    void anAdministratorSavedAsUserIsRefusedTheFormFromTheNextSignOn() {
        WebClient own = browser();
        WebClient.Response page = arriveOnTheForm(own, "ADMIN002");
        Held russell = new Held("ADMIN002", "RUSSELL", "RUSSELL", "A", true);
        page = formPage(own, answer(own, page, "ENTER", Map.of("USRIDIN", "ADMIN002")), russell, PRESS_F5);

        formPage(own, answer(own, page, "F5", Map.of("USRTYPE", "U")), russell.withType("U"),
                "User ADMIN002 has been updated ...");
        assertOnlyRewritten(new Person("ADMIN002", "RUSSELL", "RUSSELL", "PASSWORD", "U"));
        assertTrue(opensTheForm(own), "the running session of the administrator lost the form");

        WebClient next = browser();
        assertEquals(MAIN_MENU, path(signOn(next, "ADMIN002").location()), "signed on anew, the user is sent to the main menu");
        assertSentToTheMainMenu(next, next.get(FORM), "the form asked for after the next sign-on");
    }

    // ------------------------------------------------------------------ arriving and coming back

    /**
     * An administrator's session that opens the form by its address arrives anew: the empty
     * form with no message, nobody fetched, nothing saved. Fields and F5 given as parameters of
     * the address fetch nobody and save nothing. A reload after a fetch shows neither the user
     * nor the message; a reload after a refusal neither; and a reload after a save shows the
     * empty form and saves nothing again.
     */
    @Test
    void openingTheFormByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        freshForm(client, client.get(FORM));
        WebClient.Response withParameters = client.get(FORM + "?" + WebClient.encode(A_SAVE));
        assertEquals(200, withParameters.status(), "parameters in the address");
        freshForm(client, withParameters);
        freshForm(client, client.get(FORM + "?USRIDIN=USER0002&key=ENTER"));
        assertNothingSaved("when the form was opened by its address");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        freshForm(client, client.get(FORM));

        formPage(client, answer(client, page, "F5", Map.of("LNAME", "")), AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        freshForm(client, client.get(FORM));
        assertNothingSaved("by reloads");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        freshForm(client, client.get(FORM));
        freshForm(client, client.get(FORM + "?USRIDIN=USER0003&FNAME=X&key=F5"));
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * F3 on a form opened by its address in an administrator's session leads to the menu for
     * administrators, the menu such a session comes from: no calling program is named, and the
     * program then names COADM01C. F3 saves on its way out as always: ARJUN typed beside a
     * fetched USER0002 is written.
     */
    @Test
    void f3OnAFormOpenedByItsAddressLeadsToTheAdminMenu() {
        WebClient client = browser();
        arriveOnTheMenu(client, "ADMIN001");
        WebClient.Response page = freshForm(client, client.get(FORM));

        WebClient.Response left = press(client, page, "F3");
        assertTrue(left.isRedirect(), "F3 does not transfer (status " + left.status() + ")");
        assertEquals(MENU, path(left.location()), "F3 leads to the menu for administrators");
        assertEquals("COADM01C", followed(client, left).program(), "the menu for administrators is shown");
        assertNothingSaved("by F3 on an empty form opened by its address");

        page = formPage(client, answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("USRIDIN", "USER0002")),
                AJITH_KUMAR, PRESS_F5);
        left = answer(client, page, "F3", Map.of("FNAME", "ARJUN"));
        assertEquals(MENU, path(left.location()), "F3 after a fetch leads to the menu for administrators");
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * A request that brings back no page of the form is an arrival, whatever it carries: with no
     * page state, with an empty or altered state, or with the state of another screen's page.
     * Five fields with F5 save nothing, with F3 save nothing and do not leave, with Enter fetch
     * nobody, and F1 gets no invalid-key message; each time the empty form is shown.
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
                Map<String, String> form = with(A_SAVE, "key", key);
                if (state.getValue() != null) {
                    form.put("state", state.getValue());
                }

                WebClient.Response answer = client.send("POST", FORM, WebClient.encode(form));

                freshForm(client, answer);
                assertNothingSaved("by " + key + " with " + state.getKey());
                assertTrue(opensTheForm(client), key + " with " + state.getKey() + " ended the session");
            }
        }
    }

    /**
     * An address written by hand selects nobody: parameters named like the selection of the
     * list or like the id field, and a hand-over that was not made by the application, each
     * give the empty form with nobody fetched.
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
        assertNothingSaved("by addresses written by hand");
    }

    // ------------------------------------------------------------------ which request saves, and to whom

    /**
     * Only F5 and F3 on a page of the form save. The HTTP methods PUT, PATCH, DELETE, HEAD,
     * OPTIONS and GET sent by an administrator with the fields of a save, F5 and the state of a
     * page that shows USER0002 change no record and give no server error. A page sent back with
     * a new first name and Enter, F4, F12 or an invalid key saves nothing. Then F5 on that page
     * saves the new first name to USER0002 and to nobody else.
     */
    @Test
    void onlyF5AndF3OnAPageOfTheFormSave() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        String sent = WebClient.encode(with(inputs(page), "FNAME", "ARJUN", "key", "F5"));

        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS", "GET")) {
            WebClient.Response answer = sendBy(client, method, sent);
            assertTrue(answer.status() < 500, method + " is answered with a server error (" + answer.status() + ")");
            assertFalse(answer.body().contains("has been updated"), method + " is answered as a save");
            assertNothingSaved("after " + method + " with a new first name and F5");
        }
        for (String key : List.of("ENTER", "F4", "F1", "F17", "F12")) {
            WebClient.Response answer = answer(client, page, key, Map.of("FNAME", "ARJUN"));
            assertTrue(answer.status() < 500, key + " is answered with a server error");
            assertNothingSaved("after " + key + " with a new first name");
        }
        assertTrue(opensTheForm(client), "the administrator is no longer signed on");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * The record a save writes is the one whose id the request carries in USRIDIN, as a terminal
     * user may type another id over the fetched one: the page that shows USER0002, sent back
     * with USER0003, ARJUN and F5, answers 'User USER0003 has been updated ...'; USER0003 holds
     * ARJUN and KUMAR with its password and type, both equal to what the page held, and
     * USER0002 is unchanged. One F5 writes exactly one record. F5 needs no fetch at all: five
     * fields sent on the page as it arrived are saved to the user they name.
     */
    @Test
    void theIdSentWithF5DecidesWhichRecordIsWritten() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response page =
                formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "USER0003", "FNAME", "ARJUN")),
                ARJUN_KUMAR.withId("USER0003"), USER0003_UPDATED);
        assertOnlyRewritten(new Person("USER0003", "ARJUN", "KUMAR", "PASSWORD", "U"));

        formPage(client,
                answer(client, arrived, "F5",
                        Map.of("USRIDIN", "USER0004", "FNAME", "AVA", "LNAME", "MAZZI", "PASSWD", "PASSWORD", "USRTYPE", "U")),
                new Held("USER0004", "AVA", "MAZZI", "U", true), "User USER0004 has been updated ...");
        assertOnlyRewritten(new Person("USER0003", "ARJUN", "KUMAR", "PASSWORD", "U"),
                new Person("USER0004", "AVA", "MAZZI", "PASSWORD", "U"));
    }

    /**
     * Two pages of the form in one session are independent: the first fetches USER0002, the
     * second then fetches USER0003; ARJUN and F5 on the first rewrite USER0002 and leave
     * USER0003 byte for byte; ALMEN and F5 on the second rewrite USER0003, whose first name is
     * still LAURITZ. A password typed on the first page and kept across an invalid key is the
     * one its save stores, whatever the second page fetched meanwhile.
     */
    @Test
    void twoPagesOfTheFormInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = arriveAndFetchUser0002(client, "ADMIN001");
        WebClient.Response second = formPage(client,
                answer(client, freshForm(client, client.get(FORM)), "ENTER", Map.of("USRIDIN", "USER0003")),
                LAURITZ_ALME, PRESS_F5);

        first = formPage(client, answer(client, first, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));

        second = formPage(client, answer(client, second, "F5", Map.of("LNAME", "ALMEN")), LAURITZ_ALME.withLastName("ALMEN"),
                USER0003_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"), USER0003.withLastName("ALMEN"));

        first = formPage(client, answer(client, first, "F6", Map.of("PASSWD", "TYPED001")), ARJUN_KUMAR, INVALID_KEY);
        formPage(client, answer(client, second, "ENTER", Map.of("USRIDIN", "ADMIN003")),
                new Held("ADMIN003", "RAYMOND", "WHITMORE", "A", true), PRESS_F5);
        formPage(client, press(client, first, "F5"), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN").withPassword("TYPED001"), USER0003.withLastName("ALMEN"));
    }

    /**
     * Each page returns to the program it was called from: with one page reached from the list
     * and one from the menu in the same session, F3 on the first transfers to the list and F3
     * on the second to the menu for administrators, in either order.
     */
    @Test
    void twoPagesReachedFromTheListAndFromTheMenuEachReturnToTheirCaller() {
        WebClient client = browser();
        WebClient.Response fromTheList = formPage(client, selectOnTheList(client, "ADMIN001", 8, "USER0002"), AJITH_KUMAR,
                PRESS_F5);
        WebClient.Response fromTheMenu = freshForm(client, client.get(FORM));

        assertEquals(MENU, path(press(client, fromTheMenu, "F3").location()), "F3 on the page reached from the menu");
        assertEquals(LIST, path(press(client, fromTheList, "F3").location()), "F3 on the page reached from the list");
        assertEquals(MENU, path(press(client, fromTheMenu, "F3").location()), "F3 on the page reached from the menu, again");
        assertEquals(MENU, path(press(client, fromTheList, "F12").location()), "F12 on the page reached from the list");
        assertNothingSaved("by F3 and F12 with nothing changed");
    }

    /**
     * A fetched user is not reserved for the administrator who fetched it: ADMIN001 and
     * ADMIN002, each in a session of their own, both show USER0002; ADMIN002 saves KUMARAN at
     * once, and ADMIN001's save of ARJUN is neither refused nor kept waiting. It is carried out
     * on the record as it is then: the last name goes back to KUMAR, which ADMIN001's page still
     * showed.
     */
    @Test
    void twoAdministratorsSaveTheSameUserAndNeitherIsRefused() {
        WebClient one = browser();
        WebClient two = browser();
        WebClient.Response pageOfOne = arriveAndFetchUser0002(one, "ADMIN001");
        WebClient.Response pageOfTwo = arriveAndFetchUser0002(two, "ADMIN002");

        formPage(two, answer(two, pageOfTwo, "F5", Map.of("LNAME", "KUMARAN")), AJITH_KUMAR.withLastName("KUMARAN"),
                USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withLastName("KUMARAN"));

        formPage(one, answer(one, pageOfOne, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * A save sent twice writes once: the request that saved ARJUN, sent again unchanged from the
     * page that was fetched, is carried out against the record as it is now, finds nothing to
     * change and answers 'Please modify to update ...'.
     */
    @Test
    void aSaveSentTwiceWritesOnce() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, NOTHING_MODIFIED);
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, NOTHING_MODIFIED);

        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    // ------------------------------------------------------------------ a field emptied after the page showed content in it

    /**
     * A user id emptied after the page showed one is no user id for Enter: the page that shows
     * USER0002, sent back with the field empty, is refused with 'User ID can NOT be empty...',
     * the id empty and AJITH, KUMAR and U as the page showed them, the fetched password still
     * held; USER0002 is not fetched again. After 'User ID NOT found...' with NOUSER01 shown, the
     * emptied id is refused the same way over four blank fields.
     */
    @Test
    void aUserIdEmptiedAfterThePageShowedOneIsNoUserIdForEnter() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        WebClient.Response refused =
                formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "")), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        formPage(client, press(client, refused, "ENTER"), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        formPage(client, answerWithout(client, page, "ENTER", "USRIDIN"), AJITH_KUMAR.withId(""), USER_ID_EMPTY);

        WebClient.Response notFound =
                formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), NOT_FOUND);
        formPage(client, answer(client, notFound, "ENTER", Map.of("USRIDIN", "")), BLANK, USER_ID_EMPTY);
        assertNothingSaved("by Enter with the user id emptied");
    }

    /**
     * A user id emptied after the page showed one is no user id for F5: the page that shows
     * USER0002, sent back with ARJUN, the id empty and F5, is refused with 'User ID can NOT be
     * empty...', ARJUN kept, and the user the page showed is not written. The same when the
     * request carries no USRIDIN at all.
     */
    @Test
    void aUserIdEmptiedAfterThePageShowedOneIsNoUserIdForF5() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("USRIDIN", "", "FNAME", "ARJUN")), ARJUN_KUMAR.withId(""),
                USER_ID_EMPTY);
        formPage(client, answerWithout(client, page, "F5", "USRIDIN"), AJITH_KUMAR.withId(""), USER_ID_EMPTY);
        assertTrue(answer(client, page, "F3", Map.of("USRIDIN", "", "FNAME", "ARJUN")).isRedirect(), "F3 does not leave");
        assertNothingSaved("by a save with the user id emptied");
    }

    /**
     * A first name emptied after the page showed one is refused: the page that shows AJITH,
     * sent back with the field empty and F5, answers 'First Name can NOT be empty...' with the
     * field empty, not AJITH again, KUMAR and U as shown; the record is unchanged.
     */
    @Test
    void aFirstNameEmptiedAfterThePageShowedOneIsRefused() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "")), AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        formPage(client, answerWithout(client, page, "F5", "FNAME"), AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);
        assertNothingSaved("by a save with the first name emptied");
    }

    /**
     * A last name emptied after the page showed one is refused: 'Last Name can NOT be empty...'
     * with the field empty, not KUMAR again; ARJUN, sent with it, is kept on the page and not
     * saved.
     */
    @Test
    void aLastNameEmptiedAfterThePageShowedOneIsRefused() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN", "LNAME", "")), ARJUN_KUMAR.withLastName(""),
                LAST_NAME_EMPTY);
        formPage(client, answerWithout(client, page, "F5", "LNAME"), AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        assertNothingSaved("by a save with the last name emptied");
    }

    /**
     * A password emptied after the fetch put the record's password in the dark field is
     * refused: the page of USER0002, sent back with the password input empty and F5, answers
     * 'Password can NOT be empty...', and the field holds nothing afterward. An emptied
     * password is not "keep the old one": that is said by leaving the field untouched, which is
     * the input sent with its mark or not sent at all; either saves ARJUN with the password on
     * file unchanged.
     */
    @Test
    void aPasswordEmptiedAfterTheFetchIsRefusedAndAnUntouchedOneIsKept() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        WebClient.Response refused = formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN", "PASSWD", "")),
                ARJUN_KUMAR.withoutPassword(), PASSWORD_EMPTY);
        formPage(client, press(client, refused, "F5"), ARJUN_KUMAR.withoutPassword(), PASSWORD_EMPTY);
        assertNothingSaved("by a save with the password emptied");

        Map<String, String> withoutTheInput = with(inputs(page), "FNAME", "ARJUN", "key", "F5");
        withoutTheInput.remove("PASSWD");
        formPage(client, client.send("POST", FORM, WebClient.encode(withoutTheInput)), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));

        formPage(client, answer(client, page, "F5", Map.of("LNAME", "KUMARAN")), AJITH_KUMAR.withLastName("KUMARAN"),
                USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withLastName("KUMARAN"));
    }

    /**
     * A user type emptied after the page showed one is refused: 'User Type can NOT be empty...'
     * with the field empty, not U again; the record is unchanged.
     */
    @Test
    void aUserTypeEmptiedAfterThePageShowedOneIsRefused() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN", "USRTYPE", "")), ARJUN_KUMAR.withType(""),
                USER_TYPE_EMPTY);
        formPage(client, answerWithout(client, page, "F5", "USRTYPE"), AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);
        assertNothingSaved("by a save with the user type emptied");
    }

    /**
     * A field a request leaves out is a field holding nothing, and the first of them in the
     * order of the checks decides: with all five missing Enter and F5 ask for the user id; with
     * only the id sent, F5 asks for the first name; then for the last name, the password and
     * the type as each earlier field is added. Nothing is saved.
     */
    @Test
    void aFieldARequestLeavesOutHoldsNothing() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String state = inputs(page).get("state");
        Map<String, String> sent = new LinkedHashMap<>();
        sent.put("state", state);

        sent.put("key", "ENTER");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), BLANK, USER_ID_EMPTY);
        sent.put("key", "F5");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), BLANK, USER_ID_EMPTY);
        sent.put("USRIDIN", "USER0002");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), idOnly("USER0002"), FIRST_NAME_EMPTY);
        sent.put("FNAME", "ARJUN");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), new Held("USER0002", "ARJUN", "", "", false),
                LAST_NAME_EMPTY);
        sent.put("LNAME", "KUMAR");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), new Held("USER0002", "ARJUN", "KUMAR", "", false),
                PASSWORD_EMPTY);
        sent.put("PASSWD", "PASSWORD");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), new Held("USER0002", "ARJUN", "KUMAR", "", true),
                USER_TYPE_EMPTY);
        assertNothingSaved("by requests that leave fields out");

        sent.put("USRTYPE", "U");
        formPage(client, client.send("POST", FORM, WebClient.encode(sent)), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    // ------------------------------------------------------------------ the protected fields, the password, values as text

    /**
     * Only the user id, the two names, the password and the type are read from a request.
     * Values sent for the header fields and for the message line are ignored: the answer shows
     * the header of the program and the message of the answer, under an invalid key and under a
     * save alike, and the save is the one the five fields ask for.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Map<String, String> tampered = new LinkedHashMap<>();
        tampered.put("PGMNAME", "COSGN00C");
        tampered.put("TRNNAME", "XXXX");
        tampered.put("TITLE01", "Mine");
        tampered.put("TITLE02", "Mine");
        tampered.put("CURDATE", "99/99/99");
        tampered.put("CURTIME", "99:99:99");
        tampered.put("ERRMSG", "hello");

        WebClient.Response shownAgain = formPage(client, answer(client, page, "F1", tampered), AJITH_KUMAR, INVALID_KEY);
        assertFalse(shownAgain.body().contains("hello"), "a value sent for the message line is shown");
        assertFalse(shownAgain.body().contains("99/99/99"), "a value sent for the date is shown");
        assertNothingSaved("by values sent for protected fields");

        WebClient.Response saved =
                formPage(client, answer(client, page, "F5", with(tampered, "FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertFalse(saved.body().contains("hello"), "a value sent for the message line is shown");
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /** Asserts that an answer holds nothing of a text: not in its body and not in the address it leads to. */
    private static void assertAnswerWithout(WebClient.Response answer, String text, String what) {
        assertFalse(answer.body().contains(text), what + ": the answer carries '" + text + "'");
        assertFalse(answer.location().contains(text), what + ": the address carries '" + text + "'");
    }

    /**
     * No password is ever written into a page: not the one a fetch reads from the file, not one
     * typed and kept across an invalid key or a refusal. With USER0002 stored under S3CR3T!!,
     * the page of the fetch, the page of a save that leaves the password alone, the pages of an
     * invalid key and of a refusal after N3WPW!!x was typed, the page of the save that stores it
     * and the transfers of F3 and F12 hold neither password anywhere in what the browser gets.
     * The password input is of the kind that hides its content and carries a mark instead,
     * the same for either password and longer than the field takes; when the field holds
     * nothing the input is empty. The record holds S3CR3T!! after the first save and N3WPW!!x
     * after the second.
     */
    @Test
    void noPasswordIsEverWrittenIntoAPage() {
        Cousr02cConversation.rewriteUser(dir, USER0002.withPassword("S3CR3T!!"));
        recordsOnFile = DataDump.of(dir);
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        assertEquals("", passwordInput(arrived), "the password input of the empty form");
        List<WebClient.Response> answers = new ArrayList<>();

        WebClient.Response page =
                formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        answers.add(page);
        String mark = passwordInput(page);
        assertEquals("8", attribute(tag(page, "PASSWD"), "maxlength"), "characters the password field takes");
        assertTrue(mark.length() > 8, "the mark of a held password is no longer than the field: '" + mark + "'");

        page = formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        answers.add(page);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN").withPassword("S3CR3T!!"));

        page = formPage(client, answer(client, page, "F1", Map.of("PASSWD", "N3WPW!!x")), ARJUN_KUMAR, INVALID_KEY);
        answers.add(page);
        assertEquals(mark, passwordInput(page), "the mark of a typed password is the mark of a fetched one");
        page = formPage(client, answer(client, page, "F5", Map.of("LNAME", "")), ARJUN_KUMAR.withLastName(""), LAST_NAME_EMPTY);
        answers.add(page);
        assertEquals(mark, passwordInput(page), "the mark after a refusal");
        answers.add(answer(client, page, "F12", Map.of("LNAME", "KUMAR")));
        answers.add(answer(client, page, "F3", Map.of("LNAME", "")));
        assertOnlyRewritten(USER0002.withFirstName("ARJUN").withPassword("S3CR3T!!"));

        page = formPage(client, answer(client, page, "F5", Map.of("LNAME", "KUMAR")), ARJUN_KUMAR, USER0002_UPDATED);
        answers.add(page);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN").withPassword("N3WPW!!x"));
        answers.add(formPage(client, press(client, page, "ENTER"), ARJUN_KUMAR, PRESS_F5));
        WebClient.Response cleared = formPage(client, press(client, page, "F4"), BLANK, "");
        answers.add(cleared);
        assertEquals("", passwordInput(cleared), "the password input after F4");

        for (WebClient.Response answer : answers) {
            for (String password : List.of("S3CR3T!!", "S3CR3T", "N3WPW!!x", "N3WPW")) {
                assertAnswerWithout(answer, password, "an answer of the form");
            }
        }
    }

    /**
     * The password stays out of an arrival from the list as well. With USER0002 stored under
     * S3CR3T!!, U on the row of that user hands the form the id and nothing else of the record:
     * the transfer of the list, the page that shows USER0002 AJITH KUMAR U with the fetch
     * message, the same arrival asked for again, the transfers of F3 back to the list and of
     * F12 to the menu and what they seal hold nothing of it. F5 on the arrival with nothing
     * typed finds nothing to change: the dark field holds the password of the record.
     */
    @Test
    void thePasswordOfAUserSelectedOnTheListIsInNoPageAndNoTransfer() {
        Cousr02cConversation.rewriteUser(dir, USER0002.withPassword("S3CR3T!!"));
        recordsOnFile = DataDump.of(dir);
        WebClient client = browser();

        WebClient.Response handed = selectOnTheList(client, "ADMIN001", 8, "USER0002");

        assertAnswerWithout(handed, "S3CR3T", "U on the row of USER0002");
        assertFalse(String.valueOf(handedOver(handed)).contains("S3CR3T"), "the hand-over of the list carries the password");
        WebClient.Response page = formPage(client, handed, AJITH_KUMAR, PRESS_F5);
        List<WebClient.Response> answers = new ArrayList<>(List.of(page));
        answers.add(formPage(client, client.get(address(handed)), AJITH_KUMAR, PRESS_F5));
        answers.add(formPage(client, press(client, page, "F5"), AJITH_KUMAR, NOTHING_MODIFIED));
        for (String key : List.of("F3", "F12")) {
            WebClient.Response left = press(client, page, key);
            assertTrue(left.isRedirect(), key + " does not transfer (status " + left.status() + ")");
            assertFalse(String.valueOf(handedOver(left)).contains("S3CR3T"), "the hand-over of " + key + " carries the password");
            answers.add(left);
        }
        for (WebClient.Response answer : answers) {
            assertAnswerWithout(answer, "S3CR3T", "an answer after the arrival from the list");
        }
        assertNothingSaved("by an arrival from the list and keys that change nothing");
    }

    /**
     * Values are text. A first name typed as angle brackets, an ampersand and quotation marks
     * is shown as those characters in the input under a refusal, stored as those characters and
     * shown from the record by a fetch; a last name typed as a script element likewise; an id
     * typed as markup is shown as typed under 'User ID NOT found...'. No such value reaches the
     * page as markup.
     */
    @Test
    void charactersThatMeanSomethingInHtmlAreText() {
        String marked = "<b>&\"x\"</b>";
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        page = formPage(client, answer(client, page, "F5", Map.of("FNAME", marked, "LNAME", "")),
                new Held("USER0002", marked, "", "U", true), LAST_NAME_EMPTY);
        assertFalse(page.body().contains("<b>&"), "the first name is written into the page as markup");
        assertNothingSaved("by the refused save");

        page = formPage(client, answer(client, page, "F5", Map.of("LNAME", "<script>")),
                new Held("USER0002", marked, "<script>", "U", true), USER0002_UPDATED);
        assertFalse(Pattern.compile("value=\"[^\"]*<script>").matcher(page.body()).find(),
                "the last name is written into the page unescaped");
        assertOnlyRewritten(new Person("USER0002", marked, "<script>", "PASSWORD", "U"));

        page = formPage(client, press(client, page, "ENTER"), new Held("USER0002", marked, "<script>", "U", true), PRESS_F5);
        assertFalse(page.body().contains("<b>&"), "the first name of the record is written into the page as markup");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "<i>x</i>")), idOnly("<i>x</i>"), NOT_FOUND);
        assertFalse(page.body().contains("<i>x</i>"), "the id typed is written into the page as markup");
    }

    /**
     * A name is shown from the first of its twenty characters: the blank in front of a stored
     * last name is in the input after a fetch and after an invalid key, so the next F5 finds
     * nothing to change, and a blank typed in front of a first name is stored and shown again.
     */
    @Test
    void aBlankInFrontOfANameIsOnThePageAndInTheRecord() {
        Person stored = new Person("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "pw", "x");
        writeRecords(stored);
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "TESTUSR1")),
                new Held("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "x", true), PRESS_F5);
        assertEquals(" Lead Space", attribute(tag(page, "LNAME"), "value"), "the last name from its first position");
        page = formPage(client, press(client, page, "F2"),
                new Held("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "x", true), INVALID_KEY);
        assertEquals(" Lead Space", attribute(tag(page, "LNAME"), "value"), "the last name after an invalid key");
        formPage(client, press(client, page, "F5"), new Held("TESTUSR1", "abcdefghijklmnopqrst", " Lead Space", "x", true),
                NOTHING_MODIFIED);
        assertNothingSaved("by a fetch and an F5 with nothing changed");

        page = formPage(client, answer(client, page, "F5", Map.of("FNAME", " Ann")),
                new Held("TESTUSR1", " Ann", " Lead Space", "x", true), "User TESTUSR1 has been updated ...");
        assertEquals(" Ann", attribute(tag(page, "FNAME"), "value"), "the first name from its first position");
        assertOnlyRewritten(stored.withFirstName(" Ann"));
    }

    // ------------------------------------------------------------------ input a terminal cannot send

    /**
     * A value longer than its field is cut to the field's length before anything else, as the
     * field of the terminal would have held it: USER0002EXTRA with Enter fetches USER0002 and
     * shows that id; a first name of twenty-six letters, a type of two characters and a
     * password of twelve are saved as their first twenty, one and eight.
     */
    @Test
    void valuesLongerThanTheirFieldsAreCut() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002EXTRA")), AJITH_KUMAR, PRESS_F5);
        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "NOUSER01" + "9".repeat(4992))), idOnly("NOUSER01"),
                NOT_FOUND);
        assertNothingSaved("by ids longer than the field");

        formPage(client,
                answer(client, page, "F5",
                        Map.of("FNAME", "ABCDEFGHIJKLMNOPQRSTUVWXYZ", "USRTYPE", "UA", "PASSWD", "NEWPASS12345")),
                AJITH_KUMAR.withFirstName("ABCDEFGHIJKLMNOPQRST"), USER0002_UPDATED);
        assertOnlyRewritten(new Person("USER0002", "ABCDEFGHIJKLMNOPQRST", "KUMAR", "NEWPASS1", "U"));
    }

    /**
     * A last name longer than its field is cut to its first twenty characters wherever it is
     * sent. Twenty-six letters with an invalid key, and with F5 beside an emptied first name,
     * are shown again as the first twenty under the message of that answer, and nothing is
     * saved. With F5 on the fetched page they are saved: 'User USER0002 has been updated ...',
     * the input holds exactly the twenty, and the record holds them with first name, password
     * and type as before. Enter shows the twenty from the record, and F5 after it finds nothing
     * to change. A last name of five thousand characters is saved as its first twenty too.
     */
    @Test
    void aLastNameLongerThanItsFieldIsCutToItsFirstTwentyCharacters() {
        String typed = "ZYXWVUTSRQPONMLKJIHGFEDCBA";
        Held cut = AJITH_KUMAR.withLastName("ZYXWVUTSRQPONMLKJIHG");
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        assertEquals("20", attribute(tag(page, "LNAME"), "maxlength"), "characters the last name field takes");

        WebClient.Response shownAgain = formPage(client, answer(client, page, "F2", Map.of("LNAME", typed)), cut, INVALID_KEY);
        assertEquals("ZYXWVUTSRQPONMLKJIHG", attribute(tag(shownAgain, "LNAME"), "value"), "the last name under an invalid key");
        WebClient.Response refused = formPage(client, answer(client, page, "F5", Map.of("FNAME", "", "LNAME", typed)),
                cut.withFirstName(""), FIRST_NAME_EMPTY);
        assertEquals("ZYXWVUTSRQPONMLKJIHG", attribute(tag(refused, "LNAME"), "value"), "the last name under a refusal");
        assertFalse(refused.body().contains("FEDCBA"), "what was cut from the last name is on the page");
        assertNothingSaved("by a long last name sent with an invalid key and with a refused save");

        WebClient.Response saved = formPage(client, answer(client, page, "F5", Map.of("LNAME", typed)), cut, USER0002_UPDATED);
        assertEquals("ZYXWVUTSRQPONMLKJIHG", attribute(tag(saved, "LNAME"), "value"), "the last name after the save");
        assertFalse(saved.body().contains("FEDCBA"), "what was cut from the last name is on the page");
        assertOnlyRewritten(USER0002.withLastName("ZYXWVUTSRQPONMLKJIHG"));

        WebClient.Response fetched = formPage(client, press(client, saved, "ENTER"), cut, PRESS_F5);
        assertEquals("ZYXWVUTSRQPONMLKJIHG", attribute(tag(fetched, "LNAME"), "value"), "the last name from the record");
        formPage(client, press(client, fetched, "F5"), cut, NOTHING_MODIFIED);
        assertOnlyRewritten(USER0002.withLastName("ZYXWVUTSRQPONMLKJIHG"));

        formPage(client, answer(client, fetched, "F5", Map.of("LNAME", "ABCDEFGHIJKLMNOPQRST" + "x".repeat(4980))),
                AJITH_KUMAR.withLastName("ABCDEFGHIJKLMNOPQRST"), USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withLastName("ABCDEFGHIJKLMNOPQRST"));
    }

    /**
     * Characters a terminal cannot send are data. An accented letter is part of the key: the
     * record stored under ANDR and E acute is fetched and saved by that id, and ANDRE without
     * the accent is another id that is not found. A control character and characters outside
     * Latin-1 in the id make an id that is not blank, is looked up and is not found; it is shown
     * again as the field holds it, the control character as a blank and each character outside
     * Latin-1 as a question mark, with the four other fields blank after Enter and as sent
     * after F5 and after an invalid key. In a name such characters are stored one byte each,
     * a character outside Latin-1 as a question mark.
     */
    @Test
    void charactersATerminalCannotSendAreData() {
        Person accented = new Person("ANDR\u00c9", "ANDRE", "ACCENT", "PASSWORD", "U");
        writeRecords(accented);
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "ANDRE")), idOnly("ANDRE"), NOT_FOUND);
        WebClient.Response fetched = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "ANDR\u00c9")),
                new Held("ANDR\u00c9", "ANDRE", "ACCENT", "U", true), PRESS_F5);

        Map<String, String> shownAs = new LinkedHashMap<>();
        shownAs.put("a\u0007b", "a b");
        shownAs.put("\u65e5\u672c", "??");
        shownAs.put("\u20ac1", "?1");
        for (Map.Entry<String, String> id : shownAs.entrySet()) {
            formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", id.getKey())), idOnly(id.getValue()), NOT_FOUND);
            formPage(client, answer(client, page, "F5", Map.of("USRIDIN", id.getKey())), AJITH_KUMAR.withId(id.getValue()),
                    UNABLE_TO_UPDATE);
            formPage(client, answer(client, page, "F1", Map.of("USRIDIN", id.getKey())), AJITH_KUMAR.withId(id.getValue()),
                    INVALID_KEY);
            assertNothingSaved("by the id shown as '" + id.getValue() + "'");
        }

        formPage(client, answer(client, fetched, "F5", Map.of("FNAME", "Ren\u00e9e \u65e5", "LNAME", "D\u00fcrr")),
                new Held("ANDR\u00c9", "Ren\u00e9e ?", "D\u00fcrr", "U", true), "User ANDR\u00c9 has been updated ...");
        assertOnlyRewritten(new Person("ANDR\u00c9", "Ren\u00e9e ?", "D\u00fcrr", "PASSWORD", "U"));
    }

    /**
     * A request without a key never passes for Enter or for a save: a missing, blank or unknown
     * key is answered 'Invalid key pressed. Please see below...' with the page as it was sent,
     * nobody fetched and nothing saved although the form is complete. Lower-case names of keys
     * and the method names of HTTP are unknown keys.
     */
    @Test
    void aMissingBlankOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        List<String> keys = new ArrayList<>(List.of("", " ", "F25", "F0", "f5", "f3", "enter", "PF5", "5", "PUT", "<script>"));
        keys.add(null);

        for (String key : keys) {
            formPage(client, answer(client, page, key, Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, INVALID_KEY);
            assertNothingSaved("by the key '" + key + "'");
        }
        WebClient.Response arrived = freshForm(client, client.get(FORM));
        formPage(client, answer(client, arrived, null, Map.of("USRIDIN", "USER0002")), idOnly("USER0002"), INVALID_KEY);
    }

    /**
     * Every function key the program does not name is answered as an invalid key, each with a
     * full page: F1, F2, F6 to F11 and F13 to F24 show the fetched user and the first name
     * typed again with 'Invalid key pressed. Please see below...'; none saves, clears or
     * leaves.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

        for (int n = 1; n <= 24; n++) {
            if (List.of(3, 4, 5, 12).contains(n)) {
                continue;
            }
            formPage(client, answer(client, page, "F" + n, Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, INVALID_KEY);
        }
        assertNothingSaved("by keys the program does not name");
    }

    /**
     * Clear, PA1 and PA2 have no button, and sent as a terminal sends them, with no field of
     * the screen, each shows the form with nothing in its fields and the invalid-key message.
     * Nothing of what the page showed or held is left: Enter and F5 on that page are refused
     * with 'User ID can NOT be empty...', and with id, names and type sent again and the
     * password not, F5 asks for the password.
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
            formPage(client,
                    answer(client, emptied, "F5",
                            Map.of("USRIDIN", "USER0002", "FNAME", "ARJUN", "LNAME", "KUMAR", "USRTYPE", "U")),
                    ARJUN_KUMAR.withoutPassword(), PASSWORD_EMPTY);
        }
        assertNothingSaved("by Clear, PA1 and PA2");
    }

    /**
     * No input makes the route answer with a server error: every kind of hostile text in every
     * field, with every key, sent as the answer to the form as it arrives, to the form with a
     * user fetched and to the form after a save, gets a page of the application.
     */
    @Test
    void hostileAnswersToAPageOfTheFormGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("COUSR02C", FORM,
                HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM));
        HostileInput.assertEveryAnswerGetsAPage("COUSR02C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", Map.of("USRIDIN", "USER0004")));
        HostileInput.assertEveryAnswerGetsAPage("COUSR02C", FORM, () -> {
            writeRecords();
            return HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", FORM).get()
                    .answer(FORM, "ENTER", Map.of("USRIDIN", "USER0005"))
                    .answer(FORM, "F5", Map.of("FNAME", "LI"));
        });
    }

    // ------------------------------------------------------------------ messages, cursor, structure

    /**
     * The kind of each message and the cursor. 'Press PF5 key to save your updates ...' is
     * information with the cursor in the user id, not in the first field to edit; 'User USER0002
     * has been updated ...' the one success, with the cursor in the first name; 'Please modify
     * to update ...' an error with the cursor in the first name; each refusal of a blank field
     * an error with the cursor in that field; 'User ID NOT found...', 'Unable to Update User...'
     * after a read that found nothing and the invalid-key message errors with the cursor in the
     * user id; the form as it arrives and after F4 has no message and no kind, the cursor in
     * the user id. After Clear the cursor is in the user id. No field is marked in error on any
     * page.
     */
    @Test
    void theKindOfEachMessageAndTheCursor() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");

        page = formPage(client, press(client, page, "ENTER"), BLANK, USER_ID_EMPTY, "error", "USRIDIN");
        page = formPage(client, press(client, page, "F5"), BLANK, USER_ID_EMPTY, "error", "USRIDIN");
        page = formPage(client, press(client, page, "F1"), BLANK, INVALID_KEY, "error", "USRIDIN");
        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), NOT_FOUND,
                "error", "USRIDIN");
        page = formPage(client,
                answer(client, page, "F5", Map.of("FNAME", "A", "LNAME", "B", "PASSWD", "C", "USRTYPE", "U")),
                new Held("NOUSER01", "A", "B", "U", true), UNABLE_TO_UPDATE, "error", "USRIDIN");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5, "info",
                "USRIDIN");
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "")), AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY,
                "error", "FNAME");
        formPage(client, answer(client, page, "F5", Map.of("LNAME", "")), AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY,
                "error", "LNAME");
        formPage(client, answer(client, page, "F5", Map.of("PASSWD", "")), AJITH_KUMAR.withoutPassword(), PASSWORD_EMPTY,
                "error", "PASSWD");
        formPage(client, answer(client, page, "F5", Map.of("USRTYPE", "")), AJITH_KUMAR.withType(""), USER_TYPE_EMPTY,
                "error", "USRTYPE");
        formPage(client, answer(client, page, "F9", Map.of("LNAME", "X")), AJITH_KUMAR.withLastName("X"), INVALID_KEY,
                "error", "USRIDIN");
        formPage(client, press(client, page, "F5"), AJITH_KUMAR, NOTHING_MODIFIED, "error", "FNAME");
        assertNothingSaved("by answers that save nothing");

        page = formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED,
                "success", "FNAME");
        page = formPage(client, press(client, page, "ENTER"), ARJUN_KUMAR, PRESS_F5, "info", "USRIDIN");
        formPage(client, keyAlone(client, page, "CLEAR"), BLANK, INVALID_KEY, "error", "USRIDIN");
        page = formPage(client, press(client, page, "F4"), BLANK, "", null, "USRIDIN");
        assertNull(attribute(tag(page, "ERRMSG"), "data-message-kind"), "an empty message line has no kind");
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * The page carries what the map carries: each of the twelve named fields once; the user id,
     * the two names, the password and the type the five inputs, of 8, 20, 20, 8 and 1
     * characters, each with a label a person can read; the fourteen literals as text, the key
     * legend as the map words it; and buttons for Enter, F3, F4, F5 and F12, the five keys the
     * program handles. The same on the page of a fetched user and on the page of a save.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response fetched =
                formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        WebClient.Response saved =
                formPage(client, answer(client, fetched, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        Map<String, String> lengths = new LinkedHashMap<>();
        lengths.put("USRIDIN", "8");
        lengths.put("FNAME", "20");
        lengths.put("LNAME", "20");
        lengths.put("PASSWD", "8");
        lengths.put("USRTYPE", "1");

        for (WebClient.Response page : List.of(arrived, fetched, saved)) {
            MapConformance.assertPage("COUSR02C", page.body());
            String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                    .replaceAll("\\s+", " ");
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Update User", "Enter User ID:",
                    "*".repeat(70), "First Name:", "Last Name:", "Password:", "(8 Char)", "User Type:", "(A=Admin, U=User)",
                    "ENTER=Fetch F3=Save&Exit F4=Clear F5=Save F12=Cancel")) {
                assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
            }
            for (String key : List.of("ENTER", "F3", "F4", "F5", "F12")) {
                assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                        "no button for " + key);
            }
            for (Map.Entry<String, String> field : lengths.entrySet()) {
                String input = tag(page, field.getKey());
                Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                        .matcher(page.body());
                assertTrue(label.find(), field.getKey() + " has no label");
                assertFalse(label.group(1).isBlank(), field.getKey() + " has an empty label");
                assertFalse(label.group(1).contains(field.getKey()), field.getKey() + " is labeled with its map name");
                assertEquals(field.getValue(), attribute(input, "maxlength"), "characters " + field.getKey() + " holds");
            }
            long typeable = Pattern.compile("<(?:input|select|textarea)\\b[^>]*data-field=\"[^\"]*\"[^>]*>")
                    .matcher(page.body()).results()
                    .filter(m -> !has(m.group(), "readonly") && !has(m.group(), "disabled")).count();
            assertEquals(5, typeable, "the fields that can be typed into");
        }
    }

    // ------------------------------------------------------------------ the file

    /**
     * File outcomes reach the user as the program's messages, on a page of the form: with the
     * user file gone, Enter is answered 'Unable to lookup User...' with the id kept and the four
     * other fields blank, the cursor in the user id; F5 'Unable to Update User...' with the page
     * as it was sent and the cursor in the first name; F4 and an invalid key read no file and
     * are answered as always; F12 and F3 lead to the menu. No answer is a server error and none
     * shows a response number or a trace.
     */
    @Test
    void aUserFileThatCannotBeReadIsAnsweredOnTheFormPage() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Cousr02cConversation.removeUserFile(dir);

        List<WebClient.Response> answers = new ArrayList<>();
        answers.add(formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), UNABLE_TO_LOOKUP, "error", "USRIDIN"));
        answers.add(formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, UNABLE_TO_UPDATE,
                "error", "FNAME"));
        answers.add(formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE, "error", "FNAME"));
        answers.add(formPage(client, press(client, page, "F4"), BLANK, ""));
        answers.add(formPage(client, press(client, page, "F7"), AJITH_KUMAR, INVALID_KEY));
        for (WebClient.Response shownPage : answers) {
            assertFalse(Pattern.compile("RESP|REAS|Exception|\\bat [a-z]+\\.").matcher(shownPage.body()).find(),
                    "an answer shows a response number or a trace: " + shown(shownPage, "ERRMSG"));
        }
        assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu for administrators");
        assertEquals(MENU, path(answer(client, page, "F3", Map.of("FNAME", "ARJUN")).location()),
                "F3 leads to the menu for administrators");

        writeRecords();
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
    }

    /**
     * A user who vanished between two requests and a file that shrank to nothing: for a user
     * deleted since the page was shown, F5 with a new first name answers 'Unable to Update
     * User...' and writes nothing back, Enter answers 'User ID NOT found...', and F3 leads to
     * the menu with nothing written; on an emptied file the same answers, and the file stays
     * empty.
     */
    @Test
    void aUserOrAFileThatVanishedIsAnsweredOnTheFormPage() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Cousr02cConversation.deleteUser(dir, "USER0002");
        Map<String, Map<String, String>> withoutTheUser = DataDump.of(dir);

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, UNABLE_TO_UPDATE, "error",
                "USRIDIN");
        formPage(client, press(client, page, "F5"), AJITH_KUMAR, UNABLE_TO_UPDATE, "error", "USRIDIN");
        formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), NOT_FOUND);
        assertEquals(MENU, path(answer(client, page, "F3", Map.of("FNAME", "ARJUN")).location()), "F3 leads to the menu");
        assertEquals(withoutTheUser, DataDump.of(dir), "the data files after keys for a user who is gone");

        ScreenData empty = new ScreenData(dir);
        Cousr02cConversation.otherFiles(empty);
        empty.write();
        formPage(client, press(client, page, "ENTER"), idOnly("USER0002"), NOT_FOUND);
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, UNABLE_TO_UPDATE, "error",
                "USRIDIN");
        assertEquals(List.of(), Cousr02cConversation.keysOnFileNow(dir), "users on file");
    }

    /**
     * A rewrite that fails although the read before it succeeded: with the user file made
     * read-only between the fetch and F5, the record is read and the rewrite is refused. The
     * answer is 'Unable to Update User...' with the page as it was sent, the cursor in the first
     * name, and the record is unchanged. The message is sent in the neutral color the read set
     * before, where the same text after a failed read is red. The response of the rewrite is
     * written to the log once.
     */
    @Test
    void aRewriteThatFailsAfterAGoodReadIsAnsweredUnableToUpdateInTheNeutralColor() {
        WebClient client = browser();
        WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");
        Cousr02cConversation.refuseWritingToTheUserFile(dir);
        List<String> logged;
        try {
            logged = responseLinesLoggedBy(() -> formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")),
                    ARJUN_KUMAR, UNABLE_TO_UPDATE, "info", "FNAME"));
            formPage(client, press(client, page, "ENTER"), AJITH_KUMAR, PRESS_F5);
        } finally {
            Cousr02cConversation.allowWritingToTheUserFile(dir);
        }
        assertEquals(1, logged.size(), "lines with the response numbers of the rewrite in the log: " + logged);
        assertTrue(Pattern.compile("RESP:[ +]*\\d+.*REAS:[ +]*\\d").matcher(logged.get(0)).find(),
                "the log line does not carry a RESP and a REAS number: " + logged.get(0));
        assertNothingSaved("by a rewrite the file refused");

        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(USER0002.withFirstName("ARJUN"));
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
     * response numbers to the job log and shows its message without them. The application logs
     * that line once for each such answer: for the read when the user file is not there (RESP
     * 19); for the rewrite that follows a read which found nothing, issued with no record read
     * for update (RESP 16); for both when F5 meets a file that is not there. A fetch, a save, a
     * refusal, 'Please modify to update ...' and 'User ID NOT found...' log no such line.
     */
    @Test
    void aFileErrorIsWrittenToTheLogWithItsResponseNumbers() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client, "ADMIN001");
        WebClient.Response[] fetched = new WebClient.Response[1];
        Map<String, String> fourFields = Map.of("FNAME", "NEW", "LNAME", "USER", "PASSWD", "SECRET01", "USRTYPE", "U");

        List<String> none = responseLinesLoggedBy(() -> {
            formPage(client, press(client, arrived, "ENTER"), BLANK, USER_ID_EMPTY);
            formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "NOUSER01")), idOnly("NOUSER01"), NOT_FOUND);
            fetched[0] = formPage(client, answer(client, arrived, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR,
                    PRESS_F5);
            formPage(client, press(client, fetched[0], "F5"), AJITH_KUMAR, NOTHING_MODIFIED);
            formPage(client, answer(client, fetched[0], "F5", Map.of("USRIDIN", "USER0003", "FNAME", "LARS", "LNAME", "ALME")),
                    new Held("USER0003", "LARS", "ALME", "U", true), USER0003_UPDATED);
            formPage(client, press(client, arrived, "F9"), BLANK, INVALID_KEY);
        });
        assertEquals(List.of(), none, "answers with no file error logged response numbers");

        assertOneResponseLine(
                responseLinesLoggedBy(() -> formPage(client, answer(client, arrived, "F5", with(fourFields, "USRIDIN", "NOUSER01")),
                        new Held("NOUSER01", "NEW", "USER", "U", true), UNABLE_TO_UPDATE)),
                16, "F5 for an id not on file");

        Cousr02cConversation.removeUserFile(dir);
        assertOneResponseLine(responseLinesLoggedBy(() -> formPage(client, press(client, fetched[0], "ENTER"),
                idOnly("USER0002"), UNABLE_TO_LOOKUP)), 19, "Enter with no user file");
        List<String> both = responseLinesLoggedBy(() -> formPage(client, answer(client, fetched[0], "F5", Map.of("FNAME", "ARJUN")),
                ARJUN_KUMAR, UNABLE_TO_UPDATE, "error", "FNAME"));
        assertEquals(2, both.size(), "F5 with no user file: one line for the read and one for the rewrite: " + both);
        assertTrue(Pattern.compile("RESP:[ +]*0*19(?!\\d)").matcher(both.get(0)).find(),
                "the line of the read does not carry RESP 19: " + both.get(0));
    }

    // ------------------------------------------------------------------ the session and the hand-over

    /**
     * No answer of the form starts, ends or changes the session: after the arrival, a fetch, an
     * invalid key, a refusal, a save, F4 and Clear the session id is the one the sign-on gave,
     * no answer sets a session cookie, and no session id is in a page or an address. F12 and F3
     * keep the session too, and the menu for administrators they lead to opens.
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
        answers.add(answer(client, page, "F5", Map.of("LNAME", "")));
        answers.add(press(client, page, "F4"));
        answers.add(keyAlone(client, page, "CLEAR"));
        answers.add(answer(client, page, "F5", Map.of("FNAME", "ARJUN")));
        formPage(client, answers.get(answers.size() - 1), ARJUN_KUMAR, USER0002_UPDATED);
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
     * An administrator who changes the own record keeps the session: ADMIN001 saves the own
     * record with type U and a new password; the session id is unchanged, the form still opens,
     * fetches and saves, and the menu for administrators still opens. From the next sign-on the
     * old password is refused and the new one leads to the main menu.
     */
    @Test
    void changingTheOwnRecordEndsNoSession() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client, "ADMIN001");
        String id = session(client).getValue();
        Held margaret = new Held("ADMIN001", "MARGARET", "GOLD", "A", true);
        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "ADMIN001")), margaret, PRESS_F5);

        page = formPage(client, answer(client, page, "F5", Map.of("USRTYPE", "U", "PASSWD", "NEWPASS1")),
                margaret.withType("U"), "User ADMIN001 has been updated ...");
        Person own = new Person("ADMIN001", "MARGARET", "GOLD", "NEWPASS1", "U");
        assertOnlyRewritten(own);
        assertEquals(id, session(client).getValue(), "session id after changing the own record");

        page = formPage(client, answer(client, page, "ENTER", Map.of("USRIDIN", "USER0002")), AJITH_KUMAR, PRESS_F5);
        formPage(client, answer(client, page, "F5", Map.of("FNAME", "ARJUN")), ARJUN_KUMAR, USER0002_UPDATED);
        assertOnlyRewritten(own, USER0002.withFirstName("ARJUN"));
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.status() == 200 && "COADM01C".equals(menu.program()), "the menu for administrators no longer opens");

        WebClient next = browser();
        Map<String, String> form = inputs(next.get(SIGN_ON));
        form.putAll(Map.of("USERID", "ADMIN001", "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response refused = followed(next, next.send("POST", SIGN_ON, WebClient.encode(form)));
        assertEquals("COSGN00C", refused.program(), "the old password still signs the administrator on");
        assertEquals("Wrong Password. Try again ...", shown(refused, "ERRMSG"));
        assertEquals(MAIN_MENU, path(signOn(browser(), "ADMIN001", "NEWPASS1").location()),
                "with the new password and type U the user is sent to the main menu");
    }

    /**
     * F12 and F3 answer with a transfer to the menu for administrators that names COUSR02C as
     * the program handing over, with the key pressed as the key of the task, and carries nothing
     * of the form: no user id, no name, no password and no selection, in the address or in what
     * it seals. The menu arrives afresh. F12 saves nothing; F3 saves on its way out.
     */
    @Test
    void f12AndF3TransferToTheAdminMenuAndCarryNothingOfTheForm() {
        for (String key : List.of("F12", "F3")) {
            writeRecords();
            WebClient client = browser();
            WebClient.Response page = arriveAndFetchUser0002(client, "ADMIN001");

            WebClient.Response left = answer(client, page, key, Map.of("FNAME", "ARJUN", "PASSWD", "TYPED001"));

            assertTrue(left.isRedirect(), key + " does not transfer (status " + left.status() + ")");
            assertEquals(MENU, path(left.location()), key + " leads to the menu for administrators");
            Map<String, Object> sent = handedOver(left);
            Map<String, Object> handover = handoverOf(left, "COADM01C");
            assertEquals("ADMIN001", sent.get("user"), "the signed-on user");
            assertEquals("COUSR02C", handover.get("fromProgram"), "program handing over");
            assertEquals(key, handover.get("key"), "key of the task");
            assertEquals("", handover.get("selected"), "no selection is handed over");
            for (String ofTheForm : List.of("USER0002", "ARJUN", "AJITH", "KUMAR", "TYPED001", "PASSWORD")) {
                assertFalse(left.location().contains(ofTheForm) || sent.toString().contains(ofTheForm),
                        "the transfer carries '" + ofTheForm + "' of the form");
            }

            WebClient.Response menu = followed(client, left);
            assertEquals("COADM01C", menu.program(), "the menu for administrators is shown");
            assertEquals("", shown(menu, "OPTION"), "the menu has nothing in OPTION");
            assertEquals("", shown(menu, "ERRMSG"), "the menu has no message");
            if (key.equals("F12")) {
                assertNothingSaved("by F12");
            } else {
                assertOnlyRewritten(USER0002.withFirstName("ARJUN").withPassword("TYPED001"));
            }
        }
    }

    /**
     * Option 3 of the menu hands the form the menu as the program handing over and no
     * selection: the form arrives empty with no message, and nobody is fetched.
     */
    @Test
    void theMenuHandsTheFormNothingButItself() {
        WebClient client = browser();

        WebClient.Response handed = takeOptionThree(client, "ADMIN001");

        Map<String, Object> handover = handoverOf(handed, "COUSR02C");
        assertEquals("COADM01C", handover.get("fromProgram"), "program handing over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
        freshForm(client, handed);
        assertNothingSaved("on arrival");
    }

    /**
     * U on a row of the list of users transfers to the form carrying, sealed, the list as the
     * program handing over, the selected id and the position of the list: the form shows
     * USER0002 AJITH KUMAR with the fetch message and writes nothing. F3 on that page saves and
     * transfers to the list, handing back the position the list handed over, untouched, and
     * nothing of the form; F12 transfers to the menu for administrators. The plain address
     * opened afterward shows the empty form.
     */
    @Test
    void theListHandsTheFormTheSelectedUserAndGetsItsPositionBack() {
        WebClient client = browser();

        WebClient.Response handed = selectOnTheList(client, "ADMIN001", 8, "USER0002");

        Map<String, Object> handover = handoverOf(handed, "COUSR02C");
        assertEquals("COUSR00C", handover.get("fromProgram"), "program handing over");
        assertEquals("USER0002", String.valueOf(handover.get("selected")).stripTrailing(), "the selected user");
        Object position = handover.get("position");
        assertNotNull(position, "the list hands over no position");
        WebClient.Response page = formPage(client, handed, AJITH_KUMAR, PRESS_F5);
        assertNothingSaved("on arrival from the list");

        freshForm(client, client.get(FORM));
        assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu for administrators");
        page = formPage(client, press(client, page, "F6"), AJITH_KUMAR, INVALID_KEY);
        assertNothingSaved("by F12 and an invalid key");

        WebClient.Response back = answer(client, page, "F3", Map.of("LNAME", "KUMARAN"));
        assertEquals(LIST, path(back.location()), "F3 returns to the list");
        Map<String, Object> returned = handoverOf(back, "COUSR00C");
        assertEquals("COUSR02C", returned.get("fromProgram"), "program handing back");
        assertEquals("F3", returned.get("key"), "key of the task");
        assertEquals(position, returned.get("position"), "the position of the list comes back as it was handed over");
        for (String ofTheForm : List.of("AJITH", "KUMAR", "PASSWORD")) {
            assertFalse(back.location().contains(ofTheForm) || returned.toString().contains(ofTheForm),
                    "the transfer back carries '" + ofTheForm + "' of the form");
        }
        assertOnlyRewritten(USER0002.withLastName("KUMARAN"));
        WebClient.Response list = followed(client, back);
        assertEquals("COUSR00C", list.program(), "the list of users is shown");
        assertEquals("00000001", shown(list, "PAGENUM"), "the list is entered anew at page 1");
        assertEquals("KUMARAN", shown(list, "LNAME08"), "the list shows the record just saved");
    }

    /**
     * The address the transfer of the list leads to, asked for again, is the same arrival again,
     * as the list would hand the same id over again: USER0002 is read anew and shown as on file
     * at that moment with 'Press PF5 key to save your updates ...'; once the record has been
     * changed, with the changed names and type; once it has been deleted, as the id alone under
     * 'User ID NOT found...'. No such request writes a record, however often it is made, and F3
     * on each page it gives returns to the list.
     */
    @Test
    void theAddressOfTheListsTransferAskedForAgainIsTheSameArrivalAgain() {
        WebClient client = browser();
        String arrival = address(selectOnTheList(client, "ADMIN001", 8, "USER0002"));

        for (int time = 1; time <= 3; time++) {
            WebClient.Response page = formPage(client, client.get(arrival), AJITH_KUMAR, PRESS_F5);
            assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list, arrival " + time);
            assertEquals(MENU, path(press(client, page, "F12").location()), "F12 leads to the menu, arrival " + time);
            assertNothingSaved("by arrival " + time + " from the same address");
        }

        Person changed = new Person("USER0002", "CHANGED", "SINCE", "OTHERPW1", "A");
        Held asChanged = new Held("USER0002", "CHANGED", "SINCE", "A", true);
        Cousr02cConversation.rewriteUser(dir, changed);
        formPage(client, client.get(arrival), asChanged, PRESS_F5);
        WebClient.Response page = formPage(client, client.get(arrival), asChanged, PRESS_F5);
        formPage(client, press(client, page, "F5"), asChanged, NOTHING_MODIFIED);
        assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list from the changed user");
        assertOnlyRewritten(changed);

        Cousr02cConversation.deleteUser(dir, "USER0002");
        Map<String, Map<String, String>> withoutTheUser = DataDump.of(dir);
        formPage(client, client.get(arrival), idOnly("USER0002"), NOT_FOUND);
        page = formPage(client, client.get(arrival), idOnly("USER0002"), NOT_FOUND);
        assertEquals(LIST, path(press(client, page, "F3").location()), "F3 returns to the list from the id not found");
        assertEquals(withoutTheUser, DataDump.of(dir), "the data files after arrivals for a user who is gone");
    }
}
