package carddemo.screens.coactvwc;

import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_1;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_2;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_3;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_60;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_61;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_72;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_FIELDS;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_NOT_READ;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_WITHOUT_RECORD;
import static carddemo.screens.coactvwc.CoactvwcConversation.ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER;
import static carddemo.screens.coactvwc.CoactvwcConversation.CARD_1;
import static carddemo.screens.coactvwc.CoactvwcConversation.CARD_2;
import static carddemo.screens.coactvwc.CoactvwcConversation.CARD_3;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_1;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_2;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_3;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_60;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_61;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_70;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_FIELDS;
import static carddemo.screens.coactvwc.CoactvwcConversation.CUSTOMER_OF_72;
import static carddemo.screens.coactvwc.CoactvwcConversation.NOT_A_NUMBER;
import static carddemo.screens.coactvwc.CoactvwcConversation.NO_INPUT;
import static carddemo.screens.coactvwc.CoactvwcConversation.NO_SUCH_ACCOUNT;
import static carddemo.screens.coactvwc.CoactvwcConversation.PROMPT;
import static carddemo.screens.coactvwc.CoactvwcConversation.notInAccountMaster;
import static carddemo.screens.coactvwc.CoactvwcConversation.notInCrossReference;
import static carddemo.screens.coactvwc.CoactvwcConversation.notInCustomerMaster;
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
import carddemo.screens.coactvwc.CoactvwcConversation.Account;
import carddemo.screens.coactvwc.CoactvwcConversation.Customer;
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
 * What Account View (COACTVWC) must do as a web page and a terminal never shows: that its
 * address is open to a browser with no session, what a request without a page of the screen
 * is, what F3 hands to the main menu, which of the 37 fields a post is taken from, the cursor,
 * the mark of a number in error and the kind of each message, and what is made of input a
 * terminal cannot send and of file states held to the program's source. Expected texts
 * and states are those of the COBOL program and of map CACTVWA.
 */
class CoactvwcWebTest {

    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String VIEW = ScreenCatalog.get().url("COACTVWC");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");

    /**
     * The 134 characters of ABEND-DATA as ABEND-ROUTINE sends them (CSMSG02Y): ABEND-CODE, four
     * blanks by its VALUE; ABEND-CULPRIT, the eight characters of the program's name;
     * ABEND-REASON, fifty blanks; ABEND-MSG, seventy-two blanks.
     */
    private static final String ABEND_DATA = "    " + "COACTVWC" + " ".repeat(50) + " ".repeat(72);

    /** The 36 fields of map CACTVWA that are ASKIP or PROT in every state. */
    private static final List<String> PROTECTED_FIELDS = protectedFields();

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it; null while a test has changed the files itself. */
    private static Map<String, Map<String, String>> recordsOnFile;

