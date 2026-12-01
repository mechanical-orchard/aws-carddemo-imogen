package carddemo.web.mainmenu;

import static carddemo.web.navigation.Programs.SIGN_ON;
import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Programs;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.MenuForm;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The screen that lists what a regular user can do and goes to the chosen screen. Replaces
 * program COMEN01C (transaction CM00).
 *
 * <p>A request is one of two things. A menu page that comes back is a key pressed on the menu.
 * Any other request is an arrival from another screen: it gets a fresh menu, and anything else
 * in the request is ignored. A request with nobody signed on never gets here; the access filter
 * sends it to sign-on first.
 */
@Controller
@RequestMapping("/menu")
public class MainMenuController {

    private static final String PROGRAM = Programs.MAIN_MENU;
    private static final String VIEW = "mainmenu";

    private final Screens screens;
    private final Navigation navigation;
    private final MainMenu menu;

    MainMenuController(Screens screens, Navigation navigation, MainMenu menu) {
        this.screens = screens;
        this.navigation = navigation;
        this.menu = menu;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        MenuForm form = new MenuForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        if (!page.isReceived()) {
            menu.showOnArrival(form);
            return VIEW;
        }
        return switch (page.key()) {
            case ENTER -> goToChosenOption(request, form, page);
            case F3 -> signOff(request);
            default -> {
                menu.rejectKey(form, page);
                yield VIEW;
            }
        };
    }

    /**
     * Enter: the screen of the chosen option, or the menu again with a message. The hand-over
     * names the menu as the caller and carries nothing else.
     */
    private String goToChosenOption(HttpServletRequest request, MenuForm form, ScreenPage page) {
        boolean regularUser = SignedOnUser.of(request).filter(user -> user.type().isUser()).isPresent();
        return menu.choose(form, page, regularUser)
                .map(program -> navigation.transfer(request, program, Handover.from(PROGRAM, FunctionKey.ENTER)))
                .orElse(VIEW);
    }

    /** F3: back to the sign-on screen with nothing handed over, which ends the session. */
    private String signOff(HttpServletRequest request) {
        return navigation.transfer(request, SIGN_ON, null);
    }
}
