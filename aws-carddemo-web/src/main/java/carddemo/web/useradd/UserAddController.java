package carddemo.web.useradd;

import static carddemo.web.navigation.Programs.ADMIN_MENU;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Programs;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The screen that adds a user. Replaces program COUSR01C (transaction CU01).
 *
 * <p>A page of this form that comes back is a key pressed on the form. Any other request is an
 * arrival from another screen: the form is shown empty, no matter what the request carries, and
 * the key that brought the user is not treated as a key of the form.
 *
 * <p>The screen itself does not check who the user is. A request with nobody signed on is
 * sent to the sign-on screen by the access filter before it gets here, and only administrators
 * are offered the screen, by their menu and by the access filter.
 */
@Controller
@RequestMapping("/admin/users/add")
public class UserAddController {

    private static final String PROGRAM = Programs.USER_ADD;
    private static final String VIEW = "useradd";

    private final Screens screens;
    private final Navigation navigation;
    private final UserAdd userAdd;

    UserAddController(Screens screens, Navigation navigation, UserAdd userAdd) {
        this.screens = screens;
        this.navigation = navigation;
        this.userAdd = userAdd;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        UserAddForm form = new UserAddForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        if (!page.isReceived()) {
            userAdd.showOnArrival(form, page);
            return VIEW;
        }
        switch (page.key()) {
            case ENTER -> userAdd.addUser(form, page);
            case F3 -> {
                return returnToAdminMenu(request);
            }
            case F4 -> userAdd.clearForm(form, page);
            default -> userAdd.rejectKey(form, page);
        }
        return VIEW;
    }

    /**
     * F3: goes to the administrators' menu. The hand-over names this screen as the one the user
     * came from and carries nothing of the form, so the menu shows its first page.
     */
    private String returnToAdminMenu(HttpServletRequest request) {
        return navigation.transfer(request, ADMIN_MENU, Handover.from(PROGRAM, FunctionKey.F3));
    }
}
