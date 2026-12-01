package carddemo.web.signon;

import carddemo.web.SystemSettings;
import carddemo.web.access.SignedOnUser;
import carddemo.web.access.UserType;
import carddemo.web.data.ReadResult;
import carddemo.web.data.UserRepository;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Checks a user id and password against the user file and fills in the sign-on screen. Replaces
 * the logic of program COSGN00C.
 *
 * <p>Nothing is remembered between two key presses. Each response is built from what the user
 * typed and from the user file, and no record is written.
 */
@Component
class SignOn {

    /**
     * The user id and the password as the user typed them: eight characters each. A field the
     * user left alone is empty (never filled in).
     */
    record Credentials(String userId, String password) {

        /** Nothing typed: both fields empty (never filled in). */
        static final Credentials NONE =
                new Credentials(RecordCodec.neverFilled(SignOnForm.LENGTH), RecordCodec.neverFilled(SignOnForm.LENGTH));
    }

    private final UserRepository users;
    private final SystemSettings settings;

    SignOn(UserRepository users, SystemSettings settings) {
        this.users = users;
        this.settings = settings;
    }

    /** The first screen of a session: both fields empty, the cursor on the user id, no message. */
    void showOnArrival(SignOnForm form, ScreenPage page) {
        show(form, page.cursor(form.userId), Credentials.NONE);
    }

    /**
     * Any key but Enter and F3: the invalid-key message over empty fields. What was typed is lost,
     * because only Enter reads the fields. As in the original.
     */
    void rejectKey(SignOnForm form, ScreenPage page) {
        show(form, page.message(Message.INVALID_KEY), Credentials.NONE);
    }

    /**
     * Signs the user on, or shows the screen again with the reason. The user id is checked first,
     * then the password; a blank field gets its own message and the user file is not read.
     *
     * @return the user to sign on, or empty when the sign-on screen is shown again
     */
    Optional<SignedOnUser> signOn(SignOnForm form, ScreenPage page, Credentials typed) {
        if (Field.isBlank(typed.userId())) {
            page.cursor(form.userId).message(Message.error("Please enter User ID ..."));
        } else if (Field.isBlank(typed.password())) {
            page.cursor(form.password).message(Message.error("Please enter Password ..."));
        } else {
            return checkAgainstUserFile(form, page, typed);
        }
        show(form, page, typed);
        return Optional.empty();
    }

    /**
     * Reads the user by the user id in upper case and compares the passwords. The typed password
     * is converted to upper case first and the stored one is not, so a user whose stored password
     * has a lower-case letter can never sign on. As in the original. Any failure shows the screen
     * again with its message.
     */
    private Optional<SignedOnUser> checkAgainstUserFile(SignOnForm form, ScreenPage page, Credentials typed) {
        String userId = Text.upperCase(typed.userId());
        ReadResult<UserRecord> read = users.read(userId);
        switch (read.status()) {
            case NORMAL -> {
                UserRecord user = read.record();
                if (user.getPassword().equals(Text.upperCase(typed.password()))) {
                    return Optional.of(new SignedOnUser(userId, UserType.of(user.getType())));
                }
                page.cursor(form.password).message(Message.error("Wrong Password. Try again ..."));
            }
            case NOT_FOUND -> page.cursor(form.userId).message(Message.error("User not found. Try again ..."));
            default -> page.cursor(form.userId).message(Message.error("Unable to verify the User ..."));
        }
        show(form, page, typed);
        return Optional.empty();
    }

    /**
     * Fills in the screen: the two system names, which only this screen shows, and both fields
     * with what was typed in them.
     */
    private void show(SignOnForm form, ScreenPage page, Credentials typed) {
        form.applicationName.show(settings.applicationId());
        form.systemName.show(settings.systemId());
        form.userId.show(typed.userId());
        form.password.show(typed.password());
    }
}
