package carddemo.web.navigation;

import carddemo.web.screen.FunctionKey;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The route table: the only place where the URL of a screen is written down, with what the
 * shared layout shows for the screen (transaction id, header captions, key legend, keys). It is
 * read from {@code carddemo/routes.json}; controllers map their URL with the same value and every
 * redirect asks this table for its target.
 */
@Component
public class Routes {

    private final Map<String, Route> byProgram = new LinkedHashMap<>();
    private final Map<String, Route> byUrl = new LinkedHashMap<>();
    private final Route signOn;

    public Routes(JsonMapper json) {
        JsonNode table;
        try (InputStream in = new ClassPathResource("carddemo/routes.json").getInputStream()) {
            table = json.readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (JsonNode r : table.get("routes")) {
            List<Route.Key> keys = r.get("keys").valueStream()
                    .map(k -> new Route.Key(FunctionKey.valueOf(k.get("key").asString()), k.get("label").asString()))
                    .toList();
            Route route = new Route(r.get("program").asString(), r.get("transaction").asString(),
                    r.get("url").asString(), Access.valueOf(r.get("access").asString().toUpperCase(Locale.ROOT)),
                    r.get("startHandsOver").asBoolean(), r.get("lastMapset").asString(),
                    r.get("captions").valueStream().map(JsonNode::asString).toList(), r.get("legend").asString(), keys);
            byProgram.put(route.program(), route);
            byUrl.put(route.url(), route);
        }
        signOn = byProgram.get(table.get("signOnProgram").asString());
    }

    /** Every route, in the order of the table. */
    public List<Route> all() {
        return List.copyOf(byProgram.values());
    }

    /** The route of the screen with this program name, or empty when there is no such screen. */
    public Optional<Route> find(String program) {
        return Optional.ofNullable(program == null ? null : byProgram.get(program.strip()));
    }

    /** The route of a program name that is known to be one of the application's screens. */
    public Route of(String program) {
        return find(program).orElseThrow(() -> new IllegalArgumentException("no route for program " + program));
    }

    /** The route a request path belongs to, or empty when the path is not a screen. */
    public Optional<Route> atPath(String path) {
        return Optional.ofNullable(byUrl.get(path));
    }

    /** The route of the sign-on screen, where everything starts and where a session ends. */
    public Route signOn() {
        return signOn;
    }
}
