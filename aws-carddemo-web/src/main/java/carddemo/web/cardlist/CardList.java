package carddemo.web.cardlist;

import static carddemo.web.navigation.Programs.CARD_UPDATE;
import static carddemo.web.navigation.Programs.CARD_VIEW;
import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.cardlist.CardListState.Row;
import carddemo.web.data.Browse;
import carddemo.web.data.CardRepository;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.Page;
import carddemo.web.data.ReadResult;
import carddemo.web.navigation.Programs;
import carddemo.web.records.CardRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import org.springframework.stereotype.Component;

/**
 * Lists the credit cards on file by card number, seven to a page, optionally only those of one
 * account or one card number. The user pages through the list or picks one card to view or
 * update; nothing is written. Replaces program COCRDLIC (transaction CCLI).
 *
 * <p>Between two key presses the screen keeps only what its page carries ({@link
 * CardListState}); the filters and the selection codes come back with the page as the user
 * typed them.
 */
@Component
class CardList {

    static final String PROGRAM = Programs.CARD_LIST;

    /** The card file, as the file-error message names it. */
    private static final String CARD_FILE = "CARDDAT";

    private static final String HOW_TO_SELECT = "TYPE S FOR DETAIL, U TO UPDATE ANY RECORD";

    private static final String ACCOUNT_FILTER_NOT_11_DIGITS = "ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER";
    private static final String CARD_FILTER_NOT_16_DIGITS = "CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER";
    private static final String NO_RECORDS_FOUND = "NO RECORDS FOUND FOR THIS SEARCH CONDITION.";
    private static final String SELECT_ONLY_ONE = "PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE";
    private static final String INVALID_ACTION_CODE = "INVALID ACTION CODE";
    private static final String NO_MORE_RECORDS = "NO MORE RECORDS TO SHOW";
    private static final String NO_MORE_PAGES = "NO MORE PAGES TO DISPLAY";
    private static final String NO_PREVIOUS_PAGES = "NO PREVIOUS PAGES TO DISPLAY";

    /** Where a request comes from. */
    enum CameFrom {
        /** Nowhere: the address was opened with nobody signed on, and nothing is handed over. */
        NOWHERE,
        /** Another screen, which handed over to this one. */
        ANOTHER_SCREEN,
        /** This screen: one of its pages came back. */
        THIS_SCREEN
    }

    /**
     * The screen the user goes to instead of seeing the list again.
     *
     * @param program the program name of that screen
     * @param accountNumber the account number handed over; empty for none
     * @param cardNumber the card number handed over; empty for none
     */
    record NextScreen(String program, String accountNumber, String cardNumber) {}

    /**
     * What came back in one row's selection field, and what the check of the codes found.
     *
     * @param code the code as typed; a space when nothing came back
     * @param inError true when the row is to be shown in error
     */
    private record RowSelection(String code, boolean inError) {

        static final RowSelection NONE = new RowSelection(" ", false);

        boolean isActionCode() {
            return code.equals("S") || code.equals("U");
        }

        RowSelection withError(boolean inError) {
            return new RowSelection(code, inError);
        }
    }

    /** What the check of a filter found. */
    private enum FilterCheck { NOT_GIVEN, VALID, INVALID }

    private final CardRepository cards;

    CardList(CardRepository cards) {
        this.cards = cards;
    }

    /**
     * Responds to one request: shows the list in the form and the page, or names the screen to go to.
     *
     * @param key the key of the request: the key the page came back with, or the key pressed on
     *     the screen the user arrives from, or the key the address was opened with
     * @param fieldsCameBack false for Clear, PA1 and PA2, with which nothing the user typed
     *     comes back
     */
    CardListResponse respond(CameFrom cameFrom, FunctionKey key, boolean fieldsCameBack, CardListForm form,
            ScreenPage page) {
        return new KeyPress(cameFrom, key, form, page).respond(fieldsCameBack);
    }

    /** The working values of one key press, and the steps that respond to it. */
    private final class KeyPress {

        private final CameFrom cameFrom;
        private final FunctionKey key;
        private final CardListForm form;
        private final ScreenPage page;

        private String firstCardNumber;
        private String lastCardNumber;
        private int pageNumber;
        private boolean lastPageAlreadyShown;
        private boolean morePages;
        private final Row[] rows = new Row[CardListForm.ROWS];
        private final String protectedFirstRowCode;

