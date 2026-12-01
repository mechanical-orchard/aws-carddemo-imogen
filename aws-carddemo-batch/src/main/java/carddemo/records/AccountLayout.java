package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of an account record, field by field. It is the layout behind
 * {@link Account}; its accessors follow the record's definition.
 */
public class AccountLayout extends DataGroup {
    public AccountLayout() {
        this(EncodingMode.EBCDIC);
    }

    public AccountLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(11)); // ACCT-ID;
        this.addChild(new AlphaNumeric(1, "")); // ACCT-ACTIVE-STATUS;
        this.addChild(new NumericDecimal(10, 2, true)); // ACCT-CURR-BAL;
        this.addChild(new NumericDecimal(10, 2, true)); // ACCT-CREDIT-LIMIT;
        this.addChild(new NumericDecimal(10, 2, true)); // ACCT-CASH-CREDIT-LIMIT;
        this.addChild(new AlphaNumeric(10, "")); // ACCT-OPEN-DATE;
        this.addChild(new AlphaNumeric(10, "")); // ACCT-EXPIRAION-DATE;
        this.addChild(new AlphaNumeric(10, "")); // ACCT-REISSUE-DATE;
        this.addChild(new NumericDecimal(10, 2, true)); // ACCT-CURR-CYC-CREDIT;
        this.addChild(new NumericDecimal(10, 2, true)); // ACCT-CURR-CYC-DEBIT;
        this.addChild(new AlphaNumeric(10, "")); // ACCT-ADDR-ZIP;
        this.addChild(new AlphaNumeric(10, "")); // ACCT-GROUP-ID;
        this.addChild(new AlphaNumeric(178, "", null, true)); // AccountRecordFiller12;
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

    public NumericDecimal cycleDebit() {
        return (NumericDecimal) getChildAt(9);
    }

    public AlphaNumeric zipCode() {
        return (AlphaNumeric) getChildAt(10);
    }

    public AlphaNumeric disclosureGroup() {
        return (AlphaNumeric) getChildAt(11);
    }
}
