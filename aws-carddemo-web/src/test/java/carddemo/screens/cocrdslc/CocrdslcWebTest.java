package carddemo.screens.cocrdslc;

import static carddemo.screens.cocrdslc.CocrdslcConversation.ACCOUNT_REFUSED;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARDS;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_A;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_B;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_FULL_NAME;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_MARKS;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_NO_DATE;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_OF_ACCOUNT_ZERO;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_REFUSED;
import static carddemo.screens.cocrdslc.CocrdslcConversation.CARD_SLASH_DATE;
import static carddemo.screens.cocrdslc.CocrdslcConversation.DISPLAYING;
import static carddemo.screens.cocrdslc.CocrdslcConversation.KEY_LINE;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NOT_FOUND;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NO_ACCOUNT;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NO_CARD;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NO_INPUT;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NO_SUCH_ACCOUNT;
import static carddemo.screens.cocrdslc.CocrdslcConversation.NO_SUCH_CARD;
import static carddemo.screens.cocrdslc.CocrdslcConversation.PROMPT;
import static carddemo.screens.cocrdslc.CocrdslcConversation.ROW_1;
import static carddemo.screens.cocrdslc.CocrdslcConversation.ROW_2;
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
import carddemo.screens.cocrdslc.CocrdslcConversation.Card;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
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
 * What Credit Card View (COCRDSLC) must do as a web page and a terminal never shows: that its
 * address is open to a browser with no session, what a request without a page of the screen
 * is, what F3 hands to the main menu or to the card list, which of the 15 fields a post is
 * taken from in each of the two states, the cursor, the mark of a number in error and the kind
 * of each message, and what is made of input a terminal cannot send and of file states held
 * to the program's source. Expected texts and states are those of the COBOL program
 * and of map CCRDSLA.
 */
class CocrdslcWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String VIEW = ScreenCatalog.get().url("COCRDSLC");
    private static final String LIST = ScreenCatalog.get().url("COCRDLIC");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");

    /** The message of the read's arm for any other response when the card file is not open (RESP 19, RESP2 60). */
    private static final String FILE_NOT_OPEN = "File Error: READ     on CARDDAT   returned RESP 000000019 ,RESP2 000000060";

    /**
     * The 134 characters of ABEND-DATA as ABEND-ROUTINE sends them (CSMSG02Y): ABEND-CODE, four
     * blanks by its VALUE; ABEND-CULPRIT, the eight characters of the program's name;
     * ABEND-REASON, fifty blanks; ABEND-MSG, seventy-two blanks.
     */
    private static final String ABEND_DATA = "    " + "COCRDSLC" + " ".repeat(50) + " ".repeat(72);

    /** The 13 fields of map CCRDSLA that are ASKIP or PROT in every state. */
    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "CRDNAME", "CRDSTCD", "EXPMON",
            "EXPYEAR", "INFOMSG", "ERRMSG", "FKEYS");

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it; null while a test has changed the files itself. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "cocrdslc-web-" + ProcessHandle.current().pid()).toAbsolutePath());
        writeRecords(data -> {});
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
        writeRecords(data -> {});
    }

    /**
     * The screen writes nothing (COCRDSLC issues one READ command and no other file command):
     * whatever a test sent, every record of every data file is what it was before.
     */
    @AfterEach
    void noRecordChanged() {
        if (recordsOnFile != null) {
            assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed");
        }
    }

    /** Writes the six data files anew: the users, account 1 and the cards of the fixture, and more. */
    private static void writeRecords(Consumer<ScreenData> more) {
        ScreenData data = new ScreenData(dir);
        CocrdslcConversation.users(data);
        CocrdslcConversation.accountOne(data);
        CocrdslcConversation.cardsOnFile(data, CARDS);
        CocrdslcConversation.cardsOnFile(data, List.of(CARD_MARKS, CARD_FULL_NAME, CARD_SLASH_DATE, CARD_NO_DATE));
        more.accept(data);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Removes the card file from under the running application; the records are no longer compared when the test ends. */
    private static void removeTheCardFile() throws IOException {
        recordsOnFile = null;
        Files.delete(ScreenData.File.CARDDAT.in(dir));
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

    /**
     * Whether a page shows a field with the style of an error. The stylesheet of the application
     * draws a field in the color of an error when the element that encloses the input and its
     * label, of class 'field', also has the class 'in-error'; the page must link a stylesheet that
     * has those rules, for the border of the input and for the label.
     */
    private static boolean styledAsInError(WebClient client, WebClient.Response page, String field) {
        int at = page.body().indexOf("data-field=\"" + field + "\"");
        assertTrue(at > 0, "the page has no element for " + field);
        String before = page.body().substring(0, at);
        List<String> classes = null;
        Matcher open = Pattern.compile("<(\\w+)\\b[^>]*\\bclass=\"([^\"]*)\"[^>]*>").matcher(before);
        while (open.find()) {
            List<String> named = List.of(open.group(2).trim().split("\\s+"));
            if (named.contains("field") && !before.substring(open.end()).contains("</" + open.group(1) + ">")) {
                classes = named;
            }
        }
        assertNotNull(classes, "no element of class 'field' encloses " + field);
        boolean styled = classes.contains("in-error");
        if (styled) {
            assertTheStylesheetShowsErrors(client, page);
        }
        return styled;
    }

    /** Asserts that the stylesheet a page links gives a field in error a border and a label of their own. */
    private static void assertTheStylesheetShowsErrors(WebClient client, WebClient.Response page) {
        String href = null;
        Matcher link = Pattern.compile("<link\\b[^>]*>").matcher(page.body());
        while (link.find() && href == null) {
            if ("stylesheet".equalsIgnoreCase(attribute(link.group(), "rel"))) {
                href = attribute(link.group(), "href");
            }
        }
        assertNotNull(href, "the page links no stylesheet");
        WebClient.Response sheet = client.get(path(href));
        assertEquals(200, sheet.status(), "the stylesheet " + href);
        assertTrue(Pattern.compile("\\.field\\.in-error\\s+input\\s*\\{[^}]*border[^}]*\\}").matcher(sheet.body()).find(),
                "the stylesheet gives the input of a field in error no border of its own");
        assertTrue(Pattern.compile("\\.field\\.in-error\\s+label\\b[^{]*\\{[^}]*color[^}]*\\}").matcher(sheet.body()).find(),
                "the stylesheet gives the label of a field in error no color of its own");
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

    /**
     * What the running application sealed into a transfer, read back with the application's own
     * seal. A browser cannot read it; the test does, to see what F3 really hands over.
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

    private static void assertCarried(String what, String expected, Object handed) {
        if (expected == null) {
            assertTrue(isNone(handed), "a " + what + " number is handed over: " + handed);
        } else {
            assertEquals(expected, String.valueOf(handed), what + " number handed over");
        }
    }

    /**
     * Asserts the transfer of F3 as the communication area of the original describes it
     * (0000-MAIN 305-334): the address of the target, the main menu or the card list; the user
     * id as it arrived; COCRDSLC as the program handing over; the key of the task; the account
     * and the card number the last edit left (null for none; 2210-EDIT-ACCOUNT and
     * 2220-EDIT-CARD); and the user type forced to 'U' (SET CDEMO-USRTYP-USER, 326). The user
     * belongs to the session, so the forced type is seen there: once the transfer is made the
     * browser is a regular user's, whoever it was before, and the menu for administrators sends
     * it to the main menu.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsOver(WebClient client, WebClient.Response answer, String target, String userId,
            String key, String account, String card) {
        String address = target.equals("COCRDLIC") ? LIST : MENU;
        assertTrue(answer.isRedirect(), "no transfer to " + target + " (status " + answer.status() + ")");
        assertEquals(address, path(answer.location()), "address of " + target);
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals(target, sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COCRDSLC", handover.get("fromProgram"), "program handing over");
        assertEquals(key, handover.get("key"), "key of the task");
        assertCarried("account", account, handover.get("accountId"));
        assertCarried("card", card, handover.get("cardNumber"));
        assertEquals("", handover.get("selected"), "no selection key is handed over");
        assertIsARegularUser(client, "after " + key);
    }

    /** Asserts the transfer of F3 to the main menu. */
    private static void assertHandsToTheMenu(WebClient client, WebClient.Response answer, String userId, String key,
            String account, String card) {
        assertHandsOver(client, answer, "COMEN01C", userId, key, account, card);
    }

    /**
     * Asserts that the browser's session is a regular user's: the menu for administrators does
     * not open for it and sends it to the main menu, as it does every user of type 'U'.
     */
    private static void assertIsARegularUser(WebClient client, String when) {
        WebClient.Response refused = client.get(ADMIN_MENU);
        assertTrue(refused.isRedirect(), when + " the menu for administrators opens (status " + refused.status() + ")");
        assertEquals(MENU, path(refused.location()), when + " the browser is not sent to the main menu as a regular user is");
    }

    /** The main menu an answer leads to, with no message. */
    private static WebClient.Response assertMainMenu(WebClient client, WebClient.Response answer) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COMEN01C", page.program(), "the main menu is shown");
        assertEquals("CM00", shown(page, "TRNNAME"));
        assertEquals("04. Credit Card View", shown(page, "OPTN004"));
        assertEquals("", shown(page, "ERRMSG"), "the menu has no message");
        return page;
    }

    /** The first page of the card list an answer leads to: the first seven cards, empty filters, no message. */
    private static WebClient.Response assertFirstPageOfTheCardList(WebClient client, WebClient.Response answer) {
        WebClient.Response page = followed(client, answer);
        assertEquals(200, page.status());
        assertEquals("COCRDLIC", page.program(), "the card list is shown");
        assertEquals("1", shown(page, "PAGENO").strip(), "page of the list");
        assertEquals(ROW_1.number(), shown(page, "CRDNUM1"), "row 1 of the list");
        assertEquals(ROW_2.number(), shown(page, "CRDNUM2"), "row 2 of the list");
        assertEquals("", shown(page, "ACCTSID"), "account filter of the list");
        assertEquals("", shown(page, "CARDSID"), "card filter of the list");
        assertEquals("", shown(page, "ERRMSG"), "the list has no message");
        return page;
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

    /** Signs USER0001 on and takes option 04 of the main menu: the screen as it arrives from COMEN01C. */
    private static WebClient.Response openCardView(WebClient client) {
        WebClient.Response menu = assertMainMenu(client, signOn(client, "USER0001"));
        return chooseCardView(client, menu);
    }

    /** Takes option 04 on a page of the main menu and follows the transfer. */
    private static WebClient.Response chooseCardView(WebClient client, WebClient.Response menu) {
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "04", "key", "ENTER"));
        WebClient.Response transfer = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(transfer.isRedirect(), "option 04 does not transfer (status " + transfer.status() + ")");
        assertEquals(VIEW, path(transfer.location()), "option 04 leads to Credit Card View");
        return prompt().on(client, transfer);
    }

    /** Signs USER0001 on and takes option 03 of the main menu: the first page of the card list. */
    private static WebClient.Response openCardList(WebClient client) {
        WebClient.Response menu = assertMainMenu(client, signOn(client, "USER0001"));
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        return assertFirstPageOfTheCardList(client, client.send("POST", MENU, WebClient.encode(form)));
    }

    /**
     * Types S into the selection field of a row of a page of the card list and sends it with
     * Enter; the answer is the list's transfer to this screen, not followed.
     */
    private static WebClient.Response selectRow(WebClient client, WebClient.Response list, int row) {
        Map<String, String> form = inputs(list);
        form.putAll(Map.of("CRDSEL" + row, "S", "key", "ENTER"));
        WebClient.Response transfer = client.send("POST", LIST, WebClient.encode(form));
        assertTrue(transfer.isRedirect(), "S on row " + row + " does not transfer (status " + transfer.status() + ")");
        assertEquals(VIEW, path(transfer.location()), "S on a row leads to Credit Card View");
        return transfer;
    }

    /**
     * Sends a page of the screen back as a browser does: every input as the page shows it, what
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
        return client.send("POST", VIEW, WebClient.encode(form));
    }

    /** Types an account number and a card number on a page of the screen and sends them with Enter. */
    private static WebClient.Response lookUp(WebClient client, WebClient.Response page, String account, String card) {
        return answer(client, page, "ENTER", Map.of("ACCTSID", account, "CARDSID", card));
    }

    /** Types the two numbers of a card on a page of the screen and sends them with Enter. */
    private static WebClient.Response lookUp(WebClient client, WebClient.Response page, Card card) {
        return lookUp(client, page, card.account(), card.number());
    }

    /** Sends a page back with a key and nothing typed. */
    private static WebClient.Response press(WebClient client, WebClient.Response page, String key) {
        return answer(client, page, key, Map.of());
    }

    /**
     * Sends what a terminal sends with Clear, PA1 or PA2: the key and what the page carries for
     * the server, and no field of the screen.
     */
    private static WebClient.Response pressWithoutFields(WebClient client, WebClient.Response page, String key) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("state", inputs(page).get("state"));
        form.put("key", key);
        return client.send("POST", VIEW, WebClient.encode(form));
    }

    // ------------------------------------------------------------------ one send of the screen

    /** The screen as a first display shows it: both numbers empty, nothing marked, the cursor in the account number. */
    private static Shown prompt() {
        return new Shown();
    }

    /** The screen with a card shown, no message, nothing marked; the two numbers are the card's own. */
    private static Shown showing(Card card) {
        return new Shown().account(card.account()).card(card.number()).details(card);
    }

    /** Nothing supplied: '*' in both numbers, both marked, 'No input received'. */
    private static Shown noInput() {
        return new Shown().account("*").card("*").message(NO_INPUT).accountMarked().cardMarked();
    }

    /** The account number not supplied beside a valid card number: '*' marked, 'Account number not provided'. */
    private static Shown accountMissing(String card) {
        return new Shown().account("*").card(card).message(NO_ACCOUNT).accountMarked();
    }

    /** The card number not supplied beside a valid account number: '*' marked, the cursor in it, 'Card number not provided'. */
    private static Shown cardMissing(String account) {
        return new Shown().account(account).card("*").message(NO_CARD).cardMarked().cursorInTheCardNumber();
    }

    /** The account number refused beside a valid card number: sent back empty and marked, with the account message. */
    private static Shown accountRefused(String card) {
        return new Shown().card(card).message(ACCOUNT_REFUSED).accountMarked();
    }

    /** The card number refused beside a valid account number: sent back empty and marked, the cursor in it, with the card message. */
    private static Shown cardRefused(String account) {
        return new Shown().account(account).message(CARD_REFUSED).cardMarked().cursorInTheCardNumber();
    }

    /** No card has the number: both numbers shown and marked, with the not-found message. */
    private static Shown notFound(String account, String card) {
        return new Shown().account(account).card(card).message(NOT_FOUND).accountMarked().cardMarked();
    }

    /**
     * One send of the screen as a page: what each of the 15 fields shows, and the state every
     * page of the screen has. Entered from the menu, the account number and the card number are
     * the two inputs, open, never hidden, holding at most eleven and sixteen characters, with
     * nothing that would keep a browser from posting a short or non-numeric value; exactly one
     * of them has the cursor, the account number unless the account number is valid and the card
     * number is missing or refused (1300-SETUP-SCREEN-ATTRS 515-524). Entered from the card
     * list, both are read-only and no field has the cursor. Each number is marked in error
     * exactly when the original shows it red (533-551): to a screen reader, and to the eye with
     * the style of an error, which is gone again on the answer that no longer marks it. The other
     * 13 fields cannot be typed
     * into and are shown. The message line is an error whenever it holds a text (the map makes
     * it red and the program moves no other color to it) and of no kind when empty; the
     * information line is an ordinary field.
     */
    private static final class Shown {
        private String account = "";
        private String number = "";
        private Card details;
        private String message = "";
        private boolean accountMarked;
        private boolean cardMarked;
        private boolean cursorInTheCardNumber;
        private boolean fromTheList;

        Shown account(String value) {
            account = value;
            return this;
        }

        Shown card(String value) {
            number = value;
            return this;
        }

        Shown details(Card card) {
            details = card;
            return this;
        }

        Shown message(String text) {
            message = text;
            return this;
        }

        /** The account number is marked in error. */
        Shown accountMarked() {
            accountMarked = true;
            return this;
        }

        /** The card number is marked in error. */
        Shown cardMarked() {
            cardMarked = true;
            return this;
        }

        /** The cursor is in the card number, not in the account number. */
        Shown cursorInTheCardNumber() {
            cursorInTheCardNumber = true;
            return this;
        }

        /** The conversation came from the card list: both numbers are read-only and nothing has the cursor. */
        Shown fromTheList() {
            fromTheList = true;
            return this;
        }

        /** Asserts that an answer is, or leads to, the page described, and returns that page. */
        WebClient.Response on(WebClient client, WebClient.Response answer) {
            WebClient.Response page = followed(client, answer);
            String state = "'" + message + "' with ACCTSID '" + account + "' and CARDSID '" + number + "'";
            assertEquals(200, page.status(), state);
            assertEquals("COCRDSLC", page.program(), state + ": Credit Card View is shown");
            assertEquals("CCDL", shown(page, "TRNNAME"));
            assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
            assertEquals("CardDemo", shown(page, "TITLE02").strip());
            assertEquals("01/15/24", shown(page, "CURDATE"));
            assertEquals("08:30:00", shown(page, "CURTIME"));
            assertEquals(KEY_LINE.replaceAll("\\s+", " "), shown(page, "FKEYS").replaceAll("\\s+", " "), state + ": FKEYS");

            String accountInput = tag(page, "ACCTSID");
            String cardInput = tag(page, "CARDSID");
            String accountValue = attribute(accountInput, "value");
            String cardValue = attribute(cardInput, "value");
            assertEquals(account, accountValue == null ? "" : accountValue.stripTrailing(), state + ": what ACCTSID shows");
            assertEquals(number, cardValue == null ? "" : cardValue.stripTrailing(), state + ": what CARDSID shows");

            Card c = details;
            assertEquals(c == null ? "" : c.name(), shown(page, "CRDNAME"), state + ": CRDNAME");
            assertEquals(c == null ? "" : c.status().strip(), shown(page, "CRDSTCD"), state + ": CRDSTCD");
            assertEquals(c == null ? "" : c.month(), shown(page, "EXPMON"), state + ": EXPMON");
            assertEquals(c == null ? "" : c.year(), shown(page, "EXPYEAR"), state + ": EXPYEAR");
            assertEquals(c == null ? PROMPT : DISPLAYING, shown(page, "INFOMSG").strip(), state + ": INFOMSG");
            assertEquals(message, shown(page, "ERRMSG"), state + ": ERRMSG");

            for (String field : List.of("ACCTSID", "CARDSID")) {
                String input = field.equals("ACCTSID") ? accountInput : cardInput;
                assertTrue(isInput(input), state + ": " + field + " is no input");
                assertFalse(isHidden(input), state + ": " + field + " is hidden");
                assertEquals(fromTheList, has(input, "readonly") || has(input, "disabled"),
                        state + ": whether " + field + " is protected");
                assertEquals(field.equals("ACCTSID") ? "11" : "16", attribute(input, "maxlength"),
                        state + ": characters " + field + " holds");
                assertFalse(has(input, "required") || has(input, "pattern") || has(input, "min") || has(input, "max"),
                        state + ": the page itself checks " + field);
                assertFalse("number".equalsIgnoreCase(attribute(input, "type")), state + ": " + field + " takes digits only");
                assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                        state + ": " + field + " is on the page once");
            }
            assertEquals(accountMarked ? "true" : null, attribute(accountInput, "aria-invalid"),
                    state + ": ACCTSID marked in error");
            assertEquals(cardMarked ? "true" : null, attribute(cardInput, "aria-invalid"), state + ": CARDSID marked in error");
            assertEquals(accountMarked, styledAsInError(client, page, "ACCTSID"), state + ": ACCTSID shown in the style of an error");
            assertEquals(cardMarked, styledAsInError(client, page, "CARDSID"), state + ": CARDSID shown in the style of an error");
            long cursors = Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count();
            if (fromTheList) {
                assertEquals(0, cursors, state + ": a page with no field to type into has the cursor somewhere");
            } else {
                assertEquals(1, cursors, state + ": exactly one field has the cursor");
                assertEquals(!cursorInTheCardNumber, has(accountInput, "autofocus"), state + ": the cursor in ACCTSID");
                assertEquals(cursorInTheCardNumber, has(cardInput, "autofocus"), state + ": the cursor in CARDSID");
            }
            for (String field : PROTECTED_FIELDS) {
                assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                        state + ": " + field + " is on the page once");
                String element = tag(page, field);
                assertFalse(isInput(element), state + ": " + field + " is an input");
                assertFalse(isHidden(element), state + ": " + field + " is hidden");
            }
            assertEquals(message.isEmpty() ? null : "error", attribute(tag(page, "ERRMSG"), "data-message-kind"),
                    state + ": kind of message");
            assertNull(attribute(tag(page, "INFOMSG"), "data-message-kind"), state + ": INFOMSG is no message area");
            assertFalse(page.body().contains("type=\"password\""), state + ": the page has a password field");
            assertFalse(inputs(page).getOrDefault("state", "").isEmpty(), state + ": the page carries no state");
            return page;
        }
    }

    // ------------------------------------------------------------------ access: an open address

    /**
     * The address is open: a browser with no session gets the screen asking for both numbers,
     * as the program started with no communication area shows it, and is not sent to the
     * sign-on screen by any method. Two numbers entered on that page are looked up.
     */
    @Test
    void withNoSessionTheAddressShowsTheScreenAndAsksForNoSignOn() {
        WebClient client = browser();
        WebClient.Response first = client.get(VIEW);
        assertFalse(first.isRedirect(), "a browser with no session is sent elsewhere: " + first.location());
        WebClient.Response page = prompt().on(client, first);

        showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient.Response answer = browser().send(method, VIEW, null);
            assertFalse(answer.isRedirect() && path(answer.location()).equals(SIGN_ON),
                    method + " with no session is sent to the sign-on screen");
            assertTrue(answer.status() < 500, method + " with no session: status " + answer.status());
        }
    }

    /**
     * A key posted with no session and nothing else is the program started with that key: any
     * key but F3 and F15, Clear and the PA keys included, shows the screen asking for both
     * numbers with no message and both numbers empty, not '*'.
     */
    @Test
    void aKeyPostedWithNoSessionStartsTheProgramWithThatKey() {
        for (String key : List.of("ENTER", "F1", "F2", "F4", "F5", "F7", "F8", "F12", "F13", "F14", "F16", "F24", "CLEAR",
                "PA1", "PA2")) {
            WebClient client = browser();
            prompt().on(client, client.send("POST", VIEW, WebClient.encode(Map.of("key", key))));
        }
    }

    /**
     * F3 or F15 posted with no session and nothing else transfers to the main menu at once:
     * from COCRDSLC, with the key, a blank user id, no account and no card. The menu is then
     * shown although nobody signed on, with no message, to a regular user.
     */
    @Test
    void f3PostedWithNoSessionTransfersToTheMainMenu() {
        for (String key : List.of("F3", "F15")) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", VIEW, WebClient.encode(Map.of("key", key)));
            assertHandsToTheMenu(client, answer, "", key, null, null);
            assertMainMenu(client, answer);
        }
    }

    /**
     * A start with no session receives no field: two numbers posted along with the key are not
     * looked up, the screen asks for both with the fields empty, and parameters of the address
     * look nothing up either. The lookup needs a page of this screen.
     */
    @Test
    void aStartWithNoSessionReceivesNoField() {
        WebClient client = browser();
        prompt().on(client, client.send("POST", VIEW,
                WebClient.encode(Map.of("ACCTSID", CARD_A.account(), "CARDSID", CARD_A.number(), "key", "ENTER"))));

        WebClient.Response page = prompt().on(client,
                client.get(VIEW + "?ACCTSID=" + CARD_A.account() + "&CARDSID=" + CARD_A.number() + "&key=ENTER"));

        showing(CARD_B).on(client, lookUp(client, page, CARD_B));
    }

    /**
     * A signed-on user who opens the address directly arrives as from the menu: the screen
     * asking for both numbers, both open, whatever the address carries and whatever card the
     * screen showed before; F3 from there leads to the main menu for that user.
     */
    @Test
    void aSignedOnUserWhoOpensTheAddressArrivesAsFromTheMenu() {
        WebClient client = browser();
        assertMainMenu(client, signOn(client, "USER0001"));

        WebClient.Response page = prompt().on(client, client.get(VIEW));
        prompt().on(client, client.get(VIEW + "?ACCTSID=" + CARD_A.account() + "&CARDSID=" + CARD_A.number() + "&key=ENTER"));

        showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        page = prompt().on(client, client.get(VIEW));

        WebClient.Response exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "USER0001", "F3", null, null);
        assertMainMenu(client, exit);
    }

    /**
     * The address is not an administrators' route and the program checks no user type: an
     * administrator who opens it gets the screen, may look a card up, and F3 transfers to the
     * main menu with the user id ADMIN001 and the numbers of the card, as a regular user.
     */
    @Test
    void anAdministratorWhoOpensTheAddressGetsTheScreen() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = prompt().on(client, client.get(VIEW));
        page = showing(CARD_B).on(client, lookUp(client, page, CARD_B));

        assertHandsToTheMenu(client, press(client, page, "F3"), "ADMIN001", "F3", CARD_B.account(), CARD_B.number());
    }

    /**
     * A post from a signed-on session that carries the two numbers but no page of this screen
     * is an arrival, not a lookup: the screen asks for both numbers. The same for a page state
     * that is not this application's.
     */
    @Test
    void aPostWithoutAPageOfThisScreenIsAnArrival() {
        WebClient client = browser();
        assertMainMenu(client, signOn(client, "USER0001"));

        prompt().on(client, client.send("POST", VIEW,
                WebClient.encode(Map.of("ACCTSID", CARD_A.account(), "CARDSID", CARD_A.number(), "key", "ENTER"))));
        prompt().on(client, client.send("POST", VIEW, WebClient.encode(Map.of("ACCTSID", CARD_A.account(),
                "CARDSID", CARD_A.number(), "key", "ENTER", "state", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"))));
    }

    /**
     * A card opened from the card list and then reloaded by its address is not shown again and
     * its numbers are not protected: the screen asks for both numbers as an arrival from the
     * menu does, and F3 from there leads to the main menu. Only the list's own transfer
     * protects the numbers.
     */
    @Test
    void aCardOpenedFromTheListAndReloadedByItsAddressAsksForBothNumbers() {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));

        WebClient.Response page = prompt().on(client, client.get(VIEW));

        WebClient.Response exit = press(client, page, "F3");
        assertEquals(MENU, path(exit.location()), "F3 after a reload by the address leads to the main menu");
    }

    // ------------------------------------------------------------------ the page carries the conversation

    /**
     * Two tabs in one session do not mix: with card A in one tab and card B in the other, Enter
     * with nothing touched in the first shows card A again, and F3 in each tab hands the menu
     * the account and the card of that tab.
     */
    @Test
    void twoTabsEachKeepTheirOwnCard() {
        WebClient client = browser();
        WebClient.Response arrived = openCardView(client);

        WebClient.Response tabA = showing(CARD_A).on(client, lookUp(client, arrived, CARD_A));
        WebClient.Response tabB = showing(CARD_B).on(client, lookUp(client, arrived, CARD_B));

        tabA = showing(CARD_A).on(client, press(client, tabA, "ENTER"));

        assertHandsToTheMenu(client, press(client, tabA, "F3"), "USER0001", "F3", CARD_A.account(), CARD_A.number());
        assertHandsToTheMenu(client, press(client, tabB, "F3"), "USER0001", "F3", CARD_B.account(), CARD_B.number());
    }

    /**
     * A tab opened from the card list and a tab opened from the menu, in one session, each keep
     * their state: Enter in the first shows the card of the row again with both numbers
     * protected, and F3 there leads to the list; the second has both numbers open, and F3 there
     * leads to the menu.
     */
    @Test
    void aTabFromTheListAndATabFromTheMenuEachKeepTheirState() {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        WebClient.Response fromTheList = showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));
        WebClient.Response fromTheMenu = prompt().on(client, client.get(VIEW));
        fromTheMenu = showing(CARD_A).on(client, lookUp(client, fromTheMenu, CARD_A));

        fromTheList = showing(ROW_2).fromTheList().on(client, press(client, fromTheList, "ENTER"));

        assertHandsOver(client, press(client, fromTheList, "F3"), "COCRDLIC", "USER0001", "F3", ROW_2.account(),
                ROW_2.number());
        assertHandsToTheMenu(client, press(client, fromTheMenu, "F3"), "USER0001", "F3", CARD_A.account(), CARD_A.number());
    }

    // ------------------------------------------------------------------ what F3 hands over

    /**
     * F3 hands the menu the numbers the last key left: nothing before any lookup; both numbers
     * after a card was shown; no account but the card number after the account number was
     * refused; both numbers after a card that was not found; neither after nothing was
     * supplied. Numbers typed but not entered are not handed over. Each time the user id goes on
     * as it arrived and the user is a regular user.
     */
    @Test
    void f3HandsTheMenuTheNumbersTheLastKeyLeft() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        assertHandsToTheMenu(client, press(client, page, "F3"), "USER0001", "F3", null, null);

        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        assertHandsToTheMenu(client, press(client, page, "F3"), "USER0001", "F3", CARD_A.account(), CARD_A.number());
        assertHandsToTheMenu(client,
                answer(client, page, "F3", Map.of("ACCTSID", CARD_B.account(), "CARDSID", CARD_B.number())),
                "USER0001", "F3", CARD_A.account(), CARD_A.number());
        assertHandsToTheMenu(client, answer(client, page, "F3", Map.of("ACCTSID", "ABC", "CARDSID", "XYZ")),
                "USER0001", "F3", CARD_A.account(), CARD_A.number());

        WebClient.Response refusal = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "ABC", CARD_A.number()));
        assertHandsToTheMenu(client, press(client, refusal, "F3"), "USER0001", "F3", null, CARD_A.number());

        refusal = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "ABC"));
        assertHandsToTheMenu(client, press(client, refusal, "F3"), "USER0001", "F3", CARD_A.account(), null);

        WebClient.Response missing = notFound(CARD_A.account(), NO_SUCH_CARD)
                .on(client, lookUp(client, page, CARD_A.account(), NO_SUCH_CARD));
        assertHandsToTheMenu(client, press(client, missing, "F3"), "USER0001", "F3", CARD_A.account(), NO_SUCH_CARD);

        WebClient.Response nothing = noInput().on(client, lookUp(client, page, "", ""));
        assertHandsToTheMenu(client, press(client, nothing, "F3"), "USER0001", "F3", null, null);
    }

    /**
     * F15 is F3: it transfers to the main menu with the same numbers, and the menu is shown
     * with no message. F3 after a refusal carries no message to the menu either.
     */
    @Test
    void f15TransfersToTheMainMenuAsF3Does() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        page = showing(CARD_B).on(client, lookUp(client, page, CARD_B));

        WebClient.Response exit = press(client, page, "F15");
        assertHandsToTheMenu(client, exit, "USER0001", "F15", CARD_B.account(), CARD_B.number());
        WebClient.Response menu = assertMainMenu(client, exit);

        page = chooseCardView(client, menu);
        page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "ABC", CARD_A.number()));
        assertMainMenu(client, press(client, page, "F3"));
    }

    /**
     * F3 in a conversation that came from the card list transfers to the list: from COCRDSLC,
     * with the key, the user id as it arrived and the account and card number of the card
     * shown; the list then starts afresh on its first page. F15 does the same. After Clear,
     * which leaves both numbers not supplied, neither number is handed over.
     */
    @Test
    void f3InAConversationFromTheListHandsTheListTheNumbersOfTheCard() {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        WebClient.Response page = showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));

        WebClient.Response exit = press(client, page, "F3");
        assertHandsOver(client, exit, "COCRDLIC", "USER0001", "F3", ROW_2.account(), ROW_2.number());
        list = assertFirstPageOfTheCardList(client, exit);

        page = showing(ROW_1).fromTheList().on(client, selectRow(client, list, 1));
        page = showing(ROW_1).fromTheList().on(client, press(client, page, "ENTER"));
        exit = press(client, page, "F15");
        assertHandsOver(client, exit, "COCRDLIC", "USER0001", "F15", ROW_1.account(), ROW_1.number());
        list = assertFirstPageOfTheCardList(client, exit);

        page = showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));
        page = noInput().fromTheList().on(client, pressWithoutFields(client, page, "CLEAR"));
        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", null, null);
    }

    /**
     * F3 makes the user a regular user and leaves the user id as it arrived (SET
     * CDEMO-USRTYP-USER, 0000-MAIN 326). An administrator who opened the address is an
     * administrator until F3: the menu for administrators opens before, on the first display and
     * with a card shown. After F3 the main menu is shown, the menu for administrators no longer
     * opens, and the user id that goes on from the menu is still ADMIN001. A regular user and a
     * browser nobody signed on in are regular users after F3 as well.
     */
    @Test
    void f3MakesTheUserARegularUserAndKeepsTheUserId() {
        WebClient client = browser();
        signOn(client, "ADMIN001");
        WebClient.Response page = prompt().on(client, client.get(VIEW));
        assertEquals("COADM01C", followed(client, client.get(ADMIN_MENU)).program(), "an administrator before F3");
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        assertEquals("COADM01C", followed(client, client.get(ADMIN_MENU)).program(), "an administrator before F3");

        WebClient.Response exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "ADMIN001", "F3", CARD_A.account(), CARD_A.number());
        WebClient.Response menu = assertMainMenu(client, exit);
        assertIsARegularUser(client, "on the main menu after F3");

        page = chooseCardView(client, menu);
        assertHandsToTheMenu(client, press(client, page, "F15"), "ADMIN001", "F15", CARD_A.account(), CARD_A.number());

        WebClient regular = browser();
        page = openCardView(regular);
        exit = press(regular, page, "F3");
        assertHandsToTheMenu(regular, exit, "USER0001", "F3", null, null);
        assertMainMenu(regular, exit);
        assertIsARegularUser(regular, "on the main menu after F3");

        WebClient nobody = browser();
        exit = press(nobody, prompt().on(nobody, nobody.get(VIEW)), "F3");
        assertHandsToTheMenu(nobody, exit, "", "F3", null, null);
        assertMainMenu(nobody, exit);
        assertIsARegularUser(nobody, "on the main menu after F3");
    }

    /**
     * Nothing on this screen starts, changes or ends the session: the session of a signed-on
     * user is the same after lookups, refusals and F3, and still opens the main menu. A browser
     * with no session that only looks cards up is not signed on by it: the menu's address still
     * sends it to the sign-on screen.
     */
    @Test
    void nothingOnTheScreenChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        String session = session(client);
        assertNotNull(session, "the signed-on browser holds no session");

        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "ABC", CARD_A.number()));
        page = noInput().on(client, lookUp(client, page, "", ""));
        assertEquals(session, session(client), "the session changed on the screen");

        WebClient.Response menu = assertMainMenu(client, press(client, page, "F3"));
        assertEquals(session, session(client), "F3 changed the session");
        chooseCardView(client, menu);
        assertEquals(session, session(client), "the session changed on the way back");

        WebClient nobody = browser();
        WebClient.Response open = prompt().on(nobody, nobody.get(VIEW));
        showing(CARD_B).on(nobody, lookUp(nobody, open, CARD_B));
        WebClient.Response refusedMenu = nobody.get(MENU);
        assertTrue(refusedMenu.isRedirect(), "the menu opens for a browser nobody signed on in");
        assertEquals(SIGN_ON, path(refusedMenu.location()));
    }

    // ------------------------------------------------------------------ what a post is taken from

    /**
     * Entered from the menu, only the account number and the card number are taken from a
     * post: changed values posted for the header, the four fields of the card, the information
     * line, the message line and the key line are ignored, on a card shown and on a refusal;
     * what is shown comes from the file and the program, and no record changes.
     */
    @Test
    void onlyTheTwoNumbersAreTakenFromAPost() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        Map<String, String> tampered = new LinkedHashMap<>();
        for (String field : PROTECTED_FIELDS) {
            tampered.put(field, "hello");
        }
        tampered.putAll(Map.of("CRDNAME", "Mallory", "CRDSTCD", "N", "EXPMON", "01", "EXPYEAR", "2099",
                "PGMNAME", "COSGN00C", "TRNNAME", "CC00"));
        tampered.put("ACCTSID", CARD_A.account());
        tampered.put("CARDSID", CARD_A.number());
        page = showing(CARD_A).on(client, answer(client, page, "ENTER", tampered));

        tampered.put("ACCTSID", "");
        tampered.put("CARDSID", "");
        page = noInput().on(client, answer(client, page, "ENTER", tampered));

        tampered.put("ACCTSID", CARD_B.account());
        tampered.put("CARDSID", CARD_B.number());
        showing(CARD_B).on(client, answer(client, page, "ENTER", tampered));
    }

    /**
     * Entered from the card list, both numbers are read-only and a terminal can only send back
     * what was shown: values posted for them are ignored and the numbers of the page are used.
     * With the card of row 2 shown, a post carrying the numbers of card A shows the card of row
     * 2 again, both numbers still protected, and F3 hands the list the numbers of row 2.
     */
    @Test
    void enteredFromTheListNumbersPostedInPlaceOfTheOnesShownAreIgnored() {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        WebClient.Response page = showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));

        page = showing(ROW_2).fromTheList().on(client, lookUp(client, page, CARD_A));
        page = showing(ROW_2).fromTheList().on(client, lookUp(client, page, "ABC", "XYZ"));
        page = showing(ROW_2).fromTheList().on(client, lookUp(client, page, "", ""));

        assertHandsOver(client, answer(client, page, "F3", Map.of("ACCTSID", CARD_A.account(), "CARDSID", CARD_A.number())),
                "COCRDLIC", "USER0001", "F3", ROW_2.account(), ROW_2.number());
    }

    // ------------------------------------------------------------------ every key

    /**
     * Every function key but F3 and F15 is a normal post and is answered as Enter: each shows
     * the card sent with it. A key the page has no button for, a key in another spelling and a
     * post with no key at all are neither Enter nor F3 to the program and are answered as Enter
     * too; there is no invalid-key message.
     */
    @Test
    void everyOtherKeyIsAnsweredAsEnter() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        for (int key = 1; key <= 24; key++) {
            if (key == 3 || key == 15) {
                continue;
            }
            Card card = key % 2 == 1 ? CARD_A : CARD_B;
            page = showing(card).on(client,
                    answer(client, page, "F" + key, Map.of("ACCTSID", card.account(), "CARDSID", card.number())));
        }
        for (String key : List.of("F99", "F0", "enter", "f3", "<script>", "")) {
            page = showing(CARD_MARKS).on(client,
                    answer(client, page, key, Map.of("ACCTSID", CARD_MARKS.account(), "CARDSID", CARD_MARKS.number())));
            page = accountRefused(CARD_MARKS.number()).on(client, answer(client, page, key, Map.of("ACCTSID", "ABC")));
        }
        page = showing(CARD_A).on(client,
                answer(client, page, null, Map.of("ACCTSID", CARD_A.account(), "CARDSID", CARD_A.number())));
        noInput().on(client, answer(client, page, null, Map.of("ACCTSID", "", "CARDSID", "")));
    }

    /**
     * Clear, PA1 and PA2 have no button and send no field of the screen: posted with the page's
     * state alone they are answered as two numbers nobody supplied, 'No input received' with '*'
     * in both, on the first display and on a card shown, whose details are gone.
     */
    @Test
    void clearAndThePaKeysAreAnsweredAsNothingSupplied() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);
            noInput().on(client, pressWithoutFields(client, page, key));

            WebClient.Response card = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
            noInput().on(client, pressWithoutFields(client, card, key));
        }
    }

    /**
     * Clear, PA1 and PA2 in a conversation from the card list: 'No input received' with '*' in
     * both numbers, both marked and still read-only; Enter then sends the two '*' back and gets
     * the same answer; F3 leads to the list.
     */
    @Test
    void clearAndThePaKeysFromTheListLeaveTwoReadOnlyAsterisks() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            WebClient.Response list = openCardList(client);
            WebClient.Response page = showing(ROW_2).fromTheList().on(client, selectRow(client, list, 2));

            page = noInput().fromTheList().on(client, pressWithoutFields(client, page, key));
            page = noInput().fromTheList().on(client, press(client, page, "ENTER"));

            assertFirstPageOfTheCardList(client, press(client, page, "F3"));
        }
    }

    // ------------------------------------------------------------------ what the two numbers may hold

    /**
     * A missing number is a field with nothing in it, and so is an empty one, also after the
     * page showed a number in it: with card A shown, the account number emptied gives 'Account
     * number not provided' with '*', the card number emptied gives 'Card number not provided'
     * with '*' and the cursor in it, and both emptied give 'No input received'. This is the
     * answer to a field erased after the program sent content in it.
     */
    @Test
    void aNumberEmptiedAfterThePageShowedItIsNoNumber() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        WebClient.Response card = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        accountMissing(CARD_A.number()).on(client, answer(client, card, "ENTER", Map.of("ACCTSID", "")));
        cardMissing(CARD_A.account()).on(client, answer(client, card, "ENTER", Map.of("CARDSID", "")));
        noInput().on(client, answer(client, card, "ENTER", Map.of("ACCTSID", "", "CARDSID", "")));

        Map<String, String> form = inputs(card);
        form.remove("ACCTSID");
        form.put("key", "ENTER");
        accountMissing(CARD_A.number()).on(client, client.send("POST", VIEW, WebClient.encode(form)));

        form = inputs(card);
        form.remove("CARDSID");
        form.put("key", "ENTER");
        cardMissing(CARD_A.account()).on(client, client.send("POST", VIEW, WebClient.encode(form)));

        WebClient.Response missing = notFound(CARD_A.account(), NO_SUCH_CARD)
                .on(client, lookUp(client, card, CARD_A.account(), NO_SUCH_CARD));
        accountMissing(NO_SUCH_CARD).on(client, answer(client, missing, "ENTER", Map.of("ACCTSID", "")));
        cardMissing(CARD_A.account()).on(client, answer(client, missing, "ENTER", Map.of("CARDSID", "")));
    }

    /**
     * Every form of a number that is not supplied, sent from a page with card A shown: blanks,
     * an asterisk alone, an asterisk with blanks behind it and zeros of the full length, in the
     * account number and in the card number.
     */
    @Test
    void everyFormOfANumberNotSuppliedIsAskedFor() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        WebClient.Response card = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        for (String nothing : List.of(" ", "   ", "           ", "*", "*          ", "00000000000")) {
            accountMissing(CARD_A.number()).on(client, lookUp(client, card, nothing, CARD_A.number()));
        }
        for (String nothing : List.of(" ", "   ", "                ", "*", "*               ", "0000000000000000")) {
            cardMissing(CARD_A.account()).on(client, lookUp(client, card, CARD_A.account(), nothing));
        }
    }

    /**
     * A refused number is not shown again, whatever it held: blanks in front, small letters, a
     * short number, signs, marks and markup each give the field's message with the field empty
     * and marked, and the page sent back untouched then asks for the number with '*'.
     */
    @Test
    void aRefusedNumberIsNotShownAgain() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        for (String value : List.of(" 0000000001", "12345 67890", "abc", "1", "35", "0000000001", "-1", "+1", "1.5",
                ".50", "$600", "1,000", "**", "*1", "A0000000001", "<b>1</b>", "\"1\"&'2'")) {
            WebClient.Response refusal = accountRefused(CARD_A.number()).on(client, lookUp(client, page, value, CARD_A.number()));
            accountMissing(CARD_A.number()).on(client, press(client, refusal, "ENTER"));
        }
        for (String value : List.of(" 680294154603697", "9680 94154603697", "abc", "1", "9680", "968029415460369",
                "-680294154603697", "+1", "9680.94154603697", "$600", "1,000", "**", "968029415460369X", "<b>1</b>")) {
            WebClient.Response refusal = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), value));
            cardMissing(CARD_A.account()).on(client, press(client, refusal, "ENTER"));
        }
    }

    /**
     * A value longer than the field is cut to the length of the field before the edit: eleven
     * digits of an account followed by more are that account, sixteen digits of a card followed
     * by more are that card; ten digits, a letter and more are the refused eleven characters,
     * fifteen digits, a letter and more the refused sixteen; nothing is cut in front.
     */
    @Test
    void aValueLongerThanTheFieldIsCutToItsLength() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        showing(CARD_A).on(client, lookUp(client, page, "000000000019", CARD_A.number()));
        showing(CARD_A).on(client, lookUp(client, page, CARD_A.account(), "96802941546036979"));
        showing(CARD_A).on(client, lookUp(client, page, CARD_A.account(), "9680294154603697XYZ"));
        showing(CARD_B).on(client, lookUp(client, page, "00000000002" + "9".repeat(5000), CARD_B.number() + "9".repeat(5000)));
        accountRefused(CARD_A.number()).on(client, lookUp(client, page, "1234567890AB", CARD_A.number()));
        cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "968029415460369XY"));
        accountRefused(CARD_A.number()).on(client, lookUp(client, page, " 00000000001", CARD_A.number()));
        cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), " 9680294154603697"));
    }

    /**
     * No input is answered with a server error: every key with every kind of text in every
     * field, sent as the answer to the first display with and without a signed-on user and to a
     * page with a card shown, gets a page of the application. Characters a terminal cannot send
     * are not digits: the message of the field. A repeated submit gets the same answer again.
     */
    @Test
    void noInputIsAnsweredWithAServerError() {
        HostileInput.assertEveryAnswerGetsAPage("COCRDSLC", VIEW, HostileInput.anonymous(app.baseUrl(), VIEW));
        HostileInput.assertEveryAnswerGetsAPage("COCRDSLC", VIEW,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", VIEW));
        HostileInput.assertEveryAnswerGetsAPage("COCRDSLC", VIEW, () -> {
            WebClient client = browser();
            WebClient.Response page = prompt().on(client, client.get(VIEW));
            return new HostileInput.Shown(client, showing(CARD_A).on(client, lookUp(client, page, CARD_A)));
        });

        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        for (String text : List.of("\u65e5\u672c\u8a9e", "\u00e9\u00fc\u00f1", "1\u00002", "\u0007", "\u20ac600", "\ud83d\ude00")) {
            accountRefused(CARD_A.number()).on(client, lookUp(client, page, text, CARD_A.number()));
            cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), text));
        }
        WebClient.Response once = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        WebClient.Response twice = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        assertEquals(shown(once, "CRDNAME"), shown(twice, "CRDNAME"));
    }

    // ------------------------------------------------------------------ the page and its state

    /**
     * The page carries every field of map CCRDSLA once and every literal of the map as text;
     * the account number and the card number are the two inputs, each with a label a person can
     * read; there is a button for Enter and for F3; nothing is a password field and nothing is
     * hidden.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        MapConformance.assertPage("COCRDSLC", page.body());

        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "View Credit Card Detail", "Account Number :",
                "Card Number :", "Name on card :", "Card Active Y/N :", "Expiry Date :", "/", "ENTER=Search Cards F3=Exit")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        for (String key : List.of("ENTER", "F3")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
        for (String field : List.of("ACCTSID", "CARDSID")) {
            String input = tag(page, field);
            Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                    .matcher(page.body());
            assertTrue(label.find(), field + " has no label");
            assertFalse(label.group(1).isBlank(), field + " has an empty label");
            assertFalse(label.group(1).contains(field), field + " is labeled with its map name");
        }
        assertEquals(2, Pattern.compile("<input\\b(?![^>]*type=\"hidden\")[^>]*>").matcher(page.body()).results().count(),
                "the two numbers are the only inputs a person can type into");
    }

    /**
     * Each number is marked in error exactly when the original shows it red, to a screen reader
     * and with the style of an error, and the cursor follows the program's rule. Nothing marked
     * on the first display and with a card shown. Both marked when nothing was supplied, when
     * both were refused and when the card was not found. The account number alone when it is
     * missing or refused beside a valid card number; the card number alone, with the cursor in
     * it, when it is missing or refused beside a valid account number. A missing account number
     * beside a refused card number marks both, and so does a refused account number beside a
     * missing card number; the cursor stays in the account number. Every message is an error.
     */
    @Test
    void eachNumberIsMarkedExactlyWhenItIsInErrorAndTheCursorFollows() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        page = noInput().on(client, lookUp(client, page, "", ""));
        page = accountMissing(CARD_A.number()).on(client, lookUp(client, page, "", CARD_A.number()));
        page = cardMissing(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), ""));
        page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "35", CARD_A.number()));
        page = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "9680"));
        page = new Shown().message(ACCOUNT_REFUSED).accountMarked().cardMarked().on(client, lookUp(client, page, "ABC", "XYZ"));
        page = new Shown().account("*").message(NO_ACCOUNT).accountMarked().cardMarked()
                .on(client, lookUp(client, page, "", "XYZ"));
        page = new Shown().card("*").message(ACCOUNT_REFUSED).accountMarked().cardMarked()
                .on(client, lookUp(client, page, "ABC", ""));
        page = notFound(CARD_A.account(), NO_SUCH_CARD).on(client, lookUp(client, page, CARD_A.account(), NO_SUCH_CARD));
        showing(CARD_A).account(NO_SUCH_ACCOUNT).on(client, lookUp(client, page, NO_SUCH_ACCOUNT, CARD_A.number()));
    }

    /**
     * The mark of an error is gone as soon as the number is corrected: after each kind of error
     * in turn (nothing supplied, the account number missing, the card number missing, the
     * account number refused, the card number refused, both refused, the card not found) the two
     * numbers of card A are entered, and the page that shows the card marks neither number, to a
     * screen reader or with the style of an error, and has no message. A mark on one number
     * does not stay when the next answer marks the other.
     */
    @Test
    void theMarkOfAnErrorIsGoneOnceTheNumberIsCorrected() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        page = noInput().on(client, lookUp(client, page, "", ""));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = accountMissing(CARD_A.number()).on(client, lookUp(client, page, "", CARD_A.number()));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = cardMissing(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), ""));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "ABC", CARD_A.number()));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "ABC"));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = new Shown().message(ACCOUNT_REFUSED).accountMarked().cardMarked().on(client, lookUp(client, page, "ABC", "XYZ"));
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

        page = notFound(CARD_A.account(), NO_SUCH_CARD).on(client, lookUp(client, page, CARD_A.account(), NO_SUCH_CARD));
        page = showing(CARD_B).on(client, lookUp(client, page, CARD_B));

        page = accountRefused(CARD_B.number()).on(client, lookUp(client, page, "ABC", CARD_B.number()));
        page = cardRefused(CARD_B.account()).on(client, lookUp(client, page, CARD_B.account(), "ABC"));
        page = accountMissing(CARD_B.number()).on(client, lookUp(client, page, "", CARD_B.number()));
        showing(CARD_B).on(client, lookUp(client, page, CARD_B));
    }

    /**
     * In a conversation from the card list the two read-only numbers are marked in the same
     * way. Nothing is marked with the card of the row shown. After Clear both are marked. For a
     * card of the list that was deleted both are marked on arrival, and when the card is on file
     * again Enter shows it with neither marked.
     */
    @Test
    void inAConversationFromTheListTheReadOnlyNumbersAreMarkedAndUnmarkedTheSameWay() throws Exception {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        WebClient.Response page = showing(ROW_1).fromTheList().on(client, selectRow(client, list, 1));
        page = noInput().fromTheList().on(client, pressWithoutFields(client, page, "CLEAR"));
        list = assertFirstPageOfTheCardList(client, press(client, page, "F3"));

        recordsOnFile = null;
        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(ROW_2.number().getBytes(StandardCharsets.ISO_8859_1));
            cards.delete(ROW_2.number().getBytes(StandardCharsets.ISO_8859_1));
        }
        page = notFound(ROW_2.account(), ROW_2.number()).fromTheList().on(client, selectRow(client, list, 2));

        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.write(ROW_2.record());
        }
        showing(ROW_2).fromTheList().on(client, press(client, page, "ENTER"));
    }

    /**
     * The card record reaches the page as the screen shows it: a name with an apostrophe and
     * mixed case, a name of fifty characters, a status that is neither Y nor N or a blank, a
     * date of zeros, a date that is none, and no date at all. The CVV of the card is nowhere on
     * the page.
     */
    @Test
    void theCardRecordReachesThePageAsTheScreenShowsIt() {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);

        for (Card card : List.of(CARD_MARKS, CARD_FULL_NAME, CARD_SLASH_DATE, CARD_NO_DATE, CARD_B)) {
            page = showing(card).on(client, lookUp(client, page, card));
        }
        WebClient.Response full = showing(CARD_FULL_NAME).on(client, lookUp(client, page, CARD_FULL_NAME));
        assertFalse(full.body().contains(">999<") || full.body().contains("\"999\""), "the CVV is on the page");
        assertEquals("Maximiliana-Alexandrina Featherstonehaugh-Cholmond", shown(full, "CRDNAME"));
    }

    /**
     * A card whose account number is zero, selected on the card list: shown once with the
     * account number empty and read-only; the next Enter receives no account number: 'Account
     * number not provided' with '*', marked and still read-only, the card gone; F3 hands the
     * list no account and the card number.
     */
    @Test
    void aCardOfAccountZeroFromTheListIsAskedForItsAccountOnTheNextKey() {
        writeRecords(data -> CocrdslcConversation.cardsOnFile(data, List.of(CARD_OF_ACCOUNT_ZERO)));
        WebClient client = browser();
        WebClient.Response menu = assertMainMenu(client, signOn(client, "USER0001"));
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response list = followed(client, client.send("POST", MENU, WebClient.encode(form)));
        assertEquals(CARD_OF_ACCOUNT_ZERO.number(), shown(list, "CRDNUM1"), "row 1 of the list");

        WebClient.Response page = showing(CARD_OF_ACCOUNT_ZERO).account("").fromTheList().on(client, selectRow(client, list, 1));
        page = accountMissing(CARD_OF_ACCOUNT_ZERO.number()).fromTheList().on(client, press(client, page, "ENTER"));
        page = accountMissing(CARD_OF_ACCOUNT_ZERO.number()).fromTheList().on(client, press(client, page, "F8"));

        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", null, CARD_OF_ACCOUNT_ZERO.number());
    }

    // ------------------------------------------------------------------ the file

    /**
     * The card file is not there to be opened: 'File Error: READ     on CARDDAT   returned RESP
     * 000000019 ,RESP2 000000060', the responses of a file that is not open; the account number
     * marked and the card number not, both shown as typed, no card, and no file made. The
     * conversation goes on from that page, and with the file back Enter shows the card with the
     * mark gone.
     */
    @Test
    void aCardFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws IOException {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        removeTheCardFile();

        WebClient.Response error = new Shown().account(CARD_A.account()).card(CARD_A.number()).message(FILE_NOT_OPEN)
                .accountMarked().on(client, lookUp(client, page, CARD_A));
        assertEquals("File Error: READ     on CARDDAT   returned RESP 000000019 ,RESP2 000000060", shown(error, "ERRMSG"));
        new Shown().account(CARD_A.account()).card(CARD_A.number()).message(FILE_NOT_OPEN).accountMarked()
                .on(client, press(client, error, "ENTER"));
        assertFalse(Files.exists(ScreenData.File.CARDDAT.in(dir)), "a card file was made");
        accountRefused(CARD_A.number()).on(client, lookUp(client, error, "ABC", CARD_A.number()));
        assertHandsToTheMenu(client, press(client, error, "F3"), "USER0001", "F3", CARD_A.account(), CARD_A.number());

        writeRecords(data -> {});
        showing(CARD_A).on(client, press(client, error, "ENTER"));
    }

    /**
     * The card file is not there to be opened when a row of the list is selected: the same
     * message on arrival, the account number of the row marked and the card number not, both
     * read-only, no card; F3 leads to the list's address, and with the file back Enter shows the
     * card of the row with the mark gone.
     */
    @Test
    void aCardFileThatCannotBeOpenedOnArrivalFromTheListShowsTheSameResponses() throws IOException {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        WebClient.Response transfer = selectRow(client, list, 2);
        removeTheCardFile();

        WebClient.Response error = new Shown().account(ROW_2.account()).card(ROW_2.number()).message(FILE_NOT_OPEN)
                .accountMarked().fromTheList().on(client, transfer);
        new Shown().account(ROW_2.account()).card(ROW_2.number()).message(FILE_NOT_OPEN).accountMarked().fromTheList()
                .on(client, press(client, error, "ENTER"));

        WebClient.Response exit = press(client, error, "F3");
        assertTrue(exit.isRedirect(), "F3 does not transfer (status " + exit.status() + ")");
        assertEquals(LIST, path(exit.location()), "F3 leads to the card list");

        writeRecords(data -> {});
        showing(ROW_2).fromTheList().on(client, press(client, error, "ENTER"));
    }

    /**
     * A card that vanished between two requests is the not-found answer on the next Enter with
     * nothing touched, with both numbers marked; a card that changed shows its new state; and a
     * card that is on file again is shown again with the marks gone. No answer is an error page.
     */
    @Test
    void aCardThatVanishedBetweenTwoRequestsIsNotFound() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openCardView(client);
        page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        recordsOnFile = null;

        Card changed = CARD_A.changedTo("IMMANUEL K", "2031-12-01", "12", "2031", "N");
        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(CARD_A.number().getBytes(StandardCharsets.ISO_8859_1));
            cards.rewrite(changed.record());
        }
        page = showing(changed).on(client, press(client, page, "ENTER"));

        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(CARD_A.number().getBytes(StandardCharsets.ISO_8859_1));
            cards.delete(CARD_A.number().getBytes(StandardCharsets.ISO_8859_1));
        }
        page = notFound(CARD_A.account(), CARD_A.number()).on(client, press(client, page, "ENTER"));

        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.write(CARD_A.record());
        }
        showing(CARD_A).on(client, press(client, page, "ENTER"));
    }

    /**
     * A card deleted after the list page was shown is not found on arrival from the list: the
     * not-found message with both numbers of the row shown, marked and read-only, no card; Enter
     * gives the same answer and F3 hands the list the numbers of the row.
     */
    @Test
    void aCardDeletedBeforeTheListsTransferArrivesIsNotFound() throws Exception {
        WebClient client = browser();
        WebClient.Response list = openCardList(client);
        recordsOnFile = null;
        try (VsamSqliteFile cards = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dir).toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(ROW_2.number().getBytes(StandardCharsets.ISO_8859_1));
            cards.delete(ROW_2.number().getBytes(StandardCharsets.ISO_8859_1));
        }

        WebClient.Response page = notFound(ROW_2.account(), ROW_2.number()).fromTheList().on(client, selectRow(client, list, 2));
        page = notFound(ROW_2.account(), ROW_2.number()).fromTheList().on(client, press(client, page, "ENTER"));

        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", ROW_2.account(), ROW_2.number());
    }

    // ------------------------------------------------------------------ the abend routine

    /**
     * The start-up property with which the application takes a character whose digit half is no
     * digit, met in a comparison of a number with zero, for a program check. The COBOL compares
     * the account number and the card number with zero before it tests them for digits
     * (2210-EDIT-ACCOUNT 653, 2220-EDIT-CARD 693) and when they arrive from the card list
     * (1200-SETUP-SCREEN-VARS 462, 468). What that comparison makes of a character that is no
     * digit is not in the source: it depends on how the program was compiled. Compiled to compare
     * the characters, it finds the number not zero and goes on; that is the application as it
     * starts by default. Compiled to compare decimals, it takes the digit half of each character,
     * and a half above 9 ends the task in a program check; that is the application started with
     * this property. See docs/programs/COCRDSLC/README.md.
     */
    private static final Map<String, Object> INVALID_DIGIT_IS_A_PROGRAM_CHECK =
            Map.of("carddemo.numeric.invalid-digit", "program-check");

    /**
     * Asserts that an answer is what ABEND-ROUTINE leaves: the 134 characters of ABEND-DATA sent
     * as plain terminal data, with no map and without erasing, of which only ABEND-CULPRIT holds
     * anything, 'COCRDSLC' in the fifth to twelfth position (the abend code before it, the reason
     * and the message behind it are blank: 859-869, CSMSG02Y), and the task abended with code
     * 9999, so that no transaction is named for the next key. The page is no screen: it shows
     * exactly those 134 characters, every blank of them, in an element that keeps blanks as they
     * are, and has no field of the map, no form, no key and nothing to send back. Nothing is
     * written and nobody is signed off.
     */
    private static void assertTheAbendRoutineAnswered(WebClient client, WebClient.Response sent, String session,
            String what) {
        WebClient.Response answer = followed(client, sent);
        assertEquals(200, answer.status(), what);
        assertNull(answer.program(), what + ": a screen is shown");
        assertFalse(answer.body().contains("data-field="), what + ": the page has fields of a map");
        Matcher text = Pattern.compile("<(\\w+)\\b[^>]*\\sdata-plain-text[^>]*>([^<]*)<").matcher(answer.body());
        assertTrue(text.find(), what + ": the page shows no plain text");
        assertEquals(134, ABEND_DATA.length());
        assertEquals(ABEND_DATA, unescape(text.group(2)), what + ": the 134 characters of ABEND-DATA");
        assertEquals("pre", text.group(1).toLowerCase(), what + ": the text is not in an element that keeps its blanks");
        assertFalse(text.find(), what + ": the page shows more than one plain text");
        assertFalse(inputs(answer).containsKey("state"), what + ": the page can be sent back");
        assertFalse(answer.body().toLowerCase().contains("<form"), what + ": the page has a form");
        assertFalse(answer.body().contains("data-key="), what + ": the page offers a key");
        assertEquals(recordsOnFile, DataDump.of(dir), what + ": a record changed");
        assertEquals(session, session(client), what + ": the session changed");
    }

    /**
     * ABEND-ROUTINE, reached from what is typed. With the application started to take a digit
     * half that is no digit for a program check, a mark in the account number or in the card
     * number ('.', '$', ',', '+', '*': none has a digit half of 0 to 9 in the original's
     * character set) ends the task where the number is compared with zero (653, 693), before it
     * is tested for digits, and the routine named by HANDLE ABEND answers. Everything else is
     * answered as ever: letters, a sign '-' and a blank have a digit half that is a digit and get
     * the field's message, a lone zero is no number supplied, and two valid numbers show the
     * card. After the routine the conversation is over; the screen opened anew asks for both
     * numbers and looks a card up.
     */
    @Test
    void whereAnInvalidDigitIsAProgramCheckATypedMarkEndsTheTaskInTheAbendRoutine() {
        try (WebApp checking = WebApp.start(dir, INVALID_DIGIT_IS_A_PROGRAM_CHECK)) {
            WebClient client = new WebClient(checking.baseUrl());
            WebClient.Response page = openCardView(client);

            page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "ABC", CARD_A.number()));
            page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "-1", CARD_A.number()));
            page = accountRefused(CARD_A.number()).on(client, lookUp(client, page, "0000 000001", CARD_A.number()));
            page = accountMissing(CARD_A.number()).on(client, lookUp(client, page, "0", CARD_A.number()));
            page = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "ABCDEFGHIJKLMNOP"));
            page = cardRefused(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "-680294154603697"));
            page = cardMissing(CARD_A.account()).on(client, lookUp(client, page, CARD_A.account(), "0"));
            page = showing(CARD_A).on(client, lookUp(client, page, CARD_A));

            for (String account : List.of(".50", "$600", "1,000", "+1", "**")) {
                String session = session(client);
                assertTheAbendRoutineAnswered(client, lookUp(client, page, account, CARD_A.number()), session,
                        "account number '" + account + "'");
                page = prompt().on(client, client.get(VIEW));
            }
            for (String card : List.of("9680.94154603697", "$600", "1,000", "+1", "**")) {
                String session = session(client);
                assertTheAbendRoutineAnswered(client, lookUp(client, page, CARD_A.account(), card), session,
                        "card number '" + card + "'");
                page = prompt().on(client, client.get(VIEW));
            }
            assertMainMenu(client, client.get(MENU));
            showing(CARD_A).on(client, lookUp(client, page, CARD_A));
        }
    }

    /**
     * ABEND-ROUTINE, reached from the card list. With the application started to take a digit
     * half that is no digit for a program check, a card whose account number or card number
     * holds a mark, selected on the list, ends the task where 1200-SETUP-SCREEN-VARS compares the
     * number that arrived with zero (462, 468): the routine answers and no map is sent. The next
     * row of the list is shown as ever, and so is a card whose account number begins with a
     * letter, the digit half of a letter being a digit. The same marked card on the application
     * as it starts by default is shown, as the original shows it here.
     */
    @Test
    void whereAnInvalidDigitIsAProgramCheckAMarkFromTheListEndsTheTaskInTheAbendRoutine() {
        List<Card> cards = List.of(
                new Card("4000000000000091", "0000*000001", "333", "ONE MARK", "2030-01-31", "01", "2030", "Y"),
                new Card("4000000000000092", "0000.000001", "333", "ONE POINT", "2030-01-31", "01", "2030", "Y"),
                new Card("4000.00000000001", "00000000001", "333", "POINT CARD", "2030-01-31", "01", "2030", "Y"),
                new Card("4000$00000000001", "00000000001", "333", "DOLLAR CARD", "2030-01-31", "01", "2030", "Y"));
        Card letter = new Card("4000000000000093", "J0000000001", "333", "LETTER ACCOUNT", "2030-01-31", "01", "2030", "Y");
        try (WebApp checking = WebApp.start(dir, INVALID_DIGIT_IS_A_PROGRAM_CHECK)) {
            for (Card marked : cards) {
                writeTwoCards(marked);
                String card = "card " + marked.number() + " of account " + marked.account();
                WebClient client = new WebClient(checking.baseUrl());
                WebClient.Response list = cardListOfTwo(client, assertMainMenu(client, signOn(client, "USER0001")), marked);
                String session = session(client);

                assertTheAbendRoutineAnswered(client, selectRow(client, list, 1), session, card);

                WebClient.Response menu = assertMainMenu(client, client.get(MENU));
                showing(CARD_A).fromTheList().on(client, selectRow(client, cardListOfTwo(client, menu, marked), 2));
                WebClient.Response again = prompt().on(client, client.get(VIEW));
                showing(CARD_A).on(client, lookUp(client, again, CARD_A));

                WebClient byDefault = browser();
                list = cardListOfTwo(byDefault, assertMainMenu(byDefault, signOn(byDefault, "USER0001")), marked);
                showing(marked).fromTheList().on(byDefault, selectRow(byDefault, list, 1));
                assertEquals(recordsOnFile, DataDump.of(dir), card + ": a record changed");
            }
            writeTwoCards(letter);
            WebClient client = new WebClient(checking.baseUrl());
            WebClient.Response list = cardListOfTwo(client, assertMainMenu(client, signOn(client, "USER0001")), letter);
            showing(letter).fromTheList().on(client, selectRow(client, list, 1));
        }
    }

    /** Writes the data files anew with a card file of two cards: the given one and card A. */
    private static void writeTwoCards(Card first) {
        ScreenData data = new ScreenData(dir);
        CocrdslcConversation.users(data);
        CocrdslcConversation.accountOne(data);
        CocrdslcConversation.cardsOnFile(data, List.of(first, CARD_A));
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /**
     * Takes option 03 on a page of the main menu, on a card file of two cards, and asserts the
     * page of the card list: the given card in row 1 with its number and account number as the
     * file holds them, card A in row 2.
     */
    private static WebClient.Response cardListOfTwo(WebClient client, WebClient.Response menu, Card first) {
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response list = followed(client, client.send("POST", MENU, WebClient.encode(form)));
        assertEquals(200, list.status());
        assertEquals("COCRDLIC", list.program(), "the card list is shown");
        assertEquals(first.number(), shown(list, "CRDNUM1"), "row 1 of the list");
        assertEquals(first.account(), shown(list, "ACCTNO1"), "account of row 1 of the list");
        assertEquals(CARD_A.number(), shown(list, "CRDNUM2"), "row 2 of the list");
        assertEquals(CARD_A.account(), shown(list, "ACCTNO2"), "account of row 2 of the list");
        return list;
    }

    // ------------------------------------------------------------------ the last character of a number from the list

    /** Five cards whose numbers differ in the last digit only, each of another account, with a name, a status and an expiry of its own. */
    private static final Card ENDS_IN_0 = new Card("4000000000000000", "00000000080", "333", "ENDS IN ZERO", "2030-10-31", "10", "2030", "Y");
    private static final Card ENDS_IN_1 = new Card("4000000000000001", "00000000081", "333", "ENDS IN ONE", "2031-01-31", "01", "2031", "N");
    private static final Card ENDS_IN_2 = new Card("4000000000000002", "00000000082", "333", "ENDS IN TWO", "2032-02-28", "02", "2032", "Y");
    private static final Card ENDS_IN_7 = new Card("4000000000000007", "00000000087", "333", "ENDS IN SEVEN", "2037-07-31", "07", "2037", "N");
    private static final Card ENDS_IN_9 = new Card("4000000000000009", "00000000089", "333", "ENDS IN NINE", "2039-09-30", "09", "2039", "Y");

    /** Writes the data files anew with a card file of the given cards only. */
    private static void writeCards(List<Card> cards) {
        ScreenData data = new ScreenData(dir);
        CocrdslcConversation.users(data);
        CocrdslcConversation.accountOne(data);
        CocrdslcConversation.cardsOnFile(data, cards);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Signs USER0001 on in a new browser and takes option 03 of the main menu: the first page of the card list. */
    private static WebClient.Response cardList(WebClient client) {
        Map<String, String> form = inputs(assertMainMenu(client, signOn(client, "USER0001")));
        form.putAll(Map.of("OPTION", "03", "key", "ENTER"));
        WebClient.Response list = followed(client, client.send("POST", MENU, WebClient.encode(form)));
        assertEquals(200, list.status());
        assertEquals("COCRDLIC", list.program(), "the card list is shown");
        return list;
    }

    /** The row of a page of the card list, 1 to 7, that shows a card with its number and account number as the file holds them. */
    private static int rowOf(WebClient.Response list, Card card) {
        for (int row = 1; row <= 7; row++) {
            if (card.number().stripTrailing().equals(shown(list, "CRDNUM" + row))) {
                assertEquals(card.account().stripTrailing(), shown(list, "ACCTNO" + row), "account of row " + row + " of the list");
                return row;
            }
        }
        throw new AssertionError("the card list does not show card " + card.number());
    }

    /**
     * A card whose number ends in a character that is no digit, selected on the list, is read
     * by the number the move to the numeric field of the communication area makes of it
     * (COCRDLIC 531-534, COCRDSLC 342-345): the last character is completed to the digit its
     * code ends in, and the code is that of the original's character set. J and j are 1, S and s
     * are 2, X is 7, Z and z are 9, a hyphen and both braces are 0. Each time the card that has
     * the completed number is shown, with its own name, status and expiry, CARDSID the completed
     * number and ACCTSID the account number of the row selected, both read-only, nothing marked.
     * The completed number is sixteen digits, so Enter reads the same card again, and F3 hands
     * the list the account number of the row and the completed card number.
     */
    @Test
    void aCardNumberEndingInACharacterIsReadFromTheListByTheDigitItsCodeEndsIn() {
        Map<String, Card> read = new LinkedHashMap<>();
        read.put("J", ENDS_IN_1);
        read.put("j", ENDS_IN_1);
        read.put("S", ENDS_IN_2);
        read.put("s", ENDS_IN_2);
        read.put("X", ENDS_IN_7);
        read.put("Z", ENDS_IN_9);
        read.put("z", ENDS_IN_9);
        read.put("-", ENDS_IN_0);
        read.put("}", ENDS_IN_0);
        read.put("{", ENDS_IN_0);
        for (Map.Entry<String, Card> last : read.entrySet()) {
            Card selected = new Card("400000000000000" + last.getKey(), "00000000071", "333", "LAST CHARACTER", "2029-06-30",
                    "06", "2029", "Y");
            Card completed = last.getValue();
            writeCards(List.of(selected, ENDS_IN_0, ENDS_IN_1, ENDS_IN_2, ENDS_IN_7, ENDS_IN_9));
            WebClient client = browser();
            WebClient.Response list = cardList(client);

            WebClient.Response page = showing(completed).account("00000000071").fromTheList()
                    .on(client, selectRow(client, list, rowOf(list, selected)));
            page = showing(completed).account("00000000071").fromTheList().on(client, press(client, page, "ENTER"));

            assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", "00000000071", completed.number());
            assertEquals(recordsOnFile, DataDump.of(dir), "card " + selected.number() + ": a record changed");
        }
    }

    /**
     * A card whose number ends in 'Q', which is 8 by the original's code, is read by the number
     * ending in 8; no card has it: the not-found message with CARDSID '4000000000000008' and the
     * account number of the row, both marked and read-only, no card. The card ending in 1,
     * which is also on file, is not shown. Enter gives the same answer, and F3 hands the list
     * the completed number.
     */
    @Test
    void aCardNumberEndingInACharacterIsNotFoundWhenNoCardHasTheCompletedNumber() {
        Card selected = new Card("400000000000000Q", "00000000071", "333", "LAST CHARACTER", "2029-06-30", "06", "2029", "Y");
        writeCards(List.of(selected, ENDS_IN_0, ENDS_IN_1, ENDS_IN_2, ENDS_IN_7, ENDS_IN_9));
        WebClient client = browser();
        WebClient.Response list = cardList(client);

        WebClient.Response page = notFound("00000000071", "4000000000000008").fromTheList()
                .on(client, selectRow(client, list, rowOf(list, selected)));
        page = notFound("00000000071", "4000000000000008").fromTheList().on(client, press(client, page, "ENTER"));

        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", "00000000071", "4000000000000008");
    }

    /**
     * A card whose number ends in a mark whose code ends in no digit: an asterisk (5C in the
     * original's character set) and a dollar sign (5B). The move completes the character all the
     * same, to the character of code FC and of code FB, which are no digits: the card is read by
     * a number no card has, and the not-found message is shown with CARDSID holding the fifteen
     * digits and that character, a capital U with a diaeresis and a capital U with a circumflex,
     * both numbers marked and read-only. The next key
     * receives a card number that is not numeric: the card message, CARDSID empty and marked, the
     * account number of the row shown. F3 then hands the list the account number and no card
     * number.
     */
    @Test
    void aCardNumberEndingInAMarkWithNoDigitInItsCodeIsNotFoundAndRefusedOnTheNextKey() {
        Map<String, String> completed = new LinkedHashMap<>();
        completed.put("*", "400000000000000\u00dc");
        completed.put("$", "400000000000000\u00db");
        for (Map.Entry<String, String> last : completed.entrySet()) {
            Card selected = new Card("400000000000000" + last.getKey(), "00000000071", "333", "LAST CHARACTER", "2029-06-30",
                    "06", "2029", "Y");
            writeCards(List.of(selected, ENDS_IN_0, ENDS_IN_1, ENDS_IN_2, ENDS_IN_7, ENDS_IN_9));
            WebClient client = browser();
            WebClient.Response list = cardList(client);

            WebClient.Response page = notFound("00000000071", last.getValue()).fromTheList()
                    .on(client, selectRow(client, list, rowOf(list, selected)));
            page = cardRefused("00000000071").fromTheList().on(client, press(client, page, "ENTER"));

            assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", "00000000071", null);
        }
    }

    /**
     * A card whose account number on file ends in a character that is no digit, selected on the
     * list: the card is read by its own number and shown, and ACCTSID shows the account number
     * with its last character completed to the digit its code ends in by the original's
     * character set: J and j are 1, S is 2, X is 7, Z and z are 9, a hyphen and a closing brace
     * are 0. The other card on file, which belongs to the account of the completed number, is
     * not the one shown. The completed number is eleven digits, so Enter shows the card again,
     * and F3 hands the list the completed account number and the card number.
     */
    @Test
    void anAccountNumberEndingInACharacterArrivesFromTheListWithTheDigitItsCodeEndsIn() {
        Map<String, String> digit = new LinkedHashMap<>();
        digit.put("J", "1");
        digit.put("j", "1");
        digit.put("S", "2");
        digit.put("X", "7");
        digit.put("Z", "9");
        digit.put("z", "9");
        digit.put("-", "0");
        digit.put("}", "0");
        for (Map.Entry<String, String> last : digit.entrySet()) {
            String arrives = "0000000007" + last.getValue();
            Card selected = new Card("4000000000000094", "0000000007" + last.getKey(), "333", "ACCOUNT LAST CHARACTER",
                    "2029-06-30", "06", "2029", "Y");
            Card other = new Card("4000000000000095", arrives, "333", "OTHER CARD OF THAT ACCOUNT", "2032-04-30", "04", "2032", "N");
            writeCards(List.of(selected, other));
            WebClient client = browser();
            WebClient.Response list = cardList(client);

            WebClient.Response page = showing(selected).account(arrives).fromTheList()
                    .on(client, selectRow(client, list, rowOf(list, selected)));
            page = showing(selected).account(arrives).fromTheList().on(client, press(client, page, "ENTER"));

            assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", arrives, selected.number());
            assertEquals(recordsOnFile, DataDump.of(dir), "account " + selected.account() + ": a record changed");
        }
    }

    /**
     * A card whose account number on file ends in an asterisk, whose code ends in no digit: the
     * last character arrives completed to the character of code FC, which is no digit. The card
     * is shown with ACCTSID holding the ten digits and a capital U with a diaeresis, read-only.
     * The next key receives an account number
     * that is not numeric: the account message, ACCTSID empty and marked, the card gone. F3 then
     * hands the list no account number and the card number.
     */
    @Test
    void anAccountNumberEndingInAMarkWithNoDigitInItsCodeIsShownOnceAndRefusedOnTheNextKey() {
        Card selected = new Card("4000000000000094", "0000000007*", "333", "ACCOUNT LAST CHARACTER", "2029-06-30", "06",
                "2029", "Y");
        writeCards(List.of(selected));
        WebClient client = browser();
        WebClient.Response list = cardList(client);

        WebClient.Response page = showing(selected).account("0000000007\u00dc").fromTheList()
                .on(client, selectRow(client, list, rowOf(list, selected)));
        page = accountRefused(selected.number()).fromTheList().on(client, press(client, page, "ENTER"));

        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", null, selected.number());
    }

    /**
     * A card whose account number on file is ten zeros and a hyphen: the hyphen is completed to
     * 0, so the account number that arrives is zero. The card is shown with ACCTSID empty,
     * read-only; the next key receives no account number: 'Account number not provided' with
     * '*', marked, the card gone.
     */
    @Test
    void anAccountNumberOfZerosEndingInAHyphenArrivesAsAccountZero() {
        Card selected = new Card("4000000000000094", "0000000000-", "333", "ACCOUNT LAST CHARACTER", "2029-06-30", "06",
                "2029", "Y");
        writeCards(List.of(selected));
        WebClient client = browser();
        WebClient.Response list = cardList(client);

        WebClient.Response page = showing(selected).account("").fromTheList()
                .on(client, selectRow(client, list, rowOf(list, selected)));
        page = accountMissing(selected.number()).fromTheList().on(client, press(client, page, "ENTER"));

        assertHandsOver(client, press(client, page, "F3"), "COCRDLIC", "USER0001", "F3", null, selected.number());
    }
}
