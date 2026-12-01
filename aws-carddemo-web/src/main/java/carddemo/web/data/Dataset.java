package carddemo.web.data;

import java.util.Locale;

/**
 * The record files of the application. Each stands for one of the original's VSAM files, which
 * keep fixed-length records in the order of their keys, and is kept in one SQLite file named
 * after it in the data directory. The constants are the original's file names.
 */
public enum Dataset {
    /** Users. */
    USRSEC(80, 8, "AWS.M2.CARDDEMO.USRSEC.PS"),
    /** Accounts. */
    ACCTDAT(300, 11, "AWS.M2.CARDDEMO.ACCTDATA.PS"),
    /** Cards. */
    CARDDAT(150, 16, "AWS.M2.CARDDEMO.CARDDATA.PS"),
    /** Which account and customer each card belongs to. */
    CCXREF(50, 16, "AWS.M2.CARDDEMO.CARDXREF.PS"),
    /** Customers. */
    CUSTDAT(500, 9, "AWS.M2.CARDDEMO.CUSTDATA.PS"),
    /** Transactions. */
    TRANSACT(350, 16, "AWS.M2.CARDDEMO.DALYTRAN.PS");

    private final int recordLength;
    private final int keyLength;
    private final String sampleFile;

    Dataset(int recordLength, int keyLength, String sampleFile) {
        this.recordLength = recordLength;
        this.keyLength = keyLength;
        this.sampleFile = sampleFile;
    }

    /** The length of every record in bytes. */
    public int recordLength() {
        return recordLength;
    }

    /** The length of the key, which starts at the first byte of the record. */
    public int keyLength() {
        return keyLength;
    }

    /** The file of AWS's sample data that this file is loaded from. */
    String sampleFile() {
        return sampleFile;
    }

    /** The name of the SQLite file in the data directory. */
    String fileName() {
        return name().toLowerCase(Locale.ROOT) + ".sqlite";
    }
}
