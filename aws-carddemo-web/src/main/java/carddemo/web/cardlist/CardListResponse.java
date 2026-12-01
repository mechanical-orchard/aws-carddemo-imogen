package carddemo.web.cardlist;

import carddemo.web.cardlist.CardList.NextScreen;

/**
 * How one key press on the card list ended.
 *
 * @param nextScreen the screen to go to, or null when the list is shown
 * @param endedAbnormally true when the list could not be read at all: its page is shown, and
 *     carries nothing for a next key
 */
record CardListResponse(NextScreen nextScreen, boolean endedAbnormally) {

    /** The list is shown, and its page carries what the next key needs. */
    static final CardListResponse PAGE_SHOWN = new CardListResponse(null, false);

    static final CardListResponse ENDED_ABNORMALLY = new CardListResponse(null, true);
}
