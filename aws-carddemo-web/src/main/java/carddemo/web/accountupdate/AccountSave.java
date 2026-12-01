package carddemo.web.accountupdate;

import carddemo.web.data.AccountRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.data.FileResult;
import carddemo.web.data.ReadResult;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;

/**
 * Saves a confirmed change as one unit of work: both records are read for update, compared with
 * what the screen read earlier, and rewritten, the account first. If the customer cannot be
 * rewritten, the rewrite of the account is rolled back.
 */
final class AccountSave {

    /** How a save ended. */
    enum Outcome {
        SAVED,
        ACCOUNT_NOT_LOCKED,
        CUSTOMER_NOT_LOCKED,
        /** A record no longer holds what the screen read; nothing was written. */
        CHANGED_BY_SOMEONE_ELSE,
        /** Both records were read for update and a rewrite failed; nothing stays written. */
        NOT_WRITTEN
    }

    private final DataFiles files;
    private final AccountRepository accounts;
    private final CustomerRepository customers;

    AccountSave(DataFiles files, AccountRepository accounts, CustomerRepository customers) {
        this.files = files;
        this.accounts = accounts;
        this.customers = customers;
    }

    /**
     * @param accountNumber the account number on the page
     * @param customerNumber the customer the account's card cross-reference named
     * @param fetched the two records as the screen read them
     * @param input what came back from the page, every field of which is written, changed or not
     */
    Outcome save(String accountNumber, String customerNumber, FetchedDetails fetched, PageInput input,
            AccountUpdateForm form) {
        return files.unitOfWork(unit -> {
            ReadResult<AccountRecord> account = accounts.readForUpdate(accountNumber);
            if (!account.result().isNormal()) {
                return Outcome.ACCOUNT_NOT_LOCKED;
            }
            ReadResult<CustomerRecord> customer = customers.readForUpdate(RecordCodec.digits(customerNumber, 9));
            if (!customer.result().isNormal()) {
                return Outcome.CUSTOMER_NOT_LOCKED;
            }
            if (!fetched.isStillOnFile(account.record(), customer.record())) {
                return Outcome.CHANGED_BY_SOMEONE_ELSE;
            }
            FileResult accountRewrite = accounts.rewrite(changed(account.record(), input, form));
            if (!accountRewrite.isNormal()) {
                return Outcome.NOT_WRITTEN;
            }
            FileResult customerRewrite = customers.rewrite(changed(customer.record(), input, form));
            if (!customerRewrite.isNormal()) {
                unit.rollback();
                return Outcome.NOT_WRITTEN;
            }
            return Outcome.SAVED;
        });
    }

    /**
     * The account record as it is written: every field of the screen, changed or not. The group
     * is written where the record keeps a zip code, and the group's own place and the rest of
     * the record stay as they were read. The original writes the group there; see
     * docs/programs/COACTUPC/README.md.
     */
    private static AccountRecord changed(AccountRecord read, PageInput input, AccountUpdateForm form) {
        read.setId(input.of(form.accountNumber));
        read.setActiveStatus(input.of(form.activeStatus));
        read.setCurrentBalance(input.amount(form.currentBalance).orElse(null));
        read.setCreditLimit(input.amount(form.creditLimit).orElse(null));
        read.setCashCreditLimit(input.amount(form.cashCreditLimit).orElse(null));
        read.setOpenDate(input.stored(form.openDate));
        read.setExpirationDate(input.stored(form.expiryDate));
        read.setReissueDate(input.stored(form.reissueDate));
        read.setCurrentCycleCredit(input.amount(form.currentCycleCredit).orElse(null));
        read.setCurrentCycleDebit(input.amount(form.currentCycleDebit).orElse(null));
        read.setAddressZip(input.of(form.groupId));
        return read;
    }

    /**
     * The customer record as it is written: every field of the screen, changed or not. A field
     * that came back empty (never filled in) is written empty. The unused end of the record
     * stays as it was read.
     */
    private static CustomerRecord changed(CustomerRecord read, PageInput input, AccountUpdateForm form) {
        read.setId(input.of(form.customerNumber));
        read.setFirstName(input.of(form.firstName));
        read.setMiddleName(input.of(form.middleName));
        read.setLastName(input.of(form.lastName));
        read.setAddressLine1(input.of(form.addressLine1));
        read.setAddressLine2(input.of(form.addressLine2));
        read.setAddressLine3(input.of(form.city));
        read.setAddressStateCode(input.of(form.state));
        read.setAddressCountryCode(input.of(form.country));
        read.setAddressZip(input.zip());
        read.setPhoneNumber1(input.stored(form.phone1));
        read.setPhoneNumber2(input.stored(form.phone2));
        read.setSsn(input.socialSecurityNumber());
        read.setGovernmentIssuedId(input.of(form.governmentId));
        read.setDateOfBirth(input.stored(form.dateOfBirth));
        read.setEftAccountId(input.of(form.eftAccountId));
        read.setPrimaryCardHolderIndicator(input.of(form.primaryCardHolder));
        read.setFicoCreditScore(input.of(form.ficoScore));
        return read;
    }
}
