package carddemo.web.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.ScreenCatalog;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.harness.contract.WebClient;
import carddemo.web.HostileInput;
import carddemo.web.data.CardRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.MapConformance;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The application shell over HTTP, shown on the demonstration page: who may reach which route,
 * the session, the one layout with its field fragments, the error page and the static files.
 */
class ApplicationShellTest {

    static {
        System.setProperty("carddemo.harness.application", DemoApplication.class.getName());
    }

    private static final List<String> METHODS = List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    private static final String DEMO = "/cards/update";
    private static final String FRAGILE = "/cards/view";
    private static final String LEAVING = "/admin/users/delete";

    private static final String CARD_1 = "4000000000000001";
    private static final String CARD_2 = "4000000000000002";

    private static WebApp app;
    private static Path dir;

    @BeforeAll
    static void start() throws Exception {
        dir = Files.createTempDirectory(Path.of("target"), "shell-data");
        seed();
        app = WebApp.start(dir);
    }

    /** Two cards of two accounts, as every test of a save starts. */
    @BeforeEach
    void seedCards() {
        seed();
    }

    private static void seed() {
        ScreenData data = new ScreenData(dir);
        for (String[] card : new String[][] {{CARD_1, "00000000011", "FIRST CARD"}, {CARD_2, "00000000022", "SECOND CARD"}}) {
            CardRecord record = new CardRecord();
            record.setNumber(card[0]);
            record.setAccountId(card[1]);
            record.setCvvCode("123");
            record.setEmbossedName(card[2]);
            record.setExpirationDate(new StoredDate("2026-07-31"));
            record.setActiveStatus("Y");
            data.add(ScreenData.File.CARDDAT, record.encode());
        }
        data.write();
    }

    private static String nameOf(String cardNumber) {
        return new CardRepository(new DataFiles(dir.toString())).read(cardNumber).record().getEmbossedName().strip();
    }

    private static String state(WebClient.Response page) {
        Matcher state = Pattern.compile("name=\"state\" value=\"([^\"]*)\"").matcher(page.body());
        assertTrue(state.find(), "the page carries its state");
        return state.group(1);
    }

    /** Sends a page back: its state, the key, and what was typed. */
    private static WebClient.Response send(WebClient c, WebClient.Response page, String key, Map<String, String> typed) {
        return send(c, page, key, typed, DEMO);
    }

    private static WebClient.Response send(WebClient c, WebClient.Response page, String key, Map<String, String> typed,
            String url) {
        Map<String, String> form = new LinkedHashMap<>(typed);
        form.put("state", state(page));
        form.put("key", key);
        return c.send("POST", url, WebClient.encode(form));
    }

    @AfterAll
    static void stop() {
        app.close();
    }

    private static WebClient client() {
        return new WebClient(app.baseUrl());
    }

    private static WebClient signedOn(String user, String type) {
        WebClient c = client();
        assertEquals(200, c.get("/demo/sign-on?user=" + user + "&type=" + type).status());
        return c;
    }

    private static List<Map<String, Object>> routes(String access) {
        List<Map<String, Object>> out = new ArrayList<>();
        ScreenCatalog catalog = ScreenCatalog.get();
        for (String program : catalog.screens().keySet()) {
            String expected = switch (program) {
                case "COSGN00C", "COACTVWC", "COACTUPC", "COCRDLIC", "COCRDSLC", "COCRDUPC" -> "open";
                case "COADM01C", "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C" -> "admin";
                default -> "signon";
            };
            if (expected.equals(access)) {
                out.add(Map.of("program", program, "url", catalog.url(program)));
            }
        }
        return out;
    }

    private static String body(String method) {
        return method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS") ? null : "key=ENTER&OPTION=1";
    }

    private static Map<String, String> attributes(String html, String field) {
        Matcher tag = Pattern.compile("<(\\w+)\\b([^>]*\\bdata-field=\"" + field + "\"[^>]*)>").matcher(html);
        assertTrue(tag.find(), "field " + field + " is on the page");
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("<tag>", tag.group(1));
        Matcher a = Pattern.compile("([\\w:-]+)(?:=\"([^\"]*)\")?").matcher(tag.group(2));
        while (a.find()) {
            attributes.put(a.group(1), a.group(2) == null ? "" : a.group(2));
        }
        assertFalse(tag.find(), "field " + field + " is on the page once");
        return attributes;
    }

    /** Seventeen routes: six open, five for administrators, six for signed-on users. */
    @Test
    void theRouteTableHasTheThreeKindsOfRoute() {
        assertEquals(6, routes("open").size());
        assertEquals(5, routes("admin").size());
        assertEquals(6, routes("signon").size());
    }

    /** The two menus, which transfer to the sign-on program with nothing when they are started without sign-on. */
    private static final List<String> MENUS = List.of("/menu", "/admin");

    /**
     * Asserts the refusal of a request without sign-on to a route that hands its start over: a
     * redirect to the sign-on route that starts no session and, followed, arrives at the sign-on
     * screen handed over by the program that was asked for, with the key of the request.
     */
    private static void assertStartHandedOver(WebClient.Response r, String program, String key, String what) {
        assertEquals(303, r.status(), what);
        assertTrue(r.location().startsWith("/signon?from="), what + " leads to " + r.location());
        assertFalse(r.location().contains(program), what + ": what is handed over is readable in the address");
        assertEquals("", r.body(), what);
        assertTrue(r.headers().getOrDefault("set-cookie", List.of()).isEmpty(), what + " starts no session");
        WebClient.Response signOn = client().get(r.location());
        assertEquals(200, signOn.status(), what);
        assertEquals("COSGN00C", signOn.program(), what);
        assertEquals("HANDED OVER BY " + program + " WITH " + key, signOn.field("ERRMSG"), what);
    }

    /**
     * Without signing on, every route that is not open leads to the sign-on screen, for every
     * method, and no page of the route is shown. A menu leads there with nothing handed over.
     * Every other route hands over its program as the caller, with Enter for a request that
     * only asks for the address.
     */
    @Test
    void withoutSignOnEveryClosedRouteRedirectsToSignOnForEveryMethod() {
        List<Map<String, Object>> closed = new ArrayList<>(routes("signon"));
        closed.addAll(routes("admin"));
        int handingOver = 0;
        for (Map<String, Object> route : closed) {
            String url = (String) route.get("url");
            for (String method : METHODS) {
                WebClient.Response r = client().send(method, url, body(method));
                String what = method + " " + url;
                if (MENUS.contains(url)) {
                    assertEquals(303, r.status(), what);
                    assertEquals("/signon", r.location(), what);
                    assertEquals("", r.body(), what);
                    assertTrue(r.headers().getOrDefault("set-cookie", List.of()).isEmpty(), what + " starts no session");
                } else {
                    assertStartHandedOver(r, (String) route.get("program"), "ENTER", what);
                    handingOver++;
                }
            }
        }
        assertEquals(9 * METHODS.size(), handingOver, "nine programs hand their start over");
        WebClient.Response fromMenu = client().get("/signon");
        assertEquals("", fromMenu.field("ERRMSG"), "the sign-on screen a menu leads to was handed nothing");
    }

