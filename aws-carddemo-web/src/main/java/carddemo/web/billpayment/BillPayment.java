package carddemo.web.billpayment;

import carddemo.web.data.AccountRepository;
import carddemo.web.data.AddNextResult;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.ReadResult;
import carddemo.web.data.TransactionRepository;
import carddemo.web.fieldrules.AmountFormat;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.TransactionRecord;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Pays the balance of one account in full. Replaces the logic of program COBIL00C.
 *
 * <p>A payment reads the account, takes the account's card from the card cross-reference, adds a
 * transaction under the id after the highest one on file, and writes the account back with the
 * amount taken off its balance.
 *
 * <p>Nothing about the account is remembered between two key presses. The account looked up or
 * paid is the one whose number is in the account number field when Enter is pressed, and the
 * amount is the balance on file at that moment.
 *
 * <p>Once a payment has started, no step checks whether the previous one worked. A file request
 * that fails sets its message and the following steps run anyway, so the message shown is the
 * last one set. As in the original.
 */
@Component
class BillPayment {

    private static final Logger log = LoggerFactory.getLogger(BillPayment.class);

    private static final String TRANSACTION_LOOKUP_FAILED = "Unable to lookup Transaction...";

    /** The balance is shown with ten digits before the decimal point, as many as an account balance holds. */
    private static final int BALANCE_INTEGER_DIGITS = 10;

    /** A transaction amount holds nine digits before the decimal point, one fewer than an account balance. */
    private static final BigDecimal TRANSACTION_AMOUNT_LIMIT = BigDecimal.TEN.pow(9);

    /** The timestamp of a transaction: its fraction of a second is always zeros. */
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss'.000000'");

    private final DataFiles files;
    private final AccountRepository accounts;
    private final CardCrossReferenceRepository cardCrossReferences;
    private final TransactionRepository transactions;
    private final Clock clock;

