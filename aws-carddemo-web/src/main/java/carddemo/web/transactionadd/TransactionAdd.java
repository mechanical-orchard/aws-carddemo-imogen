package carddemo.web.transactionadd;

import carddemo.web.data.AddNextResult;
import carddemo.web.data.Browse;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.Dataset;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.ReadResult;
import carddemo.web.data.TransactionRepository;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.fieldrules.DateCheck;
import carddemo.web.fieldrules.Text;
import carddemo.web.navigation.Programs;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Adds a transaction to the transaction file from what the user typed. Replaces program COTRN02C
 * (transaction CT02) together with {@link TransactionAddController}.
 *
 * <p>A page shows at most one message. The first check that fails ends the request: the page
 * shows its message with the cursor in the rejected field, and no later check runs. The methods
 * here that can reject return false when they did.
 *
 * <p>Nothing of the form is remembered between two key presses. Every Enter and every F5 checks
 * the fourteen fields as they came back and reads the files as they are then. A Y in the
 * confirmation adds a transaction that passes the checks, even if the user was never asked to
 * confirm.
 */
@Component
class TransactionAdd {

    static final String PROGRAM = Programs.TRANSACTION_ADD;

    private static final Logger log = LoggerFactory.getLogger(TransactionAdd.class);

    private static final String TRANSACTION_LOOKUP_FAILED = "Unable to lookup Transaction...";

    /** An amount is shown with eight digits before the decimal point. */
    private static final int AMOUNT_INTEGER_DIGITS = 8;

    private final CardCrossReferenceRepository cardCrossReferences;
    private final TransactionRepository transactions;

    TransactionAdd(CardCrossReferenceRepository cardCrossReferences, TransactionRepository transactions) {
        this.cardCrossReferences = cardCrossReferences;
        this.transactions = transactions;
    }

    /**
     * Shows the form to a user arriving from another screen, with the cursor in the account
     * number. No key is looked at.
     *
     * <p>When the hand-over carries a card number, it is put in the card field and the form is
     * checked as by Enter before it is shown. The cursor then stays in the account number
     * whichever field is rejected. As in the original.
     *
     * @param carriedCardNumber the card number of the hand-over; empty when none came
     */
    void showOnArrival(TransactionAddForm form, ScreenPage page, String carriedCardNumber) {
        page.cursor(form.accountNumber);
        if (!Field.isBlank(carriedCardNumber)) {
            form.set(form.cardNumber, carriedCardNumber);
            addOrAskToConfirm(form, page);
            page.cursor(form.accountNumber);
        }
        form.showValues();
    }

    /**
     * Handles Enter: adds the transaction when every field passes its check and the confirmation
     * holds a Y. Otherwise the page shows the first error, or asks the user to confirm.
     */
    void addTransaction(TransactionAddForm form, ScreenPage page) {
        addOrAskToConfirm(form, page);
        form.showValues();
    }

    /**
     * Handles any key but Enter, F3, F4 and F5: the form is shown as it came in, with the
     * invalid-key message and the cursor in the account number. Nothing is checked, read or
     * written. Clear, PA1 and PA2 bring no fields with them, so the form is shown empty.
     */
    void rejectKey(TransactionAddForm form, ScreenPage page) {
        page.message(Message.INVALID_KEY);
        form.showValues();
    }

    /** Handles F4: blanks the fourteen fields and shows the form with no message. */
    void clearForm(TransactionAddForm form, ScreenPage page) {
        blankAllFields(form, page);
        form.showValues();
    }

    /**
     * Handles F5: fills the form from the last transaction on file. The account and card numbers
     * are checked as by Enter; then the transaction with the highest id is read, whatever account
     * it belongs to; its eleven fields replace those of the form; and the whole form is then
     * checked as by Enter, the two numbers included. With a Y in the confirmation, a copy that
     * passes is added at once.
     *
     * <p>When the file holds no transaction there is nothing to copy: the eleven fields are
     * blanked, and the check then rejects the first of them (see docs/programs/COTRN02C/README.md).
     */
    void copyLastTransaction(TransactionAddForm form, ScreenPage page) {
        if (resolveAccountAndCard(form, page)) {
            copyHighestTransactionThenValidate(form, page);
        }
        form.showValues();
    }

