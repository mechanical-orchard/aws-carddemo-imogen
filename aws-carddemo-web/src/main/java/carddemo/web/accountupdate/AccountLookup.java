package carddemo.web.accountupdate;

import carddemo.web.data.AccountRepository;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.FetchedRecord;
import carddemo.web.data.ReadResult;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Message;
import java.util.Locale;
import java.util.Optional;

/**
 * Reads an account for the screen: the card cross-reference of the account first, which names
 * the customer, then the account, then that customer. Without a cross-reference nothing else is
 * read. The customer is read even when the account could not be, and whatever was read is kept;
 * a record that was not read stays empty (never filled in). As in the original.
 */
final class AccountLookup {

    /** The files as the file-error message names them. */
    private static final String CROSS_REFERENCE_BY_ACCOUNT = "CXACAIX";
    private static final String ACCOUNT_FILE = "ACCTDAT";
    private static final String CUSTOMER_FILE = "CUSTDAT";

    /**
     * What a lookup read.
     *
     * @param account the account to keep on the page: the record read, else an empty one
     * @param customer the customer to keep on the page, likewise
     * @param crossReference the cross-reference of the account, when one was read
     * @param customerFound true when the customer record was read
     * @param anAmountIsNotANumber true when an amount of the account read holds something that is not a number
     */
    record Found(FetchedRecord account, FetchedRecord customer, Optional<CardCrossReferenceRecord> crossReference,
            boolean customerFound, boolean anAmountIsNotANumber) {}

    private final CardCrossReferenceRepository crossReferences;
    private final AccountRepository accounts;
    private final CustomerRepository customers;

    AccountLookup(CardCrossReferenceRepository crossReferences, AccountRepository accounts,
            CustomerRepository customers) {
        this.crossReferences = crossReferences;
        this.accounts = accounts;
        this.customers = customers;
    }

    /**
     * Reads the three records and notes in the results what could not be read. A missing
     * cross-reference or account marks the account number as invalid; a missing customer does
     * not. A record that is not found only gets its message when none is set yet, while any
     * other file error replaces the message.
     */
    Found find(String accountNumber, CheckResults results) {
        ReadResult<CardCrossReferenceRecord> crossReference = readCrossReference(accountNumber, results);
        if (results.accountNumber() == Verdict.INVALID) {
            AccountRecord blank = new AccountRecord();
            blank.setId(accountNumber);
            return new Found(accounts.fetched(blank), customers.fetched(EmptyRecords.blankCustomer()),
                    Optional.empty(), false, false);
        }
        AccountRecord account = readAccount(accountNumber, results);
        CustomerRecord customer = readCustomer(crossReference.record().getCustomerId(), results);
        return new Found(accounts.fetched(account),
                customers.fetched(customer != null ? customer : EmptyRecords.emptyCustomer()),
                Optional.of(crossReference.record()), customer != null, !account.amountsAreNumbers());
    }

    /**
     * Reads the cross-reference by account number. An account with several cards has several,
     * and the file reports that as a duplicate key, which is treated as a file error like any
     * other.
     */
    private ReadResult<CardCrossReferenceRecord> readCrossReference(String accountNumber, CheckResults results) {
        ReadResult<CardCrossReferenceRecord> read = crossReferences.readByAccount(accountNumber);
        switch (read.status()) {
            case NORMAL -> { }
            case NOT_FOUND -> {
                results.accountNumber(Verdict.INVALID);
                results.reject("Account:", accountNumber, " not found in", " Cross ref file.  Resp:",
                        nineDigits(read.result().answerCode()), " Reas:", nineDigits(read.result().reasonCode()));
            }
            default -> {
                results.accountNumber(Verdict.INVALID);
                results.rejectReplacingMessage(Message.fileError("READ", CROSS_REFERENCE_BY_ACCOUNT, read.result()));
            }
        }
        return read;
    }

    /** The account read, or an empty record when it could not be. */
    private AccountRecord readAccount(String accountNumber, CheckResults results) {
        ReadResult<AccountRecord> read = accounts.read(accountNumber);
        switch (read.status()) {
            case NORMAL -> {
                return read.record();
            }
            case NOT_FOUND -> {
                results.accountNumber(Verdict.INVALID);
                results.reject("Account:", accountNumber, " not found in", " Acct Master file.Resp:",
                        nineDigits(read.result().answerCode()), " Reas:", nineDigits(read.result().reasonCode()));
            }
            default -> {
                results.accountNumber(Verdict.INVALID);
                results.rejectReplacingMessage(Message.fileError("READ", ACCOUNT_FILE, read.result()));
            }
        }
        return EmptyRecords.emptyAccount();
    }

    /** The customer read, or null when it could not be. */
    private CustomerRecord readCustomer(String customerNumberOfCrossReference, CheckResults results) {
        String customerNumber = RecordCodec.digits(customerNumberOfCrossReference, 9);
        ReadResult<CustomerRecord> read = customers.read(customerNumber);
        switch (read.status()) {
            case NORMAL -> {
                return read.record();
            }
            case NOT_FOUND -> results.reject("CustId:", customerNumber, " not found", " in customer master.Resp: ",
                    nineDigits(read.result().answerCode()), " REAS:", nineDigits(read.result().reasonCode()));
            default -> results.rejectReplacingMessage(Message.fileError("READ", CUSTOMER_FILE, read.result()));
        }
        return null;
    }

    /** One of the two codes a file request returns, as a message shows it: nine digits and a space. */
    private static String nineDigits(int code) {
        return String.format(Locale.ROOT, "%09d ", code);
    }
}
