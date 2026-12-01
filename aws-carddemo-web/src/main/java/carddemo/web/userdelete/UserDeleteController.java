package carddemo.web.userdelete;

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
 * The screen that deletes a user. Replaces program COUSR03C (transaction CU03).
 *
 * <p>A page of this screen that comes back is a key pressed on it. Any other request is an
 * arrival from another screen, the administrators' menu or the user list: the form is shown
 * again from the start, showing the user selected on the list when one was handed over, no
 * matter what else the request carries. An arrival reads at most that user and deletes
 * nobody; only F5 on a page of this screen deletes.
 *
 * <p>The screen itself does not check who the user is. A request with nobody signed on is
 * sent to the sign-on screen by the access filter before it gets here, and only administrators
 * are offered the screen, by the screens that lead here and by the access filter.
 */
@Controller
@RequestMapping("/admin/users/delete")
public class UserDeleteController {

    private static final String PROGRAM = UserDelete.PROGRAM;
    private static final String VIEW = "userdelete";

    private final Screens screens;
    private final Navigation navigation;
    private final UserDelete userDelete;

    UserDeleteController(Screens screens, Navigation navigation, UserDelete userDelete) {
        this.screens = screens;
        this.navigation = navigation;
        this.userDelete = userDelete;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        UserDeleteForm form = new UserDeleteForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        UserDeleteState state = page.state(UserDeleteState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            userDelete.showOnArrival(form, page, handover.map(Handover::fromProgram).orElse(""),
                    handover.map(Handover::selected).orElse(""));
            return VIEW;
        }
        switch (page.key()) {
            case ENTER -> userDelete.lookUpUser(form, page, state);
            case F3 -> {
                return returnToCaller(request, state);
            }
            case F4 -> userDelete.clearForm(form, page, state);
            case F5 -> userDelete.deleteUser(form, page, state);
            case F12 -> {
                return returnToAdminMenu(request);
            }
            default -> userDelete.rejectKey(form, page, state);
        }
        return VIEW;
    }

    /**
     * F3: goes to the screen the user came from, or to the administrators' menu when none is
     * known. Nothing is read or deleted, no matter what is in the form, and nothing of the form
     * is handed over.
     */
    private String returnToCaller(HttpServletRequest request, UserDeleteState state) {
        return navigation.returnToCaller(request, state.caller(), ADMIN_MENU,
                Handover.from(PROGRAM, FunctionKey.F3));
    }

    /**
     * F12: goes to the administrators' menu, wherever the user came from. The key works although
     * the key legend of the screen does not name it.
     */
    private String returnToAdminMenu(HttpServletRequest request) {
        return navigation.transfer(request, ADMIN_MENU, Handover.from(PROGRAM, FunctionKey.F12));
    }
}
