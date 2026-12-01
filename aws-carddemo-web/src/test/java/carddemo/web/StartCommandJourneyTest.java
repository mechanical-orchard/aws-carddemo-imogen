package carddemo.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.harness.contract.WebClient;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * A journey through the application that the start command starts: the command is run from the
 * command line, and the walk goes through what a visitor meets first. The application
 * loads AWS's sample data, the root leads to the sign-on screen, nothing else opens without
 * signing on, and the sample users sign on with the sample password.
 */
class StartCommandJourneyTest {

    private static StartCommand started;
    private static Path dataDir;
    private static Map<String, Object> routeTable;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void start() throws Exception {
        try (InputStream in = StartCommandJourneyTest.class.getResourceAsStream("/harness/routes.json")) {
            routeTable = (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        dataDir = Files.createTempDirectory(Path.of("target").toAbsolutePath(), "start-command");
        started = StartCommand.run(dataDir);
    }

    @AfterAll
    static void stop() {
        if (started != null) {
            started.close();
        }
    }

    private static WebClient client() {
        return new WebClient(started.baseUrl());
    }

    private static String signOnUrl() {
        return (String) routeTable.get("root");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> routes() {
        return (List<Map<String, Object>>) routeTable.get("routes");
    }

    /** The command that was run is Maven's spring-boot:run. */
    @Test
    void theStartCommandRunsTheApplicationWithMaven() {
        assertTrue(started.output().contains("spring-boot:"), "the command ran Maven's spring-boot:run");
    }

    /** The command loads AWS's sample data: the same records, in all six files, that the other journeys start from. */
    @Test
    void theCommandLoadsTheSampleData() {
        Map<String, Map<String, String>> loaded = DataDump.of(dataDir);
        assertEquals(10, loaded.get("USRSEC").size());
        assertEquals(50, loaded.get("ACCTDAT").size());
        assertEquals(50, loaded.get("CARDDAT").size());
        assertEquals(50, loaded.get("CCXREF").size());
        assertEquals(50, loaded.get("CUSTDAT").size());
        assertEquals(300, loaded.get("TRANSACT").size());
        Path fixture = dataDir.resolve("fixture");
        SampleData.load(new ScreenData(fixture)).write();
        Map<String, Map<String, String>> fixtures = DataDump.of(fixture);
        for (String file : List.of("USRSEC", "ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "TRANSACT")) {
            assertEquals(fixtures.get(file), loaded.get(file), file);
        }
    }

    /**
     * The root leads to the sign-on route, and every route that needs a sign-on leads there too:
     * the two menus with nothing, every other with its start handed over, sealed, in the address.
     */
    @Test
    void everythingStartsAtSignOn() {
        assertEquals(signOnUrl(), client().get("/").location());
        int handedOver = 0;
        for (Map<String, Object> route : routes()) {
            if (!"open".equals(route.get("access"))) {
                String url = String.valueOf(route.get("url"));
                WebClient.Response r = client().get(url);
                assertEquals(303, r.status(), url);
                if (List.of("COMEN01C", "COADM01C").contains(route.get("program"))) {
                    assertEquals(signOnUrl(), r.location(), url);
                } else {
                    assertTrue(r.location().startsWith(signOnUrl() + "?from="), url + " leads to " + r.location());
                    assertFalse(r.location().contains(String.valueOf(route.get("program"))), url);
                    handedOver++;
                }
            }
        }
        assertEquals(9, handedOver, "nine programs hand their start over to the sign-on screen");
        assertEquals(200, client().get("/css/carddemo.css").status());
        WebClient.Response unknown = client().get("/no-such-page");
        assertEquals(404, unknown.status());
        assertTrue(unknown.body().contains("<title>Page not found - CardDemo</title>"));
    }

    /**
     * On the sign-on screen a sample user signs on with the sample password and is taken on to a
     * screen of the application; a wrong password leaves the user on the sign-on screen.
     */
    @Test
    void theSampleUsersSignOn() {
        WebClient.Response signOn = client().get(signOnUrl());
        assertEquals(200, signOn.status());
        assertEquals(routeTable.get("signon_program"), signOn.program());
        List<String> urls = routes().stream().map(r -> (String) r.get("url")).toList();
        for (String user : List.of(SampleData.USER, SampleData.ADMIN)) {
            WebClient c = client();
            WebClient.Response answer = c.post(signOnUrl(), Map.of("key", "ENTER", "USERID", user, "PASSWD", SampleData.PASSWORD));
            assertTrue(answer.isRedirect(), user + " is taken on from the sign-on screen");
            String target = answer.location().split("\\?")[0];
            assertTrue(urls.contains(target), user + " is taken to " + target);
            assertNotEquals(signOnUrl(), target);
            assertFalse(c.cookies().isEmpty(), user + " has a session");
        }
        WebClient refused = client();
        WebClient.Response wrong = refused.follow(refused.post(signOnUrl(),
                Map.of("key", "ENTER", "USERID", SampleData.USER, "PASSWD", "WRONG")));
        assertEquals(routeTable.get("signon_program"), wrong.program());
        String closed = routes().stream().filter(r -> "signon".equals(r.get("access"))).map(r -> (String) r.get("url"))
                .findFirst().orElseThrow();
        assertEquals(303, refused.get(closed).status(), "a failed sign-on opens nothing");
    }
}
