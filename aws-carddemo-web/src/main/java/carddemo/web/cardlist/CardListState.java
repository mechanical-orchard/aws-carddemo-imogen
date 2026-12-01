package carddemo.web.cardlist;

import carddemo.web.records.CardRecord;
import java.util.Collections;
import java.util.List;

/**
 * What a page of the credit card list carries until it comes back. It travels in the page,
 * sealed; nothing of it is in the session, so every open page pages and selects on its own.
 *
 * @param firstCardNumber the card number of the first row of the last read that found a row;
 *     empty before any did. Enter and F7 read from here
 * @param lastCardNumber the card number F8 reads from
 * @param pageNumber the page number, one digit
 * @param lastPageAlreadyShown the last page has already been shown in response to F8
 * @param morePages whether a page follows this one
 * @param rows the seven rows as the page shows them, null for a row without a card. A selection
 *     hands over the row kept here, and a filter in error shows these rows again without a read
 * @param protectedFirstRowCode the code the selection field of row 1 showed when the page closed
 *     it for typing although its row held a card, which is the case while a filter is in error;
 *     null otherwise. On the original's terminal that field of row 1, unlike those of rows 2 to
 *     7, comes back with the next key although the user cannot type in it. A web page never
 *     sends such a field back, so the code comes back from here
 */
public record CardListState(String firstCardNumber, String lastCardNumber, int pageNumber, boolean lastPageAlreadyShown,
        boolean morePages, List<Row> rows, String protectedFirstRowCode) {

    /**
     * One row of the list as it was shown.
     *
     * @param accountNumber the account the card belongs to
     * @param cardNumber the card number
     * @param status whether the card is active
     */
    public record Row(String accountNumber, String cardNumber, String status) {

        static Row of(CardRecord card) {
            return new Row(card.getAccountId(), card.getNumber(), card.getActiveStatus());
        }
    }

    /** What a request that brings no page back starts from: the first page, last page not yet shown, no card read. */
    static CardListState firstPage() {
        return new CardListState("", "", 1, false, false, Collections.nCopies(CardListForm.ROWS, null), null);
    }
}
