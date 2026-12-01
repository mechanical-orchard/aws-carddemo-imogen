package carddemo.web.transactionview;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import static carddemo.web.navigation.Programs.TRANSACTION_LIST;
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
 * The screen that shows one transaction ({@link TransactionView}).
 *
 * <p>A request is one of two things. A page of this screen that comes back is a key pressed on
 * it. Anything else is an arrival from another screen, the main menu or the transaction list:
 * the form is shown from scratch, with the transaction selected on the list when one was
 * handed over, and the key that brought the user is not treated as a key of this screen.
 *
 * <p>A request with nobody signed on is sent to the sign-on screen by the access filter before
 * this controller is reached. The screen itself does not check who the user is.
 */
@Controller
@RequestMapping("/transactions/view")
public class TransactionViewController {

    private static final String PROGRAM = TransactionView.PROGRAM;
    private static final String VIEW = "transactionview";

    private final Screens screens;
    private final Navigation navigation;
    private final TransactionView transactionView;

    TransactionViewController(Screens screens, Navigation navigation, TransactionView transactionView) {
        this.screens = screens;
        this.navigation = navigation;
        this.transactionView = transactionView;
    }

    /** Every page shown carries the calling screen, on arrival and after every key press. */
    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        TransactionViewForm form = new TransactionViewForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        TransactionViewState state = page.state(TransactionViewState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            page.keep(handover.map(TransactionViewState::handedOver).orElse(TransactionViewState.OPENED_DIRECTLY));
            transactionView.showOnArrival(form, page, handover.map(Handover::selected).orElse(""));
            return VIEW;
        }
        page.keep(state);
        switch (page.key()) {
            case ENTER -> transactionView.lookUpTypedTransaction(form, page);
            case F3 -> {
                return returnToCaller(request, state);
            }
            case F4 -> transactionView.clearForm(form, page);
            case F5 -> {
                return goToTransactionList(request);
            }
            default -> transactionView.rejectKey(form, page);
        }
        return VIEW;
    }

    /**
     * F3: goes to the screen the user came from, or to the main menu when there was none. The
     * position of the list the view was opened from goes back as it came. Nothing is read,
     * the id field is ignored, and nothing of the transaction shown is handed over.
     */
    private String returnToCaller(HttpServletRequest request, TransactionViewState state) {
        return navigation.returnToCaller(request, state.caller(), MAIN_MENU,
                Handover.from(PROGRAM, FunctionKey.F3));
    }

    /**
     * F5: goes to the transaction list, whichever screen opened the view. The list starts from
     * its beginning; the id typed or shown here is not handed to it.
     */
    private String goToTransactionList(HttpServletRequest request) {
        return navigation.transfer(request, TRANSACTION_LIST, Handover.from(PROGRAM, FunctionKey.F5));
    }
}
