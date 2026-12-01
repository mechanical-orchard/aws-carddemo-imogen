package carddemo.web.mainmenu;

import carddemo.web.access.UserType;
import carddemo.web.records.RecordCodec;
import java.util.List;

/**
 * One option of the main menu.
 *
 * @param number the number the option is chosen by
 * @param name what the option's line says, padded with spaces to 35 characters
 * @param program the program name of the screen the option leads to
 * @param userType the type of user the option is for
 */
record MainMenuOption(int number, String name, String program, UserType userType) {

    /**
     * The eleven options, each for a regular user. The screen of the last one belongs to an
     * optional extension of the application that may not be installed.
     */
    static final List<MainMenuOption> ALL = List.of(
            new MainMenuOption(1, "Account View", "COACTVWC", UserType.USER),
            new MainMenuOption(2, "Account Update", "COACTUPC", UserType.USER),
            new MainMenuOption(3, "Credit Card List", "COCRDLIC", UserType.USER),
            new MainMenuOption(4, "Credit Card View", "COCRDSLC", UserType.USER),
            new MainMenuOption(5, "Credit Card Update", "COCRDUPC", UserType.USER),
            new MainMenuOption(6, "Transaction List", "COTRN00C", UserType.USER),
            new MainMenuOption(7, "Transaction View", "COTRN01C", UserType.USER),
            new MainMenuOption(8, "Transaction Add", "COTRN02C", UserType.USER),
            new MainMenuOption(9, "Transaction Reports", "CORPT00C", UserType.USER),
            new MainMenuOption(10, "Bill Payment", "COBIL00C", UserType.USER),
            new MainMenuOption(11, "Pending Authorization View", "COPAUS0C", UserType.USER));

    MainMenuOption {
        name = RecordCodec.text(name, 35);
    }
}
