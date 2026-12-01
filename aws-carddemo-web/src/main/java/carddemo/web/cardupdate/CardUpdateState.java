package carddemo.web.cardupdate;

import static carddemo.web.navigation.Programs.CARD_LIST;
import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.data.FetchedRecord;
import carddemo.web.navigation.Handover;
import carddemo.web.records.RecordCodec;
import java.util.Optional;
import java.util.function.Function;

/**
 * What a page of the card update screen carries until it comes back. Nothing else lasts from
 * one key press to the next: the message, the marks and what the checks found are made anew
 * every time. The signed-on user is kept in the session, not here.
 *
 * @param shownBefore true once the screen has shown a page of its own, so that the next request is
 *     a key pressed on it; false on arrival from another screen, and for the one page that
 *     follows a save or a failed save
 * @param caller the program name of the screen that handed over to this one, where F3 returns
 *     to; blank when the screen was opened by its address
 * @param cardListLeftLast true when the card list was the last of the account and card screens
 *     to hand over before this one was entered
 * @param carriedAccountNumber the account number as it arrived, then that of the last check or of the
 *     card fetched; empty for zero
 * @param carriedCardNumber likewise the card number
 * @param stage how far the conversation has got
 * @param fetchedAccountNumber the account number the card was fetched with
 * @param fetchedCard what the screen kept of the card it read, under the card number it read it
 *     by: the CVV, the name in upper case, the expiry date and the status. What comes back from
 *     the page is compared with it, and a save checks the record on file against it. Spaces
 *     under the card number after a read that gave no card; null until a read was made
 * @param heldInProtectedFields what the fields the page protects show; it comes back with the next key press
 */
public record CardUpdateState(boolean shownBefore, String caller, boolean cardListLeftLast,
        String carriedAccountNumber, String carriedCardNumber, Stage stage, String fetchedAccountNumber,
        FetchedRecord fetchedCard,
        Held heldInProtectedFields) {

    /** Fills in what a state read back from a page may lack, so that no reader has to. */
    public CardUpdateState {
        caller = caller == null ? "" : caller;
        carriedAccountNumber = carriedAccountNumber == null ? "" : carriedAccountNumber;
        carriedCardNumber = carriedCardNumber == null ? "" : carriedCardNumber;
        stage = stage == null ? Stage.ASKING_FOR_CARD : stage;
        fetchedAccountNumber = fetchedAccountNumber == null ? "" : fetchedAccountNumber;
        heldInProtectedFields = heldInProtectedFields == null ? Held.nothing() : heldInProtectedFields;
    }

    /** The name the card list leaves in a hand-over to say that it was the last account or card screen shown. */
    private static final String CARD_LIST_PAGE = "COCRDLI";

    /** How far the conversation has got. */
    public enum Stage {
        /** No card was read; the screen asks for the two numbers. */
        ASKING_FOR_CARD,
        /** The card is shown and can be changed. */
        SHOWING_DETAILS,
        /** Changes were typed and a check rejected them. */
        CHANGES_REJECTED,
        /** The changes passed every check and wait for F5. */
        AWAITING_CONFIRMATION,
        /** The record was rewritten. */
        SAVED,
        /** The record could not be read for update. */
        NOT_LOCKED,
        /** The record was read for update and the rewrite failed. */
        NOT_SAVED;

        /** True for every stage from a rejected change on: the page then shows what was typed, not what was read. */
        boolean hasChanges() {
            return this != ASKING_FOR_CARD && this != SHOWING_DETAILS;
        }

        /** True when a save was tried and did not write. */
        boolean saveFailed() {
            return this == NOT_LOCKED || this == NOT_SAVED;
        }

        /** True when the account number and the card number can be typed into on the page of this stage. */
        boolean opensLookupNumbers() {
            return this == ASKING_FOR_CARD || saveFailed();
        }

        /** True when the four details of the card can be typed into on the page of this stage. */
        boolean opensDetails() {
            return this == SHOWING_DETAILS || this == CHANGES_REJECTED;
        }

        boolean opens(CardField field) {
            return field.isLookupNumber() ? opensLookupNumbers() : opensDetails();
        }
    }

    /**
     * What the page showed in each of the seven fields that come back. A browser sends no
     * protected field, so the content of the protected ones travels here, at the length of the
     * field. The six typed fields are null where the page left the field open, because the
     * request delivers those; read them through {@link #in}, which says so in its type. The
     * expiry day is always protected. An empty text is a protected field the screen put
     * nothing in.
     */
    public record Held(String accountNumber, String cardNumber, String embossedName, String activeStatus,
            String expiryMonth, String expiryYear, String expiryDay) {

        public Held {
            expiryDay = expiryDay == null ? "" : expiryDay;
        }

        /** What a page holds that protected none of the typed fields and showed no day. */
        static Held nothing() {
            return new Held(null, null, null, null, null, null, "");
        }

        /**
         * What the page showed in one of the six typed fields.
         *
         * @param shown per field, what it showed if the page protected it; empty for a field left open
         */
        static Held of(Function<CardField, Optional<String>> shown, String expiryDay) {
            return new Held(shown.apply(CardField.ACCOUNT_NUMBER).orElse(null),
                    shown.apply(CardField.CARD_NUMBER).orElse(null), shown.apply(CardField.NAME).orElse(null),
                    shown.apply(CardField.STATUS).orElse(null), shown.apply(CardField.EXPIRY_MONTH).orElse(null),
                    shown.apply(CardField.EXPIRY_YEAR).orElse(null), expiryDay);
        }

        /** What the page showed in one of the six typed fields if it protected it; empty for a field it left open. */
        Optional<String> in(CardField field) {
            return Optional.ofNullable(switch (field) {
                case ACCOUNT_NUMBER -> accountNumber;
                case CARD_NUMBER -> cardNumber;
                case NAME -> embossedName;
                case STATUS -> activeStatus;
                case EXPIRY_MONTH -> expiryMonth;
                case EXPIRY_YEAR -> expiryYear;
            });
        }
    }

    /** What the screen starts with when it is opened by its address and nothing was handed over. */
    static final CardUpdateState OPENED_DIRECTLY = new CardUpdateState(false, "", false, "", "",
            Stage.ASKING_FOR_CARD, "", null, null);

    /**
     * What the screen starts with when another screen handed over to it: the caller and the
     * numbers it carried. No card is fetched yet.
     *
     * <p>The card list is recorded as left last whenever the hand-over names it as the last
     * account or card screen shown. The main menu passes that name on as it was handed it, so
     * an arrival from the menu after the list was left counts the same as one from the list.
     *
     * <p>The card list hands over the account and card number of the selected row as the row
     * showed them, characters of the card file that need not be digits. This screen holds them
     * as numbers: every character is kept but the last, which is completed to a digit ({@link
     * RecordCodec#readAsDigits}). As in the original.
     */
    static CardUpdateState handedOver(Handover handover) {
        boolean fromTheCardList = CARD_LIST.equals(handover.fromProgram());
        return new CardUpdateState(false, handover.fromProgram(), CARD_LIST_PAGE.equals(handover.lastMapset()),
                fromTheCardList ? RecordCodec.readAsDigits(handover.accountId()) : handover.accountId(),
                fromTheCardList ? RecordCodec.readAsDigits(handover.cardNumber()) : handover.cardNumber(),
                Stage.ASKING_FOR_CARD, "", null, null);
    }

    /** True when the conversation was entered from the card list. */
    boolean calledFromCardList() {
        return CARD_LIST.equals(caller);
    }

    boolean calledFromMainMenu() {
        return MAIN_MENU.equals(caller);
    }
}