        private boolean hasInputError;
        private FilterCheck accountFilterCheck = FilterCheck.NOT_GIVEN;
        private FilterCheck cardFilterCheck = FilterCheck.NOT_GIVEN;
        private boolean selectionIsClosed;
        private String message = "";
        private String typedAccountNumber = "";
        private String typedCardNumber = "";
        /** What came back in each row's selection field, first row first. */
        private final RowSelection[] selections = new RowSelection[CardListForm.ROWS];
        /** The index of the row the user selected, if any. */
        private OptionalInt selectedRow = OptionalInt.empty();
        private String carriedAccountNumber = "";
        private String carriedCardNumber = "";
        /** False when a read of the list could not start: no card at or after its start key, or no file to open. */
        private boolean readStarted = true;

        /**
         * Starts from what the page that came back carried; any other request starts with the
         * first page and no card read. F13 to F24 count as F1 to F12, and a key that is not
         * Enter, F3, F7 or F8 counts as Enter: this screen rejects no key.
         */
        KeyPress(CameFrom cameFrom, FunctionKey key, CardListForm form, ScreenPage page) {
            this.cameFrom = cameFrom;
            this.form = form;
            this.page = page;
            FunctionKey stored = key.asFirstTwelve();
            this.key = stored == FunctionKey.F3 || stored == FunctionKey.F7 || stored == FunctionKey.F8
                    ? stored : FunctionKey.ENTER;
            CardListState state = cameFrom == CameFrom.THIS_SCREEN
                    ? page.state(CardListState.class).orElseGet(CardListState::firstPage) : CardListState.firstPage();
            firstCardNumber = state.firstCardNumber();
            lastCardNumber = state.lastCardNumber();
            pageNumber = state.pageNumber();
            lastPageAlreadyShown = state.lastPageAlreadyShown();
            morePages = state.morePages();
            state.rows().toArray(rows);
            protectedFirstRowCode = state.protectedFirstRowCode();
            Arrays.fill(selections, RowSelection.NONE);
        }

        /**
         * Responds to the key, and tells whether the list could be read at all: when the read
         * cannot start, the page is still shown, but the request counts as ended abnormally.
         *
         * <p>What the user typed is read and checked only when a page of this screen came back.
         * F3 then leaves for the main menu, regardless of what was typed; F3 pressed on
         * the screen the user arrives from does not, and shows the first page. Any key but F8
         * forgets that the last page was already shown.
         *
         * <p>Then, in this order: an input error asks for corrections, with the list read from
         * the first record of the file unless a filter is wrong; F8 with more pages shows the
         * next page; F7 beyond the first page shows the previous one; Enter with one S or U
         * goes to the card view or the card update with the row as it was shown; everything
         * else lists again from the first card shown.
         */
        CardListResponse respond(boolean fieldsCameBack) {
            if (cameFrom == CameFrom.THIS_SCREEN) {
                takeWhatCameBack(fieldsCameBack);
            }
            if (key == FunctionKey.F3 && cameFrom != CameFrom.ANOTHER_SCREEN) {
                return new CardListResponse(new NextScreen(MAIN_MENU, carriedAccountNumber, carriedCardNumber), false);
            }
            if (key != FunctionKey.F8) {
                lastPageAlreadyShown = false;
            }

            if (hasInputError) {
                if (accountFilterCheck != FilterCheck.INVALID && cardFilterCheck != FilterCheck.INVALID) {
                    listForwardFrom("");
                }
            } else if (key == FunctionKey.F8 && morePages) {
                // The page number has one digit: after page 9 it starts again at 0. As in the original.
                pageNumber = (pageNumber + 1) % 10;
                listForwardFrom(lastCardNumber);
            } else if (key == FunctionKey.F7 && pageNumber != 1) {
                // Going back from page 0, which follows page 9, gives page 1: the one digit has no
                // sign. As in the original.
                pageNumber = Math.abs(pageNumber - 1);
                listBackwardFrom(firstCardNumber);
            } else if (key == FunctionKey.ENTER && isSelectedWith("S")) {
                return new CardListResponse(goToWithSelectedRow(CARD_VIEW), false);
            } else if (key == FunctionKey.ENTER && isSelectedWith("U")) {
                return new CardListResponse(goToWithSelectedRow(CARD_UPDATE), false);
            } else {
                listForwardFrom(firstCardNumber);
            }
            showPage();
            return readStarted ? CardListResponse.PAGE_SHOWN : CardListResponse.ENDED_ABNORMALLY;
        }

