package carddemo.web.userdelete;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the form that deletes a user: the user id, the one field the user types into,
 * and the first name, last name and type of the user that was looked up, which are display
 * only.
 */
public final class UserDeleteForm {

    public final Field userId = Field.input("USRIDIN", 8).initialCursor();

    public final Field firstName = Field.output("FNAME", 20);
    public final Field lastName = Field.output("LNAME", 20);
    public final Field userType = Field.output("USRTYPE", 1);

    /** Every field, in the order of the form. */
    public List<Field> fields() {
        return List.of(userId, firstName, lastName, userType);
    }
}
