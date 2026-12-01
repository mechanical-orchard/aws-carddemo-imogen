package carddemo.transactionreport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;

/**
 * The fixed-width layout of a transaction type record, field by field: the type code and its
 * description. Its accessors follow the record's definition.
 */
class TransactionTypeLayout extends DataGroup {
    public TransactionTypeLayout() {
        this(EncodingMode.EBCDIC);
    }

    public TransactionTypeLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(2, "")); // TRAN-TYPE;
        this.addChild(new AlphaNumeric(50, "")); // TRAN-TYPE-DESC;
        this.addChild(new AlphaNumeric(8, "", null, true)); // TranTypeRecordFiller2;
    }

    public AlphaNumeric typeCode() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric description() {
        return (AlphaNumeric) getChildAt(1);
    }
}
