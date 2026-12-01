package carddemo.web.userlist;

import carddemo.web.navigation.ListPosition;
import carddemo.web.records.UserRecord;
import java.util.Collections;
import java.util.List;

/**
 * What a page of the user list carries until it comes back: the list's position, and the
 * rows and the page number the page showed. It travels in the page, sealed; nothing of it is in
 * the session, so every open page pages and selects on its own, and a selection is resolved
 * against the rows kept here. No password is part of it.
 *
 * @param firstId the user id of row 1, set whenever row 1 is filled; F7 reads backward from here
 * @param lastId the user id of row 10, set only when row 10 is filled; F8 reads forward from here
 * @param pageNumber the page number
 * @param morePages whether there may be more pages
 * @param rows the ten rows as the page showed them, first row first
 * @param pageNumberShown the page number the page showed, in eight digits, or nothing when it
 *     showed none
 */
public record UserListState(String firstId, String lastId, int pageNumber, boolean morePages, List<Row> rows,
        String pageNumberShown) {

    /**
     * One row of the list as it was shown.
     *
     * @param id the user id; empty for a row that showed no user
     * @param firstName the user's first name
     * @param lastName the user's last name
     * @param type the user's type
     */
    public record Row(String id, String firstName, String lastName, String type) {

        /** A row that shows no user. */
        static final Row EMPTY = new Row("", "", "", "");

        static Row of(UserRecord user) {
            return new Row(user.getId(), user.getFirstName(), user.getLastName(), user.getType());
        }
    }

    public UserListState {
        rows = List.copyOf(rows);
    }

    /**
     * What a user arriving from another screen starts from: no row, no page number, and the
     * position that screen hands over. The administrators' menu hands over none: no first and no
     * last id, and no more pages. The user update and the user delete screen hand back the
     * position the list had when the user left it.
     *
     * @param handed the position handed over, or null when none was
     */
    static UserListState handedOver(ListPosition handed) {
        List<Row> noRows = Collections.nCopies(UserListForm.ROWS, Row.EMPTY);
        return handed == null ? new UserListState("", "", 0, false, noRows, "")
                : new UserListState(handed.firstKey(), handed.lastKey(), handed.pageNumber(), handed.nextPage(),
                        noRows, "");
    }
}
