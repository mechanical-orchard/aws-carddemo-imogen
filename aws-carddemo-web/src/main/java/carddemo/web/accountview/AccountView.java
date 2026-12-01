package carddemo.web.accountview;

import carddemo.web.data.AccountRepository;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.ReadResult;
import carddemo.web.fieldrules.AbendReport;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.navigation.Programs;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Shows an account and its customer for an account number the user types. Replaces program
 * COACTVWC (transaction CAVW). The screen reads the card cross-reference, the account and the
 * customer and writes nothing. It remembers no record between two key presses: every response is
 * built from the account number that comes back with the page and from the files as they are then.
 */
@Component
class AccountView {

    static final String PROGRAM = Programs.ACCOUNT_VIEW;

    /** The only text the information line ever shows. */
    private static final String PROMPT = "Enter or update id of account to display";

    private static final Message NO_INPUT_RECEIVED = Message.error("No input received");

    private static final Message NOT_AN_ACCOUNT_NUMBER =
            Message.error("Account Filter must  be a non-zero 11 digit number");

    /** The files as the file-error message names them. */
    private static final String CARD_CROSS_REFERENCE_BY_ACCOUNT_FILE = "CXACAIX";
    private static final String ACCOUNT_FILE = "ACCTDAT";
    private static final String CUSTOMER_FILE = "CUSTDAT";

    /** A message assembled from parts is cut at this length. */
    private static final int MESSAGE_LENGTH = 75;

    /** The outcome of checking the account number and reading its records. */
    private enum Verdict {
        /** None was typed; also the state before any check. */
        MISSING,
        VALID,
        /** Not an account number, or its cross-reference or account could not be read. */
        INVALID
    }

    /** The working values of one key press: nothing in it survives the request. */
    private static final class KeyPress {
        private Verdict check = Verdict.MISSING;
        private String typedAccountNumber = "";
        /** The message to show, or null for none. */
        private Message message;
        /** The account read, or null. */
        private AccountRecord account;
        /** The customer read, or null. */
        private CustomerRecord customer;
    }

    private final CardCrossReferenceRepository crossReferences;
    private final AccountRepository accounts;
    private final CustomerRepository customers;

    AccountView(CardCrossReferenceRepository crossReferences, AccountRepository accounts,
            CustomerRepository customers) {
        this.crossReferences = crossReferences;
        this.accounts = accounts;
        this.customers = customers;
    }

    /**
     * Shows the form on arrival from another screen, asking for an account number. No input is
     * read and no file is read, even when the hand-over carried an account number.
     */
    void showOnArrival(AccountViewForm form, ScreenPage page, AccountViewState state) {
        showPage(form, page, state, new KeyPress());
    }

    /**
     * Handles a key pressed on the screen: checks the account number typed, looks up a number
     * that passes, and shows the page again with what was found or with an error message.
     *
     * @return {@code ABNORMAL_END} when nothing was shown because the account read holds an amount
     *     that is not a number; the request then ends with {@link #abendReport()}
     */
    AccountViewResponse lookUpAccount(AccountViewForm form, ScreenPage page, AccountViewState state) {
        KeyPress keyPress = new KeyPress();
        AccountViewState checked = checkAccountNumber(form.accountNumber.typed(), keyPress, state);
        AccountViewState afterLookup =
                keyPress.check == Verdict.VALID ? readAccountAndCustomer(keyPress, checked) : checked;
        if (keyPress.account != null && !keyPress.account.amountsAreNumbers()) {
            return AccountViewResponse.ABNORMAL_END;
        }
        showPage(form, page, afterLookup, keyPress);
        return AccountViewResponse.PAGE_SHOWN;
    }

    /**
     * What the user is shown when a request ends abnormally (an abend). Only the name of this
     * program is in it, with neither a code nor a message.
     */
    static String abendReport() {
        return AbendReport.of(PROGRAM);
    }

