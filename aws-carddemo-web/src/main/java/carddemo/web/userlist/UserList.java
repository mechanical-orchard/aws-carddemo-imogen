package carddemo.web.userlist;

import static carddemo.web.navigation.Programs.ADMIN_MENU;
import static carddemo.web.navigation.Programs.USER_DELETE;
import static carddemo.web.navigation.Programs.USER_UPDATE;
import carddemo.web.data.Browse;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.Page;
import carddemo.web.data.UserRepository;
import carddemo.web.navigation.ListPosition;
import carddemo.web.navigation.Programs;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.ShownRows;
import carddemo.web.userlist.UserListState.Row;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Lists the users on file by user id, ten to a page. An administrator pages through the list,
 * starts it at an id, or picks one user to update or delete; nothing is written. Replaces
 * program COUSR00C (transaction CU00).
 *
 * <p>Between two key presses the screen keeps only what its page carries ({@link
 * UserListState}): the list's position and the rows it showed. One key press can show the page
 * more than once: with a message as soon as a file request fails or runs off the file, and again
 * when the listing is complete. The last time is what the user sees. As in the original.
 *
 * <p>This screen and the transaction list page the same way, and the two classes are written
 * method for method alike: the same position, the same reads forward and backward, the same
 * handling of the ends of the file. They differ in what a row shows, in what can be typed in a
 * row's selection field (here U to update the user, D to delete), in the search id (here any
 * characters) and in the message texts.
 */
@Component
class UserList {

    static final String PROGRAM = Programs.USER_LIST;

    private static final String INVALID_SELECTION = "Invalid selection. Valid values are U and D";
    private static final String ALREADY_AT_TOP = "You are already at the top of the page...";
    private static final String ALREADY_AT_BOTTOM = "You are already at the bottom of the page...";
    private static final String AT_TOP = "You are at the top of the page...";
    private static final String REACHED_BOTTOM = "You have reached the bottom of the page...";
    private static final String REACHED_TOP = "You have reached the top of the page...";
    private static final String UNABLE_TO_LOOKUP = "Unable to lookup User...";

    /** The length of a user id, the key of the file. */
    private static final int ID_LENGTH = 8;

    /** The page number has eight digits: counting past the highest starts again at zero. */
    private static final int PAGE_NUMBER_LIMIT = 100_000_000;

    private static final Logger log = LoggerFactory.getLogger(UserList.class);

    /**
     * The screen the user goes to instead of seeing the list again.
     *
     * @param program the program name of that screen
     * @param selectedId the user id of the selected row; empty when no row was selected
     * @param position the list's position, handed over so that the list gets it back
     */
    record NextScreen(String program, String selectedId, ListPosition position) {}

    /**
     * The working values of one key press: the list's position, and the page as it will be
     * shown next.
     *
     * <p>The page is held here, apart from the form. {@link #showPage} copies it to the form, so
     * a change made after the page was last shown is never seen. The selection fields are the
     * exception: nothing changes them, so they go from the request straight to the form.
     */
    private static final class KeyPress {
        final UserListForm form;
        final ScreenPage page;
        final FunctionKey key;

        /** The list's position: the ids of the first and last row, the page number, whether there may be more pages. */
        String firstId;
        String lastId;
        int pageNumber;
        boolean morePages;

        String message = "";
        boolean hasError;
        /** A read ran off either end of the file, or the list started beyond its last record. */
        boolean reachedEndOfFile;

        /** The page: ten rows, the page number and the search id; null for one that was never filled in. */
        final List<Row> rows;
        String pageNumberShown;
        String searchId;

        /** The rows whose selection field came back with something in it, first row first. */
        List<ShownRows.Selected> markedRows = List.of();

        /** The request ended abnormally: nothing more of it runs. */
        boolean endedAbnormally;

        KeyPress(UserListForm form, ScreenPage page, FunctionKey key, UserListState state) {
            this.form = form;
            this.page = page;
            this.key = key;
            this.firstId = state.firstId();
            this.lastId = state.lastId();
            this.pageNumber = state.pageNumber();
            this.morePages = state.morePages();
            this.rows = new ArrayList<>(state.rows());
            this.pageNumberShown = state.pageNumberShown();
        }

        /** The list's current position. */
        ListPosition position() {
            return new ListPosition(firstId, lastId, pageNumber, morePages);
        }

        /** The screen to go to, with the selected id and the list's current position. */
        NextScreen goTo(String program, String selectedId) {
            return new NextScreen(program, selectedId, position());
        }
    }

    private final UserRepository users;

    UserList(UserRepository users) {
        this.users = users;
    }