    BillPayment(DataFiles files, AccountRepository accounts, CardCrossReferenceRepository cardCrossReferences,
            TransactionRepository transactions, Clock clock) {
        this.files = files;
        this.accounts = accounts;
        this.cardCrossReferences = cardCrossReferences;
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * The working values of one key press: the three fields, the message and the cursor of the
     * page being built. The fields start with what the user typed, so a field that is not set
     * here is shown as the user left it. The page may be shown several times for one key press;
     * each time replaces the whole page, so the user sees the last one.
     */
    private static final class KeyPress {
        private final BillPaymentForm form;
        private final ScreenPage page;
        private final String caller;
        private String accountNumber;
        private String balance;
        private String confirmation;
        private Field cursor;
        private String message = "";
        /** The message line is red until a payment succeeds; from then on it is green. */
        private Message.Kind color = Message.Kind.ERROR;

        /**
         * Starts from what the user typed. The Clear, PA1 and PA2 keys bring back no field at
         * all, so with them the balance is lost along with the other two fields.
         */
        KeyPress(BillPaymentForm form, ScreenPage page, BillPaymentState state) {
            this.form = form;
            this.page = page;
            this.caller = state.caller();
            this.accountNumber = form.accountNumber.typed();
            this.balance = page.key().bringsBackNoFields() ? "" : state.balance();
            this.confirmation = form.confirmation.typed();
        }

        /** Shows the fields, the message and the cursor as they are now, and has the page carry the balance. */
        void show() {
            form.accountNumber.show(accountNumber);
            form.balance.show(balance);
            form.confirmation.show(confirmation);
            page.keep(new BillPaymentState(caller, balance)).cursor(cursor).message(new Message(message, color));
        }

        /** Sets the cursor and the message, then shows the page. */
        void show(Field cursor, String message) {
            this.cursor = cursor;
            this.message = message;
            show();
        }

        /** Blanks the three fields and the message and puts the cursor on the account number. */
        void blankFields() {
            cursor = form.accountNumber;
            accountNumber = " ".repeat(form.accountNumber.getLength());
            balance = " ".repeat(form.balance.getLength());
            confirmation = " ".repeat(form.confirmation.getLength());
            message = "";
        }
    }

    /**
     * Shows the form to a user who has just arrived: empty, no message, the cursor on the account
     * number.
     *
     * @param caller the program name of the screen that handed over to this one
     */
    void showOnArrival(BillPaymentForm form, ScreenPage page, String caller) {
        new KeyPress(form, page, new BillPaymentState(caller, "")).show(form.accountNumber, "");
    }

    /**
     * Any key but Enter, F3 and F4: the form as the user left it, with the invalid-key message.
     * Nothing is checked, read or written. Clear, PA1 and PA2 bring back no fields, so with them
     * the form is shown empty.
     */
    void rejectKey(BillPaymentForm form, ScreenPage page, BillPaymentState state) {
        new KeyPress(form, page, state).show(null, Message.INVALID_KEY.text());
    }

    /** F4: the three fields blanked, no message. Nothing is checked, read or written. */
    void clearForm(BillPaymentForm form, ScreenPage page, BillPaymentState state) {
        KeyPress press = new KeyPress(form, page, state);
        press.blankFields();
        press.show();
    }

    /**
     * Responds to Enter. What happens depends on the confirmation field:
     *
     * <ul>
     *   <li>Y pays the account;
     *   <li>blank shows the balance and asks for the confirmation;
     *   <li>N clears the form, as F4 does;
     *   <li>anything else is rejected.
     * </ul>
     *
     * <p>A blank account number is rejected before the confirmation is looked at. N and an invalid
     * confirmation read no file. Upper and lower case are treated the same.
     *
     * @return {@code SESSION_ENDED} when the payment broke off (see {@link #pay})
     */
    BillPaymentResponse lookUpOrPay(BillPaymentForm form, ScreenPage page, BillPaymentState state) {
        KeyPress press = new KeyPress(form, page, state);
        if (Field.isBlank(press.accountNumber)) {
            press.show(form.accountNumber, "Acct ID can NOT be empty...");
            return BillPaymentResponse.PAGE_SHOWN;
        }
        switch (press.confirmation) {
            case "Y", "y" -> {
                return files.unitOfWork(unit -> showBalanceThenPayOrAsk(press, true));
            }
            case "N", "n" -> {
                press.blankFields();
                press.show();
            }
            case " ", "\u0000" -> {
                return files.unitOfWork(unit -> showBalanceThenPayOrAsk(press, false));
            }
            default -> press.show(form.confirmation, "Invalid value. Valid values are (Y/N)...");
        }
        return BillPaymentResponse.PAGE_SHOWN;
    }

    /**
     * Reads the account and puts its balance in the balance field. Then it pays the account, asks
     * for the confirmation, or says there is nothing to pay when the balance is zero or negative.
     * All of this is one unit of work, so the account that is written back is the one that was
     * read, and no other request can pick the same transaction id.
     *
     * <p>The account number typed is read as a number: the first ten characters are used as typed
     * and the last one is turned into a digit. Ten digits followed by a blank therefore read the
     * account whose number ends in zero. The field itself keeps what was typed.
     */
    private BillPaymentResponse showBalanceThenPayOrAsk(KeyPress press, boolean confirmed) {
        String accountNumber = RecordCodec.readAsDigits(press.accountNumber);
        AccountRecord account = readAccountForUpdate(accountNumber, press);
        if (account == null) {
            return BillPaymentResponse.PAGE_SHOWN;
        }
        press.balance = AmountFormat.withLeadingZeros(account.getCurrentBalance(), BALANCE_INTEGER_DIGITS);
        if (account.getCurrentBalance().signum() <= 0) {
            press.show(press.form.accountNumber, "You have nothing to pay...");
            return BillPaymentResponse.PAGE_SHOWN;
        }
        if (!confirmed) {
            press.show(press.form.confirmation, "Confirm to make a bill payment...");
            return BillPaymentResponse.PAGE_SHOWN;
        }
        return pay(accountNumber, account, press);
    }

    /**
     * Pays the account: finds its card, adds the payment transaction under the next free id,
     * subtracts the amount from the balance and writes the account back. No step checks whether
     * the previous one worked:
     *
     * <ul>
     *   <li>an account whose card cross-reference is missing or unreadable is paid anyway, and a
     *       later message replaces the message of that failed read;
     *   <li>when the transaction cannot be written, its message is shown and the account is still
     *       written back with the reduced balance, although no transaction records the payment;
     *   <li>when the account cannot be written back, its message is shown and the transaction
     *       stays on file.
     * </ul>
     *
     * <p>When the search for the highest transaction id cannot start, nothing is written and the
     * session ends. The original ends abnormally there, after showing the lookup-failed message.
     *
     * <p>When the search starts but gives no usable id (the read fails, or the highest id on file
     * is not a number), nothing is paid and the form is shown with the lookup-failed message. What
     * the original does there is undefined; this is a known difference, see
     * docs/programs/COBIL00C/README.md.
     *
     * @return {@code SESSION_ENDED} when the search could not start
     */
    private BillPaymentResponse pay(String accountNumber, AccountRecord account, KeyPress press) {
        String cardNumber = cardNumberOf(accountNumber, press);
        BigDecimal amount = account.getCurrentBalance().remainder(TRANSACTION_AMOUNT_LIMIT);
        AddNextResult added = transactions.addNext(id -> paymentTransaction(id, amount, cardNumber));
        if (!reportSearchStart(added.start(), press)) {
            reportHighestIdRead(added.read() == null ? added.start() : added.read(), press);
            return BillPaymentResponse.SESSION_ENDED;
        }
        if (!reportHighestIdRead(added.read(), press)) {
            return BillPaymentResponse.PAGE_SHOWN;
        }
        if (added.id() == null) {
            press.show(press.form.accountNumber, TRANSACTION_LOOKUP_FAILED);
            return BillPaymentResponse.PAGE_SHOWN;
        }
        reportTransactionWrite(added, press);
        account.setCurrentBalance(account.getCurrentBalance().subtract(amount));
        writeAccountBack(account, press);
        return BillPaymentResponse.PAGE_SHOWN;
    }

    /**
     * The transaction that records a payment. Both of its timestamps are the moment of the
     * payment. A transaction amount has one digit fewer than a balance, so for a balance of
     * 1,000,000,000.00 or more only the lower nine digits are paid and the rest stays owed. As in
     * the original.
     */
    private TransactionRecord paymentTransaction(String id, BigDecimal amount, String cardNumber) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("02");
        record.setCategoryCode("2");
        record.setSource("POS TERM");
        record.setDescription("BILL PAYMENT - ONLINE");
        record.setAmount(amount);
        record.setCardNumber(cardNumber);
        record.setMerchantId("999999999");
        record.setMerchantName("BILL PAYMENT");
        record.setMerchantCity("N/A");
        record.setMerchantZip("N/A");
        String timestamp = now();
        record.setOriginTimestamp(timestamp);
        record.setProcessingTimestamp(timestamp);
        return record;
    }

