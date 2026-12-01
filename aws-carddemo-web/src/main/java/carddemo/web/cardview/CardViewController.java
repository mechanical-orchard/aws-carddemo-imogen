package carddemo.web.cardview;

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
 * The screen that shows one credit card ({@link CardView}).
 *
 * <p>A request is one of three things. A page of this screen that comes back is a key press,
 * handled using what the page carries. An arrival from another screen comes with that screen's
 * hand-over: from the main menu the form asks for an account number and a card number, from the
 * card list it shows the card of the selected row. Any other request, with nobody signed on,
 * opens the screen with nothing carried, and the screen does not ask for a sign-on.
 *
 * <p>The screen knows two keys, F3 and Enter. F15 is treated as F3, and every other key is
 * treated as Enter: there is no invalid-key message on this screen.
 */
@Controller
@RequestMapping("/cards/view")
public class CardViewController {

    private static final String PROGRAM = CardView.PROGRAM;
    private static final String VIEW = "cardview";

    private final Screens screens;
    private final Navigation navigation;
    private final CardView cardView;

    CardViewController(Screens screens, Navigation navigation, CardView cardView) {
        this.screens = screens;
        this.navigation = navigation;
        this.cardView = cardView;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        CardViewForm form = new CardViewForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        FunctionKey key = page.key();
        CardViewState state = page.state(CardViewState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            key = handover.map(Handover::key).orElse(key);
            state = handover.map(CardViewState::handedOver).orElse(CardViewState.OPENED_DIRECTLY);
        }

        if (key.asFirstTwelve() == FunctionKey.F3) {
            return returnToCaller(request, state, key);
        }
        CardViewResponse response = state.justArrived()
                ? cardView.showOnArrival(form, page, state) : cardView.lookUpCard(form, page, state);
        return response == CardViewResponse.PAGE_SHOWN ? VIEW : showAbendReport(model);
    }

    /**
     * F3: goes to the screen the user came from, the main menu or the card list, or to the main
     * menu when there was none. The hand-over carries the account number and the card number the
     * last check left; the two fields are ignored when the key is pressed. From here on the user
     * is a regular user, even one who signed on as an administrator. As in the original.
     */
    private String returnToCaller(HttpServletRequest request, CardViewState state, FunctionKey key) {
        SignedOnUser.becomeRegularUser(request);
        Handover handover = Handover.from(PROGRAM, key)
                .withCard(state.carriedAccountNumber(), state.carriedCardNumber());
        return navigation.returnToCaller(request, state.caller(), MAIN_MENU, handover);
    }

    /**
     * Ends the request abnormally: the abend report is shown on a plain page that carries nothing
     * to send back. Nobody is signed off and nothing is written.
     */
    private static String showAbendReport(Model model) {
        return PlainPage.rawData(model, CardView.abendReport());
    }
}
