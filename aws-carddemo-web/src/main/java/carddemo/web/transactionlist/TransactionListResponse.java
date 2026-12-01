package carddemo.web.transactionlist;

import carddemo.web.transactionlist.TransactionList.NextScreen;

/**
 * How one key press on the transaction list ended.
 *
 * @param nextScreen the screen to go to, or null when the list is shown
 * @param endedAbnormally true when the request ended abnormally after it showed the page: the
 *     page stays, and carries nothing for a next key
 */
record TransactionListResponse(NextScreen nextScreen, boolean endedAbnormally) {

    /** The list is shown, and its page carries what the next key needs. */
    static final TransactionListResponse PAGE_SHOWN = new TransactionListResponse(null, false);

    static final TransactionListResponse ENDED_ABNORMALLY = new TransactionListResponse(null, true);
}
