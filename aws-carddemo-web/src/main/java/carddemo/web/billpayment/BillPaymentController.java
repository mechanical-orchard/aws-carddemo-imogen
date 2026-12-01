package carddemo.web.billpayment;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Programs;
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
 * The screen that pays the full balance of one account. Replaces program COBIL00C (transaction
 * CB00).
 *
 * <p>A request is one of two things. A bill payment page that comes back is a key pressed on the
 * form. Any other request is an arrival from another screen: it gets the empty form, and anything
 * else in the request is ignored.
 *
 * <p>The screen does not check who the user is: whoever is signed on may look up and pay any account.
 * A request with nobody signed on never gets here; the access filter sends it to sign-on first.
 */
@Controller
@RequestMapping("/bill-payment")
public class BillPaymentController {

    private static final String PROGRAM = Programs.BILL_PAYMENT;
    private static final String VIEW = "billpayment";

    private final Screens screens;
    private final Navigation navigation;
    private final BillPayment billPayment;

    BillPaymentController(Screens screens, Navigation navigation, BillPayment billPayment) {
        this.screens = screens;
        this.navigation = navigation;
        this.billPayment = billPayment;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        BillPaymentForm form = new BillPaymentForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        Optional<BillPaymentState> state = page.state(BillPaymentState.class);
        if (state.isEmpty()) {
            String caller = navigation.arrival(request, PROGRAM).map(Handover::fromProgram).orElse("");
            billPayment.showOnArrival(form, page, caller);
            return VIEW;
        }
        switch (page.key()) {
            case ENTER -> {
                if (billPayment.lookUpOrPay(form, page, state.get()) == BillPaymentResponse.SESSION_ENDED) {
                    endSession(request, page);
                }
            }
            case F3 -> {
                return returnToCaller(request, state.get().caller());
            }
            case F4 -> billPayment.clearForm(form, page, state.get());
            default -> billPayment.rejectKey(form, page, state.get());
        }
        return VIEW;
    }

    /**
     * F3: back to the screen the user came from, or to the main menu when there was none. Nothing
     * typed on the form is handed over, so that screen starts fresh.
     */
    private String returnToCaller(HttpServletRequest request, String caller) {
        return navigation.returnToCaller(request, caller, MAIN_MENU, Handover.from(PROGRAM, FunctionKey.F3));
    }

    /**
     * Ends the session after a payment that broke off because the transaction file could not be
     * searched. The page just built is still shown, but it carries no state and the user is signed
     * off, so the next request goes to the sign-on screen. The original ends abnormally at this
     * point and forgets who was signed on.
     */
    private static void endSession(HttpServletRequest request, ScreenPage page) {
        page.keep(null);
        SignedOnUser.signOff(request);
    }
}