        private boolean isSelectedWith(String code) {
            return selectedRow.isPresent() && code.equals(selections[selectedRow.getAsInt()].code());
        }

        /** The screen to go to with the account and card number of the selected row, as the page showed it. */
        private NextScreen goToWithSelectedRow(String program) {
            Row row = rows[selectedRow.getAsInt()];
            return new NextScreen(program, row.accountNumber(), row.cardNumber());
        }

        /**
         * Takes both filters and the seven selection codes as they came back, and checks them.
         * The selection field of row 1, when the page showed it closed for typing, comes back
         * with the code it showed ({@link CardListState#protectedFirstRowCode()}), unless the
         * key brings nothing back.
         */
        private void takeWhatCameBack(boolean fieldsCameBack) {
            typedAccountNumber = form.accountFilter.typed();
            typedCardNumber = form.cardFilter.typed();
            for (int n = 0; n < CardListForm.ROWS; n++) {
                selections[n] = new RowSelection(form.rows.get(n).select().typed(), false);
            }
            if (protectedFirstRowCode != null && fieldsCameBack) {
                selections[0] = new RowSelection(protectedFirstRowCode, false);
            }
            checkAccountFilter();
            checkCardFilter();
            checkSelectionCodes();
        }

        /**
         * An empty field, spaces or zeros mean no filter. Anything else must be eleven
         * digits; if not, no row can be selected on the page shown in response.
         */
        private void checkAccountFilter() {
            if (Field.isBlank(typedAccountNumber) || isZero(typedAccountNumber)) {
                return;
            }
            if (!Field.isNumeric(typedAccountNumber)) {
                hasInputError = true;
                accountFilterCheck = FilterCheck.INVALID;
                selectionIsClosed = true;
                message = ACCOUNT_FILTER_NOT_11_DIGITS;
                return;
            }
            carriedAccountNumber = typedAccountNumber;
            accountFilterCheck = FilterCheck.VALID;
        }

        /** The same check for sixteen digits; its message does not replace the account filter's. */
        private void checkCardFilter() {
            if (Field.isBlank(typedCardNumber) || isZero(typedCardNumber)) {
                return;
            }
            if (!Field.isNumeric(typedCardNumber)) {
                hasInputError = true;
                cardFilterCheck = FilterCheck.INVALID;
                selectionIsClosed = true;
                if (message.isEmpty()) {
                    message = CARD_FILTER_NOT_16_DIGITS;
                }
                return;
            }
            carriedCardNumber = typedCardNumber;
            cardFilterCheck = FilterCheck.VALID;
        }

        /**
         * True when the filter, taken as a number, is zero. This is asked before whether the
         * filter is numeric, and a space or an empty position counts as the digit zero: zeros
         * typed shorter than the field are zero too. As in the original.
         */
        private static boolean isZero(String filter) {
            return filter.chars().allMatch(c -> c == '0' || c == ' ' || c == 0);
        }

        /**
         * Checks the selection codes, unless a filter is wrong. S and U are the action codes, in
         * upper case only; a space or an empty field means no selection. More than one action code marks
         * every row that has one as in error; any other character marks its row, and gives its
         * own message only when there is none yet. The last row with an action code is the
         * selected one, also when the check ends in error.
         */
        private void checkSelectionCodes() {
            if (hasInputError) {
                return;
            }
            boolean moreThanOne = Arrays.stream(selections).filter(RowSelection::isActionCode).count() > 1;
            if (moreThanOne) {
                hasInputError = true;
                message = SELECT_ONLY_ONE;
            }
            for (int n = 0; n < CardListForm.ROWS; n++) {
                if (selections[n].isActionCode()) {
                    selectedRow = OptionalInt.of(n);
                    selections[n] = selections[n].withError(moreThanOne);
                } else if (!Field.isBlank(selections[n].code())) {
                    hasInputError = true;
                    selections[n] = selections[n].withError(true);
                    if (message.isEmpty()) {
                        message = INVALID_ACTION_CODE;
                    }
                }
            }
        }

