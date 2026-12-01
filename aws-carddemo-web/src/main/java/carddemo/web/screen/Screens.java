package carddemo.web.screen;

import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Route;
import carddemo.web.navigation.Routes;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Where a screen gets the page for a request. One bean serves all screens; there is nothing to
 * extend. The screen brings its own form, a class with one {@link Field} per field:
 *
 * <pre>
 * UserAddForm form = new UserAddForm();
 * ScreenPage page = screens.page("COUSR01C", request, form.fields());
 * if (!page.isReceived()) { ... first display ... }
 * String firstName = form.firstName.typed();
 * form.firstName.show(firstName).inError();
 * page.cursor(form.firstName).message(Message.error("First Name can NOT be empty..."));
 * </pre>
 */
@Component
public class Screens {

    private final Routes routes;
    private final Clock clock;
    private final PageSeal seal;
    private final JsonMapper json;
    private final Navigation navigation;

    public Screens(Routes routes, Clock clock, PageSeal seal, JsonMapper json, Navigation navigation) {
        this.routes = routes;
        this.clock = clock;
        this.seal = seal;
        this.json = json;
        this.navigation = navigation;
    }

    /**
     * The page of this request for the screen with this program name.
     *
     * <p>When the request is a POST that brings back a page this application made for this screen
     * and this user, the fields receive what was typed, but only those the user could type into on
     * that page ({@link Field#typed()}). Any other request receives nothing ({@link
     * ScreenPage#isReceived()} is false). A page that comes back with Clear, PA1 or PA2 is received
     * with its state and no field ({@link FunctionKey#bringsBackNoFields()}).
     *
     * <p>What the conversation was handed when it began (the account, customer and card numbers,
     * the position of the list it came from) travels in every page of it, and a hand-over made in
     * answer to this request passes it on unless the screen sets it ({@link Handover}).
     *
     * @param fields every field of the screen's form; each name once
     */
    public ScreenPage page(String program, HttpServletRequest request, List<Field> fields) {
        Route route = routes.of(program);
        Set<String> names = new HashSet<>();
        for (Field f : fields) {
            if (!names.add(f.getName())) {
                throw new IllegalArgumentException(program + " declares field " + f.getName() + " twice");
            }
        }
        String user = SignedOnUser.of(request).map(SignedOnUser::id).orElse("");
        Optional<JsonNode> sent = "POST".equals(request.getMethod())
                ? seal.open(request.getParameter("state")).flatMap(this::parse)
                        .filter(s -> program.equals(s.path("program").asString(""))
                                && user.equals(s.path("user").asString("")))
                : Optional.empty();
        FunctionKey key = FunctionKey.of(request);
        List<String> editable = sent.filter(s -> !key.bringsBackNoFields())
                .map(s -> s.path("editable").valueStream().map(JsonNode::asString).toList())
                .orElse(List.of());
        JsonNode state = sent.map(s -> s.path("state")).orElse(null);
        Handover handed = (sent.isPresent() ? stateAs(sent.get().path("handed"), Handover.class)
                : navigation.arrival(request, program)).filter(Handover::carriesWhatGoesOn).orElse(null);
        navigation.rememberHandedOver(request, handed);
        ScreenPage page = new ScreenPage(route, fields, new ScreenPage.Exchange() {
            @Override
            public boolean received() {
                return sent.isPresent();
            }

            @Override
            public FunctionKey key() {
                return key;
            }

            @Override
            public Optional<?> state(Class<?> type) {
                return stateAs(state, type);
            }

            @Override
            public String seal(ScreenPage shown, Object kept) {
                return Screens.this.seal(shown, kept, user, handed);
            }

            @Override
            public LocalDateTime now() {
                return LocalDateTime.now(clock);
            }
        });
        JsonNode held = sent.map(s -> s.path("held")).orElse(null);
        JsonNode untouched = sent.map(s -> s.path("untouched")).orElse(null);
        for (Field f : fields) {
            String typed = editable.contains(f.getName()) ? request.getParameter(f.getName()) : null;
            JsonNode kept = held == null ? null : held.get(f.getName());
            JsonNode asShown = untouched == null ? null : untouched.get(f.getName());
            if (kept != null && editable.contains(f.getName()) && (typed == null || f.isUntouchedMark(typed))) {
                typed = kept.asString("");
            } else if (asShown != null && typed != null && f.isTextOf(typed, asShown.asString(""))) {
                typed = asShown.asString("");
            }
            f.bind(page, typed);
        }
        return page;
    }

    private String seal(ScreenPage page, Object state, String user, Handover handed) {
        ObjectNode sent = json.createObjectNode();
        sent.put("program", page.getProgram());
        sent.put("user", user);
        sent.set("editable", json.valueToTree(page.editable()));
        Map<String, String> held = page.held();
        if (!held.isEmpty()) {
            sent.set("held", json.valueToTree(held));
        }
        Map<String, String> untouched = page.sentUntouched();
        if (!untouched.isEmpty()) {
            sent.set("untouched", json.valueToTree(untouched));
        }
        if (state != null) {
            sent.set("state", json.valueToTree(state));
        }
        if (handed != null) {
            sent.set("handed", json.valueToTree(handed));
        }
        return seal.seal(json.writeValueAsString(sent));
    }

    private Optional<JsonNode> parse(String text) {
        try {
            return Optional.of(json.readTree(text));
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }

    private <T> Optional<T> stateAs(JsonNode state, Class<T> type) {
        if (state == null || state.isMissingNode() || state.isNull()) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(json.treeToValue(state, type));
        } catch (JacksonException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
