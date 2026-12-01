package carddemo.web.transactionlist;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import static carddemo.web.navigation.Programs.TRANSACTION_VIEW;
import carddemo.web.data.Browse;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.Page;
import carddemo.web.data.TransactionRepository;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.navigation.ListPosition;
import carddemo.web.navigation.Programs;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.ShownRows;
import carddemo.web.transactionlist.TransactionListState.Row;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Lists the transactions on file by transaction id, ten to a page. The user pages through the
 * list, starts it at an id, or opens one transaction; nothing is written. Replaces program
 * COTRN00C (transaction CT00).
 *
 * <p>Between two key presses the screen keeps only what its page carries ({@link
 * TransactionListState}): the list's position and the rows it showed. One key press can show
 * the page more than once: with a message as soon as a file request fails or runs off the file,
 * and again when the listing is complete. The last time is what the user sees. As in the original.
 *
 * <p>This screen and the user list page the same way, and the two classes are written method for
 * method alike: the same position, the same reads forward and backward, the same handling of
 * the ends of the file. They differ in what a row shows, in what can be typed in a row's
 * selection field (here S, to open the transaction), in the search id (here it must be sixteen
 * digits) and in the message texts.
 */
@Component
class TransactionList {

    static final String PROGRAM = Programs.TRANSACTION_LIST;

    private static final String INVALID_SELECTION = "Invalid selection. Valid value is S";
    private static final String SEARCH_ID_NOT_NUMERIC = "Tran ID must be Numeric ...";
    private static final String ALREADY_AT_TOP = "You are already at the top of the page...";
    private static final String ALREADY_AT_BOTTOM = "You are already at the bottom of the page...";
    private static final String AT_TOP = "You are at the top of the page...";
    private static final String REACHED_BOTTOM = "You have reached the bottom of the page...";
    private static final String REACHED_TOP = "You have reached the top of the page...";
    private static final String UNABLE_TO_LOOKUP = "Unable to lookup transaction...";

    /** The length of a transaction id, the key of the file. */
    private static final int ID_LENGTH = 16;

    /** The page number has eight digits: counting past the highest starts again at zero. */
    private static final int PAGE_NUMBER_LIMIT = 100_000_000;

    /** A row shows eight digits before the decimal point, one fewer than a transaction's amount has. */
    private static final int AMOUNT_INTEGER_DIGITS = 8;

    private static final Logger log = LoggerFactory.getLogger(TransactionList.class);

    /**
     * The screen the user goes to instead of seeing the list again.
     *
     * @param program the program name of that screen
     * @param selectedId the id of the selected transaction; empty when no row was selected
     * @param position the list's position, handed over so that the list gets it back
     * @param returnsToCaller true when the user leaves with F3, which goes to the sign-on screen
     *     when no screen is named; false when a row was selected
     */
    record NextScreen(String program, String selectedId, ListPosition position, boolean returnsToCaller) {}

    /**
     * The working values of one key press: the list's position, and the page as it will be
     * shown next.
     *
     * <p>The page is held here, apart from the form. {@link #showPage} copies it to the form, so
     * a change made after the page was last shown is never seen. The selection fields are the
     * exception: nothing changes them, so they go from the request straight to the form.
     */
    private static final class KeyPress {
        final TransactionListForm form;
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

        /** The page: ten rows (null for a row that holds nothing), the page number (null for none), the search id. */
        final List<Row> rows;
        Integer pageNumberShown;
        String searchId = RecordCodec.neverFilled(ID_LENGTH);

        /** The rows whose selection field came back with something in it, first row first. */
        List<ShownRows.Selected> markedRows = List.of();

        /** The request ended abnormally: nothing more of it runs. */
        boolean endedAbnormally;

        KeyPress(TransactionListForm form, ScreenPage page, FunctionKey key, TransactionListState state) {
            this.form = form;
            this.page = page;
            this.key = key;
            this.firstId = state.position().firstKey();
            this.lastId = state.position().lastKey();
            this.pageNumber = state.position().pageNumber();
            this.morePages = state.position().nextPage();
            this.rows = new ArrayList<>(state.rows());
            this.pageNumberShown = state.pageNumberShown();
        }

        /** The list's current position. */
        ListPosition position() {
            return new ListPosition(firstId, lastId, pageNumber, morePages);
        }

