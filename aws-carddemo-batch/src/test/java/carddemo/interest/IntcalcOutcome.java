package carddemo.interest;

import carddemo.records.AccountLayout;
import carddemo.records.TransactionLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What one INTCALC run leaves: its return code, the lines it printed, the interest transactions
 * it wrote and the account file afterwards.
 */
final class IntcalcOutcome {

    /** The length of one record of the interest transaction file. */
    static final int TRANSACTION_LENGTH = 350;

    /** One interest transaction as written. */
    record InterestTransaction(
            String id,
            String type,
            String category,
            String source,
            String description,
            BigDecimal amount,
            String merchantId,
            String merchantName,
            String merchantCity,
            String merchantZip,
            String cardNumber,
            String originTimestamp,
            String processingTimestamp) {

        static InterestTransaction of(byte[] bytes) {
            TransactionLayout record = new TransactionLayout();
            record.set(bytes);
            return new InterestTransaction(
                    record.id().get(),
                    record.typeCode().get(),
                    String.format("%04d", record.categoryCode().get()),
                    record.source().get().strip(),
                    // Only the first 24 characters of the description are set by the run.
                    record.description().get().substring(0, 24),
                    cents(record.amount().get()),
                    record.merchantId().get().toString(),
                    record.merchantName().get().strip(),
                    record.merchantCity().get().strip(),
                    record.merchantZip().get().strip(),
                    record.cardNumber().get(),
                    record.originTimestamp().get(),
                    record.processingTimestamp().get());
        }
    }

    /** An account's figures as the account file holds them after the run. */
    record Account(long number, BigDecimal currentBalance, BigDecimal cycleCredit, BigDecimal cycleDebit) {

        static Account of(byte[] bytes) {
            AccountLayout record = new AccountLayout();
            record.set(bytes);
            return new Account(
                    record.accountNumber().get().longValueExact(),
                    cents(record.currentBalance().get()),
                    cents(record.cycleCredit().get()),
                    cents(record.cycleDebit().get()));
        }
    }

    /** An amount of money as dollars and cents, so $0 reads as 0.00. */
    private static BigDecimal cents(BigDecimal amount) {
        return amount.setScale(2);
    }

    private final int returnCode;
    private final List<String> console;
    private final boolean transactionFileWritten;
    private final List<byte[]> transactions;
    private final Map<Long, byte[]> accounts;

    /** {@code transactionFile} is null when the run wrote no interest transaction file. */
    IntcalcOutcome(int returnCode, List<String> console, byte[] transactionFile, Map<Long, byte[]> accounts) {
        this.returnCode = returnCode;
        this.console = List.copyOf(console);
        this.transactionFileWritten = transactionFile != null;
        List<byte[]> records = new ArrayList<>();
        byte[] file = transactionFile != null ? transactionFile : new byte[0];
        for (int at = 0; at + TRANSACTION_LENGTH <= file.length; at += TRANSACTION_LENGTH) {
            records.add(Arrays.copyOfRange(file, at, at + TRANSACTION_LENGTH));
        }
        this.transactions = List.copyOf(records);
        this.accounts = new TreeMap<>(accounts);
    }

    int returnCode() {
        return returnCode;
    }

    /** The lines the run printed, in order. */
    List<String> console() {
        return console;
    }

    /** The interest transactions written, in order. */
    List<InterestTransaction> interestTransactions() {
        return transactions.stream().map(InterestTransaction::of).toList();
    }

    /** Whether the run left an interest transaction file at all. */
    boolean transactionFileWritten() {
        return transactionFileWritten;
    }

    /** The interest transaction records exactly as written, in order. */
    List<byte[]> transactionRecords() {
        return transactions.stream().map(byte[]::clone).toList();
    }

    /** Every account record after the run, in account number order. */
    List<byte[]> accountRecords() {
        return accounts.values().stream().map(byte[]::clone).toList();
    }

    /** The account's figures after the run. */
    Account account(long number) {
        return Account.of(accountRecord(number));
    }

    /** The account's whole record after the run. */
    byte[] accountRecord(long number) {
        byte[] record = accounts.get(number);
        if (record == null) {
            throw new AssertionError("account " + number + " is not in the account file after the run");
        }
        return record.clone();
    }
}
