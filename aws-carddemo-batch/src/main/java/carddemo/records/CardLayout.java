package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of a card record, field by field: the card's number, its account, its
 * verification code, the name embossed on it, its expiry date, whether it is active, and 59
 * unused bytes. It is the layout behind {@link Card}; its accessors follow the
 * record's definition.
 */
public class CardLayout extends DataGroup {
    public CardLayout() {
        this(EncodingMode.EBCDIC);
    }

    public CardLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(16, "")); // CARD-NUM;
        this.addChild(new Numeric(11)); // CARD-ACCT-ID;
        this.addChild(new Numeric(3)); // CARD-CVV-CD;
        this.addChild(new AlphaNumeric(50, "")); // CARD-EMBOSSED-NAME;
        this.addChild(new AlphaNumeric(10, "")); // CARD-EXPIRAION-DATE;
        this.addChild(new AlphaNumeric(1, "")); // CARD-ACTIVE-STATUS;
        this.addChild(new AlphaNumeric(59, "", null, true)); // CardRecordFiller6;
    }

    public AlphaNumeric cardNumber() {
        return (AlphaNumeric) getChildAt(0);
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(1);
    }

    public Numeric verificationCode() {
        return (Numeric) getChildAt(2);
    }

    public AlphaNumeric embossedName() {
        return (AlphaNumeric) getChildAt(3);
    }

    public AlphaNumeric expirationDate() {
        return (AlphaNumeric) getChildAt(4);
    }

    public AlphaNumeric activeStatus() {
        return (AlphaNumeric) getChildAt(5);
    }
}