    /**
     * A route that hands its start over hands over the key it was started with: the key a POST
     * names, Clear, PA1 and PA2 among them, an unknown key for a POST that names none, one that
     * is no key or one in lower case, and Enter for every request that is not a POST, whatever
     * it carries. A menu hands over nothing with any key.
     */
    @Test
    void aStartWithoutSignOnHandsOverItsKey() {
        record Start(String method, String body, String key) {}
        List<Start> starts = List.of(new Start("POST", "key=F3", "F3"), new Start("POST", "key=F5", "F5"),
                new Start("POST", "key=F24&USRIDIN=USER0001", "F24"), new Start("POST", "key=ENTER", "ENTER"),
                new Start("POST", "key=f24&USRIDIN=USER0001", "UNKNOWN"), new Start("POST", "key=enter", "UNKNOWN"),
                new Start("POST", "key=CLEAR", "CLEAR"), new Start("POST", "key=PA1", "PA1"),
                new Start("POST", "key=PA2", "PA2"), new Start("POST", "key=clear", "UNKNOWN"),
                new Start("POST", "key=PA3", "UNKNOWN"),
                new Start("POST", "key=F99", "UNKNOWN"), new Start("POST", "", "UNKNOWN"),
                new Start("POST", "key=", "UNKNOWN"), new Start("POST", "USRIDIN=USER0001", "UNKNOWN"),
                new Start("GET", null, "ENTER"), new Start("PUT", "key=F3", "ENTER"), new Start("DELETE", "key=F3", "ENTER"));
        for (Start start : starts) {
            String what = start.method() + " '" + start.body() + "'";
            assertStartHandedOver(client().send(start.method(), "/admin/users", start.body()), "COUSR00C", start.key(), what);
            assertStartHandedOver(client().send(start.method(), "/bill-payment", start.body()), "COBIL00C", start.key(), what);
            for (String menu : MENUS) {
                assertEquals("/signon", client().send(start.method(), menu, start.body()).location(), what + " " + menu);
            }
        }
        assertStartHandedOver(client().get("/transactions?key=F3"), "COTRN00C", "ENTER", "an address cannot press a key");
    }

    /**
     * What a refused start hands over is for the sign-on screen and for nobody signed on: a
     * signed-on user who opens the address is handed nothing, and no other screen takes it.
     */
    @Test
    void aStartHandedOverIsForTheSignOnScreenOnly() {
        String location = client().get("/transactions").location();
        assertTrue(location.startsWith("/signon?from="), location);
        assertEquals("", signedOn("USER0001", "U").get(location).field("ERRMSG"));
        assertEquals("PAGE 1 NO CONTEXT", client().get(DEMO + location.substring("/signon".length())).field("INFOMSG"));
        assertEquals("", client().get("/signon?from=COTRN00C").field("ERRMSG"), "a hand-over cannot be made up");
    }

    /** An open route is never sent to sign-on; one whose screen does not exist answers with the error page. */
    @Test
    void openRoutesAreLetThroughForEveryMethod() {
        for (Map<String, Object> route : routes("open")) {
            if (List.of(DEMO, FRAGILE, "/signon").contains(route.get("url"))) {
                continue;
            }
            for (String method : METHODS) {
                WebClient.Response r = client().send(method, (String) route.get("url"), body(method));
                assertEquals(404, r.status(), method + " " + route.get("url"));
            }
        }
        assertEquals(200, client().get(DEMO).status());
        assertEquals(200, client().send("POST", DEMO, "key=ENTER").status());
    }

    /** A regular user is sent from every administration route to the main menu, for every method. */
    @Test
    void aRegularUserIsRefusedEveryAdministrationRoute() {
        WebClient user = signedOn("USER0001", "U");
        for (Map<String, Object> route : routes("admin")) {
            for (String method : METHODS) {
                WebClient.Response r = user.send(method, (String) route.get("url"), body(method));
                assertEquals(303, r.status(), method + " " + route.get("url"));
                assertEquals("/menu", r.location(), method + " " + route.get("url"));
            }
        }
        for (Map<String, Object> route : routes("signon")) {
            assertEquals(404, user.get((String) route.get("url")).status(), "let through: " + route.get("url"));
        }
    }

    /**
     * Only the type A opens the administration routes. A user whose type on file is neither A nor
     * U, a lower-case a among them, is sent to the main menu like a regular user.
     */
    @Test
    void aUserOfAnotherTypeIsRefusedEveryAdministrationRoute() {
        for (String type : List.of("X", "a", "%20")) {
            WebClient user = signedOn("TYPEX001", type);
            for (Map<String, Object> route : routes("admin")) {
                for (String method : List.of("GET", "POST")) {
                    WebClient.Response r = user.send(method, (String) route.get("url"), body(method));
                    assertEquals(303, r.status(), type + " " + method + " " + route.get("url"));
                    assertEquals("/menu", r.location(), type + " " + method + " " + route.get("url"));
                }
            }
            assertEquals(404, user.get("/transactions").status(), type + " is let through to a screen for signed-on users");
        }
    }

    /** An administrator is let through to every route: to the one page that stands there, else to the error page. */
    @Test
    void anAdministratorIsLetThroughEverywhere() {
        WebClient admin = signedOn("ADMIN001", "A");
        List<Map<String, Object>> all = new ArrayList<>(routes("admin"));
        all.addAll(routes("signon"));
        for (Map<String, Object> route : all) {
            for (String method : List.of("GET", "POST")) {
                int shown = route.get("url").equals(LEAVING) ? 200 : 404;
                assertEquals(shown, admin.send(method, (String) route.get("url"), body(method)).status(),
                        method + " " + route.get("url"));
            }
        }
    }

    /**
     * A program that runs with nobody signed on hands over to the main menu, as Card Update
     * does on F3: from then on the routes for signed-on users are let through as for a regular
     * user, the administration routes lead to the main menu, and leaving for the sign-on screen
     * closes them all again. A transfer that hands over nothing opens nothing.
     */
    @Test
    void aHandoverByNobodySignedOnOpensTheRoutesOfARegularUser() {
        WebClient c = client();
        WebClient.Response page = c.get(DEMO);
        assertEquals("/signon", c.get("/menu").location());
        assertEquals("/menu", c.get("/demo/transfer?to=COMEN01C").location());
        assertEquals("/signon", c.get("/menu").location(), "nothing was handed over");

        WebClient.Response handed = send(c, page, "F3", Map.of());

        assertTrue(handed.location().startsWith("/menu?from="), handed.location());
        assertEquals(404, c.follow(handed).status(), "let through to the menu, which this application does not have");
        for (Map<String, Object> route : routes("signon")) {
            for (String method : METHODS) {
                assertEquals(404, c.send(method, (String) route.get("url"), body(method)).status(),
                        "let through: " + method + " " + route.get("url"));
            }
        }
        for (Map<String, Object> route : routes("admin")) {
            for (String method : METHODS) {
                WebClient.Response r = c.send(method, (String) route.get("url"), body(method));
                assertEquals(303, r.status(), method + " " + route.get("url"));
                assertEquals("/menu", r.location(), method + " " + route.get("url"));
            }
        }
        assertEquals("PAGE 1 COMEN01C", c.get(DEMO).field("INFOMSG"), "this user arrives as from the main menu");

        assertEquals("/signon", c.get("/demo/transfer?to=COSGN00C").location());
        assertEquals("/signon", c.get("/menu").location(), "the session has ended");
        assertEquals("/signon", c.get(handed.location()).location(), "the hand-over opens nothing by itself");
    }

