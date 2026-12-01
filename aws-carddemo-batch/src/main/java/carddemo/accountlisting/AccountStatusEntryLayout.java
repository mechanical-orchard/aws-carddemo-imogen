package carddemo.accountlisting;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of an account status entry, field by field. It is the layout behind
 * {@link AccountStatusEntry}; its accessors follow the record's definition.
 */
class AccountStatusEntryLayout extends DataGroup {
    public AccountStatusEntryLayout() {
        this(EncodingMode.EBCDIC);
    }

    public AccountStatusEntryLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(11)); // VB1-ACCT-ID;
        this.addChild(new AlphaNumeric(1, "")); // VB1-ACCT-ACTIVE-STATUS;
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(0);
    }

    public AlphaNumeric activeStatus() {
        return (AlphaNumeric) getChildAt(1);
    }
}
