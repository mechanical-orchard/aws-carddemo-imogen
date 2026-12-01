package carddemo.web.transactionlist;

import static carddemo.web.navigation.Programs.SIGN_ON;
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
 * The screen that lists transactions, for whoever is signed on.
 *
 * <p>A request is one of two things. A page of this screen that comes back with what it carried
 * is a key pressed on the list. Anything else is the user arriving from another screen: the list
 * is read again from the first transaction, regardless of what the request carries. The key
 * pressed on that other screen still counts as the key of the request: arriving from the
 * transaction view with F5, the listing drops the first transaction it reads. As in the original.
 */
@Controller
@RequestMapping("/transactions")
public class TransactionListController {

    private static final String VIEW = "transactionlist";

    private final Screens screens;
    private final Navigation navigation;
    private final TransactionList transactionList;

    TransactionListController(Screens screens, Navigation navigation, TransactionList transactionList) {
        this.screens = screens;
        this.navigation = navigation;
        this.transactionList = transactionList;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        TransactionListForm form = new TransactionListForm();
        ScreenPage page = screens.page(TransactionList.PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        Optional<Handover> handover = transactionList.shownBefore(page) ? Optional.empty()
                : navigation.arrival(request, TransactionList.PROGRAM);
        FunctionKey key = handover.map(Handover::key).orElse(page.key());

        TransactionListResponse response =
                transactionList.respond(form, page, key, handover.map(Handover::position).orElse(null));
        if (response.nextScreen() != null) {
            return goTo(request, response.nextScreen(), key);
        }
        if (response.endedAbnormally()) {
            signOff(request);
        }
        return VIEW;
    }

    /**
     * Goes to the transaction view for a selected row, or to the main menu on F3. The list hands
     * over itself as the caller, the key, the id of the selected row and its position. The
     * transaction view hands the position back when it returns to the list; the menu drops it.
     */
    private String goTo(HttpServletRequest request, TransactionList.NextScreen to, FunctionKey pressed) {
        Handover handover = Handover.from(TransactionList.PROGRAM, pressed).withSelected(to.selectedId())
                .withPosition(to.position());
        return to.returnsToCaller() ? navigation.returnToCaller(request, to.program(), SIGN_ON, handover)
                : navigation.transfer(request, to.program(), handover);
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
