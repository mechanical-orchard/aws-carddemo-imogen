package carddemo.screens.cocrdlic;

import static carddemo.screens.cocrdlic.CocrdlicConversation.ACCOUNT_FILTER_REFUSED;
import static carddemo.screens.cocrdlic.CocrdlicConversation.CARDS;
import static carddemo.screens.cocrdlic.CocrdlicConversation.CARD_FILTER_REFUSED;
import static carddemo.screens.cocrdlic.CocrdlicConversation.INFO_LINE;
import static carddemo.screens.cocrdlic.CocrdlicConversation.INVALID_ACTION_CODE;
import static carddemo.screens.cocrdlic.CocrdlicConversation.NO_MORE_PAGES;
import static carddemo.screens.cocrdlic.CocrdlicConversation.NO_MORE_RECORDS;
import static carddemo.screens.cocrdlic.CocrdlicConversation.NO_PREVIOUS_PAGES;
import static carddemo.screens.cocrdlic.CocrdlicConversation.NO_RECORDS_FOUND;
import static carddemo.screens.cocrdlic.CocrdlicConversation.ONLY_ONE_RECORD;
import static carddemo.screens.cocrdlic.CocrdlicConversation.cardAt;
import static carddemo.screens.cocrdlic.CocrdlicConversation.cards;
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
import carddemo.screens.cocrdlic.CocrdlicConversation.Card;
import carddemo.web.navigation.Navigation;
import carddemo.web.records.CardRecord;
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
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.yaml.snakeyaml.Yaml;

/**
 * What the credit card list (COCRDLIC) must do as a web page and a terminal never shows: which
 * requests reach it and what a request with no session is, what each exit hands to the program
 * it leads to, that a selection and a paging key are resolved against the page that was sent
 * back and not against what the request says about it, where the cursor is and which fields
 * are marked in error, the kind of each message, and what is made of input a browser can send
 * and a terminal cannot. It also holds the answers whose expected values are written from the
 * COBOL source alone: a field erased after the program filled it, the second response of a failed read,
 * and a card file in which no browse can start. Expected texts and states are those of the
 * program, of map CCRDLIA and of the card record CVACT02Y.
 */
class CocrdlicWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String LIST = ScreenCatalog.get().url("COCRDLIC");

    /** The 45 named fields of map CCRDLIA. */
    private static final List<String> FIELDS = fields();

    /** The six fields of the map that are dark (ATTRB=(ASKIP,DRK,FSET)) and that the program never fills. */
    private static final List<String> DARK_FIELDS =
            List.of("CRDSTP2", "CRDSTP3", "CRDSTP4", "CRDSTP5", "CRDSTP6", "CRDSTP7");

    private static Path dir;
    private static WebApp app;

    private static List<String> fields() {
        List<String> names = new ArrayList<>(List.of(
                "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENO", "ACCTSID", "CARDSID"));
        for (int row = 1; row <= 7; row++) {
            names.add("CRDSEL" + row);
            if (row > 1) {
                names.add("CRDSTP" + row);
            }
            names.addAll(List.of("ACCTNO" + row, "CRDNUM" + row, "CRDSTS" + row));
        }
        names.addAll(List.of("INFOMSG", "ERRMSG"));
        return List.copyOf(names);
    }

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cocrdlic-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        cardFileOf(CARDS);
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
    void fiftyCardsOnFile() {
        cardFileOf(CARDS);
    }

    /** Writes the six data files anew: a regular user, an administrator and the given cards. */
    private static void cardFileOf(List<Card> onFile) {
        ScreenData data = new ScreenData(dir);
        CocrdlicConversation.users(data);
        CocrdlicConversation.cardsOnFile(data, onFile);
        data.write();
    }

    private static Path cardFile() {
        return ScreenData.File.CARDDAT.in(dir);
    }

    private static void deleteCard(String number) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(cardFile().toString())) {
            file.openIO("CARDDAT");
            byte[] key = number.getBytes(StandardCharsets.ISO_8859_1);
            file.readAt(key);
            file.delete(key);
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
     * Asserts a transfer as the communication area of the original describes it: the address of
     * the target program, the user the session belongs to, COCRDLIC as the program handing
     * over, the key of the task, and the account and card number carried (null for none).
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
        assertEquals("COCRDLIC", handover.get("fromProgram"), "program handing over");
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
        assertEquals("", handover.get("selected"), "no selection key is handed over");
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

    /** Signs USER0001 on and takes option 03 of the main menu: the list as it arrives from COMEN01C. */
    private static WebClient.Response openTheList(WebClient client) {
        WebClient.Response menu = signOn(client, "USER0001");
        assertEquals("COMEN01C", menu.program(), "USER0001 arrives on the main menu");
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(taken.isRedirect() && LIST.equals(path(taken.location())),
                "option 03 does not transfer to the list (status " + taken.status() + ", to " + taken.location() + ")");
        return listPage(client, taken);
    }

    /** The page of the list an answer leads to; fails when the answer is another page. */
    private static WebClient.Response listPage(WebClient client, WebClient.Response answer) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status(), "status of the answer");
        assertEquals("COCRDLIC", page.program(), "the list is shown");
        return page;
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

    /** Sends a page back with a key and what was typed, and returns the page of the list that answers. */
    private static WebClient.Response press(WebClient client, WebClient.Response page, String key,
            Map<String, String> typed) {
        return listPage(client, answer(client, page, key, typed));
    }

    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return press(client, page, key, Map.of());
    }

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and the page's state, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        return listPage(client,
                client.send("POST", LIST, WebClient.encode(Map.of("state", inputs(page).get("state"), "key", key))));
    }

    private static WebClient.Response pagedForward(WebClient client, WebClient.Response page, int times) {
        WebClient.Response shown = page;
        for (int i = 0; i < times; i++) {
            shown = press(client, shown, "F8");
        }
        return shown;
    }

    // ------------------------------------------------------------------ one send of the list

    private static Expected firstPage() {
        return page("1").rows(cards(1, 7));
    }

    private static Expected page(String number) {
        return new Expected(number);
    }

    /**
     * One send of the list as a page: what each of the 45 fields shows, which can be typed
     * into, which are kept from sight, where the cursor is, which fields are marked in error
     * and the kind of the message.
     */
    private static final class Expected {

        private final String pageNumber;
        private String account = "";
        private String cardFilter = "";
        private final Card[] rows = new Card[7];
        private final String[] codes = {"", "", "", "", "", "", ""};
        private boolean filterInError;
        private String info = INFO_LINE;
        private String message = "";
        private String cursor = "ACCTSID";
        private Set<String> inError = Set.of();

        private Expected(String pageNumber) {
            this.pageNumber = pageNumber;
        }

        Expected rows(List<Card> cards) {
            for (int i = 0; i < cards.size(); i++) {
                rows[i] = cards.get(i);
            }
            return this;
        }

        Expected row(int row, Card card) {
            rows[row - 1] = card;
            return this;
        }

        Expected account(String value) {
            account = value;
            return this;
        }

        Expected card(String value) {
            cardFilter = value;
            return this;
        }

        Expected code(int row, String code) {
            codes[row - 1] = code;
            return this;
        }

        /** A filter is in error: no selection field can be typed into. */
        Expected filterInError() {
            filterInError = true;
            return this;
        }

        Expected message(String text) {
            message = text;
            return this;
        }

        Expected noInfoLine() {
            info = "";
            return this;
        }

        /** The field the cursor is in; ACCTSID unless said otherwise. */
        Expected cursor(String field) {
            cursor = field;
            return this;
        }

        /** The fields marked in error; none unless said otherwise. */
        Expected inError(String... fields) {
            inError = Set.of(fields);
            return this;
        }

        WebClient.Response on(WebClient.Response page) {
            String state = "page " + pageNumber + " with '" + message + "'";
            assertEquals(200, page.status(), state);
            assertEquals("COCRDLIC", page.program(), state + ": the list is shown");
            for (String field : FIELDS) {
                assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                        state + ": " + field + " is on the page once");
            }
            assertEquals("CCLI", shown(page, "TRNNAME"), state + ": TRNNAME");
            assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip(), state + ": TITLE01");
            assertEquals("CardDemo", shown(page, "TITLE02").strip(), state + ": TITLE02");
            assertEquals("01/15/24", shown(page, "CURDATE"), state + ": CURDATE");
            assertEquals("08:30:00", shown(page, "CURTIME"), state + ": CURTIME");
            assertEquals(pageNumber, shown(page, "PAGENO").strip(), state + ": PAGENO");
            assertEquals(account, shown(page, "ACCTSID"), state + ": ACCTSID");
            assertEquals(cardFilter, shown(page, "CARDSID"), state + ": CARDSID");
            Set<String> open = new TreeSet<>(List.of("ACCTSID", "CARDSID"));
            for (int row = 1; row <= 7; row++) {
                Card card = rows[row - 1];
                assertEquals(card == null ? "" : card.account(), shown(page, "ACCTNO" + row), state + ": ACCTNO" + row);
                assertEquals(card == null ? "" : card.number(), shown(page, "CRDNUM" + row), state + ": CRDNUM" + row);
                assertEquals(card == null ? "" : card.status().strip(), shown(page, "CRDSTS" + row),
                        state + ": CRDSTS" + row);
                assertEquals(codes[row - 1], shown(page, "CRDSEL" + row), state + ": CRDSEL" + row);
                if (card != null && !filterInError) {
                    open.add("CRDSEL" + row);
                }
            }
            assertEquals(info, shown(page, "INFOMSG"), state + ": INFOMSG");
            assertEquals(message, shown(page, "ERRMSG"), state + ": ERRMSG");
            assertStateOfTheFields(page, state, open);
            return page;
        }

        /**
         * Protection, visibility, cursor, error marks and the kind of the message. The two
         * filters and the selection fields of rows with a card can be typed into, the selection
         * fields not while a filter is in error; nothing else ever can. The six status marks
         * are the only fields kept from sight, are no inputs and have no content; an empty
         * information line is not kept from sight. Every text of the message line is an error
         * (the map's red is never changed); the information line is a field of its own with
         * no kind.
         */
        private void assertStateOfTheFields(WebClient.Response page, String state, Set<String> open) {
            for (String field : FIELDS) {
                String shownAs = tag(page, field);
                assertEquals(open.contains(field), isOpen(shownAs),
                        state + ": " + field + (open.contains(field) ? " cannot" : " can") + " be typed into");
                if (DARK_FIELDS.contains(field)) {
                    assertTrue(isHidden(shownAs), state + ": " + field + " is not kept from sight");
                    assertFalse(isInput(shownAs), state + ": " + field + " is an input");
                    assertNull(attribute(shownAs, "value"), state + ": " + field + " carries a value");
                    assertEquals("", shown(page, field), state + ": " + field + " has content");
                } else {
                    assertFalse(isHidden(shownAs), state + ": " + field + " is kept from sight");
                }
                assertEquals(inError.contains(field), "true".equals(attribute(shownAs, "aria-invalid")),
                        state + ": " + field + (inError.contains(field) ? " is not" : " is") + " marked in error");
                assertEquals(field.equals(cursor), Pattern.compile("(?<![\\w-])autofocus\\b").matcher(shownAs).find(),
                        state + ": the cursor is" + (field.equals(cursor) ? " not" : "") + " in " + field);
            }
            assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                    state + ": exactly one field has the cursor");
            assertEquals(message.isEmpty() ? null : "error", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                    state + ": kind of the message");
            assertNull(attribute(tag(page, "INFOMSG"), "data-message-kind"),
                    state + ": the information line is no message");
        }
    }

    /** The message the program builds of a read it has no arm for, with both responses as nine digits. */
    private static String fileError(String response, String secondResponse) {
        return "File Error: READ     on CARDDAT   returned RESP " + response + " ,RESP2 " + secondResponse;
    }

    // ------------------------------------------------------------------ which requests reach the list

    /**
     * The list needs no sign-on. A request for its address with no session is the program
     * started with no communication area and Enter: the first page of the card file, both
     * filters empty, no message; it is not sent to the sign-on screen, and no user is signed
     * on by it: the main menu still asks for a sign-on afterward.
     */
    @Test
    void withNoSessionTheListIsShownAndNobodyIsSignedOn() {
        WebClient client = browser();

        WebClient.Response page = client.get(LIST);

        firstPage().on(page);
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.isRedirect() && SIGN_ON.equals(path(menu.location())),
                "the list signed somebody on: the menu opens (status " + menu.status() + ")");
    }

    /**
     * A key posted with no session and nothing else is the program started with that key. F7
     * and F19: the first page with 'NO PREVIOUS PAGES TO DISPLAY' and no information line. F8
     * and F20: the first page as page 1, not page 2. Every other key, Clear, PA1 and PA2: the
     * first page with no message.
     */
    @Test
    void aKeyPostedWithNoSessionIsTheProgramStartedWithThatKey() {
        for (String key : List.of("F7", "F19")) {
            WebClient client = browser();
            firstPage().message(NO_PREVIOUS_PAGES).noInfoLine()
                    .on(listPage(client, client.send("POST", LIST, "key=" + key)));
        }
        for (String key : List.of("ENTER", "F8", "F20", "F1", "F5", "F12", "F24", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response page = firstPage().on(listPage(client, client.send("POST", LIST, "key=" + key)));
            if (key.equals("F8")) {
                page("2").rows(cards(8, 14)).on(press(client, page, "F8"));
            }
        }
    }

    /**
     * F3 posted with no session and nothing else leaves at once for the main menu: the program
     * hands over itself as the caller, the key F3, no user id and no account or card. The menu
     * is shown with no message, as to a regular user.
     */
    @Test
    void f3PostedWithNoSessionLeadsToTheMainMenuWithNoUserId() {
        for (String key : List.of("F3", "F15")) {
            WebClient client = browser();

            WebClient.Response answer = client.send("POST", LIST, "key=" + key);

            assertTransfersTo(answer, "COMEN01C", "", key, null, null);
            WebClient.Response menu = followed(client, answer);
            assertEquals(200, menu.status());
            assertEquals("COMEN01C", menu.program(), "the main menu is shown");
            assertEquals("", shown(menu, "ERRMSG"), "the main menu has no message");
        }
    }

    /**
     * No method is sent to the sign-on screen, and no method but a POST of a page of the list
     * filters, selects or transfers: with no session, PUT, PATCH, DELETE, HEAD and OPTIONS
     * carrying a filter, a selection and a key open no card view and end in no server error.
     */
    @Test
    void otherMethodsAreNeitherSentToSignOnNorActedOn() {
        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient client = browser();
            boolean body = List.of("PUT", "PATCH", "DELETE").contains(method);

            WebClient.Response answer = body
                    ? client.send(method, LIST, "ACCTSID=00000000035&CRDSEL2=S&key=ENTER")
                    : client.send(method, LIST + "?ACCTSID=00000000035&CRDSEL2=S&key=ENTER", null);

            assertTrue(answer.status() < 500, method + " ends in a server error: " + answer.status());
            assertTrue(answer.status() != 404, method + " finds no list at its address");
            assertFalse(answer.isRedirect(), method + " is sent elsewhere: " + answer.location());
        }
    }

    /**
     * A signed-on user who opens the list by its address arrives as from the menu: the first
     * page, no filter, no message, whatever page, filter and message the list showed before,
     * and whatever the address carries. An administrator arrives in the same way: the program
     * looks at no user type.
     */
    @Test
    void openingTheListByItsAddressIsAnArrival() {
        for (String userId : List.of("USER0001", "ADMIN001")) {
            WebClient client = browser();
            signOn(client, userId);

            WebClient.Response page = firstPage().on(listPage(client, client.get(LIST)));
            page = press(client, pagedForward(client, page, 2), "ENTER", Map.of("ACCTSID", "1"));
            page("3").rows(cards(15, 21)).account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                    .inError("ACCTSID").on(page);

            firstPage().on(listPage(client, client.get(LIST)));
            firstPage().on(listPage(client, client.get(LIST + "?ACCTSID=00000000035&CRDSEL1=S&key=ENTER")));
        }
    }

    /**
     * A POST that brings back no page of this user has nothing to receive and is a first
     * display, whatever it carries: with no state, with a state that was altered, and with the
     * state of a page shown to another user, a filter and a selection sent along filter and
     * select nothing.
     */
    @Test
    void aPostWithoutAPageOfThisUserIsAFirstDisplay() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        String state = inputs(page).get("state");
        String sent = "ACCTSID=00000000035&CRDSEL2=S&key=ENTER";

        firstPage().on(listPage(client, client.send("POST", LIST, sent)));
        firstPage().on(listPage(client, client.send("POST", LIST, sent + "&state=")));
        firstPage().on(listPage(client, client.send("POST", LIST,
                sent + "&state=" + state.substring(0, state.length() - 2) + "xx")));

        WebClient other = browser();
        signOn(other, "ADMIN001");
        firstPage().on(listPage(other, other.send("POST", LIST, sent + "&state=" + state)));

        WebClient nobody = browser();
        firstPage().on(listPage(nobody, nobody.send("POST", LIST, sent + "&state=" + state)));
    }

    // ------------------------------------------------------------------ what each exit hands over

    /**
     * F3 transfers to the main menu and hands over the list as the caller, the key, the user of
     * the session and the filters as the edits of this key left them: a valid account filter
     * is carried, a card filter that was refused is not. The session goes on unchanged.
     */
    @Test
    void f3HandsTheMainMenuTheValidFilter() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        String session = session(client);

        assertTransfersTo(answer(client, page, "F3", Map.of()), "COMEN01C", "USER0001", "F3", null, null);
        assertTransfersTo(answer(client, page, "F15", Map.of("ACCTSID", "00000000035", "CARDSID", "XYZ")),
                "COMEN01C", "USER0001", "F15", "00000000035", null);
        assertTransfersTo(answer(client, page, "F3", Map.of("CARDSID", "4859452612877065", "CRDSEL2", "S")),
                "COMEN01C", "USER0001", "F3", null, "4859452612877065");

        assertEquals(session, session(client), "the session changed");
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.status() == 200 && "COMEN01C".equals(menu.program()), "the user is no longer signed on");
    }

    /**
     * F3 leads to the main menu whoever the user is: an administrator who opened the list and
     * presses F3 is sent to the main menu, not to the menu for administrators.
     */
    @Test
    void f3LeadsAnAdministratorToTheMainMenuToo() {
        WebClient client = browser();
        signOn(client, "ADMIN001");
        WebClient.Response page = firstPage().on(listPage(client, client.get(LIST)));

        assertTransfersTo(answer(client, page, "F3", Map.of()), "COMEN01C", "ADMIN001", "F3", null, null);
    }

    /**
     * S on one row transfers to the card view and hands over the account and card number of
     * that row, the list as the caller and the key that was pressed, Enter or a key taken for
     * Enter; a filter typed with the selection is not what is handed over. The session goes on
     * unchanged.
     */
    @Test
    void sHandsTheCardViewTheAccountAndCardOfTheRow() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        String session = session(client);

        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL2", "S")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
        assertTransfersTo(answer(client, page, "F5", Map.of("CRDSEL7", "S", "ACCTSID", "00000000035")),
                "COCRDSLC", "USER0001", "F5", cardAt(7).account(), cardAt(7).number());

        WebClient.Response second = press(client, page, "F8");
        assertTransfersTo(answer(client, second, "ENTER", Map.of("CRDSEL7", "S")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(14).account(), cardAt(14).number());
        assertEquals(session, session(client), "the session changed");
    }

    /**
     * U on one row transfers to the card update and hands over the account and card number of
     * that row in the same way.
     */
    @Test
    void uHandsTheCardUpdateTheAccountAndCardOfTheRow() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);

        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL1", "U")),
                "COCRDUPC", "USER0001", "ENTER", cardAt(1).account(), cardAt(1).number());
        assertTransfersTo(answer(client, page, "F9", Map.of("CRDSEL6", "U", "CARDSID", "4859452612877065")),
                "COCRDUPC", "USER0001", "F9", cardAt(6).account(), cardAt(6).number());
    }

    /**
     * A selection made on the list that was opened with no session transfers with no user id,
     * as the communication area of a program started with none holds none.
     */
    @Test
    void aSelectionWithNoSessionHandsOverNoUserId() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(listPage(client, client.get(LIST)));

        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL3", "S")),
                "COCRDSLC", "", "ENTER", cardAt(3).account(), cardAt(3).number());
        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL4", "U")),
                "COCRDUPC", "", "ENTER", cardAt(4).account(), cardAt(4).number());
    }

    // ------------------------------------------------------------------ the page that was sent back decides

    /**
     * The list state travels with the page. Two pages of one session are independent: while
     * one tab has paged to page 3, S on row 2 sent from the tab that still shows page 1 opens
     * the second card, and F8 sent from it shows page 2.
     */
    @Test
    void twoPagesOfTheListInOneSessionAreIndependent() {
        WebClient client = browser();
        WebClient.Response first = openTheList(client);
        WebClient.Response third = pagedForward(client, first, 2);
        page("3").rows(cards(15, 21)).on(third);

        assertTransfersTo(answer(client, first, "ENTER", Map.of("CRDSEL2", "S")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
        page("2").rows(cards(8, 14)).on(press(client, first, "F8"));
        assertTransfersTo(answer(client, third, "ENTER", Map.of("CRDSEL2", "U")),
                "COCRDUPC", "USER0001", "ENTER", cardAt(16).account(), cardAt(16).number());
        page("2").rows(cards(8, 14)).on(press(client, third, "F7"));
    }

    /**
     * A selection is resolved against the rows the page showed, not against the file as it is
     * by then: after the second card was deleted and a card was added before it, S on row 2 of
     * the page shown before still hands over the second card's numbers.
     */
    @Test
    void aSelectionOnAStaleListHandsOverTheRowThatWasShown() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        deleteCard(cardAt(2).number());
        try (VsamSqliteFile file = new VsamSqliteFile(cardFile().toString())) {
            file.openIO("CARDDAT");
            file.write(CocrdlicConversation.card("0600000000000000", "00000000062").record());
        }

        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL2", "S")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
    }

    /**
     * Values posted for protected fields are ignored. A page of the list sent back with another
     * card and account in row 2, another page number and other header and message texts hands
     * over the card row 2 really showed, and F8 from it shows page 2.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        Map<String, String> changed = new LinkedHashMap<>();
        for (String field : FIELDS) {
            if (!field.startsWith("CRDSEL") && !field.equals("ACCTSID") && !field.equals("CARDSID")) {
                changed.put(field, "X");
            }
        }
        changed.put("CRDNUM2", cardAt(50).number());
        changed.put("ACCTNO2", cardAt(50).account());
        changed.put("PAGENO", "5");

        Map<String, String> select = new LinkedHashMap<>(changed);
        select.put("CRDSEL2", "S");
        assertTransfersTo(answer(client, page, "ENTER", select),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
        page("2").rows(cards(8, 14)).on(press(client, page, "F8", changed));
        firstPage().on(press(client, page, "ENTER", changed));
    }

    /**
     * A code posted for a selection field the page protects is ignored: S for row 5 of the last
     * page, whose row 5 is empty, selects nothing, and so does S for any row of a page shown
     * with a filter in error, where every selection field is closed.
     */
    @Test
    void aCodeSentForAClosedSelectionFieldIsIgnored() {
        WebClient client = browser();
        WebClient.Response first = openTheList(client);
        WebClient.Response last = pagedForward(client, first, 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(last);

        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(press(client, last, "ENTER", Map.of("CRDSEL5", "S")));

        WebClient.Response refused = press(client, first, "ENTER", Map.of("ACCTSID", "ABC"));
        firstPage().account("ABC").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().inError("ACCTSID")
                .on(refused);
        for (int row = 1; row <= 7; row++) {
            firstPage().on(press(client, refused, "ENTER", Map.of("ACCTSID", "", "CRDSEL" + row, "S")));
        }
    }

    /**
     * The one protected field the program reads back: the selection field of row 1 after a
     * filter error, which the terminal returns although it is closed. What it holds is the
     * code the page showed there, whatever the request says: shown with S, the page sent back
     * with the filter blanked opens the card view of row 1, also when U or nothing is posted
     * for the field; the codes shown in the rows below are not sent again.
     */
    @Test
    void afterAFilterErrorTheCodeShownInRowOneActsWhateverIsPostedForIt() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        WebClient.Response refused = press(client, page, "ENTER",
                Map.of("ACCTSID", "ABC", "CRDSEL1", "S", "CRDSEL3", "X", "CRDSEL5", "U"));
        firstPage().account("ABC").filterInError().code(1, "S").code(3, "X").code(5, "U")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().inError("ACCTSID").on(refused);

        for (String posted : List.of("S", "U", "")) {
            assertTransfersTo(answer(client, refused, "ENTER", Map.of("ACCTSID", "", "CRDSEL1", posted)),
                    "COCRDSLC", "USER0001", "ENTER", cardAt(1).account(), cardAt(1).number());
        }

        WebClient.Response below = press(client, page, "ENTER", Map.of("ACCTSID", "ABC", "CRDSEL5", "S"));
        firstPage().on(press(client, below, "ENTER", Map.of("ACCTSID", "")));
    }

    // ------------------------------------------------------------------ cursor, marks, kinds, keys

    /**
     * The cursor. With no input error it is in the account filter; with the account filter in
     * error, alone or beside the card filter, in the account filter; with the card filter alone
     * in error, in the card filter; with a selection error, in the first row among rows 2 to 7
     * that is marked. Row 1 is never given the cursor: an error in row 1 alone leaves no field
     * named, and the page then has it in the first field that can be typed into. The fields
     * marked in error are the filters refused and the rows the selection edit marked.
     */
    @Test
    void theCursorAndTheFieldsMarkedInErrorFollowTheEdits() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));

        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .inError("ACCTSID").on(press(client, page, "ENTER", Map.of("ACCTSID", "1")));
        firstPage().card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                .cursor("CARDSID").inError("CARDSID").on(press(client, page, "ENTER", Map.of("CARDSID", "4")));
        firstPage().account("ABC").card("XYZ").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .inError("ACCTSID", "CARDSID")
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "ABC", "CARDSID", "XYZ")));
        firstPage().account("00000000035").card("4").filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                .cursor("CARDSID").inError("CARDSID")
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "00000000035", "CARDSID", "4")));

        firstPage().code(3, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL3").inError("CRDSEL3")
                .on(press(client, page, "ENTER", Map.of("CRDSEL3", "X")));
        firstPage().code(1, "X").message(INVALID_ACTION_CODE).inError("CRDSEL1")
                .on(press(client, page, "ENTER", Map.of("CRDSEL1", "X")));
        firstPage().code(2, "S").code(5, "U").message(ONLY_ONE_RECORD).cursor("CRDSEL2").inError("CRDSEL2", "CRDSEL5")
                .on(press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL5", "U")));
        firstPage().code(1, "S").code(4, "S").message(ONLY_ONE_RECORD).cursor("CRDSEL4").inError("CRDSEL1", "CRDSEL4")
                .on(press(client, page, "ENTER", Map.of("CRDSEL1", "S", "CRDSEL4", "S")));
        firstPage().code(2, "S").code(3, "X").code(6, "U").message(ONLY_ONE_RECORD).cursor("CRDSEL2")
                .inError("CRDSEL2", "CRDSEL3", "CRDSEL6")
                .on(press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL3", "X", "CRDSEL6", "U")));
        firstPage().code(2, "S").code(4, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL4").inError("CRDSEL4")
                .on(press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL4", "X")));
    }

    /**
     * A filter refused with a blank in front is shown again with that blank. The map gives the
     * field no justification, the program edits what it received and moves it back to the map
     * unchanged, and the page takes nothing away in front: ' 0000000035' and ' 35' in the
     * account filter and ' 485945261287706' in the card filter are each refused with the whole
     * message of their filter and stand in the field exactly as typed. The seven rows of the
     * page before stay, every selection field is closed, the filter can be typed into, is
     * marked in error and has the cursor. Sent back untouched, the value arrives with its blank
     * and is refused again. No record is written.
     */
    @Test
    void aFilterRefusedWithABlankInFrontIsShownWithIt() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));
        Map<String, Map<String, String>> before = DataDump.of(dir);

        for (String value : List.of(" 0000000035", " 35")) {
            WebClient.Response refused = press(client, page, "ENTER", Map.of("ACCTSID", value));
            firstPage().account(value).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                    .inError("ACCTSID").on(refused);
            assertEquals(value, attribute(tag(refused, "ACCTSID"), "value"), "the account filter as the page carries it");
            firstPage().account(value).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                    .inError("ACCTSID").on(press(client, refused, "ENTER"));
        }

        WebClient.Response refused = press(client, page, "ENTER", Map.of("CARDSID", " 485945261287706"));
        firstPage().card(" 485945261287706").filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                .cursor("CARDSID").inError("CARDSID").on(refused);
        assertEquals(" 485945261287706", attribute(tag(refused, "CARDSID"), "value"),
                "the card filter as the page carries it");
        firstPage().card(" 485945261287706").filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                .cursor("CARDSID").inError("CARDSID").on(press(client, refused, "ENTER"));

        firstPage().account(" 35").card(" 485945261287706").filterInError().message(ACCOUNT_FILTER_REFUSED)
                .noInfoLine().inError("ACCTSID", "CARDSID")
                .on(press(client, page, "ENTER", Map.of("ACCTSID", " 35", "CARDSID", " 485945261287706")));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * A closed selection field is never marked in error, and the codes sent with a filter in
     * error are shown again unmarked; a selection error sent with F7 on the first page keeps
     * its marks under 'NO PREVIOUS PAGES TO DISPLAY'.
     */
    @Test
    void codesBesideAFilterInErrorAreNotMarked() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);

        firstPage().account("ABC").filterInError().code(2, "S").code(3, "X").code(4, "S")
                .message(ACCOUNT_FILTER_REFUSED).noInfoLine().inError("ACCTSID")
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "ABC", "CRDSEL2", "S", "CRDSEL3", "X", "CRDSEL4", "S")));
        firstPage().code(2, "S").code(3, "S").message(NO_PREVIOUS_PAGES).noInfoLine().cursor("CRDSEL2")
                .inError("CRDSEL2", "CRDSEL3").on(press(client, page, "F7", Map.of("CRDSEL2", "S", "CRDSEL3", "S")));
    }

    /**
     * Every text of the message line is an error, the end-of-list texts included, and an empty
     * message line has no kind; the information line is not the message line, has no kind and
     * is not kept from sight when it is empty. Nothing but the refused fields is marked for
     * any of them.
     */
    @Test
    void everyMessageOfTheListIsAnError() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));

        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(press(client, page, "F7"));
        page("1").account("99999999999").message(NO_RECORDS_FOUND).noInfoLine()
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "99999999999")));
        WebClient.Response last = pagedForward(client, page, 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(last);
        page("8").rows(cards(50, 50)).message(NO_MORE_PAGES).noInfoLine().on(press(client, last, "F8"));
    }

    /**
     * The page has a button for Enter, the form's default, and for F3, F7 and F8, none for
     * Clear, PA1 or PA2, and shows every literal of the map. Every key F1 to F24 is answered
     * with a page: F15, F19 and F20 as F3, F7 and F8, every other as Enter. A page sent back
     * with no key, or with something that is no key, is answered as Enter and acts on what was
     * typed.
     */
    @Test
    void thePageCarriesTheKeysAndLiteralsOfTheMapAndEveryKeyIsAnswered() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));

        for (String key : List.of("ENTER", "F3", "F7", "F8")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has no button for " + key);
        }
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(page.body().contains("data-key=\"" + key + "\""), "the page has a button for " + key);
        }
        String text = unescape(page.body().replaceAll("<[^>]*>", " ")).replaceAll("\\s+", " ");
        for (String literal : List.of("List Credit Cards", "Page", "Account Number", "Credit Card Number", "Select",
                "Card Number", "Active", "F3=Exit", "F7=Backward", "F8=Forward")) {
            assertTrue(text.contains(literal), "the page does not show '" + literal + "'");
        }

        for (int n = 1; n <= 24; n++) {
            String key = "F" + n;
            if (n == 3 || n == 15) {
                assertTransfersTo(answer(client, page, key, Map.of()), "COMEN01C", "USER0001", key, null, null);
            } else if (n == 7 || n == 19) {
                firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(press(client, page, key));
            } else if (n == 8 || n == 20) {
                page("2").rows(cards(8, 14)).on(press(client, page, key));
            } else {
                firstPage().on(press(client, page, key));
            }
        }
        for (String noKey : Arrays.asList(null, "", "F25", "enter", "PF8", "<script>")) {
            firstPage().on(press(client, page, noKey));
            page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS)
                    .on(press(client, page, noKey, Map.of("ACCTSID", "00000000035")));
        }
    }

    /**
     * Clear, PA1 and PA2 are posted with no field of the screen: both filters count as not
     * supplied and nothing is selected, so a filtered list is shown again from its first card
     * on without the filter.
     */
    @Test
    void clearAndThePaKeysSentWithNoFieldShowTheListWithoutItsFilters() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        WebClient.Response filtered = press(client, page, "ENTER", Map.of("ACCTSID", "00000000035"));
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(filtered);

        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            page("1").rows(cards(8, 14)).on(keyAlone(client, filtered, key));
            firstPage().on(keyAlone(client, page, key));
        }
    }

    // ------------------------------------------------------------------ input a terminal sends otherwise or not at all

    /**
     * A filter longer than its field is cut to the field before it is edited, as a terminal
     * stops at the end of the field: twelve digits whose first eleven are an account are that
     * account's filter, twelve characters with a letter among the first eleven are refused and
     * shown cut; seventeen digits are the card filter of the first sixteen. A selection code
     * of several characters is its first.
     */
    @Test
    void valuesLongerThanTheirFieldAreCutToTheField() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);

        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS)
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "000000000359")));
        firstPage().account("1234567890A").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                .inError("ACCTSID").on(press(client, page, "ENTER", Map.of("ACCTSID", "1234567890AB")));
        page("1").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS)
                .on(press(client, page, "ENTER", Map.of("CARDSID", "48594526128770659")));
        firstPage().code(3, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL3").inError("CRDSEL3")
                .on(press(client, page, "ENTER", Map.of("CRDSEL3", "XS")));
        assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL2", "SX")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
    }

    /**
     * A filter in force that is erased is no filter: the field arrives with nothing in it, the
     * program takes it for not supplied, shows it empty and lists every card from the first
     * card shown on. The same for a filter that was refused and is erased.
     */
    @Test
    void aFilterErasedAfterTheProgramShowedItIsNoFilter() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        WebClient.Response filtered = press(client, page, "ENTER", Map.of("ACCTSID", "00000000035"));
        page("1").account("00000000035").rows(cards(8, 8)).message(NO_MORE_RECORDS).on(filtered);

        page("1").rows(cards(8, 14)).on(press(client, filtered, "ENTER", Map.of("ACCTSID", "")));

        WebClient.Response byCard = press(client, page, "ENTER", Map.of("CARDSID", "4859452612877065"));
        page("1").card("4859452612877065").rows(cards(21, 21)).message(NO_MORE_RECORDS).on(byCard);
        page("1").rows(cards(21, 27)).on(press(client, byCard, "ENTER", Map.of("CARDSID", "")));

        WebClient.Response refused = press(client, page, "ENTER", Map.of("CARDSID", "4"));
        firstPage().on(press(client, refused, "ENTER", Map.of("CARDSID", "")));
    }

    /**
     * A selection code that was refused and is erased is no selection: the field arrives with
     * nothing in it, the message is gone and the row is no longer marked; of two codes refused
     * together, erasing one lets the other act.
     */
    @Test
    void aCodeErasedAfterItWasRefusedIsNoSelection() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        WebClient.Response invalid = press(client, page, "ENTER", Map.of("CRDSEL3", "X"));
        firstPage().code(3, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL3").inError("CRDSEL3").on(invalid);

        firstPage().on(press(client, invalid, "ENTER", Map.of("CRDSEL3", "")));

        WebClient.Response two = press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL5", "U"));
        assertTransfersTo(answer(client, two, "ENTER", Map.of("CRDSEL5", "")),
                "COCRDSLC", "USER0001", "ENTER", cardAt(2).account(), cardAt(2).number());
    }

    /**
     * No request to the list ends in a server error. Fields that are missing are fields with
     * nothing typed; unknown fields are ignored; the same page submitted twice gets the same
     * answer twice; nothing is written.
     */
    @Test
    void hostileAndIncompleteRequestsGetAPageOfTheList() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        Map<String, Map<String, String>> before = DataDump.of(dir);
        String state = inputs(page).get("state");

        firstPage().on(listPage(client, client.send("POST", LIST,
                WebClient.encode(Map.of("state", state, "key", "ENTER")))));
        firstPage().on(listPage(client, client.send("POST", LIST,
                WebClient.encode(Map.of("state", state, "key", "ENTER", "NOSUCHFIELD", "S", "CRDSEL9", "S")))));

        page("2").rows(cards(8, 14)).on(press(client, page, "F8"));
        page("2").rows(cards(8, 14)).on(press(client, page, "F8"));
        firstPage().code(4, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL4").inError("CRDSEL4")
                .on(press(client, page, "ENTER", Map.of("CRDSEL4", "X")));
        firstPage().code(4, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL4").inError("CRDSEL4")
                .on(press(client, page, "ENTER", Map.of("CRDSEL4", "X")));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * Characters a terminal cannot send are data like any other. A character outside ISO 8859-1
     * reaches the program as a question mark; an accented letter, a control character and the
     * marks of a markup or a query reach it as they are. None is a digit, so in a filter each
     * is refused with the filter's message: the file is not read, the rows of the page before
     * stay, every selection field is closed, the filter is marked in error with the cursor, and
     * it shows the value again as the program received it, a control character as a blank.
     */
    @Test
    void charactersATerminalCannotSendAreRefusedInAFilterAndShownAsReceived() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        Map<String, Map<String, String>> before = DataDump.of(dir);
        Map<String, String> received = new LinkedHashMap<>();
        received.put("\u65e5\u672c\u8a9e", "???");
        received.put("\u20ac1", "?1");
        received.put("\ud83d\ude00", "?");
        received.put("12\u03a9", "12?");
        received.put("A\u0007B", "A B");
        received.put("\u00e9\u00fc", "\u00e9\u00fc");
        received.put("<b>1</b>", "<b>1</b>");
        received.put("' OR 1=1 --", "' OR 1=1 --");

        received.forEach((typed, shownAgain) -> {
            firstPage().account(shownAgain).filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine()
                    .inError("ACCTSID").on(press(client, page, "ENTER", Map.of("ACCTSID", typed)));
            firstPage().card(shownAgain).filterInError().message(CARD_FILTER_REFUSED).noInfoLine()
                    .cursor("CARDSID").inError("CARDSID").on(press(client, page, "ENTER", Map.of("CARDSID", typed)));
        });
        firstPage().account("???").card("A B").filterInError().code(1, "S").message(ACCOUNT_FILTER_REFUSED)
                .noInfoLine().inError("ACCTSID", "CARDSID").on(press(client, page, "ENTER",
                        Map.of("ACCTSID", "\u65e5\u672c\u8a9e", "CARDSID", "A\u0007B", "CRDSEL1", "S")));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * In a selection field such a character is neither S nor U nor a blank: 'INVALID ACTION
     * CODE'. The list is read again and shown with the information line, the code is shown
     * again in its row as the program received it, a question mark for a character outside ISO
     * 8859-1 and a blank for a control character, the row is marked in error and has the
     * cursor, and every selection field of a row with a card stays open. Nothing is opened and
     * nothing is written.
     */
    @Test
    void charactersATerminalCannotSendAreInvalidActionCodesAndShownAsReceived() {
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        Map<String, Map<String, String>> before = DataDump.of(dir);
        Map<String, String> received = new LinkedHashMap<>();
        received.put("\u65e5", "?");
        received.put("\u20ac", "?");
        received.put("\ud83d\ude00", "?");
        received.put("\u0007", "");
        received.put("\u00e9", "\u00e9");
        received.put("<", "<");
        received.put("\"", "\"");
        received.put("'", "'");

        received.forEach((typed, shownAgain) -> {
            firstPage().code(2, shownAgain).message(INVALID_ACTION_CODE).cursor("CRDSEL2").inError("CRDSEL2")
                    .on(press(client, page, "ENTER", Map.of("CRDSEL2", typed)));
            firstPage().code(1, shownAgain).message(INVALID_ACTION_CODE).inError("CRDSEL1")
                    .on(press(client, page, "ENTER", Map.of("CRDSEL1", typed)));
        });
        firstPage().code(3, "S").code(6, "?").message(INVALID_ACTION_CODE).cursor("CRDSEL6").inError("CRDSEL6")
                .on(press(client, page, "ENTER", Map.of("CRDSEL3", "S", "CRDSEL6", "\u65e5")));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    // ------------------------------------------------------------------ the card file

    /**
     * Reading backwards into the start of the file ends in the end-of-file response, which the
     * program has no arm for: the message of a failed read with RESP 20 and RESP2 90, the card
     * found standing in the last row, the page number one less and the information line.
     * Paging back onto page 1 the message is 'NO PREVIOUS PAGES TO DISPLAY' instead.
     */
    @Test
    void readingBackwardsIntoTheStartOfTheFileShowsBothResponses() {
        WebClient client = browser();
        WebClient.Response third = pagedForward(client, openTheList(client), 2);

        WebClient.Response second = press(client, third, "F7", Map.of("ACCTSID", "00000000027"));

        page("2").account("00000000027").row(7, cardAt(2)).message(fileError("000000020", "000000090")).on(second);
        page("1").account("00000000027").row(7, cardAt(2)).message(NO_PREVIOUS_PAGES).noInfoLine()
                .on(press(client, second, "F7"));
    }

    /**
     * The same end of the file with no card found at all: after a selection error on page 3 the
     * list shows the first seven cards under page number 3, and F7 from there reads backwards
     * from the first card of the file. Page 2 arrives with no row, every selection field closed,
     * the information line and the whole message of the failed read, RESP 20 and RESP2 90; F7
     * again shows page 1 with no row and 'NO PREVIOUS PAGES TO DISPLAY'; F8 then lists the first
     * seven cards as page 2.
     */
    @Test
    void pagingBackFromTheFirstCardOfTheFileShowsNoRowAndBothResponses() {
        WebClient client = browser();
        WebClient.Response third = pagedForward(client, openTheList(client), 2);
        WebClient.Response refused = press(client, third, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL3", "S"));
        page("3").rows(cards(1, 7)).code(2, "S").code(3, "S").message(ONLY_ONE_RECORD).cursor("CRDSEL2")
                .inError("CRDSEL2", "CRDSEL3").on(refused);

        WebClient.Response second = press(client, refused, "F7", Map.of("CRDSEL2", "", "CRDSEL3", ""));
        page("2").message(fileError("000000020", "000000090")).on(second);

        WebClient.Response first = press(client, second, "F7");
        page("1").message(NO_PREVIOUS_PAGES).noInfoLine().on(first);
        page("2").rows(cards(1, 7)).on(press(client, first, "F8"));
    }

    /**
     * F7 when the first card shown was deleted after the page was sent and later cards remain:
     * the browse starts at the next card, and reading backwards from a key that is not on file
     * answers not found. The message of a failed read with RESP 13 and RESP2 80, no row, the
     * page number one less, the information line; from page 2 the message is 'NO PREVIOUS
     * PAGES TO DISPLAY' instead.
     */
    @Test
    void f7AfterTheFirstCardShownWasDeletedShowsTheNotFoundResponse() throws Exception {
        WebClient client = browser();
        WebClient.Response second = press(client, openTheList(client), "F8");
        WebClient.Response third = press(client, second, "F8");
        deleteCard(cardAt(15).number());

        page("2").message(fileError("000000013", "000000080")).on(press(client, third, "F7"));

        deleteCard(cardAt(8).number());
        page("1").message(NO_PREVIOUS_PAGES).noInfoLine().on(press(client, second, "F7"));
    }

    /**
     * A read that fails while a page is being filled, and a look-ahead that fails behind a full
     * page: part of the card file has become unreadable. The cards read so far are listed with
     * the message of the failed read, RESP 17 and RESP2 120 for an input error, and the
     * information line. After the failed look-ahead the start of the next page stays the
     * seventh card: F8, once the file can be read again, shows page 2 beginning with it.
     */
    @Test
    void aReadThatFailsInTheMiddleOfTheFileShowsTheCardsReadAndBothResponses() throws Exception {
        byte[] intact = Files.readAllBytes(cardFile());
        byte[] damaged = CocrdlicConversation.unreadableAround(intact, cardAt(30));
        Files.write(cardFile(), damaged);
        int readable = CocrdlicConversation.cardsReadableFromTheStartOf(cardFile());
        Files.write(cardFile(), intact);
        assertTrue(readable >= 7 && readable <= CARDS.size() - 7, readable + " cards can be read from the damaged file");
        String message = fileError("000000017", "000000120");
        WebClient client = browser();
        WebClient.Response page = openTheList(client);
        WebClient.Response three = press(client, page, "ENTER", Map.of("CARDSID", cardAt(readable - 2).number()));
        WebClient.Response seven = press(client, page, "ENTER", Map.of("CARDSID", cardAt(readable - 6).number()));

        Files.write(cardFile(), damaged);
        try {
            page("1").rows(cards(readable - 2, readable)).message(message)
                    .on(press(client, three, "ENTER", Map.of("CARDSID", "")));
            seven = page("1").rows(cards(readable - 6, readable)).message(message)
                    .on(press(client, seven, "ENTER", Map.of("CARDSID", "")));
        } finally {
            Files.write(cardFile(), intact);
        }
        page("2").rows(cards(readable, readable + 6)).on(press(client, seven, "F8"));
    }

    /**
     * Asserts that nobody is signed on in a browser any more: the main menu sends it to the
     * sign-on screen. The list is not asked: it needs no sign-on, and answers a browser whose
     * session is over as it answers one that never had a session.
     */
    private static void assertSessionEnded(WebClient client, String when) {
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.isRedirect() && SIGN_ON.equals(path(menu.location())),
                when + ": the session goes on, the main menu is not sent to the sign-on screen (status "
                        + menu.status() + ", to " + menu.location() + ")");
    }

    /**
     * An empty card file. The original has no screen for it: the browse does not start, the
     * read that follows fails, and the task ends before a map is sent, keeping nothing. The page
     * still answers, with the map the program would have sent of what it had reached: page 1,
     * the filters as received, no row, every selection field closed, the cursor in the account
     * filter, nothing marked in error, the information line as the key has it (there with Enter,
     * missing with F7 on the first page), and on the message line the message the program had
     * built of the failed read, RESP 16 and RESP2 34 for a read with no browse to read from.
     * With that answer the session is over, as on the transaction list and the list of users:
     * the main menu asks for a sign-on. The list itself needs none, so a key sent from the page
     * that was kept is answered as the program started with that key by nobody: the same page,
     * and no filter is read. Nothing is written, and once there are cards a new sign-on opens
     * the list. This differs from the original and is described in
     * docs/programs/COCRDLIC/README.md.
     */
    @Test
    void anEmptyCardFileIsAnsweredWithTheListAndTheMessageOfTheFailedRead() {
        cardFileOf(List.of());
        Map<String, Map<String, String>> before = DataDump.of(dir);
        String message = fileError("000000016", "000000034");

        WebClient client = browser();
        WebClient.Response page = page("1").message(message).on(openTheList(client));
        assertSessionEnded(client, "the list of an empty card file");
        page("1").message(message).on(press(client, page, "ENTER"));
        page("1").message(message).on(press(client, page, "F5"));
        page("1").message(message).noInfoLine().on(press(client, page, "F7"));
        page("1").message(message).on(press(client, page, "ENTER", Map.of("ACCTSID", "00000000035")));

        WebClient nobody = browser();
        page("1").message(message).on(listPage(nobody, nobody.get(LIST)));
        assertEquals(before, DataDump.of(dir), "a record changed");

        for (Map.Entry<String, String> filter
                : Map.of("ACCTSID", "00000000035", "CARDSID", "4859452612877065").entrySet()) {
            cardFileOf(CARDS);
            WebClient filtering = browser();
            WebClient.Response shown = firstPage().on(openTheList(filtering));
            cardFileOf(List.of());
            Expected answer = filter.getKey().equals("ACCTSID") ? page("1").account(filter.getValue())
                    : page("1").card(filter.getValue());
            answer.message(message).on(press(filtering, shown, "ENTER", Map.of(filter.getKey(), filter.getValue())));
            assertSessionEnded(filtering, "a filter sent to an empty card file");
        }
        assertEquals(before, DataDump.of(dir), "a record changed");

        cardFileOf(CARDS);
        firstPage().on(press(client, page, "ENTER"));
        firstPage().on(openTheList(client));
    }

    /**
     * The start key lies behind the last record: the one card of the last page was deleted
     * after the page was sent. Enter, and F7, find no record to start the browse at; the
     * original ends without a screen and keeps nothing. The page answers as for an empty file,
     * under the page number it would have been sent with, 8 for Enter and 7 for F7, with no
     * row, every selection field closed, the information line and the message of the read that
     * failed. The two keys do not share a message: Enter reads forward, and a READNEXT with no
     * browse to read from answers RESP 16 with RESP2 34; F7 reads backwards, and a READPREV
     * with none answers RESP 16 with RESP2 41. Nothing is written. With either answer the
     * session is over, and the page carries nothing for a next key: Enter sent from it starts
     * the list anew at its first page, for the browser that was signed on and for one that
     * never was.
     */
    @Test
    void aStartKeyBehindTheLastRecordIsAnsweredWithTheListAndTheMessageOfTheFailedRead() throws Exception {
        WebClient client = browser();
        WebClient.Response last = pagedForward(client, openTheList(client), 7);
        page("8").rows(cards(50, 50)).message(NO_MORE_RECORDS).on(last);
        deleteCard(cardAt(50).number());
        Map<String, Map<String, String>> before = DataDump.of(dir);
        String readingForward = fileError("000000016", "000000034");
        String readingBackwards = fileError("000000016", "000000041");

        WebClient.Response answered = page("8").message(readingForward).on(press(client, last, "ENTER"));
        assertSessionEnded(client, "Enter behind the last card");
        firstPage().on(press(client, answered, "ENTER"));
        assertEquals(before, DataDump.of(dir), "a record changed");

        cardFileOf(CARDS);
        WebClient pagingBack = browser();
        last = pagedForward(pagingBack, openTheList(pagingBack), 7);
        deleteCard(cardAt(50).number());
        answered = page("7").message(readingBackwards).on(press(pagingBack, last, "F7"));
        assertSessionEnded(pagingBack, "F7 behind the last card");
        firstPage().on(press(pagingBack, answered, "ENTER"));

        cardFileOf(CARDS);
        WebClient nobody = browser();
        last = pagedForward(nobody, listPage(nobody, nobody.get(LIST)), 7);
        deleteCard(cardAt(50).number());
        answered = page("8").message(readingForward).on(press(nobody, last, "ENTER"));
        firstPage().on(press(nobody, answered, "ENTER"));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * F7 from page 2 when every card from the first card of that page on was deleted after the
     * page was sent: the browse does not start, the READPREV fails, and the original ends
     * without a screen. The page answers under page number 1 with no row, every selection
     * field closed, no information line (F7 has none on the first page) and the message of the
     * failed read, RESP 16 and RESP2 41; that message is the one the program had built, and 'NO
     * PREVIOUS PAGES TO DISPLAY' does not replace it. Enter from page 2 reads forward and is
     * answered under page number 2 with RESP2 34 and the information line. With either answer
     * the session is over. The seven cards before the page are still on file and nothing is
     * written.
     */
    @Test
    void f7FromPageTwoWithNoCardLeftFromItsFirstCardOnKeepsTheMessageOfTheFailedRead() throws Exception {
        WebClient client = browser();
        WebClient.Response second = press(client, openTheList(client), "F8");
        page("2").rows(cards(8, 14)).on(second);
        for (Card card : cards(8, 50)) {
            deleteCard(card.number());
        }
        Map<String, Map<String, String>> before = DataDump.of(dir);
        assertEquals(7, before.get("CARDDAT").size(), "the seven cards of page 1 are left on file");

        page("1").message(fileError("000000016", "000000041")).noInfoLine().on(press(client, second, "F7"));
        assertSessionEnded(client, "F7 from page 2 with no card left");
        assertEquals(before, DataDump.of(dir), "a record changed");

        cardFileOf(CARDS);
        WebClient reading = browser();
        second = press(reading, openTheList(reading), "F8");
        for (Card card : cards(8, 50)) {
            deleteCard(card.number());
        }
        page("2").message(fileError("000000016", "000000034")).on(press(reading, second, "ENTER"));
        assertSessionEnded(reading, "Enter from page 2 with no card left");
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * The card file is not there to be opened. The original gives no reply; the page answers
     * with the map the program would have sent of what it had reached: the page number of the
     * key (1 for Enter, 2 for F8 from the first page), no row, every selection field closed,
     * the cursor in the account filter, the information line, and the message of the failed
     * read with the responses of a file that is not open, RESP 19 and RESP2 60. With that
     * answer the session is over, also for a user who arrives on the list from the menu. No
     * other file is touched and no card file is made. Once the file is back a new sign-on opens
     * the list.
     */
    @Test
    void aCardFileThatCannotBeOpenedIsAnsweredWithTheListAndItsMessage() throws Exception {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));
        WebClient pagingForward = browser();
        WebClient.Response toPageForward = firstPage().on(openTheList(pagingForward));
        WebClient filtering = browser();
        WebClient.Response toFilter = firstPage().on(openTheList(filtering));
        Map<String, Map<String, String>> before = DataDump.of(dir);
        before.remove("CARDDAT");
        Files.delete(cardFile());
        String message = fileError("000000019", "000000060");
        try {
            page("1").message(message).on(press(client, page, "ENTER"));
            assertSessionEnded(client, "Enter with no card file");
            page("2").message(message).on(press(pagingForward, toPageForward, "F8"));
            assertSessionEnded(pagingForward, "F8 with no card file");
            page("1").account("00000000035").message(message)
                    .on(press(filtering, toFilter, "ENTER", Map.of("ACCTSID", "00000000035")));
            assertSessionEnded(filtering, "a filter with no card file");
            WebClient arriving = browser();
            page("1").message(message).on(openTheList(arriving));
            assertSessionEnded(arriving, "the list opened from the menu with no card file");
            WebClient nobody = browser();
            page("1").message(message).on(listPage(nobody, nobody.get(LIST)));
            Map<String, Map<String, String>> after = DataDump.of(dir);
            assertTrue(after.getOrDefault("CARDDAT", Map.of()).isEmpty(), "a card record was written");
            after.remove("CARDDAT");
            assertEquals(before, after, "a record of another file changed");
        } finally {
            cardFileOf(CARDS);
        }
        firstPage().on(press(client, page, "ENTER"));
        firstPage().on(openTheList(client));
    }

    /**
     * A card whose record was changed by hand to another status shows that status, and no card
     * record is written by any answer of the list: every record of every file is what it was
     * after paging both ways, filters, selection errors and a file error.
     */
    @Test
    void noAnswerOfTheListWritesARecord() throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(cardFile().toString())) {
            file.openIO("CARDDAT");
            CardRecord record = CardRecord.decode(file.readAt(cardAt(2).number().getBytes(StandardCharsets.ISO_8859_1)));
            record.setActiveStatus("N");
            file.rewrite(record.encode());
        }
        Map<String, Map<String, String>> before = DataDump.of(dir);
        WebClient client = browser();

        WebClient.Response page = openTheList(client);
        firstPage().row(2, cardAt(2).withStatus("N")).on(page);
        WebClient.Response third = pagedForward(client, page, 2);
        press(client, third, "F7", Map.of("ACCTSID", "00000000027"));
        press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL3", "S"));
        press(client, page, "ENTER", Map.of("ACCTSID", "ABC"));
        answer(client, page, "ENTER", Map.of("CRDSEL2", "U"));
        answer(client, page, "F3", Map.of());

        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    // ------------------------------------------------------------------ each selection field by itself

    /**
     * A character that is no code is refused in the selection field of every row, and each row
     * is marked for itself: 'X', lower-case 's' and 'u' and a digit in each of the seven rows
     * answer 'INVALID ACTION CODE' with the code shown again in that row alone, that field
     * marked in error and no other, every selection field open, the information line, and the
     * cursor in the field refused for rows 2 to 7; an error in row 1 names no field for the
     * cursor, which is then in the account filter. No record is written.
     */
    @Test
    void anInvalidCodeIsMarkedInTheSelectionFieldOfEveryRow() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));
        Map<String, Map<String, String>> before = DataDump.of(dir);

        for (int row = 1; row <= 7; row++) {
            String field = "CRDSEL" + row;
            for (String code : List.of("X", "s", "u", "1")) {
                WebClient.Response refused = press(client, page, "ENTER", Map.of(field, code));
                firstPage().code(row, code).message(INVALID_ACTION_CODE).cursor(row == 1 ? "ACCTSID" : field)
                        .inError(field).on(refused);
                firstPage().code(row, code).message(INVALID_ACTION_CODE).cursor(row == 1 ? "ACCTSID" : field)
                        .inError(field).on(press(client, refused, "ENTER"));
            }
        }
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * A blank in the selection field of any row is no selection: a space, and nothing at all,
     * posted for each of the seven rows show the page again with no message, no mark and the
     * cursor in the account filter. A code that was refused in a row and is then blanked or
     * erased in that row is no selection either: the message and the mark are gone. No record
     * is written.
     */
    @Test
    void aBlankInTheSelectionFieldOfAnyRowIsNoSelection() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));
        Map<String, Map<String, String>> before = DataDump.of(dir);

        for (int row = 1; row <= 7; row++) {
            String field = "CRDSEL" + row;
            firstPage().on(press(client, page, "ENTER", Map.of(field, " ")));
            firstPage().on(press(client, page, "ENTER", Map.of(field, "")));

            WebClient.Response refused = press(client, page, "ENTER", Map.of(field, "X"));
            firstPage().code(row, "X").message(INVALID_ACTION_CODE).cursor(row == 1 ? "ACCTSID" : field)
                    .inError(field).on(refused);
            firstPage().on(press(client, refused, "ENTER", Map.of(field, " ")));
            firstPage().on(press(client, refused, "ENTER", Map.of(field, "")));
        }
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * S and U in the selection field of any row hand over the card of that row: for each of the
     * seven rows of the first page S transfers to the card view and U to the card update, each
     * with the account and card number the row shows.
     */
    @Test
    void sAndUInTheSelectionFieldOfEachRowHandOverThatRow() {
        WebClient client = browser();
        WebClient.Response page = firstPage().on(openTheList(client));

        for (int row = 1; row <= 7; row++) {
            assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL" + row, "S")),
                    "COCRDSLC", "USER0001", "ENTER", cardAt(row).account(), cardAt(row).number());
            assertTransfersTo(answer(client, page, "ENTER", Map.of("CRDSEL" + row, "U")),
                    "COCRDUPC", "USER0001", "ENTER", cardAt(row).account(), cardAt(row).number());
        }
    }

    // ------------------------------------------------------------------ the key sequence of the card file

    /**
     * Fifteen cards whose numbers mix lower-case letters, upper-case letters and digits, in the
     * sequence the original's card file holds them. The card number is sixteen characters
     * (CARD-NUM PIC X(16), CVACT02Y), the key of the file, and the file is in the order of the
     * EBCDIC codes of its keys: lower-case letters, then upper-case letters, then digits, at
     * every position. The list is written out by hand in that order.
     */
    private static final List<Card> IN_FILE_SEQUENCE = List.of(
            CocrdlicConversation.card("aa00000000000001", "00000000201"),
            CocrdlicConversation.card("aA00000000000001", "00000000202"),
            CocrdlicConversation.card("a000000000000001", "00000000203"),
            CocrdlicConversation.card("j000000000000001", "00000000204"),
            CocrdlicConversation.card("z000000000000001", "00000000205"),
            CocrdlicConversation.card("Az00000000000001", "00000000206"),
            CocrdlicConversation.card("A000000000000001", "00000000207"),
            CocrdlicConversation.card("J000000000000001", "00000000208"),
            CocrdlicConversation.card("Z000000000000001", "00000000209"),
            CocrdlicConversation.card("0a00000000000001", "00000000210"),
            CocrdlicConversation.card("0A00000000000001", "00000000211"),
            CocrdlicConversation.card("0000000000000001", "00000000212"),
            CocrdlicConversation.card("1000000000000001", "00000000213"),
            CocrdlicConversation.card("9z00000000000001", "00000000214"),
            CocrdlicConversation.card("9000000000000001", "00000000215"));

    /**
     * The list follows the key sequence of the original's card file, whatever the keys hold:
     * the program browses CARDDAT by its key and fills the rows in the order the browse gives
     * (9000-READ-FORWARD 1129-1176, 9100-READ-BACKWARDS 1273-1353), and no record is left out
     * for what its key holds (9500-FILTER-RECORDS). With fifteen cards whose numbers mix
     * lower-case letters, upper-case letters and digits, page 1 shows the five that begin with
     * a lower-case letter and the first two that begin with an upper-case letter, F8 the next
     * seven as page 2, F8 again the fifteenth alone with 'NO MORE RECORDS TO SHOW'; F7 reads
     * the same pages backwards, and Enter and F8 start again where each page starts. A
     * selection hands over the card the row shows; a filter of sixteen digits finds the card
     * whose number is those digits, and an account filter the card of that account; read
     * backwards from the last page with such a filter, the one card found stands in the last
     * row and the read runs into the start of the file. Every answer is asserted whole and no
     * record is written. This is held here on the Java, to the sequence of the original's
     * file.
     */
    @Test
    void aFileWhoseKeysMixLowerCaseUpperCaseAndDigitsIsListedInTheSequenceOfTheOriginalsFile() {
        List<Card> seeded = new ArrayList<>(IN_FILE_SEQUENCE);
        java.util.Collections.reverse(seeded);
        cardFileOf(seeded);
        Map<String, Map<String, String>> before = DataDump.of(dir);
        List<Card> first = IN_FILE_SEQUENCE.subList(0, 7);
        List<Card> second = IN_FILE_SEQUENCE.subList(7, 14);
        List<Card> third = IN_FILE_SEQUENCE.subList(14, 15);
        WebClient client = browser();

        WebClient.Response page1 = page("1").rows(first).on(openTheList(client));
        WebClient.Response page2 = page("2").rows(second).on(press(client, page1, "F8"));
        WebClient.Response page3 = page("3").rows(third).message(NO_MORE_RECORDS).on(press(client, page2, "F8"));

        WebClient.Response back2 = page("2").rows(second).on(press(client, page3, "F7"));
        WebClient.Response back1 = page("1").rows(first).message(NO_PREVIOUS_PAGES).noInfoLine()
                .on(press(client, back2, "F7"));
        page("2").rows(second).on(press(client, back1, "F8"));
        page("3").rows(third).message(NO_MORE_RECORDS).on(press(client, back2, "F8"));
        page("1").rows(first).on(press(client, page1, "ENTER"));
        page("2").rows(second).on(press(client, page2, "ENTER"));
        page("3").rows(third).message(NO_MORE_RECORDS).on(press(client, page3, "ENTER"));

        assertTransfersTo(answer(client, page1, "ENTER", Map.of("CRDSEL1", "S")),
                "COCRDSLC", "USER0001", "ENTER", "00000000201", "aa00000000000001");
        assertTransfersTo(answer(client, page1, "ENTER", Map.of("CRDSEL7", "U")),
                "COCRDUPC", "USER0001", "ENTER", "00000000207", "A000000000000001");
        assertTransfersTo(answer(client, page2, "ENTER", Map.of("CRDSEL3", "S")),
                "COCRDSLC", "USER0001", "ENTER", "00000000210", "0a00000000000001");

        page("1").card("0000000000000001").rows(IN_FILE_SEQUENCE.subList(11, 12)).message(NO_MORE_RECORDS)
                .on(press(client, page1, "ENTER", Map.of("CARDSID", "0000000000000001")));
        page("1").account("00000000206").rows(IN_FILE_SEQUENCE.subList(5, 6)).message(NO_MORE_RECORDS)
                .on(press(client, page1, "ENTER", Map.of("ACCTSID", "00000000206")));
        page("2").account("00000000203").message(NO_MORE_RECORDS)
                .on(press(client, page2, "ENTER", Map.of("ACCTSID", "00000000203")));
        page("2").account("00000000213").row(7, IN_FILE_SEQUENCE.get(12)).message(fileError("000000020", "000000090"))
                .on(press(client, page3, "F7", Map.of("ACCTSID", "00000000213")));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    /**
     * A start key that is no longer on file is placed in the same sequence: after the first
     * card of page 2, 'J000000000000001', was deleted, Enter from page 2 starts at the next
     * card of the file, 'Z000000000000001', and lists the seven cards from there on, digits
     * last, with 'NO MORE RECORDS TO SHOW'; F8 from page 1 starts at the same card.
     */
    @Test
    void aStartKeyThatIsGoneIsPlacedInTheSequenceOfTheOriginalsFile() throws Exception {
        cardFileOf(IN_FILE_SEQUENCE);
        WebClient client = browser();
        WebClient.Response page1 = page("1").rows(IN_FILE_SEQUENCE.subList(0, 7)).on(openTheList(client));
        WebClient.Response page2 = page("2").rows(IN_FILE_SEQUENCE.subList(7, 14)).on(press(client, page1, "F8"));
        deleteCard("J000000000000001");
        Map<String, Map<String, String>> before = DataDump.of(dir);

        page("2").rows(IN_FILE_SEQUENCE.subList(8, 15)).message(NO_MORE_RECORDS).on(press(client, page2, "ENTER"));
        page("2").rows(IN_FILE_SEQUENCE.subList(8, 15)).message(NO_MORE_RECORDS).on(press(client, page1, "F8"));
        assertEquals(before, DataDump.of(dir), "a record changed");
    }

    // ------------------------------------------------------------------ the user type on the way out

    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");
    private static final String USER_LIST = ScreenCatalog.get().url("COUSR00C");

    /**
     * Asserts that the session is an administrator's: the menu for administrators opens, and a
     * request for the user list is not refused the way a regular user's is.
     */
    private static void assertAnAdministrator(WebClient client, String when) {
        WebClient.Response menu = client.get(ADMIN_MENU);
        assertTrue(menu.status() == 200 && "COADM01C".equals(menu.program()),
                "the menu for administrators does not open " + when + " (status " + menu.status() + ")");
        WebClient.Response users = client.get(USER_LIST);
        assertFalse(users.isRedirect() && MENU.equals(path(users.location())), "the user list is refused " + when);
    }

    /**
     * Asserts that the session is the same session, of the same user, and a regular user's: the
     * cookie is the one held before, the routes for administrators are refused the way a
     * regular user is refused, with the main menu and no message, the main menu opens, and
     * what the main menu hands on names the same user id.
     */
    private static void assertTheSameUserAsARegularUser(WebClient client, String session, String userId, String when) {
        assertEquals(session, session(client), "the session is another one " + when);
        for (String route : List.of(ADMIN_MENU, USER_LIST)) {
            WebClient.Response refused = client.get(route);
            assertTrue(refused.isRedirect() && MENU.equals(path(refused.location())),
                    route + " is not refused " + when + " (status " + refused.status() + ", to " + refused.location() + ")");
            WebClient.Response shown = followed(client, refused);
            assertEquals("COMEN01C", shown.program(), route + " " + when + ": the main menu is shown");
            assertEquals("", shown(shown, "ERRMSG"), route + " " + when + ": the main menu has no message");
        }
        WebClient.Response menu = client.get(MENU);
        assertTrue(menu.status() == 200 && "COMEN01C".equals(menu.program()), "the user is no longer signed on " + when);
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response taken = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(taken.isRedirect() && LIST.equals(path(taken.location())), "option 03 does not transfer to the list " + when);
        String parameter = "?" + Navigation.PARAMETER + "=";
        assertEquals(userId, unsealed(taken.location().substring(taken.location().indexOf(parameter) + parameter.length()))
                .get("user"), "the user id of the session " + when);
        assertEquals(session, session(client), "the session is another one " + when);
    }

    /** Signs ADMIN001 on in a new browser and opens the list by its address: the first page. */
    private static WebClient.Response anAdministratorOpensTheList(WebClient client) {
        WebClient.Response menu = signOn(client, "ADMIN001");
        assertEquals("COADM01C", menu.program(), "ADMIN001 arrives on the menu for administrators");
        assertAnAdministrator(client, "after the sign-on");
        return firstPage().on(listPage(client, client.get(LIST)));
    }

    /**
     * Opening the list and every answer that stays on it leave the user what the user is: the
     * program moves 'U' to the user type only where it transfers (COCRDLIC 388, 522, 550). An
     * administrator who opens the list, pages forward and back, is refused a filter and a
     * selection, presses a key taken for Enter and Clear, and opens the list by its address
     * again is still an administrator after each answer, in the same session.
     */
    @Test
    void anAdministratorStaysOneWhileTheListIsOpenedAndShownAgain() {
        WebClient client = browser();
        WebClient.Response page = anAdministratorOpensTheList(client);
        String session = session(client);
        assertAnAdministrator(client, "after the list was opened");

        WebClient.Response second = page("2").rows(cards(8, 14)).on(press(client, page, "F8"));
        assertAnAdministrator(client, "after F8");
        firstPage().message(NO_PREVIOUS_PAGES).noInfoLine().on(press(client, second, "F7"));
        assertAnAdministrator(client, "after F7");
        firstPage().account("1").filterInError().message(ACCOUNT_FILTER_REFUSED).noInfoLine().inError("ACCTSID")
                .on(press(client, page, "ENTER", Map.of("ACCTSID", "1")));
        assertAnAdministrator(client, "after a refused filter");
        firstPage().code(2, "S").code(5, "U").message(ONLY_ONE_RECORD).cursor("CRDSEL2").inError("CRDSEL2", "CRDSEL5")
                .on(press(client, page, "ENTER", Map.of("CRDSEL2", "S", "CRDSEL5", "U")));
        assertAnAdministrator(client, "after a refused selection");
        firstPage().on(press(client, page, "F5"));
        firstPage().on(keyAlone(client, page, "CLEAR"));
        assertAnAdministrator(client, "after F5 and Clear");
        firstPage().on(listPage(client, client.get(LIST)));
        assertAnAdministrator(client, "after the list was opened again");
        assertEquals(session, session(client), "the session changed");
    }

    /**
     * F3 makes the user a regular user: the program sets the user type to 'U' before it
     * transfers to the main menu (COCRDLIC 388). An administrator who opened the list, still an
     * administrator on the page shown, is after F3, and after F15, the same user in the same
     * session with a regular user's access: the hand-over names the user id, the routes for
     * administrators are refused at once with the main menu, and the main menu opens.
     */
    @Test
    void f3MakesAnAdministratorARegularUserOfTheSameSession() {
        for (String key : List.of("F3", "F15")) {
            WebClient client = browser();
            WebClient.Response page = anAdministratorOpensTheList(client);
            WebClient.Response second = page("2").rows(cards(8, 14)).on(press(client, page, "F8"));
            String session = session(client);
            assertAnAdministrator(client, "before " + key);

            assertTransfersTo(answer(client, second, key, Map.of("ACCTSID", "00000000035")),
                    "COMEN01C", "ADMIN001", key, "00000000035", null);

            assertTheSameUserAsARegularUser(client, session, "ADMIN001", "after " + key);
        }
    }

    /**
     * S makes the user a regular user as well: the program sets the user type to 'U' before it
     * transfers to the card view (COCRDLIC 522). An administrator who selects a row with S,
     * with Enter or with a key taken for Enter, is handed on with the row's account and card
     * number and the same user id, and has a regular user's access from the transfer on, in
     * the same session.
     */
    @Test
    void sMakesAnAdministratorARegularUserOfTheSameSession() {
        for (String key : List.of("ENTER", "F5")) {
            WebClient client = browser();
            WebClient.Response page = anAdministratorOpensTheList(client);
            String session = session(client);
            assertAnAdministrator(client, "before S with " + key);

            assertTransfersTo(answer(client, page, key, Map.of("CRDSEL4", "S")),
                    "COCRDSLC", "ADMIN001", key, cardAt(4).account(), cardAt(4).number());

            assertTheSameUserAsARegularUser(client, session, "ADMIN001", "after S with " + key);
        }
    }

    /**
     * U makes the user a regular user as well: the program sets the user type to 'U' before it
     * transfers to the card update (COCRDLIC 550). An administrator who selects a row with U is
     * handed on with the row's account and card number and the same user id, and has a regular
     * user's access from the transfer on, in the same session.
     */
    @Test
    void uMakesAnAdministratorARegularUserOfTheSameSession() {
        for (String key : List.of("ENTER", "F9")) {
            WebClient client = browser();
            WebClient.Response page = anAdministratorOpensTheList(client);
            String session = session(client);
            assertAnAdministrator(client, "before U with " + key);

            assertTransfersTo(answer(client, page, key, Map.of("CRDSEL6", "U")),
                    "COCRDUPC", "ADMIN001", key, cardAt(6).account(), cardAt(6).number());

            assertTheSameUserAsARegularUser(client, session, "ADMIN001", "after U with " + key);
        }
    }

    /**
     * A selection that is refused transfers nowhere and changes no user type: an administrator
     * who is answered 'INVALID ACTION CODE' or 'PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE'
     * is still an administrator, and becomes a regular user only with the transfer that follows
     * once one valid code is left.
     */
    @Test
    void aRefusedSelectionLeavesAnAdministratorOne() {
        WebClient client = browser();
        WebClient.Response page = anAdministratorOpensTheList(client);
        String session = session(client);

        WebClient.Response refused = press(client, page, "ENTER", Map.of("CRDSEL3", "S", "CRDSEL4", "X"));
        firstPage().code(3, "S").code(4, "X").message(INVALID_ACTION_CODE).cursor("CRDSEL4").inError("CRDSEL4")
                .on(refused);
        assertAnAdministrator(client, "after an invalid code beside a valid one");

        assertTransfersTo(answer(client, refused, "ENTER", Map.of("CRDSEL4", "")),
                "COCRDSLC", "ADMIN001", "ENTER", cardAt(3).account(), cardAt(3).number());
        assertTheSameUserAsARegularUser(client, session, "ADMIN001", "after the transfer");
    }
}
