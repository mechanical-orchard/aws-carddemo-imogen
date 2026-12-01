package carddemo.statements;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;
import com.mechanicalorchard.codegen.workingstorage.Numeric;
import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;

/**
 * The fixed-width layout of a transaction in the work file of transactions by card: the card
 * number and transaction id that key it, then the rest of the day's transaction record. It is the
 * layout behind {@link CardTransaction}; its accessors follow the record's definition.
 */
class CardTransactionLayout extends DataGroup {
    public CardTransactionLayout() {
        this(EncodingMode.EBCDIC);
    }

    public CardTransactionLayout(EncodingMode encodingMode) {
        super(null, false, encodingMode);
        this.addChild(new Key()); // TRNX-KEY;
        this.addChild(new Details()); // TRNX-REST;
    }

    public Key key() {
        return (Key) getChildAt(0);
    }

    public Details details() {
        return (Details) getChildAt(1);
    }

    public class Key extends DataGroup {
        public Key() {
            super(null, false);
            this.addChild(new AlphaNumeric(16, "")); // TRNX-CARD-NUM;
            this.addChild(new AlphaNumeric(16, "")); // TRNX-ID;
        }

        public AlphaNumeric cardNumber() {
            return (AlphaNumeric) getChildAt(0);
        }

        public AlphaNumeric id() {
            return (AlphaNumeric) getChildAt(1);
        }
    }

    public class Details extends DataGroup {
        public Details() {
            super(null, false);
            this.addChild(new AlphaNumeric(2, "")); // TRNX-TYPE-CD;
            this.addChild(new Numeric(4)); // TRNX-CAT-CD;
            this.addChild(new AlphaNumeric(10, "")); // TRNX-SOURCE;
            this.addChild(new AlphaNumeric(100, "")); // TRNX-DESC;
            this.addChild(new NumericDecimal(9, 2, true)); // TRNX-AMT;
            this.addChild(new Numeric(9)); // TRNX-MERCHANT-ID;
            this.addChild(new AlphaNumeric(50, "")); // TRNX-MERCHANT-NAME;
            this.addChild(new AlphaNumeric(50, "")); // TRNX-MERCHANT-CITY;
            this.addChild(new AlphaNumeric(10, "")); // TRNX-MERCHANT-ZIP;
            this.addChild(new AlphaNumeric(26, "")); // TRNX-ORIG-TS;
            this.addChild(new AlphaNumeric(26, "")); // TRNX-PROC-TS;
            this.addChild(new AlphaNumeric(20, "", null, true)); // TrnxRestFiller11;
        }

        public AlphaNumeric typeCode() {
            return (AlphaNumeric) getChildAt(0);
        }

        public Numeric categoryCode() {
            return (Numeric) getChildAt(1);
        }

        public AlphaNumeric source() {
            return (AlphaNumeric) getChildAt(2);
        }

        public AlphaNumeric description() {
            return (AlphaNumeric) getChildAt(3);
        }

        public NumericDecimal amount() {
            return (NumericDecimal) getChildAt(4);
        }

        public Numeric merchantId() {
            return (Numeric) getChildAt(5);
        }

        public AlphaNumeric merchantName() {
            return (AlphaNumeric) getChildAt(6);
        }

        public AlphaNumeric merchantCity() {
            return (AlphaNumeric) getChildAt(7);
        }

        public AlphaNumeric merchantZip() {
            return (AlphaNumeric) getChildAt(8);
        }

        public AlphaNumeric originTimestamp() {
            return (AlphaNumeric) getChildAt(9);
        }

        public AlphaNumeric processingTimestamp() {
            return (AlphaNumeric) getChildAt(10);
        }
    }
}
