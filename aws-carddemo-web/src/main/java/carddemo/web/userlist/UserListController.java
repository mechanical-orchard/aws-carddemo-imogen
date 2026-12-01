package carddemo.web.userlist;

import carddemo.web.access.SignedOnUser;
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
 * The screen that lists users, for administrators.
 *
 * <p>A request is one of two things. A page of this screen that comes back with what it carried
 * is a key pressed on the list. Anything else is the user arriving from another screen: the list
 * is read again from the first user, regardless of what the request carries.
 */
@Controller
@RequestMapping("/admin/users")
public class UserListController {

    private static final String VIEW = "userlist";

    private final Screens screens;
    private final Navigation navigation;
    private final UserList userList;

    UserListController(Screens screens, Navigation navigation, UserList userList) {
        this.screens = screens;
        this.navigation = navigation;
        this.userList = userList;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        UserListForm form = new UserListForm();
        ScreenPage page = screens.page(UserList.PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        Optional<Handover> handover = userList.shownBefore(page) ? Optional.empty()
                : navigation.arrival(request, UserList.PROGRAM);
        FunctionKey key = handover.map(Handover::key).orElse(page.key());

        UserListResponse response = userList.respond(form, page, key, handover.map(Handover::position).orElse(null));
        if (response.nextScreen() != null) {
            return goTo(request, response.nextScreen(), key);
        }
        if (response.endedAbnormally()) {
            signOff(request);
        }
        return VIEW;
    }

    /**
     * Goes to the user update or the user delete screen for a selected row, or to the
     * administrators' menu on F3. The list hands over itself as the caller, the key, the user id
     * of the selected row and its position. The update and the delete screen hand the position
     * back when they return to the list; the menu drops it.
     */
    private String goTo(HttpServletRequest request, UserList.NextScreen to, FunctionKey pressed) {
        return navigation.transfer(request, to.program(),
                Handover.from(UserList.PROGRAM, pressed).withSelected(to.selectedId()).withPosition(to.position()));
    }

    /**
     * The request ended abnormally after it showed the page. That page is still the response, but
     * nothing is kept for a next key, not even who is signed on. So the session ends with this
     * response, and the next request is sent to the sign-on screen. As in the original.
     */
    private static void signOff(HttpServletRequest request) {
        SignedOnUser.signOff(request);
    }
}
