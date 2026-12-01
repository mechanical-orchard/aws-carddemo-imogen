package carddemo.web.navigation;

/**
 * The position of a list: its first and last rows and its page. A list hands its position over
 * whenever it goes to another screen ({@link Handover#withPosition}), the screens it selects for
 * pass it back unchanged, and the list starts again from the position it arrives with. The row
 * the user selected is not part of it; that is {@link Handover#selected}.
 *
 * @param firstKey the key of the first row, empty when the list shows none
 * @param lastKey the key of the last row, empty when the list shows none
 * @param pageNumber the page number
 * @param nextPage true when there are more rows after the last key
 */
public record ListPosition(String firstKey, String lastKey, int pageNumber, boolean nextPage) {}
