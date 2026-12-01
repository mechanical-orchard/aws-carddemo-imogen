package carddemo.screens.corpt00c;

import static carddemo.screens.corpt00c.Corpt00cConversation.BLANK;
import static carddemo.screens.corpt00c.Corpt00cConversation.CONFIRM_CUSTOM;
import static carddemo.screens.corpt00c.Corpt00cConversation.CONFIRM_MONTHLY;
import static carddemo.screens.corpt00c.Corpt00cConversation.CONFIRM_YEARLY;
import static carddemo.screens.corpt00c.Corpt00cConversation.CUSTOM_JANUARY;
import static carddemo.screens.corpt00c.Corpt00cConversation.CUSTOM_SUBMITTED;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_DATE_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_DAY_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_DAY_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_MONTH_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_MONTH_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.END_YEAR_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.ENTER_USER_ID;
import static carddemo.screens.corpt00c.Corpt00cConversation.INPUT_FIELDS;
import static carddemo.screens.corpt00c.Corpt00cConversation.INVALID_KEY;
import static carddemo.screens.corpt00c.Corpt00cConversation.MONTHLY_DECK;
import static carddemo.screens.corpt00c.Corpt00cConversation.MONTHLY_SUBMITTED;
import static carddemo.screens.corpt00c.Corpt00cConversation.NO_MESSAGE;
import static carddemo.screens.corpt00c.Corpt00cConversation.PROTECTED_FIELDS;
import static carddemo.screens.corpt00c.Corpt00cConversation.SELECT_A_TYPE;
import static carddemo.screens.corpt00c.Corpt00cConversation.SIGN_OFF_TEXT;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_DATE_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_DAY_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_DAY_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_MONTH_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_MONTH_INVALID;
import static carddemo.screens.corpt00c.Corpt00cConversation.START_YEAR_EMPTY;
import static carddemo.screens.corpt00c.Corpt00cConversation.UNABLE_TO_WRITE;
import static carddemo.screens.corpt00c.Corpt00cConversation.YEARLY_DECK;
import static carddemo.screens.corpt00c.Corpt00cConversation.YEARLY_SUBMITTED;
import static carddemo.screens.corpt00c.Corpt00cConversation.assertFilledWith;
import static carddemo.screens.corpt00c.Corpt00cConversation.deck;
import static carddemo.screens.corpt00c.Corpt00cConversation.firstRecords;
import static carddemo.screens.corpt00c.Corpt00cConversation.leaveRoomFor;
import static carddemo.screens.corpt00c.Corpt00cConversation.notAValidConfirmation;
import static carddemo.screens.corpt00c.Corpt00cConversation.removeIfFull;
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
import carddemo.screens.corpt00c.Corpt00cConversation.Form;
import carddemo.web.HostileInput;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.MapConformance;
import carddemo.web.screen.PageSeal;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.io.IOException;
import java.io.UncheckedIOException;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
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
 * What the report form (CORPT00C) must do as a web page and a terminal never shows: which
 * requests reach it at all, what a page must bring back to be received, two pages of the form
 * in one session, a field emptied after the page showed content in it, values sent for the
 * header and the message line, the session no answer changes, the cursor and the kind of each
 * message, what is made of input a browser can send and a terminal cannot, the file the deck
 * goes to and the lines the program writes to its log. Expected texts and states are those of
 * the COBOL program and of map CORPT0A.
 */