    private void copyHighestTransactionThenValidate(TransactionAddForm form, ScreenPage page) {
        ReadResult<TransactionRecord> highest;
        String highestPossibleKey = RecordCodec.highestKey(Dataset.TRANSACT.keyLength());
        try (Browse<TransactionRecord> browse = transactions.browse(highestPossibleKey)) {
            if (!reportSearchStart(browse.start(), form, page)) {
                return;
            }
            highest = browse.previous();
        }
        if (!reportHighestIdRead(highest.result(), form, page)) {
            return;
        }
        if (highest.found()) {
            TransactionRecord last = highest.record();
            form.set(form.typeCode, last.getTypeCode());
            form.set(form.categoryCode, last.getCategoryCode());
            form.set(form.source, last.getSource());
            form.set(form.amount, AmountFormat.withLeadingZeros(last.getAmount(), AMOUNT_INTEGER_DIGITS));
            form.set(form.description, last.getDescription());
            form.set(form.originationDate, last.getOriginTimestamp());
            form.set(form.processingDate, last.getProcessingTimestamp());
            form.set(form.merchantId, last.getMerchantId());
            form.set(form.merchantName, last.getMerchantName());
            form.set(form.merchantCity, last.getMerchantCity());
            form.set(form.merchantZip, last.getMerchantZip());
        } else {
            transactionFields(form).forEach(field -> form.set(field, ""));
        }
        addOrAskToConfirm(form, page);
    }

    /**
     * Checks the account and card numbers, then the eleven fields of the transaction. When all
     * pass, the confirmation decides: {@code Y} or {@code y} adds the transaction; an empty
     * field, a blank, {@code N} or {@code n} asks the user to confirm; anything else is rejected.
     */
    private void addOrAskToConfirm(TransactionAddForm form, ScreenPage page) {
        if (!resolveAccountAndCard(form, page) || !validateTransactionFields(form, page)) {
            return;
        }
        String confirmation = form.value(form.confirmation);
        switch (confirmation) {
            case "Y", "y" -> writeTransaction(form, page);
            case "N", "n", " ", "\u0000" -> reject(page, form.confirmation, "Confirm to add this transaction...");
            default -> reject(page, form.confirmation, "Invalid value. Valid values are (Y/N)...");
        }
    }

    /**
     * Checks the account number or the card number and fills in the other from the card
     * cross-reference. An account number that is not empty decides: it must be eleven digits and
     * have a cross-reference; the card number found there replaces whatever the card field held.
     * The card number is looked at only when the account number is empty: it must be sixteen
     * digits and have a cross-reference; the account number found there is filled in. With both
     * empty, the user is asked for one of them.
     *
     * @return false when the request was rejected
     */
    private boolean resolveAccountAndCard(TransactionAddForm form, ScreenPage page) {
        String accountNumber = form.value(form.accountNumber);
        String cardNumber = form.value(form.cardNumber);
        if (!Field.isBlank(accountNumber)) {
            if (!Field.isNumeric(accountNumber)) {
                return reject(page, form.accountNumber, "Account ID must be Numeric...");
            }
            CardCrossReferenceRecord crossReference = crossReferenceOfAccount(accountNumber, form, page);
            if (crossReference == null) {
                return false;
            }
            form.set(form.cardNumber, crossReference.getCardNumber());
            return true;
        }
        if (!Field.isBlank(cardNumber)) {
            if (!Field.isNumeric(cardNumber)) {
                return reject(page, form.cardNumber, "Card Number must be Numeric...");
            }
            CardCrossReferenceRecord crossReference = crossReferenceOfCard(cardNumber, form, page);
            if (crossReference == null) {
                return false;
            }
            form.set(form.accountNumber, crossReference.getAccountId());
            return true;
        }
        return reject(page, form.accountNumber, "Account or Card Number must be entered...");
    }

    /**
     * Checks the eleven fields of the transaction. Only the first failure is reported, in this
     * order:
     *
     * <ol>
     *   <li>the first of the eleven fields that is empty, in the order type, category, source,
     *       description, amount, origination date, processing date, merchant id, merchant name,
     *       merchant city, merchant ZIP;
     *   <li>the type, then the category, when not all digits;
     *   <li>the amount when it is not a sign, eight digits, a point and two digits;
     *   <li>the origination date, then the processing date, when not written {@code YYYY-MM-DD};
     *   <li>the origination date, then the processing date, when it is not a day of the calendar
     *       (any date in the year 0000 passes);
     *   <li>the merchant id when not all digits.
     * </ol>
     *
     * Once both dates are well formed, the amount is rewritten in its field as a number: {@code
     * -00000000.00} comes back with a plus sign.
     *
     * @return false when the request was rejected
     */
    private boolean validateTransactionFields(TransactionAddForm form, ScreenPage page) {
        return noTransactionFieldIsEmpty(form, page)
                && codesAreNumeric(form, page)
                && amountAndDatesAreWellFormed(form, page)
                && datesExistAndMerchantIdIsNumeric(form, page);
    }