        /** The screen a selected row opens, with the selected id and the list's current position. */
        NextScreen goTo(String program, String selectedId) {
            return new NextScreen(program, selectedId, position(), false);
        }

        /** The screen F3 leaves for, with the list's current position. */
        NextScreen returnToCaller(String toProgram) {
            return new NextScreen(toProgram, "", position(), true);
        }
    }

    private final TransactionRepository transactions;

    TransactionList(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    /**
     * True when the request brings back a page of the list together with what that page carried.
     * Any other request is the user arriving from elsewhere. A page shown by a request that
     * ended abnormally carries nothing, so when it comes back it counts as an arrival too.
     */
    boolean shownBefore(ScreenPage page) {
        return page.isReceived() && page.state(TransactionListState.class).isPresent();
    }

    /**
     * Responds to one request.
     *
     * <p>A user who arrives from elsewhere gets the first page of the list: the page starts
     * empty, nothing the request carries is read, and the page is shown once more after the
     * listing. The listing replaces the position that was handed over only where it reads again:
     * a last id stays when row 10 is not filled.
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
    TransactionListResponse respond(TransactionListForm form, ScreenPage page, FunctionKey key, ListPosition handed) {
        boolean shownBefore = shownBefore(page);
        TransactionListState state = shownBefore ? page.state(TransactionListState.class).orElseThrow()
                : TransactionListState.handedOver(handed);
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
                case F3 -> nextScreen = press.returnToCaller(MAIN_MENU);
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
            return new TransactionListResponse(nextScreen, false);
        }
        if (press.endedAbnormally) {
            return TransactionListResponse.ENDED_ABNORMALLY;
        }
        page.keep(new TransactionListState(press.position(), press.rows, press.pageNumberShown));
        return TransactionListResponse.PAGE_SHOWN;
    }

    /** Empties the page: no row, no page number, no search id, no selection. */
    private static void clearPage(KeyPress press) {
        for (int row = 1; row <= TransactionListForm.ROWS; row++) {
            press.rows.set(row - 1, null);
        }
        press.pageNumberShown = null;
        press.searchId = RecordCodec.neverFilled(ID_LENGTH);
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
        List<String> idsShown = press.rows.stream().map(row -> row == null ? "" : row.id()).toList();
        press.markedRows = new ShownRows(idsShown).selected(press.form.selectionFields());
    }

    /**
     * Opens the selected transaction, or lists from the search id.
     *
     * <p>The first row whose selection field holds something decides, with the id the page
     * showed in that row: S or s goes to the transaction view, and the search id is not looked
     * at. Any other character is rejected with a message, and the list is read anyway. A
     * selection on a row that shows no id is neither acted on nor rejected.
     *
     * <p>The list is then read as page 1 from the search id, which must be sixteen digits, or
     * from the first transaction when there is none. A search id that is not numeric is rejected,
     * and the page is shown as it came back. The read is still started, from the beginning of
     * the file, and shows the page once more with its own message only if that start fails. As
     * in the original.
     *
     * @return the transaction view for a selected row, or null when the list was read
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
                case "S", "s" -> {
                    return press.goTo(TRANSACTION_VIEW, selectedId);
                }
                default -> press.message = INVALID_SELECTION;
            }
        }

        String startKey = RecordCodec.neverFilled(ID_LENGTH);
        if (!Field.isBlank(press.searchId)) {
            if (Field.isNumeric(press.searchId)) {
                startKey = press.searchId;
            } else {
                press.hasError = true;
                press.message = SEARCH_ID_NOT_NUMERIC;
                showPage(press);
            }
        }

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
     * F7. On a page number above 1 the ten transactions before the page's first id are read;
     * without such an id the read starts at the beginning of the file. Otherwise nothing is read
     * and the page is shown as it came back, with a message. Either way, more pages are assumed
     * afterward.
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
     * F8. When there may be more pages, the transactions after the page's last id are read;
     * without such an id the read starts from the highest possible key, beyond the last record
     * of the file. Otherwise nothing is read and the page is shown as it came back, with a
     * message.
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
     * last transaction of the page shown. Once a read has succeeded, the rows are cleared and up
     * to ten transactions fill them; after ten rows one more read tells whether there may be
     * more pages. The page number goes up when a row was filled. The page is then shown with its
     * number and a blank search id.
     *
     * <p>When the start fails, or the search id was rejected earlier, nothing is read: the page
     * has already been shown with the message.
     */
    private void listForwardFrom(KeyPress press, String startKey) {
        try (Browse<TransactionRecord> browse = transactions.browse(startKey)) {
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
                Page<TransactionRecord> read = browse.pageForward(TransactionListForm.ROWS, transaction -> true);
                for (TransactionRecord transaction : read.rows()) {
                    fillRow(press, ++filled, transaction);
                }
                pageIsFull = filled == TransactionListForm.ROWS;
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

            press.pageNumberShown = press.pageNumber;
            press.searchId = " ";
            showPage(press);
        }
    }

    /**
     * Reads a page backward from the start key and shows it.
     *
     * <p>Unless the key is Enter or F8, the first record read is dropped: for F7 it is the first
     * transaction of the page shown. Once a read has succeeded, the rows are cleared and up to
     * ten transactions fill them from row 10 upward; rows not reached stay empty at the top.
     * After ten rows one more read tells whether a transaction comes before them: then the page
     * number goes down by one, otherwise it is 1. The page is then shown with its number; the
     * search id stays as it came back.
     */
    private void listBackwardFrom(KeyPress press, String startKey) {
        try (Browse<TransactionRecord> browse = transactions.browse(startKey)) {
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
                Page<TransactionRecord> read = browse.pageBackward(TransactionListForm.ROWS, transaction -> true);
                List<TransactionRecord> found = read.rows();
                for (int at = found.size() - 1, row = TransactionListForm.ROWS; at >= 0; at--, row--) {
                    fillRow(press, row, found.get(at));
                }
                checkReadBackward(press, read.end(), read.ranOffTheFile());
                if (found.size() == TransactionListForm.ROWS && press.morePages) {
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

            press.pageNumberShown = press.pageNumber;
            showPage(press);
        }
    }

    /** Puts a transaction into a row. Row 1 sets the first id of the position, row 10 the last. */
    private static void fillRow(KeyPress press, int row, TransactionRecord transaction) {
        press.rows.set(row - 1, Row.of(transaction));
        if (row == 1) {
            press.firstId = transaction.getId();
        }
        if (row == TransactionListForm.ROWS) {
            press.lastId = transaction.getId();
        }
    }

    private static void clearRows(KeyPress press) {
        for (int row = 1; row <= TransactionListForm.ROWS; row++) {
            press.rows.set(row - 1, null);
        }
    }

    /**
     * Shows the page as it is, with the message and the cursor in the search id. Every
     * message of this screen is shown as an error, in red.
     */
    private static void showPage(KeyPress press) {
        press.page.message(Message.error(press.message)).cursor(press.form.searchId);
        press.form.pageNumber.show(
                press.pageNumberShown == null ? null : String.format(Locale.ROOT, "%08d", press.pageNumberShown));
        press.form.searchId.show(press.searchId);
        for (int row = 0; row < TransactionListForm.ROWS; row++) {
            TransactionListForm.Row shown = press.form.rows.get(row);
            Row transaction = press.rows.get(row);
            shown.id().show(transaction == null ? null : transaction.id());
            shown.date().show(transaction == null ? null : dateShown(transaction.originDate()));
            shown.description().show(transaction == null ? null : transaction.description());
            shown.amount().show(transaction == null ? null
                    : AmountFormat.withLeadingZeros(transaction.amount(), AMOUNT_INTEGER_DIGITS));
        }
    }

    /**
     * The date of a transaction as month/day/two-digit year. The characters stored in those
     * places are shown as they are, even when they are not digits.
     */
    private static String dateShown(StoredDate originDate) {
        return originDate.month() + "/" + originDate.day() + "/" + originDate.year().substring(2);
    }

    /**
     * Looks at how the read started. With no record at or after the start key, the page is shown
     * as it is with a message; that is not an error, so the listing goes on. Any other
     * failure is reported as a failed lookup.
     */
    private static void checkStart(KeyPress press, Browse<TransactionRecord> browse) {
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
     * is shown as it is with a message. Any other failure is reported as a failed lookup;
     * a read after a start that found no record is one.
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
    private static void endBrowseOrAbend(KeyPress press, Browse<TransactionRecord> browse) {
        if (browse.status() == FileStatus.NOT_FOUND) {
            press.endedAbnormally = true;
        }
    }
}
