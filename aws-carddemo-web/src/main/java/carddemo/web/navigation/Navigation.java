package carddemo.web.navigation;

import carddemo.web.access.SignedOnUser;
import carddemo.web.access.UserType;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.PageSeal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Going from one screen to another. The sender names the target by its program name and what it
 * hands over, the browser is redirected to the target's URL from the route table, and the target
 * reads the hand-over when it shows its first page.
 *
 * <p>The hand-over travels in the redirect itself, sealed, as the {@code from} parameter of the
 * target's URL. Each redirect carries its own, so two tabs that go to the same screen at the same
 * time each arrive with what was handed to them.
 *
 * <p>What a conversation was handed when it began travels in its pages ({@link
 * carddemo.web.screen.Screens#page}), so that a later hand-over can pass it on ({@link
 * Handover}); a screen writes nothing for it.
 */
@Component
public class Navigation {

    /** The URL parameter that carries the sealed hand-over. */
    public static final String PARAMETER = "from";

    private static final String HANDED = Navigation.class.getName() + ".handed";

    private final Routes routes;
    private final PageSeal seal;
    private final JsonMapper json;

    public Navigation(Routes routes, PageSeal seal, JsonMapper json) {
        this.routes = routes;
        this.seal = seal;
        this.json = json;
    }

    /**
     * Goes to another screen: returns the view name that redirects to its URL, carrying the
     * hand-over. A null hand-over arrives as if the screen had been opened directly.
     *
     * <p>Going to the sign-on screen ends the session first; the hand-over, if any, still reaches
     * the sign-on screen.
     *
     * <p>The account and card screens work with nobody signed on. When one of them hands over to a
     * screen that needs a sign-on, the session of {@link SignedOnUser#WITHOUT_USER_ID} is started
     * first, and the target and the screens after it open as for any regular user until the session
     * ends. As in the original. Without a hand-over no
     * session is started, and the access filter sends the request to the sign-on screen.
     *
     * <p>The hand-over is completed before it is sealed: whatever it leaves unset is filled in from
     * what this conversation was handed, with the exceptions {@link Handover} names, and a screen the
     * route table gives a mapset name for ({@link Route#lastMapset}) hands over that name.
     *
     * @throws IllegalArgumentException when the program name is not in the route table; a screen that
     *     may be absent is looked up with {@link Routes#find} before
     */
    public String transfer(HttpServletRequest request, String program, Handover handover) {
        return "redirect:" + address(request, program, handover);
    }

    /**
     * The address {@link #transfer} redirects to: the target's URL, with the sealed hand-over when
     * there is one. For a redirect that no controller makes; everything said of {@link
     * #transfer} holds.
     */
    public String address(HttpServletRequest request, String program, Handover handover) {
        Route target = routes.of(program);
        if (target.equals(routes.signOn())) {
            SignedOnUser.signOff(request);
        } else if (handover != null && target.access() != Access.OPEN && SignedOnUser.of(request).isEmpty()) {
            SignedOnUser.signOn(request, SignedOnUser.WITHOUT_USER_ID);
        }
        if (handover == null) {
            return target.url();
        }
        ObjectNode sent = json.createObjectNode();
        sent.put("to", target.program());
        sent.put("user", userOf(request));
        Handover made = routes.find(handover.fromProgram()).map(Route::lastMapset).filter(mapset -> !mapset.isEmpty())
                .map(handover::withLastMapset).orElse(handover);
        sent.set("handover", json.valueToTree(made.completedFrom(passedOnBy(made.fromProgram(), request))));
        return target.url() + "?" + PARAMETER + "=" + seal.seal(json.writeValueAsString(sent));
    }

    /**
     * What a screen passes on of what its conversation was handed: nothing for the sign-on screen,
     * everything but the position of a list for a menu, everything for any other screen; null when
     * that is nothing.
     */
    private Handover passedOnBy(String program, HttpServletRequest request) {
        Handover handed = (Handover) request.getAttribute(HANDED);
        if (handed == null || routes.signOn().program().equals(program)) {
            return null;
        }
        boolean menu = UserType.ADMIN.menuScreen().equals(program) || UserType.USER.menuScreen().equals(program);
        return menu ? handed.withPosition(null) : handed;
    }

    /**
     * Goes back to the screen that handed over to this one, or to {@code otherwise} when there was
     * none. The caller is taken from the screen's own state, where the first page put it.
     */
    public String returnToCaller(HttpServletRequest request, String caller, String otherwise, Handover handover) {
        String target = caller == null || caller.isBlank() ? otherwise : caller;
        return transfer(request, target, handover);
    }

    /**
     * Notes what the conversation this request belongs to was handed when it began, so that a
     * hand-over made in answer to the request can pass it on. {@link
     * carddemo.web.screen.Screens#page} calls this for every request to a screen; no screen does.
     *
     * @param handed the hand-over the conversation began with, or null when it began with none
     */
    public void rememberHandedOver(HttpServletRequest request, Handover handed) {
        request.setAttribute(HANDED, handed);
    }

    /**
     * What this screen was handed when the user arrived: the hand-over of the redirect that led to
     * this request, made for this screen and this user.
     *
     * <p>Without one, a signed-on user who opens the URL directly arrives as from the menu that
     * offers the screen, with Enter: the administration menu for a screen only administrators reach,
     * the main menu for every other. Empty means nobody is signed on and nothing was handed over, or
     * this is the sign-on screen, which no menu leads to.
     *
     * <p>The sign-on screen is also handed something by the access filter: a screen that needs a
     * sign-on and was asked for without one arrives here as the caller, with the key of that request
     * ({@link Route#startHandsOver}).
     */
    public Optional<Handover> arrival(HttpServletRequest request, String program) {
        Optional<Handover> handed = seal.open(request.getParameter(PARAMETER)).flatMap(text -> read(text, program, request));
        if (handed.isPresent() || routes.signOn().program().equals(program)) {
            return handed;
        }
        UserType offeredTo = routes.of(program).access() == Access.ADMIN ? UserType.ADMIN : UserType.USER;
        return SignedOnUser.of(request)
                .map(user -> Handover.from(offeredTo.menuScreen(), FunctionKey.ENTER).completedFrom(null));
    }

    private Optional<Handover> read(String text, String program, HttpServletRequest request) {
        try {
            JsonNode sent = json.readTree(text);
            if (!program.equals(sent.path("to").asString("")) || !userOf(request).equals(sent.path("user").asString(""))) {
                return Optional.empty();
            }
            return Optional.ofNullable(json.treeToValue(sent.path("handover"), Handover.class));
        } catch (JacksonException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String userOf(HttpServletRequest request) {
        return SignedOnUser.of(request).map(SignedOnUser::id).orElse("");
    }
}