class Corpt00cWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MAIN_MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");
    private static final String FORM = ScreenCatalog.get().url("CORPT00C");

    /** The number of characters each of the ten fields holds, by the map. */
    private static final Map<String, Integer> LENGTHS = lengths();

    private static Path dir;
    private static WebApp app;

    /** Every record of the six record files as the fixture wrote them, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    private static Map<String, Integer> lengths() {
        Map<String, Integer> lengths = new LinkedHashMap<>();
        lengths.put("MONTHLY", 1);
        lengths.put("YEARLY", 1);
        lengths.put("CUSTOM", 1);
        lengths.put("SDTMM", 2);
        lengths.put("SDTDD", 2);
        lengths.put("SDTYYYY", 4);
        lengths.put("EDTMM", 2);
        lengths.put("EDTDD", 2);
        lengths.put("EDTYYYY", 4);
        lengths.put("CONFIRM", 1);
        return lengths;
    }

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "corpt00c-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        writeRecords(dir);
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
    void recordsOnFileAndAnEmptyQueue() throws IOException {
        writeRecords(dir);
        removeQueue(dir);
        recordsOnFile = recordFiles(dir);
    }

    private static void writeRecords(Path directory) {
        ScreenData data = new ScreenData(directory);
        Corpt00cConversation.records(data);
        data.write();
    }

    private static Map<String, Map<String, String>> recordFiles(Path directory) {
        Map<String, Map<String, String>> files = new LinkedHashMap<>(DataDump.of(directory));
        files.keySet().removeIf(name -> name.contains("."));
        return files;
    }

    // ------------------------------------------------------------------ the queue file

    private static Path queueFile(Path directory) {
        return directory.resolve("JOBS.queue");
    }

    /** Takes away whatever stands where the queue file should be: a file, or the directory a test put there. */
    private static void removeQueue(Path directory) throws IOException {
        Files.deleteIfExists(queueFile(directory));
    }

    /** What the queue file of a directory holds; nothing when there is no file. */
    private static String queue(Path directory) {
        try {
            return Files.isRegularFile(queueFile(directory))
                    ? new String(Files.readAllBytes(queueFile(directory)), StandardCharsets.ISO_8859_1) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Asserts that the queue holds exactly these decks, one behind the other. */
    private static void assertQueueHolds(String when, String... decks) {
        assertEquals(String.join("", decks), queue(dir), "the queue JOBS " + when);
    }

    /** Asserts that nothing was written: no queue file at all, and no record of any file changed. */
    private static void assertNothingWritten(String when) {
        assertFalse(Files.exists(queueFile(dir)), "a queue file exists " + when + ": " + queue(dir));
        assertEquals(recordsOnFile, recordFiles(dir), "a record file changed " + when);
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
        return text.replace("&quot;", "\"").replace("&#34;", "\"").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&#39;", "'").replace("&amp;", "&");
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

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what a transfer really carries.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> handedOver(WebClient.Response transfer) {
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = transfer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + transfer.location());
        try {
            Field held = WebApp.class.getDeclaredField("context");
            held.setAccessible(true);
            String sealed = transfer.location().substring(at + parameter.length());
            String text = ((ApplicationContext) held.get(app)).getBean(PageSeal.class).open(sealed).orElse(null);
            assertNotNull(text, "the hand-over was not sealed by this application: " + sealed);
            return (Map<String, Object>) new Yaml().load(text);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ the form as a page

    /**
     * The kind of a message by the color the program sends it in: the three submitted messages
     * in green (DFHGREEN, PROCESS-ENTER-KEY), every other message in the red of the map, the
     * prompts included; an empty message line has no kind.
     */
    private static String kindOf(String message) {
        if (message.isEmpty()) {
            return null;
        }
        return message.endsWith(" report submitted for printing ...") ? "success" : "error";
    }

    /**
     * The field the program puts the cursor in with each answer: the confirmation for a prompt
     * and for a refused confirmation; the date field a message is about, which for a date that
     * is no day of the calendar is the month; MONTHLY otherwise.
     */
    private static String cursorOf(String message) {
        if (message.startsWith("Please confirm to print the ") || message.endsWith(" is not a valid value to confirm...")) {
            return "CONFIRM";
        }
        if (List.of(START_MONTH_EMPTY, START_MONTH_INVALID, START_DATE_INVALID).contains(message)) {
            return "SDTMM";
        }
        if (List.of(START_DAY_EMPTY, START_DAY_INVALID).contains(message)) {
            return "SDTDD";
        }
        if (message.equals(START_YEAR_EMPTY)) {
            return "SDTYYYY";
        }
        if (List.of(END_MONTH_EMPTY, END_MONTH_INVALID, END_DATE_INVALID).contains(message)) {
            return "EDTMM";
        }
        if (List.of(END_DAY_EMPTY, END_DAY_INVALID).contains(message)) {
            return "EDTDD";
        }
        return message.equals(END_YEAR_EMPTY) ? "EDTYYYY" : "MONTHLY";
    }

    /**
     * The page of the form an answer leads to, as every send of the form looks: CR00 and
     * CORPT00C in the header, the titles, date and time, what the ten fields show and the whole
     * message, of the kind its color gives it, with the cursor where the program puts it.
     * Fails when the answer is another page.
     */
    private static WebClient.Response formPage(WebClient client, WebClient.Response answer, Form form, String message) {
        return formPageAt(client, answer, "01/15/24", "08:30:00", form, message);
    }

    /**
     * The page of the form sent at another moment than the usual one: as {@link #formPage}, with
     * the date and the time of day the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    private static WebClient.Response formPageAt(WebClient client, WebClient.Response answer, String date, String time,
            Form form, String message) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("CORPT00C", page.program(), "the form is shown");
        assertEquals("CR00", shown(page, "TRNNAME"));
        assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
        assertEquals("CardDemo", shown(page, "TITLE02").strip());
        assertEquals(date, shown(page, "CURDATE"), "date of the send");
        assertEquals(time, shown(page, "CURTIME"), "time of the send");
        for (String field : INPUT_FIELDS) {
            assertEquals(form.of(field), shown(page, field), "what " + field + " shows");
        }
        assertEquals(message, shown(page, "ERRMSG"), "message line");
        assertPageState(page, message);
        return page;
    }

    /**
     * The state of a page of the form, which is that of map CORPT0A in every answer: each of
     * the seventeen fields on the page once; the ten fields inputs that can be typed into and
     * show their content; the header and the message line protected and shown; nothing hides
     * its content, since the map has no dark field; no field marked in error, since the program
     * moves no attribute of a field; exactly one field with the cursor; the message of the kind
     * its color gives it.
     */
    private static void assertPageState(WebClient.Response page, String message) {
        String state = "'" + message + "'";
        List<String> fields = new ArrayList<>(PROTECTED_FIELDS);
        fields.addAll(INPUT_FIELDS);
        for (String field : fields) {
            assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                    state + ": " + field + " is on the page once");
        }
        for (String field : INPUT_FIELDS) {
            String input = tag(page, field);
            assertTrue(isInput(input), state + ": " + field + " is no input");
            assertFalse(has(input, "readonly") || has(input, "disabled"), state + ": " + field + " cannot be typed into");
            assertFalse(has(input, "hidden") || "hidden".equalsIgnoreCase(attribute(input, "type")),
                    state + ": " + field + " is not on show");
            assertFalse("password".equalsIgnoreCase(attribute(input, "type")), state + ": " + field + " hides what it holds");
            assertNull(attribute(input, "aria-invalid"), state + ": " + field + " is marked in error");
            assertEquals(field.equals(cursorOf(message)), has(input, "autofocus"), state + ": the cursor and " + field);
        }
        assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                state + ": exactly one field has the cursor");
        for (String field : PROTECTED_FIELDS) {
            String shownAs = tag(page, field);
            assertTrue(!isInput(shownAs) || has(shownAs, "readonly") || has(shownAs, "disabled"),
                    state + ": " + field + " can be typed into");
            assertFalse(has(shownAs, "hidden"), state + ": " + field + " is hidden");
        }
        assertFalse(Pattern.compile("type=\"password\"").matcher(page.body()).find(), state + ": a field hides what it holds");
        assertFalse(page.body().contains("aria-invalid"), state + ": something on the page is marked in error");
        assertEquals(kindOf(message), attribute(tag(page, "ERRMSG"), "data-message-kind"), state + ": kind of the message");
    }

    /** The form as an arrival shows it: nothing in its ten fields, no message, the cursor in MONTHLY. */
    private static WebClient.Response freshForm(WebClient client, WebClient.Response answer) {
        return formPage(client, answer, BLANK, NO_MESSAGE);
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

    /** Signs a user on; the menu the sign-on leads that user to, as it arrives. */
    private static WebClient.Response arriveOnTheMenu(WebClient client, String userId, String menuAddress, String menu) {
        WebClient.Response taken = signOn(client, userId);
        assertEquals(menuAddress, path(taken.location()), userId + " is sent to " + menu);
        WebClient.Response page = followed(client, taken);
        assertEquals(menu, page.program(), "the menu of " + userId + " is shown");
        return page;
    }

    /** Signs a regular user on and takes option 9 of the main menu; the answer is the transfer to the form, not followed. */
    private static WebClient.Response takeOptionNine(WebClient client, String userId) {
        Map<String, String> form = inputs(arriveOnTheMenu(client, userId, MAIN_MENU, "COMEN01C"));
        form.putAll(Map.of("OPTION", "09", "key", "ENTER"));
        WebClient.Response handed = client.send("POST", MAIN_MENU, WebClient.encode(form));
        assertTrue(handed.isRedirect() && FORM.equals(path(handed.location())),
                "option 9 does not transfer to the form (status " + handed.status() + ", to " + handed.location() + ")");
        return handed;
    }

    /** Signs USER0001 on and walks to the form by option 9 of the main menu: the form as it arrives. */
    private static WebClient.Response arriveOnTheForm(WebClient client) {
        return freshForm(client, takeOptionNine(client, "USER0001"));
    }

    /** What a form posts for its ten fields: each field by its name in the map, with what it holds. */
    private static Map<String, String> typed(Form form) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String field : INPUT_FIELDS) {
            fields.put(field, form.of(field));
        }
        return fields;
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

    /** Sends a page back with Enter and the ten fields holding a form. */
    private static WebClient.Response enter(WebClient client, WebClient.Response page, Form form) {
        return answer(client, page, "ENTER", typed(form));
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

    /** The sign-on screen an answer leads to, with that whole message and nothing of the form. */
    private static void assertSignOnScreen(WebClient client, WebClient.Response answer, String message, String what) {
        assertTrue(sentToSignOn(answer), what + " is not sent to the sign-on screen (status " + answer.status() + ")");
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), what);
        assertEquals("COSGN00C", page.program(), what + ": the sign-on screen is shown");
        assertEquals(message, shown(page, "ERRMSG"), what + ": message of the sign-on screen");
        assertEquals("", shown(page, "USERID"), what + ": the user id is empty");
        assertFalse(page.body().contains("data-field=\"MONTHLY\""), what + ": the answer shows a field of the form");
    }

    /** A request by any method, with its fields in the body where the method has one and in the address otherwise. */
    private static WebClient.Response sendBy(WebClient client, String method, String fields) {
        boolean body = List.of("POST", "PUT", "PATCH", "DELETE").contains(method);
        return body ? client.send(method, FORM, fields) : client.send(method, FORM + "?" + fields, null);
    }

    private static final List<String> METHODS = List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");

    // ------------------------------------------------------------------ which requests reach the form

    /**
     * The form needs a signed-on session, whatever the method: a request with no session by
     * GET, POST, PUT, PATCH, DELETE, HEAD or OPTIONS is sent to the sign-on screen and writes no
     * deck although it carries a confirmed monthly request. The user who then signs on arrives
     * on the menu, not on the form.
     */
    @Test
    void withoutASignedOnSessionEveryMethodIsSentToSignOnAndNothingIsWritten() {
        String sent = WebClient.encode(Map.of("MONTHLY", "X", "CONFIRM", "Y", "key", "ENTER"));
        for (String method : METHODS) {
            WebClient client = browser();

            WebClient.Response answer = sendBy(client, method, sent);

            assertTrue(sentToSignOn(answer), method + " is not sent to the sign-on screen (status " + answer.status() + ")");
            assertNothingWritten("after " + method + " with no session");
            assertEquals(MAIN_MENU, path(signOn(client, "USER0001").location()), "the sign-on after " + method);
        }
    }

    /**
     * A key sent with nothing else and no session is the transaction started with that key: the
     * program hands over to sign-on before it looks at the key, and sign-on answers it. Enter
     * gets 'Please enter User ID ...'; F5, F12, Clear, PA1 and PA2 get 'Invalid key pressed.
     * Please see below...'; no form, nothing written.
     */
    @Test
    void aKeySentWithoutASessionIsAnsweredBySignOn() {
        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("ENTER", ENTER_USER_ID);
        for (String key : List.of("F5", "F12", "CLEAR", "PA1", "PA2")) {
            answers.put(key, INVALID_KEY);
        }
        answers.forEach((key, message) -> {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", FORM, WebClient.encode(Map.of("key", key)));

            assertSignOnScreen(client, answer, message, key + " with no session");
            assertNothingWritten("after " + key + " with no session");
        });
    }

    /**
     * F3 sent with nothing else and no session ends on the sign-off text: no form, no menu, no
     * sign-on screen, and no session exists afterward.
     */
    @Test
    void f3SentWithoutASessionEndsOnTheSignOffText() {
        WebClient client = browser();

        WebClient.Response page = followed(client, client.send("POST", FORM, WebClient.encode(Map.of("key", "F3"))));

        assertEquals(200, page.status());
        assertNull(page.program(), "a screen is shown instead of the sign-off text");
        assertTrue(page.body().contains("data-plain-text"), "the page is not the plain text page");
        assertTrue(page.body().contains(SIGN_OFF_TEXT), "the sign-off text is not shown");
        assertTrue(sentToSignOn(client.get(FORM)), "a session that reaches the form exists after the sign-off text");
        assertNothingWritten("after F3 with no session");
    }

    /**
     * After the session ended with the F3 of the main menu, a page of the form that was kept is
     * sent back with its state and a confirmed monthly request: it is sent to the sign-on
     * screen like any request with no session, and writes nothing.
     */
    @Test
    void aPageKeptFromAnEndedSessionSubmitsNothing() {
        WebClient client = browser();
        WebClient.Response kept = arriveOnTheForm(client);
        WebClient.Response menu = followed(client, press(client, kept, "F3"));
        assertEquals("COMEN01C", menu.program(), "F3 leads to the main menu");
        Map<String, String> leave = inputs(menu);
        leave.put("key", "F3");
        followed(client, client.send("POST", MAIN_MENU, WebClient.encode(leave)));
        assertTrue(sentToSignOn(client.get(FORM)), "the F3 of the main menu did not end the session");

        WebClient.Response answer = enter(client, kept, BLANK.monthly("X").confirm("Y"));

        assertTrue(sentToSignOn(answer), "the kept page is not sent to the sign-on screen (status " + answer.status() + ")");
        assertNothingWritten("after a page kept from an ended session");
    }

    /**
     * The form is no administration route and the program tests no user type: an
     * administrator's session that asks for the form gets the same blank form, a confirmed
     * monthly request writes the same deck, and F3 leads to the main menu, the program's
     * literal target, not to the menu for administrators.
     */
    @Test
    void anAdministratorGetsTheSameFormAndF3LeadsToTheMainMenu() {
        WebClient client = browser();
        arriveOnTheMenu(client, "ADMIN001", ADMIN_MENU, "COADM01C");

        WebClient.Response page = freshForm(client, client.get(FORM));
        WebClient.Response submitted = formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK,
                MONTHLY_SUBMITTED);
        assertQueueHolds("after the administrator's request", MONTHLY_DECK);

        WebClient.Response left = press(client, submitted, "F3");
        assertTrue(left.isRedirect(), "F3 does not transfer (status " + left.status() + ")");
        assertEquals(MAIN_MENU, path(left.location()), "F3 leads to the main menu");
        assertEquals("COMEN01C", followed(client, left).program(), "the main menu is shown");
    }

    /**
     * A regular user and a user whose stored type is neither that of an administrator nor that
     * of a regular user get the same form by its address and the same deck.
     */
    @Test
    void aRegularUserAndAUserOfAnotherTypeGetTheSameFormAndDeck() throws IOException {
        for (String userId : List.of("USER0001", "TYPEX001")) {
            removeQueue(dir);
            WebClient client = browser();
            arriveOnTheMenu(client, userId, MAIN_MENU, "COMEN01C");

            WebClient.Response page = freshForm(client, client.get(FORM));
            formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);

            assertQueueHolds("after the request of " + userId, MONTHLY_DECK);
        }
    }

    /**
     * A signed-on session that opens the form by its address arrives as from the menu: the
     * blank form with no message, not 'Select a report type to print report...'. Opened again
     * after a prompt, after a refusal and after a submission it is blank again and writes
     * nothing more; parameters in the address submit nothing and transfer nowhere.
     */
    @Test
    void openingTheFormByItsAddressIsAnArrival() {
        WebClient client = browser();
        arriveOnTheMenu(client, "USER0001", MAIN_MENU, "COMEN01C");

        WebClient.Response page = freshForm(client, client.get(FORM));
        formPage(client, enter(client, page, BLANK.monthly("X")), BLANK.monthly("X"), CONFIRM_MONTHLY);
        freshForm(client, client.get(FORM));
        formPage(client, enter(client, page, CUSTOM_JANUARY.start("13", "01", "2024")),
                CUSTOM_JANUARY.start("13", "01", "2024"), START_MONTH_INVALID);
        freshForm(client, client.get(FORM));
        assertNothingWritten("after a prompt, a refusal and three arrivals");

        freshForm(client, client.get(FORM + "?MONTHLY=X&CONFIRM=Y&key=ENTER"));
        freshForm(client, client.get(FORM + "?key=F3"));
        assertNothingWritten("after addresses written by hand");

        formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);
        freshForm(client, client.get(FORM));
        assertQueueHolds("after a submission and an arrival", MONTHLY_DECK);
    }

    /**
     * A request that brings back no page of the form of this user is an arrival, whatever it
     * carries: with no state, an altered state, the state of another user's page of the form or
     * the state of another screen, a confirmed monthly request writes no deck, F3 transfers
     * nowhere and F6 gets no invalid-key message; each time the blank form.
     */
    @Test
    void aRequestThatBringsBackNoPageOfTheFormIsAnArrival() {
        WebClient other = browser();
        String ofAnotherUser = inputs(freshForm(other, takeOptionNine(other, "USER0002"))).get("state");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String own = inputs(page).get("state");
        String ofAnotherScreen = inputs(client.get(MAIN_MENU)).get("state");
        Map<String, String> states = new LinkedHashMap<>();
        states.put("no state", null);
        states.put("an empty state", "");
        states.put("an altered state", own.substring(0, own.length() - 1) + (own.endsWith("A") ? "B" : "A"));
        states.put("the state of another user's page", ofAnotherUser);
        states.put("the state of another screen", ofAnotherScreen);

        states.forEach((what, state) -> {
            for (String key : List.of("ENTER", "F3", "F6")) {
                Map<String, String> form = new LinkedHashMap<>(typed(BLANK.monthly("X").confirm("Y")));
                form.put("key", key);
                if (state != null) {
                    form.put("state", state);
                }

                WebClient.Response answer = client.send("POST", FORM, WebClient.encode(form));

                freshForm(client, answer);
                assertNothingWritten("after " + key + " with " + what);
            }
        });
    }

    // ------------------------------------------------------------------ the conversation travels with the page

    /**
     * Two pages of the form in one session are independent: one at the prompt for a monthly
     * report, the other at the prompt for a custom report. Y on the second and then on the first
     * writes two decks, the custom one first, each with its own dates, and neither page shows
     * the other's fields.
     */
    @Test
    void twoPagesOfTheFormInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client);
        Form range = BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023");
        WebClient.Response first = formPage(client, enter(client, arrived, BLANK.monthly("X")), BLANK.monthly("X"),
                CONFIRM_MONTHLY);
        WebClient.Response second = formPage(client, enter(client, freshForm(client, client.get(FORM)), range), range,
                CONFIRM_CUSTOM);

        formPage(client, answer(client, second, "ENTER", Map.of("CONFIRM", "Y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after the second page was confirmed", deck("2022-03-07", "2023-11-30"));
        formPage(client, answer(client, first, "ENTER", Map.of("CONFIRM", "Y")), BLANK, MONTHLY_SUBMITTED);

        assertQueueHolds("after both pages were confirmed", deck("2022-03-07", "2023-11-30"), MONTHLY_DECK);
    }

    /**
     * An old page sent again answers from what it sends: the confirmed monthly form posted twice
     * writes two monthly decks and is answered with the submitted message twice, as two
     * confirmed Enters are on a terminal.
     */
    @Test
    void aConfirmedFormPostedTwiceWritesTwoDecks() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);
        formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);

        assertQueueHolds("after the same page was posted twice", MONTHLY_DECK, MONTHLY_DECK);
    }

    /**
     * N on one page of the form clears that page only: another page of the same session, at its
     * prompt, still holds its request and submits it.
     */
    @Test
    void nOnOnePageLeavesAnotherPageAsItIs() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client);
        WebClient.Response first = formPage(client, enter(client, arrived, BLANK.yearly("X")), BLANK.yearly("X"),
                CONFIRM_YEARLY);
        WebClient.Response second = formPage(client, enter(client, arrived, BLANK.monthly("X")), BLANK.monthly("X"),
                CONFIRM_MONTHLY);

        formPage(client, answer(client, second, "ENTER", Map.of("CONFIRM", "N")), BLANK, NO_MESSAGE);
        assertNothingWritten("after N on one page");
        formPage(client, answer(client, first, "ENTER", Map.of("CONFIRM", "Y")), BLANK, YEARLY_SUBMITTED);

        assertQueueHolds("after Y on the other page", YEARLY_DECK);
    }

    /**
     * Values sent for the header and the message line decide nothing: a monthly request sent
     * with another program name, transaction, title, date, time and the submitted message in
     * their places gets the monthly prompt under the true header, and nothing is written.
     */
    @Test
    void valuesSentForTheHeaderAndTheMessageLineAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<String, String> sent = new LinkedHashMap<>(typed(BLANK.monthly("X")));
        sent.put("ERRMSG", MONTHLY_SUBMITTED);
        sent.put("PGMNAME", "COMEN01C");
        sent.put("TRNNAME", "XXXX");
        sent.put("TITLE01", "Tampered");
        sent.put("TITLE02", "Tampered");
        sent.put("CURDATE", "99/99/99");
        sent.put("CURTIME", "99:99:99");

        WebClient.Response answer = answer(client, page, "ENTER", sent);

        formPage(client, answer, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertNothingWritten("after a request with a made-up header");
    }

    // ------------------------------------------------------------------ a field emptied after the page showed content in it

    /**
     * A type field emptied after the page showed a character in it holds nothing: after the
     * prompt for each of the three reports, the type field sent back empty gets 'Select a report
     * type to print report...' with the field blank; for the custom report the dates are still
     * shown.
     */
    @Test
    void aTypeFieldEmptiedAfterThePromptIsNoChoice() {
        WebClient client = browser();
        WebClient.Response arrived = arriveOnTheForm(client);

        WebClient.Response monthly = formPage(client, enter(client, arrived, BLANK.monthly("X")), BLANK.monthly("X"),
                CONFIRM_MONTHLY);
        formPage(client, answer(client, monthly, "ENTER", Map.of("MONTHLY", "")), BLANK, SELECT_A_TYPE);

        WebClient.Response yearly = formPage(client, enter(client, arrived, BLANK.yearly("X")), BLANK.yearly("X"),
                CONFIRM_YEARLY);
        formPage(client, answer(client, yearly, "ENTER", Map.of("YEARLY", "")), BLANK, SELECT_A_TYPE);

        WebClient.Response custom = formPage(client, enter(client, arrived, CUSTOM_JANUARY), CUSTOM_JANUARY, CONFIRM_CUSTOM);
        formPage(client, answer(client, custom, "ENTER", Map.of("CUSTOM", "")), CUSTOM_JANUARY.custom(""), SELECT_A_TYPE);
        assertNothingWritten("after three emptied type fields");
    }

    /**
     * A confirmation emptied after it was refused holds nothing: after '"Q" is not a valid value
     * to confirm...' the field sent back empty gets the prompt again, with the field empty.
     */
    @Test
    void aConfirmationEmptiedAfterARefusalAsksAgain() {
        WebClient client = browser();
        WebClient.Response refused = formPage(client, enter(client, arriveOnTheForm(client), BLANK.monthly("X").confirm("Q")),
                BLANK.monthly("X").confirm("Q"), notAValidConfirmation("Q"));

        WebClient.Response answer = answer(client, refused, "ENTER", Map.of("CONFIRM", ""));

        formPage(client, answer, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertNothingWritten("after an emptied confirmation");
    }

    /**
     * A date field emptied after the page showed a value in it holds nothing: for each of the
     * six fields, a custom request that reached the prompt and is sent back with that field
     * empty gets that field's 'can NOT be empty' message, the field blank and the five others
     * still as shown.
     */
    @Test
    void aDateFieldEmptiedAfterThePageShowedAValueIsEmpty() {
        Map<String, String> messages = new LinkedHashMap<>();
        messages.put("SDTMM", START_MONTH_EMPTY);
        messages.put("SDTDD", START_DAY_EMPTY);
        messages.put("SDTYYYY", START_YEAR_EMPTY);
        messages.put("EDTMM", END_MONTH_EMPTY);
        messages.put("EDTDD", END_DAY_EMPTY);
        messages.put("EDTYYYY", END_YEAR_EMPTY);
        WebClient client = browser();
        WebClient.Response prompt = formPage(client, enter(client, arriveOnTheForm(client), CUSTOM_JANUARY), CUSTOM_JANUARY,
                CONFIRM_CUSTOM);

        messages.forEach((field, message) -> {
            WebClient.Response answer = answer(client, prompt, "ENTER", Map.of(field, ""));

            formPage(client, answer, CUSTOM_JANUARY.with(field, ""), message);
        });
        assertNothingWritten("after six emptied date fields");
    }

    /**
     * A start month emptied after it was refused: after 'Start Date - Not a valid Month...' for
     * 13, the field sent back empty gets 'Start Date - Month can NOT be empty...'.
     */
    @Test
    void aStartMonthEmptiedAfterItWasRefusedIsEmpty() {
        WebClient client = browser();
        Form wrong = CUSTOM_JANUARY.start("13", "01", "2024");
        WebClient.Response refused = formPage(client, enter(client, arriveOnTheForm(client), wrong), wrong, START_MONTH_INVALID);

        WebClient.Response answer = answer(client, refused, "ENTER", Map.of("SDTMM", ""));

        formPage(client, answer, wrong.start("", "01", "2024"), START_MONTH_EMPTY);
        assertNothingWritten("after an emptied start month");
    }

    // ------------------------------------------------------------------ what the ten fields may hold

    /**
     * An input left empty and an input of spaces are both blank to every test of the program:
     * no type; a type with a confirmation of one space; a custom request with a start month of
     * two spaces. Fields missing from the request altogether are blank as well.
     */
    @Test
    void emptySpacesAndMissingFieldsAreAllBlank() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, enter(client, page, BLANK.monthly(" ").yearly(" ").custom(" ")), BLANK, SELECT_A_TYPE);
        formPage(client, enter(client, page, BLANK.monthly("X").confirm(" ")), BLANK.monthly("X"), CONFIRM_MONTHLY);
        formPage(client, enter(client, page, CUSTOM_JANUARY.start("  ", "01", "2024")), CUSTOM_JANUARY.start("", "01", "2024"),
                START_MONTH_EMPTY);

        String state = inputs(page).get("state");
        formPage(client, client.send("POST", FORM, WebClient.encode(Map.of("state", state, "key", "ENTER"))), BLANK,
                SELECT_A_TYPE);
        WebClient.Response left = client.send("POST", FORM, WebClient.encode(Map.of("state", state, "key", "F3")));
        assertTrue(left.isRedirect() && MAIN_MENU.equals(path(left.location())),
                "F3 with no field of the form does not lead to the main menu (status " + left.status() + ")");
        assertNothingWritten("after blank and missing fields");
    }

    /**
     * A date shorter than its field is read as typed over the blank field: it is shown again as
     * typed while another field is refused as empty, 1 and not 01, and as two digits once all
     * six fields are filled. A value that begins with a space is taken as it is.
     */
    @Test
    void aShortDateIsShownAsTypedUntilItIsConverted() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        Form dayMissing = BLANK.custom("X").start("1", "", "24").end("2", "9", "2024");
        formPage(client, enter(client, page, dayMissing), dayMissing, START_DAY_EMPTY);
        formPage(client, enter(client, page, dayMissing.start("1", "5", "24")),
                BLANK.custom("X").start("01", "05", "0024").end("02", "09", "2024"), CONFIRM_CUSTOM);

        WebClient.Response spaced = followed(client, enter(client, page, BLANK.custom("X").start(" 1", "5", "")));
        assertEquals(START_YEAR_EMPTY, shown(spaced, "ERRMSG"), "message line");
        assertEquals(" 1", unescape(spaced.field("SDTMM")), "a leading space is kept while the field is unconverted");
        formPage(client, enter(client, page, BLANK.custom("X").start(" 1", "5 ", " 24 ").end("02", "09", "2024")),
                BLANK.custom("X").start("01", "05", "0024").end("02", "09", "2024"), CONFIRM_CUSTOM);
        assertNothingWritten("after short dates");
    }

    /**
     * A value longer than its field is cut to the characters the field can hold: XYZ in MONTHLY
     * is X; 123 in the start month is 12 and 20245 in the start year 2024; YES in the
     * confirmation is Y and submits; NO is N and clears the form.
     */
    @Test
    void valuesLongerThanTheirFieldAreCutToTheField() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, enter(client, page, BLANK.monthly("XYZ")), BLANK.monthly("X"), CONFIRM_MONTHLY);
        formPage(client, enter(client, page, CUSTOM_JANUARY.start("123", "011", "20245")),
                CUSTOM_JANUARY.start("12", "01", "2024"), CONFIRM_CUSTOM);
        formPage(client, enter(client, page, BLANK.monthly("X").confirm("NO")), BLANK, NO_MESSAGE);
        assertNothingWritten("before the confirmed request");

        formPage(client, enter(client, page, BLANK.monthly("X").confirm("YES")), BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds("after YES", MONTHLY_DECK);
    }

    /**
     * The cut is made in each of the ten fields on its own, and what is judged is what is left:
     * YEARLY 'XYZ' asks about the yearly report with X in the field; CUSTOM 'XYZ' asks about
     * the custom report; each date field with one character too many comes back as its first
     * two or four characters under the prompt; a start month of 130 is 13 and is refused as a
     * month, an end day of 320 is 32 and is refused as a day; a start day of 009 is 00 and no
     * date. With every field too long and YES, the deck carries the dates as cut.
     */
    @Test
    void aValueLongerThanItsFieldIsCutInEachOfTheTenFields() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form range = BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023");

        formPage(client, enter(client, page, BLANK.yearly("XYZ")), BLANK.yearly("X"), CONFIRM_YEARLY);
        formPage(client, enter(client, page, range.custom("XYZ")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("SDTMM", "031")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("SDTDD", "079")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("SDTYYYY", "20229")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("EDTMM", "119")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("EDTDD", "301")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("EDTYYYY", "20239")), range, CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.confirm("QY")), range.confirm("Q"), notAValidConfirmation("Q"));

        formPage(client, enter(client, page, range.with("SDTMM", "130")), range.with("SDTMM", "13"), START_MONTH_INVALID);
        formPage(client, enter(client, page, range.with("EDTDD", "320")), range.with("EDTDD", "32"), END_DAY_INVALID);
        formPage(client, enter(client, page, range.with("SDTDD", "009")), range.with("SDTDD", "00"), START_DATE_INVALID);
        formPage(client, enter(client, page, range.with("EDTMM", "001")), range.with("EDTMM", "00"), END_DATE_INVALID);
        assertNothingWritten("before the confirmed request");

        Form tooLong = new Form("", "", "XYZ", "031", "079", "20229", "119", "301", "20239", "YES");
        formPage(client, enter(client, page, tooLong), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after a request too long in every field", deck("2022-03-07", "2023-11-30"));
    }

    /**
     * Characters that mean something in a page are text: a less-than sign, an ampersand and a
     * double quote in MONTHLY and in the confirmation come back in their fields and, for the
     * confirmation, in the message between its double quotes; nothing of them is markup.
     */
    @Test
    void charactersThatMeanSomethingInAPageAreText() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        for (String character : List.of("<", ">", "&", "\"", "'")) {
            Form sent = BLANK.monthly(character).confirm(character);

            WebClient.Response shown = formPage(client, enter(client, page, sent), sent, notAValidConfirmation(character));

            if (character.equals("\"")) {
                assertFalse(shown.body().contains("value=\"\"\""), "a double quote ends the value it stands in");
            }
            if (character.equals("<")) {
                assertFalse(shown.body().contains("\"<\" is not a valid value"), "a less-than sign in the message is markup");
            }
        }
        assertNothingWritten("after characters of markup");
    }

    /**
     * Characters a terminal cannot send are data. An accented letter in a type field chooses
     * that report and comes back in the field; in the confirmation it is refused with the
     * letter in the message. A character outside ISO 8859-1 reaches the program as a question
     * mark: a euro sign or a Japanese character in MONTHLY chooses the monthly report and
     * comes back as '?', and in the confirmation it is refused with '"?" is not a valid value
     * to confirm...' and '?' in the field. No answer is an error page and nothing is written.
     */
    @Test
    void charactersATerminalCannotSendAreData() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, enter(client, page, BLANK.yearly("\u00e9")), BLANK.yearly("\u00e9"), CONFIRM_YEARLY);
        formPage(client, enter(client, page, BLANK.monthly("X").confirm("\u00e9")), BLANK.monthly("X").confirm("\u00e9"),
                notAValidConfirmation("\u00e9"));
        for (String character : List.of("\u20ac", "\u65e5")) {
            formPage(client, enter(client, page, BLANK.monthly(character)), BLANK.monthly("?"), CONFIRM_MONTHLY);
            formPage(client, enter(client, page, BLANK.custom(character).start("01", "", "")), BLANK.custom("?").start("01", "", ""),
                    START_DAY_EMPTY);
            formPage(client, enter(client, page, BLANK.monthly(character).confirm(character)), BLANK.monthly("?").confirm("?"),
                    notAValidConfirmation("?"));
            formPage(client, enter(client, page, BLANK.yearly("X").confirm(character)), BLANK.yearly("X").confirm("?"),
                    notAValidConfirmation("?"));
        }
        assertNothingWritten("after characters a terminal cannot send");
    }

    /**
     * A control character is a character: a tab or a bell character in MONTHLY is not blank,
     * so the monthly report is chosen and its prompt shown; in the confirmation it is neither
     * blank nor one of Y, y, N and n, so it is refused with the character between the double
     * quotes of the message. Where the page shows such a character it shows a blank, as a
     * terminal does, in the field and in the message: '" " is not a valid value to
     * confirm...'. Nothing is written.
     */
    @Test
    void aControlCharacterIsNeitherBlankNorAConfirmation() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        for (String character : List.of("\t", "\u0007")) {
            String what = "the character " + (int) character.charAt(0);

            WebClient.Response chosen = followed(client, enter(client, page, BLANK.monthly(character)));
            assertEquals(200, chosen.status(), what);
            assertEquals("CORPT00C", chosen.program(), what + ": the form is shown");
            assertEquals(CONFIRM_MONTHLY, asATerminalShows(chosen, "ERRMSG", character), what + " in MONTHLY chooses the report");
            assertOnlyBlanksShown(chosen, character, what + " in MONTHLY");
            assertPageState(chosen, CONFIRM_MONTHLY);

            WebClient.Response refused = followed(client, enter(client, page, BLANK.monthly(character).confirm(character)));
            assertEquals(200, refused.status(), what);
            assertEquals("CORPT00C", refused.program(), what + ": the form is shown");
            assertEquals(notAValidConfirmation(" "), asATerminalShows(refused, "ERRMSG", character),
                    what + " in the confirmation is refused with the character in the message");
            assertOnlyBlanksShown(refused, character, what + " in MONTHLY and in the confirmation");
            assertPageState(refused, notAValidConfirmation(" "));
        }
        assertNothingWritten("after control characters");
    }

    /** What a field or the message line shows, a control character read as the blank a terminal shows in its place. */
    private static String asATerminalShows(WebClient.Response page, String field, String controlCharacter) {
        String value = page.field(field);
        assertNotNull(value, "the page has no element for " + field);
        return unescape(value).replace(controlCharacter, " ").stripTrailing();
    }

    /** Asserts that each of the ten fields shows nothing but blanks, a control character counted as one. */
    private static void assertOnlyBlanksShown(WebClient.Response page, String controlCharacter, String when) {
        for (String field : INPUT_FIELDS) {
            assertEquals("", asATerminalShows(page, field, controlCharacter), "what " + field + " shows with " + when);
        }
    }

    /**
     * One date field of a custom report holding what is no number, the other five those of 1
     * January to 31 January 2024.
     *
     * @param field the field
     * @param typed what it holds
     * @param digits the digits of that value in order, with zeros before them
     * @param message the answer those digits get
     */
    private record NoNumber(String field, String typed, String digits, String message) {}

    /**
     * What is no number in a date field never fails the request and never reaches the user as
     * typed. The program stores whatever the conversion gives as two or four digits before it
     * tests the field, so the field is digits again in every answer; which digits the source
     * does not say, and here they are the digits of the value in order, with zeros before
     * them, none giving zero. The answer is the one those digits get: a month or a day of 00
     * is no date; 01, 03 and 09 lead to the prompt; a year of 0204, 0224, 0012 or 0024 is accepted
     * as that year. The five other fields come back as they were, no answer says a month, a
     * day or a year is not valid, and nothing is written.
     */
    @Test
    void whatIsNoNumberInADateFieldComesBackAsDigitsAndIsJudgedAsThem() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        List<NoNumber> forms = List.of(
                new NoNumber("SDTMM", "AB", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "XX", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "/", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "-", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "+", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "$", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", ".", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "**", "00", START_DATE_INVALID),
                new NoNumber("SDTMM", "A1", "01", CONFIRM_CUSTOM),
                new NoNumber("SDTMM", "1A", "01", CONFIRM_CUSTOM),
                new NoNumber("SDTMM", "9X", "09", CONFIRM_CUSTOM),
                new NoNumber("SDTDD", "AB", "00", START_DATE_INVALID),
                new NoNumber("SDTDD", "/", "00", START_DATE_INVALID),
                new NoNumber("SDTDD", "**", "00", START_DATE_INVALID),
                new NoNumber("SDTDD", "A1", "01", CONFIRM_CUSTOM),
                new NoNumber("SDTDD", "1A", "01", CONFIRM_CUSTOM),
                new NoNumber("SDTDD", "X9", "09", CONFIRM_CUSTOM),
                new NoNumber("SDTYYYY", "20X4", "0204", CONFIRM_CUSTOM),
                new NoNumber("SDTYYYY", "2 24", "0224", CONFIRM_CUSTOM),
                new NoNumber("SDTYYYY", "+-12", "0012", CONFIRM_CUSTOM),
                new NoNumber("SDTYYYY", "A24B", "0024", CONFIRM_CUSTOM),
                new NoNumber("EDTMM", "AB", "00", END_DATE_INVALID),
                new NoNumber("EDTMM", "/", "00", END_DATE_INVALID),
                new NoNumber("EDTMM", "1A", "01", CONFIRM_CUSTOM),
                new NoNumber("EDTMM", "A3", "03", CONFIRM_CUSTOM),
                new NoNumber("EDTDD", "AB", "00", END_DATE_INVALID),
                new NoNumber("EDTDD", "/", "00", END_DATE_INVALID),
                new NoNumber("EDTDD", "1A", "01", CONFIRM_CUSTOM),
                new NoNumber("EDTDD", "A9", "09", CONFIRM_CUSTOM),
                new NoNumber("EDTYYYY", "20X4", "0204", CONFIRM_CUSTOM),
                new NoNumber("EDTYYYY", "2 24", "0224", CONFIRM_CUSTOM),
                new NoNumber("EDTYYYY", "+-12", "0012", CONFIRM_CUSTOM),
                new NoNumber("EDTYYYY", "A24B", "0024", CONFIRM_CUSTOM));

        for (NoNumber form : forms) {
            formPage(client, enter(client, page, CUSTOM_JANUARY.with(form.field(), form.typed())),
                    CUSTOM_JANUARY.with(form.field(), form.digits()), form.message());
        }
        assertNothingWritten("after date fields that hold no number");
    }

    /**
     * A year with no digit in it is the year 0000 and is judged as that year, which the date
     * routine lets through like every year before 15 October 1582: letters, a mark alone and
     * two signs in either year come back as 0000 under 'Please confirm to print the Custom
     * report...', never as the characters typed and never under 'Not a valid Year...' or 'Not
     * a valid date...'. Confirmed, such a request is submitted and the deck carries the year
     * 0000 in the date whose year held no digit. With digits in five fields and what is no
     * number in the sixth, a confirmation of Q is refused with all six fields as digits and
     * nothing more is written.
     */
    @Test
    void aYearWithNoDigitIsTheYearZeroAndGoesIntoTheDeck() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        for (String field : List.of("SDTYYYY", "EDTYYYY")) {
            for (String typed : List.of("ABCD", "/", "+-")) {
                formPage(client, enter(client, page, CUSTOM_JANUARY.with(field, typed)), CUSTOM_JANUARY.with(field, "0000"),
                        CONFIRM_CUSTOM);
            }
        }
        assertNothingWritten("after years with no digit and no confirmation");

        formPage(client, enter(client, page, CUSTOM_JANUARY.with("SDTYYYY", "ABCD").confirm("Y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after a confirmed request whose start year held no digit", deck("0000-01-01", "2024-01-31"));
        formPage(client, enter(client, page, CUSTOM_JANUARY.with("EDTYYYY", "/").confirm("y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after a confirmed request whose end year held no digit", deck("0000-01-01", "2024-01-31"),
                deck("2024-01-01", "0000-01-31"));

        formPage(client, enter(client, page, CUSTOM_JANUARY.start("1A", "X9", "20X4").confirm("Q")),
                CUSTOM_JANUARY.start("01", "09", "0204").confirm("Q"), notAValidConfirmation("Q"));
        assertQueueHolds("after a refused confirmation", deck("0000-01-01", "2024-01-31"), deck("2024-01-01", "0000-01-31"));
    }

    /**
     * A year that held no digit is the year 0000 in what the date routine says to it as well:
     * with that year the routine answers for the year alone, before 15 October 1582, and lets
     * the date through whatever its month and day. A start date of 02/30 and an end date of a
     * month with no digit and the day 31, each with a year that holds no digit, get 'Please
     * confirm to print the Custom report...' with the year shown as 0000 and the month as
     * typed or as 00. The program's own checks come first: a month of 13 with such a year is
     * 'Start Date - Not a valid Month...'. Nothing is written by these. Confirmed, a request
     * from 04/31 of a year with no digit is submitted and the deck carries 0000-04-31.
     */
    @Test
    void aYearWithNoDigitIsLetThroughWhateverItsMonthAndDay() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        formPage(client, enter(client, page, CUSTOM_JANUARY.start("02", "30", "ABCD")),
                CUSTOM_JANUARY.start("02", "30", "0000"), CONFIRM_CUSTOM);
        formPage(client, enter(client, page, CUSTOM_JANUARY.end("AB", "31", "/")), CUSTOM_JANUARY.end("00", "31", "0000"),
                CONFIRM_CUSTOM);
        formPage(client, enter(client, page, CUSTOM_JANUARY.start("13", "01", "ABCD").confirm("Y")),
                CUSTOM_JANUARY.start("13", "01", "0000").confirm("Y"), START_MONTH_INVALID);
        assertNothingWritten("after dates with a year that holds no digit and no confirmation that counts");

        formPage(client, enter(client, page, CUSTOM_JANUARY.start("04", "31", "+-").confirm("Y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after a confirmed request from 04/31 of a year with no digit", deck("0000-04-31", "2024-01-31"));
    }

    /**
     * A text shorter than its date field, with nothing said about the positions behind it, is
     * read as typed over the blanks of the field, also when the page showed a value in the
     * field and the user emptied it first: after 'Start Date - Not a valid Month...' for 13,
     * the month sent back as 1 with the day emptied is shown as 1, not 01, under 'Start Date -
     * Day can NOT be empty...'. The characters a terminal delivers for a field sent short, the
     * digits moved to the right behind zeros, are answered from those characters when they are
     * typed in full: 01 and 0024 are shown as typed while the day is missing and after an
     * invalid key, and a day of a zero and a space is not blank but the day 00, which is no
     * date. Nothing is written.
     */
    @Test
    void aShortDateIsNeverMovedToTheRightAndADateSentInFullIsReadAsItStands() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form wrong = CUSTOM_JANUARY.start("13", "01", "2024");
        WebClient.Response refused = formPage(client, enter(client, page, wrong), wrong, START_MONTH_INVALID);

        formPage(client, answer(client, refused, "ENTER", Map.of("SDTMM", "1", "SDTDD", "")), wrong.start("1", "", "2024"),
                START_DAY_EMPTY);
        formPage(client, answer(client, refused, "F5", Map.of("SDTMM", "1", "EDTYYYY", "24")),
                wrong.start("1", "01", "2024").end("01", "31", "24"), INVALID_KEY);

        Form inFull = BLANK.custom("X").start("01", "", "2024").end("02", "09", "0024");
        formPage(client, enter(client, page, inFull), inFull, START_DAY_EMPTY);
        formPage(client, answer(client, page, "F5", typed(inFull)), inFull, INVALID_KEY);
        formPage(client, enter(client, page, inFull.start("01", "0 ", "2024")), inFull.start("01", "00", "2024"),
                START_DATE_INVALID);
        assertNothingWritten("after short dates and dates sent in full");
    }

    /** A position of a field that holds nothing, as a request says it: the null a terminal leaves there. */
    private static final String NOTHING = "\u0000";

    /**
     * One date field sent short on a custom request for 03/07/2022 to 11/30/2023, and another
     * field emptied so that the answer shows the fields before they are converted.
     *
     * @param field the field sent short
     * @param sent its characters, a null in each position that holds nothing
     * @param received what the program receives for it: the characters behind zeros
     * @param emptied the field sent with nothing in it
     * @param message the answer: that the emptied field cannot be empty
     */
    private record SentShort(String field, String sent, String received, String emptied, String message) {}

    /**
     * A date field sent short reaches the program moved to the right behind zeros. A terminal
     * does not send the positions of a field that hold nothing, as after a digit typed into a
     * field emptied with Erase EOF, and map CORPT0A, whose six date fields are numeric and name
     * no justification, fills such a field from the right with zeros. A request says that a
     * position holds nothing with a null character in it.
     *
     * <p>Each of the six fields sent as its digits and nulls is shown as the digits behind
     * zeros while another field is refused as empty, where the same digits typed over the
     * blanks of the field are shown as typed: 1 as 01, 5 as 05, 24 as 0024, 5 as 0005, 999 as
     * 0999, also with the null in front of the digit. All six sent short come back in that form
     * after an invalid key, with the prompt of a monthly report, which does not read them, and
     * when no report type is chosen. One space sent short is a zero and a space: not blank, so
     * the field after it is the one refused as empty, and with all six fields filled it is the
     * month or day 00, which is no date, and in a year the year 0000, which is accepted. A
     * field of nulls only holds nothing and is refused as empty. Nothing is written by any of
     * these. A confirmed request with all six fields sent short writes the deck with the
     * digits.
     */
    @Test
    void aDateFieldSentShortArrivesMovedToTheRightBehindZeros() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form range = BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023");
        List<SentShort> forms = List.of(
                new SentShort("SDTMM", "1" + NOTHING, "01", "SDTDD", START_DAY_EMPTY),
                new SentShort("SDTMM", NOTHING + "7", "07", "SDTDD", START_DAY_EMPTY),
                new SentShort("SDTDD", "5" + NOTHING, "05", "SDTYYYY", START_YEAR_EMPTY),
                new SentShort("SDTYYYY", "24" + NOTHING + NOTHING, "0024", "EDTMM", END_MONTH_EMPTY),
                new SentShort("SDTYYYY", "5" + NOTHING + NOTHING + NOTHING, "0005", "EDTMM", END_MONTH_EMPTY),
                new SentShort("SDTYYYY", "999" + NOTHING, "0999", "EDTMM", END_MONTH_EMPTY),
                new SentShort("EDTMM", "2" + NOTHING, "02", "EDTDD", END_DAY_EMPTY),
                new SentShort("EDTDD", "9" + NOTHING, "09", "EDTYYYY", END_YEAR_EMPTY),
                new SentShort("EDTDD", NOTHING + "9", "09", "EDTYYYY", END_YEAR_EMPTY),
                new SentShort("EDTYYYY", "24" + NOTHING + NOTHING, "0024", "SDTMM", START_MONTH_EMPTY),
                new SentShort("EDTYYYY", NOTHING + "24" + NOTHING, "0024", "SDTMM", START_MONTH_EMPTY),
                new SentShort("EDTYYYY", "5" + NOTHING + NOTHING + NOTHING, "0005", "EDTDD", END_DAY_EMPTY),
                new SentShort("EDTYYYY", "999" + NOTHING, "0999", "EDTDD", END_DAY_EMPTY));

        for (SentShort form : forms) {
            formPage(client, enter(client, page, range.with(form.field(), form.sent()).with(form.emptied(), "")),
                    range.with(form.field(), form.received()).with(form.emptied(), ""), form.message());
        }

        Form allShort = BLANK.start("1" + NOTHING, "5" + NOTHING, "24" + NOTHING + NOTHING)
                .end("2" + NOTHING, "9" + NOTHING, "24" + NOTHING + NOTHING);
        Form allReceived = BLANK.start("01", "05", "0024").end("02", "09", "0024");
        formPage(client, answer(client, page, "F5", typed(allShort.custom("X"))), allReceived.custom("X"), INVALID_KEY);
        formPage(client, enter(client, page, allShort.monthly("X")), allReceived.monthly("X"), CONFIRM_MONTHLY);
        formPage(client, enter(client, page, allShort), allReceived, SELECT_A_TYPE);

        String space = " " + NOTHING;
        formPage(client, enter(client, page, range.with("SDTMM", space).with("SDTDD", "")),
                range.with("SDTMM", "0").with("SDTDD", ""), START_DAY_EMPTY);
        formPage(client, enter(client, page, range.with("SDTMM", space)), range.with("SDTMM", "00"), START_DATE_INVALID);
        formPage(client, enter(client, page, range.with("SDTDD", space)), range.with("SDTDD", "00"), START_DATE_INVALID);
        formPage(client, enter(client, page, range.with("EDTMM", space)), range.with("EDTMM", "00"), END_DATE_INVALID);
        formPage(client, enter(client, page, range.with("EDTDD", space)), range.with("EDTDD", "00"), END_DATE_INVALID);
        String spaceInAYear = " " + NOTHING + NOTHING + NOTHING;
        formPage(client, enter(client, page, range.with("SDTYYYY", spaceInAYear).with("EDTMM", "")),
                range.with("SDTYYYY", "000").with("EDTMM", ""), END_MONTH_EMPTY);
        formPage(client, enter(client, page, range.with("SDTYYYY", spaceInAYear)), range.with("SDTYYYY", "0000"),
                CONFIRM_CUSTOM);
        formPage(client, enter(client, page, range.with("EDTYYYY", spaceInAYear)), range.with("EDTYYYY", "0000"),
                CONFIRM_CUSTOM);

        formPage(client, enter(client, page, range.with("SDTMM", NOTHING + NOTHING)), range.with("SDTMM", ""),
                START_MONTH_EMPTY);
        formPage(client, enter(client, page, range.with("EDTYYYY", NOTHING + NOTHING + NOTHING + NOTHING)),
                range.with("EDTYYYY", ""), END_YEAR_EMPTY);
        assertNothingWritten("after date fields sent short and not confirmed");

        formPage(client, enter(client, page, allShort.custom("X")), allReceived.custom("X"), CONFIRM_CUSTOM);
        assertNothingWritten("after the prompt for a request sent short");
        formPage(client, enter(client, page, allShort.custom("X").confirm("Y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after a confirmed request sent short", deck("0024-01-05", "0024-02-09"));
    }

    /**
     * A queue file that takes five records and then is full is answered on the form page with
     * status 200 and 'Unable to Write TDQ (JOBS)...', the request kept in its fields: the five
     * records written before the failure stay in the file, in order and with no end mark, and
     * nothing of the sixth is written. The same page sent again is refused again and writes
     * nothing. Once the file has room, the page submits: the whole deck behind the five
     * records.
     */
    @Test
    void aQueueFileThatFillsUpInTheMiddleOfADeckKeepsWhatWasWritten() throws IOException {
        String firstFive = firstRecords(MONTHLY_DECK, 5);
        assertEquals("//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,\n// NOTIFY=&SYSUID\n//*\n"
                + "//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')\n//*\n", firstFive, "the first five records of a deck");
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        try {
            leaveRoomFor(queueFile(dir), firstFive);

            WebClient.Response refused = enter(client, page, BLANK.monthly("X").confirm("Y"));
            assertEquals(200, refused.status(), "status of the refused request");
            formPage(client, refused, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
            assertFilledWith(queueFile(dir), firstFive);

            formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK.monthly("X").confirm("Y"),
                    UNABLE_TO_WRITE);
            assertFilledWith(queueFile(dir), firstFive);

            removeIfFull(queueFile(dir));
            Files.write(queueFile(dir), firstFive.getBytes(StandardCharsets.ISO_8859_1));
            formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);
            assertQueueHolds("after the queue had room again", firstFive, MONTHLY_DECK);
        } finally {
            removeIfFull(queueFile(dir));
        }
    }

    /**
     * A key that is missing, empty or unknown is the any-other-key arm: 'Invalid key pressed.
     * Please see below...' on the form, the confirmed request kept in its fields, nothing
     * written. Key names in another case or with spaces are no key the program handles.
     */
    @Test
    void aMissingEmptyOrUnknownKeyIsAnsweredAsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form confirmed = BLANK.monthly("X").confirm("Y");
        List<String> keys = new ArrayList<>(List.of("", "F25", "F0", "ENTER ", "enter", "f3", "PF3", "F3 ", "<script>"));
        keys.add(null);

        for (String key : keys) {
            WebClient.Response answer = answer(client, page, key, typed(confirmed));

            formPage(client, answer, confirmed, INVALID_KEY);
        }
        assertNothingWritten("after keys the program does not handle");
    }

    /**
     * F1, F2 and F4 to F24, sent with a confirmed request, each get the invalid-key message
     * with the request kept, and nothing is written.
     */
    @Test
    void everyOtherFunctionKeyIsAnInvalidKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form confirmed = BLANK.yearly("X").confirm("Y");

        for (int key = 1; key <= 24; key++) {
            if (key != 3) {
                formPage(client, answer(client, page, "F" + key, typed(confirmed)), confirmed, INVALID_KEY);
            }
        }
        assertNothingWritten("after every other function key");
    }

    /**
     * Clear, PA1 and PA2 have no button; sent as a terminal sends them, the key and no field,
     * each is answered with the invalid-key message on the blank form, and a confirmed request
     * sent beside the key is not read.
     */
    @Test
    void clearPa1AndPa2HaveNoButtonAndEmptyTheForm() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("data-key=\"" + key + "\"").matcher(page.body()).find(), "the page has a button for " + key);
            formPage(client, keyAlone(client, page, key), BLANK, INVALID_KEY);
            formPage(client, answer(client, page, key, typed(BLANK.monthly("X").confirm("Y"))), BLANK, INVALID_KEY);
        }
        assertNothingWritten("after Clear, PA1 and PA2");
    }

    /**
     * A field posted twice uses one value and does not fail; parameters the form does not know
     * are ignored.
     */
    @Test
    void aFieldPostedTwiceAndUnknownParametersDoNotFail() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        String body = WebClient.encode(Map.of("state", inputs(page).get("state"), "key", "ENTER", "NOSUCHFIELD", "Y",
                "CONFIRM2", "Y")) + "&MONTHLY=X&MONTHLY=X";

        WebClient.Response answer = client.send("POST", FORM, body);

        formPage(client, answer, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertNothingWritten("after a field posted twice");
    }

    /**
     * No input makes the route fail: every hostile answer to a page of the form, on the blank
     * form, at the prompt and after a refusal, gets a page of the application.
     */
    @Test
    void hostileAnswersToAPageOfTheFormGetAPage() {
        HostileInput.assertEveryAnswerGetsAPage("CORPT00C", FORM,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM));
        HostileInput.assertEveryAnswerGetsAPage("CORPT00C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", Map.of("MONTHLY", "X")));
        HostileInput.assertEveryAnswerGetsAPage("CORPT00C", FORM,
                () -> HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", FORM).get()
                        .answer(FORM, "ENTER", Map.of("CUSTOM", "X", "SDTMM", "13")));
    }

    // ------------------------------------------------------------------ kind, cursor and what the page holds

    /**
     * The kind of each message and the cursor of each answer. Green, a success, only for the
     * three submitted messages; red, an error, for every other message, the prompts included;
     * no kind on an empty message line. The cursor in the confirmation for a prompt and a
     * refused confirmation, in the date field a message names, in the month for a date no
     * calendar has, in MONTHLY otherwise. No field is ever marked in error.
     */
    @Test
    void theKindOfEachMessageAndTheCursorOfEachAnswer() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map<Form, String> answers = new LinkedHashMap<>();
        answers.put(BLANK, SELECT_A_TYPE);
        answers.put(BLANK.monthly("X"), CONFIRM_MONTHLY);
        answers.put(BLANK.yearly("X"), CONFIRM_YEARLY);
        answers.put(CUSTOM_JANUARY, CONFIRM_CUSTOM);
        answers.put(BLANK.monthly("X").confirm("Q"), notAValidConfirmation("Q"));
        answers.put(CUSTOM_JANUARY.start("", "01", "2024"), START_MONTH_EMPTY);
        answers.put(CUSTOM_JANUARY.start("01", "", "2024"), START_DAY_EMPTY);
        answers.put(CUSTOM_JANUARY.start("01", "01", ""), START_YEAR_EMPTY);
        answers.put(CUSTOM_JANUARY.end("", "31", "2024"), END_MONTH_EMPTY);
        answers.put(CUSTOM_JANUARY.end("01", "", "2024"), END_DAY_EMPTY);
        answers.put(CUSTOM_JANUARY.end("01", "31", ""), END_YEAR_EMPTY);
        answers.put(CUSTOM_JANUARY.start("13", "01", "2024"), START_MONTH_INVALID);
        answers.put(CUSTOM_JANUARY.start("01", "32", "2024"), START_DAY_INVALID);
        answers.put(CUSTOM_JANUARY.end("13", "31", "2024"), END_MONTH_INVALID);
        answers.put(CUSTOM_JANUARY.end("01", "32", "2024"), END_DAY_INVALID);
        answers.put(CUSTOM_JANUARY.start("02", "30", "2024"), START_DATE_INVALID);
        answers.put(CUSTOM_JANUARY.end("02", "30", "2024"), END_DATE_INVALID);
        answers.put(CUSTOM_JANUARY.start("01", "00", "2024"), START_DATE_INVALID);

        answers.forEach((sent, message) -> formPage(client, enter(client, page, sent), sent, message));
        formPage(client, press(client, page, "F5"), BLANK, INVALID_KEY);
        formPage(client, enter(client, page, BLANK.monthly("X").confirm("N")), BLANK, NO_MESSAGE);
        assertNothingWritten("before the three submissions");

        WebClient.Response submitted = formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK,
                MONTHLY_SUBMITTED);
        formPage(client, enter(client, page, BLANK.yearly("X").confirm("y")), BLANK, YEARLY_SUBMITTED);
        formPage(client, enter(client, page, CUSTOM_JANUARY.confirm("Y")), BLANK, CUSTOM_SUBMITTED);
        formPage(client, press(client, submitted, "ENTER"), BLANK, SELECT_A_TYPE);
        assertQueueHolds("after the three submissions", MONTHLY_DECK, YEARLY_DECK, deck("2024-01-01", "2024-01-31"));
    }

    /**
     * The page holds the seventeen fields of the map, each once, and its texts: the ten fields
     * are inputs that take as many characters as the map gives them, each with a label a person
     * can read; the other seven are no inputs. Enter and F3, the keys the program handles, have
     * a button; every function key posts the form.
     */
    @Test
    void thePageCarriesEveryFieldTextAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        MapConformance.assertPage("CORPT00C", page.body());
        for (String field : PROTECTED_FIELDS) {
            assertFalse(tag(page, field).toLowerCase().startsWith("<input"), field + " is an input");
        }
        LENGTHS.forEach((field, length) -> {
            String input = tag(page, field);
            assertTrue(input.toLowerCase().startsWith("<input"), field + " is no input");
            assertEquals(String.valueOf(length), attribute(input, "maxlength"), "characters " + field + " holds");
            assertEquals("text", attribute(input, "type"), field + " is an ordinary text input");
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                    .matcher(page.body());
            assertTrue(label.find(), field + " has no label");
            assertFalse(label.group(1).isBlank(), field + " has an empty label");
            assertFalse(label.group(1).contains(field), field + " is labeled with its map name");
        });
        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Transaction Reports", "Monthly (Current Month)",
                "Yearly (Current Year)", "Custom (Date Range)", "Start Date :", "End Date :", "(MM/DD/YYYY)",
                "The Report will be submitted for printing. Please confirm:", "(Y/N)", "ENTER=Continue F3=Back")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        assertEquals(2, Pattern.compile(Pattern.quote("(MM/DD/YYYY)")).matcher(text).results().count(),
                "the date pattern stands behind each of the two dates");
        for (String key : List.of("ENTER", "F3")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
    }

    /**
     * After every answer each field shows what the original shows: a type field and the
     * confirmation exactly as typed, small letters, digits and marks included; the date fields
     * as received before the conversion and as digits with leading zeros after it; all ten
     * blank after a submission and after N.
     */
    @Test
    void fieldsComeBackAsTheOriginalShowsThem() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        Form asTyped = BLANK.monthly("x").yearly("y").custom("z").start("7", "", "").end("", "", "ab").confirm("q");
        formPage(client, enter(client, page, asTyped), asTyped, notAValidConfirmation("q"));
        Form junk = BLANK.yearly("9").start("99", "AB", "1").end("", "5", "ZZZZ");
        formPage(client, enter(client, page, junk), junk, CONFIRM_YEARLY);
        Form unconverted = BLANK.custom("?").start("1", "5", "24").end("2", "9", "");
        formPage(client, enter(client, page, unconverted), unconverted, END_YEAR_EMPTY);
        formPage(client, enter(client, page, unconverted.end("2", "9", "24").confirm("k")),
                BLANK.custom("?").start("01", "05", "0024").end("02", "09", "0024").confirm("k"), notAValidConfirmation("k"));
        formPage(client, enter(client, page, unconverted.end("2", "9", "24").confirm("n")), BLANK, NO_MESSAGE);
        assertNothingWritten("before the submission");

        formPage(client, enter(client, page, unconverted.end("2", "9", "24").confirm("y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("after the submission", deck("0024-01-05", "0024-02-09"));
    }

    // ------------------------------------------------------------------ the transfers and the session

    /**
     * The menu hands the form nothing but itself, and F3 hands the menu the form as its caller:
     * the transfer from option 9 names COMEN01C as the program handing over; the transfer of F3
     * leads to the main menu's address and names CORPT00C; neither carries an account, a card or
     * a selection. Enter never transfers: every Enter is answered with the form.
     */
    @Test
    @SuppressWarnings("unchecked")
    void theTransfersToAndFromTheForm() {
        WebClient client = browser();

        WebClient.Response arrival = takeOptionNine(client, "USER0001");
        Map<String, Object> arriving = handedOver(arrival);
        assertEquals("CORPT00C", arriving.get("to"), "target of option 9");
        assertEquals("USER0001", arriving.get("user"), "user handed on");
        assertEquals("COMEN01C", ((Map<String, Object>) arriving.get("handover")).get("fromProgram"), "program handing over");
        WebClient.Response page = freshForm(client, arrival);

        for (Form sent : List.of(BLANK, BLANK.monthly("X"), CUSTOM_JANUARY, BLANK.monthly("X").confirm("N"),
                BLANK.monthly("X").confirm("Y"))) {
            WebClient.Response answer = enter(client, page, sent);
            assertEquals(200, answer.status(), "Enter is answered with a page, not a transfer");
            assertEquals("CORPT00C", answer.program(), "Enter is answered with the form");
        }

        WebClient.Response leaving = press(client, page, "F3");
        assertTrue(leaving.isRedirect(), "F3 does not transfer (status " + leaving.status() + ")");
        assertEquals(MAIN_MENU, path(leaving.location()), "F3 leads to the main menu");
        Map<String, Object> left = handedOver(leaving);
        assertEquals("COMEN01C", left.get("to"), "target of F3");
        assertEquals("USER0001", left.get("user"), "user handed back");
        Map<String, Object> handover = (Map<String, Object>) left.get("handover");
        assertEquals("CORPT00C", handover.get("fromProgram"), "program handing over");
        assertEquals("", handover.get("accountId"), "no account is handed over");
        assertEquals("", handover.get("cardNumber"), "no card is handed over");
        assertEquals("", handover.get("selected"), "no selection is handed over");
        WebClient.Response menu = followed(client, leaving);
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        assertEquals("", shown(menu, "ERRMSG"), "the main menu has no message");
        assertEquals("", shown(menu, "OPTION"), "the main menu has no option");
    }

    /**
     * No answer of the form starts, ends or changes the session: after the arrival, a refusal,
     * a prompt, a submission, a queue that cannot be written, an invalid key, Clear and the
     * transfer to the main menu the session id is the one the sign-on gave, no answer sets a
     * session cookie, and no session id is in a page or an address.
     */
    @Test
    void noAnswerOfTheFormChangesTheSession() throws IOException {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Map.Entry<String, String> session = session(client);
        assertNotNull(session, "the sign-on gave no session");
        List<WebClient.Response> answers = new ArrayList<>();

        answers.add(enter(client, page, BLANK));
        answers.add(enter(client, page, BLANK.monthly("X")));
        answers.add(enter(client, page, BLANK.monthly("X").confirm("Q")));
        answers.add(enter(client, page, BLANK.monthly("X").confirm("N")));
        answers.add(enter(client, page, BLANK.monthly("X").confirm("Y")));
        removeQueue(dir);
        Files.createDirectory(queueFile(dir));
        answers.add(enter(client, page, BLANK.yearly("X").confirm("Y")));
        removeQueue(dir);
        answers.add(press(client, page, "F9"));
        answers.add(keyAlone(client, page, "CLEAR"));
        answers.add(keyAlone(client, page, "PA1"));
        answers.add(press(client, page, "F3"));

        for (WebClient.Response answer : answers) {
            assertTrue(answer.headers().getOrDefault("set-cookie", List.of()).stream()
                    .noneMatch(cookie -> cookie.toUpperCase().contains("SESSION")), "an answer of the form sets a session cookie");
            assertFalse(answer.body().contains(session.getValue()), "a page carries the session id");
            assertFalse(answer.location().toLowerCase().contains("jsessionid")
                    || answer.location().contains(session.getValue()), "an address carries the session id: " + answer.location());
        }
        assertEquals(session, session(client), "the session after the answers of the form");
        assertEquals("COMEN01C", client.get(MAIN_MENU).program(), "the user is still signed on");
        freshForm(client, client.get(FORM));
    }

    // ------------------------------------------------------------------ the queue as a file

    /**
     * The queue file does not exist until the first deck creates it; every later deck is
     * appended; a request that writes nothing leaves the file as it is, absent if it was absent;
     * content another submission left is neither read nor rewritten. Each record is in the file
     * without the spaces that fill it to 80 characters, followed by a line feed: 341 bytes for
     * one deck.
     */
    @Test
    void theQueueFileIsCreatedByTheFirstDeckAndOnlyAppendedTo() throws IOException {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        formPage(client, enter(client, page, BLANK.monthly("X")), BLANK.monthly("X"), CONFIRM_MONTHLY);
        formPage(client, press(client, page, "F5"), BLANK, INVALID_KEY);
        assertNothingWritten("after a prompt and an invalid key");

        formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED);
        assertEquals(341, Files.size(queueFile(dir)), "bytes of one deck");
        assertQueueHolds("after the first deck", MONTHLY_DECK);
        formPage(client, enter(client, page, BLANK), BLANK, SELECT_A_TYPE);
        assertQueueHolds("after a refusal", MONTHLY_DECK);
        formPage(client, enter(client, page, BLANK.yearly("X").confirm("Y")), BLANK, YEARLY_SUBMITTED);
        assertQueueHolds("after the second deck", MONTHLY_DECK, YEARLY_DECK);

        Files.write(queueFile(dir), "A LINE OF ANOTHER JOB\n".getBytes(StandardCharsets.ISO_8859_1));
        formPage(client, enter(client, page, CUSTOM_JANUARY.confirm("Y")), BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds("behind what the queue held", "A LINE OF ANOTHER JOB\n", deck("2024-01-01", "2024-01-31"));
    }

    /**
     * Submissions at the same moment do not mix their records: sixteen confirmed requests sent
     * together, with different dates, leave sixteen whole decks, the seventeen records of each
     * together and in order.
     */
    @Test
    void submissionsAtTheSameMomentDoNotMixTheirRecords() throws Exception {
        List<String> expected = new ArrayList<>();
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int n = 1; n <= 16; n++) {
            String day = String.format("%02d", n);
            expected.add(deck("2022-03-" + day, "2023-11-" + day));
            WebClient client = browser();
            WebClient.Response page = arriveOnTheForm(client);
            Form sent = BLANK.custom("X").start("03", day, "2022").end("11", day, "2023").confirm("Y");
            requests.add(() -> enter(client, page, sent).status());
        }
        ExecutorService together = Executors.newFixedThreadPool(requests.size());
        try {
            for (Future<Integer> status : together.invokeAll(requests)) {
                assertEquals(200, status.get(), "status of a submission");
            }
        } finally {
            together.shutdownNow();
        }

        String written = queue(dir);
        assertEquals(16 * 341, written.length(), "bytes of sixteen decks");
        List<String> decks = new ArrayList<>();
        for (int at = 0; at < written.length(); at += 341) {
            decks.add(written.substring(at, at + 341));
        }
        assertEquals(expected, decks.stream().sorted().toList(), "the sixteen decks, each whole");
    }

    /**
     * A queue file that cannot be written is the one file outcome the program handles, and it
     * reaches the user as the program's message on the form with status 200, not as an error
     * page: where the file should be there is a directory, so it cannot be opened; or its
     * directory is a file, so it cannot be created. The fields are kept, for a custom report
     * the dates as digits; Enter again with the same page is refused again.
     */
    @Test
    void aQueueFileThatCannotBeWrittenIsAnsweredOnTheFormPage() throws IOException {
        Path inTheWay = Files.createDirectories(dir.resolve("queue-in-the-way"));
        Files.createDirectories(inTheWay.resolve("JOBS.queue"));
        Path noDirectory = Files.createDirectories(dir.resolve("queue-no-directory"));
        Files.write(noDirectory.resolve("a-file"), new byte[0]);
        Map<String, Path> queues = new LinkedHashMap<>();
        queues.put("a directory where the queue file should be", inTheWay.resolve("JOBS.queue"));
        queues.put("a file where the queue's directory should be", noDirectory.resolve("a-file").resolve("JOBS.queue"));

        for (Map.Entry<String, Path> queue : queues.entrySet()) {
            Path data = Files.createDirectories(queue.getValue().getParent().resolveSibling("data"));
            writeRecords(data);
            try (WebApp other = WebApp.start(data, Map.of("carddemo.jobs.queue-file", queue.getValue().toString()))) {
                WebClient client = new WebClient(other.baseUrl());
                WebClient.Response page = freshForm(client, takeOptionNineOf(client));

                WebClient.Response refused = enter(client, page, BLANK.monthly("X").confirm("Y"));
                assertEquals(200, refused.status(), queue.getKey());
                formPage(client, refused, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
                formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK.monthly("X").confirm("Y"),
                        UNABLE_TO_WRITE);
                formPage(client, enter(client, page, BLANK.custom("X").start("3", "7", "2022").end("11", "30", "2023").confirm("Y")),
                        BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("Y"), UNABLE_TO_WRITE);
                assertFalse(Files.isRegularFile(queue.getValue()), queue.getKey() + ": a queue file was written");
            }
        }
    }

    /** As {@link #takeOptionNine} for USER0001, in an application of its own. */
    private static WebClient.Response takeOptionNineOf(WebClient client) {
        Map<String, String> signOn = inputs(client.get(SIGN_ON));
        signOn.putAll(Map.of("USERID", "USER0001", "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response menu = followed(client, client.send("POST", SIGN_ON, WebClient.encode(signOn)));
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "09", "key", "ENTER"));
        return client.send("POST", MAIN_MENU, WebClient.encode(form));
    }

    /**
     * Once the queue can be written again, the page that was refused submits: the whole deck
     * from its first record, and the submitted message.
     */
    @Test
    void aRefusedRequestSubmitsOnceTheQueueCanBeWritten() throws IOException {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Files.createDirectory(queueFile(dir));
        WebClient.Response refused = formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")),
                BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
        removeQueue(dir);

        formPage(client, press(client, refused, "ENTER"), BLANK, MONTHLY_SUBMITTED);

        assertQueueHolds("after the queue could be written again", MONTHLY_DECK);
    }

    // ------------------------------------------------------------------ the log

    /** The lines the application logs while some requests are made. */
    private static List<String> linesLoggedBy(Runnable requests) {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> lines = new ListAppender<>();
        lines.start();
        root.addAppender(lines);
        try {
            requests.run();
        } finally {
            root.detachAppender(lines);
        }
        return lines.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    /** The lines among those logged that say an Enter was processed; fails when a line says more than that. */
    private static long entersLogged(List<String> lines, String when) {
        for (String line : lines) {
            assertTrue(!line.contains("PROCESS ENTER KEY") || line.equals("PROCESS ENTER KEY"),
                    "a line of the log says more than 'PROCESS ENTER KEY' " + when + ": '" + line + "'");
        }
        return lines.stream().filter(line -> line.equals("PROCESS ENTER KEY")).count();
    }

    /** The lines among those logged that name response numbers. */
    private static List<String> responsesLogged(List<String> lines) {
        return lines.stream().filter(line -> line.contains("RESP") || line.contains("REAS")).toList();
    }

    /**
     * The line the program writes for a record the queue does not take: 'RESP:' and the first
     * response number, 'REAS:' and the second, with nothing between them and nothing around
     * them, each number as the nine digits of a PIC S9(09) item. The first number is that of a
     * condition a queue which takes no record answers with: 17 (an error of input or output),
     * 18 (no space) or 19 (not open); the second is zero, since a write to a queue of this
     * kind sets no second number.
     */
    private static final Pattern RESPONSE_LINE = Pattern.compile("RESP:0000000(17|18|19)REAS:000000000");

    /**
     * What the program writes to its job log, the application writes to its log, line for
     * line: 'PROCESS ENTER KEY' once for every Enter on the form, whatever the form holds and
     * however the Enter is answered, and for no arrival and no other key; nothing else for an
     * answer that writes every record. The user sees none of it.
     */
    @Test
    void everyEnterOnTheFormIsWrittenToTheLogAndNoOtherKey() {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);

        List<String> arrival = linesLoggedBy(() -> freshForm(client, client.get(FORM)));
        assertEquals(0, entersLogged(arrival, "on an arrival"), "an arrival is no Enter on the form: " + arrival);
        List<String> otherKeys = linesLoggedBy(() -> {
            formPage(client, press(client, page, "F5"), BLANK, INVALID_KEY);
            formPage(client, answer(client, page, "F24", typed(BLANK.monthly("X").confirm("Y"))),
                    BLANK.monthly("X").confirm("Y"), INVALID_KEY);
            formPage(client, keyAlone(client, page, "CLEAR"), BLANK, INVALID_KEY);
            formPage(client, keyAlone(client, page, "PA1"), BLANK, INVALID_KEY);
            formPage(client, keyAlone(client, page, "PA2"), BLANK, INVALID_KEY);
        });
        assertEquals(0, entersLogged(otherKeys, "for another key"), "another key is no Enter: " + otherKeys);

        Form range = BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023");
        List<WebClient.Response> answers = new ArrayList<>();
        List<String> enters = linesLoggedBy(() -> {
            answers.add(formPage(client, enter(client, page, BLANK), BLANK, SELECT_A_TYPE));
            answers.add(formPage(client, enter(client, page, BLANK.monthly("X")), BLANK.monthly("X"), CONFIRM_MONTHLY));
            answers.add(formPage(client, enter(client, page, BLANK.custom("X")), BLANK.custom("X"), START_MONTH_EMPTY));
            answers.add(formPage(client, enter(client, page, range.with("SDTMM", "13")), range.with("SDTMM", "13"),
                    START_MONTH_INVALID));
            answers.add(formPage(client, enter(client, page, range.with("EDTDD", "31")), range.with("EDTDD", "31"),
                    END_DATE_INVALID));
            answers.add(formPage(client, enter(client, page, range.confirm("Q")), range.confirm("Q"), notAValidConfirmation("Q")));
            answers.add(formPage(client, enter(client, page, range.confirm("N")), BLANK, NO_MESSAGE));
            answers.add(formPage(client, enter(client, page, BLANK.monthly("X").confirm("Y")), BLANK, MONTHLY_SUBMITTED));
            answers.add(formPage(client, enter(client, page, range.confirm("y")), BLANK, CUSTOM_SUBMITTED));
        });
        assertEquals(9, entersLogged(enters, "for an Enter"), "one line for each Enter: " + enters);
        assertEquals(List.of(), responsesLogged(enters), "answers with no queue failure logged response numbers");
        for (WebClient.Response answer : answers) {
            assertFalse(answer.body().contains("PROCESS ENTER KEY"), "the line of the log is shown to the user");
        }
        assertQueueHolds("after the two confirmed requests", MONTHLY_DECK, deck("2022-03-07", "2023-11-30"));

        List<String> leaving = linesLoggedBy(() -> assertEquals(MAIN_MENU, path(press(client, page, "F3").location()),
                "F3 leads to the main menu"));
        assertEquals(0, entersLogged(leaving, "for F3"), "F3 is no Enter: " + leaving);
    }

    /**
     * A record the queue does not take is written to the log before the user is answered: one
     * line, 'RESP:' with the first response number and 'REAS:' with the second, behind the
     * 'PROCESS ENTER KEY' of that Enter, and no second line, because the first record refused
     * ends the request. That is so for a queue file that cannot be opened, whose first record
     * is refused, and for one that is full after five records, whose sixth is: the five
     * records written leave no line. The user sees 'Unable to Write TDQ (JOBS)...' and neither
     * line of the log.
     */
    @Test
    void aRecordTheQueueDoesNotTakeIsWrittenToTheLogOnce() throws IOException {
        WebClient client = browser();
        WebClient.Response page = arriveOnTheForm(client);
        Form confirmed = BLANK.monthly("X").confirm("Y");
        String firstFive = firstRecords(MONTHLY_DECK, 5);
        Map<String, Runnable> queues = new LinkedHashMap<>();
        queues.put("a queue file that cannot be opened", () -> {
            try {
                Files.createDirectory(queueFile(dir));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        queues.put("a queue file that is full after five records", () -> leaveRoomFor(queueFile(dir), firstFive));

        for (Map.Entry<String, Runnable> queue : queues.entrySet()) {
            removeQueue(dir);
            queue.getValue().run();
            try {
                List<String> failure = linesLoggedBy(() -> {
                    WebClient.Response refused = formPage(client, enter(client, page, confirmed), confirmed, UNABLE_TO_WRITE);
                    assertFalse(refused.body().contains("RESP:") || refused.body().contains("REAS:"),
                            queue.getKey() + ": the response numbers are shown to the user");
                    assertFalse(refused.body().contains("PROCESS ENTER KEY"), queue.getKey() + ": the log is shown to the user");
                });

                assertEquals(1, entersLogged(failure, "with " + queue.getKey()), queue.getKey() + ": the refused Enter is an Enter");
                List<String> responses = responsesLogged(failure);
                assertEquals(1, responses.size(), queue.getKey() + ": one line for the one record refused: " + failure);
                assertTrue(RESPONSE_LINE.matcher(responses.get(0)).matches(),
                        queue.getKey() + ": the line is not 'RESP:' and 'REAS:' with their nine digits: '" + responses.get(0) + "'");
                assertTrue(failure.indexOf("PROCESS ENTER KEY") < failure.indexOf(responses.get(0)),
                        queue.getKey() + ": the response numbers are logged before the Enter: " + failure);
            } finally {
                removeIfFull(queueFile(dir));
                removeQueue(dir);
            }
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
     * Every answer shows the date and the time of its own send, and a monthly or yearly report
     * takes its dates from the moment of the Enter that carries the confirmation, not from the
     * arrival and not from the prompt: the program reads the clock anew in every task and
     * keeps no date between two keys. In one conversation on the form, with the clock moved
     * between the keys: the form arrives three seconds before the end of 2024; the yearly
     * report is asked about one second before midnight, under 12/31/24 and 23:59:59, and
     * confirmed two seconds into 2025, under 01/01/25 and 00:00:02: the deck is that of 2025.
     * The monthly report is asked about in the last second of January 2025 and confirmed in
     * the first second of February: the deck is that of February, which ends on the 28th. An
     * invalid key in March shows the moment of its own send, and a custom report confirmed
     * in the last second of 2025 carries its typed dates.
     */
    @Test
    void everyAnswerShowsTheMomentOfItsSendAndADeckTheDatesOfItsConfirmation() {
        MovableClock.moveTo("2024-12-31T23:59:57Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response page = formPageAt(client, takeOptionNineOf(client), "12/31/24", "23:59:57", BLANK, NO_MESSAGE);

            MovableClock.moveTo("2024-12-31T23:59:59Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("YEARLY", "X")), "12/31/24", "23:59:59",
                    BLANK.yearly("X"), CONFIRM_YEARLY);
            assertNothingWritten("by the prompt for the yearly report");

            MovableClock.moveTo("2025-01-01T00:00:02Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), "01/01/25", "00:00:02",
                    BLANK, YEARLY_SUBMITTED);
            assertQueueHolds("after the yearly report confirmed in 2025", deck("2025-01-01", "2025-12-31"));

            MovableClock.moveTo("2025-01-31T23:59:59Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("MONTHLY", "X")), "01/31/25", "23:59:59",
                    BLANK.monthly("X"), CONFIRM_MONTHLY);
            assertQueueHolds("after the prompt for the monthly report", deck("2025-01-01", "2025-12-31"));

            MovableClock.moveTo("2025-02-01T00:00:00Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), "02/01/25", "00:00:00",
                    BLANK, MONTHLY_SUBMITTED);
            assertQueueHolds("after the monthly report confirmed in February", deck("2025-01-01", "2025-12-31"),
                    deck("2025-02-01", "2025-02-28"));

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = formPageAt(client, answer(client, page, "F5", typed(CUSTOM_JANUARY)), "03/07/25", "08:04:05",
                    CUSTOM_JANUARY, INVALID_KEY);

            MovableClock.moveTo("2025-12-31T23:59:59Z");
            formPageAt(client, answer(client, page, "ENTER", Map.of("CONFIRM", "Y")), "12/31/25", "23:59:59",
                    BLANK, CUSTOM_SUBMITTED);
            assertQueueHolds("after the custom report", deck("2025-01-01", "2025-12-31"), deck("2025-02-01", "2025-02-28"),
                    deck("2024-01-01", "2024-01-31"));
        }
    }

    // ------------------------------------------------------------------ the two moments of one answer

    /**
     * A clock that goes on while one request is answered. It stands at a moment until the test
     * lets time pass: the next reading is then one moment and every reading after it a later
     * one, as a clock goes on between two statements of one task.
     */
    static class PassingClock {

        private static Instant now;
        private static Instant afterTheNextReading;

        static synchronized void standAt(String moment) {
            now = Instant.parse(moment);
            afterTheNextReading = null;
        }

        static synchronized void passFrom(String nextReading, String everyReadingAfterIt) {
            now = Instant.parse(nextReading);
            afterTheNextReading = Instant.parse(everyReadingAfterIt);
        }

        private static synchronized Instant read() {
            Instant reading = now;
            if (afterTheNextReading != null) {
                now = afterTheNextReading;
                afterTheNextReading = null;
            }
            return reading;
        }

        @Bean
        @Primary
        Clock clockThatGoesOn() {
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
                    return read();
                }
            };
        }
    }

    /**
     * Within one Enter the program reads the clock twice, and in this order: first for the
     * dates of a monthly or yearly report (PROCESS-ENTER-KEY), then, after the deck is written
     * or the prompt is built, for the header of the answer (POPULATE-HEADER-INFO, which every
     * send performs). So a deck carries the earlier moment and the header above the answer the
     * later one, never the other way round. With a clock that passes midnight between the two
     * readings: a yearly report confirmed in the last second of 2024 writes the deck for
     * 2024-01-01 to 2024-12-31 and is answered under 01/01/25 and 00:00:01; a monthly report
     * confirmed in the last second of January 2025 writes the deck for 2025-01-01 to
     * 2025-01-31 behind it and is answered under 02/01/25 and 00:00:00; and a monthly report
     * asked about in the last second of February is prompted for under 03/01/25 and 00:00:02
     * and writes nothing. Each answer is otherwise that of its key: the submitted message, the
     * ten fields empty and the cursor in MONTHLY, or the prompt with the X kept and the cursor
     * in the confirmation.
     */
    @Test
    void aDeckCarriesTheMomentBeforeItIsWrittenAndTheHeaderTheMomentOfTheSend() {
        PassingClock.standAt("2024-12-31T23:59:50Z");
        try (WebApp passing = WebApp.start(dir, Map.of("spring.main.sources", PassingClock.class.getName()))) {
            WebClient client = new WebClient(passing.baseUrl());
            WebClient.Response page = formPageAt(client, takeOptionNineOf(client), "12/31/24", "23:59:50", BLANK, NO_MESSAGE);

            PassingClock.passFrom("2024-12-31T23:59:59Z", "2025-01-01T00:00:01Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("YEARLY", "X", "CONFIRM", "Y")), "01/01/25",
                    "00:00:01", BLANK, YEARLY_SUBMITTED);
            assertQueueHolds("after the yearly report confirmed as the year ended", deck("2024-01-01", "2024-12-31"));

            PassingClock.passFrom("2025-01-31T23:59:59Z", "2025-02-01T00:00:00Z");
            page = formPageAt(client, answer(client, page, "ENTER", Map.of("MONTHLY", "X", "CONFIRM", "Y")), "02/01/25",
                    "00:00:00", BLANK, MONTHLY_SUBMITTED);
            assertQueueHolds("after the monthly report confirmed as January ended", deck("2024-01-01", "2024-12-31"),
                    deck("2025-01-01", "2025-01-31"));

            PassingClock.passFrom("2025-02-28T23:59:59Z", "2025-03-01T00:00:02Z");
            formPageAt(client, answer(client, page, "ENTER", Map.of("MONTHLY", "X")), "03/01/25", "00:00:02",
                    BLANK.monthly("X"), CONFIRM_MONTHLY);
            assertQueueHolds("after the prompt as February ended", deck("2024-01-01", "2024-12-31"),
                    deck("2025-01-01", "2025-01-31"));
        }
    }
}
