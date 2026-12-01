package carddemo.web.accountupdate;

import carddemo.web.accountupdate.AccountUpdateForm.DateParts;
import carddemo.web.accountupdate.AccountUpdateForm.PhoneParts;
import carddemo.web.accountupdate.AccountUpdateState.Stage;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fills the page the screen shows at the end of a key press: what each field shows, which fields
 * can be typed into, which are marked as errors, where the cursor goes, the information line,
 * the message and the key legends. All of it follows from the stage the conversation is at and from
 * what the checks found.
 */
final class AccountUpdatePage {

    /** The texts of the information line. */
    private enum InformationLine {
        ASK_FOR_ACCOUNT("Enter or update id of account to update"),
        ASK_FOR_CHANGES("Update account details presented above."),
        ASK_TO_CONFIRM("Changes validated.Press F5 to save"),
        SAVED("Changes committed to database"),
        NOT_SAVED("Changes unsuccessful. Please try again");

        private final String text;

        InformationLine(String text) {
            this.text = text;
        }
    }

    /**
     * The message line after a save that left no message. It shows nothing, because the
     * confirmation is in the information line; the page marks the empty line as a success, so
     * that the markup says a save succeeded.
     */
    private static final Message SAVED_WITH_NO_MESSAGE = Message.success("");

    private final AccountUpdateForm form;
    private final ScreenPage page;
    private final CheckResults results;
    private final PageInput input;
    private final UncheckedNumbers numbers;

    AccountUpdatePage(AccountUpdateForm form, ScreenPage page, CheckResults results, PageInput input,
            UncheckedNumbers numbers) {
        this.form = form;
        this.page = page;
        this.results = results;
        this.input = input;
        this.numbers = numbers;
    }

    /**
     * Fills the page. Nothing is put into any field while the page is the first one of the
     * conversation. The page is left unfilled when showing a number ends the request abnormally,
     * which the caller then finds in {@link UncheckedNumbers#endedTheRequest}.
     *
     * @param shownBefore true when this key press came from a page of this screen
     * @param stage the stage the conversation is at now
     * @param fetched the account and customer the page carries
     * @param anAmountOnFileIsNotANumber true when an amount of the account just read cannot be shown
     */
    void show(boolean shownBefore, Stage stage, FetchedDetails fetched, boolean anAmountOnFileIsNotANumber) {
        Map<Field, String> shown = new IdentityHashMap<>();
        if (shownBefore) {
            boolean zero = numbers.isZero(input.accountNumber());
            if (numbers.endedTheRequest()) {
                return;
            }
            shown.put(form.accountNumber,
                    zero && results.accountNumber() == Verdict.VALID ? null : input.accountNumber());
            if (stage != Stage.ASKING_FOR_ACCOUNT && !zero) {
                if (stage.hasChanges()) {
                    showWhatCameBack(shown);
                } else {
                    showWhatWasFetched(shown, fetched, anAmountOnFileIsNotANumber);
                }
            }
            if (numbers.endedTheRequest()) {
                return;
            }
        }
        InformationLine information = informationLine(shownBefore, stage);
        form.informationLine.show(information.text);
        page.message(results.message() == null && information == InformationLine.SAVED ? SAVED_WITH_NO_MESSAGE
                : results.message());
        openFieldsFor(stage);
        Field cursor = firstFieldToCorrect();
        markRejectedFields(shown, shownBefore, stage);
        shown.forEach(Field::show);
        showKeyLegends(stage, information);
        page.cursor(nextOpenFieldFrom(cursor));
    }

    /** What each field the page protects holds, by field name, for the page to carry to the next key press. */
    Map<String, String> heldInProtectedFields() {
        Map<String, String> held = new LinkedHashMap<>();
        for (Field field : form.accountNumberAndDetails()) {
            if (field.isProtected()) {
                held.put(field.getName(), field.getValue());
            }
        }
        return held;
    }

    private static InformationLine informationLine(boolean shownBefore, Stage stage) {
        if (!shownBefore || stage == Stage.ASKING_FOR_ACCOUNT) {
            return InformationLine.ASK_FOR_ACCOUNT;
        }
        return switch (stage) {
            case SHOWING_DETAILS, CHANGES_REJECTED -> InformationLine.ASK_FOR_CHANGES;
            case AWAITING_CONFIRMATION -> InformationLine.ASK_TO_CONFIRM;
            case SAVED -> InformationLine.SAVED;
            default -> InformationLine.NOT_SAVED;
        };
    }

    /** The stage decides which fields can be typed into; the customer number and the country never can. */
    private void openFieldsFor(Stage stage) {
        for (Field field : form.accountNumberAndDetails()) {
            boolean open = field == form.accountNumber ? stage.opensLookupNumber()
                    : stage.opensDetails() && field != form.customerNumber && field != form.country;
            if (open) {
                field.unprotect();
            } else {
                field.protect();
            }
        }
    }

    /**
     * Where the screen wants the cursor: in the status after the message that nothing was
     * changed, else in the account number while that is not valid, else in the first field a
     * check rejected, else in the account number.
     */
    private Field firstFieldToCorrect() {
        if (results.messageIs(AccountUpdate.NOTHING_CHANGED)) {
            return form.activeStatus;
        }
        if (results.accountNumber() == Verdict.VALID) {
            return form.checked().stream().filter(field -> results.of(field).isRejected()).findFirst()
                    .orElse(form.accountNumber);
        }
        return form.accountNumber;
    }

