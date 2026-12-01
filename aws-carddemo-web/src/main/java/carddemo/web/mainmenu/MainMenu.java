package carddemo.web.mainmenu;

import carddemo.web.fieldrules.Text;
import carddemo.web.navigation.Routes;
import carddemo.web.screen.Field;
import carddemo.web.screen.MenuForm;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Lists the options of the main menu and decides where a chosen option leads. Replaces the logic
 * of program COMEN01C.
 *
 * <p>The menu reads and writes no file and remembers nothing between two key presses. Each
 * response is built from the option list and the option the user typed.
 */
@Component
class MainMenu {

    /** The program of the one option that belongs to an optional extension, which may not be installed. */
    private static final String PENDING_AUTHORIZATIONS = "COPAUS0C";

    private final Routes routes;

    MainMenu(Routes routes) {
        this.routes = routes;
    }

    /** The menu as a user arrives at it: the options, an empty option field and no message. */
    void showOnArrival(MenuForm form) {
        listOptions(form);
    }

    /** Any key but Enter and F3: the menu with the invalid-key message. The option field keeps what was typed. */
    void rejectKey(MenuForm form, ScreenPage page) {
        form.option.show(form.option.typed());
        page.message(Message.INVALID_KEY);
        listOptions(form);
    }

    /**
     * Finds the screen of the option the user typed, or shows the menu again with the reason.
     * The option must be a number from 1 to the number of options, and an option for
     * administrators is rejected for a regular user. Two kinds of option lead nowhere and only
     * show a message: the pending-authorizations option when its screen is not installed, and an
     * option whose program name begins with {@code DUMMY}, which is announced in green as coming
     * soon.
     *
     * @param regularUser whether the signed-on user is a regular user
     * @return the program name of the screen to go to, or empty when the menu is shown again
     */
    Optional<String> choose(MenuForm form, ScreenPage page, boolean regularUser) {
        String option = form.optionNumber();
        form.option.show(option);

        if (!Field.isNumeric(option) || Integer.parseInt(option) > MainMenuOption.ALL.size()
                || Integer.parseInt(option) == 0) {
            page.message(Message.error("Please enter a valid option number..."));
            listOptions(form);
            return Optional.empty();
        }
        MainMenuOption chosen = MainMenuOption.ALL.get(Integer.parseInt(option) - 1);

        if (regularUser && chosen.userType().isAdmin()) {
            page.message(Message.error("No access - Admin Only option... "));
            listOptions(form);
            return Optional.empty();
        }

        if (chosen.program().equals(PENDING_AUTHORIZATIONS)) {
            if (routes.find(chosen.program()).isPresent()) {
                return Optional.of(chosen.program());
            }
            page.message(
                    Message.error("This option " + Text.upTo("  ", chosen.name()) + " is not installed..."));
        } else if (chosen.program().startsWith("DUMMY")) {
            page.message(Message.success("This option " + Text.upToFirstSpace(chosen.name()) + "is coming soon ..."));
        } else {
            return Optional.of(chosen.program());
        }
        listOptions(form);
        return Optional.empty();
    }

    /** Fills one line per option. The screen has one line more than there are options; it stays empty. */
    private static void listOptions(MenuForm form) {
        for (MainMenuOption option : MainMenuOption.ALL) {
            form.showOption(option.number(), option.name());
        }
    }
}
