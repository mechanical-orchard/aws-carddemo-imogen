package carddemo.records;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericComp;
import com.mechanicalorchard.codegen.workingstorage.NumericComp3;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimalComp;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimalComp3;
import com.mechanicalorchard.codegen.workingstorage.Occurs;

/**
 * The fixed-width layout of an export record, field by field: a header every record carries,
 * then the fields of a customer, account, card cross-reference, transaction or card laid over one
 * data area. Its accessors follow the record's definition.
 */
public class ExportRecordLayout extends DataGroup {
    public ExportRecordLayout() {
        this(EncodingMode.EBCDIC);
    }

    public ExportRecordLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new AlphaNumeric(1, "")); // EXPORT-REC-TYPE;
        AlphaNumeric exportTimestamp = new AlphaNumeric(26, "");
        this.addChild(exportTimestamp); // EXPORT-TIMESTAMP;
        this.addChild(new TimestampParts(exportTimestamp)); // EXPORT-TIMESTAMP-R (redefines EXPORT-TIMESTAMP);
        this.addChild(new NumericComp(9)); // EXPORT-SEQUENCE-NUM;
        this.addChild(new AlphaNumeric(4, "")); // EXPORT-BRANCH-ID;
        this.addChild(new AlphaNumeric(5, "")); // EXPORT-REGION-CODE;
        AlphaNumeric exportRecordData = new AlphaNumeric(460, "");
        this.addChild(exportRecordData); // EXPORT-RECORD-DATA;
        this.addChild(new CustomerData(exportRecordData)); // EXPORT-CUSTOMER-DATA (redefines EXPORT-RECORD-DATA);
        this.addChild(new AccountData(exportRecordData)); // EXPORT-ACCOUNT-DATA (redefines EXPORT-RECORD-DATA);
        this.addChild(new TransactionData(exportRecordData)); // EXPORT-TRANSACTION-DATA (redefines EXPORT-RECORD-DATA);
        this.addChild(new CardCrossReferenceData(exportRecordData)); // EXPORT-CARD-XREF-DATA (redefines EXPORT-RECORD-DATA);
        this.addChild(new CardData(exportRecordData)); // EXPORT-CARD-DATA (redefines EXPORT-RECORD-DATA);
    }

    public AlphaNumeric kindCode() {
        return (AlphaNumeric) getChildAt(0);
    }

    public AlphaNumeric timestamp() {
        return (AlphaNumeric) getChildAt(1);
    }

    public TimestampParts timestampParts() {
        return (TimestampParts) getChildAt(2);
    }

    public NumericComp sequenceNumber() {
        return (NumericComp) getChildAt(3);
    }

    public AlphaNumeric branchId() {
        return (AlphaNumeric) getChildAt(4);
    }

    public AlphaNumeric regionCode() {
        return (AlphaNumeric) getChildAt(5);
    }

    public AlphaNumeric data() {
        return (AlphaNumeric) getChildAt(6);
    }

    public CustomerData customerData() {
        return (CustomerData) getChildAt(7);
    }

    public AccountData accountData() {
        return (AccountData) getChildAt(8);
    }

    public TransactionData transactionData() {
        return (TransactionData) getChildAt(9);
    }

    public CardCrossReferenceData cardCrossReferenceData() {
        return (CardCrossReferenceData) getChildAt(10);
    }

    public CardData cardData() {
        return (CardData) getChildAt(11);
    }

    public class TimestampParts extends DataGroup {
        public TimestampParts(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new AlphaNumeric(10, "")); // EXPORT-DATE;
            this.addChild(new AlphaNumeric(1, "")); // EXPORT-DATE-TIME-SEP;
            this.addChild(new AlphaNumeric(15, "")); // EXPORT-TIME;
        }

        public AlphaNumeric date() {
            return (AlphaNumeric) getChildAt(0);
        }

        public AlphaNumeric separator() {
            return (AlphaNumeric) getChildAt(1);
        }

        public AlphaNumeric time() {
            return (AlphaNumeric) getChildAt(2);
        }
    }

    public class CustomerData extends DataGroup {
        public CustomerData(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new NumericComp(9)); // EXP-CUST-ID;
            this.addChild(new AlphaNumeric(25, "")); // EXP-CUST-FIRST-NAME;
            this.addChild(new AlphaNumeric(25, "")); // EXP-CUST-MIDDLE-NAME;
            this.addChild(new AlphaNumeric(25, "")); // EXP-CUST-LAST-NAME;
            this.addChild(new Occurs<AddressLines>(3, new AddressLines())); // EXP-CUST-ADDR-LINES;
            this.addChild(new AlphaNumeric(2, "")); // EXP-CUST-ADDR-STATE-CD;
            this.addChild(new AlphaNumeric(3, "")); // EXP-CUST-ADDR-COUNTRY-CD;
            this.addChild(new AlphaNumeric(10, "")); // EXP-CUST-ADDR-ZIP;
            this.addChild(new Occurs<PhoneNumbers>(2, new PhoneNumbers())); // EXP-CUST-PHONE-NUMS;
            this.addChild(new Numeric(9)); // EXP-CUST-SSN;
            this.addChild(new AlphaNumeric(20, "")); // EXP-CUST-GOVT-ISSUED-ID;
            this.addChild(new AlphaNumeric(10, "")); // EXP-CUST-DOB-YYYY-MM-DD;
            this.addChild(new AlphaNumeric(10, "")); // EXP-CUST-EFT-ACCOUNT-ID;
            this.addChild(new AlphaNumeric(1, "")); // EXP-CUST-PRI-CARD-HOLDER-IND;
            this.addChild(new NumericComp3(3)); // EXP-CUST-FICO-CREDIT-SCORE;
            this.addChild(new AlphaNumeric(134, "", null, true)); // ExportCustomerDataFiller15;
        }

        public NumericComp customerNumber() {
            return (NumericComp) getChildAt(0);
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

        public Occurs<AddressLines> addressLines() {
            return (Occurs<AddressLines>) getChildAt(4);
        }

        public AlphaNumeric stateCode() {
            return (AlphaNumeric) getChildAt(5);
        }

        public AlphaNumeric countryCode() {
            return (AlphaNumeric) getChildAt(6);
        }

        public AlphaNumeric zipCode() {
            return (AlphaNumeric) getChildAt(7);
        }

        public Occurs<PhoneNumbers> phoneNumbers() {
            return (Occurs<PhoneNumbers>) getChildAt(8);
        }

        public Numeric socialSecurityNumber() {
            return (Numeric) getChildAt(9);
        }

        public AlphaNumeric governmentIssuedId() {
            return (AlphaNumeric) getChildAt(10);
        }

        public AlphaNumeric dateOfBirth() {
            return (AlphaNumeric) getChildAt(11);
        }

        public AlphaNumeric eftAccountId() {
            return (AlphaNumeric) getChildAt(12);
        }

        public AlphaNumeric primaryCardHolderIndicator() {
            return (AlphaNumeric) getChildAt(13);
        }

        public NumericComp3 ficoCreditScore() {
            return (NumericComp3) getChildAt(14);
        }

        public class AddressLines extends DataGroup {
            public AddressLines() {
                super(null, false);
                this.addChild(new AlphaNumeric(50, "")); // EXP-CUST-ADDR-LINE;
            }

            public AlphaNumeric addressLine() {
                return (AlphaNumeric) getChildAt(0);
            }
        }

        public class PhoneNumbers extends DataGroup {
            public PhoneNumbers() {
                super(null, false);
                this.addChild(new AlphaNumeric(15, "")); // EXP-CUST-PHONE-NUM;
            }

            public AlphaNumeric phoneNumber() {
                return (AlphaNumeric) getChildAt(0);
            }
        }
    }

    public class AccountData extends DataGroup {
        public AccountData(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new Numeric(11)); // EXP-ACCT-ID;
            this.addChild(new AlphaNumeric(1, "")); // EXP-ACCT-ACTIVE-STATUS;
            this.addChild(new NumericDecimalComp3(10, 2, true)); // EXP-ACCT-CURR-BAL;
            this.addChild(new NumericDecimal(10, 2, true)); // EXP-ACCT-CREDIT-LIMIT;
            this.addChild(new NumericDecimalComp3(10, 2, true)); // EXP-ACCT-CASH-CREDIT-LIMIT;
            this.addChild(new AlphaNumeric(10, "")); // EXP-ACCT-OPEN-DATE;
            this.addChild(new AlphaNumeric(10, "")); // EXP-ACCT-EXPIRAION-DATE;
            this.addChild(new AlphaNumeric(10, "")); // EXP-ACCT-REISSUE-DATE;
            this.addChild(new NumericDecimal(10, 2, true)); // EXP-ACCT-CURR-CYC-CREDIT;
            this.addChild(new NumericDecimalComp(10, 2, true)); // EXP-ACCT-CURR-CYC-DEBIT;
            this.addChild(new AlphaNumeric(10, "")); // EXP-ACCT-ADDR-ZIP;
            this.addChild(new AlphaNumeric(10, "")); // EXP-ACCT-GROUP-ID;
            this.addChild(new AlphaNumeric(352, "", null, true)); // ExportAccountDataFiller12;
        }

        public Numeric accountNumber() {
            return (Numeric) getChildAt(0);
        }

        public AlphaNumeric activeStatus() {
            return (AlphaNumeric) getChildAt(1);
        }

        public NumericDecimalComp3 currentBalance() {
            return (NumericDecimalComp3) getChildAt(2);
        }

        public NumericDecimal creditLimit() {
            return (NumericDecimal) getChildAt(3);
        }

        public NumericDecimalComp3 cashCreditLimit() {
            return (NumericDecimalComp3) getChildAt(4);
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

        public NumericDecimalComp cycleDebit() {
            return (NumericDecimalComp) getChildAt(9);
        }

        public AlphaNumeric zipCode() {
            return (AlphaNumeric) getChildAt(10);
        }

        public AlphaNumeric disclosureGroup() {
            return (AlphaNumeric) getChildAt(11);
        }
    }

    public class TransactionData extends DataGroup {
        public TransactionData(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new AlphaNumeric(16, "")); // EXP-TRAN-ID;
            this.addChild(new AlphaNumeric(2, "")); // EXP-TRAN-TYPE-CD;
            this.addChild(new Numeric(4)); // EXP-TRAN-CAT-CD;
            this.addChild(new AlphaNumeric(10, "")); // EXP-TRAN-SOURCE;
            this.addChild(new AlphaNumeric(100, "")); // EXP-TRAN-DESC;
            this.addChild(new NumericDecimalComp3(9, 2, true)); // EXP-TRAN-AMT;
            this.addChild(new NumericComp(9)); // EXP-TRAN-MERCHANT-ID;
            this.addChild(new AlphaNumeric(50, "")); // EXP-TRAN-MERCHANT-NAME;
            this.addChild(new AlphaNumeric(50, "")); // EXP-TRAN-MERCHANT-CITY;
            this.addChild(new AlphaNumeric(10, "")); // EXP-TRAN-MERCHANT-ZIP;
            this.addChild(new AlphaNumeric(16, "")); // EXP-TRAN-CARD-NUM;
            this.addChild(new AlphaNumeric(26, "")); // EXP-TRAN-ORIG-TS;
            this.addChild(new AlphaNumeric(26, "")); // EXP-TRAN-PROC-TS;
            this.addChild(new AlphaNumeric(140, "", null, true)); // ExportTransactionDataFiller13;
        }

        public AlphaNumeric id() {
            return (AlphaNumeric) getChildAt(0);
        }

        public AlphaNumeric typeCode() {
            return (AlphaNumeric) getChildAt(1);
        }

        public Numeric categoryCode() {
            return (Numeric) getChildAt(2);
        }

        public AlphaNumeric source() {
            return (AlphaNumeric) getChildAt(3);
        }

        public AlphaNumeric description() {
            return (AlphaNumeric) getChildAt(4);
        }

        public NumericDecimalComp3 amount() {
            return (NumericDecimalComp3) getChildAt(5);
        }

        public NumericComp merchantId() {
            return (NumericComp) getChildAt(6);
        }

        public AlphaNumeric merchantName() {
            return (AlphaNumeric) getChildAt(7);
        }

        public AlphaNumeric merchantCity() {
            return (AlphaNumeric) getChildAt(8);
        }

        public AlphaNumeric merchantZip() {
            return (AlphaNumeric) getChildAt(9);
        }

        public AlphaNumeric cardNumber() {
            return (AlphaNumeric) getChildAt(10);
        }

        public AlphaNumeric originTimestamp() {
            return (AlphaNumeric) getChildAt(11);
        }

        public AlphaNumeric processingTimestamp() {
            return (AlphaNumeric) getChildAt(12);
        }
    }

    public class CardCrossReferenceData extends DataGroup {
        public CardCrossReferenceData(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new AlphaNumeric(16, "")); // EXP-XREF-CARD-NUM;
            this.addChild(new Numeric(9)); // EXP-XREF-CUST-ID;
            this.addChild(new NumericComp(11)); // EXP-XREF-ACCT-ID;
            this.addChild(new AlphaNumeric(427, "", null, true)); // ExportCardXrefDataFiller3;
        }

        public AlphaNumeric cardNumber() {
            return (AlphaNumeric) getChildAt(0);
        }

        public Numeric customerNumber() {
            return (Numeric) getChildAt(1);
        }

        public NumericComp accountNumber() {
            return (NumericComp) getChildAt(2);
        }
    }

    public class CardData extends DataGroup {
        public CardData(AlphaNumeric redefined) {
            super(redefined, false);
            this.addChild(new AlphaNumeric(16, "")); // EXP-CARD-NUM;
            this.addChild(new NumericComp(11)); // EXP-CARD-ACCT-ID;
            this.addChild(new NumericComp(3)); // EXP-CARD-CVV-CD;
            this.addChild(new AlphaNumeric(50, "")); // EXP-CARD-EMBOSSED-NAME;
            this.addChild(new AlphaNumeric(10, "")); // EXP-CARD-EXPIRAION-DATE;
            this.addChild(new AlphaNumeric(1, "")); // EXP-CARD-ACTIVE-STATUS;
            this.addChild(new AlphaNumeric(373, "", null, true)); // ExportCardDataFiller6;
        }

        public AlphaNumeric cardNumber() {
            return (AlphaNumeric) getChildAt(0);
        }

        public NumericComp accountNumber() {
            return (NumericComp) getChildAt(1);
        }

        public NumericComp verificationCode() {
            return (NumericComp) getChildAt(2);
        }

        public AlphaNumeric embossedName() {
            return (AlphaNumeric) getChildAt(3);
        }

        public AlphaNumeric expirationDate() {
            return (AlphaNumeric) getChildAt(4);
        }

        public AlphaNumeric activeStatus() {
            return (AlphaNumeric) getChildAt(5);
        }
    }
}