        /**
         * Reads a page forward from a start key: up to seven cards that pass the filters, and
         * one more read after a full page to learn whether a page follows; that read is not
         * filtered. The first card found becomes the first card the page carries. The start of
         * the next page is the card after a full page, else the seventh card, else the last
         * card read before the file ended.
         *
         * <p>The end of the file is 'NO MORE RECORDS TO SHOW' unless a message is set, and with
         * no card found on the first page 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.' in any
         * case. Any other failure is the file-error message with the cards read so far; a next
         * page then still counts as there.
         *
         * <p>Whether the read started is not looked at here; the first read after a failed start
         * fails and gives the message.
         */
        private void listForwardFrom(String startKey) {
            Arrays.fill(rows, null);
            try (Browse<CardRecord> browse = cards.browse(startKey)) {
                readStarted = browse.start().isNormal();
                morePages = true;
                // The last card read, whether it passed the filters or not.
                CardRecord[] lastRead = new CardRecord[1];
                Page<CardRecord> read = browse.pageForward(CardListForm.ROWS, card -> {
                    lastRead[0] = card;
                    return passesFilters(card);
                });
                List<CardRecord> found = read.rows();
                for (int n = 0; n < found.size(); n++) {
                    rows[n] = Row.of(found.get(n));
                }
                if (!found.isEmpty()) {
                    firstCardNumber = found.get(0).getNumber();
                    if (pageNumber == 0) {
                        pageNumber = 1;
                    }
                }
                if (found.size() == CardListForm.ROWS) {
                    lastCardNumber = found.get(CardListForm.ROWS - 1).getNumber();
                    if (read.hasMore()) {
                        lastCardNumber = read.beyond().getNumber();
                    } else if (read.end().isNormal()) {
                        reachedEndOfFile();
                    } else {
                        reportFileError(read.end());
                    }
                } else if (read.status() == FileStatus.END_OF_FILE) {
                    if (lastRead[0] != null) {
                        lastCardNumber = lastRead[0].getNumber();
                    }
                    reachedEndOfFile();
                    if (pageNumber == 1 && found.isEmpty()) {
                        message = NO_RECORDS_FOUND;
                    }
                } else {
                    reportFileError(read.end());
                }
            }
        }

        private void reachedEndOfFile() {
            morePages = false;
            if (message.isEmpty()) {
                message = NO_MORE_RECORDS;
            }
        }

        /**
         * Reads a page backward from the first card shown: one read backward that returns that
         * card, then backward until seven cards pass the filters. They fill the rows from the
         * last one up, and the seventh becomes the first card the page carries. The page that
         * was left becomes the next page.
         *
         * <p>Running into the start of the file before seven cards are found is not provided
         * for: it gives the file-error message, with the cards found in the last rows.
         * So does a first read that does not find the card the page began with. As in the
         * original.
         */
        private void listBackwardFrom(String startKey) {
            Arrays.fill(rows, null);
            lastCardNumber = firstCardNumber;
            try (Browse<CardRecord> browse = cards.browse(startKey)) {
                readStarted = browse.start().isNormal();
                morePages = true;
                ReadResult<CardRecord> firstShown = browse.previous();
                if (!firstShown.found()) {
                    reportFileError(firstShown.result());
                    return;
                }
                Page<CardRecord> read = browse.pageBackward(CardListForm.ROWS, this::passesFilters);
                List<CardRecord> found = read.rows();
                int above = CardListForm.ROWS - found.size();
                for (int n = 0; n < found.size(); n++) {
                    rows[above + n] = Row.of(found.get(n));
                }
                if (above == 0) {
                    firstCardNumber = found.get(0).getNumber();
                } else {
                    reportFileError(read.end());
                }
            }
        }

        /** Sets the file-error message with what the file returned for the read; it replaces any message. */
        private void reportFileError(FileResult read) {
            message = Message.fileError("READ", CARD_FILE, read).text();
        }

        /** A card passes when it matches every filter that is valid. */
        private boolean passesFilters(CardRecord card) {
            return (accountFilterCheck != FilterCheck.VALID || card.getAccountId().equals(typedAccountNumber))
                    && (cardFilterCheck != FilterCheck.VALID || card.getNumber().equals(typedCardNumber));
        }