    private String now() {
        return LocalDateTime.now(clock).format(TIMESTAMP);
    }

    /**
     * Reads the account and locks it for the update that comes next. When there is no such
     * account or the file cannot be read, the form is shown as the user left it, with the reason.
     *
     * @return the account, or null when the form was shown with a message instead
     */
    private AccountRecord readAccountForUpdate(String accountNumber, KeyPress press) {
        ReadResult<AccountRecord> read = accounts.readForUpdate(accountNumber);
        switch (read.status()) {
            case NORMAL -> {
                return read.record();
            }
            case NOT_FOUND -> press.show(press.form.accountNumber, "Account ID NOT found...");
            default -> {
                log.warn(read.result().logLine());
                press.show(press.form.accountNumber, "Unable to lookup Account...");
            }
        }
        return null;
    }

    /**
     * Writes back the account that was read for update. A failure shows its message on the form
     * as the transaction write left it: blank fields and a green message line when the transaction
     * was written, the user's input and a red message line when it was not.
     */
    private void writeAccountBack(AccountRecord account, KeyPress press) {
        FileResult rewritten = accounts.rewrite(account);
        switch (rewritten.status()) {
            case NORMAL -> { }
            case NOT_FOUND -> press.show(press.form.accountNumber, "Account ID NOT found...");
            default -> {
                log.warn(rewritten.logLine());
                press.show(press.form.accountNumber, "Unable to Update Account...");
            }
        }
    }

    /**
     * Looks up the card of the account in the card cross-reference and shows a message when the
     * lookup fails. An account with several cards is logged and reported as a failed read,
     * although the first of its cards was read.
     *
     * @return the card number found, or blank when the lookup failed (the original uses leftover
     *     memory content there)
     */
    private String cardNumberOf(String accountNumber, KeyPress press) {
        ReadResult<CardCrossReferenceRecord> read = cardCrossReferences.readByAccount(accountNumber);
        switch (read.status()) {
            case NORMAL -> { }
            case NOT_FOUND -> press.show(press.form.accountNumber, "Account ID NOT found...");
            default -> {
                log.warn(read.result().logLine());
                press.show(press.form.accountNumber, "Unable to lookup XREF AIX file...");
            }
        }
        return (read.found() ? read.record() : new CardCrossReferenceRecord()).getCardNumber();
    }

    /**
     * Shows a message when the search for the highest transaction id did not start.
     *
     * @return true when the search started
     */
    private boolean reportSearchStart(FileResult start, KeyPress press) {
        switch (start.status()) {
            case NORMAL -> {
                return true;
            }
            case NOT_FOUND -> press.show(press.form.accountNumber, "Transaction ID NOT found...");
            default -> {
                log.warn(start.logLine());
                press.show(press.form.accountNumber, TRANSACTION_LOOKUP_FAILED);
            }
        }
        return false;
    }

    /**
     * Shows the lookup-failed message when the highest transaction could not be read. An empty
     * file is not a failure; the first transaction id is then 1.
     *
     * @return true when the read worked or the file is empty
     */
    private boolean reportHighestIdRead(FileResult read, KeyPress press) {
        if (read.isNormal() || read.status() == FileStatus.END_OF_FILE) {
            return true;
        }
        log.warn(read.logLine());
        press.show(press.form.accountNumber, TRANSACTION_LOOKUP_FAILED);
        return false;
    }

    /**
     * Shows the result of writing the payment transaction. On success the three fields are
     * blanked and a green message gives the new transaction id; the message line stays green for
     * anything shown later in the same request. A failure shows its message in red and leaves the
     * fields as they are, including the balance just read.
     */
    private void reportTransactionWrite(AddNextResult added, KeyPress press) {
        switch (added.write().status()) {
            case NORMAL -> {
                press.blankFields();
                press.color = Message.Kind.SUCCESS;
                press.show(press.form.accountNumber,
                        "Payment successful.  Your Transaction ID is " + added.id() + ".");
            }
            case DUPLICATE_KEY, DUPLICATE_RECORD -> press.show(press.form.accountNumber, "Tran ID already exist...");
            default -> {
                log.warn(added.write().logLine());
                press.show(press.form.accountNumber, "Unable to Add Bill pay Transaction...");
            }
        }
    }
}
