package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of a card cross-reference record, field by field: the card's number, the
 * customer who holds the card, the account it draws on, and 14 unused bytes. It is the layout
 * behind {@link CardCrossReference}; its accessors follow the record's definition.
 */
public class CardCrossReferenceLayout extends DataGroup {
    public CardCrossReferenceLayout() {
        this(EncodingMode.EBCDIC);
    }

    public CardCrossReferenceLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(16, "")); // XREF-CARD-NUM;
        this.addChild(new Numeric(9)); // XREF-CUST-ID;
        this.addChild(new Numeric(11)); // XREF-ACCT-ID;
        this.addChild(new AlphaNumeric(14, "", null, true)); // CardXrefRecordFiller3;
    }

    public AlphaNumeric cardNumber() {
        return (AlphaNumeric) getChildAt(0);
    }

    public Numeric customerNumber() {
        return (Numeric) getChildAt(1);
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(2);
    }
}
