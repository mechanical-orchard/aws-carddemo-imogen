package carddemo.web.accountupdate;

/** How the screen responds to a key press. */
sealed interface AccountUpdateResponse {

    /** The form and the page are filled: this screen is shown again. */
    record PageShown() implements AccountUpdateResponse {}

    /**
     * Go to the screen that called this one, or to the main menu.
     *
     * @param program the program name of the screen to go to
     * @param accountNumber the account number to hand over; empty for none
     * @param customerNumber the customer number to hand over; empty for none
     * @param cardNumber the card number to hand over; empty for none
     */
    record HandOver(String program, String accountNumber, String customerNumber, String cardNumber)
            implements AccountUpdateResponse {}

    /**
     * The request ended abnormally and shows only its abend report.
     *
     * @param report the 134 characters of the report
     */
    record AbnormalEnd(String report) implements AccountUpdateResponse {}
}
