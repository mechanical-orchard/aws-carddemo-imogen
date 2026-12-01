package carddemo.accountlisting;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimalComp3;
import com.mechanicalorchard.codegen.workingstorage.Occurs;

/**
 * The fixed-width layout of a balance table, field by field: the account number and five entries
 * of a balance and a cycle debit. It is the layout behind {@link BalanceTable}; its accessors
 * follow the record's definition.
 */
class BalanceTableLayout extends DataGroup {
    public BalanceTableLayout() {
        this(EncodingMode.EBCDIC);
    }

    public BalanceTableLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(11)); // ARR-ACCT-ID;
        this.addChild(new Occurs<Entry>(5, new Entry())); // ARR-ACCT-BAL;
        this.addChild(new AlphaNumeric(4, "")); // ARR-FILLER;
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(0);
    }

    public Occurs<Entry> entries() {
        return (Occurs<Entry>) getChildAt(1);
    }

    public AlphaNumeric filler() {
        return (AlphaNumeric) getChildAt(2);
    }

    public class Entry extends DataGroup {
        public Entry() {
            super(null, false);
            this.addChild(new NumericDecimal(10, 2, true)); // ARR-ACCT-CURR-BAL;
            this.addChild(new NumericDecimalComp3(10, 2, true)); // ARR-ACCT-CURR-CYC-DEBIT;
        }

        public NumericDecimal balance() {
            return (NumericDecimal) getChildAt(0);
        }

        public NumericDecimalComp3 cycleDebit() {
            return (NumericDecimalComp3) getChildAt(1);
        }
    }
}
