package carddemo.web.adminmenu;

import carddemo.web.records.RecordCodec;
import java.util.List;

/**
 * One option of the administrators' menu.
 *
 * @param number the number the option is chosen by
 * @param name what the option's line says, padded with spaces to 35 characters
 * @param program the program name of the screen the option leads to
 */
record AdminMenuOption(int number, String name, String program) {

    /**
     * The six options. The screens of the last two belong to an optional extension of the
     * application that may not be installed.
     */
    static final List<AdminMenuOption> ALL = List.of(
            new AdminMenuOption(1, "User List (Security)", "COUSR00C"),
            new AdminMenuOption(2, "User Add (Security)", "COUSR01C"),
            new AdminMenuOption(3, "User Update (Security)", "COUSR02C"),
            new AdminMenuOption(4, "User Delete (Security)", "COUSR03C"),
            new AdminMenuOption(5, "Transaction Type List/Update (Db2)", "COTRTLIC"),
            new AdminMenuOption(6, "Transaction Type Maintenance (Db2)", "COTRTUPC"));

    AdminMenuOption {
        name = RecordCodec.text(name, 35);
    }
}
