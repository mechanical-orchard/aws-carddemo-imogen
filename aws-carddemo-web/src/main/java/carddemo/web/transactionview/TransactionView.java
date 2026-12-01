package carddemo.web.transactionview;

import carddemo.web.data.ReadResult;
import carddemo.web.data.TransactionRepository;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.navigation.Programs;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Shows one transaction, found by its id. Replaces program COTRN01C (transaction CT01). The
 * screen reads the transaction file and writes nothing. It remembers nothing of the record
 * between two key presses: every response is built from the id that comes back with the page and
 * from the file as it is then, and a response that reads no record shows no transaction.
 *
 * <p>Every message on this screen is shown as an error.
 */
@Component
class TransactionView {

    static final String PROGRAM = Programs.TRANSACTION_VIEW;

    private static final Logger log = LoggerFactory.getLogger(TransactionView.class);

    private static final Message TRANSACTION_ID_EMPTY = Message.error("Tran ID can NOT be empty...");
    private static final Message TRANSACTION_NOT_FOUND = Message.error("Transaction ID NOT found...");
    private static final Message LOOKUP_FAILED = Message.error("Unable to lookup Transaction...");

    /** The amount is shown with eight digits before the point, one fewer than the record holds. */
    private static final int AMOUNT_INTEGER_DIGITS = 8;

    private final TransactionRepository transactions;

    TransactionView(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    /**
     * Shows an empty form on arrival from another screen, with the cursor in the id field.
     * When the transaction list handed over a selected id, that id is put into the id field and
     * looked up as Enter would. With no id handed over, nothing is looked up and no message is
     * shown.
     *
     * @param selectedTransactionId the id of the row selected on the list, blank when none
     */
    void showOnArrival(TransactionViewForm form, ScreenPage page, String selectedTransactionId) {
        page.cursor(form.typedTransactionId);
        if (!Field.isBlank(selectedTransactionId)) {
            form.typedTransactionId.show(selectedTransactionId);
            lookUp(form, page, selectedTransactionId);
        }
    }

    /** Enter: looks up the id as it was typed. */
    void lookUpTypedTransaction(TransactionViewForm form, ScreenPage page) {
        lookUp(form, page, keepTypedTransactionId(form));
    }

    /**
     * F4: shows the form empty, the id field and the message included, with the cursor in the id
     * field. The id that was typed is not put back, and nothing is looked up.
     */
    void clearForm(TransactionViewForm form, ScreenPage page) {
        page.cursor(form.typedTransactionId);
    }

    /**
     * Any key but Enter, F3, F4 and F5: the page is shown again with the invalid-key message,
     * the id field as it was typed and the fields of the transaction empty. The id is neither
     * checked nor looked up.
     */
    void rejectKey(TransactionViewForm form, ScreenPage page) {
        keepTypedTransactionId(form);
        page.message(Message.INVALID_KEY);
    }

    /**
     * Shows the id in its field again exactly as it was typed. The id field is the only field
     * of the form that comes back from the page.
     *
     * @return the id as typed
     */
    private static String keepTypedTransactionId(TransactionViewForm form) {
        String typed = form.typedTransactionId.typed();
        form.typedTransactionId.show(typed);
        return typed;
    }

    /**
     * Looks up a transaction and shows it. The one rule for the id is that it is not empty:
     * spaces or nothing at all are rejected without a read. Anything else is used unchanged as
     * the key of the read, with no test for digits, no change to upper case and no padding. A
     * record that was read fills the thirteen fields of the transaction and is shown with no
     * message; otherwise they stay blank and the read's error message is shown. The cursor is in
     * the id field either way.
     *
     * @param transactionId the id typed, or the one the list handed over
     */
    private void lookUp(TransactionViewForm form, ScreenPage page, String transactionId) {
        page.cursor(form.typedTransactionId);
        if (Field.isBlank(transactionId)) {
            page.message(TRANSACTION_ID_EMPTY);
            return;
        }
        readTransactionForUpdate(page, transactionId).ifPresent(transaction -> showTransaction(form, transaction));
    }

    /**
     * Reads the transaction by the full sixteen characters of its id. The record is read for
     * update although nothing is rewritten: it is held only until the page is shown. As in the
     * original. A missing record shows a not-found message; any other failure shows a message
     * that names no cause, and the file's response code and reason code are logged.
     *
     * @return the record read, or empty when the read ended in a message
     */
    private Optional<TransactionRecord> readTransactionForUpdate(ScreenPage page, String transactionId) {
        ReadResult<TransactionRecord> read = transactions.readForUpdate(transactionId);
        switch (read.status()) {
            case NORMAL -> {
                return Optional.of(read.record());
            }
            case NOT_FOUND -> page.message(TRANSACTION_NOT_FOUND);
            default -> {
                log.warn(read.result().logLine());
                page.message(LOOKUP_FAILED);
            }
        }
        return Optional.empty();
    }

    /**
     * Each field shows as many of the stored characters as it holds, starting from the first:
     * sixty of the description's hundred, thirty of the merchant name's fifty, twenty-five of
     * the merchant city's fifty, and the first ten of each timestamp, which are its date. The
     * category and the merchant id are shown as their stored digits; the card number is shown in
     * full.
     */
    private static void showTransaction(TransactionViewForm form, TransactionRecord transaction) {
        form.transactionId.show(transaction.getId());
        form.cardNumber.show(transaction.getCardNumber());
        form.typeCode.show(transaction.getTypeCode());
        form.categoryCode.show(transaction.getCategoryCode());
        form.source.show(transaction.getSource());
        form.amount.show(AmountFormat.withLeadingZeros(transaction.getAmount(), AMOUNT_INTEGER_DIGITS));
        form.description.show(transaction.getDescription());
        form.originDate.show(transaction.getOriginTimestamp());
        form.processingDate.show(transaction.getProcessingTimestamp());
        form.merchantId.show(transaction.getMerchantId());
        form.merchantName.show(transaction.getMerchantName());
        form.merchantCity.show(transaction.getMerchantCity());
        form.merchantZip.show(transaction.getMerchantZip());
    }
}
