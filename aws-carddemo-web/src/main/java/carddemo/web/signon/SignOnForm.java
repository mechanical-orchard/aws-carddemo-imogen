package carddemo.web.signon;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the sign-on screen, apart from the header and message line every screen shares.
 *
 * <p>The password field never shows its content, and it starts out holding eight underscores. On
 * the original terminal a field the user does not touch is sent back with its previous content, so
 * pressing Enter without typing a password submits those eight characters, not an empty
 * password. The form does the same.
 */
public final class SignOnForm {

    /** The length of the user id and of the password. */
    static final int LENGTH = 8;

    /** What the password field holds before anything is typed or shown in it. */
    private static final String PASSWORD_PLACEHOLDER = "________";

    public final Field applicationName = Field.output("APPLID", 8);
    public final Field systemName = Field.output("SYSID", 8);
    public final Field userId = Field.input("USERID", LENGTH).initialCursor();
    public final Field password = Field.input("PASSWD", LENGTH).dark().initial(PASSWORD_PLACEHOLDER);

    /** Every field, in the order they appear on the screen. */
    public List<Field> fields() {
        return List.of(applicationName, systemName, userId, password);
    }
}
