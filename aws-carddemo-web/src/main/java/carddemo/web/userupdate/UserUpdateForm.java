package carddemo.web.userupdate;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The five fields of the form that updates a user: the user id, the first name, the last name,
 * the password and the user type. All five can be typed into at any time, the user id after a
 * lookup as well, and each comes back with every key except Clear, PA1 and PA2.
 *
 * <p>The password field does not display what it holds. A lookup puts the user's password into
 * it, and it comes back unchanged as long as nobody types over it.
 */
public final class UserUpdateForm {

    public final Field userId = Field.input("USRIDIN", 8).initialCursor();
    public final Field firstName = Field.input("FNAME", 20);
    public final Field lastName = Field.input("LNAME", 20);
    public final Field password = Field.input("PASSWD", 8).dark();
    public final Field userType = Field.input("USRTYPE", 1);

    /** Every field, in the order of the form. */
    public List<Field> fields() {
        return List.of(userId, firstName, lastName, password, userType);
    }
}
