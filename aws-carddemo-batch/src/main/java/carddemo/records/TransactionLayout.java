package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of a transaction record, field by field. It is the layout behind
 * {@link Transaction}; its accessors follow the record's definition.
 */
public class TransactionLayout extends DataGroup {
    public TransactionLayout() {
        this(EncodingMode.EBCDIC);
    }

    public TransactionLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(16, "")); // TRAN-ID;
        this.addChild(new AlphaNumeric(2, "")); // TRAN-TYPE-CD;
        this.addChild(new Numeric(4)); // TRAN-CAT-CD;
        this.addChild(new AlphaNumeric(10, "")); // TRAN-SOURCE;
        this.addChild(new AlphaNumeric(100, "")); // TRAN-DESC;
        this.addChild(new NumericDecimal(9, 2, true)); // TRAN-AMT;
        this.addChild(new Numeric(9)); // TRAN-MERCHANT-ID;
        this.addChild(new AlphaNumeric(50, "")); // TRAN-MERCHANT-NAME;
        this.addChild(new AlphaNumeric(50, "")); // TRAN-MERCHANT-CITY;
        this.addChild(new AlphaNumeric(10, "")); // TRAN-MERCHANT-ZIP;
        this.addChild(new AlphaNumeric(16, "")); // TRAN-CARD-NUM;
        this.addChild(new AlphaNumeric(26, "")); // TRAN-ORIG-TS;
        this.addChild(new AlphaNumeric(26, "")); // TRAN-PROC-TS;
        this.addChild(new AlphaNumeric(20, "", null, true)); // TranRecordFiller13;
    }

    public AlphaNumeric id() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric typeCode() {
        return (AlphaNumeric) getChildAt(1);
    }

    public Numeric categoryCode() {
        return (Numeric) getChildAt(2);
    }

    public AlphaNumeric source() {
        return (AlphaNumeric) getChildAt(3);
    }

    public AlphaNumeric description() {
        return (AlphaNumeric) getChildAt(4);
    }

    public NumericDecimal amount() {
        return (NumericDecimal) getChildAt(5);
    }

    public Numeric merchantId() {
        return (Numeric) getChildAt(6);
    }

    public AlphaNumeric merchantName() {
        return (AlphaNumeric) getChildAt(7);
    }

    public AlphaNumeric merchantCity() {
        return (AlphaNumeric) getChildAt(8);
    }

    public AlphaNumeric merchantZip() {
        return (AlphaNumeric) getChildAt(9);
    }

    public AlphaNumeric cardNumber() {
        return (AlphaNumeric) getChildAt(10);
    }

    public AlphaNumeric originTimestamp() {
        return (AlphaNumeric) getChildAt(11);
    }

    public AlphaNumeric processingTimestamp() {
        return (AlphaNumeric) getChildAt(12);
    }
}
