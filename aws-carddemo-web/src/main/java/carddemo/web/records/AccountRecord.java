package carddemo.web.records;

import java.math.BigDecimal;

/**
 * One account: status, balance, limits, dates and the current cycle totals.
 * A record of the ACCTDAT file, 300 bytes; it follows the record layout CVACT01Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Every field is
 * kept as the characters stored, at its full length, and so is each of the five signed amounts
 * until it is set. So a record that is read and written back is unchanged byte for byte wherever
 * nothing was set, the unused bytes at its end included. An amount that was set is written in
 * the sign form of {@link RecordCodec}, also when it was set to the value it had.
 */
public final class AccountRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 300;

    private String id = RecordCodec.digits("", 11);
    private String activeStatus = RecordCodec.text("", 1);
    private BigDecimal currentBalance = BigDecimal.ZERO.setScale(2);
    private String currentBalanceAsRead;
    private BigDecimal creditLimit = BigDecimal.ZERO.setScale(2);
    private String creditLimitAsRead;
    private BigDecimal cashCreditLimit = BigDecimal.ZERO.setScale(2);
    private String cashCreditLimitAsRead;
    private StoredDate openDate = new StoredDate("");
    private StoredDate expirationDate = new StoredDate("");
    private StoredDate reissueDate = new StoredDate("");
    private BigDecimal currentCycleCredit = BigDecimal.ZERO.setScale(2);
    private String currentCycleCreditAsRead;
    private BigDecimal currentCycleDebit = BigDecimal.ZERO.setScale(2);
    private String currentCycleDebitAsRead;
    private String addressZip = RecordCodec.text("", 10);
    private String groupId = RecordCodec.text("", 10);
    private String unusedEnd = RecordCodec.text("", 178);
    private boolean amountsAreNumbers = true;

    /** Reads a record as the file holds it. */
    public static AccountRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        AccountRecord r = new AccountRecord();
        r.id = in.text(11);
        r.activeStatus = in.text(1);
        r.currentBalance = in.signed(12, 2);
        r.currentBalanceAsRead = in.stored(12);
        r.creditLimit = in.signed(12, 2);
        r.creditLimitAsRead = in.stored(12);
        r.cashCreditLimit = in.signed(12, 2);
        r.cashCreditLimitAsRead = in.stored(12);
        r.openDate = new StoredDate(in.text(10));
        r.expirationDate = new StoredDate(in.text(10));
        r.reissueDate = new StoredDate(in.text(10));
        r.currentCycleCredit = in.signed(12, 2);
        r.currentCycleCreditAsRead = in.stored(12);
        r.currentCycleDebit = in.signed(12, 2);
        r.currentCycleDebitAsRead = in.stored(12);
        r.addressZip = in.text(10);
        r.groupId = in.text(10);
        r.unusedEnd = in.text(178);
        r.amountsAreNumbers = in.signedFieldsAreNumbers();
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        RecordCodec.Writer out = RecordCodec.writer(LENGTH).text(id, 11).text(activeStatus, 1);
        amount(out, currentBalance, currentBalanceAsRead);
        amount(out, creditLimit, creditLimitAsRead);
        amount(out, cashCreditLimit, cashCreditLimitAsRead);
        out.text(openDate.text(), 10).text(expirationDate.text(), 10).text(reissueDate.text(), 10);
        amount(out, currentCycleCredit, currentCycleCreditAsRead);
        amount(out, currentCycleDebit, currentCycleDebitAsRead);
        return out.text(addressZip, 10).text(groupId, 10).text(unusedEnd, 178).bytes();
    }

    /**
     * Writes one amount: the characters it was read as when it was not set since the record was
     * read, otherwise its value in the sign form of the codec.
     */
    private static void amount(RecordCodec.Writer out, BigDecimal value, String asRead) {
        if (asRead == null) {
            out.signed(value, 12, 2);
        } else {
            out.text(asRead, 12);
        }
    }

    /**
     * Whether each of the five amounts held a number in the record as it was read: the balance,
     * the two limits and the two cycle totals. A record that holds anything else in one of them
     * is still read, and the amount has a value, but the original ends abnormally when it tries
     * to show such an amount, and the screens are compared with it. True for a new record; what
     * is set afterwards does not change the answer.
     */
    public boolean amountsAreNumbers() {
        return amountsAreNumbers;
    }

    /** The account number, the key of the file. Eleven digits, kept as characters. */
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = RecordCodec.digits(id, 11);
    }

    /** One character. */
    public String getActiveStatus() {
        return activeStatus;
    }

    public void setActiveStatus(String activeStatus) {
        this.activeStatus = RecordCodec.text(activeStatus, 1);
    }

    /** Signed, ten digits and two decimals. */
    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }

    public void setCurrentBalance(BigDecimal currentBalance) {
        this.currentBalance = currentBalance;
        this.currentBalanceAsRead = null;
    }

    /** Signed, ten digits and two decimals. */
    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
        this.creditLimitAsRead = null;
    }

    /** Signed, ten digits and two decimals. */
    public BigDecimal getCashCreditLimit() {
        return cashCreditLimit;
    }

    public void setCashCreditLimit(BigDecimal cashCreditLimit) {
        this.cashCreditLimit = cashCreditLimit;
        this.cashCreditLimitAsRead = null;
    }

    /** Ten characters. */
    public StoredDate getOpenDate() {
        return openDate;
    }

    public void setOpenDate(StoredDate openDate) {
        this.openDate = openDate == null ? new StoredDate("") : openDate;
    }

    /** Ten characters. */
    public StoredDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(StoredDate expirationDate) {
        this.expirationDate = expirationDate == null ? new StoredDate("") : expirationDate;
    }

    /** Ten characters. */
    public StoredDate getReissueDate() {
        return reissueDate;
    }

    public void setReissueDate(StoredDate reissueDate) {
        this.reissueDate = reissueDate == null ? new StoredDate("") : reissueDate;
    }

    /** Signed, ten digits and two decimals. */
    public BigDecimal getCurrentCycleCredit() {
        return currentCycleCredit;
    }

    public void setCurrentCycleCredit(BigDecimal currentCycleCredit) {
        this.currentCycleCredit = currentCycleCredit;
        this.currentCycleCreditAsRead = null;
    }

    /** Signed, ten digits and two decimals. */
    public BigDecimal getCurrentCycleDebit() {
        return currentCycleDebit;
    }

    public void setCurrentCycleDebit(BigDecimal currentCycleDebit) {
        this.currentCycleDebit = currentCycleDebit;
        this.currentCycleDebitAsRead = null;
    }

    /** Ten characters. */
    public String getAddressZip() {
        return addressZip;
    }

    public void setAddressZip(String addressZip) {
        this.addressZip = RecordCodec.text(addressZip, 10);
    }

    /** Ten characters. */
    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = RecordCodec.text(groupId, 10);
    }
}
