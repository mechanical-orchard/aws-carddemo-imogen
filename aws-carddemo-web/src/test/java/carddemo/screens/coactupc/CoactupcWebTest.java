package carddemo.screens.coactupc;

import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_1;
import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_1_SHOWN;
import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_2;
import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_60;
import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_80;
import static carddemo.screens.coactupc.CoactupcConversation.ACCOUNT_81;
import static carddemo.screens.coactupc.CoactupcConversation.CARD_1;
import static carddemo.screens.coactupc.CoactupcConversation.CHANGED_BY_SOMEONE_ELSE;
import static carddemo.screens.coactupc.CoactupcConversation.COMMITTED;
import static carddemo.screens.coactupc.CoactupcConversation.CUSTOMER_1;
import static carddemo.screens.coactupc.CoactupcConversation.CUSTOMER_2;
import static carddemo.screens.coactupc.CoactupcConversation.CUSTOMER_60;
import static carddemo.screens.coactupc.CoactupcConversation.CUSTOMER_80;
import static carddemo.screens.coactupc.CoactupcConversation.CUSTOMER_81;
import static carddemo.screens.coactupc.CoactupcConversation.DETAIL_FIELDS;
import static carddemo.screens.coactupc.CoactupcConversation.FILLED_FROM_THE_RIGHT;
import static carddemo.screens.coactupc.CoactupcConversation.NEVER_OPEN;
import static carddemo.screens.coactupc.CoactupcConversation.NOTHING;
import static carddemo.screens.coactupc.CoactupcConversation.NOT_A_NUMBER;
import static carddemo.screens.coactupc.CoactupcConversation.NO_CHANGE;
import static carddemo.screens.coactupc.CoactupcConversation.NO_INPUT;
import static carddemo.screens.coactupc.CoactupcConversation.NO_MESSAGE;
import static carddemo.screens.coactupc.CoactupcConversation.number;
import static carddemo.screens.coactupc.CoactupcConversation.showing;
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
import carddemo.screens.coactupc.CoactupcConversation.Page;
import carddemo.screens.coactupc.CoactupcConversation.Shown;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.yaml.snakeyaml.Yaml;

/**
 * What Account Update (COACTUPC) must do where it is held to the program's source
 * and where a web page can do what a terminal cannot: the save and the two records it rewrites,
 * the answer 'No change detected ...', fields the map fills with zeros when they are sent
 * short, a date of birth that is not in the past, a field emptied after the page showed content
 * in it, an account with two cards, the response numbers of a file that cannot be opened, the
 * program's abend text, requests without a session, two pages in one session, values sent for
 * protected fields, the cursor and the marking of refused fields. Expected texts, states and
 * record bytes are those of the COBOL program, of map CACTUPA and of the record layouts CVACT01Y
 * and CVCUS01Y.
 */
class CoactupcWebTest {

    private static final String FORM = ScreenCatalog.get().url("COACTUPC");
    private static final String MENU = ScreenCatalog.get().url("COMEN01C");
    private static final String SIGN_ON = ScreenCatalog.get().url("COSGN00C");
    private static final String ADMIN_MENU = ScreenCatalog.get().url("COADM01C");
    private static final String ACCOUNT_VIEW = ScreenCatalog.get().url("COACTVWC");

    private static final Shown IMMANUELLE = ACCOUNT_1_SHOWN.with("ACSFNAM", "IMMANUELLE");

    /** The 134 characters of ABEND-DATA as ABEND-ROUTINE sends them: four blanks, the program, 122 blanks. */
    private static final String ABEND_DATA = "    " + "COACTUPC" + " ".repeat(50) + " ".repeat(72);

    private static Path dir;
    private static WebApp app;

