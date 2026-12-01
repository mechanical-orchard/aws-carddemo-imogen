package carddemo.web.cardupdate;

/** How the card update screen responded to a key press. */
sealed interface CardUpdateResponse {

    /** The form was filled in: the page to show is this screen. */
    record PageShown() implements CardUpdateResponse {}

    /**
     * The user leaves for the screen that called this one, or for the main menu.
     *
     * @param program the program name of the screen to go to
     * @param accountNumber the account number handed over; empty for none
     * @param cardNumber the card number handed over; empty for none
     */
    record HandOver(String program, String accountNumber, String cardNumber) implements CardUpdateResponse {}

    /**
     * The request ended abnormally and shows nothing but a report of it.
     *
     * @param report the 134 characters of the report
     */
    record AbnormalEnd(String report) implements CardUpdateResponse {}
}