    /**
     * Checks that the user typed an account number. A lone asterisk, spaces or nothing counts as
     * no number typed: the screen itself puts the asterisk in an empty field, and it comes back
     * with the next key. Anything else must be eleven digits that are not all zero.
     *
     * @return what the page carries, with the account number when it is valid and none otherwise
     */
    private static AccountViewState checkAccountNumber(String typed, KeyPress keyPress, AccountViewState state) {
        keyPress.typedAccountNumber = typed;
        if (typed.equals(RecordCodec.text("*", typed.length())) || Field.isBlank(typed)) {
            keyPress.check = Verdict.MISSING;
            keyPress.message = NO_INPUT_RECEIVED;
            return state.withAccountNumber("");
        }
        if (!Field.isNumeric(typed) || typed.chars().allMatch(c -> c == '0')) {
            keyPress.check = Verdict.INVALID;
            keyPress.message = NOT_AN_ACCOUNT_NUMBER;
            return state.withAccountNumber("");
        }
        keyPress.check = Verdict.VALID;
        return state.withAccountNumber(typed);
    }

    /**
     * Reads the account's card cross-reference, the account, and the customer the cross-reference
     * names, in this order. Without a cross-reference nothing else is read. The customer is read
     * even when the account could not be. As in the original.
     *
     * @return what the page carries, with the customer and the card of the cross-reference when one was read
     */
    private AccountViewState readAccountAndCustomer(KeyPress keyPress, AccountViewState state) {
        String accountNumber = state.carriedAccountNumber();

        ReadResult<CardCrossReferenceRecord> crossReference = readCardCrossReference(accountNumber, keyPress);
        if (keyPress.check == Verdict.INVALID) {
            return state;
        }
        AccountViewState found = state.withCrossReference(
                crossReference.record().getCustomerId(), crossReference.record().getCardNumber());
        readAccount(accountNumber, keyPress);
        readCustomer(found.carriedCustomerNumber(), keyPress);
        return found;
    }

    /**
     * Reads the cross-reference by account number. For an account with several cards the
     * file reports a duplicate key, which is shown as a file error like any other failure.
     */
    private ReadResult<CardCrossReferenceRecord> readCardCrossReference(String accountNumber, KeyPress keyPress) {
        ReadResult<CardCrossReferenceRecord> read = crossReferences.readByAccount(accountNumber);
        switch (read.status()) {
            case NORMAL -> { }
            case NOT_FOUND -> {
                keyPress.check = Verdict.INVALID;
                keyPress.message = cutToMessageLength("Account:", accountNumber, " not found in",
                        " Cross ref file.  Resp:", nineDigits(read.result().answerCode()),
                        " Reas:", nineDigits(read.result().reasonCode()));
            }
            default -> {
                keyPress.check = Verdict.INVALID;
                keyPress.message = Message.fileError("READ", CARD_CROSS_REFERENCE_BY_ACCOUNT_FILE, read.result());
            }
        }
        return read;
    }

    private void readAccount(String accountNumber, KeyPress keyPress) {
        ReadResult<AccountRecord> read = accounts.read(accountNumber);
        switch (read.status()) {
            case NORMAL -> keyPress.account = read.record();
            case NOT_FOUND -> {
                keyPress.check = Verdict.INVALID;
                keyPress.message = cutToMessageLength("Account:", accountNumber, " not found in",
                        " Acct Master file.Resp:", nineDigits(read.result().answerCode()),
                        " Reas:", nineDigits(read.result().reasonCode()));
            }
            default -> {
                keyPress.check = Verdict.INVALID;
                keyPress.message = Message.fileError("READ", ACCOUNT_FILE, read.result());
            }
        }
    }

    /**
     * When the customer is not found, the account number is not marked as an error and a message
     * set by the account read is kept; any other failure replaces that message.
     */
    private void readCustomer(String customerNumber, KeyPress keyPress) {
        ReadResult<CustomerRecord> read = customers.read(customerNumber);
        switch (read.status()) {
            case NORMAL -> keyPress.customer = read.record();
            case NOT_FOUND -> {
                if (keyPress.message == null) {
                    keyPress.message = cutToMessageLength("CustId:", customerNumber, " not found",
                            " in customer master.Resp: ", nineDigits(read.result().answerCode()),
                            " REAS:", nineDigits(read.result().reasonCode()));
                }
            }
            default -> keyPress.message = Message.fileError("READ", CUSTOMER_FILE, read.result());
        }
    }

