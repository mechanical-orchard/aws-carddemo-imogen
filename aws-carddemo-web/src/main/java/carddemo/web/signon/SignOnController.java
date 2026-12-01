package carddemo.web.signon;

import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Programs;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.PlainPage;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The screen that signs a user on, where every session starts. Replaces program COSGN00C
 * (transaction CC00).
 *
 * <p>A request is one of three things. A sign-on page that comes back is a key pressed on it.
 * A hand-over from another screen is treated as if the key that screen was opened with had been
 * pressed here, with nothing typed. Any other request gets the empty sign-on screen.
 */
@Controller
@RequestMapping("/signon")
public class SignOnController {

    private static final String PROGRAM = Programs.SIGN_ON;
    private static final String VIEW = "signon";

    private final Screens screens;
    private final Navigation navigation;
    private final SignOn signOn;

    SignOnController(Screens screens, Navigation navigation, SignOn signOn) {
        this.screens = screens;
        this.navigation = navigation;
        this.signOn = signOn;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        SignOnForm form = new SignOnForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        FunctionKey key;
        SignOn.Credentials typed = SignOn.Credentials.NONE;
        if (page.isReceived()) {
            key = page.key();
            if (key == FunctionKey.ENTER) {
                typed = credentialsFrom(form);
            }
        } else {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            if (handover.isEmpty()) {
                signOn.showOnArrival(form, page);
                return VIEW;
            }
            key = handover.get().key();
        }
        return switch (key) {
            case ENTER -> signOnOrAskAgain(request, form, page, typed);
            case F3 -> signOffWithThanks(request, model);
            default -> {
                signOn.rejectKey(form, page);
                yield VIEW;
            }
        };
    }

    /** Both fields as the user typed them. Only Enter reads them; any other key ignores what was typed. */
    private static SignOn.Credentials credentialsFrom(SignOnForm form) {
        return new SignOn.Credentials(form.userId.typed(), form.password.typed());
    }

    /**
     * Enter: the sign-on screen again with a message, or the menu for the user's type. The user's
     * session starts here, under a new session id.
     */
    private String signOnOrAskAgain(HttpServletRequest request, SignOnForm form, ScreenPage page,
            SignOn.Credentials typed) {
        Optional<SignedOnUser> user = signOn.signOn(form, page, typed);
        if (user.isEmpty()) {
            return VIEW;
        }
        SignedOnUser.signOn(request, user.get());
        return navigation.transfer(request, user.get().type().menuScreen(), Handover.from(PROGRAM, FunctionKey.ENTER));
    }

    /**
     * F3 leaves the application: the response is a bare thank-you line, not a screen, and the
     * session ends, so the next request starts at sign-on.
     */
    private static String signOffWithThanks(HttpServletRequest request, Model model) {
        SignedOnUser.signOff(request);
        return PlainPage.text(model, Message.THANK_YOU);
    }
}
