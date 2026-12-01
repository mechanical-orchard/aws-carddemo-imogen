package carddemo.web.userdelete;

import carddemo.web.data.DataFiles;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.ReadResult;
import carddemo.web.data.UserRepository;
import carddemo.web.fieldrules.Text;
import carddemo.web.navigation.Programs;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Looks up a user and deletes one. Replaces program COUSR03C (transaction CU03). Enter shows
 * the user whose id is in the user id field; F5 deletes the user whose id is in it, shown or
 * not, and asks for no confirmation. The only rule is that the id may not be blank, and it is
 * used as the key exactly as typed: no trimming, no upper case.
 *
 * <p>Between two key presses the screen keeps only what {@link UserDeleteState} holds.
 */
@Component
class UserDelete {

    static final String PROGRAM = Programs.USER_DELETE;

    private static final Message USER_ID_EMPTY = Message.error("User ID can NOT be empty...");
    private static final Message PRESS_F5_TO_DELETE = Message.info("Press PF5 key to delete this user ...");
    private static final Message USER_ID_NOT_FOUND = Message.error("User ID NOT found...");
    private static final Message LOOKUP_FAILED = Message.error("Unable to lookup User...");
    private static final String UPDATE_FAILED = "Unable to Update User...";

    private static final Logger log = LoggerFactory.getLogger(UserDelete.class);

    /**
     * What the page shows after F5, worked out inside the unit of work and shown once it is
     * over.
     *
     * @param userId what the user id field shows; null for nothing
     * @param state the three display fields, with the caller
     * @param message the message line
     */
    private record Outcome(String userId, UserDeleteState state, Message message) {}

    private final DataFiles files;
    private final UserRepository users;

    UserDelete(DataFiles files, UserRepository users) {
        this.files = files;
        this.users = users;
    }

    /**
     * The form on arrival from another screen: empty, with the cursor in the user id. When the
     * user list handed over a selected user, that id goes into the user id field and the
     * user is looked up as by Enter; nothing is deleted.
     *
     * @param caller the program name of the screen the user came from; blank when none is named
     * @param selectedUserId the user id selected on the list; blank when none
     */
    void showOnArrival(UserDeleteForm form, ScreenPage page, String caller, String selectedUserId) {
        UserDeleteState state = UserDeleteState.handedOver(caller);
        if (Field.isBlank(selectedUserId)) {
            show(form, page, state, null);
            return;
        }
        form.userId.show(selectedUserId);
        lookUp(form, page, state, selectedUserId);
    }

    /** Enter: looks up the user whose id was typed. */
    void lookUpUser(UserDeleteForm form, ScreenPage page, UserDeleteState state) {
        form.userId.show(form.userId.typed());
        lookUp(form, page, state, form.userId.typed());
    }

    /**
     * Shows the user with the given id. A blank id is rejected, and the three display fields
     * stay as the page showed them. Otherwise the user is read, and the page shows the user with
     * the message that names the delete key, or 'User ID NOT found...', or for any other failure
     * 'Unable to lookup User...'; in the last two the display fields are blank. The
     * user id stays in its field.
     */
    private void lookUp(UserDeleteForm form, ScreenPage page, UserDeleteState state, String userId) {
        if (Field.isBlank(userId)) {
            show(form, page, state, USER_ID_EMPTY);
            return;
        }
        ReadResult<UserRecord> read = users.readForUpdate(userId);
        switch (read.status()) {
            case NORMAL -> show(form, page, state.withUser(read.record()), PRESS_F5_TO_DELETE);
            case NOT_FOUND -> show(form, page, state.withoutUser(), USER_ID_NOT_FOUND);
            default -> {
                log.warn(read.result().logLine());
                show(form, page, state.withoutUser(), LOOKUP_FAILED);
            }
        }
    }

    /**
     * F5: deletes the user whose id came back in the user id field. A blank id is rejected as by
     * Enter. Otherwise the user is read and deleted as one unit of work, whether or not the
     * page showed that user: the screen uses only the id and compares nothing with what the
     * page showed.
     */
    void deleteUser(UserDeleteForm form, ScreenPage page, UserDeleteState state) {
        String userId = form.userId.typed();
        form.userId.show(userId);
        if (Field.isBlank(userId)) {
            show(form, page, state, USER_ID_EMPTY);
            return;
        }
        Outcome outcome = files.unitOfWork(unit -> readAndDelete(userId, state));
        form.userId.show(outcome.userId());
        show(form, page, outcome.state(), outcome.message());
    }

    /**
     * Reads the user, holding it for an update, then deletes the user held, even when the read
     * failed. After a read that found nothing, or failed, no user is held and the file rejects
     * the delete, so the message is 'Unable to Update User...' with the fields as they came.
     * As in the original.
     *
     * <p>A delete that succeeds blanks the four fields and reports the user in a success
     * message, the id up to its first space. The two failures of the delete do not set
     * how the message shows: it shows as an error, unless the read found the user, when it
     * shows as information.
     */
    private Outcome readAndDelete(String userId, UserDeleteState state) {
        ReadResult<UserRecord> read = users.readForUpdate(userId);
        if (read.status() != FileStatus.NORMAL && read.status() != FileStatus.NOT_FOUND) {
            log.warn(read.result().logLine());
        }
        Message.Kind messageKind = read.status() == FileStatus.NORMAL ? Message.Kind.INFO : Message.Kind.ERROR;

        FileResult deleted = users.delete();
        switch (deleted.status()) {
            case NORMAL -> {
                return new Outcome(null, state.withoutUser(),
                        Message.success("User " + Text.upToFirstSpace(userId) + " has been deleted ..."));
            }
            case NOT_FOUND -> {
                return new Outcome(userId, state, new Message(USER_ID_NOT_FOUND.text(), messageKind));
            }
            default -> {
                log.warn(deleted.logLine());
                return new Outcome(userId, state, new Message(UPDATE_FAILED, messageKind));
            }
        }
    }

    /**
     * F4: empties the four fields, with no message. Nothing is read or deleted, and the screen
     * to return to stays the same.
     */
    void clearForm(UserDeleteForm form, ScreenPage page, UserDeleteState state) {
        show(form, page, state.withoutUser(), null);
    }

    /**
     * Shows the invalid-key message for any key the screen does not use. The user id is
     * shown as typed and the three display fields as the page showed them; nothing is read or
     * deleted. Clear, PA1 and PA2 bring no field back, so after them the form is empty under
     * the same message. No field requests the cursor here; the page puts it in the user id, the
     * one field that can be typed into.
     */
    void rejectKey(UserDeleteForm form, ScreenPage page, UserDeleteState state) {
        UserDeleteState shown = page.key().bringsBackNoFields() ? state.withoutUser() : state;
        form.userId.show(form.userId.typed());
        page.keep(shown).message(Message.INVALID_KEY);
        showUser(form, shown);
    }

    /**
     * Shows the three display fields as they are in the state, with the message and the cursor
     * in the user id, and keeps the state on the page for the next key.
     *
     * @param message the message line, or null for none
     */
    private static void show(UserDeleteForm form, ScreenPage page, UserDeleteState state, Message message) {
        page.keep(state).cursor(form.userId).message(message);
        showUser(form, state);
    }

    private static void showUser(UserDeleteForm form, UserDeleteState state) {
        form.firstName.show(state.firstName());
        form.lastName.show(state.lastName());
        form.userType.show(state.userType());
    }
}
