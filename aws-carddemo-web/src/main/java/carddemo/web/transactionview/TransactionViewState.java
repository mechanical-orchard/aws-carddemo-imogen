package carddemo.web.transactionview;

import carddemo.web.navigation.Handover;

/**
 * What a page of the screen carries until it comes back. A page that comes back with it is a
 * key pressed on this screen; a request without it is an arrival from another screen.
 *
 * <p>The transaction shown is not part of it: the screen keeps nothing of the record between
 * two key presses, and each Enter looks up the id that comes back with the page.
 *
 * @param caller the program name of the screen the user came from, where F3 returns to;
 *     blank when there was none
 */
public record TransactionViewState(String caller) {

    /** What the page carries when the user arrived from no screen. */
    static final TransactionViewState OPENED_DIRECTLY = new TransactionViewState("");

    /** What the page carries on arrival from another screen: that screen. */
    static TransactionViewState handedOver(Handover handover) {
        return new TransactionViewState(handover.fromProgram());
    }
}
