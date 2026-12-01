package carddemo.web.transactionadd;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import static carddemo.web.navigation.Programs.SIGN_ON;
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
 * The screen that adds a transaction. Replaces program COTRN02C (transaction CT02) together with
 * {@link TransactionAdd}.
 *
 * <p>A request is one of two things. If it comes from a page of this form, it is a key pressed
 * on the form. Anything else is an arrival from another screen: the form is shown fresh, and
 * neither the fields nor the key of that request are used.
 *
 * <p>The screen asks nothing about the user: whoever is signed on gets the form and may add. A
 * request with nobody signed on is handled by the access filter before it gets here.
 */
@Controller
@RequestMapping("/transactions/add")
public class TransactionAddController {

    private static final String PROGRAM = TransactionAdd.PROGRAM;
    private static final String VIEW = "transactionadd";

    private final Screens screens;
    private final Navigation navigation;
    private final TransactionAdd transactionAdd;

    TransactionAddController(Screens screens, Navigation navigation, TransactionAdd transactionAdd) {
        this.screens = screens;
        this.navigation = navigation;
        this.transactionAdd = transactionAdd;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        TransactionAddForm form = new TransactionAddForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        TransactionAddState state = page.state(TransactionAddState.class).orElse(null);
        if (state == null) {
            Optional<Handover> handover = navigation.arrival(request, PROGRAM);
            page.keep(new TransactionAddState(handover.map(Handover::fromProgram).orElse("")));
            transactionAdd.showOnArrival(form, page, handover.map(Handover::selected).orElse(""));
            return VIEW;
        }
        page.keep(state);
        switch (page.key()) {
            case ENTER -> transactionAdd.addTransaction(form, page);
            case F3 -> {
                String caller = state.caller();
                return returnToCaller(request, caller == null || caller.isBlank() ? MAIN_MENU : caller);
            }
            case F4 -> transactionAdd.clearForm(form, page);
            case F5 -> transactionAdd.copyLastTransaction(form, page);
            default -> transactionAdd.rejectKey(form, page);
        }
        return VIEW;
    }

    /**
     * Goes to the screen that handed over to this one (the main menu when none is named). That
     * screen starts fresh: no field of the form goes with the hand-over, and nothing is
     * checked, read or written.
     */
    private String returnToCaller(HttpServletRequest request, String toProgram) {
        return navigation.returnToCaller(request, toProgram, SIGN_ON, Handover.from(PROGRAM, FunctionKey.F3));
    }
}