    private static List<String> protectedFields() {
        List<String> fields = new ArrayList<>(List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME"));
        fields.addAll(ACCOUNT_FIELDS);
        fields.addAll(CUSTOMER_FIELDS);
        fields.addAll(List.of("INFOMSG", "ERRMSG"));
        return List.copyOf(fields);
    }

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "coactvwc-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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
     * The screen writes nothing (COACTVWC issues three READ commands and no other file
     * command): whatever a test sent, every record of every data file is what it was before.
     */
    @AfterEach
    void noRecordChanged() {
        if (recordsOnFile != null) {
            assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed");
        }
    }

    /** Writes the six data files anew: the users, accounts, customers and cross-references of the fixture, and more. */
    private static void writeRecords(Consumer<ScreenData> more) {
        ScreenData data = new ScreenData(dir);
        CoactvwcConversation.users(data);
        CoactvwcConversation.records(data);
        more.accept(data);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    /** Removes a data file from under the running application; the records are no longer compared when the test ends. */
    private static void remove(ScreenData.File file) throws IOException {
        recordsOnFile = null;
        Files.delete(file.in(dir));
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

    /**
     * Asserts the transfer of F3 as the communication area of the original describes it
     * (0000-MAIN 324-352): the address of the main menu; the user id as it arrived; COACTVWC as
     * the program handing over; the key of the task; the account, customer and card number
     * carried (null for none); and the user type forced to 'U' (SET CDEMO-USRTYP-USER, 344).
     * The user belongs to the session, so the forced type is seen there: once the transfer is
     * made the browser is a regular user's, whoever it was before, and the menu for
     * administrators sends it to the main menu.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsToTheMenu(WebClient client, WebClient.Response answer, String userId, String key,
            Carried carried) {
        assertTrue(answer.isRedirect(), "no transfer to the main menu (status " + answer.status() + ")");
        assertEquals(MENU, path(answer.location()), "address of the main menu");
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent = unsealed(answer.location().substring(at + parameter.length()));
        assertEquals("COMEN01C", sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COACTVWC", handover.get("fromProgram"), "program handing over");
        assertEquals(key, handover.get("key"), "key of the task");
        assertCarried("account", carried.account(), handover.get("accountId"));
        assertCarried("customer", carried.customer(), handover.get("customerId"));
        assertCarried("card", carried.card(), handover.get("cardNumber"));
        assertEquals("", handover.get("selected"), "no selection key is handed over");
        assertIsARegularUser(client, "after " + key);
    }

    /**
     * The three numbers of the communication area F3 hands on: CDEMO-ACCT-ID, CDEMO-CUST-ID and
     * CDEMO-CARD-NUM, each null when it holds no number (zeros in the original).
     */
    private record Carried(String account, String customer, String card) {

        /** No account was looked up in the conversation: the three numbers are zero. */
        static final Carried NOTHING = new Carried(null, null, null);

        /** The numbers an account shown leaves: its own, and the customer and card of its cross-reference. */
        static Carried of(Account account, Customer customer, String card) {
            return new Carried(account.id(), customer.id(), card);
        }

        /** The same customer and card with another account number, or none: what a later refusal or not-found leaves. */
        Carried withAccount(String other) {
            return new Carried(other, customer, card);
        }
    }

    private static void assertCarried(String what, String expected, Object handed) {
        if (expected == null) {
            assertTrue(isNone(handed), "a " + what + " number is handed over: " + handed);
        } else {
            assertEquals(expected, String.valueOf(handed), what + " number handed over");
        }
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
        assertEquals("01. Account View", shown(page, "OPTN001"));
        assertEquals("", shown(page, "ERRMSG"), "the menu has no message");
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

    /** Signs USER0001 on and takes option 01 of the main menu: the screen as it arrives from COMEN01C. */
    private static WebClient.Response openAccountView(WebClient client) {
        WebClient.Response menu = assertMainMenu(client, signOn(client, "USER0001"));
        return chooseAccountView(client, menu);
    }

    /** Takes option 01 on a page of the main menu and follows the transfer. */
    private static WebClient.Response chooseAccountView(WebClient client, WebClient.Response menu) {
        Map<String, String> form = inputs(menu);
        form.putAll(Map.of("OPTION", "01", "key", "ENTER"));
        WebClient.Response transfer = client.send("POST", MENU, WebClient.encode(form));
        assertTrue(transfer.isRedirect(), "option 01 does not transfer (status " + transfer.status() + ")");
        assertEquals(VIEW, path(transfer.location()), "option 01 leads to Account View");
        return prompt().on(client, transfer);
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

    /** Types an account number on a page of the screen and sends it with Enter. */
    private static WebClient.Response lookUp(WebClient client, WebClient.Response page, String number) {
        return answer(client, page, "ENTER", Map.of("ACCTSID", number));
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

    /** The screen as a first display shows it. */
    private static Shown prompt() {
        return new Shown();
    }

    /** The screen with an account and its customer shown, no message, the number not marked. */
    private static Shown showing(Account account, Customer customer) {
        return new Shown().number(account.id()).account(account).customer(customer);
    }

    /** The screen with nothing supplied: '*' in the marked account number and 'No input received'. */
    private static Shown noInput() {
        return new Shown().number("*").message(NO_INPUT).marked();
    }

    /** The screen with a number refused by the edit: shown again, marked, with the number message. */
    private static Shown refused(String number) {
        return new Shown().number(number).message(NOT_A_NUMBER).marked();
    }

    /**
     * One send of the screen as a page: what each of the 37 fields shows, and the state every
     * page of the screen has. The account number is the one input, open, with the cursor, never
     * hidden, holding at most eleven characters, with nothing that would keep a browser from
     * posting a short or non-numeric value, and marked in error exactly when the original shows
     * it red (1300-SETUP-SCREEN-ATTRS 557-565). The other 36 fields cannot be typed into and
     * are shown. The message line is an error whenever it holds a text (the map makes it red
     * and the program moves no other color to it) and of no kind when empty; the information
     * line is an ordinary field with the prompt.
     */
    private static final class Shown {
        private String number = "";
        private Account account;
        private Customer customer;
        private String message = "";
        private boolean marked;

        Shown number(String value) {
            number = value;
            return this;
        }

        Shown account(Account shownAccount) {
            account = shownAccount;
            return this;
        }

        Shown customer(Customer shownCustomer) {
            customer = shownCustomer;
            return this;
        }

        Shown message(String text) {
            message = text;
            return this;
        }

        /** The account number is marked in error. */
        Shown marked() {
            marked = true;
            return this;
        }

        /** Asserts that an answer is, or leads to, the page described, and returns that page. */
        WebClient.Response on(WebClient client, WebClient.Response answer) {
            WebClient.Response page = followed(client, answer);
            String state = "'" + message + "' with ACCTSID '" + number + "'";
            assertEquals(200, page.status(), state);
            assertEquals("COACTVWC", page.program(), state + ": Account View is shown");
            assertEquals("CAVW", shown(page, "TRNNAME"));
            assertEquals("AWS Mainframe Modernization", shown(page, "TITLE01").strip());
            assertEquals("CardDemo", shown(page, "TITLE02").strip());
            assertEquals("01/15/24", shown(page, "CURDATE"));
            assertEquals("08:30:00", shown(page, "CURTIME"));

            String input = tag(page, "ACCTSID");
            String value = attribute(input, "value");
            assertEquals(number, value == null ? "" : value.stripTrailing(), state + ": what ACCTSID shows");

            Account a = account;
            assertEquals(a == null ? "" : a.status().strip(), shown(page, "ACSTTUS"), state + ": ACSTTUS");
            assertEquals(a == null ? "" : a.opened().strip(), shown(page, "ADTOPEN"), state + ": ADTOPEN");
            assertEquals(a == null ? "" : a.limitShown(), shown(page, "ACRDLIM"), state + ": ACRDLIM");
            assertEquals(a == null ? "" : a.expiry().strip(), shown(page, "AEXPDT"), state + ": AEXPDT");
            assertEquals(a == null ? "" : a.cashLimitShown(), shown(page, "ACSHLIM"), state + ": ACSHLIM");
            assertEquals(a == null ? "" : a.reissue().strip(), shown(page, "AREISDT"), state + ": AREISDT");
            assertEquals(a == null ? "" : a.balanceShown(), shown(page, "ACURBAL"), state + ": ACURBAL");
            assertEquals(a == null ? "" : a.cycleCreditShown(), shown(page, "ACRCYCR"), state + ": ACRCYCR");
            assertEquals(a == null ? "" : a.group().strip(), shown(page, "AADDGRP"), state + ": AADDGRP");
            assertEquals(a == null ? "" : a.cycleDebitShown(), shown(page, "ACRCYDB"), state + ": ACRCYDB");

            Customer c = customer;
            assertEquals(c == null ? "" : c.id(), shown(page, "ACSTNUM"), state + ": ACSTNUM");
            assertEquals(c == null ? "" : c.ssnShown(), shown(page, "ACSTSSN"), state + ": ACSTSSN");
            assertEquals(c == null ? "" : c.born().strip(), shown(page, "ACSTDOB"), state + ": ACSTDOB");
            assertEquals(c == null ? "" : c.fico(), shown(page, "ACSTFCO"), state + ": ACSTFCO");
            assertEquals(c == null ? "" : c.firstName().strip(), shown(page, "ACSFNAM"), state + ": ACSFNAM");
            assertEquals(c == null ? "" : c.middleName().strip(), shown(page, "ACSMNAM"), state + ": ACSMNAM");
            assertEquals(c == null ? "" : c.lastName().strip(), shown(page, "ACSLNAM"), state + ": ACSLNAM");
            assertEquals(c == null ? "" : c.line1().strip(), shown(page, "ACSADL1"), state + ": ACSADL1");
            assertEquals(c == null ? "" : c.state().strip(), shown(page, "ACSSTTE"), state + ": ACSSTTE");
            assertEquals(c == null ? "" : c.line2().strip(), shown(page, "ACSADL2"), state + ": ACSADL2");
            assertEquals(c == null ? "" : c.zipShown(), shown(page, "ACSZIPC"), state + ": ACSZIPC");
            assertEquals(c == null ? "" : c.line3().strip(), shown(page, "ACSCITY"), state + ": ACSCITY");
            assertEquals(c == null ? "" : c.country().strip(), shown(page, "ACSCTRY"), state + ": ACSCTRY");
            assertEquals(c == null ? "" : c.phone1Shown().strip(), shown(page, "ACSPHN1"), state + ": ACSPHN1");
            assertEquals(c == null ? "" : c.governmentId().strip(), shown(page, "ACSGOVT"), state + ": ACSGOVT");
            assertEquals(c == null ? "" : c.phone2Shown().strip(), shown(page, "ACSPHN2"), state + ": ACSPHN2");
            assertEquals(c == null ? "" : c.eftAccount().strip(), shown(page, "ACSEFTC"), state + ": ACSEFTC");
            assertEquals(c == null ? "" : c.primaryHolder().strip(), shown(page, "ACSPFLG"), state + ": ACSPFLG");

            assertEquals(PROMPT, shown(page, "INFOMSG"), state + ": INFOMSG");
            assertEquals(message, shown(page, "ERRMSG"), state + ": ERRMSG");

            assertTrue(isInput(input), state + ": ACCTSID is no input");
            assertFalse(has(input, "readonly") || has(input, "disabled"), state + ": ACCTSID cannot be typed into");
            assertFalse(isHidden(input), state + ": ACCTSID is hidden");
            assertTrue(has(input, "autofocus"), state + ": the cursor is not in ACCTSID");
            assertEquals(1, Pattern.compile("(?<![\\w-])autofocus\\b").matcher(page.body()).results().count(),
                    state + ": exactly one field has the cursor");
            assertEquals(marked ? "true" : null, attribute(input, "aria-invalid"), state + ": ACCTSID marked in error");
            assertEquals("11", attribute(input, "maxlength"), state + ": ACCTSID holds eleven characters");
            assertFalse(has(input, "required") || has(input, "pattern") || has(input, "min") || has(input, "max"),
                    state + ": the page itself checks ACCTSID");
            assertFalse("number".equalsIgnoreCase(attribute(input, "type")), state + ": ACCTSID takes digits only");
            assertEquals(1, Pattern.compile("data-field=\"ACCTSID\"").matcher(page.body()).results().count(),
                    state + ": ACCTSID is on the page once");
            for (String field : PROTECTED_FIELDS) {
                assertEquals(1, Pattern.compile("data-field=\"" + field + "\"").matcher(page.body()).results().count(),
                        state + ": " + field + " is on the page once");
                String element = tag(page, field);
                assertTrue(!isInput(element) || has(element, "readonly") || has(element, "disabled"),
                        state + ": " + field + " can be typed into");
                assertFalse(isHidden(element), state + ": " + field + " is hidden");
            }
            assertFalse(isInput(tag(page, "ERRMSG")), state + ": ERRMSG is an input");
            assertFalse(isInput(tag(page, "PGMNAME")), state + ": PGMNAME is an input");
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
     * The address is open: a browser with no session gets the screen asking for an account, as
     * the program started with no communication area shows it, and is not sent to the sign-on
     * screen by any method. An account number entered on that page is looked up.
     */
    @Test
    void withNoSessionTheAddressShowsTheScreenAndAsksForNoSignOn() {
        WebClient client = browser();
        WebClient.Response first = client.get(VIEW);
        assertFalse(first.isRedirect(), "a browser with no session is sent elsewhere: " + first.location());
        WebClient.Response page = prompt().on(client, first);

        showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));

        for (String method : List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            WebClient.Response answer = browser().send(method, VIEW, null);
            assertFalse(answer.isRedirect() && path(answer.location()).equals(SIGN_ON),
                    method + " with no session is sent to the sign-on screen");
            assertTrue(answer.status() < 500, method + " with no session: status " + answer.status());
        }
    }

    /**
     * A key posted with no session and nothing else is the program started with that key: any
     * key but F3 and F15, Clear and the PA keys included, shows the screen asking for an
     * account with no message and the account number empty, not '*'.
     */
    @Test
    void aKeyPostedWithNoSessionStartsTheProgramWithThatKey() {
        for (String key : List.of("ENTER", "F1", "F2", "F4", "F5", "F7", "F8", "F12", "F13", "F24", "CLEAR", "PA1", "PA2")) {
            WebClient client = browser();
            prompt().on(client, client.send("POST", VIEW, WebClient.encode(Map.of("key", key))));
        }
    }

    /**
     * F3 or F15 posted with no session and nothing else transfers to the main menu at once:
     * from COACTVWC, with the key, a blank user id, no account and no card. The menu is then
     * shown although nobody signed on, with no message.
     */
    @Test
    void f3PostedWithNoSessionTransfersToTheMainMenu() {
        for (String key : List.of("F3", "F15")) {
            WebClient client = browser();
            WebClient.Response answer = client.send("POST", VIEW, WebClient.encode(Map.of("key", key)));
            assertHandsToTheMenu(client, answer, "", key, Carried.NOTHING);
            assertMainMenu(client, answer);
        }
    }

    /**
     * A start with no session receives no field: an account number posted along with the key is
     * not looked up, the screen asks for an account with the field empty. The lookup needs a
     * page of this screen.
     */
    @Test
    void aStartWithNoSessionReceivesNoField() {
        WebClient client = browser();
        prompt().on(client, client.send("POST", VIEW,
                WebClient.encode(Map.of("ACCTSID", ACCOUNT_1.id(), "key", "ENTER"))));

        WebClient.Response page = prompt().on(client, client.get(VIEW + "?ACCTSID=" + ACCOUNT_1.id() + "&key=ENTER"));

        showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, page, ACCOUNT_2.id()));
    }

    /**
     * A signed-on user who opens the address directly arrives as from the menu: the screen
     * asking for an account, whatever the address carries and whatever account the screen showed
     * before; F3 from there leads to the main menu for that user.
     */
    @Test
    void aSignedOnUserWhoOpensTheAddressArrivesAsFromTheMenu() {
        WebClient client = browser();
        assertMainMenu(client, signOn(client, "USER0001"));

        WebClient.Response page = prompt().on(client, client.get(VIEW));
        prompt().on(client, client.get(VIEW + "?ACCTSID=" + ACCOUNT_1.id() + "&key=ENTER"));

        showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        page = prompt().on(client, client.get(VIEW));

        WebClient.Response exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "USER0001", "F3", Carried.NOTHING);
        assertMainMenu(client, exit);
    }

    /**
     * The address is not an administrators' route and the program checks no user type: an
     * administrator who opens it gets the screen, may look an account up, and F3 transfers to
     * the main menu, the program's only target, with the user id ADMIN001 and the numbers of the
     * account, as a regular user.
     */
    @Test
    void anAdministratorWhoOpensTheAddressGetsTheScreen() {
        WebClient client = browser();
        signOn(client, "ADMIN001");

        WebClient.Response page = prompt().on(client, client.get(VIEW));
        page = showing(ACCOUNT_3, CUSTOMER_3).on(client, lookUp(client, page, ACCOUNT_3.id()));

        assertHandsToTheMenu(client, press(client, page, "F3"), "ADMIN001", "F3", Carried.of(ACCOUNT_3, CUSTOMER_3, CARD_3));
    }

    /**
     * A post from a signed-on session that carries an account number but no page of this
     * screen is an arrival, not a lookup: the screen asks for an account. The same for a page
     * state that is not this application's.
     */
    @Test
    void aPostWithoutAPageOfThisScreenIsAnArrival() {
        WebClient client = browser();
        assertMainMenu(client, signOn(client, "USER0001"));

        prompt().on(client, client.send("POST", VIEW,
                WebClient.encode(Map.of("ACCTSID", ACCOUNT_1.id(), "key", "ENTER"))));
        prompt().on(client, client.send("POST", VIEW,
                WebClient.encode(Map.of("ACCTSID", ACCOUNT_1.id(), "key", "ENTER", "state", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"))));
    }

    // ------------------------------------------------------------------ the page carries the conversation

    /**
     * Two tabs in one session do not mix: with account 1 in one tab and account 2 in the other,
     * Enter with nothing touched in the first shows account 1 again, and F3 in each tab hands the
     * menu the account and the card of that tab.
     */
    @Test
    void twoTabsEachKeepTheirOwnAccount() {
        WebClient client = browser();
        WebClient.Response arrived = openAccountView(client);

        WebClient.Response tabA = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, arrived, ACCOUNT_1.id()));
        WebClient.Response tabB = showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, arrived, ACCOUNT_2.id()));

        tabA = showing(ACCOUNT_1, CUSTOMER_1).on(client, press(client, tabA, "ENTER"));

        assertHandsToTheMenu(client, press(client, tabA, "F3"), "USER0001", "F3", Carried.of(ACCOUNT_1, CUSTOMER_1, CARD_1));
        assertHandsToTheMenu(client, press(client, tabB, "F3"), "USER0001", "F3", Carried.of(ACCOUNT_2, CUSTOMER_2, CARD_2));
    }

    /**
     * F3 hands the menu the numbers the last key left: nothing before any lookup; the account
     * with the customer and the card of its cross-reference after an account was shown; no
     * account but that customer and card still after a refusal and after nothing was supplied;
     * the number entered, with the customer and card of the last cross-reference read, after a
     * number that was not found. A number typed but not entered is not handed over. Each time
     * the user id goes on as it arrived and the user is a regular user.
     */
    @Test
    void f3HandsTheMenuTheNumbersTheLastKeyLeft() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        assertHandsToTheMenu(client, press(client, page, "F3"), "USER0001", "F3", Carried.NOTHING);

        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        Carried ofAccount1 = Carried.of(ACCOUNT_1, CUSTOMER_1, CARD_1);
        assertHandsToTheMenu(client, press(client, page, "F3"), "USER0001", "F3", ofAccount1);
        assertHandsToTheMenu(client, answer(client, page, "F3", Map.of("ACCTSID", ACCOUNT_2.id())),
                "USER0001", "F3", ofAccount1);
        assertHandsToTheMenu(client, answer(client, page, "F3", Map.of("ACCTSID", "ABC")),
                "USER0001", "F3", ofAccount1);

        WebClient.Response refusal = refused("ABC").on(client, lookUp(client, page, "ABC"));
        assertHandsToTheMenu(client, press(client, refusal, "F3"), "USER0001", "F3", ofAccount1.withAccount(null));

        WebClient.Response notFound = prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT))
                .marked().on(client, lookUp(client, page, NO_SUCH_ACCOUNT));
        assertHandsToTheMenu(client, press(client, notFound, "F3"), "USER0001", "F3", ofAccount1.withAccount(NO_SUCH_ACCOUNT));

        WebClient.Response nothing = noInput().on(client, lookUp(client, page, ""));
        assertHandsToTheMenu(client, press(client, nothing, "F3"), "USER0001", "F3", ofAccount1.withAccount(null));
    }

