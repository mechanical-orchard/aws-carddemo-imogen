package carddemo.web.cardupdate;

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
 * The screen that changes a credit card ({@link CardUpdate}).
 *
 * <p>A request is one of three things. A page of this screen that comes back is a key pressed
 * in the conversation, handled with what the page carries. A hand-over from another screen
 * brings that screen's numbers: from the main menu the screen asks for an account number and a
 * card number, from the card list it shows the card of the selected row. Anything else is the
 * screen opened by its address: it starts with nothing, and asks for no sign-on.
 *
 * <p>The screen knows four keys: Enter, F3, F5 while a checked change waits to be saved, and
 * F12 once a card was fetched. F15, F17 and F24 are F3, F5 and F12, and every other key is
 * treated as Enter: there is no invalid-key message on this screen.
 */
@Controller
@RequestMapping("/cards/update")
public class CardUpdateController {

    private static final String PROGRAM = CardUpdate.PROGRAM;
    private static final String VIEW = "cardupdate";

    private final Screens screens;
    private final Navigation navigation;
    private final CardUpdate cardUpdate;

    CardUpdateController(Screens screens, Navigation navigation, CardUpdate cardUpdate) {
        this.screens = screens;
        this.navigation = navigation;
        this.cardUpdate = cardUpdate;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        CardUpdateForm form = new CardUpdateForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        FunctionKey key = page.key();
        CardUpdateState state = page.state(CardUpdateState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            key = handover.map(Handover::key).orElse(key);
            state = handover.map(CardUpdateState::handedOver).orElse(CardUpdateState.OPENED_DIRECTLY);
        }

        CardUpdateResponse response = cardUpdate.respond(key, state,
                field -> request.getParameter(field.getName()) != null, form, page);
        if (response instanceof CardUpdateResponse.HandOver handOver) {
            return handOver(request, handOver, key);
        }
        if (response instanceof CardUpdateResponse.AbnormalEnd abnormalEnd) {
            return PlainPage.rawData(model, abnormalEnd.report());
        }
        return VIEW;
    }

    /**
     * Goes to the screen that called this one, or to the main menu. The hand-over names this
     * screen as the one handing over and carries the key that was pressed and the account and
     * card number the conversation left. The user goes on as a regular user, whoever signed on.
     * As in the original.
     */
    private String handOver(HttpServletRequest request, CardUpdateResponse.HandOver to, FunctionKey pressed) {
        SignedOnUser.becomeRegularUser(request);
        return navigation.transfer(request, to.program(),
                Handover.from(PROGRAM, pressed).withCard(to.accountNumber(), to.cardNumber()));
    }
}
