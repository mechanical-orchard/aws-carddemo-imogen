package carddemo.web.cardlist;

import carddemo.web.screen.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The fields of the credit card list page: the page number, the two filters, seven rows and the
 * line that tells how to select.
 */
public final class CardListForm {

    /** The number of rows of the list. */
    public static final int ROWS = 7;

    /**
     * One row of the list.
     *
     * @param select where S or U is typed; closed for typing unless the row shows a card
     * @param mark a field of rows 2 to 7 that is never shown or filled; null in row 1
     * @param accountNumber the account the card belongs to
     * @param cardNumber the card number
     * @param status whether the card is active
     */
    public record Row(Field select, Field mark, Field accountNumber, Field cardNumber, Field status) {

        private static Row of(int n) {
            return new Row(Field.output("CRDSEL" + n, 1), n == 1 ? null : Field.output("CRDSTP" + n, 1).dark(),
                    Field.output("ACCTNO" + n, 11), Field.output("CRDNUM" + n, 16), Field.output("CRDSTS" + n, 1));
        }
    }

    public final Field pageNumber = Field.output("PAGENO", 3);

    public final Field accountFilter = Field.input("ACCTSID", 11).initialCursor();

    public final Field cardFilter = Field.input("CARDSID", 16);

    /** The rows, first row first. */
    public final List<Row> rows = IntStream.rangeClosed(1, ROWS).mapToObj(Row::of).toList();

    public final Field information = Field.output("INFOMSG", 45);

    /** Every field, in the order the screen lays them out. */
    public List<Field> fields() {
        List<Field> fields = new ArrayList<>(List.of(pageNumber, accountFilter, cardFilter));
        for (Row row : rows) {
            fields.add(row.select());
            if (row.mark() != null) {
                fields.add(row.mark());
            }
            fields.addAll(List.of(row.accountNumber(), row.cardNumber(), row.status()));
        }
        fields.add(information);
        return fields;
    }
}
