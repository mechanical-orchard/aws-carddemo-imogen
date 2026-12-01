package carddemo.web.screen;

import carddemo.web.navigation.Routes;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The application's own error page for every request that ends in an error status, whatever
 * the method and whatever the client accepts: an address that is not a page, a request a screen
 * does not take, or a failure nobody expected. The page says what happened in a sentence and
 * never shows a stack trace; the failure itself goes to the log.
 */
@Controller
public class ErrorPageController implements ErrorController {

    private static final Logger log = LoggerFactory.getLogger(ErrorPageController.class);

    private final Routes routes;

    public ErrorPageController(Routes routes) {
        this.routes = routes;
    }

    @RequestMapping("${server.error.path:/error}")
    public String error(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        HttpStatus status = code instanceof Integer i && HttpStatus.resolve(i) != null
                ? HttpStatus.valueOf(i) : HttpStatus.NOT_FOUND;
        if (request.getAttribute(RequestDispatcher.ERROR_EXCEPTION) instanceof Throwable failure) {
            log.error("Request {} failed", request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI), failure);
        }
        response.setStatus(status.value());
        model.addAttribute("status", status.value());
        model.addAttribute("reason", status == HttpStatus.NOT_FOUND ? "Page not found" : status.getReasonPhrase());
        model.addAttribute("explanation", explanation(status));
        model.addAttribute("signOnUrl", routes.signOn().url());
        return "error";
    }

    private static String explanation(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "There is no page at this address.";
        }
        if (status.is4xxClientError()) {
            return "The request could not be accepted.";
        }
        return "The request could not be completed. Nothing more is known here; the details are in the application log.";
    }
}
