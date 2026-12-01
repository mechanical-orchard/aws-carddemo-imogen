package carddemo.web.transactionadd;

import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Field;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The fourteen fields of the form that adds a transaction: the account number, the card number,
 * the eleven fields of the transaction and the confirmation. All can be typed into at any time.
 * Each arrives as it was typed, padded on the right with spaces; a field nothing was typed into
 * arrives empty (never filled in).
 *
 * <p>This form differs from the other screens' forms, which read {@code field.typed()} and call
 * {@code field.show(...)} directly. Here, while handling one key press, the screen changes a
 * field and later reads the changed value back: the card number looked up for an account, an
 * amount rewritten as a number, the fields F5 copies. A field cannot return what was put in it,
 * so the form keeps the current value of every field for the request: {@link #value} reads it,
 * {@link #set} changes it, and {@link #showValues} puts all of them on the response page.
 */
public final class TransactionAddForm {

    public final Field accountNumber = Field.input("ACTIDIN", 11).initialCursor();
    public final Field cardNumber = Field.input("CARDNIN", 16);
    public final Field typeCode = Field.input("TTYPCD", 2);
    public final Field categoryCode = Field.input("TCATCD", 4);
    public final Field source = Field.input("TRNSRC", 10);
    public final Field description = Field.input("TDESC", 60);
    public final Field amount = Field.input("TRNAMT", 12);
    public final Field originationDate = Field.input("TORIGDT", 10);
    public final Field processingDate = Field.input("TPROCDT", 10);
    public final Field merchantId = Field.input("MID", 9);
    public final Field merchantName = Field.input("MNAME", 30);
    public final Field merchantCity = Field.input("MCITY", 25);
    public final Field merchantZip = Field.input("MZIP", 10);
    public final Field confirmation = Field.input("CONFIRM", 1);

    private final Map<Field, String> changed = new IdentityHashMap<>();

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        return List.of(accountNumber, cardNumber, typeCode, categoryCode, source, description, amount,
                originationDate, processingDate, merchantId, merchantName, merchantCity, merchantZip, confirmation);
    }

    /** The field's current value: what was last set, else what the user typed. */
    String value(Field field) {
        return changed.getOrDefault(field, field.typed());
    }

    /** Changes the field's current value, cut to the field's length or padded with spaces. */
    void set(Field field, String value) {
        changed.put(field, RecordCodec.text(value, field.getLength()));
    }

    /** Puts every field's current value on the response page. */
    void showValues() {
        fields().forEach(field -> field.show(value(field)));
    }
}
