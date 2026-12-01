package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;

/**
 * The fixed-width layout of a customer record, field by field: the customer's number; first,
 * middle and last names; three address lines; state, country and ZIP codes; two phone numbers;
 * social security number; government-issued ID; date of birth; account for funds transfers;
 * whether the customer is the primary card holder; credit score; and 168 unused bytes. It is the
 * layout behind {@link Customer}; its accessors follow the record's definition.
 */
public class CustomerLayout extends DataGroup {
    public CustomerLayout() {
        this(EncodingMode.EBCDIC);
    }

    public CustomerLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Numeric(9)); // CUST-ID;
        this.addChild(new AlphaNumeric(25, "")); // CUST-FIRST-NAME;
        this.addChild(new AlphaNumeric(25, "")); // CUST-MIDDLE-NAME;
        this.addChild(new AlphaNumeric(25, "")); // CUST-LAST-NAME;
        this.addChild(new AlphaNumeric(50, "")); // CUST-ADDR-LINE-1;
        this.addChild(new AlphaNumeric(50, "")); // CUST-ADDR-LINE-2;
        this.addChild(new AlphaNumeric(50, "")); // CUST-ADDR-LINE-3;
        this.addChild(new AlphaNumeric(2, "")); // CUST-ADDR-STATE-CD;
        this.addChild(new AlphaNumeric(3, "")); // CUST-ADDR-COUNTRY-CD;
        this.addChild(new AlphaNumeric(10, "")); // CUST-ADDR-ZIP;
        this.addChild(new AlphaNumeric(15, "")); // CUST-PHONE-NUM-1;
        this.addChild(new AlphaNumeric(15, "")); // CUST-PHONE-NUM-2;
        this.addChild(new Numeric(9)); // CUST-SSN;
        this.addChild(new AlphaNumeric(20, "")); // CUST-GOVT-ISSUED-ID;
        this.addChild(new AlphaNumeric(10, "")); // CUST-DOB-YYYY-MM-DD, also CUST-DOB-YYYYMMDD;
        this.addChild(new AlphaNumeric(10, "")); // CUST-EFT-ACCOUNT-ID;
        this.addChild(new AlphaNumeric(1, "")); // CUST-PRI-CARD-HOLDER-IND;
        this.addChild(new Numeric(3)); // CUST-FICO-CREDIT-SCORE;
        this.addChild(new AlphaNumeric(168, "", null, true)); // CustomerRecordFiller18;
    }

    public Numeric customerNumber() {
        return (Numeric) getChildAt(0);
    }

    public AlphaNumeric firstName() {
        return (AlphaNumeric) getChildAt(1);
    }

    public AlphaNumeric middleName() {
        return (AlphaNumeric) getChildAt(2);
    }

    public AlphaNumeric lastName() {
        return (AlphaNumeric) getChildAt(3);
    }

    public AlphaNumeric addressLine1() {
        return (AlphaNumeric) getChildAt(4);
    }

    public AlphaNumeric addressLine2() {
        return (AlphaNumeric) getChildAt(5);
    }

    public AlphaNumeric addressLine3() {
        return (AlphaNumeric) getChildAt(6);
    }

    public AlphaNumeric stateCode() {
        return (AlphaNumeric) getChildAt(7);
    }

    public AlphaNumeric countryCode() {
        return (AlphaNumeric) getChildAt(8);
    }

    public AlphaNumeric zipCode() {
        return (AlphaNumeric) getChildAt(9);
    }

    public AlphaNumeric phoneNumber1() {
        return (AlphaNumeric) getChildAt(10);
    }

    public AlphaNumeric phoneNumber2() {
        return (AlphaNumeric) getChildAt(11);
    }

    public Numeric socialSecurityNumber() {
        return (Numeric) getChildAt(12);
    }

    public AlphaNumeric governmentIssuedId() {
        return (AlphaNumeric) getChildAt(13);
    }

    public AlphaNumeric dateOfBirth() {
        return (AlphaNumeric) getChildAt(14);
    }

    public AlphaNumeric eftAccountId() {
        return (AlphaNumeric) getChildAt(15);
    }

    public AlphaNumeric primaryCardHolderIndicator() {
        return (AlphaNumeric) getChildAt(16);
    }

    public Numeric ficoCreditScore() {
        return (Numeric) getChildAt(17);
    }
}
