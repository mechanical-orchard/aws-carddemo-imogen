package carddemo.transactionreport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Figurative;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericEdited;

/**
 * The fixed-width layout of a transaction's line on the daily transaction report, field by field:
 * its id, account, type, category, source and amount. Its accessors follow the line's
 * definition.
 */
class TransactionLineLayout extends DataGroup {
    public TransactionLineLayout() {
        this(EncodingMode.EBCDIC);
    }

    public TransactionLineLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(16, "")); // TRAN-REPORT-TRANS-ID;
        this.addChild(new AlphaNumeric(1, Figurative.SPACE, null, true)); // TransactionDetailReportFiller1;
        this.addChild(new AlphaNumeric(11, "")); // TRAN-REPORT-ACCOUNT-ID;
        this.addChild(new AlphaNumeric(1, Figurative.SPACE, null, true)); // TransactionDetailReportFiller3;
        this.addChild(new AlphaNumeric(2, "")); // TRAN-REPORT-TYPE-CD;
        this.addChild(new AlphaNumeric(1, "-", null, true)); // TransactionDetailReportFiller5;
        this.addChild(new AlphaNumeric(15, "")); // TRAN-REPORT-TYPE-DESC;
        this.addChild(new AlphaNumeric(1, Figurative.SPACE, null, true)); // TransactionDetailReportFiller7;
        this.addChild(new Numeric(4)); // TRAN-REPORT-CAT-CD;
        this.addChild(new AlphaNumeric(1, "-", null, true)); // TransactionDetailReportFiller9;
        this.addChild(new AlphaNumeric(29, "")); // TRAN-REPORT-CAT-DESC;
        this.addChild(new AlphaNumeric(1, Figurative.SPACE, null, true)); // TransactionDetailReportFiller11;
        this.addChild(new AlphaNumeric(10, "")); // TRAN-REPORT-SOURCE;
        this.addChild(new AlphaNumeric(4, Figurative.SPACE, null, true)); // TransactionDetailReportFiller13;
        this.addChild(new NumericEdited("-ZZZ,ZZZ,ZZZ.ZZ")); // TRAN-REPORT-AMT;
        this.addChild(new AlphaNumeric(2, Figurative.SPACE, null, true)); // TransactionDetailReportFiller15;
    }

    public AlphaNumeric id() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric accountNumber() {
        return (AlphaNumeric) getChildAt(2);
    }

    public AlphaNumeric typeCode() {
        return (AlphaNumeric) getChildAt(4);
    }

    public AlphaNumeric typeDescription() {
        return (AlphaNumeric) getChildAt(6);
    }

    public Numeric categoryCode() {
        return (Numeric) getChildAt(8);
    }

    public AlphaNumeric categoryDescription() {
        return (AlphaNumeric) getChildAt(10);
    }

    public AlphaNumeric source() {
        return (AlphaNumeric) getChildAt(12);
    }

    public NumericEdited amount() {
        return (NumericEdited) getChildAt(14);
    }
}