    /** Another spelling of a closed URL does not get past the check. */
    @Test
    void otherSpellingsOfAUrlAreNotAWayIn() {
        for (String path : List.of("/admin/%75sers", "/admin/users;x=1", "/admin/./users", "/menu?x=1", "/admin/users/../users")) {
            WebClient.Response r = client().get(path);
            assertTrue(r.status() == 303 && r.location().split("\\?")[0].equals("/signon") || r.status() == 400 || r.status() == 404,
                    path + " answered " + r.status());
            assertNull(r.program(), path);
        }
        assertStartHandedOver(client().get("/admin/%75sers"), "COUSR00C", "ENTER", "/admin/%75sers");
        assertEquals(303, client().get("/menu?x=1").status());
        assertEquals("/signon", client().get("/menu?x=1").location());
    }

    /** The session cookie is HttpOnly and SameSite=Lax, and no session id is ever put in a URL. */
    @Test
    void theSessionTravelsInACookieOnly() {
        WebClient c = client();
        WebClient.Response r = c.get("/demo/sign-on?user=USER0001&type=U");
        String cookie = r.headers().get("set-cookie").get(0);
        assertTrue(cookie.startsWith("JSESSIONID="), cookie);
        assertTrue(cookie.contains("HttpOnly"), cookie);
        assertTrue(cookie.contains("SameSite=Lax"), cookie);
        WebClient.Response redirect = c.get("/demo/transfer?to=COCRDSLC&card=" + CARD_1);
        assertTrue(redirect.location().startsWith("/cards/view?from="), redirect.location());
        assertFalse(redirect.location().toLowerCase().contains("jsessionid"));
        WebClient.Response page = client().get(DEMO);
        assertFalse(page.body().toLowerCase().contains("jsessionid"));
    }

    /** Signing on changes the session id; the old cookie, and after sign-off the new one, open nothing. */
    @Test
    void signOnChangesTheSessionIdAndSignOffEndsTheSession() {
        WebClient c = client();
        c.get("/demo/sign-on?user=USER0001&type=U");
        String first = c.cookies().get("JSESSIONID");
        c.get("/demo/sign-on?user=USER0002&type=U");
        String second = c.cookies().get("JSESSIONID");
        assertNotEquals(first, second);
        WebClient old = client();
        old.cookies().put("JSESSIONID", first);
        assertStartHandedOver(old.get("/transactions"), "COTRN00C", "ENTER", "the session id from before sign-on");
        assertEquals(404, c.get("/transactions").status(), "signed on: let through to the screen");
        assertEquals("/signon", c.get("/demo/transfer?to=COSGN00C").location());
        WebClient afterExit = client();
        afterExit.cookies().put("JSESSIONID", second);
        assertStartHandedOver(afterExit.get("/transactions"), "COTRN00C", "ENTER", "the session id that was signed off");
    }

    /** The root of the application leads to the sign-on route. */
    @Test
    void theRootRedirectsToSignOn() {
        WebClient.Response r = client().get("/");
        assertTrue(r.isRedirect());
        assertEquals("/signon", r.location(), "redirects name their target without host, so the URL's parameters survive");
    }

    /** A page has the document basics and loads only its own stylesheet, script and icon. */
    @Test
    void aPageUsesTheSharedLayout() {
        String html = client().get(DEMO).body();
        assertTrue(html.contains("<html lang=\"en\">"));
        assertTrue(html.contains("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"));
        assertTrue(html.contains("<title>Demonstration - CardDemo</title>"));
        assertTrue(html.contains("<link rel=\"stylesheet\" href=\"/css/carddemo.css\">"));
        assertTrue(html.contains("<link rel=\"icon\" type=\"image/svg+xml\" href=\"/favicon.svg\">"));
        assertTrue(html.contains("<script src=\"/js/keys.js\" defer></script>"));
        assertFalse(Pattern.compile("(?:src|href|action)=\"(?:https?:)?//").matcher(html).find(), "nothing from another host");
        assertFalse(Pattern.compile("<script(?![^>]*\\bsrc=)[^>]*>\\s*\\S").matcher(html).find(), "no inline script");
        assertFalse(Pattern.compile("\\son\\w+=").matcher(html).find(), "no inline event handler");
        assertEquals(1, html.split("<form\\b", -1).length - 1);
        assertTrue(html.contains("<form class=\"screen\" method=\"post\" action=\"/cards/update\""));
    }