    /**
     * True when the request brings back a page of the list together with what that page carried.
     * Any other request is the user arriving from elsewhere. A page shown by a request that
     * ended abnormally carries nothing, so when it comes back it counts as an arrival too.
     */
    boolean shownBefore(ScreenPage page) {
        return page.isReceived() && page.state(UserListState.class).isPresent();
    }

    /**
     * Responds to one request.
     *
     * <p>A user who arrives from elsewhere gets the first page of the list: the page starts
     * empty, nothing the request carries is read, and the page is shown once more after the
     * listing. That holds even when the request brings back a page of the list that carries
     * nothing: its search id and selections are not looked at. The listing replaces the position
     * that was handed over only where it reads again: a last id stays when row 10 is not filled.
     *
     * <p>When a page of the list comes back, what the user typed is read and the key decides:
     * Enter, F3, F7, F8; any other key is rejected. Unless the user goes to another screen or the
     * request ends abnormally, the page shown carries the position and its rows for the next key.
     *
     * @param key the key of the request: the key pressed on the page that came back, or, for a
     *     user arriving from another screen, the key pressed there
     * @param handed for a user arriving from another screen, the list position that screen hands
     *     over, or null when it hands over none
     */
    UserListResponse respond(UserListForm form, ScreenPage page, FunctionKey key, ListPosition handed) {
        boolean shownBefore = shownBefore(page);
        UserListState state = shownBefore ? page.state(UserListState.class).orElseThrow()
                : UserListState.handedOver(handed);
        KeyPress press = new KeyPress(form, page, key, state);
        NextScreen nextScreen = null;

        if (!shownBefore) {
            clearPage(press);
            openSelectedOrSearch(press);
            if (!press.endedAbnormally) {
                showPage(press);
            }
        } else {
            takeWhatCameBack(press);
            switch (key) {
                case ENTER -> nextScreen = openSelectedOrSearch(press);
                case F3 -> nextScreen = press.goTo(ADMIN_MENU, "");
                case F7 -> showPreviousPage(press);
                case F8 -> showNextPage(press);
                default -> {
                    press.hasError = true;
                    press.message = Message.INVALID_KEY.text();
                    showPage(press);
                }
            }
        }
        if (nextScreen != null) {
            return new UserListResponse(nextScreen, false);
        }
        if (press.endedAbnormally) {
            return UserListResponse.ENDED_ABNORMALLY;
        }
        page.keep(new UserListState(press.firstId, press.lastId, press.pageNumber, press.morePages, press.rows,
                press.pageNumberShown));
        return UserListResponse.PAGE_SHOWN;
    }

    /** Empties the page: no row, no page number, no search id, no selection. */
    private static void clearPage(KeyPress press) {
        for (int row = 1; row <= UserListForm.ROWS; row++) {
            press.rows.set(row - 1, Row.EMPTY);
        }
        press.pageNumberShown = null;
        press.searchId = null;
        press.markedRows = List.of();
    }

    /**
     * Takes what came back from the page: the search id and the selections as typed, and the
     * rows and the page number as the page showed them, which the page carried. With Clear, PA1
     * or PA2 nothing comes back, and the page is empty.
     */
    private static void takeWhatCameBack(KeyPress press) {
        if (press.key.bringsBackNoFields()) {
            clearPage(press);
            return;
        }
        press.searchId = press.form.searchId.typed();
        for (Field select : press.form.selectionFields()) {
            select.show(select.typed());
        }
        List<String> idsShown = press.rows.stream().map(Row::id).toList();
        press.markedRows = new ShownRows(idsShown).selected(press.form.selectionFields());
    }

    /**
     * Opens the selected user, or lists from the search id.
     *
     * <p>The first row whose selection field holds something decides, with the user id the page
     * showed in that row: U or u goes to the user update screen, D or d to the user delete
     * screen, and the search id is not looked at. Any other character is rejected with a message,
     * and the list is read anyway. A selection on a row that shows no user is neither
     * acted on nor rejected.
     *
     * <p>The list is then read as page 1 from the search id, or from the first user when there
     * is none.
     *
     * @return the screen for a selected row, or null when the list was read
     */
    private NextScreen openSelectedOrSearch(KeyPress press) {
        String action = " ";
        String selectedId = RecordCodec.text("", ID_LENGTH);
        if (!press.markedRows.isEmpty()) {
            action = press.markedRows.get(0).action();
            selectedId = press.markedRows.get(0).key();
        }

        if (!Field.isBlank(action) && !Field.isBlank(selectedId)) {
            switch (action) {
                case "U", "u" -> {
                    return press.goTo(USER_UPDATE, selectedId);
                }
                case "D", "d" -> {
                    return press.goTo(USER_DELETE, selectedId);
                }
                default -> press.message = INVALID_SELECTION;
            }
        }

        String startKey = press.searchId == null || Field.isBlank(press.searchId) ? RecordCodec.neverFilled(ID_LENGTH)
                : press.searchId;

        press.pageNumber = 0;
        listForwardFrom(press, startKey);
        if (press.endedAbnormally) {
            return null;
        }

        if (!press.hasError) {
            press.searchId = " ";
        }
        return null;
    }

