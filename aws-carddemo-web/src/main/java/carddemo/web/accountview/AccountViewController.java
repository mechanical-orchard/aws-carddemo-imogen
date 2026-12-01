package carddemo.web.accountview;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.FunctionKey;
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
 * The screen that shows an account and its customer ({@link AccountView}).
 *
 * <p>A request is one of three things. A page of this screen that comes back is a key press,
 * handled using what the page carries. An arrival from another screen comes with that screen's
 * hand-over. Any other request, with nobody signed on, opens the screen with nothing carried,
 * and the screen does not ask for a sign-on.
 *
 * <p>The screen knows two keys, F3 and Enter. F15 is treated as F3, and every other key is
 * treated as Enter: there is no invalid-key message on this screen.
 */
@Controller
@RequestMapping("/accounts/view")
public class AccountViewController {

    private static final String PROGRAM = AccountView.PROGRAM;
    private static final String VIEW = "accountview";

    private final Screens screens;
    private final Navigation navigation;
    private final AccountView accountView;

    AccountViewController(Screens screens, Navigation navigation, AccountView accountView) {
        this.screens = screens;
        this.navigation = navigation;
        this.accountView = accountView;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        AccountViewForm form = new AccountViewForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        FunctionKey key = page.key();
        AccountViewState state = page.state(AccountViewState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            key = handover.map(Handover::key).orElse(key);
            state = handover.map(AccountViewState::handedOver).orElse(AccountViewState.OPENED_DIRECTLY);
        }

        if (key.asFirstTwelve() == FunctionKey.F3) {
            return returnToCaller(request, state, key);
        }
        if (state.justArrived()) {
            accountView.showOnArrival(form, page, state);
            return VIEW;
        }
        return accountView.lookUpAccount(form, page, state) == AccountViewResponse.PAGE_SHOWN
                ? VIEW : showAbendReport(model);
    }

    /**
     * F3: goes to the screen the user came from, or to the main menu when there was none. The
     * hand-over carries the account number of the last Enter and the customer and the card of
     * the cross-reference read last; the account number field is ignored. From here on the user
     * is a regular user, even one who signed on as an administrator. As in the original.
     */
    private String returnToCaller(HttpServletRequest request, AccountViewState state, FunctionKey key) {
        SignedOnUser.becomeRegularUser(request);
        Handover handover = Handover.from(PROGRAM, key)
                .withNumbers(state.carriedAccountNumber(), state.carriedCustomerNumber(), state.carriedCardNumber());
        return navigation.returnToCaller(request, state.caller(), MAIN_MENU, handover);
    }

    /**
     * Ends the request abnormally: the abend report is shown on a plain page that carries nothing
     * to send back. Nobody is signed off.
     */
    private static String showAbendReport(Model model) {
        return PlainPage.rawData(model, AccountView.abendReport());
    }
}
