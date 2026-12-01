package carddemo.web.transactionadd;

/**
 * What a page of the form carries until it comes back. A request that brings this back comes
 * from a page of this screen, so its key is a key pressed on the form. The fourteen fields are
 * not kept here: they come back with the page and are checked again on every key press.
 *
 * @param caller the program that handed over to this screen, where F3 returns to; blank
 *     when none is named
 */
public record TransactionAddState(String caller) {
}