    /**
     * F7. On a page number above 1 the ten users before the page's first id are read; without such
     * an id the read starts at the beginning of the file. Otherwise nothing is read and the page
     * is shown as it came back, with a message. Either way, more pages are assumed afterward.
     */
    private void showPreviousPage(KeyPress press) {
        String startKey = Field.isBlank(press.firstId) ? RecordCodec.neverFilled(ID_LENGTH) : press.firstId;

        press.morePages = true;

        if (press.pageNumber > 1) {
            listBackwardFrom(press, startKey);
        } else {
            press.message = ALREADY_AT_TOP;
            showPage(press);
        }
    }

    /**
     * F8. When there may be more pages, the users after the page's last id are read; without such
     * an id the read starts from the highest possible key, beyond the last record of the file.
     * Otherwise nothing is read and the page is shown as it came back, with a message.
     */
    private void showNextPage(KeyPress press) {
        String startKey = Field.isBlank(press.lastId) ? RecordCodec.highestKey(ID_LENGTH) : press.lastId;

        if (press.morePages) {
            listForwardFrom(press, startKey);
        } else {
            press.message = ALREADY_AT_BOTTOM;
            showPage(press);
        }
    }

    /**
     * Reads a page forward from the start key and shows it.
     *
     * <p>Unless the key is Enter, F7 or F3, the first record read is dropped: for F8 it is the
     * last user of the page shown. Once a read has succeeded, the rows are cleared and up to ten
     * users fill them; after ten rows one more read tells whether there may be more pages. The page
     * number goes up when a row was filled. The page is then shown with its number and a blank
     * search id.
     *
     * <p>When the start fails, nothing is read: the page has already been shown with the
     * message.
     */
    private void listForwardFrom(KeyPress press, String startKey) {
        try (Browse<UserRecord> browse = users.browse(startKey)) {
            checkStart(press, browse);
            if (press.hasError) {
                return;
            }

            // F8 arrives here with a start key that is the last row already shown, so that record is
            // read and dropped. Enter starts at the record wanted and keeps it; so does a user who
            // arrives with Enter or F3 from another screen. A user who arrives with any other key,
            // such as F5, loses the first record of the list this way. No screen hands over with
            // F7; the original tests for it anyway, and so does this.
            if (press.key != FunctionKey.ENTER && press.key != FunctionKey.F7 && press.key != FunctionKey.F3) {
                checkReadForward(press, browse.next().result(), false);
            }

            int filled = 0;
            boolean pageIsFull = false;
            if (!press.reachedEndOfFile && !press.hasError) {
                clearRows(press);
                Page<UserRecord> read = browse.pageForward(UserListForm.ROWS, user -> true);
                for (UserRecord user : read.rows()) {
                    fillRow(press, ++filled, user);
                }
                pageIsFull = filled == UserListForm.ROWS;
                if (pageIsFull) {
                    press.pageNumber = (press.pageNumber + 1) % PAGE_NUMBER_LIMIT;
                }
                checkReadForward(press, read.end(), read.ranOffTheFile());
            }

            if (pageIsFull && !press.reachedEndOfFile && !press.hasError) {
                press.morePages = true;
            } else {
                press.morePages = false;
                if (!pageIsFull && filled > 0) {
                    press.pageNumber = (press.pageNumber + 1) % PAGE_NUMBER_LIMIT;
                }
            }

            endBrowseOrAbend(press, browse);
            if (press.endedAbnormally) {
                return;
            }

            press.pageNumberShown = String.format(Locale.ROOT, "%08d", press.pageNumber);
            press.searchId = " ";
            showPage(press);
        }
    }