    private boolean noTransactionFieldIsEmpty(TransactionAddForm form, ScreenPage page) {
        List<String> names = List.of("Type CD", "Category CD", "Source", "Description", "Amount", "Orig Date",
                "Proc Date", "Merchant ID", "Merchant Name", "Merchant City", "Merchant Zip");
        List<Field> fields = transactionFields(form);
        for (int i = 0; i < fields.size(); i++) {
            if (Field.isBlank(form.value(fields.get(i)))) {
                return reject(page, fields.get(i), names.get(i) + " can NOT be empty...");
            }
        }
        return true;
    }

    private boolean codesAreNumeric(TransactionAddForm form, ScreenPage page) {
        if (!Field.isNumeric(form.value(form.typeCode))) {
            return reject(page, form.typeCode, "Type CD must be Numeric...");
        }
        if (!Field.isNumeric(form.value(form.categoryCode))) {
            return reject(page, form.categoryCode, "Category CD must be Numeric...");
        }
        return true;
    }

    /** Checks the format of the amount and of the two dates and, when all pass, rewrites the amount as a number. */
    private boolean amountAndDatesAreWellFormed(TransactionAddForm form, ScreenPage page) {
        String amount = form.value(form.amount);
        if ((amount.charAt(0) != '-' && amount.charAt(0) != '+') || !Field.isNumeric(amount.substring(1, 9))
                || amount.charAt(9) != '.' || !Field.isNumeric(amount.substring(10, 12))) {
            return reject(page, form.amount, "Amount should be in format -99999999.99");
        }
        if (!isWrittenAsDate(form.value(form.originationDate))) {
            return reject(page, form.originationDate, "Orig Date should be in format YYYY-MM-DD");
        }
        if (!isWrittenAsDate(form.value(form.processingDate))) {
            return reject(page, form.processingDate, "Proc Date should be in format YYYY-MM-DD");
        }
        form.set(form.amount, AmountFormat.withLeadingZeros(typedAmount(amount), AMOUNT_INTEGER_DIGITS));
        return true;
    }

    private boolean datesExistAndMerchantIdIsNumeric(TransactionAddForm form, ScreenPage page) {
        if (!isCalendarDate(form.value(form.originationDate))) {
            return reject(page, form.originationDate, "Orig Date - Not a valid date...");
        }
        if (!isCalendarDate(form.value(form.processingDate))) {
            return reject(page, form.processingDate, "Proc Date - Not a valid date...");
        }
        if (!Field.isNumeric(form.value(form.merchantId))) {
            return reject(page, form.merchantId, "Merchant ID must be Numeric...");
        }
        return true;
    }

    /** Four digits, a hyphen, two digits, a hyphen, two digits. */
    private static boolean isWrittenAsDate(String date) {
        return Field.isNumeric(date.substring(0, 4)) && date.charAt(4) == '-' && Field.isNumeric(date.substring(5, 7))
                && date.charAt(7) == '-' && Field.isNumeric(date.substring(8, 10));
    }

    /** True for a day of the calendar, and for any date in the year 0000, which the date check also accepts. */
    private static boolean isCalendarDate(String date) {
        return DateCheck.accepts(new StoredDate(date));
    }

    /**
     * Writes the transaction under the next id: the highest id on file plus one,
     * 0000000000000001 on an empty file.
     *
     * <ul>
     *   <li>Written: the fourteen fields are blanked and the form is shown with the screen's one
     *       green message, which names the id.
     *   <li>The search for the highest id fails: "not found" has its own message; any other
     *       response of the file is logged, and the message says the transaction cannot be looked
     *       up.
     *   <li>The highest id on file is not a number: no next id can be worked out, nothing is
     *       written, and the message again says the transaction cannot be looked up (see
     *       docs/programs/COTRN02C/README.md).
     *   <li>A record with the id already exists: the form stays as it is, with its own message.
     *   <li>Any other response of the write is logged, and the message says the transaction cannot
     *       be added.
     * </ul>
     *
     * Every failure here puts the cursor in the account number and keeps the fields.
     */
    private void writeTransaction(TransactionAddForm form, ScreenPage page) {
        AddNextResult next = transactions.addNext(id -> newTransaction(id, form));
        if (!reportSearchStart(next.start(), form, page)
                || !reportHighestIdRead(next.read(), form, page)) {
            return;
        }
        if (next.id() == null) {
            reject(page, form.accountNumber, TRANSACTION_LOOKUP_FAILED);
            return;
        }
        switch (next.write().status()) {
            case NORMAL -> {
                blankAllFields(form, page);
                page.message(Message.success(
                        "Transaction added successfully.  Your Tran ID is " + Text.upToFirstSpace(next.id()) + "."));
            }
            case DUPLICATE_KEY, DUPLICATE_RECORD -> reject(page, form.accountNumber, "Tran ID already exist...");
            default -> {
                log.warn(next.write().logLine());
                reject(page, form.accountNumber, "Unable to Add Transaction...");
            }
        }
    }

