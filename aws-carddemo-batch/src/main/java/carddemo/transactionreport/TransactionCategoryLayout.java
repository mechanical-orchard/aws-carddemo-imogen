package carddemo.transactionreport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of a transaction category record, field by field: its key of type code
 * and category code, and the category's description. Its accessors follow the
 * record's definition.
 */
class TransactionCategoryLayout extends DataGroup {
    public TransactionCategoryLayout() {
        this(EncodingMode.EBCDIC);
    }

    public TransactionCategoryLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Key()); // TRAN-CAT-KEY;
        this.addChild(new AlphaNumeric(50, "")); // TRAN-CAT-TYPE-DESC;
        this.addChild(new AlphaNumeric(4, "", null, true)); // TranCatRecordFiller2;
    }

    public Key key() {
        return (Key) getChildAt(0);
    }

    public AlphaNumeric description() {
        return (AlphaNumeric) getChildAt(1);
    }

    public class Key extends DataGroup {
        public Key() {
            super(null, false);
            this.addChild(new AlphaNumeric(2, "")); // TRAN-TYPE-CD;
            this.addChild(new Numeric(4)); // TRAN-CAT-CD;
        }

        public AlphaNumeric typeCode() {
            return (AlphaNumeric) getChildAt(0);
        }

        public Numeric categoryCode() {
            return (Numeric) getChildAt(1);
        }
    }
}
