package carddemo.web.accountupdate;

import carddemo.web.data.AccountRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.FetchedRecord;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.StoredDate;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * The account and its customer as the screen read them, which the page carries from one key
 * press to the next. What comes back from the page is compared with them to see whether the user
 * changed anything, and the records on file are compared with them before a save to see whether
 * someone else did.
 *
 * <p>The two comparisons do not look at the same fields in the same way: some fields are
 * compared as they are, some without regard to upper and lower case or to spaces around them,
 * and the amounts as numbers. Each list below is the original's.
 */
final class FetchedDetails {

    private final FetchedRecord account;
    private final FetchedRecord customer;
    private final AccountRepository accounts;
    private final CustomerRepository customers;

    /**
     * @param account the account the page carries, or null when it carries none
     * @param customer the customer the page carries, or null when it carries none
     */
    FetchedDetails(FetchedRecord account, FetchedRecord customer, AccountRepository accounts,
            CustomerRepository customers) {
        this.account = account;
        this.customer = customer;
        this.accounts = accounts;
        this.customers = customers;
    }

    /** The account as it was read; a record of spaces and zeros when none was. */
    AccountRecord account() {
        return account == null ? new AccountRecord() : accounts.decoded(account);
    }

    /** The customer as it was read; a blank record when none was. */
    CustomerRecord customer() {
        return customer == null ? EmptyRecords.blankCustomer() : customers.decoded(customer);
    }

    /**
     * True when everything that came back from the page is what was read, so the user changed
     * nothing. A field that came back empty (never filled in) equals nothing a record holds.
     */
    boolean matchesPageInput(PageInput input, AccountUpdateForm form) {
        AccountRecord old = account();
        boolean accountAsFetched = input.of(form.accountNumber).equals(old.getId())
                && sameLetters(input.of(form.activeStatus), old.getActiveStatus())
                && sameAmount(input.amount(form.currentBalance), old.getCurrentBalance())
                && sameAmount(input.amount(form.creditLimit), old.getCreditLimit())
                && sameAmount(input.amount(form.cashCreditLimit), old.getCashCreditLimit())
                && input.parts(form.openDate).equals(dateParts(old.getOpenDate()))
                && input.parts(form.expiryDate).equals(dateParts(old.getExpirationDate()))
                && input.parts(form.reissueDate).equals(dateParts(old.getReissueDate()))
                && sameAmount(input.amount(form.currentCycleCredit), old.getCurrentCycleCredit())
                && sameAmount(input.amount(form.currentCycleDebit), old.getCurrentCycleDebit())
                && sameLetters(input.of(form.groupId), old.getGroupId());
        if (!accountAsFetched) {
            return false;
        }
        CustomerRecord customer = customer();
        boolean customerAsFetched = sameLetters(input.of(form.customerNumber), customer.getId())
                && sameLetters(input.of(form.firstName), customer.getFirstName())
                && sameLetters(input.of(form.middleName), customer.getMiddleName())
                && sameLetters(input.of(form.lastName), customer.getLastName())
                && sameLetters(input.of(form.addressLine1), customer.getAddressLine1())
                && sameLetters(input.of(form.addressLine2), customer.getAddressLine2())
                && sameLetters(input.of(form.city), customer.getAddressLine3())
                && sameLetters(input.of(form.state), customer.getAddressStateCode())
                && sameLetters(input.of(form.country), customer.getAddressCountryCode())
                && sameLetters(input.zip(), customer.getAddressZip())
                && input.parts(form.phone1).equals(phoneParts(customer.getPhoneNumber1()))
                && input.parts(form.phone2).equals(phoneParts(customer.getPhoneNumber2()))
                && input.socialSecurityNumber().equals(customer.getSsn())
                && sameLetters(input.of(form.governmentId), customer.getGovernmentIssuedId())
                && input.parts(form.dateOfBirth).equals(dateParts(customer.getDateOfBirth()))
                && input.of(form.eftAccountId).equals(customer.getEftAccountId())
                && sameLetters(input.of(form.primaryCardHolder), customer.getPrimaryCardHolderIndicator())
                && input.of(form.ficoScore).equals(customer.getFicoCreditScore());
        return customerAsFetched;
    }

