package carddemo.web.userupdate;

import carddemo.web.data.DataFiles;
import carddemo.web.data.FileResult;
import carddemo.web.data.ReadResult;
import carddemo.web.data.UserRepository;
import carddemo.web.fieldrules.Text;
import carddemo.web.navigation.Programs;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Looks up a user and saves changes to the first name, last name, password and user type.
 * Replaces program COUSR02C (transaction CU02). Enter looks up the user whose id is in the user
 * id field; F5 saves the four other fields to the user whose id is in that field at the time,
 * looked up or not; F3 does what F5 does and leaves. The only rule is that no field may be
 * blank, and every value is used exactly as typed: no trimming, no upper case.
 *
 * <p>One key press can fill in the page two or three times, each time replacing the one before:
 * once when the user is read, and again in the step that asked for the read. The steps run in
 * the original's order so that the message and cursor the user sees are the last ones set, as
 * in the original.
 */
@Component
class UserUpdate {

    static final String PROGRAM = Programs.USER_UPDATE;

    private static final String USER_ID_EMPTY = "User ID can NOT be empty...";
    private static final String FIRST_NAME_EMPTY = "First Name can NOT be empty...";
    private static final String LAST_NAME_EMPTY = "Last Name can NOT be empty...";
    private static final String PASSWORD_EMPTY = "Password can NOT be empty...";
    private static final String USER_TYPE_EMPTY = "User Type can NOT be empty...";
    private static final String PRESS_F5_TO_SAVE = "Press PF5 key to save your updates ...";
    private static final String NOTHING_CHANGED = "Please modify to update ...";
    private static final String USER_ID_NOT_FOUND = "User ID NOT found...";
    private static final String LOOKUP_FAILED = "Unable to lookup User...";
    private static final String UPDATE_FAILED = "Unable to Update User...";

    private static final Logger log = LoggerFactory.getLogger(UserUpdate.class);

    /**
     * The working values of one key press: the five fields as the page will show them, the
     * message and where the cursor goes. All of it starts fresh with every key press.
     */
    private static final class KeyPress {
        private final UserUpdateForm form;
        private final ScreenPage page;
        private final UserUpdateState state;

        /** The five fields, each at the full length of its form field. */
        private String userId;
        private String firstName;
        private String lastName;
        private String password;
        private String userType;

        /** Whether a check or a file operation has failed so far. */
        private boolean rejected;

        private String message = "";

        /** How the message line shows: as an error unless set otherwise. */
        private Message.Kind messageKind = Message.Kind.ERROR;

        /** The fields that requested the cursor; it goes to the first of them in the order of the form. */
        private final Set<Field> cursorRequests = new HashSet<>();

        /** A key press with all five fields empty (never filled in). */
        KeyPress(UserUpdateForm form, ScreenPage page, UserUpdateState state) {
            this.form = form;
            this.page = page;
            this.state = state;
            userId = RecordCodec.neverFilled(form.userId.getLength());
            firstName = RecordCodec.neverFilled(form.firstName.getLength());
            lastName = RecordCodec.neverFilled(form.lastName.getLength());
            password = RecordCodec.neverFilled(form.password.getLength());
            userType = RecordCodec.neverFilled(form.userType.getLength());
        }

        /**
         * Takes the five fields as they came back from the page. Clear, PA1 and PA2 bring no
         * field back: all five are then empty, a password a lookup had put on the page included.
         */
        KeyPress withWhatTheUserTyped() {
            userId = form.userId.typed();
            firstName = form.firstName.typed();
            lastName = form.lastName.typed();
            password = form.password.typed();
            userType = form.userType.typed();
            return this;
        }

        /** Fills the first name, last name, password and user type with spaces. */
        void blankAllButTheUserId() {
            firstName = RecordCodec.text("", form.firstName.getLength());
            lastName = RecordCodec.text("", form.lastName.getLength());
            password = RecordCodec.text("", form.password.getLength());
            userType = RecordCodec.text("", form.userType.getLength());
        }
    }

    private final DataFiles files;
    private final UserRepository users;

    UserUpdate(DataFiles files, UserRepository users) {
        this.files = files;
        this.users = users;
    }

