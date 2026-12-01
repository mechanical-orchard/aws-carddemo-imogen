package carddemo.web.reportrequest;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import static carddemo.web.navigation.Programs.SIGN_ON;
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
 * The screen that asks for a transaction report. Replaces program CORPT00C (transaction CR00)
 * together with {@link ReportRequest}.
 *
 * <p>A request is one of two things. If it comes from a page of this form, it is a key pressed
 * on the form. Anything else is an arrival from another screen: the form is shown fresh and
 * empty, and neither the fields nor the key of that request are used.
 *
 * <p>The screen asks nothing about the user: every signed-on user gets the same form. A request
 * with nobody signed on is handled by the access filter before it gets here.
 */
@Controller
@RequestMapping("/reports")
public class ReportRequestController {

    private static final String PROGRAM = Programs.REPORT_REQUEST;
    private static final String VIEW = "reportrequest";

    private final Screens screens;
    private final Navigation navigation;
    private final ReportRequest reportRequest;

    ReportRequestController(Screens screens, Navigation navigation, ReportRequest reportRequest) {
        this.screens = screens;
        this.navigation = navigation;
        this.reportRequest = reportRequest;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        ReportRequestForm form = new ReportRequestForm();
        ScreenPage page = screens.page(PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        if (!page.isReceived()) {
            reportRequest.showOnArrival(form, page);
            return VIEW;
        }
        switch (page.key()) {
            case ENTER -> reportRequest.requestReport(form, page);
            case F3 -> {
                return returnToMainMenu(request);
            }
            default -> reportRequest.rejectKey(form, page);
        }
        return VIEW;
    }

    /**
     * Goes to the main menu, whichever screen handed over to this one. The menu starts fresh
     * with no message: no field of the form goes with the hand-over.
     */
    private String returnToMainMenu(HttpServletRequest request) {
        return navigation.returnToCaller(request, MAIN_MENU, SIGN_ON, Handover.from(PROGRAM, FunctionKey.F3));
    }
}