    /**
     * Marks an invalid account number; a missing one shows an asterisk and is marked too, but not
     * on the first page of the conversation. Unless the account number is the trouble or no
     * account is fetched, every rejected detail is marked the same way.
     */
    private void markRejectedFields(Map<Field, String> shown, boolean shownBefore, Stage stage) {
        if (results.accountNumber() == Verdict.INVALID) {
            form.accountNumber.inError();
        }
        if (results.accountNumber() == Verdict.MISSING && shownBefore) {
            shown.put(form.accountNumber, RecordCodec.text("*", form.accountNumber.getLength()));
            form.accountNumber.inError();
        }
        if (stage != Stage.ASKING_FOR_ACCOUNT && results.accountNumber() == Verdict.VALID) {
            for (Field field : form.checked()) {
                if (results.of(field).isRejected() && shownBefore) {
                    field.inError();
                    if (results.of(field) == Verdict.MISSING) {
                        shown.put(field, RecordCodec.text("*", field.getLength()));
                    }
                }
            }
        }
    }

    /** The F12 legend shows from a rejected change until the save is done, the F5 legend while a change awaits it. */
    private void showKeyLegends(Stage stage, InformationLine information) {
        if (stage.hasChanges() && stage != Stage.SAVED) {
            form.cancelKeyLegend.hidden(false);
        }
        if (information == InformationLine.ASK_TO_CONFIRM) {
            form.saveKeyLegend.hidden(false);
            form.cancelKeyLegend.hidden(false);
        }
    }

    /**
     * Where the cursor ends up when the screen places it in a field the page protects. A
     * terminal lets nothing be typed there and moves on to the first field after it that can be
     * typed into, so that field gets the focus. The field itself is returned when it is open, or
     * when no field after it is.
     */
    private Field nextOpenFieldFrom(Field cursor) {
        List<Field> inMapOrder = form.accountNumberAndDetails();
        return inMapOrder.subList(inMapOrder.indexOf(cursor), inMapOrder.size()).stream()
                .filter(field -> !field.isProtected()).findFirst().orElse(cursor);
    }

    /**
     * Shows the account and its customer as they were read. Every mark of a check is taken back
     * first, except those of the three parts of the social security number. An amount on file
     * that is not a number cannot be shown and ends the request abnormally. Dates, the social
     * security number and the phone numbers are shown by their parts, the zip code by its first
     * five characters, and the third address line as the city.
     */
    private void showWhatWasFetched(Map<Field, String> shown, FetchedDetails fetched,
            boolean anAmountOnFileIsNotANumber) {
        results.acceptDetails(form);
        if (anAmountOnFileIsNotANumber) {
            numbers.endTheRequest();
            return;
        }
        AccountRecord account = fetched.account();
        shown.put(form.activeStatus, account.getActiveStatus());
        shown.put(form.currentBalance, AmountFormat.withCommas(account.getCurrentBalance()));
        shown.put(form.creditLimit, AmountFormat.withCommas(account.getCreditLimit()));
        shown.put(form.cashCreditLimit, AmountFormat.withCommas(account.getCashCreditLimit()));
        shown.put(form.currentCycleCredit, AmountFormat.withCommas(account.getCurrentCycleCredit()));
        shown.put(form.currentCycleDebit, AmountFormat.withCommas(account.getCurrentCycleDebit()));
        show(shown, form.openDate, account.getOpenDate());
        show(shown, form.expiryDate, account.getExpirationDate());
        show(shown, form.reissueDate, account.getReissueDate());
        shown.put(form.groupId, account.getGroupId());

        CustomerRecord customer = fetched.customer();
        String ssn = customer.getSsn();
        shown.put(form.customerNumber, customer.getId());
        shown.put(form.ssnPart1, ssn.substring(0, 3));
        shown.put(form.ssnPart2, ssn.substring(3, 5));
        shown.put(form.ssnPart3, ssn.substring(5, 9));
        shown.put(form.ficoScore, customer.getFicoCreditScore());
        show(shown, form.dateOfBirth, customer.getDateOfBirth());
        shown.put(form.firstName, customer.getFirstName());
        shown.put(form.middleName, customer.getMiddleName());
        shown.put(form.lastName, customer.getLastName());
        shown.put(form.addressLine1, customer.getAddressLine1());
        shown.put(form.addressLine2, customer.getAddressLine2());
        shown.put(form.city, customer.getAddressLine3());
        shown.put(form.state, customer.getAddressStateCode());
        shown.put(form.zip, customer.getAddressZip().substring(0, 5));
        shown.put(form.country, customer.getAddressCountryCode());
        show(shown, form.phone1, customer.getPhoneNumber1());
        show(shown, form.phone2, customer.getPhoneNumber2());
        shown.put(form.governmentId, customer.getGovernmentIssuedId());
        shown.put(form.eftAccountId, customer.getEftAccountId());
        shown.put(form.primaryCardHolder, customer.getPrimaryCardHolderIndicator());
    }

    private void show(Map<Field, String> shown, DateParts fields, StoredDate date) {
        shown.put(fields.year(), date.year());
        shown.put(fields.month(), date.month());
        shown.put(fields.day(), date.day());
    }

    private void show(Map<Field, String> shown, PhoneParts fields, String phone) {
        shown.put(fields.areaCode(), phone.substring(1, 4));
        shown.put(fields.prefix(), phone.substring(5, 8));
        shown.put(fields.lineNumber(), phone.substring(9, 13));
    }

    /**
     * Shows every field as it came back. An amount its check found valid is shown as the number
     * it represents, whatever was typed; any other amount as it was typed.
     */
    private void showWhatCameBack(Map<Field, String> shown) {
        for (Field field : form.details()) {
            boolean validAmount = form.amounts().contains(field) && results.of(field) == Verdict.VALID;
            shown.put(field, validAmount ? AmountFormat.withCommas(input.amount(field).orElse(null))
                    : input.of(field));
        }
    }
}