    /**
     * Reads a page backward from the start key and shows it.
     *
     * <p>Unless the key is Enter or F8, the first record read is dropped: for F7 it is the first
     * user of the page shown. Once a read has succeeded, the rows are cleared and up to ten
     * users fill them from row 10 upward; rows not reached stay empty at the top. After ten rows
     * one more read tells whether a user comes before them: then the page number goes down by
     * one, otherwise it is 1. The page is then shown with its number; the search id stays as it
     * came back.
     */
    private void listBackwardFrom(KeyPress press, String startKey) {
        try (Browse<UserRecord> browse = users.browse(startKey)) {
            checkStart(press, browse);
            if (press.hasError) {
                return;
            }

            // F7 arrives here with a start key that is the first row already shown, so that record
            // is read and dropped. No other key gets here; the original tests for Enter and F8
            // anyway, and so does this.
            if (press.key != FunctionKey.ENTER && press.key != FunctionKey.F8) {
                checkReadBackward(press, browse.previous().result(), false);
            }

            if (!press.reachedEndOfFile && !press.hasError) {
                clearRows(press);
                Page<UserRecord> read = browse.pageBackward(UserListForm.ROWS, user -> true);
                List<UserRecord> found = read.rows();
                for (int at = found.size() - 1, row = UserListForm.ROWS; at >= 0; at--, row--) {
                    fillRow(press, row, found.get(at));
                }
                checkReadBackward(press, read.end(), read.ranOffTheFile());
                if (found.size() == UserListForm.ROWS && press.morePages) {
                    if (!press.reachedEndOfFile && !press.hasError && press.pageNumber > 1) {
                        press.pageNumber = press.pageNumber - 1;
                    } else {
                        press.pageNumber = 1;
                    }
                }
            }

            endBrowseOrAbend(press, browse);
            if (press.endedAbnormally) {
                return;
            }

            press.pageNumberShown = String.format(Locale.ROOT, "%08d", press.pageNumber);
            showPage(press);
        }
    }

    /** Puts a user into a row. Row 1 sets the first id of the position, row 10 the last. */
    private static void fillRow(KeyPress press, int row, UserRecord user) {
        press.rows.set(row - 1, Row.of(user));
        if (row == 1) {
            press.firstId = user.getId();
        }
        if (row == UserListForm.ROWS) {
            press.lastId = user.getId();
        }
    }

    private static void clearRows(KeyPress press) {
        for (int row = 1; row <= UserListForm.ROWS; row++) {
            press.rows.set(row - 1, Row.EMPTY);
        }
    }

    /**
     * Shows the page as it is, with the message and the cursor in the search id. Every
     * message of this screen is shown as an error, in red.
     */
    private static void showPage(KeyPress press) {
        press.page.message(Message.error(press.message)).cursor(press.form.searchId);
        press.form.pageNumber.show(press.pageNumberShown);
        press.form.searchId.show(press.searchId);
        for (int row = 0; row < UserListForm.ROWS; row++) {
            UserListForm.Row shown = press.form.rows.get(row);
            Row user = press.rows.get(row);
            shown.userId().show(user.id());
            shown.firstName().show(user.firstName());
            shown.lastName().show(user.lastName());
            shown.type().show(user.type());
        }
    }

    /**
     * Looks at how the read started. With no record at or after the start key, the page is shown
     * as it is with a message; that is not an error, so the listing goes on. Any other
     * failure is reported as a failed lookup.
     */
    private static void checkStart(KeyPress press, Browse<UserRecord> browse) {
        switch (browse.status()) {
            case NORMAL -> { }
            case NOT_FOUND -> {
                press.reachedEndOfFile = true;
                press.message = AT_TOP;
                showPage(press);
            }
            default -> reportLookupFailure(press, browse.start());
        }
    }

    /**
     * Looks at how a read forward ended. The end of the file is the bottom of the list: the page
     * is shown as it is with a message. Any other failure is reported as a failed lookup.
     *
     * @param read how the read ended, or for a page how filling it ended
     * @param ranOffTheFile true when the read after a full page met the end of the file
     */
    private static void checkReadForward(KeyPress press, FileResult read, boolean ranOffTheFile) {
        if (ranOffTheFile || read.status() == FileStatus.END_OF_FILE) {
            press.reachedEndOfFile = true;
            press.message = REACHED_BOTTOM;
            showPage(press);
        } else if (!read.isNormal()) {
            reportLookupFailure(press, read);
        }
    }

    /** Looks at how a read backward ended, as for a read forward: the beginning of the file is the top of the list. */
    private static void checkReadBackward(KeyPress press, FileResult read, boolean ranOffTheFile) {
        if (ranOffTheFile || read.status() == FileStatus.END_OF_FILE) {
            press.reachedEndOfFile = true;
            press.message = REACHED_TOP;
            showPage(press);
        } else if (!read.isNormal()) {
            reportLookupFailure(press, read);
        }
    }

    /** Logs what the file returned and its reason code, and shows the page with a message that names neither. */
    private static void reportLookupFailure(KeyPress press, FileResult result) {
        log.info(result.logLine());
        press.hasError = true;
        press.message = UNABLE_TO_LOOKUP;
        showPage(press);
    }

    /**
     * Ends the read. When its start found no record there is nothing to end, and the request
     * ends abnormally here: the page stays as it was last shown, and carries nothing for a next
     * key. As in the original.
     */
    private static void endBrowseOrAbend(KeyPress press, Browse<UserRecord> browse) {
        if (browse.status() == FileStatus.NOT_FOUND) {
            press.endedAbnormally = true;
        }
    }
}
