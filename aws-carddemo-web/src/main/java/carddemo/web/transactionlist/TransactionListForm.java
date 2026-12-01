package carddemo.web.transactionlist;

import carddemo.web.screen.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The fields of the transaction list page: the page number, the search id and ten rows. The
 * user can type only in the search id and in the selection field of each row.
 */
public final class TransactionListForm {

    /** The number of rows of the list. */
    public static final int ROWS = 10;

    /**
     * One row of the list.
     *
     * @param select where S is typed; open for typing also when the row shows no transaction
     * @param id the transaction id
     * @param date the date of the transaction
     * @param description the start of the transaction's description
     * @param amount the transaction's amount
     */
    public record Row(Field select, Field id, Field date, Field description, Field amount) {

        private static Row of(int n) {
            return new Row(Field.input(numbered("SEL%04d", n), 1), Field.output(numbered("TRNID%02d", n), 16),
                    Field.output(numbered("TDATE%02d", n), 8), Field.output(numbered("TDESC%02d", n), 26),
                    Field.output(numbered("TAMT%03d", n), 12));
        }

        private static String numbered(String name, int n) {
            return String.format(Locale.ROOT, name, n);
        }
    }

    public final Field pageNumber = Field.output("PAGENUM", 8);

    public final Field searchId = Field.input("TRNIDIN", 16);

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
            fields.addAll(List.of(row.select(), row.id(), row.date(), row.description(), row.amount()));
        }
        return fields;
    }
}
