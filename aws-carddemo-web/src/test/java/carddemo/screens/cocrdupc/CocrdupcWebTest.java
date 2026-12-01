package carddemo.screens.cocrdupc;

import static carddemo.screens.cocrdupc.CocrdupcConversation.ACCOUNT_REFUSED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.CARDS;
import static carddemo.screens.cocrdupc.CocrdupcConversation.CARD_A;
import static carddemo.screens.cocrdupc.CocrdupcConversation.CARD_B;
import static carddemo.screens.cocrdupc.CocrdupcConversation.CARD_REFUSED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.CHANGED_BY_SOMEONE;
import static carddemo.screens.cocrdupc.CocrdupcConversation.DETAIL_FIELDS;
import static carddemo.screens.cocrdupc.CocrdupcConversation.KEY_LINE;
import static carddemo.screens.cocrdupc.CocrdupcConversation.MONTH_REFUSED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NAME_REFUSED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NOT_FOUND;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NOT_LOCKED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NO_ACCOUNT;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NO_CARD;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NO_CHANGE;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NO_INPUT;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NO_NAME;
import static carddemo.screens.cocrdupc.CocrdupcConversation.NUMBER_FIELDS;
import static carddemo.screens.cocrdupc.CocrdupcConversation.ODD_CARDS;
import static carddemo.screens.cocrdupc.CocrdupcConversation.ROW_1;
import static carddemo.screens.cocrdupc.CocrdupcConversation.ROW_2;
import static carddemo.screens.cocrdupc.CocrdupcConversation.SAVE_KEY_LINE;
import static carddemo.screens.cocrdupc.CocrdupcConversation.STAR;
import static carddemo.screens.cocrdupc.CocrdupcConversation.STATUS_REFUSED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.UPDATE_FAILED;
import static carddemo.screens.cocrdupc.CocrdupcConversation.YEAR_REFUSED;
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
import carddemo.screens.cocrdupc.CocrdupcConversation.Card;
import carddemo.screens.cocrdupc.CocrdupcConversation.State;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.PageSeal;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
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
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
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
 * What Credit Card Update (COCRDUPC) must do as a web page and a terminal never shows: that its
 * address is open to a browser with no session; what a request without a page of the screen is;
 * that the card being edited, the card as it was fetched and the validated change travel with
 * the page and not with the session; which fields a post is taken from in each state; the day
 * of the expiry date that is never written into a page; the cursor, the marks of fields in
 * error and the kind of each message; what F3 hands over; and what is made of input a terminal
 * cannot send and of file states held to the program's source. Expected texts,
 * states and record contents are those of the COBOL program, of map CCRDUPA and of the record
 * layout CVACT02Y.
 */
class CocrdupcWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");
    private static final String LIST = ScreenCatalog.get().url("COCRDLIC");
    private static final String UPDATE = ScreenCatalog.get().url("COCRDUPC");

    /** The 17 named fields of map CCRDUPA. */
    private static final List<String> FIELDS = List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02",
            "CURTIME", "ACCTSID", "CARDSID", "CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR", "EXPDAY", "INFOMSG", "ERRMSG",
            "FKEYS", "FKEYSC");

    /** The message of the read's arm for any other response when the card file is not open (RESP 19, RESP2 60). */
    private static final String FILE_NOT_OPEN = "File Error: READ     on CARDDAT   returned RESP 000000019 ,RESP2 000000060";

    /**
     * The 134 characters of ABEND-DATA as ABEND-ROUTINE sends them (CSMSG02Y): ABEND-CODE, four
     * blanks by its VALUE; ABEND-CULPRIT, the eight characters of the program's name;
     * ABEND-REASON, fifty blanks; ABEND-MSG, seventy-two blanks.
     */
    private static final String ABEND_DATA = "    " + "COCRDUPC" + " ".repeat(50) + " ".repeat(72);

    /** Starts the application so that a character that is no digit, compared as a number, is a program check. */
    private static final Map<String, Object> INVALID_DIGIT_IS_A_PROGRAM_CHECK =
            Map.of("carddemo.numeric.invalid-digit", "program-check");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cocrdupc-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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

    /** Writes the six data files anew: the users, account 1, the fifty cards and the five cards with odd content. */
    private static void writeRecords() {
        ScreenData data = new ScreenData(dir);
        CocrdupcConversation.users(data);
        CocrdupcConversation.accountOne(data);
        CocrdupcConversation.cardsOnFile(data, CARDS);
        CocrdupcConversation.cardsOnFile(data, ODD_CARDS);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    // ------------------------------------------------------------------ the card file

    private static Path cardFile() {
        return ScreenData.File.CARDDAT.in(dir);
    }

    private static byte[] recordOf(String number) {
        String record = DataDump.of(dir).get("CARDDAT")
                .get(HexFormat.of().formatHex(number.getBytes(StandardCharsets.ISO_8859_1)));
        return record == null ? null : HexFormat.of().parseHex(record);
    }

    /** The 91 bytes of a card's record that the program writes, as characters. */
    private static String written(String number) {
        byte[] record = recordOf(number);
        assertNotNull(record, "no record of card " + number);
        assertEquals(150, record.length, "length of the record of card " + number);
        return new String(record, 0, 91, StandardCharsets.ISO_8859_1);
    }

    /** The 91 bytes a save of this screen writes: numbers, two spaces and a zero for the CVV, name, date, status. */
    private static String saved(String number, String account, String name, String expiry, String status) {
        return number + account + "  0" + String.format("%-50s", name) + expiry + status;
    }

    private static void assertNothingWritten(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a record changed " + when);
    }

    /** Asserts that every card but those named is on file as the fixture wrote it. */
    private static void assertOtherCardsUnchanged(String... savedNumbers) {
        Map<String, String> before = new LinkedHashMap<>(recordsOnFile.get("CARDDAT"));
        Map<String, String> now = new LinkedHashMap<>(DataDump.of(dir).get("CARDDAT"));
        for (String number : savedNumbers) {
            String key = HexFormat.of().formatHex(number.getBytes(StandardCharsets.ISO_8859_1));
            before.remove(key);
            now.remove(key);
        }
        assertEquals(before, now, "the other cards on file");
        Map<String, Map<String, String>> others = new LinkedHashMap<>(DataDump.of(dir));
        Map<String, Map<String, String>> othersBefore = new LinkedHashMap<>(recordsOnFile);
        others.remove("CARDDAT");
        othersBefore.remove("CARDDAT");
        assertEquals(othersBefore, others, "the records of the other files");
    }

    private static void rewrite(Card card) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(card.number().getBytes(StandardCharsets.ISO_8859_1));
            cards.rewrite(card.record());
        }
    }

    private static void delete(String number) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            byte[] key = number.getBytes(StandardCharsets.ISO_8859_1);
            cards.readAt(key);
            cards.delete(key);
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

    /** Whether a field can be typed into: an input that is neither read-only nor disabled. */
    private static boolean isOpen(String tag) {
        return isInput(tag) && !has(tag, "readonly") && !has(tag, "disabled");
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

    /** Every named input of a page with the value the page shows in it, what the page carries for the server included. */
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

    /** What a page carries for the server besides the fields of the map: its named inputs that are no field and no key. */
    private static Map<String, String> carried(WebClient.Response page) {
        Map<String, String> carried = inputs(page);
        carried.keySet().removeAll(FIELDS);
        carried.remove("key");
        return carried;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    /** The value of the session cookie a browser holds, or null. */
    private static String session(WebClient client) {
        return client.cookies().entrySet().stream()
                .filter(c -> c.getKey().toUpperCase().contains("SESSION"))
                .map(Map.Entry::getValue)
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
     * seal. A browser cannot read it; the test does, to see what an exit really hands over.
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

    /** A number of the communication area that holds no number: zeros in the original, nothing handed over here. */
    private static boolean isNone(Object number) {
        return number == null || String.valueOf(number).matches("0*");
    }

    /**
     * Asserts a transfer out as the communication area of the original describes it (0000-MAIN
     * 442-476): the address of the target program, the main menu or the card list; the user id
     * as it arrived; COCRDUPC as the program handing over; the key of the task; and the account
     * and card number carried (null for none).
     */
    @SuppressWarnings("unchecked")
    private static void assertTransfersTo(WebClient.Response answer, String toProgram, String userId, String key,
            String account, String cardNumber) {
        assertTrue(answer.isRedirect(), "no transfer to " + toProgram + " (status " + answer.status() + ")");
        assertEquals(ScreenCatalog.get().url(toProgram), path(answer.location()), "address of " + toProgram);
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals(toProgram, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COCRDUPC", handover.get("fromProgram"), "program handing over");
        assertEquals(key, handover.get("key"), "key of the task");
        if (account == null) {
            assertTrue(isNone(handover.get("accountId")), "an account is handed over: " + handover.get("accountId"));
        } else {
            assertEquals(account, String.valueOf(handover.get("accountId")), "account handed over");
        }
        if (cardNumber == null) {
            assertTrue(isNone(handover.get("cardNumber")), "a card is handed over: " + handover.get("cardNumber"));
        } else {
            assertEquals(cardNumber, String.valueOf(handover.get("cardNumber")), "card handed over");
        }
    }

    // ------------------------------------------------------------------ what a browser sends

    /** Signs a user on at the sign-on screen and follows the transfer to the user's menu. */
    private static WebClient.Response signOn(WebClient client, String userId) {
        Map<String, String> form = inputs(client.get(SIGN_ON));
        form.putAll(Map.of("USERID", userId, "PASSWD", "PASSWORD", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(taken.isRedirect(), "the sign-on screen did not take " + userId + " on (status " + taken.status() + ")");
        return followed(client, taken);
    }

    /** Takes an option of the main menu and returns the transfer, not followed. */
    private static WebClient.Response option(WebClient client, WebClient.Response menu, String option) {
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", option, "key", "ENTER"));
        return client.send("POST", MENU, WebClient.encode(form));
    }

    /** The page of this screen an answer leads to; fails when the answer is another page. */
    private static WebClient.Response updatePage(WebClient client, WebClient.Response answer) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), "status of the answer");
        assertEquals("COCRDUPC", page.program(), "Credit Card Update is shown");
        return page;
    }

    /** Signs USER0001 on and takes option 05 of the main menu: the screen as COMEN01C enters it. */
    private static WebClient.Response openCardUpdate(WebClient client) {
        WebClient.Response taken = option(client, signOn(client, "USER0001"), "05");
        assertTrue(taken.isRedirect() && UPDATE.equals(path(taken.location())),
                "option 05 does not transfer to Credit Card Update (status " + taken.status() + ", to " + taken.location() + ")");
        return prompt().on(updatePage(client, taken));
    }

    /** Signs USER0001 on, takes option 03 and selects a row of the card list with U: the screen as COCRDLIC enters it. */
    private static WebClient.Response openFromTheList(WebClient client, int row) {
        WebClient.Response list = followed(client, option(client, signOn(client, "USER0001"), "03"));
        assertEquals("COCRDLIC", list.program(), "the card list is shown");
        Map<String, String> form = inputs(list);
        form.putAll(Map.of("CRDSEL" + row, "U", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", LIST, WebClient.encode(form));
        assertTrue(taken.isRedirect() && UPDATE.equals(path(taken.location())),
                "U on row " + row + " does not transfer to Credit Card Update (status " + taken.status() + ")");
        return updatePage(client, taken);
    }

    /**
     * Sends a page of the screen back as a browser does: every input as the page shows it, what
     * was typed over it, what the page carries for the server, and the key (none when
     * {@code key} is null). The answer is returned as it comes, a redirect not followed.
     */
    private static WebClient.Response answer(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        assertFalse(carried(page).isEmpty(), "the page carries nothing for the server to send back");
        form.remove("key");
        form.putAll(typed);
        if (key != null) {
            form.put("key", key);
        }
        return client.send("POST", UPDATE, WebClient.encode(form));
    }

    /** Sends a page back with a key and what was typed, and returns the page of the screen that answers. */
    private static WebClient.Response press(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        return updatePage(client, answer(client, page, key, typed));
    }

    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return press(client, page, key, Map.of());
    }

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and what the page carries for the server, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        Map<String, String> form = carried(page);
        form.put("key", key);
        return updatePage(client, client.send("POST", UPDATE, WebClient.encode(form)));
    }

    /** Types the two numbers on a page that asks for them and presses Enter. */
    private static WebClient.Response lookUp(WebClient client, WebClient.Response page, String account, String number) {
        return press(client, page, "ENTER", Map.of("ACCTSID", account, "CARDSID", number));
    }

    /** {@link #openCardUpdate}, then the numbers of a card and Enter: the card shown for editing. */
    private static WebClient.Response openCard(WebClient client, Card card) {
        return showing(card).on(lookUp(client, openCardUpdate(client), card.account(), card.number()));
    }

    // ------------------------------------------------------------------ one send of the screen

    private static Expected prompt() {
        return new Expected(State.ASKING).cursor("ACCTSID");
    }

    private static Expected asking(String account, String number) {
        return new Expected(State.ASKING).account(account).number(number).cursor("ACCTSID");
    }

    private static Expected showing(Card card) {
        return new Expected(State.SHOWN).card(card).cursor("CRDNAME");
    }

    private static Expected refused(Card card) {
        return new Expected(State.REFUSED).card(card);
    }

    private static Expected validated(Card card) {
        return new Expected(State.VALIDATED).card(card).cursor("INFOMSG");
    }

    private static Expected savedPage(Card card) {
        return new Expected(State.SAVED).card(card).cursor("INFOMSG");
    }

    private static Expected failed(Card card) {
        return new Expected(State.FAILED).card(card).cursor("ACCTSID");
    }

    /** One send of the screen as a page: what each field shows and how the page presents it. */
    private static final class Expected {
        private final State state;
        private String account = "";
        private String number = "";
        private String name = "";
        private String status = "";
        private String month = "";
        private String year = "";
        private String message = "";
        private String cursor;
        private Set<String> inError = Set.of();
        private String date = "01/15/24";
        private String time = "08:30:00";

        private Expected(State state) {
            this.state = state;
        }

        private Expected card(Card card) {
            account = card.account();
            number = card.number();
            name = card.shownName();
            status = card.status().strip();
            month = card.month();
            year = card.year();
            return this;
        }

        Expected account(String value) {
            account = value;
            return this;
        }

        Expected number(String value) {
            number = value;
            return this;
        }

        Expected name(String value) {
            name = value;
            return this;
        }

        Expected status(String value) {
            status = value;
            return this;
        }

        Expected month(String value) {
            month = value;
            return this;
        }

        Expected year(String value) {
            year = value;
            return this;
        }

        Expected noDetails() {
            return name("").status("").month("").year("");
        }

        Expected message(String text) {
            message = text;
            return this;
        }

        /**
         * The field that has the cursor: the field the original leaves it in where that field
         * can be typed into, and the information line on the validated and the saved page.
         */
        Expected cursor(String field) {
            cursor = field;
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Expected at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        /** The fields the original shows in red. */
        Expected inError(String... fields) {
            inError = Set.of(fields);
            return this;
        }

        /**
         * Asserts that a page is the screen exactly as described: the header, what the six typed
         * fields, the information line, the message line and the key line show, and how the page
         * presents each field. The two numbers can be typed into while the program asks for them
         * and after a failed save, the four fields of the card while a card is shown or a change
         * was refused, none of the six on the validated and the saved page; the information line
         * can be typed over on every page and the second key line on the validated page, as the
         * original sends them. The day of the expiry date is an element that is hidden, is no
         * input that can be typed into and has no content on any page; the second key line is
         * hidden except on the validated page. Every text of the message line is an error; the
         * information line has no kind.
         *
         * <p>A message line that shows no text has no kind, with one exception: on the page of a
         * save it is empty as well (the confirmation stands in the information line) and is
         * marked as a success, which is where a write screen says that the save went through.
         *
         * <p>Exactly one field of every page has the autofocus, and it is a field that can be
         * typed into. It is the field the original leaves the cursor in wherever that field takes
         * input: one of the two numbers while the program asks for them and after a failed save,
         * one of the four fields of the card while a card is shown or a change was refused. On
         * the validated and the saved page the original's cursor stands in the account number,
         * which is protected there (3300-SETUP-SCREEN-ATTRS 1233-1234 behind 1191-1199): a
         * terminal takes no character at that position, and the first field behind it in the
         * order of the map that does is the information line, where the Tab key leads. On those
         * two pages the information line has the autofocus; neither the six protected fields of
         * the card nor the second key line have it.
         */
        WebClient.Response on(WebClient.Response page) {
            String what = state + " page";
            assertEquals(200, page.status(), what + ": status");
            assertEquals("COCRDUPC", page.program(), what + ": program");
            assertEquals("CCUP", shown(page, "TRNNAME"), what + ": TRNNAME");
            assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip(), what + ": TITLE01");
            assertEquals("CardDemo", shown(page, "TITLE02").strip(), what + ": TITLE02");
            assertEquals(date, shown(page, "CURDATE"), what + ": CURDATE");
            assertEquals(time, shown(page, "CURTIME"), what + ": CURTIME");
            assertEquals(account, shown(page, "ACCTSID"), what + ": ACCTSID");
            assertEquals(number, shown(page, "CARDSID"), what + ": CARDSID");
            assertEquals(name, shown(page, "CRDNAME"), what + ": CRDNAME");
            assertEquals(status, shown(page, "CRDSTCD"), what + ": CRDSTCD");
            assertEquals(month, shown(page, "EXPMON"), what + ": EXPMON");
            assertEquals(year, shown(page, "EXPYEAR"), what + ": EXPYEAR");
            assertEquals(state.info, shown(page, "INFOMSG").strip(), what + ": INFOMSG");
            assertEquals(message, shown(page, "ERRMSG"), what + ": ERRMSG");
            assertEquals(KEY_LINE, shown(page, "FKEYS").strip(), what + ": FKEYS");

            Set<String> open = new TreeSet<>(List.of("INFOMSG"));
            if (state.numbersOpen) {
                open.addAll(NUMBER_FIELDS);
            }
            if (state.detailsOpen) {
                open.addAll(DETAIL_FIELDS);
            }
            if (state == State.VALIDATED) {
                open.add("FKEYSC");
            }
            for (String field : FIELDS) {
                String shownAs = tag(page, field);
                assertEquals(open.contains(field), isOpen(shownAs),
                        what + ": " + field + (open.contains(field) ? " cannot" : " can") + " be typed into");
                boolean dark = field.equals("EXPDAY") || field.equals("FKEYSC") && state != State.VALIDATED;
                assertEquals(dark, isHidden(shownAs), what + ": " + field + (dark ? " is not" : " is") + " kept from sight");
                assertEquals(inError.contains(field), "true".equals(attribute(shownAs, "aria-invalid")),
                        what + ": " + field + (inError.contains(field) ? " is not" : " is") + " marked in error");
            }
            String day = tag(page, "EXPDAY");
            assertTrue(attribute(day, "value") == null || attribute(day, "value").isEmpty(),
                    what + ": EXPDAY carries a value: " + day);
            assertEquals("", shown(page, "EXPDAY"), what + ": EXPDAY has content");
            if (state == State.VALIDATED) {
                assertEquals(SAVE_KEY_LINE, shown(page, "FKEYSC").strip(), what + ": FKEYSC");
            }

            assertNotNull(cursor, what + ": the test names no field for the cursor");
            assertTrue(open.contains(cursor), what + ": the cursor is expected in " + cursor + ", which takes no input");
            for (String field : FIELDS) {
                boolean focused = Pattern.compile("(?<![\\w-])autofocus\\b").matcher(tag(page, field)).find();
                assertEquals(field.equals(cursor), focused,
                        what + ": the cursor is" + (field.equals(cursor) ? " not" : "") + " in " + field);
            }
            assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                    what + ": exactly one field has the cursor");
            if (state == State.SAVED) {
                assertEquals("", message, what + ": the page of a save shows no message");
                assertEquals("success", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                        what + ": kind of the empty message line");
            } else {
                assertEquals(message.isEmpty() ? null : "error", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                        what + ": kind of the message");
            }
            assertNull(attribute(tag(page, "INFOMSG"), "data-message-kind"), what + ": the information line is no message");
            return page;
        }
    }

    /** Card A shown, one field changed and Enter: the validated page. */
    private static WebClient.Response validate(WebClient client, WebClient.Response shown, String field, String value) {
        return press(client, shown, "ENTER", Map.of(field, value));
    }

    // ------------------------------------------------------------------ an open address

    /**
     * The address is open: a browser with no session is not sent to the sign-on screen. GET is
     * the program started with nothing carried over: the prompt, nothing looked up, whatever the
     * address carries behind it.
     */
    @Test
    void withNoSessionThePromptIsShown() {
        WebClient client = browser();

        WebClient.Response page = client.get(UPDATE);
        assertFalse(page.isRedirect(), "the address is not open: redirected to " + page.location());
        prompt().on(page);
        prompt().on(client.get(UPDATE + "?ACCTSID=00000000001&CARDSID=9680294154603697&key=ENTER"));
        assertNothingWritten("by opening the screen");
    }

    /**
     * A key posted with no session and nothing else is the program started with that key: F5,
     * F12, a key it does not use, Clear and the PA keys are an Enter and show the prompt with no
     * message. Fields posted along are not received: a start receives nothing, so the numbers
     * of a card posted with Enter and no page look nothing up.
     */
    @Test
    void aKeyPostedWithNoSessionIsTheProgramStartedWithThatKey() {
        for (String key : List.of("ENTER", "F5", "F12", "F7", "F17", "F24", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response page = followed(client, client.send("POST", UPDATE, WebClient.encode(Map.of("key", key))));
            prompt().on(page);
        }
        WebClient client = browser();
        prompt().on(followed(client, client.send("POST", UPDATE, WebClient.encode(
                Map.of("key", "ENTER", "ACCTSID", "00000000001", "CARDSID", "9680294154603697")))));
        assertNothingWritten("by a start with a key");
    }

    /**
     * F3 and F15 posted with no session and nothing else hand over to the main menu at once: no
     * page of this screen, no user id, COCRDUPC as the program handing over, no account and no
     * card. The menu is shown to a browser nobody signed on at.
     */
    @Test
    void f3PostedWithNoSessionLeadsToTheMainMenuWithNoUserId() {
        for (String key : List.of("F3", "F15")) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", UPDATE, WebClient.encode(Map.of("key", key)));
            assertTransfersTo(answer, "COMEN01C", "", key, null, null);
            WebClient.Response menu = followed(client, answer);
            assertEquals("COMEN01C", menu.program(), key + ": the main menu is shown");
            assertEquals("", shown(menu, "ERRMSG"), key + ": the main menu has no message");
        }
    }

    /**
     * The whole conversation works with no session: the prompt, a lookup, a change, the
     * validation and the save. The record then holds the new month, the day it had, the name in
     * upper case as the screen held it, and two spaces and a zero for the CVV: every save moves
     * three spaces through a numeric field into it (9200-WRITE-PROCESSING 1464-1465).
     */
    @Test
    void aCardIsLookedUpChangedAndSavedWithNoSession() {
        WebClient client = browser();
        WebClient.Response page = prompt().on(client.get(UPDATE));

        page = showing(CARD_A).on(lookUp(client, page, "00000000001", "9680294154603697"));
        page = validated(CARD_A).month("06").on(validate(client, page, "EXPMON", "06"));
        assertNothingWritten("before F5");
        savedPage(CARD_A).month("06").on(press(client, page, "F5"));

        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"),
                written("9680294154603697"), "the record of card A");
        assertOtherCardsUnchanged("9680294154603697");
    }

    // ------------------------------------------------------------------ arrivals

    /**
     * A signed-on user who opens the screen by its address arrives as from the menu: the prompt,
     * whatever the screen showed before. A card that was shown, or validated and not yet saved,
     * is not shown again and nothing is saved; parameters behind the address look nothing up.
     */
    @Test
    void openingTheScreenByItsAddressIsAnArrival() {
        WebClient client = browser();
        WebClient.Response page = openCard(client, CARD_A);
        validated(CARD_A).status("N").on(validate(client, page, "CRDSTCD", "N"));

        prompt().on(client.get(UPDATE));
        prompt().on(client.get(UPDATE + "?ACCTSID=00000000001&CARDSID=9680294154603697&key=ENTER"));
        prompt().on(client.get(UPDATE + "?key=F5"));
        assertNothingWritten("by opening the screen again");
    }

    /**
     * A post from a signed-on session that carries fields and a key but no page of this screen
     * is an arrival too: the prompt, nothing looked up and nothing saved, whatever key it names.
     */
    @Test
    void aPostWithoutAPageOfThisScreenIsAnArrival() {
        WebClient client = browser();
        openCard(client, CARD_A);

        for (String key : List.of("ENTER", "F5", "F12")) {
            prompt().on(updatePage(client, client.send("POST", UPDATE, WebClient.encode(Map.of("key", key,
                    "ACCTSID", "00000000001", "CARDSID", "9680294154603697", "CRDNAME", "MALLORY", "CRDSTCD", "N",
                    "EXPMON", "12", "EXPYEAR", "2099")))));
        }
        assertNothingWritten("by a post without a page");
    }

    /**
     * What the page carries for the server cannot be made up or altered: a page of card A sent
     * back with that value changed, or with the value of another kind of page, is not taken for
     * a state of this conversation. It is answered as an arrival, and nothing is saved; no state
     * the program never stored can be handed to it.
     */
    @Test
    void whatThePageCarriesCannotBeAltered() {
        WebClient client = browser();
        WebClient.Response page = validated(CARD_A).status("N").on(validate(client, openCard(client, CARD_A), "CRDSTCD", "N"));

        for (Map.Entry<String, String> carried : carried(page).entrySet()) {
            String value = carried.getValue();
            String altered = value.isEmpty() ? "x" : value.substring(0, value.length() - 1)
                    + (value.endsWith("A") ? "B" : "A");
            for (String forged : List.of(altered, "", "N", "C", "Z")) {
                WebClient.Response answer = followed(client, answer(client, page, "F5", Map.of(carried.getKey(), forged)));
                assertTrue(answer.status() < 500, "a forged " + carried.getKey() + " ends in status " + answer.status());
                assertNothingWritten("by F5 with a forged " + carried.getKey());
            }
        }
    }

    // ------------------------------------------------------------------ the card travels with the page

    /**
     * Two pages of the screen in one session each keep their own card. Tab A shows card A, tab B
     * then shows card B. A change validated and saved from tab A changes card A only; tab B,
     * untouched meanwhile, then validates and saves card B.
     */
    @Test
    void twoTabsEachSaveTheirOwnCard() {
        WebClient client = browser();
        WebClient.Response tabA = openCard(client, CARD_A);
        WebClient.Response tabB = showing(CARD_B).on(lookUp(client, prompt().on(client.get(UPDATE)),
                CARD_B.account(), CARD_B.number()));

        WebClient.Response validatedA = validated(CARD_A).month("06").on(validate(client, tabA, "EXPMON", "06"));
        savedPage(CARD_A).month("06").on(press(client, validatedA, "F5"));
        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"),
                written("9680294154603697"), "the record of card A");
        assertOtherCardsUnchanged("9680294154603697");

        WebClient.Response validatedB = validated(CARD_B).status("N").on(validate(client, tabB, "CRDSTCD", "N"));
        savedPage(CARD_B).status("N").on(press(client, validatedB, "F5"));
        assertEquals(saved("0923877193247330", "00000000002", "ENRICO ROSENBAUM", "2024-08-11", "N"),
                written("0923877193247330"), "the record of card B");
        assertOtherCardsUnchanged("9680294154603697", "0923877193247330");
    }

    /**
     * Where F3 returns to travels with the page as well: a tab opened from the card list returns
     * to the list, with no account and no card handed over; a tab of the same session opened
     * from the menu returns to the menu with the numbers of the card it shows.
     */
    @Test
    void aTabFromTheListAndATabFromTheMenuEachReturnToTheirCaller() {
        WebClient client = browser();
        WebClient.Response fromTheList = showing(ROW_2).on(openFromTheList(client, 2));
        WebClient.Response fromTheMenu = showing(CARD_A).on(lookUp(client,
                prompt().on(updatePage(client, option(client, client.get(MENU), "05"))), CARD_A.account(), CARD_A.number()));

        assertTransfersTo(answer(client, fromTheList, "F3", Map.of()), "COCRDLIC", "USER0001", "F3", null, null);
        assertTransfersTo(answer(client, fromTheMenu, "F3", Map.of()), "COMEN01C", "USER0001", "F3",
                "00000000001", "9680294154603697");
        assertTransfersTo(answer(client, fromTheList, "F15", Map.of()), "COCRDLIC", "USER0001", "F15", null, null);
    }

    /**
     * What F3 hands the main menu: the account and card number as the conversation left them
     * (CDEMO-ACCT-ID, CDEMO-CARD-NUM). None from the first page. After a refused account number
     * beside a valid card number, no account and that card number (1210-EDIT-ACCOUNT 748,
     * 1220-EDIT-CARD 796). The numbers of the card while it is shown, validated and on the page
     * of the save. None again from the prompt that follows a save (0000-MAIN 521-522). F3 saves
     * nothing.
     */
    @Test
    void f3HandsTheMainMenuTheNumbersOfTheConversation() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        assertTransfersTo(answer(client, page, "F3", Map.of()), "COMEN01C", "USER0001", "F3", null, null);

        WebClient.Response refusedNumber = asking("ABC", CARD_A.number()).message(ACCOUNT_REFUSED).inError("ACCTSID")
                .on(lookUp(client, page, "ABC", CARD_A.number()));
        assertTransfersTo(answer(client, refusedNumber, "F3", Map.of()), "COMEN01C", "USER0001", "F3", null,
                "9680294154603697");

        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        assertTransfersTo(answer(client, shown, "F15", Map.of("CRDSTCD", "N")), "COMEN01C", "USER0001", "F15",
                "00000000001", "9680294154603697");
        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        assertTransfersTo(answer(client, valid, "F3", Map.of()), "COMEN01C", "USER0001", "F3",
                "00000000001", "9680294154603697");
        assertNothingWritten("by F3");

        WebClient.Response done = savedPage(CARD_A).status("N").on(press(client, valid, "F5"));
        assertTransfersTo(answer(client, done, "F3", Map.of()), "COMEN01C", "USER0001", "F3",
                "00000000001", "9680294154603697");
        WebClient.Response next = prompt().on(press(client, done, "ENTER"));
        assertTransfersTo(answer(client, next, "F3", Map.of()), "COMEN01C", "USER0001", "F3", null, null);
    }

    // ------------------------------------------------------------------ protected fields

    /**
     * While the program asks for the two numbers the four fields of the card are protected:
     * values posted for them are ignored. Beside the numbers of card A they change nothing of
     * what is shown; beside a refused number they are not shown.
     */
    @Test
    void detailsPostedWhileTheProgramAsksForTheNumbersAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        Map<String, String> details = Map.of("CRDNAME", "MALLORY", "CRDSTCD", "N", "EXPMON", "12", "EXPYEAR", "2099",
                "EXPDAY", "31");

        Map<String, String> withNumbers = new LinkedHashMap<>(details);
        withNumbers.putAll(Map.of("ACCTSID", "00000000001", "CARDSID", "9680294154603697"));
        showing(CARD_A).on(press(client, page, "ENTER", withNumbers));

        Map<String, String> withARefusedNumber = new LinkedHashMap<>(details);
        withARefusedNumber.putAll(Map.of("ACCTSID", "ABC", "CARDSID", "9680294154603697"));
        asking("ABC", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                .on(press(client, page, "ENTER", withARefusedNumber));
        assertNothingWritten("by details posted on the prompt");
    }

    /**
     * Once a card is shown its two numbers are protected and a value posted for them is
     * ignored: card B's numbers posted from card A's page with a change are not looked up, the
     * validated page shows card A's numbers, and F5 posted with card B's numbers again saves
     * card A with its own account number. Card B is untouched.
     */
    @Test
    void numbersPostedForAShownCardAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = openCard(client, CARD_A);
        Map<String, String> otherNumbers = Map.of("ACCTSID", CARD_B.account(), "CARDSID", CARD_B.number());

        showing(CARD_A).message(NO_CHANGE).on(press(client, page, "ENTER", otherNumbers));

        Map<String, String> change = new LinkedHashMap<>(otherNumbers);
        change.put("EXPMON", "06");
        WebClient.Response valid = validated(CARD_A).month("06").on(press(client, page, "ENTER", change));
        savedPage(CARD_A).month("06").on(press(client, valid, "F5", otherNumbers));

        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"),
                written("9680294154603697"), "the record of card A");
        assertOtherCardsUnchanged("9680294154603697");
    }

    /**
     * On the validated page all six fields are protected: F5 saves the values that were
     * validated, not the ones posted with the F5. On the page of the save a second post changes
     * nothing either.
     */
    @Test
    void valuesPostedWithF5ForAValidatedChangeAreIgnored() {
        WebClient client = browser();
        WebClient.Response valid = validated(CARD_A).month("06")
                .on(validate(client, openCard(client, CARD_A), "EXPMON", "06"));

        WebClient.Response done = savedPage(CARD_A).month("06").on(press(client, valid, "F5",
                Map.of("CRDNAME", "MALLORY", "CRDSTCD", "N", "EXPMON", "12", "EXPYEAR", "2099", "EXPDAY", "31")));
        String afterTheSave = written("9680294154603697");
        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"), afterTheSave,
                "the record of card A");

        prompt().on(press(client, done, "F5", Map.of("CRDNAME", "MALLORY", "EXPMON", "12")));
        assertEquals(afterTheSave, written("9680294154603697"), "the record after F5 on the page of the save");
    }

    /**
     * What is posted for the header, the two message lines or the two key lines is never read,
     * although the information line can be typed over.
     */
    @Test
    void whatIsPostedForTheHeaderAndTheMessageLinesIsNeverRead() {
        WebClient client = browser();
        WebClient.Response page = openCard(client, CARD_A);
        Map<String, String> noise = Map.of("INFOMSG", "Changes committed to database", "ERRMSG", "hello",
                "FKEYS", "F5=Delete", "FKEYSC", "F9=Save", "PGMNAME", "COSGN00C", "TRNNAME", "CC00",
                "TITLE01", "Mallory", "CURDATE", "12/31/99");

        showing(CARD_A).message(NO_CHANGE).on(press(client, page, "ENTER", noise));
        Map<String, String> change = new LinkedHashMap<>(noise);
        change.put("CRDSTCD", "N");
        validated(CARD_A).status("N").on(press(client, page, "ENTER", change));
        assertNothingWritten("by values posted for fields the program never reads");
    }

    /**
     * Clear, PA1 and PA2 bring no field at all, the protected ones included. On the prompt:
     * 'No input received' with '*' in both numbers. On a shown card: all four fields refused as
     * not supplied and the two numbers empty. On the validated page: every field empty, the
     * page still validated, and F5 then cannot lock a record.
     */
    @Test
    void clearAndThePaKeysBringNoFieldAtAll() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            asking(STAR, STAR).message(NO_INPUT).inError("ACCTSID", "CARDSID").on(keyAlone(client, page, key));
        }

        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            refused(CARD_A).account("").number("").name(STAR).status(STAR).month(STAR).year(STAR).message(NO_NAME)
                    .cursor("CRDNAME").inError("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR").on(keyAlone(client, shown, key));
        }

        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        WebClient.Response emptied = validated(CARD_A).account("").number("").noDetails().on(keyAlone(client, valid, "CLEAR"));
        failed(CARD_A).account("").number("").noDetails().message(NOT_LOCKED).on(press(client, emptied, "F5"));
        assertNothingWritten("by Clear and the PA keys");
    }

    // ------------------------------------------------------------------ the day

    /**
     * The day of the expiry date is never written into a page: the element of EXPDAY is there
     * on every page, hidden and empty, and the '20' of card A stands nowhere in it. The day is
     * never taken from a post either: with EXPDAY=31 posted on every key the record keeps the
     * fetched day.
     */
    @Test
    void theDayIsNeverInThePageAndNeverTakenFromAPost() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);
        assertFalse(tag(shown, "EXPDAY").contains("20"), "the day is in the page: " + tag(shown, "EXPDAY"));

        showing(CARD_A).message(NO_CHANGE).on(press(client, shown, "ENTER", Map.of("EXPDAY", "31")));
        WebClient.Response valid = validated(CARD_A).month("06")
                .on(press(client, shown, "ENTER", Map.of("EXPMON", "06", "EXPDAY", "31")));
        assertFalse(tag(valid, "EXPDAY").contains("20"), "the day is in the validated page: " + tag(valid, "EXPDAY"));
        WebClient.Response done = savedPage(CARD_A).month("06").on(press(client, valid, "F5", Map.of("EXPDAY", "31")));
        assertFalse(tag(done, "EXPDAY").contains("20"), "the day is in the page of the save: " + tag(done, "EXPDAY"));

        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"),
                written("9680294154603697"), "the record of card A");
    }

    // ------------------------------------------------------------------ messages, cursor, marks

    /**
     * Every text of the message line is an error, and after a save the line is empty: the
     * confirmation 'Changes committed to database' stands in the information line, which is a
     * field of the page and no message.
     *
     * <p>The empty message line of that one page is marked as a success, the mark by which a
     * write screen tells that the save went through; the confirmation itself has no kind, and
     * the page that asks for the next card has none on its message line either.
     */
    @Test
    void everyMessageIsAnErrorAndTheConfirmationOfASaveIsInTheInformationLine() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);

        asking(STAR, STAR).message(NO_INPUT).inError("ACCTSID", "CARDSID").on(press(client, page, "ENTER"));
        asking("00000000001", "1111111111111111").message(NOT_FOUND).inError("ACCTSID", "CARDSID")
                .on(lookUp(client, page, "00000000001", "1111111111111111"));
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        showing(CARD_A).message(NO_CHANGE).on(press(client, shown, "ENTER"));

        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        rewrite(CARD_A.withName("Other Name"));
        showing(CARD_A.withName("Other Name")).message(CHANGED_BY_SOMEONE).on(press(client, valid, "F5"));

        WebClient.Response again = showing(CARD_A.withName("Other Name")).on(
                lookUp(client, prompt().on(client.get(UPDATE)), CARD_A.account(), CARD_A.number()));
        WebClient.Response done = savedPage(CARD_A).name("OTHER NAME").status("N")
                .on(press(client, validated(CARD_A).name("OTHER NAME").status("N").on(validate(client, again, "CRDSTCD", "N")), "F5"));
        assertEquals("", shown(done, "ERRMSG"), "ERRMSG after the save");
        assertEquals("success", attribute(tag(done, "ERRMSG"), "data-message-kind"),
                "the empty message line of the page of a save is not marked as a success");
        assertEquals("Changes committed to database", shown(done, "INFOMSG").strip(), "INFOMSG after the save");
        assertNull(attribute(tag(done, "INFOMSG"), "data-message-kind"), "the confirmation in the information line has a kind");
        assertNoKindBehindTheSave(prompt().on(press(client, done, "ENTER")));
    }

    /**
     * The success belongs to the page of the save alone. The page that follows it, the card being
     * done with, asks for the next card: its message line is empty and has no kind.
     */
    private static void assertNoKindBehindTheSave(WebClient.Response done) {
        assertEquals("", shown(done, "ERRMSG"), "ERRMSG of the page behind the save");
        assertNull(attribute(tag(done, "ERRMSG"), "data-message-kind"), "the empty message line has a kind");
    }

    /**
     * The cursor and the marks follow the edits of the two numbers (3300-SETUP-SCREEN-ATTRS
     * 1211-1261): a missing or refused account number has the cursor and is marked; with the
     * account number valid a missing or refused card number has it; with both refused both are
     * marked and the cursor is in the account number; a card that was not found marks both. A
     * valid number beside a refused one is not marked.
     */
    @Test
    void theCursorAndTheMarksFollowTheEditsOfTheTwoNumbers() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);

        asking(STAR, "9680294154603697").message(NO_ACCOUNT).inError("ACCTSID")
                .on(lookUp(client, page, "", "9680294154603697"));
        asking("ABC", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                .on(lookUp(client, page, "ABC", "9680294154603697"));
        asking("00000000001", STAR).message(NO_CARD).cursor("CARDSID").inError("CARDSID")
                .on(lookUp(client, page, "00000000001", ""));
        asking("00000000001", "4111").message(CARD_REFUSED).cursor("CARDSID").inError("CARDSID")
                .on(lookUp(client, page, "00000000001", "4111"));
        asking("ABC", "XYZ").message(ACCOUNT_REFUSED).inError("ACCTSID", "CARDSID")
                .on(lookUp(client, page, "ABC", "XYZ"));
        asking("00000000001", "1111111111111111").message(NOT_FOUND).inError("ACCTSID", "CARDSID")
                .on(lookUp(client, page, "00000000001", "1111111111111111"));
        showing(CARD_A).on(lookUp(client, page, "00000000001", "9680294154603697"));
    }

    /**
     * On a refused page the cursor is in the first of the four fields that failed, in the order
     * name, status, month, year, and exactly the fields that failed are marked. After the
     * no-change answer the cursor is in the name and nothing is marked; after F12 abandoned a
     * refused value nothing is marked although the message stays.
     */
    @Test
    void theCursorAndTheMarksFollowTheEditsOfTheFourFields() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        refused(CARD_A).name("J0HN").status("X").month("13").year("1900").message(NAME_REFUSED).cursor("CRDNAME")
                .inError("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR").on(press(client, shown, "ENTER",
                        Map.of("CRDNAME", "J0HN", "CRDSTCD", "X", "EXPMON", "13", "EXPYEAR", "1900")));
        refused(CARD_A).status("X").month("13").message(STATUS_REFUSED).cursor("CRDSTCD").inError("CRDSTCD", "EXPMON")
                .on(press(client, shown, "ENTER", Map.of("CRDSTCD", "X", "EXPMON", "13")));
        refused(CARD_A).month("13").message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                .on(press(client, shown, "ENTER", Map.of("EXPMON", "13")));
        refused(CARD_A).year("1900").message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                .on(press(client, shown, "ENTER", Map.of("EXPYEAR", "1900")));
        refused(CARD_A).name(STAR).message(NO_NAME).cursor("CRDNAME").inError("CRDNAME")
                .on(press(client, shown, "ENTER", Map.of("CRDNAME", "")));

        showing(CARD_A).message(NO_CHANGE).on(press(client, shown, "ENTER"));
        showing(CARD_A).message(MONTH_REFUSED).on(press(client, shown, "F12", Map.of("EXPMON", "13")));
        validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
    }

    // ------------------------------------------------------------------ the page and its keys

    /**
     * The page carries each of the 17 fields of the map once, the literals of the map as text,
     * and a button for Enter, F3, F5 and F12 on every page whatever the state; none for Clear
     * and the PA keys.
     */
    @Test
    void thePageCarriesTheFieldsKeysAndLiteralsOfTheMap() {
        WebClient client = browser();
        WebClient.Response prompt = openCardUpdate(client);
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, prompt, CARD_A.account(), CARD_A.number()));
        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));

        for (WebClient.Response page : List.of(prompt, shown, valid)) {
            for (String field : FIELDS) {
                assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                        "elements for " + field);
            }
            for (String key : List.of("ENTER", "F3", "F5", "F12")) {
                assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                        "the page has no button for " + key);
            }
            for (String key : List.of("CLEAR", "PA1", "PA2")) {
                assertFalse(page.body().contains("data-key=\"" + key + "\""), "the page has a button for " + key);
            }
            String text = unescape(page.body().replaceAll("<[^>]*>", " ")).replaceAll("\\s+", " ");
            for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "Update Credit Card Details",
                    "Account Number", "Card Number", "Name on card", "Card Active Y/N", "Expiry Date")) {
                assertTrue(text.contains(literal), "the page does not show '" + literal + "'");
            }
        }
    }

    /**
     * Every key F1 to F24 is answered, with no message for a key the program does not use: on a
     * shown card with a change typed each validates as Enter does, but F3 and F15, which leave,
     * and F12 and F24, which read the card again; a key that is no key, and no key at all, are
     * an Enter. On the validated page only F5 and F17 save.
     */
    @Test
    void everyKeyIsAnsweredAndOnlyF5OnTheValidatedPageSaves() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        for (int n = 1; n <= 24; n++) {
            String key = "F" + n;
            if (n == 3 || n == 15) {
                assertTransfersTo(answer(client, shown, key, Map.of("CRDSTCD", "N")), "COMEN01C", "USER0001", key,
                        "00000000001", "9680294154603697");
            } else if (n == 12 || n == 24) {
                showing(CARD_A).on(press(client, shown, key, Map.of("CRDSTCD", "N")));
            } else {
                validated(CARD_A).status("N").on(press(client, shown, key, Map.of("CRDSTCD", "N")));
            }
        }
        for (String noKey : Arrays.asList(null, "", "F25", "enter", "PF5", "<script>")) {
            validated(CARD_A).status("N").on(press(client, shown, noKey, Map.of("CRDSTCD", "N")));
        }
        assertNothingWritten("by any key on a shown card");

        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        for (String key : List.of("ENTER", "F1", "F4", "F6", "F9", "F11", "F13", "F23")) {
            validated(CARD_A).status("N").on(press(client, valid, key));
        }
        assertNothingWritten("by a key that is not F5 on the validated page");
        savedPage(CARD_A).status("N").on(press(client, valid, "F17"));
        assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N"),
                written("9680294154603697"), "the record of card A");
    }

    // ------------------------------------------------------------------ no request ends in a server error

    /**
     * A missing parameter is an empty field, an unknown one is ignored: a post from the prompt
     * with neither number is 'No input received'; from a shown card with none of the four fields
     * it is a refusal with every field missing; with nothing but what the page carries it is an
     * Enter that brought nothing.
     */
    @Test
    void missingAndUnknownParametersAreAnsweredByTheProgram() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);

        Map<String, String> only = carried(page);
        only.put("key", "ENTER");
        only.put("NOSUCHFIELD", "9680294154603697");
        asking(STAR, STAR).message(NO_INPUT).inError("ACCTSID", "CARDSID")
                .on(updatePage(client, client.send("POST", UPDATE, WebClient.encode(only))));

        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        Map<String, String> none = carried(shown);
        none.put("key", "ENTER");
        refused(CARD_A).account("").number("").name(STAR).status(STAR).month(STAR).year(STAR).message(NO_NAME)
                .cursor("CRDNAME").inError("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR")
                .on(updatePage(client, client.send("POST", UPDATE, WebClient.encode(none))));

        WebClient.Response empty = followed(client, client.send("POST", UPDATE, ""));
        assertTrue(empty.status() < 500, "an empty post ends in status " + empty.status());
        assertNothingWritten("by incomplete posts");
    }

    /**
     * A value longer than its field is cut to the field before anything looks at it: twelve
     * digits are the first eleven of the account number, seventeen the first sixteen of the card
     * number; a status of two characters is its first, a month of three its first two, a year
     * of five its first four, a name of fifty-one letters its first fifty, which are saved.
     */
    @Test
    void valuesLongerThanTheirFieldAreCutToTheField() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);

        asking("1234567890A", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                .on(lookUp(client, page, "1234567890AB", "9680294154603697"));
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, "000000000019", "96802941546036979"));

        String fiftyOne = "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXY";
        String fifty = fiftyOne.substring(0, 50);
        WebClient.Response valid = validated(CARD_A).name(fifty).status("N").month("12").year("2026").on(press(client,
                shown, "ENTER", Map.of("CRDNAME", fiftyOne, "CRDSTCD", "NO", "EXPMON", "123", "EXPYEAR", "20265")));
        savedPage(CARD_A).name(fifty).status("N").month("12").year("2026").on(press(client, valid, "F5"));
        assertEquals(saved("9680294154603697", "00000000001", fifty, "2026-12-20", "N"), written("9680294154603697"),
                "the record of card A");
    }

    /**
     * Letters outside A to Z are no letters of the name edit: an accented letter leaves a
     * character behind and the name is refused. A character outside ISO 8859-1 reaches the
     * program as a question mark and a control character as it is; neither is a letter, a 'Y',
     * an 'N' or a digit, so each fails the edit of its field like any other character. Every
     * such refusal is the ordinary page of a refusal: the message of the first failing edit,
     * the value shown again as the program received it (a control character as a blank), the
     * other three fields as fetched, the two numbers protected, the four fields open, the field
     * in error marked and holding the cursor. None ends the request in an error page and nothing
     * is written.
     */
    @Test
    void charactersATerminalCannotSendFailTheEditOfTheirField() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        Map<String, String> names = new LinkedHashMap<>();
        names.put("REN\u00c9", "REN\u00c9");
        names.put("JOS\u00c9 M\u00dcLLER", "JOS\u00c9 M\u00dcLLER");
        names.put("ren\u00e9", "ren\u00e9");
        names.put("\u6f22\u5b57", "??");
        names.put("JOHN \u20ac", "JOHN ?");
        names.put("JOHN\u0007SMITH", "JOHN SMITH");
        names.put("<b>JOHN</b>", "<b>JOHN</b>");
        names.put("' OR 1=1 --", "' OR 1=1 --");
        names.forEach((typed, shownAgain) -> refused(CARD_A).name(shownAgain).message(NAME_REFUSED)
                .cursor("CRDNAME").inError("CRDNAME").on(press(client, shown, "ENTER", Map.of("CRDNAME", typed))));

        Map<String, String> statuses = new LinkedHashMap<>();
        statuses.put("\u00c9", "\u00c9");
        statuses.put("\u6f22", "?");
        statuses.put("\u0007", "");
        statuses.put("<", "<");
        statuses.forEach((typed, shownAgain) -> refused(CARD_A).status(shownAgain).message(STATUS_REFUSED)
                .cursor("CRDSTCD").inError("CRDSTCD").on(press(client, shown, "ENTER", Map.of("CRDSTCD", typed))));

        Map<String, String> months = new LinkedHashMap<>();
        months.put("\u00c91", "\u00c91");
        months.put("1\u6f22", "1?");
        months.forEach((typed, shownAgain) -> refused(CARD_A).month(shownAgain).message(MONTH_REFUSED)
                .cursor("EXPMON").inError("EXPMON").on(press(client, shown, "ENTER", Map.of("EXPMON", typed))));

        Map<String, String> years = new LinkedHashMap<>();
        years.put("2\u00c925", "2\u00c925");
        years.put("20\u6f225", "20?5");
        years.forEach((typed, shownAgain) -> refused(CARD_A).year(shownAgain).message(YEAR_REFUSED)
                .cursor("EXPYEAR").inError("EXPYEAR").on(press(client, shown, "ENTER", Map.of("EXPYEAR", typed))));

        refused(CARD_A).name("??").status("?").month("1?").year("20?5").message(NAME_REFUSED).cursor("CRDNAME")
                .inError("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR").on(press(client, shown, "ENTER",
                        Map.of("CRDNAME", "\u6f22\u5b57", "CRDSTCD", "\u6f22", "EXPMON", "1\u6f22", "EXPYEAR", "20\u6f225")));

        WebClient.Response page = prompt().on(client.get(UPDATE));
        Map<String, String> accounts = new LinkedHashMap<>();
        accounts.put("\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9",
                "\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9\u00c9");
        accounts.put("0000000000\u6f22", "0000000000?");
        accounts.put("00000\u000700001", "00000 00001");
        accounts.put("<b>1</b>", "<b>1</b>");
        accounts.forEach((typed, shownAgain) -> asking(shownAgain, "9680294154603697").message(ACCOUNT_REFUSED)
                .inError("ACCTSID").on(lookUp(client, page, typed, "9680294154603697")));

        Map<String, String> numbers = new LinkedHashMap<>();
        numbers.put("968029415460369\u00c9", "968029415460369\u00c9");
        numbers.put("\u6f22680294154603697", "?680294154603697");
        numbers.put("9680\u000729415460369", "9680 29415460369");
        numbers.forEach((typed, shownAgain) -> asking("00000000001", shownAgain).message(CARD_REFUSED)
                .cursor("CARDSID").inError("CARDSID").on(lookUp(client, page, "00000000001", typed)));
        assertNothingWritten("by characters a terminal cannot send");
    }

    // ------------------------------------------------------------------ the file

    /**
     * A card file that cannot be opened reaches the user as the program's message with the
     * responses of a file that is not open, RESP 19 and RESP2 60: from the prompt, still asking,
     * the account number marked; on F12 of a shown card, on the page of the card. A save then
     * cannot lock the record. None is an error page.
     */
    @Test
    void aCardFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        Files.delete(cardFile());

        asking("00000000001", "9680294154603697").message(FILE_NOT_OPEN).inError("ACCTSID")
                .on(lookUp(client, page, "00000000001", "9680294154603697"));
        WebClient.Response reRead = press(client, shown, "F12");
        assertEquals(FILE_NOT_OPEN, shown(reRead, "ERRMSG"), "message of F12 with the card file away");
        assertEquals(State.SHOWN.info, shown(reRead, "INFOMSG").strip(), "INFOMSG of F12 with the card file away");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(press(client, valid, "F5"));
    }

    /**
     * The same on arrival from the card list: the list hands a row over, the card file cannot
     * be opened, and the screen is entered in the state of a shown card with the file error
     * message, the row's numbers protected and marked only in the account number, the four
     * fields empty and open.
     */
    @Test
    void aCardFileThatCannotBeOpenedOnArrivalFromTheListShowsTheSameResponses() throws Exception {
        WebClient client = browser();
        WebClient.Response list = followed(client, option(client, signOn(client, "USER0001"), "03"));
        Map<String, String> form = inputs(list);
        form.putAll(Map.of("CRDSEL2", "U", "key", "ENTER"));
        Files.delete(cardFile());

        WebClient.Response page = updatePage(client, client.send("POST", LIST, WebClient.encode(form)));
        showing(ROW_2).noDetails().message(FILE_NOT_OPEN).inError("ACCTSID").on(page);
    }

    /**
     * A card that vanished between two requests is the program's own answer each time: not
     * found from the prompt; 'Could not lock record for update' on F5; and on F12 the page of
     * the card with 'Did not find cards for this search condition', both numbers marked.
     */
    @Test
    void aCardThatVanishedBetweenTwoRequestsIsAnsweredByTheProgram() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        delete(CARD_A.number());

        asking("00000000001", "9680294154603697").message(NOT_FOUND).inError("ACCTSID", "CARDSID")
                .on(lookUp(client, page, "00000000001", "9680294154603697"));
        failed(CARD_A).status("N").message(NOT_LOCKED).on(press(client, valid, "F5"));
        WebClient.Response reRead = press(client, valid, "F12");
        assertEquals(NOT_FOUND, shown(reRead, "ERRMSG"), "message of F12 on a card that is gone");
        assertEquals(State.SHOWN.info, shown(reRead, "INFOMSG").strip(), "INFOMSG of F12 on a card that is gone");
        assertEquals("IMMANUEL KESSLER", shown(reRead, "CRDNAME"), "CRDNAME of F12 on a card that is gone");
        assertEquals("true", attribute(tag(reRead, "ACCTSID"), "aria-invalid"), "ACCTSID is not marked");
        assertEquals("true", attribute(tag(reRead, "CARDSID"), "aria-invalid"), "CARDSID is not marked");
    }

    /**
     * A rewrite the file refuses after a good read for update reaches the user as 'Update of
     * record failed' on the page of a failed save, and the record is as it was.
     */
    @Test
    void aRewriteTheFileRefusesIsAnsweredUpdateOfRecordFailed() {
        WebClient client = browser();
        WebClient.Response valid = validated(CARD_A).month("06")
                .on(validate(client, openCard(client, CARD_A), "EXPMON", "06"));
        assertTrue(cardFile().toFile().setReadOnly());
        assertTrue(dir.toFile().setReadOnly());
        try {
            failed(CARD_A).month("06").message(UPDATE_FAILED).on(press(client, valid, "F5"));
        } finally {
            assertTrue(dir.toFile().setWritable(true));
            assertTrue(cardFile().toFile().setWritable(true));
        }
        assertNothingWritten("by a rewrite the file refused");
    }

    // ------------------------------------------------------------------ a repeated submit

    /**
     * The F5 of a validated page posted a second time is answered by the change check, not by a
     * second write: the first save changed the record (the CVV at least), so the answer is
     * 'Record changed by some one else. Please review' with the saved values shown as the
     * card's, and the record is what the first save wrote.
     */
    @Test
    void aRepeatedF5IsAnsweredByTheChangeCheck() {
        WebClient client = browser();
        WebClient.Response valid = validated(CARD_A).month("06")
                .on(validate(client, openCard(client, CARD_A), "EXPMON", "06"));

        savedPage(CARD_A).month("06").on(press(client, valid, "F5"));
        String afterTheSave = written("9680294154603697");
        showing(CARD_A).month("06").message(CHANGED_BY_SOMEONE).on(press(client, valid, "F5"));
        showing(CARD_A).month("06").message(CHANGED_BY_SOMEONE).on(press(client, valid, "F5"));
        assertEquals(afterTheSave, written("9680294154603697"), "the record after F5 was posted again");
    }

    // ------------------------------------------------------------------ the session

    /**
     * The program starts and ends no session, and opening the screen and every answer that
     * stays on it change no user type: an administrator who opens the screen by its address,
     * looks a card up, is refused, validates and saves is still an administrator, in the same
     * session. The transfer of F3 makes the same user a regular user: the routes for
     * administrators are then refused as for any regular user.
     */
    @Test
    void aTransferOutMakesAnAdministratorARegularUserOfTheSameSession() {
        WebClient client = browser();
        WebClient.Response menu = signOn(client, "ADMIN001");
        assertEquals("COADM01C", menu.program(), "ADMIN001 arrives on the menu for administrators");
        String session = session(client);

        WebClient.Response page = prompt().on(client.get(UPDATE));
        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        refused(CARD_A).month("13").message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                .on(press(client, shown, "ENTER", Map.of("EXPMON", "13")));
        WebClient.Response valid = validated(CARD_A).status("N").on(validate(client, shown, "CRDSTCD", "N"));
        WebClient.Response done = savedPage(CARD_A).status("N").on(press(client, valid, "F5"));
        assertEquals(session, session(client), "the session changed while the screen was shown");
        WebClient.Response adminMenu = client.get(ADMIN_MENU);
        assertTrue(adminMenu.status() == 200 && "COADM01C".equals(adminMenu.program()),
                "the menu for administrators does not open after a save (status " + adminMenu.status() + ")");

        WebClient.Response left = answer(client, done, "F3", Map.of());
        assertTransfersTo(left, "COMEN01C", "ADMIN001", "F3", "00000000001", "9680294154603697");
        assertEquals("COMEN01C", followed(client, left).program(), "the main menu is shown");
        assertEquals(session, session(client), "the session is another one after F3");
        WebClient.Response refused = client.get(ADMIN_MENU);
        assertTrue(refused.isRedirect() && MENU.equals(path(refused.location())),
                "the menu for administrators is not refused after F3 (status " + refused.status() + ")");
    }

    /**
     * After every redisplay each field shows what the original shows at that point: a refused
     * number, name, status, month or year as typed; a missing one as '*'; after the no-change
     * answer and after F12 the values on file in place of what was typed, the name in upper
     * case.
     */
    @Test
    void everyRedisplayShowsWhatTheOriginalShows() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        refused(CARD_A).name("john smith").month("13").message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                .on(press(client, shown, "ENTER", Map.of("CRDNAME", "john smith", "EXPMON", "13")));
        validated(CARD_A).name("john smith").month("11")
                .on(press(client, shown, "ENTER", Map.of("CRDNAME", "john smith", "EXPMON", "11")));
        showing(CARD_A).message(NO_CHANGE)
                .on(press(client, shown, "ENTER", Map.of("CRDNAME", "Immanuel Kessler", "CRDSTCD", "y")));
        showing(CARD_A).on(press(client, shown, "F12", Map.of("CRDNAME", "john smith", "EXPMON", "11")));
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
     * The header shows the date and the time of each send, not those of the arrival: every send
     * performs 3100-SCREEN-INIT, which takes the current date anew (1062-1074), and nothing of it
     * is kept between two keys. In one conversation, with the clock moved between the keys: the
     * prompt arrives two seconds before the end of 2024 and shows 12/31/24 and 23:59:58; Enter
     * with nothing typed, five seconds later, is refused under 01/01/25 and 00:00:03; card A is
     * shown under 00:00:41; month 13 is refused in the afternoon under 13:05:09; month 06 is
     * validated on 7 March under 03/07/25 and 08:04:05, and saved a second later under 08:04:06;
     * Clear in the last second of 2025 shows the prompt under 12/31/25 and 23:59:59; the card
     * fetched again at midnight shows 01/01/26 and 00:00:00; and F12 the next morning shows
     * 01/02/26 and 09:10:11. Every answer is otherwise the answer of its key, and the save writes
     * what it writes at any other moment.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = new WebClient(moved.baseUrl());
            WebClient.Response taken = option(client, signOn(client, "USER0001"), "05");
            WebClient.Response page = prompt().at("12/31/24", "23:59:58").on(updatePage(client, taken));

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            asking(STAR, STAR).message(NO_INPUT).inError("ACCTSID", "CARDSID").at("01/01/25", "00:00:03")
                    .on(press(client, page, "ENTER"));

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            WebClient.Response shown = showing(CARD_A).at("01/01/25", "00:00:41")
                    .on(lookUp(client, page, CARD_A.account(), CARD_A.number()));

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            WebClient.Response wrong = refused(CARD_A).month("13").message(MONTH_REFUSED).cursor("EXPMON")
                    .inError("EXPMON").at("01/01/25", "13:05:09").on(press(client, shown, "ENTER", Map.of("EXPMON", "13")));

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            WebClient.Response valid = validated(CARD_A).month("06").at("03/07/25", "08:04:05")
                    .on(press(client, wrong, "ENTER", Map.of("EXPMON", "06")));
            assertNothingWritten("before F5");

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            WebClient.Response done = savedPage(CARD_A).month("06").at("03/07/25", "08:04:06")
                    .on(press(client, valid, "F5"));
            assertEquals(saved("9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y"),
                    written("9680294154603697"), "the record of card A");

            MovableClock.moveTo("2025-12-31T23:59:59Z");
            WebClient.Response next = prompt().at("12/31/25", "23:59:59").on(keyAlone(client, done, "CLEAR"));

            MovableClock.moveTo("2026-01-01T00:00:00Z");
            WebClient.Response again = showing(CARD_A).month("06").at("01/01/26", "00:00:00")
                    .on(lookUp(client, next, CARD_A.account(), CARD_A.number()));

            MovableClock.moveTo("2026-01-02T09:10:11Z");
            showing(CARD_A).month("06").message(NO_CHANGE).at("01/02/26", "09:10:11").on(press(client, again, "F12"));
        }
        assertOtherCardsUnchanged("9680294154603697");
    }

    // ---------------------------------- held to the program's source

    /**
     * EXPMON and EXPYEAR are right-justified and zero-filled by the map (JUSTIFY=(RIGHT)): a
     * short value reaches the program filled with zeros on the left. '9' in the month is '09',
     * valid, and the stored date carries '-09-': row 1 of the card list, expiring '2023-03-09',
     * is stored as '2023-09-09'. Each of '1' to '9' validates as '01' to '09'.
     */
    @Test
    void aMonthOfOneDigitIsZeroFilledAndAccepted() {
        WebClient client = browser();
        WebClient.Response shown = showing(ROW_1).on(lookUp(client, openCardUpdate(client), ROW_1.account(), ROW_1.number()));

        for (int month = 1; month <= 9; month++) {
            if (month != 3) {
                validated(ROW_1).month("0" + month).on(validate(client, shown, "EXPMON", String.valueOf(month)));
            }
        }
        WebClient.Response valid = validated(ROW_1).month("09").on(validate(client, shown, "EXPMON", "9"));
        savedPage(ROW_1).month("09").on(press(client, valid, "F5"));
        assertEquals(saved("0500024453765740", "00000000050", "ANIYA VON", "2023-09-09", "Y"),
                written("0500024453765740"), "the record of the card");
    }

    /**
     * A month or year retyped in a shorter form is compared as the program receives it: '5' for
     * the '05' on file arrives as '05' and is no change; '25' for the year arrives as '0025',
     * which is a change, and is refused with the year message and shown zero-filled. No century
     * is assumed: '26' is '0026', '999' is '0999'.
     */
    @Test
    void aShortMonthOrYearIsComparedAndShownZeroFilled() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        showing(CARD_A).message(NO_CHANGE).on(press(client, shown, "ENTER", Map.of("EXPMON", "5")));
        for (Map.Entry<String, String> year : Map.of("25", "0025", "26", "0026", "999", "0999", "1", "0001").entrySet()) {
            refused(CARD_A).year(year.getValue()).message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                    .on(press(client, shown, "ENTER", Map.of("EXPYEAR", year.getKey())));
        }
        assertNothingWritten("by a short month or year");
    }

    /**
     * Zeros shorter than the field are zeros of full length once the map has filled them: '0'
     * in the month and '0', '00' and '000' in the year count as not supplied and are shown as
     * '*'. A letter or a '*' typed alone arrives behind zeros, '0A', '0*', '000A', and is refused
     * and shown so; a typed blank arrives as a zero and a blank and is refused likewise.
     */
    @Test
    void shortZerosLettersAndBlanksInMonthAndYearArriveZeroFilled() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        refused(CARD_A).month(STAR).message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                .on(press(client, shown, "ENTER", Map.of("EXPMON", "0")));
        for (String zeros : List.of("0", "00", "000")) {
            refused(CARD_A).year(STAR).message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                    .on(press(client, shown, "ENTER", Map.of("EXPYEAR", zeros)));
        }
        for (Map.Entry<String, String> month : Map.of("A", "0A", "*", "0*", " ", "0").entrySet()) {
            refused(CARD_A).month(month.getValue()).message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                    .on(press(client, shown, "ENTER", Map.of("EXPMON", month.getKey())));
        }
        refused(CARD_A).year("000A").message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                .on(press(client, shown, "ENTER", Map.of("EXPYEAR", "A")));
        assertNothingWritten("by short values in month and year");
    }

    /**
     * A month or a year with a sign, a point, a blank or a letter in it is no number of the range
     * the program names in its messages: ' 5', '-1', '+1', '.5', '1.' in the month and '20X5',
     * '202E', '202 ', '2.25' in the year are each refused with the message of the field. The
     * answer is the ordinary page of a refusal: the value shown again as received, the name, the
     * status and the other half of the date as fetched, the two numbers protected, the four
     * fields open, the one field marked and holding the cursor. With both wrong at once the
     * message is the month's and both are marked. A refused value sent back untouched is refused
     * again; corrected, the change validates. Nothing is written by any of it.
     */
    @Test
    void aMonthOrYearWithASignAPointABlankOrALetterIsRefused() {
        WebClient client = browser();
        WebClient.Response shown = openCard(client, CARD_A);

        for (String month : List.of(" 5", "-1", "+1", ".5", "1.")) {
            WebClient.Response answer = refused(CARD_A).month(month).message(MONTH_REFUSED).cursor("EXPMON")
                    .inError("EXPMON").on(press(client, shown, "ENTER", Map.of("EXPMON", month)));
            refused(CARD_A).month(month).message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                    .on(press(client, answer, "ENTER"));
            validated(CARD_A).month("06").on(press(client, answer, "ENTER", Map.of("EXPMON", "06")));
        }
        for (String year : List.of("20X5", "202E", "202 ", "2.25")) {
            WebClient.Response answer = refused(CARD_A).year(year.stripTrailing()).message(YEAR_REFUSED)
                    .cursor("EXPYEAR").inError("EXPYEAR").on(press(client, shown, "ENTER", Map.of("EXPYEAR", year)));
            if (year.equals(year.stripTrailing())) {
                refused(CARD_A).year(year).message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                        .on(press(client, answer, "ENTER"));
            }
            validated(CARD_A).year("2026").on(press(client, answer, "ENTER", Map.of("EXPYEAR", "2026")));
        }
        refused(CARD_A).status("N").month("-1").year("202E").message(MONTH_REFUSED).cursor("EXPMON")
                .inError("EXPMON", "EXPYEAR").on(press(client, shown, "ENTER",
                        Map.of("CRDSTCD", "N", "EXPMON", "-1", "EXPYEAR", "202E")));
        showing(CARD_A).message(MONTH_REFUSED).on(press(client, shown, "F12", Map.of("EXPMON", "+1")));
        assertNothingWritten("by a month or year that is no number");
    }

    /**
     * Two '*' in a number are no lone '*' and no number: the field's message, and the value
     * shown again as typed like any other refused number, marked and with the cursor, the other
     * number kept, the four fields of the card empty and protected. In both numbers at once the
     * message is the account's and both are marked. No card is looked up and no record changes;
     * sent back untouched the value is refused again, and overtyped with the number of a card
     * it shows that card.
     */
    @Test
    void twoStarsInANumberAreRefusedAndShownAgain() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);

        WebClient.Response account = asking("**", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                .on(lookUp(client, page, "**", "9680294154603697"));
        assertNothingWritten("by an account number of two stars");
        asking("**", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID").on(press(client, account, "ENTER"));
        showing(CARD_A).on(press(client, account, "ENTER", Map.of("ACCTSID", "00000000001")));

        WebClient.Response number = asking("00000000001", "**").message(CARD_REFUSED).cursor("CARDSID")
                .inError("CARDSID").on(lookUp(client, page, "00000000001", "**"));
        assertNothingWritten("by a card number of two stars");
        asking("00000000001", "**").message(CARD_REFUSED).cursor("CARDSID").inError("CARDSID")
                .on(press(client, number, "ENTER"));
        showing(CARD_A).on(press(client, number, "ENTER", Map.of("CARDSID", "9680294154603697")));

        asking("**", "**").message(ACCOUNT_REFUSED).inError("ACCTSID", "CARDSID").on(lookUp(client, page, "**", "**"));
        asking("**", STAR).message(ACCOUNT_REFUSED).inError("ACCTSID", "CARDSID").on(lookUp(client, page, "**", ""));
        assertNothingWritten("by two stars in a number");
    }

    /**
     * A field emptied after the page showed content in it holds nothing: the terminal does not
     * transmit it and the program receives LOW-VALUES. A refused account number erased is
     * 'Account number not provided'; both numbers erased, 'No input received'; on a shown card
     * the name, the status, the month and the year erased are each refused as not supplied with
     * '*' in the field.
     */
    @Test
    void aFieldEmptiedAfterThePageShowedContentInItHoldsNothing() {
        WebClient client = browser();
        WebClient.Response page = openCardUpdate(client);
        WebClient.Response refusedNumber = asking("ABC", "9680294154603697").message(ACCOUNT_REFUSED)
                .inError("ACCTSID").on(lookUp(client, page, "ABC", "9680294154603697"));

        asking(STAR, "9680294154603697").message(NO_ACCOUNT).inError("ACCTSID")
                .on(press(client, refusedNumber, "ENTER", Map.of("ACCTSID", "")));
        asking("ABC", STAR).message(ACCOUNT_REFUSED).inError("ACCTSID", "CARDSID")
                .on(press(client, refusedNumber, "ENTER", Map.of("CARDSID", "")));
        asking(STAR, STAR).message(NO_INPUT).inError("ACCTSID", "CARDSID")
                .on(press(client, refusedNumber, "ENTER", Map.of("ACCTSID", "", "CARDSID", "")));

        WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
        refused(CARD_A).name(STAR).message(NO_NAME).cursor("CRDNAME").inError("CRDNAME")
                .on(press(client, shown, "ENTER", Map.of("CRDNAME", "")));
        refused(CARD_A).status(STAR).message(STATUS_REFUSED).cursor("CRDSTCD").inError("CRDSTCD")
                .on(press(client, shown, "ENTER", Map.of("CRDSTCD", "")));
        refused(CARD_A).month(STAR).message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                .on(press(client, shown, "ENTER", Map.of("EXPMON", "")));
        refused(CARD_A).year(STAR).message(YEAR_REFUSED).cursor("EXPYEAR").inError("EXPYEAR")
                .on(press(client, shown, "ENTER", Map.of("EXPYEAR", "")));
        assertNothingWritten("by erased fields");
    }

    /**
     * ABEND-ROUTINE (1531-1553), the label of HANDLE ABEND. With the application started to take
     * a digit half that is no digit for a program check, a mark in a number or in the month or
     * the year ('.', '$', ',', '+', '*': none has a digit half of 0 to 9 in the original's
     * character set) ends the task where the value is compared as a number (727, 770, 898, 934),
     * and the routine answers: the 134 characters of ABEND-DATA as plain text, blank but for
     * 'COCRDUPC', on a page that offers no key and cannot be sent back. Nothing is written. The
     * screen opened anew asks for both numbers. Letters, a hyphen and a blank have a digit half
     * that is a digit and are answered as ever.
     */
    @Test
    void whereAnInvalidDigitIsAProgramCheckAMarkEndsTheTaskInTheAbendRoutine() {
        try (WebApp checking = WebApp.start(dir, INVALID_DIGIT_IS_A_PROGRAM_CHECK)) {
            WebClient client = new WebClient(checking.baseUrl());
            WebClient.Response page = prompt().on(client.get(UPDATE));

            asking("ABC", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                    .on(lookUp(client, page, "ABC", "9680294154603697"));
            asking("-1", "9680294154603697").message(ACCOUNT_REFUSED).inError("ACCTSID")
                    .on(lookUp(client, page, "-1", "9680294154603697"));
            for (String account : List.of(".50", "$600", "1,000", "+1", "**")) {
                assertTheAbendRoutineAnswered(client.send("POST", UPDATE, WebClient.encode(
                        withTyped(page, Map.of("ACCTSID", account, "CARDSID", "9680294154603697")))),
                        "account number '" + account + "'");
            }
            for (String card : List.of("9680.94154603697", "$600", "1,000", "+1")) {
                assertTheAbendRoutineAnswered(client.send("POST", UPDATE, WebClient.encode(
                        withTyped(page, Map.of("ACCTSID", "00000000001", "CARDSID", card)))),
                        "card number '" + card + "'");
            }
            WebClient.Response shown = showing(CARD_A).on(lookUp(client, page, CARD_A.account(), CARD_A.number()));
            for (String month : List.of(".5", "+1", "1.")) {
                assertTheAbendRoutineAnswered(client.send("POST", UPDATE, WebClient.encode(
                        withTyped(shown, Map.of("EXPMON", month)))), "month '" + month + "'");
            }
            for (String year : List.of("2.25", "+202")) {
                assertTheAbendRoutineAnswered(client.send("POST", UPDATE, WebClient.encode(
                        withTyped(shown, Map.of("EXPYEAR", year)))), "year '" + year + "'");
            }
            refused(CARD_A).month("AB").message(MONTH_REFUSED).cursor("EXPMON").inError("EXPMON")
                    .on(press(client, shown, "ENTER", Map.of("EXPMON", "AB")));
            prompt().on(client.get(UPDATE));
        }
        assertNothingWritten("by a task that ended in the abend routine");
    }

    private static Map<String, String> withTyped(WebClient.Response page, Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        form.remove("key");
        form.putAll(typed);
        form.put("key", "ENTER");
        return form;
    }

    /** Asserts that an answer is what ABEND-ROUTINE sends: the 134 characters of ABEND-DATA as the only text, no form, no key. */
    private static void assertTheAbendRoutineAnswered(WebClient.Response answer, String what) {
        assertFalse(answer.isRedirect(), what + ": the task was transferred to " + answer.location());
        Matcher text = Pattern.compile("<(\\w+)\\b[^>]*data-plain-text[^>]*>([^<]*)</").matcher(answer.body());
        assertTrue(text.find(), what + ": the answer carries no plain text (status " + answer.status() + ")");
        assertEquals(ABEND_DATA, unescape(text.group(2)), what + ": the 134 characters of ABEND-DATA");
        assertEquals("pre", text.group(1).toLowerCase(), what + ": the text is not in an element that keeps its blanks");
        assertFalse(answer.body().toLowerCase().contains("<form"), what + ": the page has a form");
        assertFalse(answer.body().contains("data-key="), what + ": the page offers a key");
        assertFalse(answer.body().contains("data-field=\"PGMNAME\""), what + ": a map was sent");
    }
}
