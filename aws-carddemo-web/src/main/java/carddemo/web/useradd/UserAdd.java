package carddemo.web.useradd;

import carddemo.web.data.FileResult;
import carddemo.web.data.UserRepository;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import org.springframework.stereotype.Component;

/**
 * Adds a user to the user file from the five fields of the form. Replaces program COUSR01C
 * (transaction CU01). The only rule is that no field may be blank. Nothing is read before the
 * write: an existing user is safe because the file rejects a user id it already has.
 *
 * <p>The screen remembers nothing between two key presses. Unless the form is cleared, every
 * field is shown again as the user typed it.
 */
@Component
class UserAdd {

    private final UserRepository users;

    UserAdd(UserRepository users) {
        this.users = users;
    }

    /** The form on arrival from another screen: empty, no message, the cursor in the first name. */
    void showOnArrival(UserAddForm form, ScreenPage page) {
        page.cursor(form.firstName);
    }

    /**
     * Shows the invalid-key message for any key but Enter, F3 and F4. That includes F12, although
     * the key legend lists it. The form is shown as typed; nothing is checked or written. Clear,
     * PA1 and PA2 bring no field back, so after them the form is empty.
     */
    void rejectKey(UserAddForm form, ScreenPage page) {
        page.cursor(form.firstName).message(Message.INVALID_KEY);
        showAsTyped(form);
    }

    /**
     * Adds the user when all five fields hold something. They are checked in the order first
     * name, last name, user id, password, user type; the first blank one gets its message and
     * the cursor, and the rest are not checked. There is no other validation: no length, no
     * character set, no particular user type. The user is stored exactly as typed.
     */
    void addUser(UserAddForm form, ScreenPage page) {
        if (Field.isBlank(form.firstName.typed())) {
            page.cursor(form.firstName).message(Message.error("First Name can NOT be empty..."));
        } else if (Field.isBlank(form.lastName.typed())) {
            page.cursor(form.lastName).message(Message.error("Last Name can NOT be empty..."));
        } else if (Field.isBlank(form.userId.typed())) {
            page.cursor(form.userId).message(Message.error("User ID can NOT be empty..."));
        } else if (Field.isBlank(form.password.typed())) {
            page.cursor(form.password).message(Message.error("Password can NOT be empty..."));
        } else if (Field.isBlank(form.userType.typed())) {
            page.cursor(form.userType).message(Message.error("User Type can NOT be empty..."));
        } else {
            page.cursor(form.firstName);
            UserRecord user = new UserRecord();
            user.setId(form.userId.typed());
            user.setFirstName(form.firstName.typed());
            user.setLastName(form.lastName.typed());
            user.setPassword(form.password.typed());
            user.setType(form.userType.typed());
            writeUser(user, form, page);
            return;
        }
        showAsTyped(form);
    }

    /**
     * Writes the new user and shows the result.
     *
     * <ul>
     *   <li>Written: the form is cleared and the screen's one success message names the user
     *       id, up to its first space.
     *   <li>The user id exists already: the form is shown as typed. The cursor stays in the
     *       first name, not the user id. As in the original.
     *   <li>Any other failure: the form is shown as typed with a general message. The file's
     *       answer and reason code are not shown.
     * </ul>
     */
    private void writeUser(UserRecord user, UserAddForm form, ScreenPage page) {
        FileResult written = users.write(user);
        switch (written.status()) {
            case NORMAL -> {
                clearForm(form, page);
                page.message(Message.success("User " + Text.upToFirstSpace(user.getId()) + " has been added ..."));
            }
            case DUPLICATE_KEY, DUPLICATE_RECORD -> {
                page.message(Message.error("User ID already exist..."));
                showAsTyped(form);
            }
            default -> {
                page.cursor(form.firstName).message(Message.error("Unable to Add User..."));
                showAsTyped(form);
            }
        }
    }

    /**
     * Fills the five fields with spaces, the password among them, and puts the cursor in the
     * first name. That is all F4 does: no message, nothing checked, nothing written, and a user
     * added before stays added.
     */
    void clearForm(UserAddForm form, ScreenPage page) {
        page.cursor(form.firstName);
        form.firstName.show(RecordCodec.text("", form.firstName.getLength()));
        form.lastName.show(RecordCodec.text("", form.lastName.getLength()));
        form.userId.show(RecordCodec.text("", form.userId.getLength()));
        showPassword(form, RecordCodec.text("", form.password.getLength()));
        form.userType.show(RecordCodec.text("", form.userType.getLength()));
    }

    /** Shows each field as it came back from the page, character for character. */
    private static void showAsTyped(UserAddForm form) {
        form.firstName.show(form.firstName.typed());
        form.lastName.show(form.lastName.typed());
        form.userId.show(form.userId.typed());
        showPassword(form, form.password.typed());
        form.userType.show(form.userType.typed());
    }

    /**
     * Puts content into the password field, or nothing when the content is blank. A password of
     * spaces is not a password, and a terminal shows it the same as an empty field. Left out of
     * the page, it comes back as an empty field instead of spaces, and {@link #addUser} treats
     * the two the same.
     */
    private static void showPassword(UserAddForm form, String content) {
        form.password.show(Field.isBlank(content) ? null : content);
    }
}
