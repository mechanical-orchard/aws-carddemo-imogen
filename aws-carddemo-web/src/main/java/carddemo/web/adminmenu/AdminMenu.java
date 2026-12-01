package carddemo.web.adminmenu;

import carddemo.web.navigation.Routes;
import carddemo.web.screen.Field;
import carddemo.web.screen.MenuForm;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Lists the options of the administrators' menu and decides where a chosen option leads.
 * Replaces the logic of program COADM01C.
 *
 * <p>The menu reads and writes no file and does not check who the user is. Between two key
 * presses it remembers one thing, which the page carries ({@link AdminMenuState}): whether to
 * respond to the next key or show a fresh menu.
 */
@Component
class AdminMenu {

    /**
     * The message for an option whose screen is not installed. It names no option and is shown in
     * green, like a success. As in the original.
     */
    private static final Message NOT_INSTALLED = Message.success("This option " + "is not installed ...");

    private final Routes routes;

    AdminMenu(Routes routes) {
        this.routes = routes;
    }

    /**
     * Whether the request is a key pressed on a menu page that responds to keys. Any other
     * request gets a fresh menu, and so does any request from the page that reported a screen as
     * not installed.
     */
    boolean shownBefore(ScreenPage page) {
        return page.isReceived() && page.state(AdminMenuState.class).filter(AdminMenuState::shownBefore).isPresent();
    }

    /** The menu as a user arrives at it: the options, an empty option field and no message. */
    void showOnArrival(MenuForm form, ScreenPage page) {
        page.keep(AdminMenuState.RESPONDS_TO_KEYS);
        listOptions(form);
    }

    /** Any key but Enter and F3: the menu with the invalid-key message. The option field keeps what was typed. */
    void rejectKey(MenuForm form, ScreenPage page) {
        page.keep(AdminMenuState.RESPONDS_TO_KEYS);
        form.option.show(form.option.typed());
        page.message(Message.INVALID_KEY);
        listOptions(form);
    }

    /**
     * Finds the screen of the option the user typed, or shows the menu again with the reason.
     * The option must be a number from 1 to the number of options. An option whose screen is not
     * installed only shows a message, and so does one whose program name begins with
     * {@code DUMMY}.
     *
     * @return the program name of the screen to go to, or empty when the menu is shown again
     */
    Optional<String> choose(MenuForm form, ScreenPage page) {
        page.keep(AdminMenuState.RESPONDS_TO_KEYS);
        String option = form.optionNumber();
        form.option.show(option);

        if (!Field.isNumeric(option) || Integer.parseInt(option) > AdminMenuOption.ALL.size()
                || Integer.parseInt(option) == 0) {
            page.message(Message.error("Please enter a valid option number..."));
            listOptions(form);
            return Optional.empty();
        }
        AdminMenuOption chosen = AdminMenuOption.ALL.get(Integer.parseInt(option) - 1);

        if (!chosen.program().startsWith("DUMMY")) {
            if (routes.find(chosen.program()).isPresent()) {
                return Optional.of(chosen.program());
            }
            reportScreenNotInstalled(form, page);
            return Optional.empty();
        }
        page.message(NOT_INSTALLED);
        listOptions(form);
        return Optional.empty();
    }

    /**
     * The menu with the not-installed message, the option still in its field. The next request
     * from this page gets a fresh menu, whichever key is pressed, because the original had already
     * prepared to leave when it found the screen missing. As in the original.
     */
    private void reportScreenNotInstalled(MenuForm form, ScreenPage page) {
        page.keep(AdminMenuState.STARTS_OVER);
        page.message(NOT_INSTALLED);
        listOptions(form);
    }

    /** Fills one line per option. The screen has more lines than there are options; those stay empty. */
    private static void listOptions(MenuForm form) {
        for (AdminMenuOption option : AdminMenuOption.ALL) {
            form.showOption(option.number(), option.name());
        }
    }
}
