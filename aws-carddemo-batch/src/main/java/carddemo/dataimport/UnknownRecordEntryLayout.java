package carddemo.dataimport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Figurative;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of the error file's entry for an unknown record, field by field: the
 * timestamp, kind code, sequence number and message, with the bars between them. It is the layout
 * behind {@code UnknownRecordEntry}; its accessors follow the record's definition.
 */
class UnknownRecordEntryLayout extends DataGroup {
    public UnknownRecordEntryLayout() {
        this(EncodingMode.EBCDIC);
    }

    public UnknownRecordEntryLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(26, "")); // ERR-TIMESTAMP;
        this.addChild(new AlphaNumeric(1, "|", null, true)); // WsErrorRecordFiller1;
        this.addChild(new AlphaNumeric(1, "")); // ERR-RECORD-TYPE;
        this.addChild(new AlphaNumeric(1, "|", null, true)); // WsErrorRecordFiller3;
        this.addChild(new Numeric(7)); // ERR-SEQUENCE;
        this.addChild(new AlphaNumeric(1, "|", null, true)); // WsErrorRecordFiller5;
        this.addChild(new AlphaNumeric(50, "")); // ERR-MESSAGE;
        this.addChild(new AlphaNumeric(43, Figurative.SPACE, null, true)); // WsErrorRecordFiller7;
    }

    public AlphaNumeric timestamp() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric kindCode() {
        return (AlphaNumeric) getChildAt(2);
    }

    public Numeric sequenceNumber() {
        return (Numeric) getChildAt(4);
    }

    public AlphaNumeric message() {
        return (AlphaNumeric) getChildAt(6);
    }
}