    /** Every record of every data file as the fixture wrote it, before the test sent anything. */
    private static Map<String, Map<String, String>> recordsOnFile;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "coactupc-web-" + ProcessHandle.current().pid()).toAbsolutePath());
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

    private static void writeRecords() {
        for (ScreenData.File file : List.of(ScreenData.File.ACCTDAT, ScreenData.File.CUSTDAT)) {
            file.in(dir).toFile().setWritable(true);
        }
        ScreenData data = new ScreenData(dir);
        CoactupcConversation.users(data);
        CoactupcConversation.records(data);
        data.write();
        recordsOnFile = DataDump.of(dir);
    }

    // ------------------------------------------------------------------ the records

    private static String hex(String key) {
        return HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** A record as it is on file now, one character for each byte. */
    private static String record(String file, String key) {
        String record = DataDump.of(dir).get(file).get(hex(key));
        assertNotNull(record, "no record " + key + " on " + file);
        return new String(HexFormat.of().parseHex(record), StandardCharsets.ISO_8859_1);
    }

    private static String pad(String text, int length) {
        return (text + " ".repeat(length)).substring(0, length);
    }

    private static String nul(int length) {
        return "\0".repeat(length);
    }

    /** Asserts that no record of any data file has changed since the fixture wrote them. */
    private static void assertNothingWritten(String when) {
        assertEquals(recordsOnFile, DataDump.of(dir), "a data file changed " + when);
    }

    /**
     * Asserts that only the account and the customer named were written: every other record of
     * every file is as the fixture wrote it.
     */
    private static void assertOnlyWritten(String account, String customer) {
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        Map<String, Map<String, String>> now = new LinkedHashMap<>();
        recordsOnFile.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        DataDump.of(dir).forEach((file, records) -> now.put(file, new LinkedHashMap<>(records)));
        for (Map<String, Map<String, String>> files : List.of(expected, now)) {
            files.get("ACCTDAT").remove(hex(account));
            files.get("CUSTDAT").remove(hex(customer));
        }
        assertEquals(expected, now, "records other than account " + account + " and customer " + customer);
    }

    // ------------------------------------------------------------------ what a page shows

    private static WebClient browser() {
        return new WebClient(app.baseUrl());
    }

    private static WebClient browser(WebApp other) {
        return new WebClient(other.baseUrl());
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

    private static boolean canBeTypedInto(String tag) {
        return isInput(tag) && !has(tag, "readonly") && !has(tag, "disabled");
    }

    private static String unescape(String text) {
        return text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
                .replace("&amp;", "&");
    }

    /**
     * What the element of a field holds, character for character from its first position: a blank
     * in front of the text is part of it, the blanks behind it are not.
     */
    private static String exactly(WebClient.Response page, String field) {
        String element = tag(page, field);
        if (isInput(element)) {
            String value = attribute(element, "value");
            return value == null ? "" : value.stripTrailing();
        }
        Matcher text = Pattern.compile(Pattern.quote(element) + "([^<]*)").matcher(page.body());
        assertTrue(text.find(), "the element of " + field + " has no text");
        return unescape(text.group(1)).strip();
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

    /** The inputs of a page that are not fields of the map: what the page carries for the server. */
    private static Map<String, String> carried(WebClient.Response page) {
        Map<String, String> carried = inputs(page);
        carried.keySet().removeIf(name -> name.equals("ACCTSID") || DETAIL_FIELDS.contains(name) || name.equals("key"));
        return carried;
    }

    private static String path(String location) {
        String path = location.startsWith("http") ? URI.create(location).getRawPath() : location;
        int query = path.indexOf('?');
        return query < 0 ? path : path.substring(0, query);
    }

    /** Follows an answer the way a browser does. */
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
     * Asserts one page of the screen as a whole and returns it: what each of the 43 input fields
     * holds from its first position, which of them can be typed into, the information line, the
     * message line with its kind, and the two legends, which carry the attribute hidden while the
     * original keeps them dark.
     */
    private static WebClient.Response page(WebClient client, WebClient.Response answer, Page page, Shown fields,
            String message) {
        WebClient.Response shown = followed(client, answer);
        assertEquals(200, shown.status(), "status");
        assertEquals("COACTUPC", shown.program(), "PGMNAME");
        assertEquals("CAUP", exactly(shown, "TRNNAME"), "TRNNAME");
        assertEquals(fields.of("ACCTSID"), exactly(shown, "ACCTSID"), "ACCTSID");
        assertEquals(page.numberOpen, canBeTypedInto(tag(shown, "ACCTSID")), "ACCTSID can be typed into");
        for (String field : DETAIL_FIELDS) {
            assertEquals(fields.of(field), exactly(shown, field), field);
            assertEquals(page.detailsOpen && !NEVER_OPEN.contains(field), canBeTypedInto(tag(shown, field)),
                    field + " can be typed into");
            assertFalse("password".equals(attribute(tag(shown, field), "type")), field + " is a password field");
        }
        assertEquals(page.info, exactly(shown, "INFOMSG"), "INFOMSG");
        assertFalse(has(tag(shown, "INFOMSG"), "hidden"), "INFOMSG is hidden");
        assertEquals(message, exactly(shown, "ERRMSG"), "ERRMSG");
        if (!message.isEmpty()) {
            assertEquals("error", attribute(tag(shown, "ERRMSG"), "data-message-kind"), "kind of the message");
        }
        assertEquals("ENTER=Process F3=Exit", exactly(shown, "FKEYS"), "FKEYS");
        assertEquals(page.f5.isEmpty(), has(tag(shown, "FKEY05"), "hidden"), "FKEY05 is hidden");
        assertEquals(page.f12.isEmpty(), has(tag(shown, "FKEY12"), "hidden"), "FKEY12 is hidden");
        return shown;
    }

    /** The field of a page that carries autofocus, or the empty string when none does. */
    private static String focus(WebClient.Response page) {
        Matcher m = Pattern.compile("<\\w+\\b[^>]*\\sautofocus(?=[\\s=>/])[^>]*>").matcher(page.body());
        String field = m.find() ? attribute(m.group(), "data-field") : "";
        assertFalse(m.find(), "more than one field carries autofocus");
        return field;
    }

    private static boolean markedInError(WebClient.Response page, String field) {
        return "true".equals(attribute(tag(page, field), "aria-invalid"));
    }

    // ------------------------------------------------------------------ the conversation

    /**
     * Sends a page back as a browser does: every input as the page shows it, what was typed over
     * it (field, value, field, value) and the key. The answer is returned as it comes.
     */
    private static WebClient.Response answer(WebClient client, WebClient.Response page, String key, String... typed) {
        Map<String, String> form = inputs(page);
        for (int i = 0; i < typed.length; i += 2) {
            form.put(typed[i], typed[i + 1]);
        }
        form.put("key", key);
        return client.send("POST", FORM, WebClient.encode(form));
    }

    /** Sends a key as a terminal sends Clear, PA1 and PA2: the key and what the page carries for the server, no field of the screen. */
    private static WebClient.Response keyAlone(WebClient client, WebClient.Response page, String key) {
        Map<String, String> form = carried(page);
        form.put("key", key);
        return client.send("POST", FORM, WebClient.encode(form));
    }

    /** Opens the screen with no session, as a start with nothing carried over, and asserts its first page. */
    private static WebClient.Response open(WebClient client) {
        return page(client, client.get(FORM), Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Opens the screen and fetches account 1, which is shown with no message. */
    private static WebClient.Response openAccount1(WebClient client) {
        return page(client, answer(client, open(client), "ENTER", "ACCTSID", ACCOUNT_1.id), Page.SHOWN,
                ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /** Signs a user on; every user of the fixture has the password PASSWORD. */
    private static void signOn(WebClient client, String userId) {
        WebClient.Response page = client.get(SIGN_ON);
        Map<String, String> form = inputs(page);
        form.put("USERID", userId);
        form.put("PASSWD", "PASSWORD");
        form.put("key", "ENTER");
        WebClient.Response answer = client.send("POST", SIGN_ON, WebClient.encode(form));
        assertTrue(answer.isRedirect(), "the sign-on of " + userId + " did not transfer");
    }

    /** What the running application sealed, read back with the application's own seal. */
    private static String unsealed(String sealed) {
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
     * (0000-MAIN 927-959): the address of the main menu and COMEN01C as the target; the user id as
     * it arrived; COACTUPC as the program handing over; the key of the task; the account number,
     * the customer id and the card number the area holds at that moment (null for one that is
     * zero); no selection and no position of a list. The context is that of an arrival (SET
     * CDEMO-PGM-ENTER, 948): the menu the transfer leads to shows its first page, nothing chosen
     * and no message. The user type is forced to 'U' (947): it belongs to the session, so after
     * the transfer the browser is a regular user's, whoever it was before, and the menu for
     * administrators sends it to the main menu. The names of the customer and the status of the
     * account, which the area holds too, are read by no program and are no part of a transfer.
     */
    @SuppressWarnings("unchecked")
    private static void assertHandsToTheMenu(WebClient client, WebClient.Response answer, String userId,
            String account, String customer, String card) {
        assertTrue(answer.isRedirect(), "no transfer to the main menu (status " + answer.status() + ")");
        assertEquals(MENU, path(answer.location()), "address of the main menu");
        String parameter = "?" + Navigation.PARAMETER + "=";
        int at = answer.location().indexOf(parameter);
        assertTrue(at > 0, "the transfer carries no hand-over: " + answer.location());
        Map<String, Object> sent =
                (Map<String, Object>) new Yaml().load(unsealed(answer.location().substring(at + parameter.length())));
        assertEquals("COMEN01C", sent.get("to"), "target program");
        assertEquals(userId, sent.get("user"), "user id handed on");
        Map<String, Object> handover = (Map<String, Object>) sent.get("handover");
        assertEquals("COACTUPC", handover.get("fromProgram"), "program handing over");
        assertEquals("F3", handover.get("key"), "key of the task");
        assertCarried("account", account, handover.get("accountId"));
        assertCarried("customer", customer, handover.get("customerId"));
        assertCarried("card", card, handover.get("cardNumber"));
        assertEquals("", handover.get("selected"), "no selection is handed over");
        assertNull(handover.get("position"), "no position of a list is handed over");

        WebClient.Response menu = followed(client, answer);
        assertEquals(200, menu.status(), "status of the main menu");
        assertEquals("COMEN01C", menu.program(), "the main menu is shown");
        assertEquals("", exactly(menu, "OPTION"), "OPTION of the main menu");
        assertEquals("", exactly(menu, "ERRMSG"), "ERRMSG of the main menu");
        WebClient.Response refused = client.get(ADMIN_MENU);
        assertTrue(refused.isRedirect(), "the menu for administrators opens (status " + refused.status() + ")");
        assertEquals(MENU, path(refused.location()), "the browser is not sent to the main menu as a regular user is");
    }

    /** Sends a page of another screen back to that screen's address, as {@link #answer} does for this one. */
    private static WebClient.Response answerOn(WebClient client, String address, WebClient.Response page, String key,
            String... typed) {
        Map<String, String> form = inputs(page);
        for (int i = 0; i < typed.length; i += 2) {
            form.put(typed[i], typed[i + 1]);
        }
        form.put("key", key);
        return client.send("POST", address, WebClient.encode(form));
    }

    /**
     * Brings account 1 to the page that asks for F5 with the first name changed, and presses F5:
     * the page of the save, 'Changes committed to database'.
     */
    private static WebClient.Response saveAChange(WebClient client) {
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSFNAM",
                "IMMANUELLE"), Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        return page(client, answer(client, asked, "F5"), Page.SAVED, IMMANUELLE, NO_MESSAGE);
    }

    /**
     * Brings account 1 to the page that asks for F5, deletes its account record and presses F5:
     * the page of the save that failed, 'Could not lock account record for update'.
     */
    private static WebClient.Response failASave(WebClient client) throws Exception {
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSFNAM",
                "IMMANUELLE"), Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        CoactupcConversation.deleteAccount(dir, ACCOUNT_1.id);
        return page(client, answer(client, asked, "F5"), Page.FAILED, IMMANUELLE,
                "Could not lock account record for update");
    }

    /** As {@link #page}, with the date and the time the header shows. */
    private static WebClient.Response pageAt(WebClient client, WebClient.Response answer, String date, String time,
            Page page, Shown fields, String message) {
        WebClient.Response shown = page(client, answer, page, fields, message);
        assertEquals(date, exactly(shown, "CURDATE"), "CURDATE");
        assertEquals(time, exactly(shown, "CURTIME"), "CURTIME");
        return shown;
    }

    // ------------------------------------------------------------------ the save

    /**
     * F5 on validated changes rewrites the account record and the customer record, each with its
     * own image, and answers 'Changes committed to database' with no message, every field
     * protected and both legends dark. With the status N, a credit limit of 2500, a balance of
     * -500, the expiry year 2030, the first name IMMANUELLE, a FICO score of 750, the area code
     * 646 and the zip 10001: the first 112 bytes of the account record are number, status, the
     * three amounts with the sign in the last byte, the three dates as year-month-day, the two
     * cycle totals and the group in the positions the file's layout calls the zip; the first 332
     * bytes of the customer record are every field of the screen in the layout of CVCUS01Y, the
     * zip as five characters and five spaces, each phone as '(aaa)bbb-cccc' and two spaces. The
     * bytes behind them in both records come from storage the program never sets and are not
     * compared. No other record of any file is written.
     */
    @Test
    void f5RewritesTheAccountAndTheCustomerEachWithItsOwnImage() {
        WebClient client = browser();
        String[] typed = {"ACSTTUS", "N", "ACRDLIM", "2500", "ACURBAL", "-500", "EXPYEAR", "2030", "ACSFNAM",
            "IMMANUELLE", "ACSTFCO", "750", "ACSPH2A", "646", "ACSZIPC", "10001"};
        Shown validated = ACCOUNT_1_SHOWN.with(typed).with("ACRDLIM", "+      2,500.00", "ACURBAL",
                "-        500.00");
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", typed), Page.VALIDATED,
                validated, NO_MESSAGE);
        assertNothingWritten("before F5");

        WebClient.Response saved = page(client, answer(client, asked, "F5"), Page.SAVED, validated, NO_MESSAGE);

        assertEquals(COMMITTED, exactly(saved, "INFOMSG"), "INFOMSG");
        assertEquals("00000000001" + "N" + "00000005000}" + "00000025000{" + "00000010200{" + "2014-11-20"
                + "2030-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GRP0000001",
                record("ACCTDAT", ACCOUNT_1.id).substring(0, 112), "account record, bytes 0 to 111");
        assertEquals("000000001" + pad("IMMANUELLE", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Altenwerthshire", 50) + "NY" + "USA"
                + "10001     " + "(908)119-8310  " + "(646)693-8684  " + "020973888" + "00000000000049368437"
                + "1961-06-08" + "0053581756" + "Y" + "750",
                record("CUSTDAT", CUSTOMER_1.id).substring(0, 332), "customer record, bytes 0 to 331");
        assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
    }

    /**
     * The five amounts are written as twelve digits with two decimals and the sign in the last
     * byte, in the form of the mainframe: 2500.00 is '00000025000{', 1.99 (typed 1.999)
     * '00000000019I', -500.00 '00000005000}', -1.00 '00000000010}' and zero '00000000000{'. An
     * amount typed with ten digits before the point is saved as the screen showed it, without its
     * first digit.
     */
    @Test
    void theAmountsAreStoredWithTheirSignInTheLastByte() {
        WebClient client = browser();
        WebClient.Response asked = page(client,
                answer(client, openAccount1(client), "ENTER", "ACRDLIM", "2500", "ACSHLIM", "1.999", "ACURBAL", "-500",
                        "ACRCYCR", "-1", "ACRCYDB", "0"),
                Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACRDLIM", "+      2,500.00", "ACSHLIM", "+          1.99",
                        "ACURBAL", "-        500.00", "ACRCYCR", "-          1.00", "ACRCYDB", "+           .00"),
                NO_MESSAGE);
        followed(client, answer(client, asked, "F5"));
        String account = record("ACCTDAT", ACCOUNT_1.id);
        assertEquals("00000005000}", account.substring(12, 24), "current balance");
        assertEquals("00000025000{", account.substring(24, 36), "credit limit");
        assertEquals("00000000019I", account.substring(36, 48), "cash credit limit");
        assertEquals("00000000010}", account.substring(78, 90), "current cycle credit");
        assertEquals("00000000000{", account.substring(90, 102), "current cycle debit");

        WebClient other = browser();
        Shown account60 = showing(ACCOUNT_60, CUSTOMER_60);
        WebClient.Response shown = page(other, answer(other, open(other), "ENTER", "ACCTSID", ACCOUNT_60.id),
                Page.SHOWN, account60, NO_MESSAGE);
        WebClient.Response large = page(other, answer(other, shown, "ENTER", "ACRDLIM", "1234567890.12"),
                Page.VALIDATED, account60.with("ACRDLIM", "+234,567,890.12"), NO_MESSAGE);
        followed(other, answer(other, large, "F5"));
        String saved = record("ACCTDAT", ACCOUNT_60.id);
        assertEquals("02345678901B", saved.substring(24, 36), "credit limit of ten digits typed");
        assertEquals("00000001940}", saved.substring(12, 24), "negative balance written back");
        assertEquals("00000000000J", saved.substring(78, 90), "cycle credit of -0.01 written back");
    }

    /**
     * A field the screen does not ask for, saved empty, is stored as NUL characters, not spaces:
     * the middle name 25, address line 2 50, the government id 20, the group 10 (in the positions
     * of the zip of the account record), and an empty phone as '(', three NUL, ')', three NUL,
     * '-', four NUL and two spaces.
     */
    @Test
    void aFieldSavedEmptyIsStoredAsNulCharacters() {
        WebClient client = browser();
        String[] emptied = {"ACSMNAM", "", "ACSADL2", "", "ACSGOVT", "", "AADDGRP", "", "ACSPH1A", "", "ACSPH1B", "",
            "ACSPH1C", "", "ACSPH2A", "", "ACSPH2B", "", "ACSPH2C", ""};
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", emptied),
                Page.VALIDATED, ACCOUNT_1_SHOWN.with(emptied), NO_MESSAGE);

        page(client, answer(client, asked, "F5"), Page.SAVED, ACCOUNT_1_SHOWN.with(emptied), NO_MESSAGE);

        String customer = record("CUSTDAT", CUSTOMER_1.id);
        assertEquals(nul(25), customer.substring(34, 59), "middle name");
        assertEquals(nul(50), customer.substring(134, 184), "address line 2");
        String noPhone = "(" + nul(3) + ")" + nul(3) + "-" + nul(4) + "  ";
        assertEquals(noPhone, customer.substring(249, 264), "phone 1");
        assertEquals(noPhone, customer.substring(264, 279), "phone 2");
        assertEquals(nul(20), customer.substring(288, 308), "government id");
        assertEquals(pad("Immanuel", 25), customer.substring(9, 34), "first name, not touched");
        assertEquals(nul(10), record("ACCTDAT", ACCOUNT_1.id).substring(102, 112), "group, bytes 102 to 111");
    }

    /**
     * Names and address lines are stored as they were received, in the case typed: 'Mary Ann', 'de
     * la Cruz' and '99 #7 Main St. / apt-2' are on file as typed, and a name that was not touched
     * is written back as it was.
     */
    @Test
    void textIsStoredInTheCaseItWasTyped() {
        WebClient client = browser();
        String[] typed = {"ACSFNAM", "Mary Ann", "ACSLNAM", "de la Cruz", "ACSADL1", "99 #7 Main St. / apt-2",
            "ACSCITY", "West Bernita"};
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", typed), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with(typed), NO_MESSAGE);

        page(client, answer(client, asked, "F5"), Page.SAVED, ACCOUNT_1_SHOWN.with(typed), NO_MESSAGE);

        String customer = record("CUSTDAT", CUSTOMER_1.id);
        assertEquals(pad("Mary Ann", 25) + pad("Madeline", 25) + pad("de la Cruz", 25)
                + pad("99 #7 Main St. / apt-2", 50) + pad("Apt. 802", 50) + pad("West Bernita", 50),
                customer.substring(9, 234), "names and address lines");
    }

    /**
     * A month or a day typed as one digit is filled with a zero on the left by the map before the
     * program sees it, passes the edits, and the date is stored as year-month-day: 2020, 2 and 29
     * for the three dates of the account give '2020-02-29', 1999, 2 and 9 for the date of birth
     * '1999-02-09'.
     */
    @Test
    void aMonthOrADayOfOneDigitIsFilledWithAZeroAndStored() {
        WebClient client = browser();
        String[] typed = {"OPNYEAR", "2020", "OPNMON", "2", "OPNDAY", "29", "EXPYEAR", "2020", "EXPMON", "2",
            "EXPDAY", "29", "RISYEAR", "2020", "RISMON", "2", "RISDAY", "29", "DOBYEAR", "1999", "DOBMON", "2",
            "DOBDAY", "9"};
        Shown validated = ACCOUNT_1_SHOWN.with(typed).with("OPNMON", "02", "EXPMON", "02", "RISMON", "02", "DOBMON",
                "02", "DOBDAY", "09");
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", typed), Page.VALIDATED,
                validated, NO_MESSAGE);

        page(client, answer(client, asked, "F5"), Page.SAVED, validated, NO_MESSAGE);

        assertEquals("2020-02-29" + "2020-02-29" + "2020-02-29", record("ACCTDAT", ACCOUNT_1.id).substring(48, 78),
                "open, expiry and reissue date");
        assertEquals("1999-02-09", record("CUSTDAT", CUSTOMER_1.id).substring(308, 318), "date of birth");
    }

    /**
     * A day typed with a space or a sign that still reads as a number is stored as it was typed:
     * ' 5' in the open day gives '2014-11- 5' on file. A month with a sign or a point is refused
     * with the message of the month.
     */
    @Test
    void aDayWithASpaceIsStoredAsTypedAndAMonthWithASignIsRefused() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        for (String month : List.of("+5", "5.")) {
            page(client, answer(client, shown, "ENTER", "OPNMON", month), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with("OPNMON", month), "Open Date: Month must be a number between 1 and 12.");
        }

        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "OPNDAY", " 5"), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("OPNDAY", " 5"), NO_MESSAGE);
        followed(client, answer(client, asked, "F5"));

        assertEquals("2014-11- 5", record("ACCTDAT", ACCOUNT_1.id).substring(48, 58), "open date");
    }

    /**
     * A year typed with fewer than four digits is filled with zeros on the left: '99' reaches the
     * program as '0099' and '5' as '0005', each refused with '<date> : Century is not valid.' and
     * shown as received.
     */
    @Test
    void aShortYearIsFilledWithZerosAndRefusedForItsCentury() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] dates = {{"Open Date", "OPNYEAR"}, {"Expiry Date", "EXPYEAR"}, {"Reissue Date", "RISYEAR"},
            {"Date of Birth", "DOBYEAR"}};
        for (String[] date : dates) {
            page(client, answer(client, shown, "ENTER", date[1], "99"), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with(date[1], "0099"), date[0] + " : Century is not valid.");
            page(client, answer(client, shown, "ENTER", date[1], "5"), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with(date[1], "0005"), date[0] + " : Century is not valid.");
        }
        assertNothingWritten("by refused years");
    }

    /**
     * The parts of a phone number typed short are filled with zeros on the left: 212, 5 and 77 are
     * accepted as 212, 005 and 0077 and stored as '(212)005-0077' and two spaces, for both
     * numbers; an area code of '0' is '000' and refused as zero, and '12' is '012', which is no
     * code of the table.
     */
    @Test
    void shortPartsOfAPhoneNumberAreFilledWithZeros() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        page(client, answer(client, shown, "ENTER", "ACSPH1A", "0"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSPH1A", "000"), "Phone Number 1: Area code cannot be zero");
        page(client, answer(client, shown, "ENTER", "ACSPH2A", "12"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSPH2A", "012"),
                "Phone Number 2: Not valid North America general purpose area code");
        page(client, answer(client, shown, "ENTER", "ACSPH1B", "0"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSPH1B", "000"), "Phone Number 1: Prefix code cannot be zero");
        page(client, answer(client, shown, "ENTER", "ACSPH2C", "0"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSPH2C", "0000"), "Phone Number 2: Line number code cannot be zero");

        String[] typed = {"ACSPH1A", "212", "ACSPH1B", "5", "ACSPH1C", "77", "ACSPH2A", "212", "ACSPH2B", "5",
            "ACSPH2C", "77"};
        Shown validated = ACCOUNT_1_SHOWN.with("ACSPH1A", "212", "ACSPH1B", "005", "ACSPH1C", "0077", "ACSPH2A",
                "212", "ACSPH2B", "005", "ACSPH2C", "0077");
        WebClient.Response asked = page(client, answer(client, shown, "ENTER", typed), Page.VALIDATED, validated,
                NO_MESSAGE);
        page(client, answer(client, asked, "F5"), Page.SAVED, validated, NO_MESSAGE);

        assertEquals("(212)005-0077  " + "(212)005-0077  ", record("CUSTDAT", CUSTOMER_1.id).substring(249, 279),
                "phone 1 and phone 2");
    }

    /**
     * A field without justification in the map is not filled: '70' in the FICO score, '1254' in
     * the zip and '1' in the account number arrive with spaces behind them and are refused as not
     * numeric. The page itself validates nothing: no input carries a pattern, is required or is
     * of the type number.
     */
    @Test
    void aShortValueInAFieldWithoutJustificationIsNotFilled() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        page(client, answer(client, first, "ENTER", "ACCTSID", "1"), Page.ASKING, number("1"), NOT_A_NUMBER);
        WebClient.Response shown = openAccount1(client);
        page(client, answer(client, shown, "ENTER", "ACSTFCO", "70"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSTFCO", "70"), "FICO Score must be all numeric.");
        page(client, answer(client, shown, "ENTER", "ACSZIPC", "1254"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSZIPC", "1254"), "Zip must be all numeric.");
        Matcher input = Pattern.compile("<input\\b[^>]*>").matcher(shown.body());
        while (input.find()) {
            assertFalse(has(input.group(), "pattern") || has(input.group(), "required")
                    || "number".equals(attribute(input.group(), "type")), "the page validates: " + input.group());
        }
    }

    // ------------------------------------------------------------------ nothing changed

    /**
     * Enter on a shown account with nothing changed answers 'No change detected with respect to
     * values fetched.': the values as fetched, the fields open, both legends dark, the cursor in
     * the account status, no edit run and nothing written. F5 on the shown account is that Enter.
     */
    @Test
    void enterWithNothingChangedAnswersNoChangeDetected() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);

        WebClient.Response again = page(client, answer(client, shown, "ENTER"), Page.SHOWN, ACCOUNT_1_SHOWN,
                NO_CHANGE);
        assertEquals("ACSTTUS", focus(again), "cursor");
        page(client, answer(client, again, "F5"), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
        page(client, answer(client, again, "F7"), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
        assertNothingWritten("by an Enter with nothing changed");
    }

    /**
     * A text retyped in another case or with a space in front, and an amount retyped in another
     * form of the same value, are no change: 'immanuel', 'y' and ' Kessler', and the credit limit
     * as '2020', '2020.00', '2,020.00', '+2020.00', '$2,020.00', ' 2020 ' and '2020.001', each
     * answer 'No change detected with respect to values fetched.', and the page shows the stored
     * spelling and '+      2,020.00' again; a small y is not refused as it is beside a real
     * change.
     */
    @Test
    void anotherCaseOrAnotherFormOfTheSameAmountIsNoChange() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);

        page(client, answer(client, shown, "ENTER", "ACSFNAM", "immanuel", "ACSTTUS", "y", "ACSLNAM", " Kessler",
                "ACSPFLG", "y", "ACSSTTE", "ny", "AADDGRP", "grp0000001"), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
        for (String limit : List.of("2020", "2020.00", "2,020.00", "+2020.00", "$2,020.00", " 2020 ", "2020.001")) {
            page(client, answer(client, shown, "ENTER", "ACRDLIM", limit), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
        }
        page(client, answer(client, shown, "ENTER", "ACSTTUS", "y", "ACSFNAM", "IMMANUELLE"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSTTUS", "y", "ACSFNAM", "IMMANUELLE"), "Account Status must be Y or N.");
        assertNothingWritten("by retyped values");
    }

    /**
     * After a refusal, the refused field put back to the fetched value: the screen equals what was
     * fetched, the edits are skipped and the state stays refused: 'No change detected with respect
     * to values fetched.', the cursor in the account status, 'F12=Cancel' still shown.
     */
    @Test
    void theFetchedValuesTypedBackAfterARefusalAreNoChange() {
        WebClient client = browser();
        WebClient.Response refused = page(client, answer(client, openAccount1(client), "ENTER", "ACSTFCO", "900"),
                Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), "FICO Score: should be between 300 and 850");

        WebClient.Response back = page(client, answer(client, refused, "ENTER", "ACSTFCO", "700"), Page.REFUSED,
                ACCOUNT_1_SHOWN, NO_CHANGE);

        assertEquals("ACSTTUS", focus(back), "cursor");
        assertFalse(markedInError(back, "ACSTFCO"), "the FICO score is still marked");
    }

    // ---------------------------------- held to the program's source

    /**
     * A date of birth that is the current date or later is refused with 'Date of Birth:cannot be
     * in the future', the three parts marked and the cursor in the year: 16 January 2024, 1 June
     * 2030 and 31 December 2099, and 15 January 2024, the current date itself. The day before is
     * accepted.
     */
    @Test
    void aDateOfBirthThatIsNotInThePastIsRefused() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] dates = {{"2024", "01", "16"}, {"2030", "06", "01"}, {"2099", "12", "31"}, {"2024", "01", "15"}};
        for (String[] date : dates) {
            WebClient.Response refused = page(client,
                    answer(client, shown, "ENTER", "DOBYEAR", date[0], "DOBMON", date[1], "DOBDAY", date[2]),
                    Page.REFUSED, ACCOUNT_1_SHOWN.with("DOBYEAR", date[0], "DOBMON", date[1], "DOBDAY", date[2]),
                    "Date of Birth:cannot be in the future");
            assertEquals("DOBYEAR", focus(refused), "cursor");
            assertTrue(markedInError(refused, "DOBYEAR") && markedInError(refused, "DOBMON")
                    && markedInError(refused, "DOBDAY"), "the three parts are marked");
        }
        page(client, answer(client, shown, "ENTER", "DOBYEAR", "2024", "DOBMON", "01", "DOBDAY", "14"),
                Page.VALIDATED, ACCOUNT_1_SHOWN.with("DOBYEAR", "2024", "DOBMON", "01", "DOBDAY", "14"), NO_MESSAGE);
        page(client, answer(client, shown, "ENTER", "OPNYEAR", "2099", "EXPYEAR", "2099", "RISYEAR", "2099"),
                Page.VALIDATED, ACCOUNT_1_SHOWN.with("OPNYEAR", "2099", "EXPYEAR", "2099", "RISYEAR", "2099"),
                NO_MESSAGE);
    }

    /**
     * The current date of that rule is the date of the moment: on 31 December 2024 a date of birth
     * of 31 December 2024 is refused and one of 30 December 2024 accepted.
     */
    @Test
    void theDateOfBirthIsComparedWithTheDateOfTheMoment() {
        try (WebApp later = WebApp.start(dir, Map.of("carddemo.clock.fixed-instant", "2024-12-31T23:59:30Z"))) {
            WebClient client = browser(later);
            WebClient.Response shown = followed(client,
                    answer(client, client.get(FORM), "ENTER", "ACCTSID", ACCOUNT_1.id));
            WebClient.Response today = followed(client,
                    answer(client, shown, "ENTER", "DOBYEAR", "2024", "DOBMON", "12", "DOBDAY", "31"));
            assertEquals("Date of Birth:cannot be in the future", exactly(today, "ERRMSG"), "ERRMSG");
            WebClient.Response dayBefore = followed(client,
                    answer(client, shown, "ENTER", "DOBYEAR", "2024", "DOBMON", "12", "DOBDAY", "30"));
            assertEquals("", exactly(dayBefore, "ERRMSG"), "ERRMSG");
            assertEquals("Changes validated.Press F5 to save", exactly(dayBefore, "INFOMSG"), "INFOMSG");
        }
    }

    /**
     * A field emptied after the page showed content in it is received as not supplied: the
     * account number emptied after a refusal that showed 'ABC' answers 'No input received' with
     * '*'; a first name emptied on a shown account 'First Name must be supplied.' with '*'; the
     * middle name emptied is accepted.
     */
    @Test
    void aFieldEmptiedAfterThePageShowedContentIsNotSupplied() {
        WebClient client = browser();
        WebClient.Response refused = page(client, answer(client, open(client), "ENTER", "ACCTSID", "ABC"),
                Page.ASKING, number("ABC"), NOT_A_NUMBER);
        page(client, answer(client, refused, "ENTER", "ACCTSID", ""), Page.ASKING, number("*"), NO_INPUT);

        WebClient.Response shown = openAccount1(client);
        page(client, answer(client, shown, "ENTER", "ACSFNAM", ""), Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSFNAM", "*"),
                "First Name must be supplied.");
        page(client, answer(client, shown, "ENTER", "ACSMNAM", ""), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSMNAM", ""), NO_MESSAGE);
    }

    /**
     * More than eleven characters sent for the account number: the first eleven are the field,
     * the rest is dropped, and account 1 is looked up.
     */
    @Test
    void anAccountNumberLongerThanTheFieldIsCutToElevenCharacters() {
        WebClient client = browser();

        page(client, answer(client, open(client), "ENTER", "ACCTSID", "000000000019"), Page.SHOWN, ACCOUNT_1_SHOWN,
                NO_MESSAGE);
        page(client, answer(client, open(client), "ENTER", "ACCTSID", "00000000001 and more"), Page.SHOWN,
                ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /**
     * An account with two cards has two cross-references with its number: the read through the
     * alternate index answers with a duplicate key, which the program has no arm for: 'File Error:
     * READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140' on the first page, nothing
     * further read and no record of any file written.
     */
    @Test
    void anAccountWithTwoCardsIsAFileErrorOfTheCrossReference() {
        ScreenData data = new ScreenData(dir);
        CoactupcConversation.users(data);
        CoactupcConversation.records(data);
        data.add(ScreenData.File.CCXREF,
                CoactupcConversation.crossReference("4000000000000001", CUSTOMER_1.id, ACCOUNT_1.id));
        data.write();
        Map<String, Map<String, String>> withTwoCards = DataDump.of(dir);
        assertEquals(2, withTwoCards.get("CCXREF").values().stream()
                .filter(record -> record.startsWith(hex(ACCOUNT_1.id), 50)).count(), "cross-references of account 1");
        WebClient client = browser();

        page(client, answer(client, open(client), "ENTER", "ACCTSID", ACCOUNT_1.id), Page.ASKING,
                number(ACCOUNT_1.id), "File Error: READ     on CXACAIX   returned RESP 000000015 ,RESP2 000000140");

        assertEquals(withTwoCards, DataDump.of(dir), "every record of every file after the refused read");
    }

    /**
     * A file that cannot be opened answers with the response numbers of a file that is not open,
     * 19 and 60: for the cross-reference file and for the customer file on the first page, for the
     * account file on the details page with the customer shown.
     */
    @Test
    void aFileThatCannotBeOpenedShowsTheResponsesOfAFileNotOpen() throws Exception {
        WebClient client = browser();
        WebClient.Response first = open(client);

        CoactupcConversation.takeAway(dir, ScreenData.File.CUSTDAT);
        page(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_1.id), Page.ASKING, number(ACCOUNT_1.id),
                "File Error: READ     on CUSTDAT   returned RESP 000000019 ,RESP2 000000060");

        writeRecords();
        CoactupcConversation.takeAway(dir, ScreenData.File.ACCTDAT);
        WebClient.Response shown = followed(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_1.id));
        assertEquals("File Error: READ     on ACCTDAT   returned RESP 000000019 ,RESP2 000000060",
                exactly(shown, "ERRMSG"), "ERRMSG");
        assertEquals("Immanuel", exactly(shown, "ACSFNAM"), "ACSFNAM");
        assertEquals("Update account details presented above.", exactly(shown, "INFOMSG"), "INFOMSG");

        writeRecords();
        CoactupcConversation.takeAway(dir, ScreenData.File.CCXREF);
        page(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_1.id), Page.ASKING, number(ACCOUNT_1.id),
                "File Error: READ     on CXACAIX   returned RESP 000000019 ,RESP2 000000060");
    }

    /**
     * A change by someone else that the check before the save does not look at lets the save go
     * through, and the save overwrites it: the zip positions of the account record, the separators
     * of a stored date and the letter case of a name, changed between the validation and F5, are
     * replaced by the values of the screen.
     */
    @Test
    void aChangeTheCheckDoesNotLookAtIsOverwrittenByTheSave() throws Exception {
        WebClient client = browser();
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACRDLIM", "2500"),
                Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACRDLIM", "+      2,500.00"), NO_MESSAGE);
        CoactupcConversation.rewriteAccount(dir, ACCOUNT_1.with(a -> {
            a.zip = "ZIP1234567";
            a.opened = "2014/11/20";
            a.group = "grp0000001";
        }));
        CoactupcConversation.rewriteCustomer(dir, CUSTOMER_1.with(c -> {
            c.firstName = "IMMANUEL";
            c.state = "ny";
        }));

        page(client, answer(client, asked, "F5"), Page.SAVED, ACCOUNT_1_SHOWN.with("ACRDLIM", "+      2,500.00"),
                NO_MESSAGE);

        String account = record("ACCTDAT", ACCOUNT_1.id);
        assertEquals("2014-11-20", account.substring(48, 58), "open date");
        assertEquals("GRP0000001", account.substring(102, 112), "bytes 102 to 111");
        String customer = record("CUSTDAT", CUSTOMER_1.id);
        assertEquals(pad("Immanuel", 25), customer.substring(9, 34), "first name");
        assertEquals("NY", customer.substring(234, 236), "state");
    }

    /**
     * A rewrite that fails after both records were read for update: with the account file made
     * read-only between the validation and F5 the answer is 'Update of record failed' under
     * 'Changes unsuccessful. Please try again', the account number open again, and nothing is
     * written; with the customer file made read-only the account rewrite of the same save is
     * undone, so both records are as they were.
     */
    @Test
    void aRewriteThatFailsLeavesBothRecordsAsTheyWere() {
        for (ScreenData.File file : List.of(ScreenData.File.ACCTDAT, ScreenData.File.CUSTDAT)) {
            writeRecords();
            WebClient client = browser();
            WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSFNAM",
                    "IMMANUELLE", "ACRDLIM", "2500"), Page.VALIDATED,
                    IMMANUELLE.with("ACRDLIM", "+      2,500.00"), NO_MESSAGE);
            assertTrue(file.in(dir).toFile().setWritable(false), "could not make " + file + " read-only");
            try {
                WebClient.Response failed = page(client, answer(client, asked, "F5"), Page.FAILED,
                        IMMANUELLE.with("ACRDLIM", "+      2,500.00"), "Update of record failed");
                assertEquals("ACCTSID", focus(failed), "cursor");
            } finally {
                file.in(dir).toFile().setWritable(true);
            }
            assertNothingWritten("by a save whose rewrite of " + file + " failed");
        }
    }

    /**
     * The same save sent twice: the second F5 of the validated page carries the image fetched
     * before the first save, finds the records changed and answers 'Record changed by some one
     * else. Please review'; nothing is written a second time.
     */
    @Test
    void theSameSaveSentTwiceIsNotCarriedOutTwice() {
        WebClient client = browser();
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSFNAM",
                "IMMANUELLE"), Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        page(client, answer(client, asked, "F5"), Page.SAVED, IMMANUELLE, NO_MESSAGE);
        Map<String, Map<String, String>> afterTheFirst = DataDump.of(dir);

        page(client, answer(client, asked, "F5"), Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);

        assertEquals(afterTheFirst, DataDump.of(dir), "the data files after the second F5");
    }

    /**
     * After a save, the next key shows the first page and the number typed again shows what was
     * saved, read from the files: the status N, a credit limit typed as 1234567890.12 without its
     * first digit, the expiry date 2030-07-04 in its three parts, the first name, and the middle
     * name, address line 2 and the second phone, which were saved empty, empty; every other field
     * as before, the 40 fields open and no message. The group typed is on file in bytes 102 to 111
     * of the account record; what the screen shows as the group afterward is read from bytes the
     * save does not define and is not asserted. Account View shows the same record with the same
     * values.
     */
    @Test
    void anAccountFetchedAfterASaveShowsWhatWasSaved() {
        WebClient client = browser();
        String[] typed = {"ACSTTUS", "N", "ACRDLIM", "1234567890.12", "EXPYEAR", "2030", "EXPMON", "07", "EXPDAY",
            "04", "AADDGRP", "NEWGROUP", "ACSFNAM", "IMMANUELLE", "ACSMNAM", "", "ACSADL2", "", "ACSPH2A", "",
            "ACSPH2B", "", "ACSPH2C", ""};
        Shown validated = ACCOUNT_1_SHOWN.with(typed).with("ACRDLIM", "+234,567,890.12");
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", typed), Page.VALIDATED,
                validated, NO_MESSAGE);
        WebClient.Response saved = page(client, answer(client, asked, "F5"), Page.SAVED, validated, NO_MESSAGE);
        assertEquals("NEWGROUP  ", record("ACCTDAT", ACCOUNT_1.id).substring(102, 112), "bytes 102 to 111");

        WebClient.Response first = page(client, answer(client, saved, "ENTER"), Page.ASKING, NOTHING, NO_MESSAGE);
        WebClient.Response again = followed(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_1.id));

        page(client, again, Page.SHOWN, validated.with("AADDGRP", exactly(again, "AADDGRP")), NO_MESSAGE);
        assertEquals("ACSTTUS", focus(again), "cursor");

        WebClient other = browser();
        WebClient.Response view = followed(other,
                answerOn(other, ACCOUNT_VIEW, other.get(ACCOUNT_VIEW), "ENTER", "ACCTSID", ACCOUNT_1.id));
        assertEquals("COACTVWC", view.program(), "Account View is shown");
        String[] onAccountView = {"ACCTSID", "00000000001", "ACSTTUS", "N", "ADTOPEN", "2014-11-20", "ACRDLIM",
            "+234,567,890.12", "AEXPDT", "2030-07-04", "ACSHLIM", "+      1,020.00", "AREISDT", "2025-05-20",
            "ACURBAL", "+        194.00", "ACRCYCR", "+           .00", "ACRCYDB", "+           .00", "ACSTNUM",
            "000000001", "ACSTSSN", "020-97-3888", "ACSTDOB", "1961-06-08", "ACSTFCO", "700", "ACSFNAM",
            "IMMANUELLE", "ACSMNAM", "", "ACSLNAM", "Kessler", "ACSADL1", "618 Deshaun Route", "ACSSTTE", "NY",
            "ACSADL2", "", "ACSZIPC", "12546", "ACSCITY", "Altenwerthshire", "ACSCTRY", "USA", "ACSPHN1",
            "(908)119-8310", "ACSGOVT", "00000000000049368437", "ACSPHN2", "(   )   -", "ACSEFTC", "0053581756",
            "ACSPFLG", "Y", "ERRMSG", ""};
        for (int i = 0; i < onAccountView.length; i += 2) {
            assertEquals(onAccountView[i + 1],
                    exactly(view, onAccountView[i]).replace('\0', ' ').replace('\u00a0', ' ').strip(),
                    onAccountView[i] + " on Account View");
        }
    }

    /**
     * With the application started to compare a number as a decimal, a character whose digit half
     * is above 9 in the account number ends the task in the program's abend routine: the page is
     * the text of the abend area, in which only the name of the program stands. Started as usual
     * the same input is refused with the message of the field. A page whose state was altered is
     * answered as an arrival, never with a server error.
     */
    @Test
    void aCharacterThatIsNoDigitEndsInTheAbendTextOnlyWhenNumbersAreComparedAsDecimals() {
        WebClient usual = browser();
        page(usual, answer(usual, open(usual), "ENTER", "ACCTSID", ".50"), Page.ASKING, number(".50"), NOT_A_NUMBER);

        try (WebApp decimal = WebApp.start(dir, Map.of("carddemo.numeric.invalid-digit", "program-check"))) {
            WebClient client = browser(decimal);
            WebClient.Response abended = followed(client, answer(client, client.get(FORM), "ENTER", "ACCTSID", ".50"));
            assertEquals(200, abended.status(), "status");
            Matcher text = Pattern.compile("<(\\w+)\\b[^>]*\\sdata-plain-text[^>]*>([^<]*)<").matcher(abended.body());
            assertTrue(text.find(), "the answer is not the plain text of the abend routine");
            assertEquals("COACTUPC", unescape(text.group(2)).strip(), "the abend area");
        }

        WebClient.Response shown = openAccount1(usual);
        Map<String, String> form = inputs(shown);
        carried(shown).keySet().forEach(name -> form.put(name, "altered"));
        form.put("key", "ENTER");
        page(usual, usual.send("POST", FORM, WebClient.encode(form)), Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * An account record in which an amount holds characters that are no number cannot be shown:
     * the move of the amount to its edited field (3202-SHOW-ORIGINAL-VALUES, 2797-2811) ends in a
     * program check, and the routine named by HANDLE ABEND takes over. It sends the 134
     * characters of ABEND-DATA as plain terminal data on an erased screen, of which only
     * ABEND-CULPRIT holds anything, 'COACTUPC' in the fifth to twelfth position (the abend code
     * before it, the reason and the message behind it are blank: 4205-4209, CSMSG02Y), and abends
     * the task with code 9999. No map is sent and no transaction is named for the next key: the
     * answer is a page that is not a screen, showing exactly those 134 characters, every blank of
     * them, and nothing to send back. Nothing is written; the screen can be opened anew and
     * another account fetched. Tried with each of the five amounts, each made of twelve
     * asterisks.
     */
    @Test
    void anAmountThatIsNoNumberEndsTheTaskInTheAbendRoutine() throws Exception {
        int[] amountsAt = {12, 24, 36, 78, 90};
        for (int at : amountsAt) {
            writeRecords();
            byte[] damaged = ACCOUNT_1.record();
            System.arraycopy("************".getBytes(StandardCharsets.ISO_8859_1), 0, damaged, at, 12);
            try (VsamSqliteFile accounts = new VsamSqliteFile(ScreenData.File.ACCTDAT.in(dir).toString())) {
                accounts.openIO("ACCTDAT");
                accounts.readAt(ACCOUNT_1.id.getBytes(StandardCharsets.ISO_8859_1));
                accounts.rewrite(damaged);
            }
            Map<String, Map<String, String>> before = DataDump.of(dir);
            String amount = "the amount at position " + (at + 1) + " of the record";
            WebClient client = browser();

            WebClient.Response answer =
                    followed(client, answer(client, open(client), "ENTER", "ACCTSID", ACCOUNT_1.id));

            assertEquals(200, answer.status(), amount);
            assertNull(answer.program(), amount + ": a screen is shown");
            assertFalse(answer.body().contains("data-field="), amount + ": the page has fields of a map");
            Matcher text = Pattern.compile("<(\\w+)\\b[^>]*\\sdata-plain-text[^>]*>([^<]*)<").matcher(answer.body());
            assertTrue(text.find(), amount + ": the page shows no plain text");
            assertEquals(134, ABEND_DATA.length());
            assertEquals(ABEND_DATA, unescape(text.group(2)), amount + ": the 134 characters of ABEND-DATA");
            assertEquals("pre", text.group(1).toLowerCase(), amount + ": the text is not in an element that keeps its blanks");
            assertFalse(text.find(), amount + ": the page shows more than one plain text");
            assertTrue(carried(answer).isEmpty(), amount + ": the page can be sent back");
            assertEquals(before, DataDump.of(dir), amount + ": a record changed");

            page(client, answer(client, open(client), "ENTER", "ACCTSID", ACCOUNT_2.id), Page.SHOWN,
                    showing(ACCOUNT_2, CUSTOMER_2), NO_MESSAGE);
            assertEquals(before, DataDump.of(dir), amount + ": a record changed");
        }
    }

    // ------------------------------------------------------------------ requests, sessions and pages

    /**
     * The route is open: with no session GET shows the first page; a POST of a key and nothing
     * else is the program started with that key, F3 and F15 transferring to the main menu and every
     * other key showing the first page; an account number sent along with such a start is not
     * looked up. The whole conversation, the save included, works with no session
     * (f5RewritesTheAccountAndTheCustomerEachWithItsOwnImage).
     */
    @Test
    void withNoSessionTheScreenIsStartedWithNothingCarriedOver() {
        WebClient client = browser();
        open(client);
        for (String key : List.of("F3", "F15")) {
            WebClient.Response left = browser().send("POST", FORM, WebClient.encode(Map.of("key", key)));
            assertTrue(left.isRedirect(), key + " with no session does not transfer");
            assertEquals(MENU, path(left.location()), "target of " + key);
        }
        for (String key : List.of("ENTER", "F1", "F5", "F12", "F17", "F24", "CLEAR", "PA1", "PA2")) {
            WebClient fresh = browser();
            page(fresh, fresh.send("POST", FORM, WebClient.encode(Map.of("key", key))), Page.ASKING, NOTHING,
                    NO_MESSAGE);
        }
        WebClient fresh = browser();
        page(fresh, fresh.send("POST", FORM, WebClient.encode(Map.of("key", "ENTER", "ACCTSID", ACCOUNT_1.id))),
                Page.ASKING, NOTHING, NO_MESSAGE);
        assertNothingWritten("by starts with no session");
    }

    /**
     * A signed-on user, regular or administrator, who opens the screen by its address arrives on
     * the first page; parameters in the address look nothing up; F3 from there leads to the main
     * menu, and no answer of the screen starts, ends or changes the session.
     */
    @Test
    void aSignedOnUserWhoOpensTheScreenByItsAddressArrivesOnTheFirstPage() {
        for (String user : List.of("USER0001", "ADMIN001")) {
            WebClient client = browser();
            signOn(client, user);
            Map<String, String> cookies = new LinkedHashMap<>(client.cookies());

            WebClient.Response first = page(client, client.get(FORM + "?ACCTSID=" + ACCOUNT_1.id), Page.ASKING,
                    NOTHING, NO_MESSAGE);
            WebClient.Response shown = page(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_1.id),
                    Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
            page(client, client.get(FORM), Page.ASKING, NOTHING, NO_MESSAGE);
            WebClient.Response left = answer(client, shown, "F3");

            assertTrue(left.isRedirect(), "F3 does not transfer");
            assertEquals(MENU, path(left.location()), "target of F3");
            assertEquals(cookies, client.cookies(), "the session of " + user);
            for (WebClient.Response each : List.of(first, shown, left)) {
                assertTrue(each.headers().getOrDefault("set-cookie", List.of()).isEmpty(), "an answer sets a cookie");
            }
        }
        assertNothingWritten("by arrivals");
    }

    /**
     * What F3 hands to the main menu once an account was fetched: the account number, and the
     * customer id and the card number of its cross-reference, with COACTUPC as the program handing
     * over and no user id for a conversation nobody signed on for. A change typed, refused or
     * validated since the fetch changes nothing of it.
     */
    @Test
    void f3HandsTheMenuTheNumbersOfTheLastFetch() {
        WebClient client = browser();
        assertHandsToTheMenu(client, answer(client, openAccount1(client), "F3"), "", ACCOUNT_1.id, CUSTOMER_1.id,
                CARD_1);

        WebClient second = browser();
        WebClient.Response shown60 = page(second, answer(second, open(second), "ENTER", "ACCTSID", ACCOUNT_60.id),
                Page.SHOWN, showing(ACCOUNT_60, CUSTOMER_60), NO_MESSAGE);
        assertHandsToTheMenu(second, answer(second, shown60, "F3", "ACSFNAM", "Other", "ACSTTUS", "Y"), "",
                ACCOUNT_60.id, CUSTOMER_60.id, CoactupcConversation.CARD_60);

        WebClient third = browser();
        WebClient.Response refused = page(third, answer(third, openAccount1(third), "ENTER", "ACSTFCO", "900"),
                Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), "FICO Score: should be between 300 and 850");
        assertHandsToTheMenu(third, answer(third, refused, "F3"), "", ACCOUNT_1.id, CUSTOMER_1.id, CARD_1);

        WebClient fourth = browser();
        WebClient.Response asked = page(fourth, answer(fourth, openAccount1(fourth), "ENTER", "ACSFNAM", "IMMANUELLE",
                "ACSLNAM", "Other"), Page.VALIDATED, IMMANUELLE.with("ACSLNAM", "Other"), NO_MESSAGE);
        assertHandsToTheMenu(fourth, answer(fourth, asked, "F3"), "", ACCOUNT_1.id, CUSTOMER_1.id, CARD_1);
        assertNothingWritten("by leaving with F3");
    }

    /**
     * What F3 hands on while no account is shown. Started with nothing carried over, on the first
     * page and with F3 as the first key: no number at all. After 'No input received' and after a
     * refused number the account number is zero. A number of eleven digits that no cross-reference
     * has stays the account number handed on, with no customer and no card. A number whose
     * cross-reference was read and whose customer is not on file hands on that number with the
     * customer id and the card number of the cross-reference; a number refused after it sets the
     * account number to zero and leaves those two.
     */
    @Test
    void f3WithNoAccountShownHandsOnWhatTheLookUpsLeft() {
        WebClient atOnce = browser();
        assertHandsToTheMenu(atOnce, answer(atOnce, open(atOnce), "F3"), "", null, null, null);

        WebClient firstKey = browser();
        assertHandsToTheMenu(firstKey, firstKey.send("POST", FORM, WebClient.encode(Map.of("key", "F3"))), "", null,
                null, null);

        WebClient noInput = browser();
        WebClient.Response nothingTyped = page(noInput, answer(noInput, open(noInput), "ENTER"), Page.ASKING,
                number("*"), NO_INPUT);
        assertHandsToTheMenu(noInput, answer(noInput, nothingTyped, "F3"), "", null, null, null);

        WebClient notANumber = browser();
        WebClient.Response refused = page(notANumber, answer(notANumber, open(notANumber), "ENTER", "ACCTSID", "ABC"),
                Page.ASKING, number("ABC"), NOT_A_NUMBER);
        assertHandsToTheMenu(notANumber, answer(notANumber, refused, "F3"), "", null, null, null);

        WebClient notOnFile = browser();
        String none = CoactupcConversation.NO_SUCH_ACCOUNT;
        WebClient.Response notFound = page(notOnFile, answer(notOnFile, open(notOnFile), "ENTER", "ACCTSID", none),
                Page.ASKING, number(none), CoactupcConversation.notInCrossReference(none));
        assertHandsToTheMenu(notOnFile, answer(notOnFile, notFound, "F3"), "", none, null, null);

        String account72 = CoactupcConversation.ACCOUNT_72.id;
        String customer72 = CoactupcConversation.CUSTOMER_OF_72;
        WebClient noCustomer = browser();
        WebClient.Response customerMissing = page(noCustomer, answer(noCustomer, open(noCustomer), "ENTER", "ACCTSID",
                account72), Page.ASKING, number(account72), CoactupcConversation.notInCustomerMaster(customer72));
        assertHandsToTheMenu(noCustomer, answer(noCustomer, customerMissing, "F3"), "", account72, customer72,
                CoactupcConversation.CARD_72);

        WebClient refusedAfterward = browser();
        WebClient.Response again = page(refusedAfterward, answer(refusedAfterward, open(refusedAfterward), "ENTER",
                "ACCTSID", account72), Page.ASKING, number(account72),
                CoactupcConversation.notInCustomerMaster(customer72));
        WebClient.Response thenRefused = page(refusedAfterward, answer(refusedAfterward, again, "ENTER", "ACCTSID",
                "ABC"), Page.ASKING, number("ABC"), NOT_A_NUMBER);
        assertHandsToTheMenu(refusedAfterward, answer(refusedAfterward, thenRefused, "F3"), "", null, customer72,
                CoactupcConversation.CARD_72);
        assertNothingWritten("by leaving with F3");
    }

    /**
     * What F3 hands on after a save. From the page of a save, and from the page of a save that
     * failed, the three numbers are still those of the fetch. The key after either page shows the
     * first page and sets the account number to zero: F3 from there hands on no account number,
     * and the customer id and the card number of the fetch; a number refused on that first page
     * changes nothing of it.
     */
    @Test
    void f3AfterASaveHandsOnTheNumbersOfTheFetchAndAfterTheNextKeyNoAccountNumber() throws Exception {
        WebClient saved = browser();
        assertHandsToTheMenu(saved, answer(saved, saveAChange(saved), "F3"), "", ACCOUNT_1.id, CUSTOMER_1.id, CARD_1);

        writeRecords();
        WebClient savedAndReset = browser();
        WebClient.Response first = page(savedAndReset, answer(savedAndReset, saveAChange(savedAndReset), "ENTER"),
                Page.ASKING, NOTHING, NO_MESSAGE);
        assertHandsToTheMenu(savedAndReset, answer(savedAndReset, first, "F3"), "", null, CUSTOMER_1.id, CARD_1);

        writeRecords();
        WebClient failed = browser();
        assertHandsToTheMenu(failed, answer(failed, failASave(failed), "F3"), "", ACCOUNT_1.id, CUSTOMER_1.id,
                CARD_1);

        writeRecords();
        WebClient failedAndReset = browser();
        WebClient.Response firstAgain = page(failedAndReset, answer(failedAndReset, failASave(failedAndReset),
                "ENTER"), Page.ASKING, NOTHING, NO_MESSAGE);
        WebClient.Response refused = page(failedAndReset, answer(failedAndReset, firstAgain, "ENTER", "ACCTSID",
                "ABC"), Page.ASKING, number("ABC"), NOT_A_NUMBER);
        assertHandsToTheMenu(failedAndReset, answer(failedAndReset, refused, "F3"), "", null, CUSTOMER_1.id, CARD_1);
    }

    /**
     * The user id goes on as it arrived and the user type is made that of a regular user: for
     * USER0001, who opens the screen and leaves at once, the transfer names USER0001 and no
     * number; for ADMIN001, who fetches account 1 first, it names ADMIN001 and the numbers of the
     * account, and from then on the menu for administrators no longer opens for that session.
     */
    @Test
    void f3HandsOnTheUserIdAsItArrivedAndLeavesARegularUser() {
        WebClient user = browser();
        signOn(user, "USER0001");
        WebClient.Response first = page(user, user.get(FORM), Page.ASKING, NOTHING, NO_MESSAGE);
        assertHandsToTheMenu(user, answer(user, first, "F3"), "USER0001", null, null, null);

        WebClient administrator = browser();
        signOn(administrator, "ADMIN001");
        assertEquals(200, followed(administrator, administrator.get(ADMIN_MENU)).status(),
                "the menu for administrators");
        WebClient.Response shown = page(administrator, answer(administrator, administrator.get(FORM), "ENTER",
                "ACCTSID", ACCOUNT_1.id), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        assertHandsToTheMenu(administrator, answer(administrator, shown, "F3"), "ADMIN001", ACCOUNT_1.id,
                CUSTOMER_1.id, CARD_1);
    }

    /**
     * Numbers the menu handed to the screen go on with F3 until this program sets them: after
     * account 2 was looked up on Account View and option 02 of the main menu was taken, F3 on the
     * first page hands on account 2 with its customer and its card, though the screen shows none of
     * them; after an Enter with no number, which sets the account number to zero, it hands on no
     * account number and still the customer id and the card number.
     */
    @Test
    void numbersTheMenuHandedGoOnUntilTheProgramSetsThem() {
        for (boolean anEmptyEnterFirst : List.of(false, true)) {
            WebClient client = browser();
            signOn(client, "USER0001");
            WebClient.Response view = followed(client,
                    answerOn(client, ACCOUNT_VIEW, client.get(ACCOUNT_VIEW), "ENTER", "ACCTSID", ACCOUNT_2.id));
            assertEquals("COACTVWC", view.program(), "Account View is shown");
            assertEquals(CUSTOMER_2.id, exactly(view, "ACSTNUM"), "ACSTNUM on Account View");
            WebClient.Response menu = followed(client, answerOn(client, ACCOUNT_VIEW, view, "F3"));
            assertEquals("COMEN01C", menu.program(), "the main menu is shown");
            WebClient.Response first = page(client, answerOn(client, MENU, menu, "ENTER", "OPTION", "02"), Page.ASKING,
                    NOTHING, NO_MESSAGE);

            if (anEmptyEnterFirst) {
                WebClient.Response nothingTyped = page(client, answer(client, first, "ENTER"), Page.ASKING,
                        number("*"), NO_INPUT);
                assertHandsToTheMenu(client, answer(client, nothingTyped, "F3"), "USER0001", null, CUSTOMER_2.id,
                        CoactupcConversation.CARD_2);
            } else {
                assertHandsToTheMenu(client, answer(client, first, "F3"), "USER0001", ACCOUNT_2.id, CUSTOMER_2.id,
                        CoactupcConversation.CARD_2);
            }
        }
        assertNothingWritten("by leaving with F3");
    }

    /**
     * Two pages in one session do not affect each other: with account 1 fetched on one page and
     * account 60 on another, a change validated and saved from the first page rewrites account 1
     * and customer 1 only; the second page then validates and saves its own change to account 60.
     * A second save from a page that still holds the first image of account 1 is refused.
     */
    @Test
    void twoPagesInOneSessionSaveEachTheirOwnAccount() {
        WebClient client = browser();
        signOn(client, "USER0001");
        WebClient.Response pageA = page(client, answer(client, client.get(FORM), "ENTER", "ACCTSID", ACCOUNT_1.id),
                Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        Shown account60 = showing(ACCOUNT_60, CUSTOMER_60);
        WebClient.Response pageB = page(client, answer(client, client.get(FORM), "ENTER", "ACCTSID", ACCOUNT_60.id),
                Page.SHOWN, account60, NO_MESSAGE);

        WebClient.Response askedA = page(client, answer(client, pageA, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        page(client, answer(client, askedA, "F5"), Page.SAVED, IMMANUELLE, NO_MESSAGE);
        assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        assertEquals(pad("IMMANUELLE", 25), record("CUSTDAT", CUSTOMER_1.id).substring(9, 34), "first name of 1");

        WebClient.Response askedB = page(client, answer(client, pageB, "ENTER", "ACSCITY", "Elsewhere"),
                Page.VALIDATED, account60.with("ACSCITY", "Elsewhere"), NO_MESSAGE);
        page(client, answer(client, askedB, "F5"), Page.SAVED, account60.with("ACSCITY", "Elsewhere"), NO_MESSAGE);
        assertEquals(pad("Elsewhere", 50), record("CUSTDAT", CUSTOMER_60.id).substring(184, 234), "city of 60");
        assertEquals(pad("IMMANUELLE", 25), record("CUSTDAT", CUSTOMER_1.id).substring(9, 34), "first name of 1");

        WebClient.Response stale = page(client, answer(client, pageA, "ENTER", "ACSLNAM", "Other"), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSLNAM", "Other"), NO_MESSAGE);
        page(client, answer(client, stale, "F5"), Page.SHOWN, ACCOUNT_1_SHOWN, CHANGED_BY_SOMEONE_ELSE);
        assertEquals(pad("Kessler", 25), record("CUSTDAT", CUSTOMER_1.id).substring(59, 84), "last name of 1");
    }

    /**
     * A save sent with another key: with account 1 shown, the Enter that validates and the F5 that
     * saves carry the account number of account 2 and the customer id of customer 2. The values
     * sent for the protected fields are ignored: account 1 is validated and saved, and account 2
     * and customer 2 are unchanged byte for byte.
     */
    @Test
    void aSaveSentWithAnotherAccountNumberDoesNotTouchThatAccount() {
        WebClient client = browser();
        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSFNAM", "IMMANUELLE",
                "ACCTSID", ACCOUNT_2.id, "ACSTNUM", CUSTOMER_2.id), Page.VALIDATED, IMMANUELLE, NO_MESSAGE);

        page(client, answer(client, asked, "F5", "ACCTSID", ACCOUNT_2.id, "ACSTNUM", CUSTOMER_2.id), Page.SAVED,
                IMMANUELLE, NO_MESSAGE);

        assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        assertEquals(pad("IMMANUELLE", 25), record("CUSTDAT", CUSTOMER_1.id).substring(9, 34), "first name of 1");
        assertEquals(pad("Enrico", 25), record("CUSTDAT", CUSTOMER_2.id).substring(9, 34), "first name of 2");
    }

    /**
     * Values sent for protected fields are ignored in every state. On the first page the detail
     * fields are not received. On a shown account the country and the customer id keep the values
     * of the page beside a real change. On validated changes nothing sent is taken: F5 saves what
     * was validated. After a save nothing is read at all. Header, messages and legends sent are
     * ignored throughout.
     */
    @Test
    void valuesSentForProtectedFieldsAreIgnored() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        page(client, answer(client, first, "ENTER", "ACSFNAM", "Mallory", "ACRDLIM", "999999", "ERRMSG", "hello"),
                Page.ASKING, number("*"), NO_INPUT);

        WebClient.Response shown = openAccount1(client);
        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE", "ACSCTRY",
                "XYZ", "ACSTNUM", CUSTOMER_2.id, "INFOMSG", "hello", "PGMNAME", "OTHER"), Page.VALIDATED, IMMANUELLE,
                NO_MESSAGE);

        WebClient.Response saved = page(client, answer(client, asked, "F5", "ACRDLIM", "999999", "ACSFNAM",
                "Mallory", "ACSCTRY", "XYZ"), Page.SAVED, IMMANUELLE, NO_MESSAGE);
        String customer = record("CUSTDAT", CUSTOMER_1.id);
        assertEquals("000000001" + pad("IMMANUELLE", 25), customer.substring(0, 34), "customer id and first name");
        assertEquals("USA", customer.substring(236, 239), "country");
        assertEquals("00000020200{", record("ACCTDAT", ACCOUNT_1.id).substring(24, 36), "credit limit");

        page(client, answer(client, saved, "ENTER", "ACCTSID", ACCOUNT_2.id), Page.ASKING, NOTHING, NO_MESSAGE);
        assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
    }

    /**
     * Another value for each of the 43 input fields of the map than account 1 shows in it, each
     * one that would pass the edit of its field: the number of account 2 and the id of its
     * customer, and for every other field a value of its own.
     */
    private static Map<String, String> anotherValueForEveryField() {
        Map<String, String> other = new LinkedHashMap<>();
        other.put("ACCTSID", ACCOUNT_2.id);
        other.put("ACSTTUS", "N");
        other.put("OPNYEAR", "2001");
        other.put("OPNMON", "02");
        other.put("OPNDAY", "03");
        other.put("ACRDLIM", "9999.99");
        other.put("EXPYEAR", "2031");
        other.put("EXPMON", "04");
        other.put("EXPDAY", "05");
        other.put("ACSHLIM", "8888.88");
        other.put("RISYEAR", "2021");
        other.put("RISMON", "06");
        other.put("RISDAY", "07");
        other.put("ACURBAL", "-7777.77");
        other.put("ACRCYCR", "66.66");
        other.put("AADDGRP", "OTHERGROUP");
        other.put("ACRCYDB", "55.55");
        other.put("ACSTNUM", CUSTOMER_2.id);
        other.put("ACTSSN1", "123");
        other.put("ACTSSN2", "45");
        other.put("ACTSSN3", "6789");
        other.put("DOBYEAR", "1970");
        other.put("DOBMON", "08");
        other.put("DOBDAY", "09");
        other.put("ACSTFCO", "800");
        other.put("ACSFNAM", "Mallory");
        other.put("ACSMNAM", "Eve");
        other.put("ACSLNAM", "Intruder");
        other.put("ACSADL1", "1 Other Street");
        other.put("ACSSTTE", "NJ");
        other.put("ACSADL2", "Other line");
        other.put("ACSZIPC", "10001");
        other.put("ACSCITY", "Othertown");
        other.put("ACSCTRY", "CAN");
        other.put("ACSPH1A", "201");
        other.put("ACSPH1B", "555");
        other.put("ACSPH1C", "0101");
        other.put("ACSGOVT", "OTHER-ID");
        other.put("ACSPH2A", "646");
        other.put("ACSPH2B", "555");
        other.put("ACSPH2C", "0202");
        other.put("ACSEFTC", "9999999999");
        other.put("ACSPFLG", "N");
        return other;
    }

    /** The fields and values of a map as {@link #answer} takes them: field, value, field, value. */
    private static String[] pairs(Map<String, String> values) {
        String[] pairs = new String[2 * values.size()];
        int at = 0;
        for (Map.Entry<String, String> each : values.entrySet()) {
            pairs[at++] = each.getKey();
            pairs[at++] = each.getValue();
        }
        return pairs;
    }

    /**
     * Once changes are validated every field of the screen is protected, so a value sent for any
     * of them is ignored, on Enter and on F5. With a new city and a credit limit of 2500
     * validated, another value that would pass its edit is sent for one field at a time, for each
     * of the 43 fields: the account number, the status, the five amounts, each part of the four
     * dates, the group, the customer id, the SSN, the FICO score, the names, the address, the
     * state, the zip, the country, both phones, the government id, the EFT account id and the
     * primary card holder flag; and then for all of them at once. Enter shows the page that asks
     * for F5 again with the validated values and writes nothing; F5, sent from that page with the
     * other value once more, saves the validated values: the page of the save shows them, bytes 0
     * to 111 of the account record and 0 to 331 of the customer record hold them, and no other
     * record is written.
     */
    @Test
    void aValueSentForAnyFieldOfValidatedChangesIsIgnoredOnEnterAndOnF5() {
        Map<String, String> other = anotherValueForEveryField();
        Shown validated = ACCOUNT_1_SHOWN.with("ACSCITY", "Elsewhere", "ACRDLIM", "+      2,500.00");
        assertEquals(1 + DETAIL_FIELDS.size(), other.size(), "fields a value is sent for");
        other.forEach((field, value) -> assertFalse(value.equals(validated.of(field)),
                "the value sent for " + field + " is the validated one"));
        String accountAsValidated = "00000000001" + "Y" + "00000001940{" + "00000025000{" + "00000010200{"
                + "2014-11-20" + "2025-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GRP0000001";
        String customerAsValidated = "000000001" + pad("Immanuel", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Elsewhere", 50) + "NY" + "USA"
                + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + "00000000000049368437"
                + "1961-06-08" + "0053581756" + "Y" + "700";

        List<String[]> alterations = new ArrayList<>();
        other.forEach((field, value) -> alterations.add(new String[] {field, value}));
        alterations.add(pairs(other));

        for (String[] sent : alterations) {
            String what = sent.length == 2 ? sent[0] : "every field";
            writeRecords();
            WebClient client = browser();
            WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSCITY",
                    "Elsewhere", "ACRDLIM", "2500"), Page.VALIDATED, validated, NO_MESSAGE);

            WebClient.Response again = page(client, answer(client, asked, "ENTER", sent), Page.VALIDATED, validated,
                    NO_MESSAGE);
            assertNothingWritten("by Enter with another value sent for " + what);

            WebClient.Response saved = page(client, answer(client, again, "F5", sent), Page.SAVED, validated,
                    NO_MESSAGE);
            assertEquals(COMMITTED, exactly(saved, "INFOMSG"), "INFOMSG with another value sent for " + what);
            assertEquals(accountAsValidated, record("ACCTDAT", ACCOUNT_1.id).substring(0, 112),
                    "account record, bytes 0 to 111, with another value sent for " + what);
            assertEquals(customerAsValidated, record("CUSTDAT", CUSTOMER_1.id).substring(0, 332),
                    "customer record, bytes 0 to 331, with another value sent for " + what);
            assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        }
    }

    /**
     * The account number, the customer id and the country stay protected while a refusal is
     * corrected, so a value sent for one of them with the correction is ignored. After a FICO
     * score of 900 was refused, the number of account 2, the id of customer 2 and the country CAN
     * are sent, one at a time and all three at once, first with another score that is refused, then
     * with a score that passes, then with F5. Each answer shows the account number, the customer
     * id and the country as fetched: the refusal, the page that asks for F5, and the page of the
     * save. Nothing is written before F5; F5 saves account 1 and customer 1 with the country USA
     * and the new score, and no other record is written.
     */
    @Test
    void theAccountNumberTheCustomerIdAndTheCountryAreNotTakenFromACorrectedRefusal() {
        String[][] alterations = {{"ACCTSID", ACCOUNT_2.id}, {"ACSTNUM", CUSTOMER_2.id}, {"ACSCTRY", "CAN"},
            {"ACCTSID", ACCOUNT_2.id, "ACSTNUM", CUSTOMER_2.id, "ACSCTRY", "CAN"}};
        String refusedScore = "FICO Score: should be between 300 and 850";
        for (String[] sent : alterations) {
            String what = sent.length == 2 ? sent[0] : "all three fields";
            writeRecords();
            WebClient client = browser();
            WebClient.Response refused = page(client, answer(client, openAccount1(client), "ENTER", "ACSTFCO", "900"),
                    Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), refusedScore);

            String[] stillWrong = Arrays.copyOf(sent, sent.length + 2);
            stillWrong[sent.length] = "ACSTFCO";
            stillWrong[sent.length + 1] = "851";
            WebClient.Response refusedAgain = page(client, answer(client, refused, "ENTER", stillWrong), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "851"), refusedScore);

            String[] corrected = Arrays.copyOf(sent, sent.length + 2);
            corrected[sent.length] = "ACSTFCO";
            corrected[sent.length + 1] = "710";
            WebClient.Response asked = page(client, answer(client, refusedAgain, "ENTER", corrected), Page.VALIDATED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);
            assertNothingWritten("before F5, with another value sent for " + what);

            page(client, answer(client, asked, "F5", sent), Page.SAVED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"),
                    NO_MESSAGE);
            assertEquals("00000000001" + "Y" + "00000001940{" + "00000020200{" + "00000010200{" + "2014-11-20"
                    + "2025-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GRP0000001",
                    record("ACCTDAT", ACCOUNT_1.id).substring(0, 112),
                    "account record, bytes 0 to 111, with another value sent for " + what);
            assertEquals("000000001" + pad("Immanuel", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                    + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Altenwerthshire", 50) + "NY" + "USA"
                    + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + "00000000000049368437"
                    + "1961-06-08" + "0053581756" + "Y" + "710",
                    record("CUSTDAT", CUSTOMER_1.id).substring(0, 332),
                    "customer record, bytes 0 to 331, with another value sent for " + what);
            assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        }
    }

    /**
     * F12 reads the account of the page again, whatever is sent for its protected fields: from a
     * refusal, from a shown account and from validated changes, F12 sent with the number of
     * account 2, the id of customer 2 and the country CAN, and from validated changes with another
     * value for every field, shows account 1 as on file with no message. A change typed on the
     * page F12 returned is validated for account 1. Nothing is written.
     */
    @Test
    void f12ReadsTheAccountOfThePageWhateverIsSentForItsProtectedFields() {
        String[] sent = {"ACCTSID", ACCOUNT_2.id, "ACSTNUM", CUSTOMER_2.id, "ACSCTRY", "CAN"};
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        WebClient.Response refused = page(client, answer(client, shown, "ENTER", "ACSTFCO", "900"), Page.REFUSED,
                ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), "FICO Score: should be between 300 and 850");

        WebClient.Response fromRefused = page(client, answer(client, refused, "F12", sent), Page.SHOWN,
                ACCOUNT_1_SHOWN, NO_MESSAGE);
        page(client, answer(client, fromRefused, "ENTER", "ACSCITY", "Elsewhere"), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with("ACSCITY", "Elsewhere"), NO_MESSAGE);

        page(client, answer(client, shown, "F12", sent), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        page(client, answer(client, asked, "F12", sent), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        page(client, answer(client, asked, "F12", pairs(anotherValueForEveryField())), Page.SHOWN, ACCOUNT_1_SHOWN,
                NO_MESSAGE);
        assertNothingWritten("by F12 with other values sent for protected fields");
    }

    /**
     * On a shown account a value sent for the account number, the customer id or the country alone
     * is no change: with nothing else altered, Enter and F5 answer 'No change detected with respect
     * to values fetched.' and show the three fields as fetched; beside a real change, a second
     * refusal shows them as fetched too. Nothing is written.
     */
    @Test
    void aValueSentForAProtectedFieldOfAShownAccountAloneIsNoChange() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] alterations = {{"ACCTSID", ACCOUNT_2.id}, {"ACSTNUM", CUSTOMER_2.id}, {"ACSCTRY", "CAN"},
            {"ACCTSID", ACCOUNT_2.id, "ACSTNUM", CUSTOMER_2.id, "ACSCTRY", "CAN"}};
        for (String[] sent : alterations) {
            page(client, answer(client, shown, "ENTER", sent), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
            page(client, answer(client, shown, "F5", sent), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
            String[] withARefusedScore = Arrays.copyOf(sent, sent.length + 2);
            withARefusedScore[sent.length] = "ACSTFCO";
            withARefusedScore[sent.length + 1] = "900";
            page(client, answer(client, shown, "ENTER", withARefusedScore), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), "FICO Score: should be between 300 and 850");
        }
        assertNothingWritten("by values sent for protected fields of a shown account");
    }

    /**
     * Sends a page back as {@link #answer} does, but with no parameter at all for the fields
     * named: every other input as the page shows it, what the page carries for the server, what
     * was typed over it and the key.
     */
    private static WebClient.Response answerWithout(WebClient client, WebClient.Response page, String key,
            List<String> leftOut, String... typed) {
        Map<String, String> form = inputs(page);
        for (String field : leftOut) {
            assertNotNull(form.remove(field), "the page has no input for " + field);
        }
        for (int i = 0; i < typed.length; i += 2) {
            form.put(typed[i], typed[i + 1]);
        }
        form.put("key", key);
        return client.send("POST", FORM, WebClient.encode(form));
    }

    /**
     * Once changes are validated every field of the screen is protected and holds what was
     * validated, whether the request brings the field back or not. With a new city and a credit
     * limit of 2500 validated, the page is sent back without one field, for each of the 43 fields
     * in turn: the account number, the status, the five amounts, each part of the four dates, the
     * group, the customer id, the SSN, the FICO score, the names, the address, the state, the
     * zip, the country, both phones, the government id, the EFT account id and the primary card
     * holder flag; and then without any of them. What the page carries for the server is sent as
     * it is. Enter shows the page that asks for F5 again with every validated value, the field
     * left out included, and writes nothing; F5, sent from that page without the field once more,
     * saves the validated values: the page of the save shows them, bytes 0 to 111 of the account
     * record and 0 to 331 of the customer record hold them, and no other record is written.
     */
    @Test
    void aFieldLeftOutOfValidatedChangesIsStillTheValidatedOneOnEnterAndOnF5() {
        Shown validated = ACCOUNT_1_SHOWN.with("ACSCITY", "Elsewhere", "ACRDLIM", "+      2,500.00");
        String accountSaved = "00000000001" + "Y" + "00000001940{" + "00000025000{" + "00000010200{"
                + "2014-11-20" + "2025-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GRP0000001";
        String customerSaved = "000000001" + pad("Immanuel", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Elsewhere", 50) + "NY" + "USA"
                + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + "00000000000049368437"
                + "1961-06-08" + "0053581756" + "Y" + "700";

        List<String> everyField = new ArrayList<>(List.of("ACCTSID"));
        everyField.addAll(DETAIL_FIELDS);
        assertEquals(43, everyField.size(), "input fields of the map");
        List<List<String>> omissions = new ArrayList<>();
        everyField.forEach(field -> omissions.add(List.of(field)));
        omissions.add(everyField);

        for (List<String> leftOut : omissions) {
            String what = leftOut.size() == 1 ? leftOut.get(0) : "every field";
            writeRecords();
            WebClient client = browser();
            WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", "ACSCITY",
                    "Elsewhere", "ACRDLIM", "2500"), Page.VALIDATED, validated, NO_MESSAGE);

            WebClient.Response again = page(client, answerWithout(client, asked, "ENTER", leftOut), Page.VALIDATED,
                    validated, NO_MESSAGE);
            assertNothingWritten("by Enter sent without " + what);

            WebClient.Response saved = page(client, answerWithout(client, again, "F5", leftOut), Page.SAVED,
                    validated, NO_MESSAGE);
            assertEquals(COMMITTED, exactly(saved, "INFOMSG"), "INFOMSG of a save sent without " + what);
            assertEquals(accountSaved, record("ACCTDAT", ACCOUNT_1.id).substring(0, 112),
                    "account record, bytes 0 to 111, saved without " + what);
            assertEquals(customerSaved, record("CUSTDAT", CUSTOMER_1.id).substring(0, 332),
                    "customer record, bytes 0 to 331, saved without " + what);
            assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        }
    }

    /**
     * A save sent straight from the page that asks for F5 without one of the fields that hold
     * what was typed or what identifies the records saves what was validated: with the status N,
     * the five amounts, the three dates of the account, the name, the date of birth and the FICO
     * score changed and validated, F5 is sent without each of those fields in turn, without the
     * account number, without the customer id, and without any field of the screen. The page of
     * the save shows the validated values, the amounts with their signs; bytes 0 to 111 of the
     * account record and 0 to 331 of the customer record hold them, a negative balance and a
     * negative cycle credit included; no other record is written.
     */
    @Test
    void f5SentWithoutAFieldOfValidatedChangesSavesEveryValidatedValue() {
        String[] typed = {"ACSTTUS", "N", "ACRDLIM", "2500", "ACSHLIM", "1.99", "ACURBAL", "-500", "ACRCYCR", "-1",
            "ACRCYDB", "77.07", "OPNYEAR", "2001", "OPNMON", "02", "OPNDAY", "03", "EXPYEAR", "2031", "EXPMON", "04",
            "EXPDAY", "05", "RISYEAR", "2021", "RISMON", "06", "RISDAY", "07", "ACSFNAM", "IMMANUELLE", "DOBYEAR",
            "1970", "DOBMON", "08", "DOBDAY", "09", "ACSTFCO", "750"};
        Shown validated = ACCOUNT_1_SHOWN.with(typed).with("ACRDLIM", "+      2,500.00", "ACSHLIM",
                "+          1.99", "ACURBAL", "-        500.00", "ACRCYCR", "-          1.00", "ACRCYDB",
                "+         77.07");
        String accountSaved = "00000000001" + "N" + "00000005000}" + "00000025000{" + "00000000019I" + "2001-02-03"
                + "2031-04-05" + "2021-06-07" + "00000000010}" + "00000000770G" + "GRP0000001";
        String customerSaved = "000000001" + pad("IMMANUELLE", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Altenwerthshire", 50) + "NY" + "USA"
                + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + "00000000000049368437"
                + "1970-08-09" + "0053581756" + "Y" + "750";

        List<String> everyField = new ArrayList<>(List.of("ACCTSID"));
        everyField.addAll(DETAIL_FIELDS);
        List<List<String>> omissions = new ArrayList<>();
        for (int i = 0; i < typed.length; i += 2) {
            omissions.add(List.of(typed[i]));
        }
        omissions.add(List.of("ACCTSID"));
        omissions.add(List.of("ACSTNUM"));
        omissions.add(everyField);
        assertEquals(23, omissions.size(), "requests");

        for (List<String> leftOut : omissions) {
            String what = leftOut.size() == 1 ? leftOut.get(0) : "every field";
            writeRecords();
            WebClient client = browser();
            WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER", typed),
                    Page.VALIDATED, validated, NO_MESSAGE);
            assertNothingWritten("before F5");

            WebClient.Response saved = page(client, answerWithout(client, asked, "F5", leftOut), Page.SAVED,
                    validated, NO_MESSAGE);
            assertEquals(COMMITTED, exactly(saved, "INFOMSG"), "INFOMSG of a save sent without " + what);
            assertEquals(accountSaved, record("ACCTDAT", ACCOUNT_1.id).substring(0, 112),
                    "account record, bytes 0 to 111, saved without " + what);
            assertEquals(customerSaved, record("CUSTDAT", CUSTOMER_1.id).substring(0, 332),
                    "customer record, bytes 0 to 331, saved without " + what);
            assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        }
    }

    /**
     * The account number, the customer id and the country are protected on a shown account and
     * while a refusal is corrected, and hold what the page showed whether the request brings them
     * back or not. Each of the three is left out alone, and all three together.
     *
     * <p>On a shown account with nothing else altered, Enter and F5 answer 'No change detected
     * with respect to values fetched.' and show the three as fetched. After a FICO score of 900
     * was refused, the page is sent back without the field, first with another score that is
     * refused, then with a score that passes, then with F5: the refusal, the page that asks for
     * F5 and the page of the save show the account number, the customer id and the country as
     * fetched. Nothing is written before F5; F5 saves account 1 and customer 1 with the country
     * USA and the new score, bytes 0 to 111 of the account record and 0 to 331 of the customer
     * record, and no other record is written. F12 sent from a refusal without the three shows
     * account 1 as on file.
     */
    @Test
    void theAccountNumberTheCustomerIdAndTheCountryLeftOutOfARequestAreThoseOfThePage() {
        List<List<String>> omissions = List.of(List.of("ACCTSID"), List.of("ACSTNUM"), List.of("ACSCTRY"),
                List.of("ACCTSID", "ACSTNUM", "ACSCTRY"));
        String refusedScore = "FICO Score: should be between 300 and 850";
        for (List<String> leftOut : omissions) {
            String what = leftOut.size() == 1 ? leftOut.get(0) : "all three fields";
            writeRecords();
            WebClient client = browser();
            WebClient.Response shown = openAccount1(client);
            page(client, answerWithout(client, shown, "ENTER", leftOut), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
            page(client, answerWithout(client, shown, "F5", leftOut), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);

            WebClient.Response refused = page(client, answerWithout(client, shown, "ENTER", leftOut, "ACSTFCO", "900"),
                    Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"), refusedScore);
            page(client, answerWithout(client, refused, "F12", leftOut), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
            WebClient.Response refusedAgain = page(client,
                    answerWithout(client, refused, "ENTER", leftOut, "ACSTFCO", "851"), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "851"), refusedScore);
            WebClient.Response asked = page(client,
                    answerWithout(client, refusedAgain, "ENTER", leftOut, "ACSTFCO", "710"), Page.VALIDATED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);
            assertNothingWritten("before F5, sent without " + what);

            page(client, answerWithout(client, asked, "F5", leftOut), Page.SAVED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);
            assertEquals("00000000001" + "Y" + "00000001940{" + "00000020200{" + "00000010200{" + "2014-11-20"
                    + "2025-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GRP0000001",
                    record("ACCTDAT", ACCOUNT_1.id).substring(0, 112),
                    "account record, bytes 0 to 111, saved without " + what);
            assertEquals("000000001" + pad("Immanuel", 25) + pad("Madeline", 25) + pad("Kessler", 25)
                    + pad("618 Deshaun Route", 50) + pad("Apt. 802", 50) + pad("Altenwerthshire", 50) + "NY" + "USA"
                    + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + "00000000000049368437"
                    + "1961-06-08" + "0053581756" + "Y" + "710",
                    record("CUSTDAT", CUSTOMER_1.id).substring(0, 332),
                    "customer record, bytes 0 to 331, saved without " + what);
            assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
        }
    }

    /**
     * On the first page only the account number is received, and after a save or a failed save
     * nothing is. With another value sent for every detail field, a number on the first page is
     * looked up and its account shown as on file, and a refused number leaves the details empty.
     * With another value sent for every field of the screen, account number included, the key
     * after the page of a save and the key after the page of a failed save, Enter or F5, show the
     * first page with nothing in it, look nothing up and write nothing more.
     */
    @Test
    void whatIsSentForFieldsThatAreNotReceivedChangesNothing() throws Exception {
        Map<String, String> other = anotherValueForEveryField();
        Map<String, String> details = new LinkedHashMap<>(other);
        details.put("ACCTSID", ACCOUNT_1.id);
        WebClient client = browser();
        WebClient.Response first = open(client);
        page(client, answer(client, first, "ENTER", pairs(details)), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        page(client, answer(client, first, "F5", pairs(details)), Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        details.put("ACCTSID", "ABC");
        page(client, answer(client, first, "ENTER", pairs(details)), Page.ASKING, number("ABC"), NOT_A_NUMBER);
        assertNothingWritten("by values sent for the details on the first page");

        for (String key : List.of("ENTER", "F5")) {
            writeRecords();
            WebClient afterASave = browser();
            WebClient.Response saved = saveAChange(afterASave);
            Map<String, Map<String, String>> afterTheSave = DataDump.of(dir);
            page(afterASave, answer(afterASave, saved, key, pairs(other)), Page.ASKING, NOTHING, NO_MESSAGE);
            assertEquals(afterTheSave, DataDump.of(dir), "the data files after " + key + " on the page of a save");

            writeRecords();
            WebClient afterAFailedSave = browser();
            WebClient.Response failed = failASave(afterAFailedSave);
            Map<String, Map<String, String>> afterTheFailure = DataDump.of(dir);
            page(afterAFailedSave, answer(afterAFailedSave, failed, key, pairs(other)), Page.ASKING, NOTHING,
                    NO_MESSAGE);
            assertEquals(afterTheFailure, DataDump.of(dir),
                    "the data files after " + key + " on the page of a failed save");
        }
    }

    /**
     * No input makes the screen answer with a server error. An empty body and a key that no
     * terminal has are Enter; an unknown parameter is ignored; values longer than their fields are
     * cut; control characters and characters outside Latin-1 in a name are refused as not
     * alphabetic; a record that vanished between two requests is answered with the program's
     * message.
     */
    @Test
    void noInputIsAnsweredWithAServerError() throws Exception {
        WebClient client = browser();
        WebClient.Response first = open(client);
        assertEquals(200, followed(client, client.send("POST", FORM, "")).status(), "an empty body");
        for (String key : List.of("F25", "HELP", "")) {
            page(client, answer(client, first, key), Page.ASKING, number("*"), NO_INPUT);
        }
        page(client, answer(client, first, "ENTER", "nosuchfield", "x", "ACCTSID", ACCOUNT_1.id), Page.SHOWN,
                ACCOUNT_1_SHOWN, NO_MESSAGE);

        WebClient.Response shown = openAccount1(client);
        for (String name : List.of("Imman\u0001uel", "Imm\u00e4nuel", "\u0418\u043c\u044f", "<b>x</b>")) {
            WebClient.Response refused = followed(client, answer(client, shown, "ENTER", "ACSFNAM", name));
            assertEquals(200, refused.status(), "status for the first name " + name);
            assertEquals("First Name can have alphabets only.", exactly(refused, "ERRMSG"), "ERRMSG for " + name);
        }
        WebClient.Response longer = followed(client, answer(client, shown, "ENTER", "ACSTFCO", "7100", "ACSSTTE",
                "NYC", "ACSFNAM", "Immanuelle".repeat(4)));
        assertEquals(200, longer.status(), "status for values longer than their fields");
        assertEquals("710", exactly(longer, "ACSTFCO"), "ACSTFCO");
        assertEquals("NY", exactly(longer, "ACSSTTE"), "ACSSTTE");
        assertEquals("ImmanuelleImmanuelleImman", exactly(longer, "ACSFNAM"), "ACSFNAM");

        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        CoactupcConversation.deleteCustomer(dir, CUSTOMER_1.id);
        page(client, answer(client, asked, "F5"), Page.SAVED, IMMANUELLE, "Could not lock customer record for update");
        CoactupcConversation.deleteAccount(dir, ACCOUNT_1.id);
        page(client, answer(client, asked, "F5"), Page.FAILED, IMMANUELLE, "Could not lock account record for update");
    }

    /**
     * Clear, PA1 and PA2 sent as a terminal sends them, with no field of the screen: on the first
     * page 'No input received'; on a shown account every field arrives empty and 'Account Status
     * must be supplied.' is answered with the account number gone; no page has a button for these
     * keys.
     */
    @Test
    void clearAndThePaKeysCarryNoFieldOfTheScreen() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            page(client, keyAlone(client, first, key), Page.ASKING, number("*"), NO_INPUT);
            assertFalse(first.body().contains("data-key=\"" + key + "\""), "the page has a button for " + key);
        }
        WebClient.Response shown = openAccount1(client);
        WebClient.Response refused = followed(client, keyAlone(client, shown, "CLEAR"));
        assertEquals("Account Status must be supplied.", exactly(refused, "ERRMSG"), "ERRMSG");
        assertEquals("", exactly(refused, "ACCTSID"), "ACCTSID");
        assertEquals("*", exactly(refused, "ACSTTUS"), "ACSTTUS");
        assertNothingWritten("by Clear and the PA keys");
    }

    /**
     * The page carries every named field of the map as one element, and the keys the program
     * handles as buttons in every state: Enter, F3, F5 and F12. No input is a password field: the
     * SSN, the government id and the EFT account id are shown and typed in clear.
     */
    @Test
    void thePageCarriesEveryFieldAndEveryKeyOfTheMap() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        WebClient.Response shown = openAccount1(client);
        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        for (WebClient.Response each : List.of(first, shown, asked)) {
            for (String field : List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ACCTSID",
                    "INFOMSG", "ERRMSG", "FKEYS", "FKEY05", "FKEY12")) {
                tag(each, field);
            }
            for (String field : DETAIL_FIELDS) {
                tag(each, field);
            }
            for (String key : List.of("ENTER", "F3", "F5", "F12")) {
                assertTrue(Pattern.compile("<button\\b[^>]*data-key=\"" + key + "\"").matcher(each.body()).find(),
                        "no button for " + key);
            }
            assertFalse(each.body().contains("type=\"password\""), "a page has a password field");
            assertEquals("01/15/24", exactly(each, "CURDATE"), "CURDATE");
            assertEquals("08:30:00", exactly(each, "CURTIME"), "CURTIME");
            assertTrue(each.body().contains("Update Account") && each.body().contains("Customer Details"),
                    "the literals of the map");
        }
        assertEquals("020", exactly(shown, "ACTSSN1"), "ACTSSN1");
        assertEquals("00000000000049368437", exactly(shown, "ACSGOVT"), "ACSGOVT");
        assertEquals("0053581756", exactly(shown, "ACSEFTC"), "ACSEFTC");
    }

    /**
     * The message line and the information line. Every text of ERRMSG is an error by the color of
     * the map, 'No input received' and 'No change detected with respect to values fetched.'
     * included. After a save ERRMSG holds no text and the confirmation 'Changes committed to
     * database' stands in INFOMSG, which is never hidden.
     */
    @Test
    void theMessageLineIsAnErrorAndTheConfirmationOfASaveIsInTheInformationLine() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        assertEquals("", exactly(first, "ERRMSG"), "ERRMSG");
        page(client, answer(client, first, "ENTER"), Page.ASKING, number("*"), NO_INPUT);
        WebClient.Response shown = openAccount1(client);
        page(client, answer(client, shown, "ENTER"), Page.SHOWN, ACCOUNT_1_SHOWN, NO_CHANGE);
        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);

        WebClient.Response saved = page(client, answer(client, asked, "F5"), Page.SAVED, IMMANUELLE, NO_MESSAGE);

        assertEquals("", exactly(saved, "ERRMSG"), "ERRMSG after the save");
        assertEquals(COMMITTED, exactly(saved, "INFOMSG"), "INFOMSG after the save");
        assertFalse("error".equals(attribute(tag(saved, "ERRMSG"), "data-message-kind")),
                "the empty message line of a save is an error");
    }

    /**
     * Where the cursor is and which fields are marked. First page: the account number. A shown
     * account: the cursor position of the original is the protected account number, so the focus
     * is on the next field that can be typed into, the account status. A refusal: the first
     * refused field, and every refused field is marked, the others not. A refused country, which
     * is protected: the focus is on the next open field behind it, the area code of the first
     * phone. Validated changes: no field can be typed into and none carries the focus. A refused
     * account number is marked; a customer that is not on file does not mark it.
     */
    @Test
    void theCursorAndTheMarkingOfRefusedFields() {
        WebClient client = browser();
        WebClient.Response first = open(client);
        assertEquals("ACCTSID", focus(first), "cursor on the first page");
        WebClient.Response notANumber = page(client, answer(client, first, "ENTER", "ACCTSID", "ABC"), Page.ASKING,
                number("ABC"), NOT_A_NUMBER);
        assertTrue(markedInError(notANumber, "ACCTSID"), "a refused number is not marked");
        WebClient.Response noCustomer = followed(client, answer(client, first, "ENTER", "ACCTSID", "00000000072"));
        assertFalse(markedInError(noCustomer, "ACCTSID"), "the number is marked for a customer not on file");

        WebClient.Response shown = openAccount1(client);
        assertEquals("ACSTTUS", focus(shown), "cursor on a shown account");
        WebClient.Response refused = page(client, answer(client, shown, "ENTER", "ACRDLIM", "ABC", "ACSLNAM", "",
                "ACSSTTE", "NC"), Page.REFUSED, ACCOUNT_1_SHOWN.with("ACRDLIM", "ABC", "ACSLNAM", "*", "ACSSTTE",
                        "NC"), "Credit Limit is not valid");
        assertEquals("ACRDLIM", focus(refused), "cursor after a refusal");
        for (String field : DETAIL_FIELDS) {
            assertEquals(List.of("ACRDLIM", "ACSLNAM", "ACSSTTE", "ACSZIPC").contains(field),
                    markedInError(refused, field), field + " marked in error");
        }
        WebClient.Response asked = page(client, answer(client, shown, "ENTER", "ACSFNAM", "IMMANUELLE"),
                Page.VALIDATED, IMMANUELLE, NO_MESSAGE);
        assertEquals("", focus(asked), "cursor on validated changes");

        Shown account80 = showing(ACCOUNT_80, CUSTOMER_80);
        WebClient.Response shown80 = page(client, answer(client, first, "ENTER", "ACCTSID", ACCOUNT_80.id),
                Page.SHOWN, account80, NO_MESSAGE);
        WebClient.Response noCountry = page(client, answer(client, shown80, "ENTER", "ACSCITY", "Elsewhere"),
                Page.REFUSED, account80.with("ACSCITY", "Elsewhere", "ACSCTRY", "*"), "Country must be supplied.");
        assertEquals("ACSPH1A", focus(noCountry), "cursor for a refused country");
        assertTrue(markedInError(noCountry, "ACSCTRY"), "the country is not marked");
    }

    /**
     * A value longer than its field is cut to the length the map gives the field, for every kind
     * of field at once: names of 26 characters to 25, address lines and a city of 51 to 50, a
     * government id of 21 to 20, a group of 11 to 10, the state, the zip, the FICO score, the EFT
     * account id, the parts of the SSN, of a date and of a phone number, the two yes/no fields and
     * an amount of 16 characters. The page that asks for F5 shows each value at its full length,
     * and F5 stores it so: the three names in 25 bytes each, the three lines in 50 each, the
     * government id in 20, the group in bytes 102 to 111 of the account record.
     */
    @Test
    void aValueLongerThanItsFieldIsCutToTheLengthOfTheMapAndStoredAtFullLength() {
        String first = "FirstnameOfTwentyFiveChar";
        String middle = "MiddlenameOfTwentyFiveChr";
        String last = "LastnameOfTwentyFiveChars";
        String line1 = "Address line one of fifty characters, no. 12345678";
        String line2 = "Address line two: fifty characters too, #987654321";
        String city = "Llanfairpwllgwyngyllgogerychwyrndrobwllllantysilio";
        String governmentId = "GOVT-ID-0123456789-Z";
        WebClient client = browser();
        Shown validated = ACCOUNT_1_SHOWN.with("ACSFNAM", first, "ACSMNAM", middle, "ACSLNAM", last, "ACSADL1", line1,
                "ACSADL2", line2, "ACSCITY", city, "ACSGOVT", governmentId, "AADDGRP", "GOLDMEMBER");

        WebClient.Response asked = page(client, answer(client, openAccount1(client), "ENTER",
                "ACSFNAM", first + "x", "ACSMNAM", middle + "x", "ACSLNAM", last + "x", "ACSADL1", line1 + "x",
                "ACSADL2", line2 + "x", "ACSCITY", city + "x", "ACSGOVT", governmentId + "9", "AADDGRP",
                "GOLDMEMBERS", "ACSSTTE", "NYC", "ACSZIPC", "125469", "ACSTFCO", "7001", "ACSEFTC", "00535817569",
                "ACTSSN1", "0201", "ACTSSN2", "979", "ACTSSN3", "38889", "ACSTTUS", "YN", "ACSPFLG", "YN",
                "OPNYEAR", "20149", "OPNMON", "112", "OPNDAY", "209", "DOBYEAR", "19619", "ACSPH1A", "9081",
                "ACSPH1B", "1199", "ACSPH1C", "83109", "ACRDLIM", "+      2,020.009"),
                Page.VALIDATED, validated, NO_MESSAGE);
        page(client, answer(client, asked, "F5"), Page.SAVED, validated, NO_MESSAGE);

        String customer = record("CUSTDAT", CUSTOMER_1.id);
        assertEquals(first + middle + last + line1 + line2 + city, customer.substring(9, 234),
                "names and address lines");
        assertEquals("NY" + "USA" + "12546     " + "(908)119-8310  " + "(212)693-8684  " + "020973888" + governmentId
                + "1961-06-08" + "0053581756" + "Y" + "700", customer.substring(234, 332), "state to FICO score");
        String account = record("ACCTDAT", ACCOUNT_1.id);
        assertEquals("00000000001" + "Y" + "00000001940{" + "00000020200{" + "00000010200{" + "2014-11-20"
                + "2025-05-20" + "2025-05-20" + "00000000000{" + "00000000000{" + "GOLDMEMBER",
                account.substring(0, 112), "account record, bytes 0 to 111");
        assertOnlyWritten(ACCOUNT_1.id, CUSTOMER_1.id);
    }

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
     * The header shows the date and the time of each send, not those of the arrival: the program
     * takes the current date anew in 3100-SCREEN-INIT, which every send performs, and keeps none
     * between two keys. In one conversation, with the clock moved between the keys: the first
     * page arrives two seconds before the end of 2024 and shows 12/31/24 and 23:59:58; Enter with
     * no number, five seconds later, is answered under 01/01/25 and 00:00:03; the account is shown
     * at 00:00:41; a refusal in the afternoon shows 13:05:09; the changes validated on 7 March
     * show 03/07/25 and 08:04:05, the save a second later 08:04:06, and the first page after it
     * 08:04:07. Every answer is otherwise the answer of its key.
     */
    @Test
    void everyAnswerShowsTheDateAndTheTimeOfItsOwnSend() {
        MovableClock.moveTo("2024-12-31T23:59:58Z");
        try (WebApp moved = WebApp.start(dir, Map.of("spring.main.sources", MovableClock.class.getName()))) {
            WebClient client = browser(moved);
            WebClient.Response page = pageAt(client, client.get(FORM), "12/31/24", "23:59:58", Page.ASKING, NOTHING,
                    NO_MESSAGE);

            MovableClock.moveTo("2025-01-01T00:00:03Z");
            page = pageAt(client, answer(client, page, "ENTER"), "01/01/25", "00:00:03", Page.ASKING, number("*"),
                    NO_INPUT);

            MovableClock.moveTo("2025-01-01T00:00:41Z");
            page = pageAt(client, answer(client, page, "ENTER", "ACCTSID", ACCOUNT_1.id), "01/01/25", "00:00:41",
                    Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

            MovableClock.moveTo("2025-01-01T13:05:09Z");
            page = pageAt(client, answer(client, page, "ENTER", "ACSTFCO", "900"), "01/01/25", "13:05:09",
                    Page.REFUSED, ACCOUNT_1_SHOWN.with("ACSTFCO", "900"),
                    "FICO Score: should be between 300 and 850");

            MovableClock.moveTo("2025-03-07T08:04:05Z");
            page = pageAt(client, answer(client, page, "ENTER", "ACSTFCO", "710"), "03/07/25", "08:04:05",
                    Page.VALIDATED, ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);

            MovableClock.moveTo("2025-03-07T08:04:06Z");
            page = pageAt(client, answer(client, page, "F5"), "03/07/25", "08:04:06", Page.SAVED,
                    ACCOUNT_1_SHOWN.with("ACSTFCO", "710"), NO_MESSAGE);
            assertEquals("710", record("CUSTDAT", CUSTOMER_1.id).substring(329, 332), "FICO score on file");

            MovableClock.moveTo("2025-03-07T08:04:07Z");
            pageAt(client, answer(client, page, "ENTER"), "03/07/25", "08:04:07", Page.ASKING, NOTHING, NO_MESSAGE);
        }
    }

    /**
     * Each field that must be supplied, sent with nothing in it and sent as a space, on an account
     * the page showed with content in every field: the field alone is refused, with the whole
     * message of its edit, '*' in it, the mark and the cursor on it, every other field as fetched
     * and unmarked, and nothing written. An empty credit limit is 'Credit Limit must be
     * supplied.', not the limit that was fetched; the same for the status, the other four amounts,
     * each part of the four dates, of the SSN and of the two phone numbers, the FICO score, the
     * names, address line 1, the state, the zip, the city, the EFT account id and the primary card
     * holder flag.
     *
     * <p>In a part of a date or of a phone number, which the map fills from the right, the space
     * that is nothing supplied is one for each position of the field. One space alone is shorter
     * than the field and arrives behind zeros, which is content: the field shows the zeros, and
     * the message is that of a part that is no number, not '... must be supplied.'
     */
    @Test
    void eachRequiredFieldSentEmptyOrAsASpaceIsRefusedOnItsOwn() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        assertEquals(36, CoactupcConversation.MUST_BE_SUPPLIED.size(), "fields that must be supplied");

        for (Map.Entry<String, String> each : CoactupcConversation.MUST_BE_SUPPLIED.entrySet()) {
            String field = each.getKey();
            for (String nothing : List.of("", " ")) {
                if (nothing.equals(" ") && FILLED_FROM_THE_RIGHT.containsKey(field)) {
                    String spaces = " ".repeat(FILLED_FROM_THE_RIGHT.get(field));
                    refusedAlone(client, answer(client, shown, "ENTER", field, spaces), field, "*", each.getValue());
                    refusedAlone(client, answer(client, shown, "ENTER", field, nothing), field,
                            sentShort(field).blank(), sentShort(field).noNumber());
                    continue;
                }
                WebClient.Response refused = page(client, answer(client, shown, "ENTER", field, nothing), Page.REFUSED,
                        ACCOUNT_1_SHOWN.with(field, "*"), each.getValue());
                assertEquals(field, focus(refused), "cursor for an empty " + field);
                for (String other : DETAIL_FIELDS) {
                    assertEquals(other.equals(field), markedInError(refused, other),
                            other + " marked in error for an empty " + field);
                }
            }
        }
        assertNothingWritten("by refused empty fields");
    }

    // ------------------------------------------------------------------ fields the map fills from the right

    /**
     * One of the eighteen fields the map fills from the right, with the whole message of its edit
     * for content that is no number, and what the field shows when one character was sent for it:
     * a blank, an asterisk, the letter J. The character arrives in the last position behind zeros;
     * the page shows the content without the blank behind it.
     */
    private record SentShort(String field, String noNumber, String blank, String asterisk, String letter) {}

    /**
     * The year, month and day of the four dates (CSUTLDPY EDIT-YEAR-CCYY, EDIT-MONTH and EDIT-DAY)
     * and the area code, prefix and line number of the two phone numbers (COACTUPC
     * 1260-EDIT-US-PHONE-NUM), in the order of the edits.
     */
    private static final List<SentShort> SENT_SHORT = List.of(
            new SentShort("OPNYEAR", "Open Date must be 4 digit number.", "000", "000*", "000J"),
            new SentShort("OPNMON", "Open Date: Month must be a number between 1 and 12.", "0", "0*", "0J"),
            new SentShort("OPNDAY", "Open Date:day must be a number between 1 and 31.", "0", "0*", "0J"),
            new SentShort("EXPYEAR", "Expiry Date must be 4 digit number.", "000", "000*", "000J"),
            new SentShort("EXPMON", "Expiry Date: Month must be a number between 1 and 12.", "0", "0*", "0J"),
            new SentShort("EXPDAY", "Expiry Date:day must be a number between 1 and 31.", "0", "0*", "0J"),
            new SentShort("RISYEAR", "Reissue Date must be 4 digit number.", "000", "000*", "000J"),
            new SentShort("RISMON", "Reissue Date: Month must be a number between 1 and 12.", "0", "0*", "0J"),
            new SentShort("RISDAY", "Reissue Date:day must be a number between 1 and 31.", "0", "0*", "0J"),
            new SentShort("DOBYEAR", "Date of Birth must be 4 digit number.", "000", "000*", "000J"),
            new SentShort("DOBMON", "Date of Birth: Month must be a number between 1 and 12.", "0", "0*", "0J"),
            new SentShort("DOBDAY", "Date of Birth:day must be a number between 1 and 31.", "0", "0*", "0J"),
            new SentShort("ACSPH1A", "Phone Number 1: Area code must be A 3 digit number.", "00", "00*", "00J"),
            new SentShort("ACSPH1B", "Phone Number 1: Prefix code must be A 3 digit number.", "00", "00*", "00J"),
            new SentShort("ACSPH1C", "Phone Number 1: Line number code must be A 4 digit number.", "000", "000*",
                    "000J"),
            new SentShort("ACSPH2A", "Phone Number 2: Area code must be A 3 digit number.", "00", "00*", "00J"),
            new SentShort("ACSPH2B", "Phone Number 2: Prefix code must be A 3 digit number.", "00", "00*", "00J"),
            new SentShort("ACSPH2C", "Phone Number 2: Line number code must be A 4 digit number.", "000", "000*",
                    "000J"));

    /** The row of {@link #SENT_SHORT} for a field, or null for a field the map does not fill. */
    private static SentShort sentShort(String field) {
        return SENT_SHORT.stream().filter(each -> each.field().equals(field)).findFirst().orElse(null);
    }

    /**
     * Asserts the refusal of one field of account 1 and no other: the whole page with the field
     * showing what the program received, the whole message, the cursor in the field, the field
     * marked and no other field marked.
     */
    private static void refusedAlone(WebClient client, WebClient.Response answer, String field, String shown,
            String message) {
        WebClient.Response refused = page(client, answer, Page.REFUSED, ACCOUNT_1_SHOWN.with(field, shown), message);
        assertEquals(field, focus(refused), "cursor for " + field + " showing '" + shown + "'");
        for (String other : DETAIL_FIELDS) {
            assertEquals(other.equals(field), markedInError(refused, other),
                    other + " marked in error for " + field + " showing '" + shown + "'");
        }
    }

    /**
     * A value shorter than a part of a date or of a phone number arrives moved to the right behind
     * zeros whatever its characters are, and is then no longer "not supplied". For each of the
     * twelve parts of the four dates and the six parts of the two phone numbers, on an account
     * shown with content in every field: an asterisk alone is '000*' in a year and a line number,
     * '0*' in a month and a day, '00*' in an area code and a prefix; the letter J alone is '000J',
     * '0J' and '00J'; one blank is three zeros, one zero or two zeros and a blank, shown without
     * the blank. Each is refused with the message of content that is no number: '<date> must be 4
     * digit number.', '<date>: Month must be a number between 1 and 12.', '<date>:day must be a
     * number between 1 and 31.', '<phone>: Area code must be A 3 digit number.', '<phone>: Prefix
     * code must be A 3 digit number.' and '<phone>: Line number code must be A 4 digit number.'.
     *
     * <p>What fills the field is received as sent and nothing is put in front of it: blanks to
     * the length of the field, and an asterisk with blanks behind it to that length, are "not
     * supplied", as is a field sent with nothing in it: '*' in the field and the '... must be
     * supplied.' message of the part.
     *
     * <p>Every answer is the page of a refusal as a whole: the field alone marked and holding the
     * cursor, every other field as fetched, the 40 fields open, 'F12=Cancel' shown and 'F5=Save'
     * dark. Nothing is written.
     */
    @Test
    void shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        assertEquals(18, SENT_SHORT.size(), "fields the map fills from the right");
        assertEquals(FILLED_FROM_THE_RIGHT.keySet(),
                SENT_SHORT.stream().map(SentShort::field).collect(Collectors.toCollection(LinkedHashSet::new)),
                "fields the map fills from the right");

        for (SentShort each : SENT_SHORT) {
            String field = each.field();
            int length = FILLED_FROM_THE_RIGHT.get(field);
            String notSupplied = CoactupcConversation.MUST_BE_SUPPLIED.get(field);

            refusedAlone(client, answer(client, shown, "ENTER", field, "*"), field, each.asterisk(), each.noNumber());
            refusedAlone(client, answer(client, shown, "ENTER", field, "J"), field, each.letter(), each.noNumber());
            refusedAlone(client, answer(client, shown, "ENTER", field, " "), field, each.blank(), each.noNumber());

            refusedAlone(client, answer(client, shown, "ENTER", field, ""), field, "*", notSupplied);
            refusedAlone(client, answer(client, shown, "ENTER", field, " ".repeat(length)), field, "*", notSupplied);
            refusedAlone(client, answer(client, shown, "ENTER", field, "*" + " ".repeat(length - 1)), field, "*",
                    notSupplied);
        }
        assertNothingWritten("by parts of dates and phone numbers sent short");
    }

    // ------------------------------------------------------------------ the mark and the cursor of a refused value

    /**
     * One value, or one set of values, that an edit refuses although nothing is missing: what is
     * sent over account 1, the whole message, the fields the program marks in error (the first of
     * them, in the order of the edits, holds the cursor), and values that put it right.
     */
    private record Refusal(String message, List<String> marked, String[] typed, String[] corrected) {}

    private static Refusal refusal(String message, List<String> marked, String[] typed, String[] corrected) {
        return new Refusal(message, marked, typed, corrected);
    }

    /** One field refused for its value, and the value that puts it right. */
    private static Refusal refusal(String message, String field, String typed, String corrected) {
        return new Refusal(message, List.of(field), new String[] {field, typed}, new String[] {field, corrected});
    }

    /** The fields of a page that are marked in error, the account number first, then in the order of the map. */
    private static List<String> marked(WebClient.Response page) {
        List<String> marked = new ArrayList<>();
        if (markedInError(page, "ACCTSID")) {
            marked.add("ACCTSID");
        }
        for (String field : DETAIL_FIELDS) {
            if (markedInError(page, field)) {
                marked.add(field);
            }
        }
        return marked;
    }

    /**
     * Sends the values of a refusal over account 1 as the page shows it and asserts the answer as
     * a whole: the page of a refusal with every field showing what was sent, the whole message,
     * the fields named marked in error and no other field of the map, the cursor in the first of
     * them. The values that put it right, sent from that page, then pass every edit: the page
     * asks for F5, no field is marked any more and none holds the cursor.
     */
    private static void refusedThenCorrected(WebClient client, WebClient.Response shown, Refusal each) {
        String sent = String.join(" ", each.typed());
        WebClient.Response refused = page(client, answer(client, shown, "ENTER", each.typed()), Page.REFUSED,
                ACCOUNT_1_SHOWN.with(each.typed()), each.message());
        assertEquals(each.marked().get(0), focus(refused), "cursor for " + sent);
        assertEquals(each.marked(), marked(refused), "fields marked in error for " + sent);

        WebClient.Response asked = page(client, answer(client, refused, "ENTER", each.corrected()), Page.VALIDATED,
                ACCOUNT_1_SHOWN.with(each.corrected()), NO_MESSAGE);
        assertEquals("", focus(asked), "cursor once " + sent + " is put right");
        assertEquals(List.of(), marked(asked), "fields still marked once " + sent + " is put right");
    }

    /**
     * A status, a flag, an amount or a number that its edit refuses for its value is marked in
     * error and holds the cursor, alone: the account status and the primary card holder flag X
     * ('... must be Y or N.'); each of the five amounts ABC ('... is not valid'); the first part
     * of the SSN with a letter, as zeros, and as 666, 900 and 999; its second and third part with
     * a letter and as zeros; the FICO score with a letter, as zeros, and as 299 and 851, the two
     * numbers beside the range ('FICO Score: should be between 300 and 850'); the zip and the EFT
     * account id with a letter and as zeros. Every answer is the page of a refusal as a whole,
     * the values shown as sent, no other field marked. With the value put right (the status N, an
     * amount of 2,500.00, a FICO score of 300 and of 850, the ends of the range) the page asks
     * for F5 and nothing is marked. Nothing is written.
     */
    @Test
    void aStatusAnAmountOrANumberRefusedForItsValueIsMarkedAndHoldsTheCursor() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String ssn1 = "SSN: First 3 chars";
        String forbidden = "SSN: First 3 chars: should not be 000, 666, or between 900 and 999";
        String range = "FICO Score: should be between 300 and 850";
        String amount = "+      2,500.00";
        List<Refusal> refusals = List.of(
                refusal("Account Status must be Y or N.", "ACSTTUS", "X", "N"),
                refusal("Primary Card Holder must be Y or N.", "ACSPFLG", "X", "N"),
                refusal("Credit Limit is not valid", "ACRDLIM", "ABC", amount),
                refusal("Cash Credit Limit is not valid", "ACSHLIM", "ABC", amount),
                refusal("Current Balance is not valid", "ACURBAL", "ABC", amount),
                refusal("Current Cycle Credit Limi is not valid", "ACRCYCR", "ABC", amount),
                refusal("Current Cycle Debit Limit is not valid", "ACRCYDB", "ABC", amount),
                refusal(ssn1 + " must be all numeric.", "ACTSSN1", "12A", "123"),
                refusal(ssn1 + " must not be zero.", "ACTSSN1", "000", "001"),
                refusal(forbidden, "ACTSSN1", "666", "665"),
                refusal(forbidden, "ACTSSN1", "900", "899"),
                refusal(forbidden, "ACTSSN1", "999", "667"),
                refusal("SSN 4th & 5th chars must be all numeric.", "ACTSSN2", "9A", "45"),
                refusal("SSN 4th & 5th chars must not be zero.", "ACTSSN2", "00", "01"),
                refusal("SSN Last 4 chars must be all numeric.", "ACTSSN3", "38A8", "6789"),
                refusal("SSN Last 4 chars must not be zero.", "ACTSSN3", "0000", "0001"),
                refusal("FICO Score must be all numeric.", "ACSTFCO", "7A0", "710"),
                refusal("FICO Score must not be zero.", "ACSTFCO", "000", "710"),
                refusal(range, "ACSTFCO", "299", "300"),
                refusal(range, "ACSTFCO", "851", "850"),
                refusal("Zip must be all numeric.", "ACSZIPC", "1254A", "10001"),
                refusal("Zip must not be zero.", "ACSZIPC", "00000", "14850"),
                refusal("EFT Account Id must be all numeric.", "ACSEFTC", "00535817AB", "1234567890"),
                refusal("EFT Account Id must not be zero.", "ACSEFTC", "0000000000", "0000000001"));

        for (Refusal each : refusals) {
            refusedThenCorrected(client, shown, each);
        }
        assertNothingWritten("by refused values of the status, the flag, the amounts and the numbers");
    }

    /**
     * A part of a date that its edit refuses for its value is marked in error, and so is every
     * part the rule names; the cursor is in the first of them. For each of the four dates: a year
     * of letters ('<date> must be 4 digit number.') and of another century ('<date> : Century is
     * not valid.') marks the year; a month of 13 and of letters ('<date>: Month must be a number
     * between 1 and 12.') the month; a day of 32 and of letters ('<date>:day must be a number
     * between 1 and 31.') the day. The 31st of April ('<date>:Cannot have 31 days in this
     * month.') and the 30th of February ('<date>:Cannot have 30 days in this month.') mark the
     * month and the day, the cursor in the month. The 29th of February of 2023 and of 1900
     * ('<date>:Not a leap year.Cannot have 29 days in this month.') marks the year, the month and
     * the day, the cursor in the year. No part of another date is marked. With the date put right
     * (the 31st of May, the 30th of March, the 29th of February 2020) the page asks for F5 and
     * nothing is marked. Nothing is written.
     */
    @Test
    void aPartOfADateRefusedForItsValueIsMarkedWithEveryPartItsRuleNames() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] dates = {{"Open Date", "OPNYEAR", "OPNMON", "OPNDAY"},
            {"Expiry Date", "EXPYEAR", "EXPMON", "EXPDAY"}, {"Reissue Date", "RISYEAR", "RISMON", "RISDAY"},
            {"Date of Birth", "DOBYEAR", "DOBMON", "DOBDAY"}};

        for (String[] date : dates) {
            String name = date[0];
            String year = date[1];
            String month = date[2];
            String day = date[3];
            String noMonth = name + ": Month must be a number between 1 and 12.";
            String noDay = name + ":day must be a number between 1 and 31.";
            String noLeapYear = name + ":Not a leap year.Cannot have 29 days in this month.";
            List<Refusal> refusals = List.of(
                    refusal(name + " must be 4 digit number.", year, "ABCD", "2001"),
                    refusal(name + " : Century is not valid.", year, "1899", "1999"),
                    refusal(noMonth, month, "13", "12"),
                    refusal(noMonth, month, "AB", "01"),
                    refusal(noDay, day, "32", "28"),
                    refusal(noDay, day, "AB", "01"),
                    refusal(name + ":Cannot have 31 days in this month.", List.of(month, day),
                            new String[] {month, "04", day, "31"}, new String[] {month, "05", day, "31"}),
                    refusal(name + ":Cannot have 30 days in this month.", List.of(month, day),
                            new String[] {month, "02", day, "30"}, new String[] {month, "03", day, "30"}),
                    refusal(noLeapYear, List.of(year, month, day),
                            new String[] {year, "2023", month, "02", day, "29"},
                            new String[] {year, "2020", month, "02", day, "29"}),
                    refusal(noLeapYear, List.of(year, month, day),
                            new String[] {year, "1900", month, "02", day, "29"},
                            new String[] {year, "2000", month, "02", day, "29"}));
            for (Refusal each : refusals) {
                refusedThenCorrected(client, shown, each);
            }
        }
        assertNothingWritten("by refused dates");
    }

    /**
     * The parts of a date are edited one after the other, and each rule marks the parts it names
     * whatever an earlier one found. For each of the four dates: a month left empty beside a day
     * of 31 is answered '<date> : Month must be supplied.', the month and the day marked, the
     * cursor in the month, which shows no '*' because the rule of 31 days marks it as wrong. A
     * year left empty beside the 30th of February is answered '<date> : Year must be supplied.',
     * the year showing '*', all three parts marked, the cursor in the year. A year of letters
     * beside a day of 32 is answered '<date> must be 4 digit number.', the year and the day
     * marked and the month not, the cursor in the year. No part of another date is marked.
     * Nothing is written.
     */
    @Test
    void theRulesOfADateMarkEveryPartTheyNameBesideAnEmptyOrRefusedPart() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] dates = {{"Open Date", "OPNYEAR", "OPNMON", "OPNDAY"},
            {"Expiry Date", "EXPYEAR", "EXPMON", "EXPDAY"}, {"Reissue Date", "RISYEAR", "RISMON", "RISDAY"},
            {"Date of Birth", "DOBYEAR", "DOBMON", "DOBDAY"}};

        for (String[] date : dates) {
            String name = date[0];
            String year = date[1];
            String month = date[2];
            String day = date[3];

            WebClient.Response noMonth = page(client, answer(client, shown, "ENTER", month, "", day, "31"),
                    Page.REFUSED, ACCOUNT_1_SHOWN.with(month, "", day, "31"), name + " : Month must be supplied.");
            assertEquals(month, focus(noMonth), "cursor for an empty month beside a day of 31");
            assertEquals(List.of(month, day), marked(noMonth), "marked for an empty month beside a day of 31");

            WebClient.Response noYear = page(client,
                    answer(client, shown, "ENTER", year, "", month, "02", day, "30"), Page.REFUSED,
                    ACCOUNT_1_SHOWN.with(year, "*", month, "02", day, "30"), name + " : Year must be supplied.");
            assertEquals(year, focus(noYear), "cursor for an empty year beside the 30th of February");
            assertEquals(List.of(year, month, day), marked(noYear),
                    "marked for an empty year beside the 30th of February");

            WebClient.Response letters = page(client, answer(client, shown, "ENTER", year, "ABCD", day, "32"),
                    Page.REFUSED, ACCOUNT_1_SHOWN.with(year, "ABCD", day, "32"), name + " must be 4 digit number.");
            assertEquals(year, focus(letters), "cursor for a year of letters beside a day of 32");
            assertEquals(List.of(year, day), marked(letters), "marked for a year of letters beside a day of 32");
        }
        assertNothingWritten("by refused dates");
    }

    /**
     * A country on file that is not letters is refused with any change, 'Country can have
     * alphabets only.': the country, which is protected, is the one field marked and shows what is
     * on file; the cursor, which the program puts in it, is on the next field that can be typed
     * into, the area code of the first phone. Nothing is written.
     */
    @Test
    void aCountryOnFileThatIsNotLettersIsTheOneFieldMarked() {
        WebClient client = browser();
        Shown account81 = showing(ACCOUNT_81, CUSTOMER_81);
        WebClient.Response shown = page(client, answer(client, open(client), "ENTER", "ACCTSID", ACCOUNT_81.id),
                Page.SHOWN, account81, NO_MESSAGE);

        WebClient.Response refused = page(client, answer(client, shown, "ENTER", "ACSCITY", "Elsewhere"),
                Page.REFUSED, account81.with("ACSCITY", "Elsewhere"), "Country can have alphabets only.");

        assertEquals("ACSPH1A", focus(refused), "cursor for a refused country");
        assertEquals(List.of("ACSCTRY"), marked(refused), "fields marked in error");
        assertNothingWritten("by a refused country");
    }

    /**
     * A name, a city or a state that its edit refuses for its value is marked in error and holds
     * the cursor, alone: a first name with a digit, a middle name with a period, a last name
     * with an apostrophe and a city with digits ('... can have alphabets only.'), a state with a
     * digit ('State can have alphabets only.') and a state that is no code of the table ('State:
     * is not a valid state code'). A state and a zip that are each valid but do not belong
     * together ('Invalid zip code for state') mark both, whichever of the two was sent, and the
     * cursor is in the state: NC with the zip on file, and the zip 90210 with the state on file.
     * With the value put right the page asks for F5 and nothing is marked. Nothing is written.
     */
    @Test
    void aNameACityOrAStateRefusedForItsValueIsMarkedAndAStateWithItsZip() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        List<String> stateAndZip = List.of("ACSSTTE", "ACSZIPC");
        List<Refusal> refusals = List.of(
                refusal("First Name can have alphabets only.", "ACSFNAM", "Immanuel2", "Mary Ann"),
                refusal("Middle Name can have alphabets only.", "ACSMNAM", "J.", "van der"),
                refusal("Last Name can have alphabets only.", "ACSLNAM", "O'Connell", "de la Cruz"),
                refusal("City can have alphabets only.", "ACSCITY", "Area 51", "West Bernita"),
                refusal("State can have alphabets only.", List.of("ACSSTTE"), new String[] {"ACSSTTE", "N1"},
                        new String[] {"ACSSTTE", "NC", "ACSZIPC", "27601"}),
                refusal("State: is not a valid state code", List.of("ACSSTTE"), new String[] {"ACSSTTE", "ZZ"},
                        new String[] {"ACSSTTE", "NC", "ACSZIPC", "28999"}),
                refusal("Invalid zip code for state", stateAndZip, new String[] {"ACSSTTE", "NC"},
                        new String[] {"ACSSTTE", "NC", "ACSZIPC", "27601"}),
                refusal("Invalid zip code for state", stateAndZip, new String[] {"ACSZIPC", "90210"},
                        new String[] {"ACSZIPC", "14850"}));

        for (Refusal each : refusals) {
            refusedThenCorrected(client, shown, each);
        }
        assertNothingWritten("by refused names, cities and states");
    }

    /**
     * A part of a phone number that its edit refuses for its value is marked in error and holds
     * the cursor, alone, for both numbers: an area code with a letter ('<phone>: Area code must be
     * A 3 digit number.'), of zeros ('<phone>: Area code cannot be zero') and one that is no code
     * of the table, 373 ('<phone>: Not valid North America general purpose area code'); a prefix
     * with a letter ('<phone>: Prefix code must be A 3 digit number.') and of zeros ('<phone>:
     * Prefix code cannot be zero'); a line number with a letter ('<phone>: Line number code must
     * be A 4 digit number.') and of zeros ('<phone>: Line number code cannot be zero'). No part of
     * the other number is marked. With the part put right the page asks for F5 and nothing is
     * marked. Nothing is written.
     */
    @Test
    void aPartOfAPhoneNumberRefusedForItsValueIsMarkedAndHoldsTheCursor() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);
        String[][] phones = {{"Phone Number 1", "ACSPH1A", "ACSPH1B", "ACSPH1C"},
            {"Phone Number 2", "ACSPH2A", "ACSPH2B", "ACSPH2C"}};

        for (String[] phone : phones) {
            String name = phone[0];
            List<Refusal> refusals = List.of(
                    refusal(name + ": Area code must be A 3 digit number.", phone[1], "9A8", "646"),
                    refusal(name + ": Area code cannot be zero", phone[1], "000", "201"),
                    refusal(name + ": Not valid North America general purpose area code", phone[1], "373", "989"),
                    refusal(name + ": Prefix code must be A 3 digit number.", phone[2], "11A", "005"),
                    refusal(name + ": Prefix code cannot be zero", phone[2], "000", "999"),
                    refusal(name + ": Line number code must be A 4 digit number.", phone[3], "83A0", "0077"),
                    refusal(name + ": Line number code cannot be zero", phone[3], "0000", "9999"));
            for (Refusal each : refusals) {
                refusedThenCorrected(client, shown, each);
            }
        }
        assertNothingWritten("by refused parts of phone numbers");
    }

    /**
     * F12 leaves the mark of an SSN part its edit refused: with the first part 666 on the screen,
     * F12 shows the account as on file with no message, the stored 020 in the field, and the field
     * still marked with the cursor in it.
     */
    @Test
    void f12LeavesARefusedSsnPartMarked() {
        WebClient client = browser();
        WebClient.Response shown = openAccount1(client);

        WebClient.Response canceled = page(client, answer(client, shown, "F12", "ACTSSN1", "666", "ACSTFCO", "900"),
                Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);

        assertTrue(markedInError(canceled, "ACTSSN1"), "the first part of the SSN is not marked");
        assertFalse(markedInError(canceled, "ACSTFCO"), "the FICO score is still marked");
        assertEquals("ACTSSN1", focus(canceled), "cursor");
    }
}
