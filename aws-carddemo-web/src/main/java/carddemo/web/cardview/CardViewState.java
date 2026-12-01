package carddemo.web.cardview;

import static carddemo.web.navigation.Programs.CARD_LIST;
import carddemo.web.navigation.Handover;
import carddemo.web.records.RecordCodec;

/**
 * What a page of the screen carries until it comes back: where the user came from, the numbers
 * the screen hands on when the user leaves, and what the two number fields show while they are
 * protected. The screen keeps nothing else between two key presses: the card shown, the message
 * and the error marks are built again for each response. The signed-on user is kept in the
 * session, not here.
 *
 * @param shownBefore false while the page has not been shown since the user arrived, true once it has
 * @param caller the program name of the screen the user came from, where F3 returns to;
 *     blank when the user arrived from no screen
 * @param carriedAccountNumber the account number as it arrived, then that of the last key
 *     press when it passed its check; else empty
 * @param carriedCardNumber the card number, kept in the same way
 * @param heldInProtectedFields what the two number fields show while the page protects them;
 *     null on a page where they can be typed into. On the original's terminal a protected
 *     number still comes back with the next key. On the web a protected field is never read from
 *     the request, so it comes back from here
 */
public record CardViewState(boolean shownBefore, String caller, String carriedAccountNumber,
        String carriedCardNumber, ProtectedNumbers heldInProtectedFields) {

    /**
     * What the two protected number fields show.
     *
     * @param accountNumber what the account number field shows, empty for nothing
     * @param cardNumber what the card number field shows, empty for nothing
     */
    public record ProtectedNumbers(String accountNumber, String cardNumber) {}

    /** What the page carries when the user arrived from no screen. */
    static final CardViewState OPENED_DIRECTLY = new CardViewState(false, "", "", "", null);

    /**
     * What the page carries on arrival from another screen: that screen and the numbers it
     * handed over.
     *
     * <p>The card list hands over the account and card number of the selected row as the row
     * showed them, characters of the card file that need not be digits. Here they are kept as
     * numbers, which keeps every character but the last and turns the last into a digit ({@link
     * RecordCodec#readAsDigits}). So a card whose number ends in a letter is read by another number
     * than the row showed. As in the original.
     */
    static CardViewState handedOver(Handover handover) {
        boolean fromTheCardList = CARD_LIST.equals(handover.fromProgram());
        return new CardViewState(false, handover.fromProgram(),
                fromTheCardList ? RecordCodec.readAsDigits(handover.accountId()) : handover.accountId(),
                fromTheCardList ? RecordCodec.readAsDigits(handover.cardNumber()) : handover.cardNumber(), null);
    }

    /** True when the user arrived from elsewhere and the page is to be shown for the first time. */
    boolean justArrived() {
        return !shownBefore;
    }

    /**
     * True when the user came from the card list with a row selected. Then the card of the row
     * is read on arrival and the two numbers are protected on every page.
     */
    boolean fromTheCardList() {
        return CARD_LIST.equals(caller);
    }

    /** What the account number field shows while it is protected; null when it can be typed into. */
    String heldAccountNumber() {
        return heldInProtectedFields == null ? null : heldInProtectedFields.accountNumber();
    }

    /** What the card number field shows while it is protected; null when it can be typed into. */
    String heldCardNumber() {
        return heldInProtectedFields == null ? null : heldInProtectedFields.cardNumber();
    }

    /** The same state with the two numbers after their checks: each the number, or empty when rejected or not typed. */
    CardViewState withNumbers(String account, String card) {
        return new CardViewState(shownBefore, caller, account, card, heldInProtectedFields);
    }

    /**
     * The same state, marked as shown before, with what the two number fields show on that page
     * when it protects them.
     *
     * @param account what the account number field shows, empty for nothing
     * @param card what the card number field shows, empty for nothing
     */
    CardViewState afterShowing(String account, String card) {
        return new CardViewState(true, caller, carriedAccountNumber, carriedCardNumber,
                fromTheCardList() ? new ProtectedNumbers(account, card) : null);
    }
}
