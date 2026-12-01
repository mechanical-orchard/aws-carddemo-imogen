package carddemo.web.records;

import java.math.BigDecimal;

/**
 * One card transaction: type, amount, merchant and the two timestamps.
 * A record of the TRANSACT file, 350 bytes; it follows the record layout CVTRA05Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Character fields
 * and unsigned numeric fields are kept as the characters stored, at their full length. The
 * amount is always written in the sign form of {@link RecordCodec}.
 */
public final class TransactionRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 350;

    private String id = RecordCodec.text("", 16);
    private String typeCode = RecordCodec.text("", 2);
    private String categoryCode = RecordCodec.digits("", 4);
    private String source = RecordCodec.text("", 10);
    private String description = RecordCodec.text("", 100);
    private BigDecimal amount = BigDecimal.ZERO.setScale(2);
    private String merchantId = RecordCodec.digits("", 9);
    private String merchantName = RecordCodec.text("", 50);
    private String merchantCity = RecordCodec.text("", 50);
    private String merchantZip = RecordCodec.text("", 10);
    private String cardNumber = RecordCodec.text("", 16);
    private String originTimestamp = RecordCodec.text("", 26);
    private String processingTimestamp = RecordCodec.text("", 26);
    private String unusedEnd = RecordCodec.text("", 20);

    /** Reads a record as the file holds it. */
    public static TransactionRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        TransactionRecord r = new TransactionRecord();
        r.id = in.text(16);
        r.typeCode = in.text(2);
        r.categoryCode = in.text(4);
        r.source = in.text(10);
        r.description = in.text(100);
        r.amount = in.signed(11, 2);
        r.merchantId = in.text(9);
        r.merchantName = in.text(50);
        r.merchantCity = in.text(50);
        r.merchantZip = in.text(10);
        r.cardNumber = in.text(16);
        r.originTimestamp = in.text(26);
        r.processingTimestamp = in.text(26);
        r.unusedEnd = in.text(20);
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        return RecordCodec.writer(LENGTH)
                .text(id, 16)
                .text(typeCode, 2)
                .text(categoryCode, 4)
                .text(source, 10)
                .text(description, 100)
                .signed(amount, 11, 2)
                .text(merchantId, 9)
                .text(merchantName, 50)
                .text(merchantCity, 50)
                .text(merchantZip, 10)
                .text(cardNumber, 16)
                .text(originTimestamp, 26)
                .text(processingTimestamp, 26)
                .text(unusedEnd, 20)
                .bytes();
    }

    /** The transaction id, the key of the file. 16 characters. */
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = RecordCodec.text(id, 16);
    }

    /** Two characters. */
    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = RecordCodec.text(typeCode, 2);
    }

    /** Four digits, kept as characters. */
    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = RecordCodec.digits(categoryCode, 4);
    }

    /** Ten characters. */
    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = RecordCodec.text(source, 10);
    }

    /** 100 characters. */
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = RecordCodec.text(description, 100);
    }

    /** Signed, nine digits and two decimals. */
    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    /** Nine digits, kept as characters. */
    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = RecordCodec.digits(merchantId, 9);
    }

    /** 50 characters. */
    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = RecordCodec.text(merchantName, 50);
    }

    /** 50 characters. */
    public String getMerchantCity() {
        return merchantCity;
    }

    public void setMerchantCity(String merchantCity) {
        this.merchantCity = RecordCodec.text(merchantCity, 50);
    }

    /** Ten characters. */
    public String getMerchantZip() {
        return merchantZip;
    }

    public void setMerchantZip(String merchantZip) {
        this.merchantZip = RecordCodec.text(merchantZip, 10);
    }

    /** 16 characters. */
    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = RecordCodec.text(cardNumber, 16);
    }

    /** The 26 characters stored, normally {@code YYYY-MM-DD HH:MM:SS.ffffff}. */
    public String getOriginTimestamp() {
        return originTimestamp;
    }

    public void setOriginTimestamp(String originTimestamp) {
        this.originTimestamp = RecordCodec.text(originTimestamp, 26);
    }

    /** The 26 characters stored, normally {@code YYYY-MM-DD HH:MM:SS.ffffff}. */
    public String getProcessingTimestamp() {
        return processingTimestamp;
    }

    public void setProcessingTimestamp(String processingTimestamp) {
        this.processingTimestamp = RecordCodec.text(processingTimestamp, 26);
    }

    /**
     * Gives this record the 20 unused bytes at the end of another. A screen that reads a record
     * and then builds a new one in its place writes those bytes as it read them. The original
     * does this, and the screens are compared with it.
     */
    public void keepUnusedEndOf(TransactionRecord read) {
        this.unusedEnd = read.unusedEnd;
    }
}