    /**
     * F15 is F3: it transfers to the main menu with the same numbers, and the menu is shown
     * with no message. F3 after a refusal carries no message to the menu either.
     */
    @Test
    void f15TransfersToTheMainMenuAsF3Does() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        page = showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, page, ACCOUNT_2.id()));

        WebClient.Response exit = press(client, page, "F15");
        assertHandsToTheMenu(client, exit, "USER0001", "F15", Carried.of(ACCOUNT_2, CUSTOMER_2, CARD_2));
        WebClient.Response menu = assertMainMenu(client, exit);

        page = chooseAccountView(client, menu);
        page = refused("ABC").on(client, lookUp(client, page, "ABC"));
        assertMainMenu(client, press(client, page, "F3"));
    }

    /**
     * The numbers F3 handed to the menu come back with option 01 and are kept, though the
     * arrival shows none of them: after account 1 was shown and F3 led to the menu, option 01
     * shows the screen asking for an account, and F3 pressed at once hands the menu account 1
     * with its customer and its card again. They are kept through a second round as well, and
     * for a browser nobody signed on in. A lookup on the way replaces them.
     */
    @Test
    void theNumbersHandedToTheMenuComeBackAndAreHandedOnAgain() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        Carried ofAccount1 = Carried.of(ACCOUNT_1, CUSTOMER_1, CARD_1);

        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        WebClient.Response exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "USER0001", "F3", ofAccount1);

        page = chooseAccountView(client, assertMainMenu(client, exit));
        exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "USER0001", "F3", ofAccount1);

        page = chooseAccountView(client, assertMainMenu(client, exit));
        exit = press(client, page, "F15");
        assertHandsToTheMenu(client, exit, "USER0001", "F15", ofAccount1);

        page = chooseAccountView(client, assertMainMenu(client, exit));
        page = refused("ABC").on(client, lookUp(client, page, "ABC"));
        exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "USER0001", "F3", ofAccount1.withAccount(null));

        page = chooseAccountView(client, assertMainMenu(client, exit));
        page = showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, page, ACCOUNT_2.id()));
        assertHandsToTheMenu(client, press(client, page, "F3"), "USER0001", "F3", Carried.of(ACCOUNT_2, CUSTOMER_2, CARD_2));

        WebClient nobody = browser();
        page = prompt().on(nobody, nobody.get(VIEW));
        page = showing(ACCOUNT_3, CUSTOMER_3).on(nobody, lookUp(nobody, page, ACCOUNT_3.id()));
        exit = press(nobody, page, "F3");
        assertHandsToTheMenu(nobody, exit, "", "F3", Carried.of(ACCOUNT_3, CUSTOMER_3, CARD_3));
        page = chooseAccountView(nobody, assertMainMenu(nobody, exit));
        assertHandsToTheMenu(nobody, press(nobody, page, "F3"), "", "F3", Carried.of(ACCOUNT_3, CUSTOMER_3, CARD_3));
    }

    /**
     * F3 makes the user a regular user and leaves the user id as it arrived (SET
     * CDEMO-USRTYP-USER, 0000-MAIN 344). An administrator who opened the address is an
     * administrator until F3: the menu for administrators opens before, on the first display and
     * with an account shown. After F3 the main menu is shown, the menu for administrators no
     * longer opens, and the user id that goes on from the menu is still ADMIN001. A regular user
     * and a browser nobody signed on in are regular users after F3 as well.
     */
    @Test
    void f3MakesTheUserARegularUserAndKeepsTheUserId() {
        WebClient client = browser();
        signOn(client, "ADMIN001");
        WebClient.Response page = prompt().on(client, client.get(VIEW));
        assertEquals("COADM01C", followed(client, client.get(ADMIN_MENU)).program(), "an administrator before F3");
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        assertEquals("COADM01C", followed(client, client.get(ADMIN_MENU)).program(), "an administrator before F3");

        WebClient.Response exit = press(client, page, "F3");
        assertHandsToTheMenu(client, exit, "ADMIN001", "F3", Carried.of(ACCOUNT_1, CUSTOMER_1, CARD_1));
        WebClient.Response menu = assertMainMenu(client, exit);
        assertIsARegularUser(client, "on the main menu after F3");

        page = chooseAccountView(client, menu);
        assertHandsToTheMenu(client, press(client, page, "F15"), "ADMIN001", "F15", Carried.of(ACCOUNT_1, CUSTOMER_1, CARD_1));

        WebClient regular = browser();
        page = openAccountView(regular);
        exit = press(regular, page, "F3");
        assertHandsToTheMenu(regular, exit, "USER0001", "F3", Carried.NOTHING);
        assertMainMenu(regular, exit);
        assertIsARegularUser(regular, "on the main menu after F3");

        WebClient nobody = browser();
        exit = press(nobody, prompt().on(nobody, nobody.get(VIEW)), "F3");
        assertHandsToTheMenu(nobody, exit, "", "F3", Carried.NOTHING);
        assertMainMenu(nobody, exit);
        assertIsARegularUser(nobody, "on the main menu after F3");
    }

    /**
     * Nothing on this screen starts, changes or ends the session: the session of a signed-on
     * user is the same after lookups, refusals and F3, and still opens the main menu. A browser
     * with no session that only looks accounts up is not signed on by it: the menu's address
     * still sends it to the sign-on screen.
     */
    @Test
    void nothingOnTheScreenChangesTheSession() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        String session = session(client);
        assertNotNull(session, "the signed-on browser holds no session");

        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        page = refused("ABC").on(client, lookUp(client, page, "ABC"));
        page = noInput().on(client, lookUp(client, page, ""));
        assertEquals(session, session(client), "the session changed on the screen");

        WebClient.Response menu = assertMainMenu(client, press(client, page, "F3"));
        assertEquals(session, session(client), "F3 changed the session");
        chooseAccountView(client, menu);
        assertEquals(session, session(client), "the session changed on the way back");

        WebClient nobody = browser();
        WebClient.Response open = prompt().on(nobody, nobody.get(VIEW));
        showing(ACCOUNT_2, CUSTOMER_2).on(nobody, lookUp(nobody, open, ACCOUNT_2.id()));
        WebClient.Response refusedMenu = nobody.get(MENU);
        assertTrue(refusedMenu.isRedirect(), "the menu opens for a browser nobody signed on in");
        assertEquals(SIGN_ON, path(refusedMenu.location()));
    }

    // ------------------------------------------------------------------ what a post is taken from

    /**
     * Only the account number is taken from a post: changed values posted for the header, the
     * ten account fields, the eighteen customer fields, the information line and the message
     * line are ignored, on an account shown and on the first display; what is shown comes from
     * the files and the program, and no record changes.
     */
    @Test
    void onlyTheAccountNumberIsTakenFromAPost() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));

        Map<String, String> tampered = new LinkedHashMap<>();
        for (String field : PROTECTED_FIELDS) {
            tampered.put(field, "hello");
        }
        tampered.putAll(Map.of("ACURBAL", "+999,999,999.99", "ACSTTUS", "N", "ACSTSSN", "000-00-0000",
                "ACSFNAM", "Mallory", "ACSTNUM", "000000002", "PGMNAME", "COSGN00C", "TRNNAME", "CC00"));
        tampered.put("ACCTSID", ACCOUNT_1.id());
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, answer(client, page, "ENTER", tampered));

        tampered.put("ACCTSID", "");
        page = noInput().on(client, answer(client, page, "ENTER", tampered));

        tampered.put("ACCTSID", ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(client, answer(client, page, "ENTER", tampered));
    }

    // ------------------------------------------------------------------ every key

    /**
     * Every function key but F3 and F15 is a normal post and is answered as Enter: each shows
     * the account sent with it. A key the page has no button for, a key in another spelling
     * and a post with no key at all are neither Enter nor F3 to the program and are answered as
     * Enter too; there is no invalid-key message.
     */
    @Test
    void everyOtherKeyIsAnsweredAsEnter() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        for (int key = 1; key <= 24; key++) {
            if (key == 3 || key == 15) {
                continue;
            }
            boolean first = key % 2 == 1;
            page = showing(first ? ACCOUNT_1 : ACCOUNT_2, first ? CUSTOMER_1 : CUSTOMER_2)
                    .on(client, answer(client, page, "F" + key, Map.of("ACCTSID", first ? ACCOUNT_1.id() : ACCOUNT_2.id())));
        }
        for (String key : List.of("F99", "F0", "enter", "f3", "<script>", "")) {
            page = showing(ACCOUNT_3, CUSTOMER_3).on(client, answer(client, page, key, Map.of("ACCTSID", ACCOUNT_3.id())));
            page = refused("ABC").on(client, answer(client, page, key, Map.of("ACCTSID", "ABC")));
        }
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, answer(client, page, null, Map.of("ACCTSID", ACCOUNT_1.id())));
        noInput().on(client, answer(client, page, null, Map.of("ACCTSID", "")));
    }

    /**
     * Clear, PA1 and PA2 have no button and send no field of the screen: posted with the page's
     * state alone they are answered as an account number nobody supplied, 'No input received'
     * with '*', on the first display and on an account shown, whose details are gone.
     */
    @Test
    void clearAndThePaKeysAreAnsweredAsNothingSupplied() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            assertFalse(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "the page has a button for " + key);
            noInput().on(client, pressWithoutFields(client, page, key));

            WebClient.Response account = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
            noInput().on(client, pressWithoutFields(client, account, key));
        }
    }

    // ------------------------------------------------------------------ what the account number may hold

    /**
     * A missing account number is a field with nothing in it, and so is an empty one, on the
     * first display, on an account shown, after a refusal and after the '*': 'No input received'
     * with '*', marked, and no detail. This is the answer to a field emptied after the page
     * showed content in it.
     */
    @Test
    void anEmptiedOrMissingAccountNumberIsNoAccountNumber() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        Map<String, String> form = inputs(page);
        form.remove("ACCTSID");
        form.put("key", "ENTER");
        WebClient.Response nothing = noInput().on(client, client.send("POST", VIEW, WebClient.encode(form)));
        nothing = noInput().on(client, lookUp(client, nothing, ""));

        WebClient.Response account = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, nothing, ACCOUNT_1.id()));
        noInput().on(client, lookUp(client, account, ""));

        WebClient.Response refusal = refused("ABC").on(client, lookUp(client, account, "ABC"));
        noInput().on(client, lookUp(client, refusal, ""));

        for (String blanks : List.of(" ", "   ", "           ", "*", "*          ")) {
            noInput().on(client, lookUp(client, account, blanks));
        }
    }

    /**
     * A refused number is shown again exactly as it was received: blanks in front and inside
     * kept, small letters not put in upper case, a short number neither padded with zeros nor
     * moved to the right; and the same refusal comes again when the page is sent back untouched.
     */
    @Test
    void aRefusedNumberIsShownAgainAsReceived() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        for (String number : List.of(" 0000000001", "12345 67890", " 35", "abc", "ABCDEFGHIJK", "1", "35", "0000000001",
                "-1", "+1", "1.5", ".50", "$600", "1,000", "**", "*1", " *", "00000000000", "0", "A0000000001",
                "<b>1</b>", "\"1\"&'2'")) {
            WebClient.Response refusal = refused(number).on(client, lookUp(client, page, number));
            assertEquals(number, attribute(tag(refusal, "ACCTSID"), "value").stripTrailing(),
                    "'" + number + "' is not shown as received");
            refused(number).on(client, press(client, refusal, "ENTER"));
        }
    }

    /**
     * A value longer than the field is cut to its first eleven characters before the edit:
     * eleven digits followed by more show the account of the eleven; ten digits, a letter and
     * more are the refused eleven characters; nothing is cut in front.
     */
    @Test
    void aValueLongerThanTheFieldIsCutToElevenCharacters() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, "000000000019"));
        showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, "00000000001 "));
        showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, page, "00000000002" + "9".repeat(5000)));
        refused("0000000000A").on(client, lookUp(client, page, "0000000000A1"));
        refused(" 0000000000").on(client, lookUp(client, page, " 00000000001"));
    }

    /**
     * No input is answered with a server error: every key with every kind of text in every
     * field, sent as the answer to the first display with and without a signed-on user and to a
     * page with an account shown, gets a page of the application. Characters a terminal cannot
     * send are not digits: the number message. A repeated submit gets the same answer again.
     */
    @Test
    void noInputIsAnsweredWithAServerError() {
        HostileInput.assertEveryAnswerGetsAPage("COACTVWC", VIEW, HostileInput.anonymous(app.baseUrl(), VIEW));
        HostileInput.assertEveryAnswerGetsAPage("COACTVWC", VIEW,
                HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", VIEW));
        HostileInput.assertEveryAnswerGetsAPage("COACTVWC", VIEW, () -> {
            WebClient client = browser();
            WebClient.Response page = prompt().on(client, client.get(VIEW));
            return new HostileInput.Shown(client, showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id())));
        });

        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        for (String text : List.of("\u65e5\u672c\u8a9e", "\u00e9\u00fc\u00f1", "1\u00002", "\u0007", "\u20ac600", "\ud83d\ude00")) {
            WebClient.Response answer = followed(client, lookUp(client, page, text));
            assertEquals(200, answer.status(), "status for " + text);
            assertEquals("COACTVWC", answer.program());
            assertEquals(NOT_A_NUMBER, shown(answer, "ERRMSG"), "message for a value that holds no digit");
            assertEquals("", shown(answer, "ACSTNUM"), "a customer is shown");
        }
        WebClient.Response once = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        WebClient.Response twice = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        assertEquals(shown(once, "ACURBAL"), shown(twice, "ACURBAL"));
    }

    // ------------------------------------------------------------------ the page and its state

    /**
     * The page carries every field of map CACTVWA once and every literal of the map as text;
     * the account number is the one input, with a label a person can read; there is a button for
     * Enter and for F3; nothing is a password field and nothing is hidden.
     */
    @Test
    void thePageCarriesEveryFieldLiteralAndKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        MapConformance.assertPage("COACTVWC", page.body());

        String text = unescape(page.body().replaceAll("(?s)<head>.*?</head>", " ").replaceAll("<[^>]*>", " "))
                .replaceAll("\\s+", " ");
        for (String literal : List.of("Tran:", "Date:", "Prog:", "Time:", "View Account", "Account Number :",
                "Active Y/N:", "Opened:", "Credit Limit :", "Expiry:", "Cash credit Limit :", "Reissue:",
                "Current Balance :", "Current Cycle Credit:", "Account Group:", "Current Cycle Debit :",
                "Customer Details", "Customer id :", "SSN:", "Date of birth:", "FICO Score:", "First Name",
                "Middle Name:", "Last Name :", "Address:", "State", "Zip", "City", "Country", "Phone 1:",
                "Government Issued Id Ref :", "Phone 2:", "EFT Account Id:", "Primary Card Holder Y/N:", "F3=Exit")) {
            assertTrue(text.contains(literal), "the page lacks the map's text '" + literal + "'");
        }
        for (String key : List.of("ENTER", "F3")) {
            assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(page.body()).find(),
                    "no button for " + key);
        }
        String input = tag(page, "ACCTSID");
        Matcher label = Pattern.compile("<label\\b[^>]*for=\"" + attribute(input, "id") + "\"[^>]*>([^<]*)")
                .matcher(page.body());
        assertTrue(label.find(), "ACCTSID has no label");
        assertFalse(label.group(1).isBlank(), "ACCTSID has an empty label");
        assertFalse(label.group(1).contains("ACCTSID"), "ACCTSID is labeled with its map name");
        assertEquals(1, Pattern.compile("<input\\b(?![^>]*type=\"hidden\")[^>]*>").matcher(page.body()).results().count(),
                "the account number is the one input a person can type into");
    }

    /**
     * The account number is marked in error exactly when the original shows it red: not on the
     * first display, not with an account shown, not when only the customer is missing; marked
     * when nothing was supplied, when the number was refused, when it has no cross-reference and
     * when its account record is missing. Every message is an error, and the cursor is in the
     * account number on every page.
     */
    @Test
    void theAccountNumberIsMarkedExactlyWhenItIsInError() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        page = prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72))
                .on(client, lookUp(client, page, ACCOUNT_72.id()));
        page = noInput().on(client, lookUp(client, page, ""));
        page = refused("00000000000").on(client, lookUp(client, page, "00000000000"));
        page = prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).marked()
                .on(client, lookUp(client, page, NO_SUCH_ACCOUNT));
        page = prompt().number(ACCOUNT_WITHOUT_RECORD).account(ACCOUNT_NOT_READ).customer(CUSTOMER_70)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD)).marked()
                .on(client, lookUp(client, page, ACCOUNT_WITHOUT_RECORD));
        page = prompt().number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)).marked()
                .on(client, lookUp(client, page, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER));
        showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, page, ACCOUNT_2.id()));
    }

    /**
     * Amounts, the SSN, the ZIP, the phone numbers and text reach the page as the original
     * puts them on the screen: negative amounts with their sign, the tenth integer digit
     * dropped, the blanks of the picture kept, text in its own case with its marks.
     */
    @Test
    void amountsAndTextReachThePageAsTheScreenShowsThem() {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        page = showing(ACCOUNT_60, CUSTOMER_60).on(client, lookUp(client, page, ACCOUNT_60.id()));
        assertEquals("-        194.00", shown(page, "ACURBAL"));
        assertEquals("-           .01", shown(page, "ACRCYCR"));
        assertEquals("O'Neil", shown(page, "ACSLNAM"));
        assertEquals("c/o Mr. & Mrs. Smith", shown(page, "ACSADL2"));

        page = showing(ACCOUNT_61, CUSTOMER_61).on(client, lookUp(client, page, ACCOUNT_61.id()));
        assertEquals("+234,567,890.12", shown(page, "ACURBAL"));
        assertEquals("-999,999,999.99", shown(page, "ACRCYCR"));
        assertEquals("+           .00", shown(page, "ACSHLIM"));
    }

    // ------------------------------------------------------------------ file states

    /**
     * An account with two cards. A read through the alternate index of a key two
     * cross-references share answers DUPKEY, which the program has no arm for: 'File Error: READ
     * on CXACAIX   returned RESP 000000015 ,RESP2 000000140', the number marked, no detail, and
     * neither the account nor the customer is read. Accounts with one card are shown as before,
     * and F3 after the error hands the menu the number entered and neither customer nor card.
     */
    @Test
    void anAccountWithTwoCardsIsAFileErrorOfTheCrossReference() {
        writeRecords(data -> data.add(ScreenData.File.CCXREF,
                CoactvwcConversation.crossReference("4000000000000001", CUSTOMER_1.id(), ACCOUNT_1.id())));
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);

        WebClient.Response error = prompt().number(ACCOUNT_1.id())
                .message("File Error: READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140").marked()
                .on(client, lookUp(client, page, ACCOUNT_1.id()));
        assertHandsToTheMenu(client, press(client, error, "F3"), "USER0001", "F3", new Carried(ACCOUNT_1.id(), null, null));

        error = prompt().number(ACCOUNT_1.id())
                .message("File Error: READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140").marked()
                .on(client, press(client, error, "ENTER"));
        showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, error, ACCOUNT_2.id()));
    }

    /**
     * The cross-reference file is not there to be opened: 'File Error: READ     on CXACAIX
     * returned RESP 000000019 ,RESP2 000000060', the responses of a file that is not open; the
     * number marked, no detail, no other file read, and no file made.
     */
    @Test
    void aCrossReferenceFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws IOException {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        remove(ScreenData.File.CCXREF);

        WebClient.Response error = prompt().number(ACCOUNT_1.id())
                .message("File Error: READ     on CXACAIX   returned RESP 000000019 ,RESP2 000000060").marked()
                .on(client, lookUp(client, page, ACCOUNT_1.id()));
        prompt().number(ACCOUNT_1.id())
                .message("File Error: READ     on CXACAIX   returned RESP 000000019 ,RESP2 000000060").marked()
                .on(client, press(client, error, "ENTER"));
        assertFalse(Files.exists(ScreenData.File.CCXREF.in(dir)), "a cross-reference file was made");
        refused("ABC").on(client, lookUp(client, error, "ABC"));
    }

    /**
     * The account file is not there to be opened: 'File Error: READ     on ACCTDAT   returned
     * RESP 000000019 ,RESP2 000000060' and the number marked; the customer is still read and
     * shown, with the account fields of a record that was not read; for a customer that is not
     * on file the file error stays and nothing is shown.
     */
    @Test
    void anAccountFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws IOException {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        remove(ScreenData.File.ACCTDAT);

        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_NOT_READ).customer(CUSTOMER_1)
                .message("File Error: READ     on ACCTDAT   returned RESP 000000019 ,RESP2 000000060").marked()
                .on(client, lookUp(client, page, ACCOUNT_1.id()));
        prompt().number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)
                .message("File Error: READ     on ACCTDAT   returned RESP 000000019 ,RESP2 000000060").marked()
                .on(client, lookUp(client, page, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER));
        assertFalse(Files.exists(ScreenData.File.ACCTDAT.in(dir)), "an account file was made");
    }

    /**
     * The customer file is not there to be opened: 'File Error: READ     on CUSTDAT   returned
     * RESP 000000019 ,RESP2 000000060'. With the account found its ten fields are shown and the
     * number is not marked; with the account record missing as well, the file error replaces the
     * account's message, the number is marked and nothing is shown.
     */
    @Test
    void aCustomerFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws IOException {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        remove(ScreenData.File.CUSTDAT);

        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_1)
                .message("File Error: READ     on CUSTDAT   returned RESP 000000019 ,RESP2 000000060")
                .on(client, lookUp(client, page, ACCOUNT_1.id()));
        prompt().number(ACCOUNT_WITHOUT_RECORD)
                .message("File Error: READ     on CUSTDAT   returned RESP 000000019 ,RESP2 000000060").marked()
                .on(client, lookUp(client, page, ACCOUNT_WITHOUT_RECORD));
        assertFalse(Files.exists(ScreenData.File.CUSTDAT.in(dir)), "a customer file was made");
    }

    /**
     * A record that vanished between two requests is the not-found answer of its file on the
     * next Enter with nothing touched, and a record that changed shows its new state; no answer
     * is an error page.
     */
    @Test
    void aRecordThatVanishedBetweenTwoRequestsIsNotFound() throws Exception {
        WebClient client = browser();
        WebClient.Response page = openAccountView(client);
        page = showing(ACCOUNT_1, CUSTOMER_1).on(client, lookUp(client, page, ACCOUNT_1.id()));
        recordsOnFile = null;

        Account changed = ACCOUNT_1.withStatus("N").withBalance("-50.25", "-         50.25");
        try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.readAt(ACCOUNT_1.id().getBytes(StandardCharsets.ISO_8859_1));
            accounts.rewrite(changed.record());
        }
        page = showing(changed, CUSTOMER_1).on(client, press(client, page, "ENTER"));

        try (VsamSqliteFile customers = new VsamSqliteFile(ScreenData.File.CUSTDAT.in(dir).toString())) {
            customers.openIO("CUSTDAT");
            customers.readAt(CUSTOMER_1.id().getBytes(StandardCharsets.ISO_8859_1));
            customers.delete(CUSTOMER_1.id().getBytes(StandardCharsets.ISO_8859_1));
        }
        page = prompt().number(ACCOUNT_1.id()).account(changed).message(notInCustomerMaster(CUSTOMER_1.id()))
                .on(client, press(client, page, "ENTER"));

        try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.readAt(ACCOUNT_1.id().getBytes(StandardCharsets.ISO_8859_1));
            accounts.delete(ACCOUNT_1.id().getBytes(StandardCharsets.ISO_8859_1));
        }
        page = prompt().number(ACCOUNT_1.id()).message(notInAccountMaster(ACCOUNT_1.id())).marked()
                .on(client, press(client, page, "ENTER"));

        try (VsamSqliteFile crossReferences = new VsamSqliteFile(ScreenData.File.CCXREF.in(dir).toString())) {
            crossReferences.openIO("CCXREF");
            crossReferences.readAt(CARD_1.getBytes(StandardCharsets.ISO_8859_1));
            crossReferences.delete(CARD_1.getBytes(StandardCharsets.ISO_8859_1));
        }
        prompt().number(ACCOUNT_1.id()).message(notInCrossReference(ACCOUNT_1.id())).marked()
                .on(client, press(client, page, "ENTER"));
    }

    /**
     * ABEND-ROUTINE. An account record whose amount is no number ends the task in a program
     * check when 1200-SETUP-SCREEN-VARS moves the amount to its edited field (475-485), and the
     * routine named by HANDLE ABEND takes over: it sends the 134 characters of ABEND-DATA as
     * plain terminal data, of which only ABEND-CULPRIT holds anything, 'COACTVWC' in the fifth
     * to twelfth position (the abend code before it, the reason and the message behind it are
     * blank: 918-922, CSMSG02Y), and abends the task with code 9999. No map is sent and no
     * transaction is named for the next key: the answer is a page that is not a screen, showing
     * exactly those 134 characters, every blank of them, in an element that keeps blanks as they
     * are, and nothing to send back. Nothing is written and nobody is signed off; the browser can
     * open the screen anew and look another account up. Tried with each of the five amounts,
     * each made of twelve asterisks.
     */
    @Test
    void anAmountThatIsNoNumberEndsTheTaskInTheAbendRoutine() throws Exception {
        int[] amountsAt = {12, 24, 36, 78, 90};
        for (int at : amountsAt) {
            writeRecords(data -> {});
            recordsOnFile = null;
            byte[] damaged = ACCOUNT_1.record();
            System.arraycopy("************".getBytes(StandardCharsets.ISO_8859_1), 0, damaged, at, 12);
            try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
                accounts.openIO("ACCTDAT");
                accounts.readAt(ACCOUNT_1.id().getBytes(StandardCharsets.ISO_8859_1));
                accounts.rewrite(damaged);
            }
            Map<String, Map<String, String>> before = DataDump.of(dir);
            String amount = "the amount at position " + (at + 1) + " of the record";
            WebClient client = browser();
            WebClient.Response page = openAccountView(client);
            String session = session(client);

            WebClient.Response answer = followed(client, lookUp(client, page, ACCOUNT_1.id()));

            assertEquals(200, answer.status(), amount);
            assertNull(answer.program(), amount + ": a screen is shown");
            assertFalse(answer.body().contains("data-field="), amount + ": the page has fields of a map");
            Matcher text = Pattern.compile("<(\\w+)\\b[^>]*\\sdata-plain-text[^>]*>([^<]*)<").matcher(answer.body());
            assertTrue(text.find(), amount + ": the page shows no plain text");
            assertEquals(134, ABEND_DATA.length());
            assertEquals(ABEND_DATA, unescape(text.group(2)), amount + ": the 134 characters of ABEND-DATA");
            assertEquals("pre", text.group(1).toLowerCase(), amount + ": the text is not in an element that keeps its blanks");
            assertFalse(text.find(), amount + ": the page shows more than one plain text");
            assertFalse(inputs(answer).containsKey("state"), amount + ": the page can be sent back");
            assertEquals(before, DataDump.of(dir), amount + ": a record changed");
            assertEquals(session, session(client), amount + ": the session changed");

            assertMainMenu(client, client.get(MENU));
            WebClient.Response again = prompt().on(client, client.get(VIEW));
            showing(ACCOUNT_2, CUSTOMER_2).on(client, lookUp(client, again, ACCOUNT_2.id()));
            assertEquals(before, DataDump.of(dir), amount + ": a record changed");
        }
    }
}
