package carddemo.web.cardlist;

import carddemo.web.access.SignedOnUser;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The screen that lists credit cards.
 *
 * <p>A request is one of three things. A page of this screen that comes back is a key pressed on
 * the list: the filters and selection codes are read, and what that page carried decides what
 * the key does. A user handed over from another screen, or a signed-on user opening the address,
 * arrives from elsewhere: the first page, nothing read, and the key is the one pressed on that
 * screen. Anything else is the address opened with nobody signed on, which this screen handles
 * itself: the route needs no sign-on.
 */
@Controller
@RequestMapping("/cards")
public class CardListController {

    private static final String VIEW = "cardlist";

    /** The keys with which nothing the user typed comes back. */
    private static final Set<String> KEYS_WITHOUT_FIELDS = Set.of("CLEAR", "PA1", "PA2");

    private final Screens screens;
    private final Navigation navigation;
    private final CardList cardList;

    CardListController(Screens screens, Navigation navigation, CardList cardList) {
        this.screens = screens;
        this.navigation = navigation;
        this.cardList = cardList;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    String respond(HttpServletRequest request, Model model) {
        CardListForm form = new CardListForm();
        ScreenPage page = screens.page(CardList.PROGRAM, request, form.fields());
        model.addAttribute("page", page).addAttribute("form", form);

        CardList.CameFrom cameFrom = CardList.CameFrom.THIS_SCREEN;
        FunctionKey key = page.key();
        if (!page.isReceived()) {
            Optional<Handover> handover = navigation.arrival(request, CardList.PROGRAM);
            cameFrom = handover.isPresent() ? CardList.CameFrom.ANOTHER_SCREEN : CardList.CameFrom.NOWHERE;
            key = handover.map(Handover::key).orElse(key);
        }
        String keyName = request.getParameter("key");
        boolean fieldsCameBack = keyName == null || !KEYS_WITHOUT_FIELDS.contains(keyName);
        CardListResponse response = cardList.respond(cameFrom, key, fieldsCameBack, form, page);
        if (response.nextScreen() != null) {
            return goTo(request, response.nextScreen(), key);
        }
        if (response.endedAbnormally()) {
            signOff(request);
        }
        return VIEW;
    }

    /**
     * Goes to the main menu on F3, or to the card view or the card update for a selected row.
     * The list hands over itself as the caller, the key and the account and card number; what
     * its page carried stays behind, so every return starts at the first page. From here the
     * user goes on as a regular user, whoever signed on; an administrator stays one only while
     * the list is shown. As in the original.
     */
    private String goTo(HttpServletRequest request, CardList.NextScreen to, FunctionKey pressed) {
        SignedOnUser.becomeRegularUser(request);
        return navigation.transfer(request, to.program(),
                Handover.from(CardList.PROGRAM, pressed).withCard(to.accountNumber(), to.cardNumber()));
    }

    /**
     * The list could not be read at all: the card file is empty, no card is at or after the
     * card the read starts from, or the file cannot be opened. The original then ends abnormally
     * before it shows anything, and keeps nothing, not even who is signed on. A web request
     * needs a response, so the page is shown as it would have been, with the message of the
     * failed read, and the session ends with it: the next request is sent to the sign-on screen,
     * unless it asks for this screen, which needs no sign-on.
     */
    private static void signOff(HttpServletRequest request) {
        SignedOnUser.signOff(request);
    }
}
