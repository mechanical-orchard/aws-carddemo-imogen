package carddemo.web.accountview;

import carddemo.web.navigation.Handover;

/**
 * What a page of the screen carries until it comes back: where the user came from and the
 * numbers the screen hands on when the user leaves. The screen keeps nothing else between two
 * key presses. The signed-on user is kept in the session, not here.
 *
 * @param shownBefore false while the page has not been shown since the user arrived, true once it has
 * @param caller the program name of the screen the user came from, where F3 returns to;
 *     blank when the user arrived from no screen
 * @param carriedAccountNumber the account number of the last key press when it was valid, else empty
 * @param carriedCustomerNumber the customer of the card cross-reference read last, else empty
 * @param carriedCardNumber the card of that cross-reference, else empty
 */
public record AccountViewState(boolean shownBefore, String caller, String carriedAccountNumber,
        String carriedCustomerNumber, String carriedCardNumber) {

    /** What the page carries when the user arrived from no screen. */
    static final AccountViewState OPENED_DIRECTLY = new AccountViewState(false, "", "", "", "");

    /** What the page carries on arrival from another screen: that screen and the numbers it handed over. */
    static AccountViewState handedOver(Handover handover) {
        return new AccountViewState(false, handover.fromProgram(), handover.accountId(), handover.customerId(),
                handover.cardNumber());
    }

    /** True when the user arrived from elsewhere and the page is to be shown for the first time. */
    boolean justArrived() {
        return !shownBefore;
    }

    /** The same state, marked as shown before. */
    AccountViewState afterShowing() {
        return new AccountViewState(true, caller, carriedAccountNumber, carriedCustomerNumber, carriedCardNumber);
    }

    /** The same state with the account number after its check: the number typed, or empty when it was rejected. */
    AccountViewState withAccountNumber(String number) {
        return new AccountViewState(shownBefore, caller, number, carriedCustomerNumber, carriedCardNumber);
    }

    /** The same state with the customer and the card of a cross-reference that was read. */
    AccountViewState withCrossReference(String customer, String card) {
        return new AccountViewState(shownBefore, caller, carriedAccountNumber, customer, card);
    }
}