    /**
     * The form on arrival from another screen: empty, with the cursor in the user id. When the
     * user list handed over a selected user, that id goes into the user id field and the
     * user is looked up as by Enter.
     *
     * @param caller the program name of the screen the user came from; blank when none is named
     * @param selectedUserId the user id selected on the list; blank when none
     */
    void showOnArrival(UserUpdateForm form, ScreenPage page, String caller, String selectedUserId) {
        KeyPress press = new KeyPress(form, page, new UserUpdateState(caller));
        press.cursorRequests.add(form.userId);
        if (!Field.isBlank(selectedUserId)) {
            press.userId = RecordCodec.text(selectedUserId, form.userId.getLength());
            lookUp(press);
        }
        show(press);
    }

    /** Enter: looks up the user whose id was typed. */
    void lookUpUser(UserUpdateForm form, ScreenPage page, UserUpdateState state) {
        lookUp(new KeyPress(form, page, state).withWhatTheUserTyped());
    }

    /**
     * Shows the user whose id is in the user id field. A blank id is rejected, and the four
     * other fields stay as typed. Otherwise the four are blanked and the user is read. Found,
     * the user's first name, last name, password and type fill the four fields, each as stored;
     * not found or not readable, the four stay blank under the message for that outcome. Either
     * way, anything typed into the four fields is gone: Enter never saves.
     */
    private void lookUp(KeyPress press) {
        if (Field.isBlank(press.userId)) {
            reject(press, USER_ID_EMPTY, press.form.userId);
        } else {
            press.cursorRequests.add(press.form.userId);
        }

        if (!press.rejected) {
            press.blankAllButTheUserId();
            UserRecord user = readUserForUpdate(press);
            if (!press.rejected) {
                press.firstName = user.getFirstName();
                press.lastName = user.getLastName();
                press.password = user.getPassword();
                press.userType = user.getType();
                show(press);
            }
        }
    }

    /**
     * F5, and the first half of F3: saves the form as typed. The five fields are checked in the
     * order user id, first name, last name, password, user type; the first blank one is rejected
     * with its message and the cursor, and nothing is read. When all five hold something, the
     * user whose id came back in the user id field is read and rewritten as one unit of work,
     * whether or not the page showed that user: the screen uses only the id.
     *
     * <p>After F3 the controller goes to the calling screen no matter what happened here, so the
     * message set here is never seen.
     */
    void saveUser(UserUpdateForm form, ScreenPage page, UserUpdateState state) {
        KeyPress press = new KeyPress(form, page, state).withWhatTheUserTyped();
        if (Field.isBlank(press.userId)) {
            reject(press, USER_ID_EMPTY, form.userId);
        } else if (Field.isBlank(press.firstName)) {
            reject(press, FIRST_NAME_EMPTY, form.firstName);
        } else if (Field.isBlank(press.lastName)) {
            reject(press, LAST_NAME_EMPTY, form.lastName);
        } else if (Field.isBlank(press.password)) {
            reject(press, PASSWORD_EMPTY, form.password);
        } else if (Field.isBlank(press.userType)) {
            reject(press, USER_TYPE_EMPTY, form.userType);
        } else {
            press.cursorRequests.add(form.firstName);
        }

        if (!press.rejected) {
            files.unitOfWork(unit -> saveWhatChanged(press));
        }
    }

    /**
     * Reads the user as it is in the file now and rewrites it when the form differs. Each of
     * first name, last name, password and type is compared with the stored value, character for
     * character at the full length of the field. When none differs the message is 'Please modify
     * to update ...' and nothing is written. "Changed" therefore means that the page differs
     * from the file as it is now: a change someone else made since the lookup is overwritten by
     * what is still on the page, and nothing reports it.
     *
     * <p>A read that found nothing, or failed, does not stop the save. The user in hand then
     * has the id and nothing else, so the four fields, none of them blank, differ from it, and
     * the rewrite is attempted for a user that was never read. The file rejects it, the message
     * is 'Unable to Update User...', and nothing is written: F5 cannot add a user. As in
     * the original.
     */
    private KeyPress saveWhatChanged(KeyPress press) {
        UserRecord user = readUserForUpdate(press);

        boolean changed = false;
        if (!press.firstName.equals(user.getFirstName())) {
            user.setFirstName(press.firstName);
            changed = true;
        }
        if (!press.lastName.equals(user.getLastName())) {
            user.setLastName(press.lastName);
            changed = true;
        }
        if (!press.password.equals(user.getPassword())) {
            user.setPassword(press.password);
            changed = true;
        }
        if (!press.userType.equals(user.getType())) {
            user.setType(press.userType);
            changed = true;
        }

        if (changed) {
            rewriteUser(press, user);
        } else {
            press.message = NOTHING_CHANGED;
            press.messageKind = Message.Kind.ERROR;
            show(press);
        }
        return press;
    }

