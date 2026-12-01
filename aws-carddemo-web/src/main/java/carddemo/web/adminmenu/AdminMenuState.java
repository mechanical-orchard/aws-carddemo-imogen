package carddemo.web.adminmenu;

/**
 * What a page of the administrators' menu carries until it comes back. It is all the menu
 * remembers between two key presses.
 *
 * @param shownBefore true when the menu responds to a key pressed on the page; false when any
 *     request from the page gets a fresh menu
 */
public record AdminMenuState(boolean shownBefore) {

    static final AdminMenuState STARTS_OVER = new AdminMenuState(false);

    static final AdminMenuState RESPONDS_TO_KEYS = new AdminMenuState(true);
}
