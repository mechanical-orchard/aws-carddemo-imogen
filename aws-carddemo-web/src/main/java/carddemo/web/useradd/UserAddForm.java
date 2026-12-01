package carddemo.web.useradd;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The five fields the user types into on the form that adds a user. None has initial content,
 * so each comes back as typed, padded on the right with spaces, and a field nothing was typed
 * into comes back empty (never filled in).
 *
 * <p>The password field does not display what it holds. Like every field of the form it comes
 * back with every key except Clear, PA1 and PA2, which bring no field back.
 */
public final class UserAddForm {

    public final Field firstName = Field.input("FNAME", 20).initialCursor();
    public final Field lastName = Field.input("LNAME", 20);
    public final Field userId = Field.input("USERID", 8);
    public final Field password = Field.input("PASSWD", 8).dark();
    public final Field userType = Field.input("USRTYPE", 1);

    /** Every field, in the order of the form. */
    public List<Field> fields() {
        return List.of(firstName, lastName, userId, password, userType);
    }
}
