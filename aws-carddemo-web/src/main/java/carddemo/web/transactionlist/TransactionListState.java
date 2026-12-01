package carddemo.web.transactionlist;

import carddemo.web.navigation.ListPosition;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * What a page of the transaction list carries until it comes back: the list's position, and
 * the rows and the page number the page showed. It travels in the page, sealed; nothing of it
 * is in the session, so every open page pages and selects on its own, and a selection is
 * resolved against the rows kept here.
 *
 * @param position the id of row 1 the last time row 1 was filled, from where F7 reads backward;
 *     the id of row 10 the last time row 10 was filled, from where F8 reads forward; the page
 *     number; and whether there may be more pages
 * @param rows the ten rows as the page showed them, first row first; null for a row that showed
 *     no transaction
 * @param pageNumberShown the page number the page showed, or null when it showed none. It is
 *     not always the page number of the position: a rejected search id sets that back to zero and
 *     leaves the page as it was
 */
public record TransactionListState(ListPosition position, List<Row> rows, Integer pageNumberShown) {

    /**
     * One row of the list. The page shows the date and the amount formatted; here they are the
     * values the record holds.
     *
     * @param id the transaction id, the sixteen characters stored
     * @param originDate the date part of the time of the transaction
     * @param description the first 26 characters of the description, as many as the row holds
     * @param amount the transaction's amount
     */
    public record Row(String id, StoredDate originDate, String description, BigDecimal amount) {

        private static final int DATE_LENGTH = 10;
        private static final int DESCRIPTION_LENGTH = 26;

        static Row of(TransactionRecord transaction) {
            return new Row(transaction.getId(),
                    new StoredDate(transaction.getOriginTimestamp().substring(0, DATE_LENGTH)),
                    transaction.getDescription().substring(0, DESCRIPTION_LENGTH), transaction.getAmount());
        }
    }

    /**
     * What a user arriving from another screen starts from: no row, no page number, and the
     * position that screen hands over. The main menu hands over none: no first and no last id,
     * and no more pages. The transaction view hands back the position the list had when
     * the user left it.
     *
     * @param handed the position handed over, or null when none was
     */
    static TransactionListState handedOver(ListPosition handed) {
        return new TransactionListState(handed == null ? new ListPosition("", "", 0, false) : handed,
                Collections.nCopies(TransactionListForm.ROWS, null), null);
    }
}
