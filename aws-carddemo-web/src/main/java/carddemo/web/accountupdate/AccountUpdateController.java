package carddemo.web.accountupdate;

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
 * The screen that changes an account and its customer. Replaces the entry of program COACTUPC
 * (transaction CAUP).
 *
 * <p>A request is one of three things. A page of this screen that comes back is a key press in
 * a conversation, and brings the state it carried. A hand-over from another screen starts a
 * conversation with the numbers that screen carried. Anything else starts one from nothing; the
 * screen then runs without asking for a sign-on, as the original does.
 */
@Controller
@RequestMapping("/accounts/update")
public class AccountUpdateController {

    private static final String PROGRAM = AccountUpdate.PROGRAM;
    private static final String VIEW = "accountupdate";

    private final Screens screens;
    private final Navigation navigation;
    private final AccountUpdate accountUpdate;

    AccountUpdateController(Screens screens, Navigation navigation, AccountUpdate accountUpdate) {
        this.screens = screens;
        this.navigation = navigation;
        this.accountUpdate = accountUpdate;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        AccountUpdateForm form = new AccountUpdateForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        FunctionKey key = page.key();
        AccountUpdateState state = page.state(AccountUpdateState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            key = handover.map(Handover::key).orElse(key);
            state = handover.map(AccountUpdateState::handedOver).orElse(AccountUpdateState.OPENED_DIRECTLY);
        }

        AccountUpdateResponse response = accountUpdate.respond(key, state, form, page);
        if (response instanceof AccountUpdateResponse.HandOver handOver) {
            return handOver(request, handOver, key);
        }
        if (response instanceof AccountUpdateResponse.AbnormalEnd abnormalEnd) {
            return PlainPage.rawData(model, abnormalEnd.report());
        }
        return VIEW;
    }

    /**
     * Goes to the screen that called this one, or to the main menu, handing over this screen's
     * program name, the key pressed and the account, customer and card number the conversation
     * left. From here the user goes on as a regular user, whoever signed on. As in the original.
     */
    private String handOver(HttpServletRequest request, AccountUpdateResponse.HandOver to, FunctionKey pressed) {
        SignedOnUser.becomeRegularUser(request);
        return navigation.transfer(request, to.program(), Handover.from(PROGRAM, pressed)
                .withNumbers(to.accountNumber(), to.customerNumber(), to.cardNumber()));
    }
}
