package carddemo.accountlisting;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimalComp3;

/**
 * The fixed-width layout of an account extract, field by field. It is the layout behind
 * {@link AccountExtract}; its accessors follow the record's definition.
 */
class AccountExtractLayout extends DataGroup {
    public AccountExtractLayout() {
        this(EncodingMode.EBCDIC);
    }

    public AccountExtractLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(11)); // OUT-ACCT-ID;
        this.addChild(new AlphaNumeric(1, "")); // OUT-ACCT-ACTIVE-STATUS;
        this.addChild(new NumericDecimal(10, 2, true)); // OUT-ACCT-CURR-BAL;
        this.addChild(new NumericDecimal(10, 2, true)); // OUT-ACCT-CREDIT-LIMIT;
        this.addChild(new NumericDecimal(10, 2, true)); // OUT-ACCT-CASH-CREDIT-LIMIT;
        this.addChild(new AlphaNumeric(10, "")); // OUT-ACCT-OPEN-DATE;
        this.addChild(new AlphaNumeric(10, "")); // OUT-ACCT-EXPIRAION-DATE;
        this.addChild(new AlphaNumeric(10, "")); // OUT-ACCT-REISSUE-DATE;
        this.addChild(new NumericDecimal(10, 2, true)); // OUT-ACCT-CURR-CYC-CREDIT;
        this.addChild(new NumericDecimalComp3(10, 2, true)); // OUT-ACCT-CURR-CYC-DEBIT;
        this.addChild(new AlphaNumeric(10, "")); // OUT-ACCT-GROUP-ID;
    }

    public Numeric accountNumber() {
        return (Numeric) getChildAt(0);
    }

    public AlphaNumeric activeStatus() {
        return (AlphaNumeric) getChildAt(1);
    }

    public NumericDecimal currentBalance() {
        return (NumericDecimal) getChildAt(2);
    }

    public NumericDecimal creditLimit() {
        return (NumericDecimal) getChildAt(3);
    }

    public NumericDecimal cashCreditLimit() {
        return (NumericDecimal) getChildAt(4);
    }

    public AlphaNumeric openDate() {
        return (AlphaNumeric) getChildAt(5);
    }

    public AlphaNumeric expirationDate() {
        return (AlphaNumeric) getChildAt(6);
    }

    public AlphaNumeric reissueDate() {
        return (AlphaNumeric) getChildAt(7);
    }

    public NumericDecimal cycleCredit() {
        return (NumericDecimal) getChildAt(8);
    }

    public NumericDecimalComp3 cycleDebit() {
        return (NumericDecimalComp3) getChildAt(9);
    }

    public AlphaNumeric disclosureGroup() {
        return (AlphaNumeric) getChildAt(10);
    }
}
