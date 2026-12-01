package carddemo.web.transactionview;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the transaction view page besides those every page has: the transaction id, the
 * one field the user types into, and the thirteen fields of the transaction.
 *
 * <p>The thirteen never come back from the page. They hold nothing until a record that was read
 * fills them, and a response that reads no record shows them blank.
 */
public final class TransactionViewForm {

    public final Field typedTransactionId = Field.input("TRNIDIN", 16).initialCursor();

    public final Field transactionId = Field.output("TRNID", 16);
    public final Field cardNumber = Field.output("CARDNUM", 16);
    public final Field typeCode = Field.output("TTYPCD", 2);
    public final Field categoryCode = Field.output("TCATCD", 4);
    public final Field source = Field.output("TRNSRC", 10);
    public final Field description = Field.output("TDESC", 60);
    public final Field amount = Field.output("TRNAMT", 12);
    public final Field originDate = Field.output("TORIGDT", 10);
    public final Field processingDate = Field.output("TPROCDT", 10);
    public final Field merchantId = Field.output("MID", 9);
    public final Field merchantName = Field.output("MNAME", 30);
    public final Field merchantCity = Field.output("MCITY", 25);
    public final Field merchantZip = Field.output("MZIP", 10);

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        return List.of(typedTransactionId, transactionId, cardNumber, typeCode, categoryCode, source, description,
                amount, originDate, processingDate, merchantId, merchantName, merchantCity, merchantZip);
    }
}
