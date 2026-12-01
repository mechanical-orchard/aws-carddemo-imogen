package carddemo.web.userupdate;

import static carddemo.web.navigation.Programs.ADMIN_MENU;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The screen that updates a user. Replaces program COUSR02C (transaction CU02).
 *
 * <p>A page of this screen that comes back is a key pressed on it. Any other request is an
 * arrival from another screen, the administrators' menu or the user list: the form is shown
 * again from the start, and the user selected on the list is looked up when one was handed
 * over, no matter what else the request carries. An arrival reads at most that user and
 * writes nothing; only F5 and F3 on a page of this screen save.
 *
 * <p>The screen itself does not check who the user is. A request with nobody signed on is
 * sent to the sign-on screen by the access filter before it gets here, and only administrators
 * are offered the screen, by the screens that lead here and by the access filter.
 */
@Controller
@RequestMapping("/admin/users/update")
public class UserUpdateController {

    private static final String PROGRAM = UserUpdate.PROGRAM;
    private static final String VIEW = "userupdate";

    private final Screens screens;
    private final Navigation navigation;
    private final UserUpdate userUpdate;

    UserUpdateController(Screens screens, Navigation navigation, UserUpdate userUpdate) {
        this.screens = screens;
        this.navigation = navigation;
        this.userUpdate = userUpdate;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        UserUpdateForm form = new UserUpdateForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        UserUpdateState state = page.state(UserUpdateState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            userUpdate.showOnArrival(form, page, handover.map(Handover::fromProgram).orElse(""),
                    handover.map(Handover::selected).orElse(""));
            return VIEW;
        }
        switch (page.key()) {
            case ENTER -> userUpdate.lookUpUser(form, page, state);
            case F3 -> {
                userUpdate.saveUser(form, page, state);
                return returnToCaller(request, state);
            }
            case F4 -> userUpdate.clearForm(form, page, state);
            case F5 -> userUpdate.saveUser(form, page, state);
            case F12 -> {
                return returnToAdminMenu(request);
            }
            default -> userUpdate.rejectKey(form, page, state);
        }
        return VIEW;
    }

    /**
     * F3, after the save has run as for F5: goes to the screen the user came from, or to the
     * administrators' menu when none is known. It goes there no matter how the save ended
     * (saved, rejected for a blank field, nothing changed, not readable): the caller's screen
     * replaces the save's message. Nothing of the form is handed over.
     */
    private String returnToCaller(HttpServletRequest request, UserUpdateState state) {
        return navigation.returnToCaller(request, state.caller(), ADMIN_MENU,
                Handover.from(PROGRAM, FunctionKey.F3));
    }

    /**
     * F12: goes to the administrators' menu, wherever the user came from. Nothing is checked,
     * read or written, no matter what is in the form.
     */
    private String returnToAdminMenu(HttpServletRequest request) {
        return navigation.transfer(request, ADMIN_MENU, Handover.from(PROGRAM, FunctionKey.F12));
    }
}
