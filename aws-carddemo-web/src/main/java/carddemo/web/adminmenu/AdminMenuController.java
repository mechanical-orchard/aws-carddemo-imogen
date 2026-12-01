package carddemo.web.adminmenu;

import static carddemo.web.navigation.Programs.SIGN_ON;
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
 * The screen that lists what an administrator can do and goes to the chosen screen. Replaces
 * program COADM01C (transaction CA00).
 *
 * <p>A request is one of two things. A menu page that comes back, and was marked to respond to
 * keys, is a key pressed on the menu. Any other request is an arrival: it gets a fresh menu, and
 * anything else in the request is ignored.
 *
 * <p>The menu does not check who the user is. The sign-on screen and the access filter make sure
 * only administrators get here, and the access filter sends a request with nobody signed on to
 * sign-on.
 */
@Controller
@RequestMapping("/admin")
public class AdminMenuController {

    private static final String PROGRAM = Programs.ADMIN_MENU;
    private static final String VIEW = "adminmenu";

    private final Screens screens;
    private final Navigation navigation;
    private final AdminMenu menu;

    AdminMenuController(Screens screens, Navigation navigation, AdminMenu menu) {
        this.screens = screens;
        this.navigation = navigation;
        this.menu = menu;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        MenuForm form = new MenuForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        if (!menu.shownBefore(page)) {
            menu.showOnArrival(form, page);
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
        return menu.choose(form, page)
                .map(program -> navigation.transfer(request, program, Handover.from(PROGRAM, FunctionKey.ENTER)))
                .orElse(VIEW);
    }

    /** F3: back to the sign-on screen with nothing handed over, which ends the session. */
    private String signOff(HttpServletRequest request) {
        return navigation.transfer(request, SIGN_ON, null);
    }
}