    /** Every field and every literal of the map is on the page, each field exactly once, on every kind of page. */
    @Test
    void everyFieldAndLiteralOfTheMapIsOnThePage() {
        WebClient c = client();
        WebClient.Response first = c.get(DEMO);
        MapConformance.assertPage(DemoApplication.PROGRAM, first.body());
        MapConformance.assertForm(DemoApplication.PROGRAM, new DemoForm().fields());
        assertEquals("COCRDUPC", first.field("PGMNAME"));
        assertEquals("CCUP", first.field("TRNNAME"));
        assertEquals("AWS Mainframe Modernization", first.field("TITLE01"));
        assertEquals("CardDemo", first.field("TITLE02"));
        assertEquals("01/15/24", first.field("CURDATE"));
        assertEquals("08:30:00", first.field("CURTIME"));
        assertEquals("PAGE 1 NO CONTEXT", first.field("INFOMSG"));
        WebClient.Response fetched = send(c, first, "ENTER", Map.of("CARDSID", CARD_1));
        MapConformance.assertPage(DemoApplication.PROGRAM, fetched.body());
        MapConformance.assertPage(DemoApplication.PROGRAM, send(c, fetched, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "x")).body());
        MapConformance.assertPage(DemoApplication.PROGRAM, send(c, first, "F9", Map.of()).body());
    }

    /**
     * How a screen starts: without a session and without hand-over it has no context; a signed-on
     * user arrives as from the menu that offers the screen, here the main menu, an administrator
     * too; a page sent back without valid state is not received and the screen starts again.
     */
    @Test
    void startWithoutContextFromTheMenuAndAfterLostState() {
        assertEquals("PAGE 1 NO CONTEXT", client().get(DEMO).field("INFOMSG"));
        assertEquals("PAGE 1 COMEN01C", signedOn("USER0001", "U").get(DEMO).field("INFOMSG"));
        assertEquals("PAGE 1 COMEN01C", signedOn("ADMIN001", "A").get(DEMO).field("INFOMSG"));
        assertEquals("PAGE 1 STATE LOST", client().send("POST", DEMO, "key=ENTER&CARDSID=" + CARD_1).field("INFOMSG"));
        assertEquals("PAGE 1 STATE LOST", client().send("POST", DEMO, "key=F5&state=AAAA&CRDNAME=x").field("INFOMSG"));
        WebClient anonymous = client();
        WebClient.Response page = anonymous.get(DEMO);
        WebClient user = signedOn("USER0001", "U");
        assertEquals("PAGE 1 STATE LOST", send(user, page, "ENTER", Map.of("CARDSID", CARD_1)).field("INFOMSG"),
                "a page made before sign-on is not this user's page");
    }

    /** An input has a label a person reads, its length, and the name of its field; BMS names are not shown. */
    @Test
    void inputsAreLabeledAndSized() {
        String html = client().get(DEMO).body();
        Map<String, String> card = attributes(html, "CARDSID");
        assertEquals("input", card.get("<tag>"));
        assertEquals("text", card.get("type"));
        assertEquals("CARDSID", card.get("name"));
        assertEquals("f-CARDSID", card.get("id"));
        assertEquals("16", card.get("maxlength"));
        assertEquals("16", card.get("size"));
        assertTrue(html.contains("<label for=\"f-CARDSID\">Card Number       :</label>"));
        assertTrue(html.contains("<label for=\"f-EXPMON\" class=\"for-reader\">Expiry month</label>"));
        assertFalse(card.containsKey("aria-label"));
        assertFalse(card.containsKey("aria-invalid"));
        String visible = html.replaceAll("<[^>]*>", " ");
        for (String name : List.of("CARDSID", "CRDNAME", "EXPMON", "ACCTSID", "ERRMSG")) {
            assertFalse(visible.contains(name), name + " appears as text");
        }
    }

    /** A protected field is a read-only input or not an input; a hidden one shows nothing. */
    @Test
    void protectedAndHiddenFields() {
        String html = client().get(DEMO).body();
        Map<String, String> account = attributes(html, "ACCTSID");
        assertEquals("input", account.get("<tag>"));
        assertEquals("readonly", account.get("readonly"));
        assertFalse(attributes(html, "CARDSID").containsKey("readonly"));
        Map<String, String> day = attributes(html, "EXPDAY");
        assertEquals("span", day.get("<tag>"));
        assertEquals("hidden", day.get("hidden"));
        Map<String, String> keys = attributes(html, "FKEYSC");
        assertEquals("hidden", keys.get("hidden"));
        assertFalse(html.contains("F5=Save F12=Cancel"), "hidden content is not in the page");
        assertFalse(attributes(html, "FKEYS").containsKey("hidden"));
        assertEquals("ENTER=Process F3=Exit", client().get(DEMO).field("FKEYS"));
        Map<String, String> message = attributes(html, "ERRMSG");
        assertEquals("p", message.get("<tag>"));
        assertFalse(message.containsKey("data-message-kind"), "an empty message line has no kind");
    }

    /** Every named input of a page with the value the page holds in it, the state included. */
    private static Map<String, String> inputs(WebClient.Response page) {
        Map<String, String> shown = new LinkedHashMap<>();
        Matcher input = Pattern.compile("<input\\b[^>]*\\bname=\"([^\"]*)\"[^>]*>").matcher(page.body());
        while (input.find()) {
            Matcher value = Pattern.compile("\\bvalue=\"([^\"]*)\"").matcher(input.group());
            shown.put(input.group(1), value.find() ? value.group(1) : "");
        }
        return shown;
    }

    /** Sends a page of the sign-on route back as a browser does: every input as the page holds it, and what was typed over it. */
    private static WebClient.Response sendBack(WebClient c, WebClient.Response page, Map<String, String> typed) {
        Map<String, String> form = inputs(page);
        form.putAll(typed);
        form.put("key", "ENTER");
        return c.send("POST", "/signon", WebClient.encode(form));
    }

    /**
     * A hidden input never holds its content. Empty while the field holds nothing, it holds the
     * same mark after any password was received, and neither the page nor its state shows the
     * password. Sent back as the page holds it the field delivers the password again; emptied
     * it delivers nothing; typed over it delivers what was typed.
     */
    @Test
    void aHiddenInputHoldsAMarkAndDeliversWhatTheFieldHeld() {
        WebClient c = client();
        WebClient.Response first = c.get("/signon");
        Map<String, String> password = attributes(first.body(), "PASSWD");
        assertEquals("input", password.get("<tag>"));
        assertEquals("password", password.get("type"));
        assertEquals("", password.get("value"), "a hidden field that holds nothing");
        assertEquals("8", password.get("maxlength"));

        WebClient.Response kept = sendBack(c, first, Map.of("USERID", "", "PASSWD", "PASSWORD"));
        assertEquals("Wrong Password. Try again ...", kept.field("ERRMSG"), "no user id: refused");
        assertEquals("_________", attributes(kept.body(), "PASSWD").get("value"));
        assertEquals("password", attributes(kept.body(), "PASSWD").get("type"));
        assertFalse(kept.body().contains("PASSWORD"), "the password is in the page");
        WebClient.Response short2 = sendBack(client(), first, Map.of("USERID", "", "PASSWD", "XY"));
        assertEquals("_________", attributes(short2.body(), "PASSWD").get("value"), "the mark is the same for any password");

        WebClient.Response untouched = sendBack(c, kept, Map.of("USERID", "USER0001"));
        assertTrue(untouched.isRedirect() && untouched.location().startsWith("/menu?from="),
                "the kept password is delivered again: " + untouched.status() + " " + untouched.location());

        WebClient other = client();
        kept = sendBack(other, other.get("/signon"), Map.of("USERID", "", "PASSWD", "PASSWORD"));
        WebClient.Response erased = sendBack(other, kept, Map.of("USERID", "USER0001", "PASSWD", ""));
        assertEquals("Wrong Password. Try again ...", erased.field("ERRMSG"), "an emptied field delivers nothing");
        assertEquals("", attributes(erased.body(), "PASSWD").get("value"), "and the field then holds nothing");
        WebClient.Response typedOver = sendBack(other, kept, Map.of("USERID", "USER0001", "PASSWD", "________"));
        assertEquals("Wrong Password. Try again ...", typedOver.field("ERRMSG"), "eight underscores are a password that was typed");
        assertEquals("_________", attributes(typedOver.body(), "PASSWD").get("value"));
        Map<String, String> without = inputs(kept);
        without.remove("PASSWD");
        without.put("USERID", "USER0001");
        without.put("key", "ENTER");
        assertTrue(other.send("POST", "/signon", WebClient.encode(without)).isRedirect(),
                "a page sent back without the field delivers what the field held");
    }

    /**
     * Exactly one field that can be typed into has the cursor; the program can move it. The
     * attribute is written {@code autofocus=""}, so the word stands in the page once, also for a
     * reader that counts the word and not the tags.
     */
    @Test
    void exactlyOneInputHasTheCursor() {
        WebClient c = client();
        WebClient.Response first = c.get(DEMO);
        assertEquals(1, first.body().split(" autofocus=", -1).length - 1);
        assertEquals(1, first.body().split("autofocus", -1).length - 1, "the word stands once in the page");
        assertEquals("", attributes(first.body(), "CARDSID").get("autofocus"), "the first field that can be typed into");
        String canceled = send(c, first, "F12", Map.of()).body();
        assertEquals(1, canceled.split(" autofocus=", -1).length - 1);
        assertEquals(1, canceled.split("autofocus", -1).length - 1, "the word stands once in the page");
        assertEquals("", attributes(canceled, "ACCTSID").get("autofocus"));
        assertFalse(attributes(canceled, "ACCTSID").containsKey("readonly"));
        assertFalse(client().get("/signon").body().contains("autofocus=\"autofocus\""), "the sign-on page");
        assertEquals(1, client().get("/signon").body().split("autofocus", -1).length - 1, "the sign-on page");
    }

    /**
     * Every key has a button: those the program handles with what they do, Enter first, so it is
     * the form's default; the others, which the program answers as invalid keys, in a group of
     * their own. With the key script switched off every key can still be sent.
     */
    @Test
    void everyKeyIsAButton() {
        String html = client().get(DEMO).body();
        List<String> keys = new ArrayList<>();
        Matcher m = Pattern.compile("<button type=\"submit\" name=\"key\" value=\"(\\w+)\" data-key=\"(\\w+)\">([^<]*)</button>").matcher(html);
        while (m.find()) {
            assertEquals(m.group(1), m.group(2));
            keys.add(m.group(2) + "|" + m.group(3));
        }
        assertEquals(List.of("ENTER|ENTER Process", "F3|F3 Exit", "F5|F5 Save", "F12|F12 Cancel"), keys.subList(0, 4));
        assertEquals(List.of("F1|F1", "F2|F2", "F4|F4", "F6|F6", "F7|F7", "F8|F8", "F9|F9", "F10|F10", "F11|F11", "F13|F13",
                "F14|F14", "F15|F15", "F16|F16", "F17|F17", "F18|F18", "F19|F19", "F20|F20", "F21|F21", "F22|F22", "F23|F23",
                "F24|F24"), keys.subList(4, keys.size()));
        assertEquals(25, html.split("<button\\b", -1).length - 1);
        assertTrue(html.indexOf("<details class=\"other-keys\">") > html.indexOf("data-key=\"F12\""));
        assertTrue(html.indexOf("<details class=\"other-keys\">") < html.indexOf("data-key=\"F1\""));
    }

    /** What was typed is echoed as the program received it: the month zero-filled, the rest as typed. */
    @Test
    void inputIsEchoedAsReceived() {
        WebClient c = client();
        WebClient.Response page = send(c, c.get(DEMO), "ENTER",
                Map.of("CRDNAME", "  Ann \"O'Neil\" <b>", "CRDSTCD", "y", "EXPMON", "9"));
        assertEquals("y", page.field("CRDSTCD"));
        assertEquals("09", page.field("EXPMON"));
        assertTrue(page.body().contains("value=\"  Ann &quot;O&#39;Neil&quot; &lt;b&gt;\""), "markup in input is escaped");
        assertEquals("PAGE 2 KEY ENTER CARD", page.field("INFOMSG"));
        assertEquals("info", attributes(page.body(), "ERRMSG").get("data-message-kind"));
        assertEquals("Details shown", page.field("ERRMSG"));
    }

    /** A field the program marks in error says so to assistive technology and the message is an error. */
    @Test
    void aFieldInErrorIsMarked() {
        WebClient c = client();
        WebClient.Response page = send(c, c.get(DEMO), "ENTER", Map.of("EXPMON", "x"));
        Map<String, String> month = attributes(page.body(), "EXPMON");
        assertEquals("true", month.get("aria-invalid"));
        assertTrue(month.containsKey("autofocus"));
        assertEquals("0x", month.get("value"));
        assertEquals("error", attributes(page.body(), "ERRMSG").get("data-message-kind"));
        assertEquals("Card expiry month must be numeric", page.field("ERRMSG"));
        assertTrue(page.body().contains("class=\"field in-error\""));
    }

    /** Enter with a card number shows the card; F5 writes the new name to that card and says so as a success. */
    @Test
    void aFetchedCardIsSaved() {
        WebClient c = client();
        WebClient.Response fetched = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        assertEquals("FIRST CARD", fetched.field("CRDNAME"));
        assertEquals("00000000011", fetched.field("ACCTSID"));
        assertEquals("07", fetched.field("EXPMON"));
        assertEquals("2026", fetched.field("EXPYEAR"));
        assertEquals("Details of selected card shown above", fetched.field("ERRMSG"));
        WebClient.Response saved = send(c, fetched, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "Ann", "EXPMON", "9"));
        assertEquals("Changes committed to database", saved.field("ERRMSG"));
        assertEquals("success", attributes(saved.body(), "ERRMSG").get("data-message-kind"));
        assertEquals("ANN", nameOf(CARD_1));
        assertEquals("2026-09-31", new CardRepository(new DataFiles(dir.toString())).read(CARD_1).record().getExpirationDate().text());
        assertEquals("SECOND CARD", nameOf(CARD_2));
        assertEquals("readonly", attributes(saved.body(), "CRDNAME").get("readonly"));
        assertFalse(attributes(saved.body(), "FKEYSC").containsKey("hidden"));
        assertEquals("F5=Save F12=Cancel", saved.field("FKEYSC"));
    }

    /** After a save the fields are protected and a value posted for them anyway is ignored. */
    @Test
    void aValuePostedForAProtectedFieldIsIgnored() {
        WebClient c = client();
        WebClient.Response fetched = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        WebClient.Response saved = send(c, fetched, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "Ann"));
        assertEquals("readonly", attributes(saved.body(), "CRDNAME").get("readonly"));
        WebClient.Response after = send(c, saved, "ENTER", Map.of("CRDNAME", "ZZ9", "ACCTSID", "ZZ9", "EXPDAY", "ZZ9", "FKEYS", "ZZ9"));
        assertEquals("", after.field("CRDNAME"));
        assertEquals("", after.field("ACCTSID"));
        assertEquals("", after.field("EXPDAY"));
        assertEquals("ENTER=Process F3=Exit", after.field("FKEYS"));
        WebClient.Response again = send(c, saved, "F5", Map.of("CARDSID", CARD_2, "CRDNAME", "ZZ9"));
        assertEquals("No card was fetched for this page", again.field("ERRMSG"));
        assertEquals("ANN", nameOf(CARD_1));
        assertEquals("SECOND CARD", nameOf(CARD_2));
    }

    /** Two tabs of one session edit two cards: each save writes its own card with its own change. */
    @Test
    void twoTabsSaveTheirOwnRecords() {
        WebClient c = client();
        WebClient.Response tabA = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        WebClient.Response tabB = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_2));
        WebClient.Response savedA = send(c, tabA, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "Alpha"));
        assertEquals("PAGE 3 KEY F5 CARD " + CARD_1, savedA.field("INFOMSG"));
        assertEquals("ALPHA", nameOf(CARD_1));
        assertEquals("SECOND CARD", nameOf(CARD_2), "saving the first tab does not touch the second tab's card");
        WebClient.Response savedB = send(c, tabB, "F5", Map.of("CARDSID", CARD_2, "CRDNAME", "Beta"));
        assertEquals("Changes committed to database", savedB.field("ERRMSG"));
        assertEquals("ALPHA", nameOf(CARD_1));
        assertEquals("BETA", nameOf(CARD_2));
    }

    /** A save posted with the key of another record than the one the page fetched changes nothing. */
    @Test
    void aSaveForAnotherKeyIsRefused() {
        WebClient c = client();
        WebClient.Response fetched = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        WebClient.Response refused = send(c, fetched, "F5", Map.of("CARDSID", CARD_2, "CRDNAME", "Mallory"));
        assertEquals("The card number is not the one that was fetched", refused.field("ERRMSG"));
        assertEquals("error", attributes(refused.body(), "ERRMSG").get("data-message-kind"));
        assertEquals("FIRST CARD", nameOf(CARD_1));
        assertEquals("SECOND CARD", nameOf(CARD_2));
    }

    /** A save of a card that someone else changed since the page showed it changes nothing. */
    @Test
    void aSaveOfACardChangedMeanwhileIsRefused() {
        WebClient mine = client();
        WebClient.Response fetched = send(mine, mine.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        WebClient other = client();
        WebClient.Response theirs = send(other, other.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        assertEquals("Changes committed to database",
                send(other, theirs, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "Theirs")).field("ERRMSG"));
        WebClient.Response stale = send(mine, fetched, "F5", Map.of("CARDSID", CARD_1, "CRDNAME", "Mine"));
        assertEquals("Record changed by some one else. Please review", stale.field("ERRMSG"));
        assertEquals("THEIRS", nameOf(CARD_1));
    }

    /** A save sent without the page's state, or with state that is not ours, is not received: nothing is written. */
    @Test
    void aSaveWithoutValidStateWritesNothing() {
        WebClient c = client();
        WebClient.Response fetched = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1));
        String state = state(fetched);
        for (String sent : List.of("", "AAAA", state.substring(0, state.length() - 3))) {
            WebClient.Response r = c.send("POST", DEMO,
                    WebClient.encode(Map.of("key", "F5", "state", sent, "CARDSID", CARD_1, "CRDNAME", "Mallory")));
            assertEquals("PAGE 1 STATE LOST", r.field("INFOMSG"), sent);
        }
        assertEquals("PAGE 1 STATE LOST",
                c.send("POST", DEMO, WebClient.encode(Map.of("key", "F5", "CARDSID", CARD_1, "CRDNAME", "Mallory"))).field("INFOMSG"));
        assertEquals("FIRST CARD", nameOf(CARD_1));
    }

    /**
     * A success the program sets without a text marks the empty message line as a success: the
     * line says nothing and carries the kind. Every other empty line has none.
     */
    @Test
    void aSuccessWithoutATextMarksTheEmptyMessageLine() {
        WebClient c = client();
        WebClient.Response first = c.get(DEMO);
        assertFalse(attributes(first.body(), "ERRMSG").containsKey("data-message-kind"), "an empty message line has no kind");
        WebClient.Response done = send(c, first, "F17", Map.of());
        assertEquals("PAGE 2 KEY F17 CARD", done.field("INFOMSG"));
        assertEquals("", done.field("ERRMSG"));
        assertEquals("success", attributes(done.body(), "ERRMSG").get("data-message-kind"));
        assertTrue(done.body().contains("data-message-kind=\"success\"></p>"), "the marked line is an empty element");
    }

    /** A card that does not exist gets its message, as an error. */
    @Test
    void aCardThatIsNotThere() {
        WebClient c = client();
        WebClient.Response page = send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", "4999999999999999"));
        assertEquals("Did not find cards for this search condition", page.field("ERRMSG"));
        assertEquals("error", attributes(page.body(), "ERRMSG").get("data-message-kind"));
    }

    /** A key the screen does not handle, and a key that is no key, get the invalid-key message as an error. */
    @Test
    void anUnhandledKeyGetsTheInvalidKeyMessage() {
        for (String key : List.of("F9", "F24", "F99", "<script>")) {
            WebClient c = client();
            WebClient.Response page = send(c, c.get(DEMO), key, Map.of());
            assertEquals(200, page.status(), key);
            assertEquals("Invalid key pressed. Please see below...", page.field("ERRMSG"), key);
            assertEquals("error", attributes(page.body(), "ERRMSG").get("data-message-kind"), key);
        }
    }

    /**
     * Clear, PA1 and PA2 bring no field of the page: sent with a card number and a name typed all
     * the same, they are answered as invalid keys with nothing received and nothing echoed, where
     * a key that is no key brings the fields back. The answering page has no button for the three.
     */
    @Test
    void clearAndTheAttentionKeysBringNoFieldOfThePage() {
        for (String key : List.of("CLEAR", "PA1", "PA2")) {
            WebClient c = client();
            WebClient.Response page = send(c, c.get(DEMO), key, Map.of("CARDSID", CARD_1, "CRDNAME", "Mallory"));
            assertEquals(200, page.status(), key);
            assertEquals("Invalid key pressed. Please see below...", page.field("ERRMSG"), key);
            assertEquals("error", attributes(page.body(), "ERRMSG").get("data-message-kind"), key);
            assertEquals("PAGE 2 KEY " + key + " CARD", page.field("INFOMSG"), key);
            assertEquals("", page.field("CARDSID"), key);
            assertEquals("", page.field("CRDNAME"), key);
            assertFalse(page.body().contains("data-key=\"" + key + "\""), key + " has a button");
            assertEquals(25, page.body().split("<button\\b", -1).length - 1, key);
        }
        WebClient c = client();
        WebClient.Response page = send(c, c.get(DEMO), "PA3", Map.of("CARDSID", CARD_1, "CRDNAME", "Mallory"));
        assertEquals("Invalid key pressed. Please see below...", page.field("ERRMSG"));
        assertEquals("PAGE 2 KEY UNKNOWN CARD " + CARD_1, page.field("INFOMSG"));
        assertEquals(CARD_1, page.field("CARDSID"));
        assertEquals("Mallory", page.field("CRDNAME"));
    }

    /**
     * A page sent back with no key at all, or with a blank one, is answered as an invalid key and
     * not as Enter: the card number it carries is received, and no card is fetched.
     */
    @Test
    void aPageSentBackWithoutAKeyIsNotAnsweredAsEnter() {
        for (String key : Arrays.asList(null, "", "   ")) {
            String sent = key == null ? "no key" : "key '" + key + "'";
            WebClient c = client();
            Map<String, String> form = new LinkedHashMap<>();
            form.put("state", state(c.get(DEMO)));
            form.put("CARDSID", CARD_1);
            if (key != null) {
                form.put("key", key);
            }
            WebClient.Response page = c.send("POST", DEMO, WebClient.encode(form));
            assertEquals(200, page.status(), sent);
            assertEquals("Invalid key pressed. Please see below...", page.field("ERRMSG"), sent);
            assertEquals("error", attributes(page.body(), "ERRMSG").get("data-message-kind"), sent);
            assertEquals("PAGE 2 KEY UNKNOWN CARD " + CARD_1, page.field("INFOMSG"), sent);
            assertEquals("", page.field("ACCTSID"), sent + ": the card was fetched");
        }
        WebClient c = client();
        assertEquals("FIRST CARD", send(c, c.get(DEMO), "ENTER", Map.of("CARDSID", CARD_1)).field("CRDNAME"),
                "the same page sent back with Enter fetches the card");
    }

    /** A transfer redirects to the target's URL and the target shows what was handed over, in each tab its own. */
    @Test
    void aTransferArrivesWithItsHandover() {
        WebClient c = client();
        WebClient.Response toNine = c.get("/demo/transfer?to=COCRDUPC&card=4000000000000009");
        WebClient.Response toEight = c.get("/demo/transfer?to=COCRDUPC&card=4000000000000008");
        assertEquals(302, toNine.status());
        assertTrue(toNine.location().startsWith("/cards/update?from="), toNine.location());
        assertFalse(toNine.location().contains("4000000000000009"));
        assertEquals("PAGE 1 COCRDLIC 4000000000000009", c.follow(toNine).field("INFOMSG"));
        assertEquals("PAGE 1 COCRDLIC 4000000000000008", c.follow(toEight).field("INFOMSG"));
        assertEquals("PAGE 1 COCRDLIC 4000000000000009", c.follow(toNine).field("INFOMSG"));
        assertEquals("PAGE 1 NO CONTEXT", c.get(DEMO).field("INFOMSG"));
        assertEquals("PAGE 1 NO CONTEXT", c.get(DEMO + "?from=COCRDLIC").field("INFOMSG"), "a hand-over cannot be made up");
        WebClient.Response bare = c.get("/demo/transfer?to=COCRDUPC");
        assertEquals("/cards/update", bare.location());
        assertEquals("PAGE 1 NO CONTEXT", c.follow(bare).field("INFOMSG"));
        WebClient.Response page = c.follow(toNine);
        assertTrue(page.body().contains("action=\"/cards/update\""), "the page posts to the screen's own URL");
        assertTrue(send(c, page, "F3", Map.of()).location().startsWith("/menu?from="), "F3 hands over to the menu");
    }

    /**
     * What a page was handed goes on with a transfer that sets no number, through the page as
     * the browser sends it back: the card the page arrived with, in each tab its own, also after
     * the page was shown again; a page that arrived with none hands on none.
     */
    @Test
    void theNumbersAPageWasHandedGoOnWithItsTransfer() {
        WebClient c = client();
        WebClient.Response nine = c.follow(c.get("/demo/transfer?to=COCRDUPC&card=4000000000000009"));
        WebClient.Response eight = c.follow(c.get("/demo/transfer?to=COCRDUPC&card=4000000000000008"));

        WebClient.Response onNine = send(c, nine, "F6", Map.of());
        assertTrue(onNine.location().startsWith("/cards/update?from="), onNine.location());
        assertEquals("PAGE 1 COCRDUPC 4000000000000009", c.follow(onNine).field("INFOMSG"));
        assertEquals("PAGE 1 COCRDUPC 4000000000000008", c.follow(send(c, eight, "F6", Map.of())).field("INFOMSG"));

        WebClient.Response again = send(c, send(c, nine, "F9", Map.of()), "F12", Map.of());
        assertEquals("PAGE 3 KEY F12 CARD", again.field("INFOMSG"));
        WebClient.Response secondRound = c.follow(send(c, again, "F6", Map.of()));
        assertEquals("PAGE 1 COCRDUPC 4000000000000009", secondRound.field("INFOMSG"), "after two more pages");
        assertEquals("PAGE 1 COCRDUPC 4000000000000009", c.follow(send(c, secondRound, "F6", Map.of())).field("INFOMSG"),
                "and on from the page it led to");

        assertEquals("PAGE 1 COCRDUPC", c.follow(send(c, c.get(DEMO), "F6", Map.of())).field("INFOMSG"));
        WebClient user = signedOn("USER0001", "U");
        assertEquals("PAGE 1 COCRDUPC", user.follow(send(user, user.get(DEMO), "F6", Map.of())).field("INFOMSG"));
    }

    /**
     * A program that makes its user a regular user before it transfers changes the session's
     * user and nothing else: the session and the user id stay, pages made before are still this
     * user's, and the administration routes now lead to the main menu.
     */
    @Test
    void anAdministratorMadeARegularUserKeepsTheSessionAndLosesTheAdministrationRoutes() {
        WebClient c = signedOn("ADMIN001", "A");
        String session = c.cookies().get("JSESSIONID");
        WebClient.Response page = c.get(DEMO);
        assertEquals(200, c.get(LEAVING).status(), "an administrator before");

        assertEquals(200, c.get("/demo/regular-user").status());

        assertEquals(session, c.cookies().get("JSESSIONID"), "the session is the same");
        for (Map<String, Object> route : routes("admin")) {
            for (String method : METHODS) {
                WebClient.Response r = c.send(method, (String) route.get("url"), body(method));
                assertEquals(303, r.status(), method + " " + route.get("url"));
                assertEquals("/menu", r.location(), method + " " + route.get("url"));
            }
        }
        assertEquals("PAGE 2 KEY F9 CARD", send(c, page, "F9", Map.of()).field("INFOMSG"), "a page made before is still this user's");
        assertEquals(session, c.cookies().get("JSESSIONID"));
    }

    /** No input makes the page fail: every request gets a page of the application. */
    @Test
    void hostileRequestsGetAPage() {
        List<String> bodies = List.of("", "key=ENTER", "key=", "CARDSID=" + "9".repeat(5000),
                "key=ENTER&EXPMON=%E6%97%A5%E6%9C%AC&CRDNAME=%F0%9F%98%80&CRDSTCD=%00%07%0D%0A",
                "state=" + "A".repeat(4000) + "&key=F5", "state=%00&NOSUCHFIELD=x&id=1", "key=ENTER&key=F3&CARDSID=1&CARDSID=2");
        for (String body : bodies) {
            WebClient.Response r = client().send("POST", DEMO, body);
            assertEquals(200, r.status(), body);
            assertEquals("COCRDUPC", r.program(), body);
        }
        assertEquals(200, client().get(DEMO + "?x=%00&key=F5&page=-1&id=%27").status());
    }

    /**
     * Hostile input sent back to a page the screen showed, in every state of the conversation,
     * is received and still gets a page: on the first page, with a card fetched and after a save.
     * Each payload answers a page of its own conversation.
     */
    @Test
    void hostileAnswersToAShownPageAreReceivedAndGetAPage() {
        Supplier<HostileInput.Shown> first = HostileInput.anonymous(app.baseUrl(), DEMO);
        assertEquals("PAGE 2 KEY ENTER CARD -1.5",
                first.get().answer(DEMO, "ENTER", Map.of("CARDSID", "-1.5")).page().field("INFOMSG"),
                "an answer that carries the page's state is received");
        HostileInput.assertEveryAnswerGetsAPage("COCRDUPC", DEMO, first);

        Supplier<HostileInput.Shown> fetched = () -> first.get().answer(DEMO, "ENTER", Map.of("CARDSID", CARD_1));
        assertEquals("FIRST CARD", fetched.get().page().field("CRDNAME"));
        HostileInput.assertEveryAnswerGetsAPage("COCRDUPC", DEMO, fetched);

        seed();
        Supplier<HostileInput.Shown> saved = () -> fetched.get().answer(DEMO, "F5", Map.of("CRDNAME", "Ann"));
        assertEquals("Changes committed to database", saved.get().page().field("ERRMSG"));
        HostileInput.assertEveryAnswerGetsAPage("COCRDUPC", DEMO, saved);
        assertEquals("ANN", nameOf(CARD_1));
        assertEquals("SECOND CARD", nameOf(CARD_2), "no hostile answer reached another record");
    }

    /** The same save sent again and again from one page gets a page every time and writes once. */
    @Test
    void aRepeatedSaveGetsAPageEveryTime() {
        HostileInput.Shown fetched = HostileInput.anonymous(app.baseUrl(), DEMO).get()
                .answer(DEMO, "ENTER", Map.of("CARDSID", CARD_1));
        assertEquals("Changes committed to database", fetched.answer(DEMO, "F5", Map.of("CRDNAME", "Ann")).page().field("ERRMSG"));
        for (int i = 0; i < 3; i++) {
            WebClient.Response repeated = fetched.answer(DEMO, "F5", Map.of("CRDNAME", "Bob")).page();
            assertEquals(200, repeated.status());
            assertEquals("Record changed by some one else. Please review", repeated.field("ERRMSG"));
        }
        assertEquals("ANN", nameOf(CARD_1));
    }

    /**
     * A page that converts what it receives without checking it passes every request that carries
     * no page state, because it never receives those; sent back to a page it showed, the same
     * input breaks it, and the check says so.
     */
    @Test
    void hostileAnswersCatchAPageThatFailsOnInput() {
        assertEquals(200, client().send("POST", FRAGILE, "key=ENTER&ACCTSID=A").status(), "not received: no state");
        Supplier<HostileInput.Shown> shown = HostileInput.anonymous(app.baseUrl(), FRAGILE);
        assertEquals("ACCOUNT 42", shown.get().answer(FRAGILE, "ENTER", Map.of("ACCTSID", "42")).page().field("INFOMSG"));
        List<String> problems = HostileInput.problems("COCRDSLC", FRAGILE, shown);
        assertTrue(problems.contains("a letter with key 'ENTER' -> 500"), problems.toString());
        assertTrue(problems.contains("nothing with key 'F3' -> 500"), problems.toString());
        assertFalse(problems.contains("a digit with key 'ENTER' -> 500"), problems.toString());
    }

    /** A conversation that does not get to the screen's page is reported: nothing sent would be received. */
    @Test
    void hostileAnswersNeedThePageToBeShown() {
        assertEquals(List.of("before nothing with key 'ENTER' the page of COCRDSLC was not shown (status 404, page of null),"
                + " so nothing sent back would be received"),
                HostileInput.problems("COCRDSLC", FRAGILE, HostileInput.anonymous(app.baseUrl(), "/no-such-page")));
        assertEquals(List.of("before nothing with key 'ENTER' the page of COCRDSLC was not shown (status 200, page of COCRDUPC),"
                + " so nothing sent back would be received"),
                HostileInput.problems("COCRDSLC", FRAGILE, HostileInput.anonymous(app.baseUrl(), DEMO)));
        assertEquals(List.of("before nothing with key 'ENTER' the page of COUSR03C was not shown (status 404, page of null),"
                + " so nothing sent back would be received"),
                HostileInput.problems("COUSR03C", LEAVING, HostileInput.signedOn(app.baseUrl(), "USER0001", "PASSWORD", LEAVING)),
                "a regular user is not shown an administration page");
    }

    /**
     * On a screen whose F3 leaves the application, every payload still reaches the screen: the
     * session F3 ends is its own. The failing save arm behind F5 is found for every kind of text,
     * although F3 is sent before it.
     */
    @Test
    void hostileAnswersReachTheScreenAlsoAfterAnExitKey() {
        Supplier<HostileInput.Shown> admin = HostileInput.signedOn(app.baseUrl(), "ADMIN001", "PASSWORD", LEAVING);
        HostileInput.Shown one = admin.get();
        assertEquals("FIRST PAGE", one.page().field("INFOMSG"));
        WebClient.Response left = one.client().send("POST", LEAVING, WebClient.encode(Map.of("key", "F3", "state", state(one.page()))));
        assertEquals("/signon", left.location());
        WebClient.Response afterExit = one.client().send("POST", LEAVING,
                WebClient.encode(Map.of("key", "F5", "state", state(one.page()))));
        assertStartHandedOver(afterExit, "COUSR03C", "F5", "in the session that F3 ended, F5 is refused before it reaches the screen");

        List<String> problems = HostileInput.problems("COUSR03C", LEAVING, admin);
        List<String> failingSaves = List.of("nothing", "blanks", "a letter", "a digit", "negative and decimal", "over-long digits",
                "letters and symbols", "characters outside Latin-1", "accented characters", "control characters").stream()
                .map(text -> text + " with key 'F5' -> 500").toList();
        assertEquals(failingSaves, problems);
    }

    /** The sign-on a conversation starts with must succeed; a wrong password stops the check at once. */
    @Test
    void aConversationThatCannotSignOnFails() {
        AssertionError refused = assertThrows(AssertionError.class,
                () -> HostileInput.signedOn(app.baseUrl(), "ADMIN001", "WRONG", LEAVING).get());
        assertTrue(refused.getMessage().startsWith("the sign-on screen did not take ADMIN001 on (status 200)"), refused.getMessage());
    }

    /** An unknown address shows the application's error page with status 404. */
    @Test
    void anUnknownAddressShowsTheErrorPage() {
        for (String method : List.of("GET", "POST", "PUT", "DELETE")) {
            WebClient.Response r = client().send(method, "/no-such-page", body(method));
            assertEquals(404, r.status(), method);
            assertTrue(r.body().contains("<title>Page not found - CardDemo</title>"), method);
            assertTrue(r.body().contains("<link rel=\"stylesheet\" href=\"/css/carddemo.css\">"), method);
            assertTrue(r.body().contains("There is no page at this address."), method);
            assertTrue(r.body().contains("<a href=\"/signon\">Go to the sign-on screen</a>"), method);
            assertFalse(r.body().contains("Whitelabel"), method);
        }
        assertEquals(404, client().get("/error").status());
    }

    /** A method a page does not take shows the error page with status 405. */
    @Test
    void aMethodThePageDoesNotTakeShowsTheErrorPage() {
        WebClient.Response r = client().send("POST", "/css/carddemo.css", "key=ENTER");
        assertEquals(405, r.status());
        assertTrue(r.body().contains("<title>Method Not Allowed - CardDemo</title>"));
        assertTrue(r.body().contains("The request could not be accepted."));
    }

    /** An unexpected failure shows the error page with status 500 and nothing of the failure itself. */
    @Test
    void anUnexpectedFailureShowsTheErrorPageWithoutDetails() {
        WebClient.Response r = client().get("/demo/failure");
        assertEquals(500, r.status());
        assertTrue(r.body().contains("<title>Internal Server Error - CardDemo</title>"));
        assertTrue(r.body().contains("The request could not be completed."));
        assertFalse(r.body().contains("nobody expected"), "the failure's own text is not shown");
        assertFalse(r.body().contains("IllegalStateException"));
        assertFalse(r.body().contains("\tat "));
        assertFalse(r.body().contains("Whitelabel"));
    }

    /** A page that is not a mapped screen carries its text in an element marked data-plain-text. */
    @Test
    void aPlainTextPage() {
        WebClient.Response r = client().get("/demo/text");
        assertEquals(200, r.status());
        assertTrue(r.body().contains("<p class=\"plain-text\" data-plain-text=\"\">Thank you for using CardDemo application...</p>")
                || r.body().contains("<p class=\"plain-text\" data-plain-text>Thank you for using CardDemo application...</p>"));
        assertNull(r.program());
    }

    /**
     * Data a program sends to the terminal as it is gets a page that keeps every blank: one
     * element marked data-plain-text, a pre, holding the characters exactly, the blanks before,
     * between and behind them included. The page is not a screen and has nothing to send back,
     * and the stylesheet keeps the blanks and lets the line wrap.
     */
    @Test
    void aPageOfTerminalDataKeepsEveryBlank() {
        WebClient c = client();
        WebClient.Response r = c.get("/demo/terminal-data");
        assertEquals(200, r.status());
        assertNull(r.program());
        assertFalse(r.body().contains("data-field="), "the page has no field of a map");
        assertFalse(r.body().contains("name=\"state\""), "the page has nothing to send back");
        assertFalse(r.body().contains("<form"), "the page has no form");
        Matcher text = Pattern.compile("<(\\w+)\\b[^>]*\\sdata-plain-text[^>]*>([^<]*)</(\\w+)>").matcher(r.body());
        assertTrue(text.find(), "the page shows no plain text");
        assertEquals("pre", text.group(1));
        assertEquals("pre", text.group(3));
        assertEquals(134, DemoApplication.TERMINAL_DATA.length());
        assertEquals("    COCRDUPC" + " ".repeat(50) + "A &lt;B&gt; &amp; C  " + " ".repeat(61), text.group(2));
        assertFalse(text.find(), "the page shows more than one plain text");
        assertTrue(r.body().contains("<title>CardDemo - CardDemo</title>"));

        String css = c.get("/css/carddemo.css").body();
        Matcher rule = Pattern.compile("pre\\.plain-text\\s*\\{([^}]*)}").matcher(css);
        assertTrue(rule.find(), "the stylesheet has no rule for the element");
        assertTrue(rule.group(1).contains("white-space: pre-wrap;"), rule.group(1));
    }

    /** The stylesheet, the key script and the icon are served by the application itself. */
    @Test
    void staticFilesAreServed() {
        WebClient c = client();
        assertEquals(200, c.get("/css/carddemo.css").status());
        assertEquals(200, c.get("/favicon.svg").status());
        WebClient.Response script = c.get("/js/keys.js");
        assertEquals(200, script.status());
        for (String forbidden : List.of("fetch(", "XMLHttpRequest", "sendBeacon", "WebSocket", "location.", "submit(", "createElement")) {
            assertFalse(script.body().contains(forbidden), "the key script makes no request: " + forbidden);
        }
    }
}
