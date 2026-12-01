package carddemo.harness.contract;

import carddemo.harness.DataDump;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.yaml.snakeyaml.Yaml;

/**
 * Base of the web-contract tests: starts the application on the CardDemo sample data and knows
 * the route table, one route for each of the seventeen screens.
 */
public abstract class ContractSupport {

    /** One line of the route table. */
    public record Route(String program, String url, String access, List<String> keys, List<Field> fields,
            List<String> writes) {
        /** True when the program adds, changes or removes records of a data file. */
        public boolean writesRecords() {
            return writes.stream().anyMatch(w -> !w.equals("WRITEQ"));
        }

        public boolean open() {
            return access.equals("open");
        }

        public boolean admin() {
            return access.equals("admin");
        }
    }

    /** A field of a screen's map. */
    public record Field(String name, int length, boolean protectedField, boolean dark, boolean numeric) {}

    public static final String ADMIN = "ADMIN001";
    public static final String USER = "USER0001";
    public static final String PASSWORD = "PASSWORD";

    private static WebApp app;
    private static List<Route> all;

    private static Path dir;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "contract-" + ProcessHandle.current().pid()).toAbsolutePath());
        reseed();
        app = WebApp.start(dir);
    }

    /** Puts the CardDemo sample data back; users ADMIN001 and USER0001 are part of it. */
    protected static void reseed() {
        SampleData.load(new ScreenData(dir)).write();
    }

    /** Every record of every data file as hex, by file name and key. */
    protected static Map<String, Map<String, String>> records() {
        return DataDump.of(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
    }

    protected static WebClient client() {
        return new WebClient(app.baseUrl());
    }

    /** A client that has signed on, or null when signing on did not leave the sign-on screen. */
    protected static WebClient signedOn(String user) {
        WebClient c = client();
        Route signOn = route("COSGN00C");
        WebClient.Response r = c.follow(c.post(signOn.url(), Map.of("key", "ENTER", "USERID", user, "PASSWD", PASSWORD)));
        return "COSGN00C".equals(r.program()) || r.status() >= 400 ? null : c;
    }

    protected static Route route(String program) {
        return routes().stream().filter(r -> r.program().equals(program)).findFirst().orElseThrow();
    }

    /** Every route of the route table, in its order. */
    @SuppressWarnings("unchecked")
    protected static synchronized List<Route> routes() {
        if (all == null) {
            Map<String, Object> routes = read("/harness/routes.json");
            Map<String, Object> screens = (Map<String, Object>) read("/harness/registry.json").get("screens");
            List<Route> list = new ArrayList<>();
            for (Map<String, Object> r : (List<Map<String, Object>>) routes.get("routes")) {
                String program = (String) r.get("program");
                List<Field> fields = new ArrayList<>();
                Map<String, Object> screen = (Map<String, Object>) screens.get(program);
                for (Map<String, Object> f : (List<Map<String, Object>>) screen.get("fields")) {
                    fields.add(new Field((String) f.get("name"), (Integer) f.get("length"),
                            Boolean.TRUE.equals(f.get("protected")), Boolean.TRUE.equals(f.get("dark")),
                            Boolean.TRUE.equals(f.get("numeric"))));
                }
                list.add(new Route(program, (String) r.get("url"), (String) r.get("access"),
                        (List<String>) r.get("keys_handled"), fields,
                        r.get("writes") == null ? List.of() : (List<String>) r.get("writes")));
            }
            all = List.copyOf(list);
        }
        return all;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(String resource) {
        try (InputStream in = ContractSupport.class.getResourceAsStream(resource)) {
            return (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * A form with every field of the route's map set to {@code value}: also the fields the
     * screen protects, because a browser can send those too.
     */
    protected static Map<String, String> formWith(Route route, String key, String value) {
        Map<String, String> form = new LinkedHashMap<>();
        if (key != null) {
            form.put("key", key);
        }
        for (Field f : route.fields()) {
            form.put(f.name(), value);
        }
        return form;
    }

    protected static boolean leadsToSignOn(WebClient.Response r) {
        if (r.status() == 401 || r.status() == 403) {
            return true;
        }
        String loc = r.location();
        return r.isRedirect() && (loc.endsWith(route("COSGN00C").url()) || loc.endsWith("/") || loc.contains(route("COSGN00C").url() + "?"));
    }
}