    /**
     * True when the records on file still hold what was read, so nobody else changed them in the
     * meantime. Only the fields the screen shows are looked at.
     */
    boolean isStillOnFile(AccountRecord account, CustomerRecord customer) {
        AccountRecord old = account();
        boolean accountAsFetched = account.getActiveStatus().equals(old.getActiveStatus())
                && account.getCurrentBalance().compareTo(old.getCurrentBalance()) == 0
                && account.getCreditLimit().compareTo(old.getCreditLimit()) == 0
                && account.getCashCreditLimit().compareTo(old.getCashCreditLimit()) == 0
                && account.getCurrentCycleCredit().compareTo(old.getCurrentCycleCredit()) == 0
                && account.getCurrentCycleDebit().compareTo(old.getCurrentCycleDebit()) == 0
                && dateParts(account.getOpenDate()).equals(dateParts(old.getOpenDate()))
                && dateParts(account.getExpirationDate()).equals(dateParts(old.getExpirationDate()))
                && dateParts(account.getReissueDate()).equals(dateParts(old.getReissueDate()))
                && Text.upperCase(account.getGroupId()).equals(Text.upperCase(old.getGroupId()));
        if (!accountAsFetched) {
            return false;
        }
        CustomerRecord fetched = customer();
        return Text.upperCase(customer.getFirstName()).equals(Text.upperCase(fetched.getFirstName()))
                && Text.upperCase(customer.getMiddleName()).equals(Text.upperCase(fetched.getMiddleName()))
                && Text.upperCase(customer.getLastName()).equals(Text.upperCase(fetched.getLastName()))
                && Text.upperCase(customer.getAddressLine1()).equals(Text.upperCase(fetched.getAddressLine1()))
                && Text.upperCase(customer.getAddressLine2()).equals(Text.upperCase(fetched.getAddressLine2()))
                && Text.upperCase(customer.getAddressLine3()).equals(Text.upperCase(fetched.getAddressLine3()))
                && Text.upperCase(customer.getAddressStateCode()).equals(Text.upperCase(fetched.getAddressStateCode()))
                && Text.upperCase(customer.getAddressCountryCode())
                        .equals(Text.upperCase(fetched.getAddressCountryCode()))
                && customer.getAddressZip().equals(fetched.getAddressZip())
                && customer.getPhoneNumber1().equals(fetched.getPhoneNumber1())
                && customer.getPhoneNumber2().equals(fetched.getPhoneNumber2())
                && customer.getSsn().equals(fetched.getSsn())
                && Text.upperCase(customer.getGovernmentIssuedId())
                        .equals(Text.upperCase(fetched.getGovernmentIssuedId()))
                && dateParts(customer.getDateOfBirth()).equals(dateParts(fetched.getDateOfBirth()))
                && customer.getEftAccountId().equals(fetched.getEftAccountId())
                && customer.getPrimaryCardHolderIndicator().equals(fetched.getPrimaryCardHolderIndicator())
                && customer.getFicoCreditScore().equals(fetched.getFicoCreditScore());
    }

    /** An amount that came back against the one read: equal only when the field held a number of the same value. */
    private static boolean sameAmount(Optional<BigDecimal> cameBack, BigDecimal fetched) {
        return cameBack.filter(amount -> amount.compareTo(fetched) == 0).isPresent();
    }

    /** The same characters, apart from upper and lower case and from spaces before and after. */
    private static boolean sameLetters(String a, String b) {
        return Text.upperCase(trimSpaces(a)).equals(Text.upperCase(trimSpaces(b)));
    }

    /** Only spaces are trimmed: a field that is empty (never filled in) does not equal a blank one. */
    private static String trimSpaces(String text) {
        int from = 0;
        int to = text.length();
        while (from < to && text.charAt(from) == ' ') {
            from++;
        }
        while (to > from && text.charAt(to - 1) == ' ') {
            to--;
        }
        return text.substring(from, to);
    }

    /** Year, month and day of a stored date, without what is between them. */
    private static String dateParts(StoredDate date) {
        return date.year() + date.month() + date.day();
    }

    /** Area code, prefix and line number of a stored phone number, without the punctuation. */
    private static String phoneParts(String phone) {
        return phone.substring(1, 4) + phone.substring(5, 8) + phone.substring(9, 13);
    }
}
