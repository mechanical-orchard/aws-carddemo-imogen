package carddemo.web.accountupdate;

import carddemo.web.records.AccountRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;

/**
 * The account and customer records the screen works with when nothing was read: either empty
 * (never filled in), or blank as the screen keeps a customer before one is found. The two differ
 * on the page and in what is saved, so each is spelled out. As in the original.
 */
final class EmptyRecords {

    private EmptyRecords() {}

    /** An account record nothing was read into: its text fields are empty and its amounts count as zero. */
    static AccountRecord emptyAccount() {
        AccountRecord account = new AccountRecord();
        account.setId(RecordCodec.neverFilled(11));
        account.setActiveStatus(RecordCodec.neverFilled(1));
        account.setOpenDate(new StoredDate(RecordCodec.neverFilled(10)));
        account.setExpirationDate(new StoredDate(RecordCodec.neverFilled(10)));
        account.setReissueDate(new StoredDate(RecordCodec.neverFilled(10)));
        account.setGroupId(RecordCodec.neverFilled(10));
        return account;
    }

    /** A customer record nothing was read into: every field is empty. */
    static CustomerRecord emptyCustomer() {
        CustomerRecord customer = new CustomerRecord();
        customer.setId(RecordCodec.neverFilled(9));
        customer.setFirstName(RecordCodec.neverFilled(25));
        customer.setMiddleName(RecordCodec.neverFilled(25));
        customer.setLastName(RecordCodec.neverFilled(25));
        customer.setAddressLine1(RecordCodec.neverFilled(50));
        customer.setAddressLine2(RecordCodec.neverFilled(50));
        customer.setAddressLine3(RecordCodec.neverFilled(50));
        customer.setAddressStateCode(RecordCodec.neverFilled(2));
        customer.setAddressCountryCode(RecordCodec.neverFilled(3));
        customer.setAddressZip(RecordCodec.neverFilled(10));
        customer.setPhoneNumber1(RecordCodec.neverFilled(15));
        customer.setPhoneNumber2(RecordCodec.neverFilled(15));
        customer.setSsn(RecordCodec.neverFilled(9));
        customer.setGovernmentIssuedId(RecordCodec.neverFilled(20));
        customer.setDateOfBirth(new StoredDate(RecordCodec.neverFilled(10)));
        customer.setEftAccountId(RecordCodec.neverFilled(10));
        customer.setPrimaryCardHolderIndicator(RecordCodec.neverFilled(1));
        customer.setFicoCreditScore(RecordCodec.neverFilled(3));
        return customer;
    }

    /**
     * A customer record of spaces in every field, the customer number, the social security
     * number and the credit score included: what the screen keeps as "the customer fetched"
     * until one is read.
     */
    static CustomerRecord blankCustomer() {
        CustomerRecord customer = new CustomerRecord();
        customer.setId(RecordCodec.text("", 9));
        customer.setSsn(RecordCodec.text("", 9));
        customer.setFicoCreditScore(RecordCodec.text("", 3));
        return customer;
    }
}
