package carddemo.interest;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of a disclosure group record, field by field: the rate key and the
 * interest rate it sets. Its accessors follow the record's definition.
 */
class DisclosureGroupLayout extends DataGroup {
    public DisclosureGroupLayout() {
        this(EncodingMode.EBCDIC);
    }

    public DisclosureGroupLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Key()); // DIS-GROUP-KEY;
        this.addChild(new NumericDecimal(4, 2, true)); // DIS-INT-RATE;
        this.addChild(new AlphaNumeric(28, "", null, true)); // DisGroupRecordFiller2;
    }

    public Key key() {
        return (Key) getChildAt(0);
    }

    public NumericDecimal interestRate() {
        return (NumericDecimal) getChildAt(1);
    }

    public class Key extends DataGroup {
        public Key() {
            super(null, false);
            this.addChild(new AlphaNumeric(10, "")); // DIS-ACCT-GROUP-ID;
            this.addChild(new AlphaNumeric(2, "")); // DIS-TRAN-TYPE-CD;
            this.addChild(new Numeric(4)); // DIS-TRAN-CAT-CD;
        }

        public AlphaNumeric disclosureGroup() {
            return (AlphaNumeric) getChildAt(0);
        }

        public AlphaNumeric typeCode() {
            return (AlphaNumeric) getChildAt(1);
        }

        public Numeric categoryCode() {
            return (Numeric) getChildAt(2);
        }
    }
}
