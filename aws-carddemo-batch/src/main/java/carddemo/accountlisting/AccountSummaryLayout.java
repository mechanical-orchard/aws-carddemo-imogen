package carddemo.accountlisting;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of an account summary, field by field. It is the layout behind
 * {@link AccountSummary}; its accessors follow the record's definition.
 */
class AccountSummaryLayout extends DataGroup {
    public AccountSummaryLayout() {
        this(EncodingMode.EBCDIC);
    }

    public AccountSummaryLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(11)); // VB2-ACCT-ID;
        this.addChild(new NumericDecimal(10, 2, true)); // VB2-ACCT-CURR-BAL;
        this.addChild(new NumericDecimal(10, 2, true)); // VB2-ACCT-CREDIT-LIMIT;
        this.addChild(new AlphaNumeric(4, "")); // VB2-ACCT-REISSUE-YYYY;
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(0);
    }

    public NumericDecimal currentBalance() {
        return (NumericDecimal) getChildAt(1);
    }

    public NumericDecimal creditLimit() {
        return (NumericDecimal) getChildAt(2);
    }

    public AlphaNumeric reissueYear() {
        return (AlphaNumeric) getChildAt(3);
    }
}
