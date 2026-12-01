package carddemo.posting;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of the reason that follows a rejected transaction in the rejects file:
 * the reason's code, then its description. It is the layout behind {@link RejectReason} as the
 * rejects file carries it; its accessors follow the record's definition.
 */
class RejectReasonLayout extends DataGroup {
    public RejectReasonLayout() {
        this(EncodingMode.EBCDIC);
    }

    public RejectReasonLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(4)); // WS-VALIDATION-FAIL-REASON;
        this.addChild(new AlphaNumeric(76, "")); // WS-VALIDATION-FAIL-REASON-DESC;
    }

    public Numeric code() {
        return (Numeric) getChildAt(0);
    }

    public AlphaNumeric description() {
        return (AlphaNumeric) getChildAt(1);
    }
}