    /** A file response code or reason code as the messages show it: nine digits and a space. */
    private static String nineDigits(int value) {
        return String.format(Locale.ROOT, "%09d ", value);
    }

    /** An error message made by joining the parts and cutting the result at the length of the message line. */
    private static Message cutToMessageLength(String... parts) {
        String text = String.join("", parts);
        return Message.error(text.length() > MESSAGE_LENGTH ? text.substring(0, MESSAGE_LENGTH) : text);
    }

    /**
     * Fills the page from what was typed and read with this key press, and records in the page
     * that it has now been shown.
     *
     * <p>The account number is shown as it was typed. The account fields are shown when the
     * account or the customer was read; when only the customer was read they show an empty
     * account. The customer fields are shown when the customer was read.
     *
     * <p>The cursor is in the account number. A rejected number is marked as an error. When none
     * was typed on this screen, the field shows an asterisk, also marked as an error; on arrival
     * from another screen the field stays empty and unmarked.
     */
    private static void showPage(AccountViewForm form, ScreenPage page, AccountViewState state, KeyPress keyPress) {
        if (keyPress.check != Verdict.MISSING) {
            form.accountNumber.show(keyPress.typedAccountNumber);
        }
        if (keyPress.account != null || keyPress.customer != null) {
            showAccount(form, keyPress.account != null ? keyPress.account : new AccountRecord());
        }
        if (keyPress.customer != null) {
            showCustomer(form, keyPress.customer);
        }
        form.infoMessage.show(PROMPT);
        page.message(keyPress.message);

        page.cursor(form.accountNumber);
        if (keyPress.check == Verdict.INVALID) {
            form.accountNumber.inError();
        }
        if (keyPress.check == Verdict.MISSING && state.shownBefore()) {
            form.accountNumber.show("*").inError();
        }

        page.keep(state.afterShowing());
    }

    private static void showAccount(AccountViewForm form, AccountRecord account) {
        form.activeStatus.show(account.getActiveStatus());
        form.currentBalance.show(AmountFormat.withCommas(account.getCurrentBalance()));
        form.creditLimit.show(AmountFormat.withCommas(account.getCreditLimit()));
        form.cashCreditLimit.show(AmountFormat.withCommas(account.getCashCreditLimit()));
        form.currentCycleCredit.show(AmountFormat.withCommas(account.getCurrentCycleCredit()));
        form.currentCycleDebit.show(AmountFormat.withCommas(account.getCurrentCycleDebit()));
        form.openDate.show(account.getOpenDate().text());
        form.expirationDate.show(account.getExpirationDate().text());
        form.reissueDate.show(account.getReissueDate().text());
        form.groupId.show(account.getGroupId());
    }

    /**
     * The social security number is shown 3-2-4 with hyphens. The ZIP code and the phone numbers
     * are longer in the record than their fields and lose their last characters. The field
     * captioned City shows the third address line.
     */
    private static void showCustomer(AccountViewForm form, CustomerRecord customer) {
        String socialSecurityNumber = customer.getSsn();
        form.customerNumber.show(customer.getId());
        form.socialSecurityNumber.show(socialSecurityNumber.substring(0, 3) + "-"
                + socialSecurityNumber.substring(3, 5) + "-" + socialSecurityNumber.substring(5, 9));
        form.ficoScore.show(customer.getFicoCreditScore());
        form.dateOfBirth.show(customer.getDateOfBirth().text());
        form.firstName.show(customer.getFirstName());
        form.middleName.show(customer.getMiddleName());
        form.lastName.show(customer.getLastName());
        form.addressLine1.show(customer.getAddressLine1());
        form.addressLine2.show(customer.getAddressLine2());
        form.city.show(customer.getAddressLine3());
        form.state.show(customer.getAddressStateCode());
        form.zip.show(customer.getAddressZip());
        form.country.show(customer.getAddressCountryCode());
        form.phone1.show(customer.getPhoneNumber1());
        form.phone2.show(customer.getPhoneNumber2());
        form.governmentId.show(customer.getGovernmentIssuedId());
        form.eftAccountId.show(customer.getEftAccountId());
        form.primaryCardHolder.show(customer.getPrimaryCardHolderIndicator());
    }
}
