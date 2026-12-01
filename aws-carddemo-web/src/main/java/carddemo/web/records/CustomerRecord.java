package carddemo.web.records;

/**
 * One customer: name, address, phone numbers and identification.
 * A record of the CUSTDAT file, 500 bytes; it follows the record layout CVCUS01Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Every field is
 * kept as the characters stored, at its full length, so a record that is read and written back
 * is unchanged byte for byte, the unused bytes at its end included.
 */
public final class CustomerRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 500;

    private String id = RecordCodec.digits("", 9);
    private String firstName = RecordCodec.text("", 25);
    private String middleName = RecordCodec.text("", 25);
    private String lastName = RecordCodec.text("", 25);
    private String addressLine1 = RecordCodec.text("", 50);
    private String addressLine2 = RecordCodec.text("", 50);
    private String addressLine3 = RecordCodec.text("", 50);
    private String addressStateCode = RecordCodec.text("", 2);
    private String addressCountryCode = RecordCodec.text("", 3);
    private String addressZip = RecordCodec.text("", 10);
    private String phoneNumber1 = RecordCodec.text("", 15);
    private String phoneNumber2 = RecordCodec.text("", 15);
    private String ssn = RecordCodec.digits("", 9);
    private String governmentIssuedId = RecordCodec.text("", 20);
    private StoredDate dateOfBirth = new StoredDate("");
    private String eftAccountId = RecordCodec.text("", 10);
    private String primaryCardHolderIndicator = RecordCodec.text("", 1);
    private String ficoCreditScore = RecordCodec.digits("", 3);
    private String unusedEnd = RecordCodec.text("", 168);

    /** Reads a record as the file holds it. */
    public static CustomerRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        CustomerRecord r = new CustomerRecord();
        r.id = in.text(9);
        r.firstName = in.text(25);
        r.middleName = in.text(25);
        r.lastName = in.text(25);
        r.addressLine1 = in.text(50);
        r.addressLine2 = in.text(50);
        r.addressLine3 = in.text(50);
        r.addressStateCode = in.text(2);
        r.addressCountryCode = in.text(3);
        r.addressZip = in.text(10);
        r.phoneNumber1 = in.text(15);
        r.phoneNumber2 = in.text(15);
        r.ssn = in.text(9);
        r.governmentIssuedId = in.text(20);
        r.dateOfBirth = new StoredDate(in.text(10));
        r.eftAccountId = in.text(10);
        r.primaryCardHolderIndicator = in.text(1);
        r.ficoCreditScore = in.text(3);
        r.unusedEnd = in.text(168);
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        return RecordCodec.writer(LENGTH)
                .text(id, 9)
                .text(firstName, 25)
                .text(middleName, 25)
                .text(lastName, 25)
                .text(addressLine1, 50)
                .text(addressLine2, 50)
                .text(addressLine3, 50)
                .text(addressStateCode, 2)
                .text(addressCountryCode, 3)
                .text(addressZip, 10)
                .text(phoneNumber1, 15)
                .text(phoneNumber2, 15)
                .text(ssn, 9)
                .text(governmentIssuedId, 20)
                .text(dateOfBirth.text(), 10)
                .text(eftAccountId, 10)
                .text(primaryCardHolderIndicator, 1)
                .text(ficoCreditScore, 3)
                .text(unusedEnd, 168)
                .bytes();
    }

    /** The customer number, the key of the file. Nine digits, kept as characters. */
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = RecordCodec.digits(id, 9);
    }

    /** 25 characters. */
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = RecordCodec.text(firstName, 25);
    }

    /** 25 characters. */
    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = RecordCodec.text(middleName, 25);
    }

    /** 25 characters. */
    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = RecordCodec.text(lastName, 25);
    }

    /** 50 characters. */
    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = RecordCodec.text(addressLine1, 50);
    }

    /** 50 characters. */
    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = RecordCodec.text(addressLine2, 50);
    }

    /** 50 characters. */
    public String getAddressLine3() {
        return addressLine3;
    }

    public void setAddressLine3(String addressLine3) {
        this.addressLine3 = RecordCodec.text(addressLine3, 50);
    }

    /** Two characters. */
    public String getAddressStateCode() {
        return addressStateCode;
    }

    public void setAddressStateCode(String addressStateCode) {
        this.addressStateCode = RecordCodec.text(addressStateCode, 2);
    }

    /** Three characters. */
    public String getAddressCountryCode() {
        return addressCountryCode;
    }

    public void setAddressCountryCode(String addressCountryCode) {
        this.addressCountryCode = RecordCodec.text(addressCountryCode, 3);
    }

    /** Ten characters. */
    public String getAddressZip() {
        return addressZip;
    }

    public void setAddressZip(String addressZip) {
        this.addressZip = RecordCodec.text(addressZip, 10);
    }

    /** 15 characters. */
    public String getPhoneNumber1() {
        return phoneNumber1;
    }

    public void setPhoneNumber1(String phoneNumber1) {
        this.phoneNumber1 = RecordCodec.text(phoneNumber1, 15);
    }

    /** 15 characters. */
    public String getPhoneNumber2() {
        return phoneNumber2;
    }

    public void setPhoneNumber2(String phoneNumber2) {
        this.phoneNumber2 = RecordCodec.text(phoneNumber2, 15);
    }

    /** Nine digits, kept as characters. */
    public String getSsn() {
        return ssn;
    }

    public void setSsn(String ssn) {
        this.ssn = RecordCodec.digits(ssn, 9);
    }

    /** 20 characters. */
    public String getGovernmentIssuedId() {
        return governmentIssuedId;
    }

    public void setGovernmentIssuedId(String governmentIssuedId) {
        this.governmentIssuedId = RecordCodec.text(governmentIssuedId, 20);
    }

    /** Ten characters. */
    public StoredDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(StoredDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth == null ? new StoredDate("") : dateOfBirth;
    }

    /** Ten characters. */
    public String getEftAccountId() {
        return eftAccountId;
    }

    public void setEftAccountId(String eftAccountId) {
        this.eftAccountId = RecordCodec.text(eftAccountId, 10);
    }

    /** One character. */
    public String getPrimaryCardHolderIndicator() {
        return primaryCardHolderIndicator;
    }

    public void setPrimaryCardHolderIndicator(String primaryCardHolderIndicator) {
        this.primaryCardHolderIndicator = RecordCodec.text(primaryCardHolderIndicator, 1);
    }

    /** Three digits, kept as characters. */
    public String getFicoCreditScore() {
        return ficoCreditScore;
    }

    public void setFicoCreditScore(String ficoCreditScore) {
        this.ficoCreditScore = RecordCodec.digits(ficoCreditScore, 3);
    }
}
