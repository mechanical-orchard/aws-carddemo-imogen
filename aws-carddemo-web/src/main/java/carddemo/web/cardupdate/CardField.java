package carddemo.web.cardupdate;

/** The six fields of the screen a user can type into, in the order the screen looks at them. */
enum CardField {
    ACCOUNT_NUMBER, CARD_NUMBER, NAME, STATUS, EXPIRY_MONTH, EXPIRY_YEAR;

    /** True for the two numbers a card is looked up by; false for the four details that can be changed. */
    boolean isLookupNumber() {
        return this == ACCOUNT_NUMBER || this == CARD_NUMBER;
    }
}