    /**
     * The record to write, from the form's current values: the card number comes from the
     * cross-reference, the amount is the number typed, and each timestamp is just the ten
     * characters of its date.
     */
    private static TransactionRecord newTransaction(String id, TransactionAddForm form) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode(form.value(form.typeCode));
        record.setCategoryCode(form.value(form.categoryCode));
        record.setSource(form.value(form.source));
        record.setDescription(form.value(form.description));
        record.setAmount(typedAmount(form.value(form.amount)));
        record.setCardNumber(form.value(form.cardNumber));
        record.setMerchantId(form.value(form.merchantId));
        record.setMerchantName(form.value(form.merchantName));
        record.setMerchantCity(form.value(form.merchantCity));
        record.setMerchantZip(form.value(form.merchantZip));
        record.setOriginTimestamp(form.value(form.originationDate));
        record.setProcessingTimestamp(form.value(form.processingDate));
        return record;
    }

    /**
     * Reads the card cross-reference of an account. No record: the account is not found. Any
     * other response of the file is logged and shown as a failed lookup; an account with more
     * than one card is one such case.
     *
     * @return the cross-reference, or null when the request was rejected
     */
    private CardCrossReferenceRecord crossReferenceOfAccount(String accountNumber, TransactionAddForm form,
            ScreenPage page) {
        ReadResult<CardCrossReferenceRecord> read = cardCrossReferences.readByAccount(accountNumber);
        switch (read.status()) {
            case NORMAL -> {
                return read.record();
            }
            case NOT_FOUND -> reject(page, form.accountNumber, "Account ID NOT found...");
            default -> {
                log.warn(read.result().logLine());
                reject(page, form.accountNumber, "Unable to lookup Acct in XREF AIX file...");
            }
        }
        return null;
    }

    /**
     * Reads the card cross-reference of a card. No record: the card is not found. Any other
     * response of the file is logged and shown as a failed lookup.
     *
     * @return the cross-reference, or null when the request was rejected
     */
    private CardCrossReferenceRecord crossReferenceOfCard(String cardNumber, TransactionAddForm form, ScreenPage page) {
        ReadResult<CardCrossReferenceRecord> read = cardCrossReferences.read(cardNumber);
        switch (read.status()) {
            case NORMAL -> {
                return read.record();
            }
            case NOT_FOUND -> reject(page, form.cardNumber, "Card Number NOT found...");
            default -> {
                log.warn(read.result().logLine());
                reject(page, form.cardNumber, "Unable to lookup Card # in XREF file...");
            }
        }
        return null;
    }

    /**
     * Shows a message when the search for the highest transaction id did not start.
     *
     * @return true when the search started
     */
    private boolean reportSearchStart(FileResult start, TransactionAddForm form, ScreenPage page) {
        if (start.isNormal()) {
            return true;
        }
        if (start.status() == FileStatus.NOT_FOUND) {
            return reject(page, form.accountNumber, "Transaction ID NOT found...");
        }
        log.warn(start.logLine());
        return reject(page, form.accountNumber, TRANSACTION_LOOKUP_FAILED);
    }

    /**
     * Shows the lookup-failed message when the highest transaction could not be read. An empty
     * file is not a failure.
     *
     * @return true when the read worked or the file is empty
     */
    private boolean reportHighestIdRead(FileResult read, TransactionAddForm form, ScreenPage page) {
        if (read.isNormal() || read.status() == FileStatus.END_OF_FILE) {
            return true;
        }
        log.warn(read.logLine());
        return reject(page, form.accountNumber, TRANSACTION_LOOKUP_FAILED);
    }

    /** Blanks the fourteen fields and puts the cursor in the account number. */
    private static void blankAllFields(TransactionAddForm form, ScreenPage page) {
        page.cursor(form.accountNumber);
        form.fields().forEach(field -> form.set(field, ""));
    }

    /** The eleven fields of the transaction, in the order of the page, which is also the order of the checks. */
    private static List<Field> transactionFields(TransactionAddForm form) {
        return List.of(form.typeCode, form.categoryCode, form.source, form.description, form.amount,
                form.originationDate, form.processingDate, form.merchantId, form.merchantName, form.merchantCity,
                form.merchantZip);
    }

    /**
     * Rejects the request: an error message, and the cursor in the field.
     *
     * @return false, so that a check can return the rejection as its result
     */
    private static boolean reject(ScreenPage page, Field cursor, String message) {
        page.cursor(cursor).message(Message.error(message));
        return false;
    }

    /**
     * The number an amount field holds, to the cent. Call it only after the format check passed:
     * a sign, eight digits, a point and two digits.
     */
    private static BigDecimal typedAmount(String amount) {
        return new BigDecimal(amount);
    }
}