        /**
         * Shows the page, and gives it what it carries until it comes back; with that, the code
         * the selection field of row 1 shows when it is closed for typing. A page shown although
         * the read could not start carries nothing.
         */
        private void showPage() {
            form.pageNumber.show(Integer.toString(pageNumber));
            Field firstRowInError = showRows();
            showFiltersAndCursor(firstRowInError);
            showMessages();
            if (!readStarted) {
                return;
            }
            String protectedCode = rows[0] != null && selectionIsClosed ? selections[0].code() : null;
            page.keep(new CardListState(firstCardNumber, lastCardNumber, pageNumber, lastPageAlreadyShown, morePages,
                    Arrays.asList(rows), protectedCode));
        }

        /**
         * Shows each row that has a card, with the code that came back for that row number. Its
         * selection field is opened for typing, unless a filter is wrong; a row the check of
         * the codes marked is shown in error.
         *
         * @return the selection field the cursor is asked for: the first marked one of rows 2
         *     to 7 (row 1 never asks for it), or null
         */
        private Field showRows() {
            Field cursor = null;
            for (int n = 0; n < CardListForm.ROWS; n++) {
                CardListForm.Row line = form.rows.get(n);
                if (rows[n] == null) {
                    continue;
                }
                line.select().show(selections[n].code());
                line.accountNumber().show(rows[n].accountNumber());
                line.cardNumber().show(rows[n].cardNumber());
                line.status().show(rows[n].status());
                if (selectionIsClosed) {
                    continue;
                }
                if (selections[n].inError()) {
                    line.select().inError();
                    if (n > 0 && cursor == null) {
                        cursor = line.select();
                    }
                }
                line.select().unprotect();
            }
            return cursor;
        }

        /**
         * A filter that was checked is shown as it came back, valid or not; one that was not
         * given is shown empty, and so are both when nothing came back. A filter in error is
         * marked. The cursor goes to the account filter when it is wrong or nothing is, else to
         * the card filter when it is wrong, else to the row the check of the codes asked for.
         */
        private void showFiltersAndCursor(Field firstRowInError) {
            if (accountFilterCheck != FilterCheck.NOT_GIVEN) {
                form.accountFilter.show(typedAccountNumber);
            }
            if (cardFilterCheck != FilterCheck.NOT_GIVEN) {
                form.cardFilter.show(typedCardNumber);
            }
            if (accountFilterCheck == FilterCheck.INVALID) {
                form.accountFilter.inError();
            }
            if (cardFilterCheck == FilterCheck.INVALID) {
                form.cardFilter.inError();
            }
            if (accountFilterCheck == FilterCheck.INVALID || !hasInputError) {
                page.cursor(form.accountFilter);
            } else if (cardFilterCheck == FilterCheck.INVALID) {
                page.cursor(form.cardFilter);
            } else {
                page.cursor(firstRowInError);
            }
        }

        /**
         * A filter's error message is kept. Otherwise F7 on the first page gets 'NO PREVIOUS
         * PAGES TO DISPLAY', and F8 on the last page gets 'NO MORE PAGES TO DISPLAY' the second
         * time it is pressed; neither shows the line that tells how to select. In every other
         * case that line is shown along with any message the checks and the read left, except
         * 'NO RECORDS FOUND FOR THIS SEARCH CONDITION.', which is shown alone. Every message of
         * this screen is shown as an error, in red.
         *
         * <p>One difference from the original: when the read cannot start, the original ends
         * abnormally before it shows anything. This screen shows the page as it would have
         * been, with the message of the failed read, which F7 on the first page then does not
         * replace, and the session ends with that page. See docs/programs/COCRDLIC/README.md.
         */
        private void showMessages() {
            String information = "";
            if (accountFilterCheck != FilterCheck.INVALID && cardFilterCheck != FilterCheck.INVALID) {
                if (key == FunctionKey.F7 && pageNumber == 1) {
                    if (readStarted) {
                        message = NO_PREVIOUS_PAGES;
                    }
                } else if (key == FunctionKey.F8 && !morePages && lastPageAlreadyShown) {
                    message = NO_MORE_PAGES;
                } else {
                    information = HOW_TO_SELECT;
                    if (key == FunctionKey.F8 && !morePages) {
                        lastPageAlreadyShown = true;
                    }
                }
            }
            page.message(Message.error(message));
            if (!message.equals(NO_RECORDS_FOUND)) {
                form.information.show(information);
            }
        }
    }
}
