package carddemo.web.accountupdate;

import carddemo.web.data.FetchedRecord;
import carddemo.web.navigation.Handover;
import java.util.Map;

/**
 * What a page of the screen carries until it comes back. Nothing else lasts from one key press
 * to the next: the message, the marks and what the checks found are worked out again every time.
 * The signed-on user is kept in the session, not here.
 *
 * @param shownBefore false while the conversation is new, true once this screen has shown a page
 * @param caller the program name of the screen the user came from, where F3 returns to;
 *     blank when the screen was opened directly
 * @param carriedAccountNumber the account number handed over on arrival, then the last valid one
 *     typed; empty for none
 * @param carriedCustomerNumber the customer number handed over on arrival, then the customer of
 *     the card cross-reference read last, by which the customer record is read and rewritten;
 *     empty for none
 * @param carriedCardNumber likewise the card of that cross-reference
 * @param stage the stage the conversation is at
 * @param fetchedAccount the account as the screen read it; null while nothing is fetched. It
 *     shows whether the user changed anything, and before a save, whether someone else did
 * @param fetchedCustomer the customer as the screen read it, likewise
 * @param heldInProtectedFields what each field the page protects holds, by field name. A
 *     protected field is never read from the request; it comes back from here, so a request
 *     cannot change it. A field the page leaves open is not in it
 */
public record AccountUpdateState(boolean shownBefore, String caller, String carriedAccountNumber,
        String carriedCustomerNumber, String carriedCardNumber, Stage stage, FetchedRecord fetchedAccount,
        FetchedRecord fetchedCustomer, Map<String, String> heldInProtectedFields) {

    /** Fills in what a state read back from a page may lack, so that no reader has to. */
    public AccountUpdateState {
        caller = caller == null ? "" : caller;
        carriedAccountNumber = carriedAccountNumber == null ? "" : carriedAccountNumber;
        carriedCustomerNumber = carriedCustomerNumber == null ? "" : carriedCustomerNumber;
        carriedCardNumber = carriedCardNumber == null ? "" : carriedCardNumber;
        stage = stage == null ? Stage.ASKING_FOR_ACCOUNT : stage;
        heldInProtectedFields = heldInProtectedFields == null ? Map.of() : heldInProtectedFields;
    }

    /** The stages of the conversation. */
    public enum Stage {
        /** No account was read; the screen asks for a number. */
        ASKING_FOR_ACCOUNT,
        /** The account is shown for changing. */
        SHOWING_DETAILS,
        /** Changes were typed and a check rejected them. */
        CHANGES_REJECTED,
        /** The changes passed every check and wait for F5. */
        AWAITING_CONFIRMATION,
        SAVED,
        /** The save was tried and the account record could not be locked. */
        NOT_LOCKED,
        /** The save was tried, both records were locked, and the update failed. */
        NOT_SAVED;

        /** Every stage from a rejected change on. */
        boolean hasChanges() {
            return this != ASKING_FOR_ACCOUNT && this != SHOWING_DETAILS;
        }

        /** The save was tried and did not write. */
        boolean saveFailed() {
            return this == NOT_LOCKED || this == NOT_SAVED;
        }

        /** The account number can be typed into on the page of this stage. */
        boolean opensLookupNumber() {
            return this == ASKING_FOR_ACCOUNT || saveFailed();
        }

        /** The details, forty of them, can be typed into on the page of this stage. */
        boolean opensDetails() {
            return this == SHOWING_DETAILS || this == CHANGES_REJECTED;
        }
    }

    /** The state of a conversation that starts with the screen opened directly. */
    static final AccountUpdateState OPENED_DIRECTLY = new AccountUpdateState(false, "", "", "", "",
            Stage.ASKING_FOR_ACCOUNT, null, null, Map.of());

    /** The state of a conversation that starts with a hand-over from another screen: its name and its numbers. */
    static AccountUpdateState handedOver(Handover handover) {
        return new AccountUpdateState(false, handover.fromProgram(), handover.accountId(), handover.customerId(),
                handover.cardNumber(), Stage.ASKING_FOR_ACCOUNT, null, null, Map.of());
    }
}
