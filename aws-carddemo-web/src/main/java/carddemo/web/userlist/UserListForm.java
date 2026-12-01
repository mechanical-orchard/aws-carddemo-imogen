package carddemo.web.userlist;

import carddemo.web.screen.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The fields of the user list page: the page number, the search id and ten rows. The user
 * can type only in the search id and in the selection field of each row.
 */
public final class UserListForm {

    /** The number of rows of the list. */
    public static final int ROWS = 10;

    /**
     * One row of the list.
     *
     * @param select where U or D is typed; open for typing also when the row shows no user
     * @param userId the user id
     * @param firstName the user's first name
     * @param lastName the user's last name
     * @param type the user's type: administrator or regular user
     */
    public record Row(Field select, Field userId, Field firstName, Field lastName, Field type) {

        private static Row of(int n) {
            return new Row(Field.input(numbered("SEL%04d", n), 1), Field.output(numbered("USRID%02d", n), 8),
                    Field.output(numbered("FNAME%02d", n), 20), Field.output(numbered("LNAME%02d", n), 20),
                    Field.output(numbered("UTYPE%02d", n), 1));
        }

        private static String numbered(String name, int n) {
            return String.format(Locale.ROOT, name, n);
        }
    }

    public final Field pageNumber = Field.output("PAGENUM", 8);

    public final Field searchId = Field.input("USRIDIN", 8);

    /** The rows, first row first. */
    public final List<Row> rows = IntStream.rangeClosed(1, ROWS).mapToObj(Row::of).toList();

    /** The selection fields of the rows, first row first. */
    public List<Field> selectionFields() {
        return rows.stream().map(Row::select).toList();
    }

    /** Every field, in the order the screen lays them out. */
    public List<Field> fields() {
        List<Field> fields = new ArrayList<>(List.of(pageNumber, searchId));
        for (Row row : rows) {
            fields.addAll(List.of(row.select(), row.userId(), row.firstName(), row.lastName(), row.type()));
        }
        return fields;
    }
}
