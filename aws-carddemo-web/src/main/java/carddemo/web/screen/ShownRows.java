package carddemo.web.screen;

import java.util.ArrayList;
import java.util.List;

/**
 * The rows a list page showed, by key, in row order. A list screen keeps this in the state of
 * its page. When the page comes back, a selection is resolved against these keys, the rows the
 * user was looking at, never against the file as it is by then or against anything the request
 * says about the rows.
 *
 * @param keys the key each row showed; shorter than the page when the list was
 */
public record ShownRows(List<String> keys) {

    /**
     * A row the user marked.
     *
     * @param row the row, counted from 1
     * @param action what the user typed in the row's selection field
     * @param key the key the row showed, or empty when the row showed nothing
     */
    public record Selected(int row, String action, String key) {}

    public ShownRows {
        keys = List.copyOf(keys);
    }

    /**
     * The marked rows in row order: every row whose selection field came back neither blank nor
     * empty. The fields are the selection fields of the rows, first row first.
     */
    public List<Selected> selected(List<Field> selectionFields) {
        List<Selected> marked = new ArrayList<>();
        for (int i = 0; i < selectionFields.size(); i++) {
            String action = selectionFields.get(i).typed();
            if (!Field.isBlank(action)) {
                marked.add(new Selected(i + 1, action, i < keys.size() ? keys.get(i) : ""));
            }
        }
        return marked;
    }
}
