package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of a category balance record, field by field. It is the layout
 * behind {@link CategoryBalance}; its accessors follow the record's definition.
 */
public class CategoryBalanceLayout extends DataGroup {
    public CategoryBalanceLayout() {
        this(EncodingMode.EBCDIC);
    }

    public CategoryBalanceLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Key()); // TRAN-CAT-KEY;
        this.addChild(new NumericDecimal(9, 2, true)); // TRAN-CAT-BAL;
        this.addChild(new AlphaNumeric(22, "", null, true)); // TranCatBalRecordFiller2;
    }

    public Key key() {
        return (Key) getChildAt(0);
    }

    public NumericDecimal amount() {
        return (NumericDecimal) getChildAt(1);
    }

    public class Key extends DataGroup {
        public Key() {
            super(null, false);
            this.addChild(new Numeric(11)); // TRANCAT-ACCT-ID;
            this.addChild(new AlphaNumeric(2, "")); // TRANCAT-TYPE-CD;
            this.addChild(new Numeric(4)); // TRANCAT-CD;
        }

        public Numeric accountNumber() {
            return (Numeric) getChildAt(0);
        }

        public AlphaNumeric typeCode() {
            return (AlphaNumeric) getChildAt(1);
        }

        public Numeric categoryCode() {
            return (Numeric) getChildAt(2);
        }
    }
}
