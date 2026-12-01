package carddemo.web.records;

/**
 * The link from a card to its customer and account.
 * A record of the CCXREF file, 50 bytes; it follows the record layout CVACT03Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Every field is
 * kept as the characters stored, at its full length, so a record that is read and written back
 * is unchanged byte for byte, the unused bytes at its end included.
 */
public final class CardCrossReferenceRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 50;

    private String cardNumber = RecordCodec.text("", 16);
    private String customerId = RecordCodec.digits("", 9);
    private String accountId = RecordCodec.digits("", 11);
    private String unusedEnd = RecordCodec.text("", 14);

    /** Reads a record as the file holds it. */
    public static CardCrossReferenceRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        CardCrossReferenceRecord r = new CardCrossReferenceRecord();
        r.cardNumber = in.text(16);
        r.customerId = in.text(9);
        r.accountId = in.text(11);
        r.unusedEnd = in.text(14);
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        return RecordCodec.writer(LENGTH)
                .text(cardNumber, 16)
                .text(customerId, 9)
                .text(accountId, 11)
                .text(unusedEnd, 14)
                .bytes();
    }

    /** The card number, the key of the file. 16 characters. */
    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = RecordCodec.text(cardNumber, 16);
    }

    /** Nine digits, kept as characters. */
    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = RecordCodec.digits(customerId, 9);
    }

    /** The account number, by which the index CXACAIX finds a record. Eleven digits, kept as characters. */
    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = RecordCodec.digits(accountId, 11);
    }
}
