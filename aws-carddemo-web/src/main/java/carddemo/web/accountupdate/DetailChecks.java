package carddemo.web.accountupdate;

import carddemo.web.accountupdate.AccountUpdateForm.DateParts;
import carddemo.web.accountupdate.AccountUpdateForm.PhoneParts;
import carddemo.web.screen.Field;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Checks the details of an account and its customer as they came back from the page. Every check
 * runs, whatever the ones before it found, so every invalid field gets marked; the message shown
 * is that of the first check that failed. The order below is therefore the order in which
 * messages win, and it is the original's.
 */
final class DetailChecks {

    private final AccountUpdateForm form;
    private final PageInput input;
    private final CheckResults results;
    private final UncheckedNumbers numbers;
    private final Clock clock;

    DetailChecks(AccountUpdateForm form, PageInput input, CheckResults results, UncheckedNumbers numbers,
            Clock clock) {
        this.form = form;
        this.input = input;
        this.results = results;
        this.numbers = numbers;
        this.clock = clock;
    }

    void checkAll() {
        check(form.activeStatus, FieldChecks.yesOrNo("Account Status", input.of(form.activeStatus)));
        checkDate(form.openDate);
        check(form.creditLimit, FieldChecks.amount("Credit Limit", input.of(form.creditLimit)));
        checkDate(form.expiryDate);
        check(form.cashCreditLimit, FieldChecks.amount("Cash Credit Limit", input.of(form.cashCreditLimit)));
        checkDate(form.reissueDate);
        check(form.currentBalance, FieldChecks.amount("Current Balance", input.of(form.currentBalance)));
        check(form.currentCycleCredit,
                FieldChecks.amount("Current Cycle Credit Limit", input.of(form.currentCycleCredit)));
        check(form.currentCycleDebit,
                FieldChecks.amount("Current Cycle Debit Limit", input.of(form.currentCycleDebit)));
        checkSocialSecurityNumber();
        checkDate(form.dateOfBirth).ifPresent(this::checkBornBeforeToday);
        check(form.ficoScore, FieldChecks.creditScore(input.of(form.ficoScore)));
        check(form.firstName, FieldChecks.lettersRequired("First Name", input.of(form.firstName)));
        check(form.middleName, FieldChecks.lettersOptional("Middle Name", input.of(form.middleName)));
        check(form.lastName, FieldChecks.lettersRequired("Last Name", input.of(form.lastName)));
        check(form.addressLine1, FieldChecks.required("Address Line 1", input.of(form.addressLine1)));
        check(form.state, FieldChecks.stateCode(input.of(form.state)));
        check(form.zip, FieldChecks.digitsNotZero("Zip", input.of(form.zip)));
        check(form.city, FieldChecks.lettersRequired("City", input.of(form.city)));
        check(form.country, FieldChecks.lettersRequired("Country", input.of(form.country)));
        checkPhoneNumber(form.phone1);
        checkPhoneNumber(form.phone2);
        check(form.eftAccountId, FieldChecks.digitsNotZero("EFT Account Id", input.of(form.eftAccountId)));
        check(form.primaryCardHolder, FieldChecks.yesOrNo("Primary Card Holder", input.of(form.primaryCardHolder)));
        if (results.of(form.state) == Verdict.VALID && results.of(form.zip) == Verdict.VALID) {
            checkStateAgainstZip();
        }
    }

    /** Records what a rule found in a field; its message is shown unless an earlier one is set. */
    private void check(Field field, FieldChecks.Finding finding) {
        results.set(field, finding.verdict());
        if (finding.message() != null) {
            results.reject(finding.message());
        }
    }

    /** Checks the three fields of a date; returns the date when it is valid. */
    private Optional<LocalDate> checkDate(DateParts date) {
        TypedDate typed = TypedDate.check(MessageText.fieldName(date.name()), input.of(date.year()),
                input.of(date.month()), input.of(date.day()), numbers);
        if (typed.message() != null) {
            results.reject(typed.message());
        }
        results.set(date.year(), typed.yearVerdict());
        results.set(date.month(), typed.monthVerdict());
        results.set(date.day(), typed.dayVerdict());
        return typed.date();
    }

    /** The date of birth must be before today; today itself is rejected like any later day. */
    private void checkBornBeforeToday(LocalDate born) {
        if (!LocalDate.now(clock).isAfter(born)) {
            results.set(form.dateOfBirth.year(), Verdict.INVALID);
            results.set(form.dateOfBirth.month(), Verdict.INVALID);
            results.set(form.dateOfBirth.day(), Verdict.INVALID);
            results.reject(MessageText.fieldName(form.dateOfBirth.name()), ":cannot be in the future ");
        }
    }

    /**
     * A phone number of which no part was typed is valid. Otherwise each part is checked on its
     * own, whatever the parts before it were.
     */
    private void checkPhoneNumber(PhoneParts phone) {
        String areaCode = input.of(phone.areaCode());
        String prefix = input.of(phone.prefix());
        String lineNumber = input.of(phone.lineNumber());
        if (Field.isBlank(areaCode) && Field.isBlank(prefix) && Field.isBlank(lineNumber)) {
            results.set(phone.areaCode(), Verdict.VALID);
            results.set(phone.prefix(), Verdict.VALID);
            results.set(phone.lineNumber(), Verdict.VALID);
            return;
        }
        check(phone.areaCode(), FieldChecks.areaCode(phone.name(), areaCode));
        check(phone.prefix(), FieldChecks.phonePrefix(phone.name(), prefix));
        check(phone.lineNumber(), FieldChecks.phoneLineNumber(phone.name(), lineNumber));
    }

    /**
     * The first part must be three digits and not zero, and then neither 666 nor 900 to 999. The
     * second and the third part are checked only when the first part is three digits that are
     * not zero; otherwise no check looks at them. As in the original.
     */
    private void checkSocialSecurityNumber() {
        String firstPartName = "SSN: First 3 chars";
        String firstPart = input.of(form.ssnPart1);
        FieldChecks.Finding digits = FieldChecks.digitsNotZero(firstPartName, firstPart);
        check(form.ssnPart1, digits);
        if (!digits.isValid()) {
            return;
        }
        check(form.ssnPart1, FieldChecks.socialSecurityAreaNumber(firstPartName, firstPart));
        check(form.ssnPart2, FieldChecks.digitsNotZero("SSN 4th & 5th chars", input.of(form.ssnPart2)));
        check(form.ssnPart3, FieldChecks.digitsNotZero("SSN Last 4 chars", input.of(form.ssnPart3)));
    }

    /** The state and the first two digits of the zip code must go together. */
    private void checkStateAgainstZip() {
        if (!UsCodes.isStateWithZip(input.of(form.state), input.of(form.zip))) {
            results.set(form.state, Verdict.INVALID);
            results.set(form.zip, Verdict.INVALID);
            results.reject("Invalid zip code for state");
        }
    }
}