    /**
     * Reads the user with the whole eight characters of the user id field as the key, holding
     * it for an update, and shows the result. Found: 'Press PF5 key to save your updates ...'
     * as information. No such user: an error with the cursor in the user id. Any other failure
     * is logged and shown as 'Unable to lookup User...' with the cursor in the first name.
     *
     * @return the user as stored, or a user with only the id set when none was read
     */
    private UserRecord readUserForUpdate(KeyPress press) {
        UserRecord user = new UserRecord();
        user.setId(press.userId);
        ReadResult<UserRecord> read = users.readForUpdate(press.userId);
        switch (read.status()) {
            case NORMAL -> {
                user = read.record();
                press.message = PRESS_F5_TO_SAVE;
                press.messageKind = Message.Kind.INFO;
                show(press);
            }
            case NOT_FOUND -> reject(press, USER_ID_NOT_FOUND, press.form.userId);
            default -> {
                log.warn(read.result().logLine());
                reject(press, LOOKUP_FAILED, press.form.firstName);
            }
        }
        return user;
    }

    /**
     * Rewrites the user and shows the result. Saved, a success message names the user id up to
     * its first space, and the fields stay as typed, which is what was saved. The two failures
     * do not set how the message shows: it shows as information after a read that found the
     * user, and as an error after one that did not.
     */
    private void rewriteUser(KeyPress press, UserRecord user) {
        FileResult rewritten = users.rewrite(user);
        switch (rewritten.status()) {
            case NORMAL -> {
                press.message = "User " + Text.upToFirstSpace(user.getId()) + " has been updated ...";
                press.messageKind = Message.Kind.SUCCESS;
                show(press);
            }
            case NOT_FOUND -> reject(press, USER_ID_NOT_FOUND, press.form.userId);
            default -> {
                log.warn(rewritten.logLine());
                reject(press, UPDATE_FAILED, press.form.firstName);
            }
        }
    }

    /**
     * F4: fills the five fields with spaces, with no message and the cursor in the user id.
     * Nothing is read or written, and the screen to return to stays the same.
     */
    void clearForm(UserUpdateForm form, ScreenPage page, UserUpdateState state) {
        KeyPress press = new KeyPress(form, page, state).withWhatTheUserTyped();
        press.cursorRequests.add(form.userId);
        press.userId = RecordCodec.text("", form.userId.getLength());
        press.blankAllButTheUserId();
        show(press);
    }

    /**
     * Shows the invalid-key message for any key the screen does not use. The five fields are
     * shown as typed; nothing is read or written. No field requests the cursor, so it is where
     * the form puts it, in the user id.
     */
    void rejectKey(UserUpdateForm form, ScreenPage page, UserUpdateState state) {
        KeyPress press = new KeyPress(form, page, state).withWhatTheUserTyped();
        press.message = Message.INVALID_KEY.text();
        show(press);
    }

    /** Marks the key press rejected and shows the message with the cursor in the field. */
    private void reject(KeyPress press, String message, Field cursor) {
        press.rejected = true;
        press.message = message;
        press.cursorRequests.add(cursor);
        show(press);
    }

    /**
     * Shows the five fields as they are in the key press now, with its message, the cursor in
     * the first field that requested it, and the state the page carries to the next key.
     *
     * <p>The password goes out like the other fields; the page keeps it without displaying it.
     * A password of spaces is not a password, so the field is then left empty and a later key
     * brings nothing back for it.
     */
    private void show(KeyPress press) {
        UserUpdateForm form = press.form;
        form.userId.show(press.userId);
        form.firstName.show(press.firstName);
        form.lastName.show(press.lastName);
        form.password.show(Field.isBlank(press.password) ? null : press.password);
        form.userType.show(press.userType);
        Field cursor = form.fields().stream().filter(press.cursorRequests::contains).findFirst().orElse(null);
        press.page.keep(press.state).cursor(cursor).message(new Message(press.message, press.messageKind));
    }
}
