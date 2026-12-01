package carddemo.web.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.web.screen.FunctionKey;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;
import tools.jackson.databind.json.JsonMapper;

/**
 * The route table the application runs on is the one the screen tests are written against: the
 * same URL, transaction, access rule and keys for each of the seventeen programs, and the header
 * captions and key legend of each program's BMS map.
 */
class RouteTableTest {

    private final Routes routes = new Routes(JsonMapper.builder().build());

    @SuppressWarnings("unchecked")
    private static Map<String, Object> resource(String name) throws Exception {
        try (InputStream in = RouteTableTest.class.getResourceAsStream(name)) {
            return (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    /** Every program has the URL, transaction, access rule and handled keys the screen tests expect. */
    @Test
    @SuppressWarnings("unchecked")
    void routesAreThoseTheScreenTestsExpect() throws Exception {
        Map<String, Object> table = resource("/harness/routes.json");
        List<Map<String, Object>> expected = (List<Map<String, Object>>) table.get("routes");
        assertEquals(17, expected.size());
        assertEquals(expected.stream().map(r -> r.get("program")).toList(),
                routes.all().stream().map(Route::program).toList());
        for (Map<String, Object> r : expected) {
            Route route = routes.of((String) r.get("program"));
            assertEquals(r.get("url"), route.url(), route.program());
            assertEquals(r.get("transid"), route.transaction(), route.program());
            assertEquals(r.get("access"), route.access().name().toLowerCase(Locale.ROOT), route.program());
            assertEquals(r.get("keys_handled"), route.keys().stream().map(k -> k.key().name()).toList(), route.program());
            Map<String, String> advertised = (Map<String, String>) r.get("keys_advertised");
            for (Route.Key key : route.keys()) {
                assertEquals(advertised.getOrDefault(key.key().name(), ""), key.label(), route.program() + " " + key.key());
            }
            assertEquals(Optional.of(route), routes.atPath(route.url()));
        }
        assertEquals(table.get("signon_program"), routes.signOn().program());
        assertEquals(table.get("root"), routes.signOn().url());
    }

    /** The header captions and the key legend of every route are literals of the program's BMS map. */
    @Test
    @SuppressWarnings("unchecked")
    void captionsAndLegendsAreThoseOfTheMaps() throws Exception {
        Map<String, Object> screens = (Map<String, Object>) resource("/harness/registry.json").get("screens");
        for (Route route : routes.all()) {
            List<Map<String, Object>> literals =
                    (List<Map<String, Object>>) ((Map<String, Object>) screens.get(route.program())).get("literals");
            assertEquals(4, route.captions().size(), route.program());
            for (String caption : route.captions()) {
                assertTrue(literals.stream().anyMatch(l -> caption.equals(l.get("text")) && (Integer) l.get("row") <= 2),
                        route.program() + " header caption " + caption);
            }
            String lastLine = literals.stream().filter(l -> (Integer) l.get("row") == 24)
                    .map(l -> (String) l.get("text")).reduce((a, b) -> a + " " + b).orElse("");
            assertEquals(lastLine, route.legend(), route.program());
        }
    }

    /**
     * Started without a communication area, nine programs transfer to the sign-on program with
     * their own (RETURN-TO-PREV-SCREEN: XCTL with COMMAREA); the two menus transfer with none
     * (RETURN-TO-SIGNON-SCREEN), and the open programs and sign-on itself do not transfer.
     */
    @Test
    void theProgramsThatHandTheirStartOverToSignOn() {
        assertEquals(List.of("COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C", "COTRN00C", "COTRN01C", "COBIL00C", "CORPT00C",
                "COTRN02C"), routes.all().stream().filter(Route::startHandsOver).map(Route::program).toList());
        for (Route route : routes.all()) {
            if (route.startHandsOver()) {
                assertTrue(route.access() != Access.OPEN, route.program() + " is open and has no start to hand over");
            }
        }
    }

    /**
     * Five programs move their own mapset name to the communication area before each of their
     * transfers (LIT-THISMAPSET to CDEMO-LAST-MAPSET: COCRDLIC 390, COCRDSLC 328, COACTVWC 346,
     * COCRDUPC 466, COACTUPC 949); no other program touches the field.
     */
    @Test
    void theProgramsThatNameTheirMapsetWhenTheyTransfer() {
        assertEquals(List.of("COCRDLIC=COCRDLI", "COCRDSLC=COCRDSL", "COACTVWC=COACTVW", "COCRDUPC=COCRDUP", "COACTUPC=COACTUP"),
                routes.all().stream().filter(r -> !r.lastMapset().isEmpty()).map(r -> r.program() + "=" + r.lastMapset()).toList());
    }

    /** A few routes written out: URL, access, keys, captions and legend as the original defines them. */
    @Test
    void someRoutesSpelledOut() {
        Route signOn = routes.of("COSGN00C");
        assertEquals("/signon", signOn.url());
        assertEquals("CC00", signOn.transaction());
        assertEquals(Access.OPEN, signOn.access());
        assertEquals(List.of(new Route.Key(FunctionKey.ENTER, "Sign-on"), new Route.Key(FunctionKey.F3, "Exit")), signOn.keys());
        assertEquals(List.of("Tran :", "Date :", "Prog :", "Time :"), signOn.captions());
        assertEquals("ENTER=Sign-on  F3=Exit", signOn.legend());
        assertEquals(Access.SIGNON, routes.of("COMEN01C").access());
        assertEquals(List.of("Tran:", "Date:", "Prog:", "Time:"), routes.of("COMEN01C").captions());
        assertEquals(Access.ADMIN, routes.of("COUSR02C").access());
        assertEquals("/admin/users/update", routes.of("COUSR02C").url());
        assertEquals(new Route.Key(FunctionKey.F3, "Save&Exit"), routes.of("COUSR02C").keys().get(1), "a caption that holds an ampersand");
        assertEquals(new Route.Key(FunctionKey.F12, ""), routes.of("COUSR03C").keys().get(4), "handled, but not in the legend's list");
        assertEquals(Access.OPEN, routes.of("COACTUPC").access());
        assertEquals("", routes.of("COCRDUPC").legend(), "this map makes its key legend a field");
        assertEquals(Optional.empty(), routes.atPath("/signon/"));
        assertEquals(Optional.empty(), routes.atPath("/SIGNON"));
        assertEquals(Optional.empty(), routes.atPath("/"));
    }
}
