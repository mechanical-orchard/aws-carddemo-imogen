package carddemo.web.navigation;

import carddemo.web.screen.FunctionKey;

/**
 * What one screen hands to the next when it goes there. The signed-on user is not part of it; the
 * session holds that ({@link carddemo.web.access.SignedOnUser}).
 *
 * <p>The original passes one shared block of data from program to program, so a value a program
 * does not set goes on as the program was handed it. A hand-over being made says the same: each
 * of the three numbers, the position of a list and the mapset name is null until the screen sets
 * it, and {@link Navigation#transfer} then fills in what the screen was itself handed. A
 * hand-over that arrives ({@link Navigation#arrival}) holds no null number: a number is there or
 * it is empty.
 *
 * <p>Two exceptions, which the original has and the screens are compared with. The sign-on screen
 * passes on nothing it was handed. The two menus pass on the numbers and the mapset name but not
 * the position of a list.
 *
 * @param fromProgram the program name of the screen handing over; the receiver returns there
 * @param key the key that was pressed on the screen handing over
 * @param accountId the account number, empty when none is handed over
 * @param customerId the customer number, empty when none is handed over
 * @param cardNumber the card number, empty when none is handed over
 * @param selected the key of the row selected on a list, empty when none
 * @param position the position of the conversation's list, null when the screen sets none or
 *     none is handed over
 * @param lastMapset the mapset name of the last account or card screen that handed over, empty
 *     when none did since the sign-on. Card Update reads it to tell whether the user came from
 *     the card list. Null in a hand-over that is being made, until {@link Navigation#transfer}
 *     sets it
 */
public record Handover(String fromProgram, FunctionKey key, String accountId, String customerId, String cardNumber,
        String selected, ListPosition position, String lastMapset) {

    /**
     * A hand-over from a screen on a key press. It sets none of the three numbers and no position
     * of a list, so they go on as the screen was handed them, and nothing is selected.
     */
    public static Handover from(String program, FunctionKey key) {
        return new Handover(program, key, null, null, null, "", null, null);
    }

    /**
     * The same hand-over with the account number and the card number set, each empty for none. The
     * customer number stays as it is.
     */
    public Handover withCard(String accountId, String cardNumber) {
        return new Handover(fromProgram, key, accountId, customerId, cardNumber, selected, position, lastMapset);
    }

    /** The same hand-over with the account, customer and card numbers set, each empty for none. */
    public Handover withNumbers(String accountId, String customerId, String cardNumber) {
        return new Handover(fromProgram, key, accountId, customerId, cardNumber, selected, position, lastMapset);
    }

    /** The same hand-over carrying the key of the row selected on a list. */
    public Handover withSelected(String selected) {
        return new Handover(fromProgram, key, accountId, customerId, cardNumber, selected, position, lastMapset);
    }

    /**
     * The same hand-over carrying the position of a list: the list's own when the list hands over,
     * null for a screen that passes on what it was handed.
     */
    public Handover withPosition(ListPosition position) {
        return new Handover(fromProgram, key, accountId, customerId, cardNumber, selected, position, lastMapset);
    }

    /** The same hand-over naming the mapset of the screen handing over. */
    Handover withLastMapset(String lastMapset) {
        return new Handover(fromProgram, key, accountId, customerId, cardNumber, selected, position, lastMapset);
    }

    /**
     * True when the hand-over carries something the receiving screen must pass on in turn: an
     * account, customer or card number, the position of a list, or a mapset name.
     */
    public boolean carriesWhatGoesOn() {
        return isSet(accountId) || isSet(customerId) || isSet(cardNumber) || position != null
                || isSet(lastMapset);
    }

    /**
     * This hand-over as it goes on: every number, position and mapset name the screen did not set is
     * the one the screen was handed, and empty (for a position, none) when it was handed none.
     *
     * @param handed what the screen handing over was itself handed and passes on, or null when nothing
     */
    Handover completedFrom(Handover handed) {
        return new Handover(fromProgram, key,
                goesOn(accountId, handed == null ? null : handed.accountId),
                goesOn(customerId, handed == null ? null : handed.customerId),
                goesOn(cardNumber, handed == null ? null : handed.cardNumber),
                selected,
                position != null || handed == null ? position : handed.position,
                goesOn(lastMapset, handed == null ? null : handed.lastMapset));
    }

    private static String goesOn(String set, String handed) {
        return set != null ? set : handed != null ? handed : "";
    }

    private static boolean isSet(String value) {
        return value != null && !value.isEmpty();
    }
}
