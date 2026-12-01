package carddemo.transactionreport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;

/**
 * The fixed-width layout of the date parameter record, field by field: the first and last dates
 * of the reporting period. Its accessors follow the record's definition.
 */
class DateParameterLayout extends DataGroup {
    public DateParameterLayout() {
        this(EncodingMode.EBCDIC);
    }

    public DateParameterLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(10, "")); // WS-START-DATE;
        this.addChild(new AlphaNumeric(1, "", null, true)); // WsDateparmRecordFiller1;
        this.addChild(new AlphaNumeric(10, "")); // WS-END-DATE;
    }

    public AlphaNumeric startDate() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric endDate() {
        return (AlphaNumeric) getChildAt(2);
    }
}
