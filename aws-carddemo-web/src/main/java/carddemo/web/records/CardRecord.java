package carddemo.web.records;

/**
 * One credit card and the account it belongs to.
 * A record of the CARDDAT file, 150 bytes; it follows the record layout CVACT02Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Every field is
 * kept as the characters stored, at its full length, so a record that is read and written back
 * is unchanged byte for byte, the unused bytes at its end included.
 */
public final class CardRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 150;

    private String number = RecordCodec.text("", 16);
    private String accountId = RecordCodec.digits("", 11);
    private String cvvCode = RecordCodec.digits("", 3);
    private String embossedName = RecordCodec.text("", 50);
    private StoredDate expirationDate = new StoredDate("");
    private String activeStatus = RecordCodec.text("", 1);
    private String unusedEnd = RecordCodec.text("", 59);

    /** Reads a record as the file holds it. */
    public static CardRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        CardRecord r = new CardRecord();
        r.number = in.text(16);
        r.accountId = in.text(11);
        r.cvvCode = in.text(3);
        r.embossedName = in.text(50);
        r.expirationDate = new StoredDate(in.text(10));
        r.activeStatus = in.text(1);
        r.unusedEnd = in.text(59);
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        return RecordCodec.writer(LENGTH)
                .text(number, 16)
                .text(accountId, 11)
                .text(cvvCode, 3)
                .text(embossedName, 50)
                .text(expirationDate.text(), 10)
                .text(activeStatus, 1)
                .text(unusedEnd, 59)
                .bytes();
    }

    /** The card number, the key of the file. 16 characters. */
    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = RecordCodec.text(number, 16);
    }

    /** The account number, by which the index CARDAIX finds a record. Eleven digits, kept as characters. */
    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = RecordCodec.digits(accountId, 11);
    }

    /** Three digits, kept as characters. */
    public String getCvvCode() {
        return cvvCode;
    }

    public void setCvvCode(String cvvCode) {
        this.cvvCode = RecordCodec.digits(cvvCode, 3);
    }

    /** 50 characters. */
    public String getEmbossedName() {
        return embossedName;
    }

    public void setEmbossedName(String embossedName) {
        this.embossedName = RecordCodec.text(embossedName, 50);
    }

    /** Ten characters. */
    public StoredDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(StoredDate expirationDate) {
        this.expirationDate = expirationDate == null ? new StoredDate("") : expirationDate;
    }

    /** One character. */
    public String getActiveStatus() {
        return activeStatus;
    }

    public void setActiveStatus(String activeStatus) {
        this.activeStatus = RecordCodec.text(activeStatus, 1);
    }
}
