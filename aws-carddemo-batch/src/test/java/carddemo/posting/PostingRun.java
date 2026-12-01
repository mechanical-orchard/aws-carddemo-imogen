package carddemo.posting;

import carddemo.programs.RunResult;
import carddemo.records.AccountLayout;
import carddemo.records.CategoryBalanceLayout;
import carddemo.records.TransactionLayout;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * One run of the daily posting program CBTRN02C, in its own terms: the transactions it posted to
 * the transaction file, the ones it wrote to the rejects file, the accounts and category balances
 * as the run left them, what it printed and its return code.
 *
 * @param returnCode the program's return code
 * @param printedLines the lines the program printed, in order
 * @param postedTransactions the records of TRANFILE, in the file's order (by transaction id)
 * @param rejects the records of DALYREJS, in the order they were written
 * @param accounts the records of ACCTFILE, in the file's order
 * @param categoryBalances the records of TCATBALF, in the file's order
 */
record PostingRun(
    int returnCode,
    List<String> printedLines,
    List<PostedTransaction> postedTransactions,
    List<Reject> rejects,
    List<Account> accounts,
    List<CategoryBalance> categoryBalances) {

  static final String START = "START OF EXECUTION OF PROGRAM CBTRN02C";
  static final String END = "END OF EXECUTION OF PROGRAM CBTRN02C";
  static final String ABENDING = "ABENDING PROGRAM";

  private static final int DAILY_RECORD_LENGTH = 350;

  static PostingRun of(RunResult run) {
    return new PostingRun(
        run.returnCode(),
        run.printedLines(),
        run.records("TRANFILE").stream().map(PostedTransaction::of).toList(),
        run.records("DALYREJS").stream().map(Reject::of).toList(),
        run.records("ACCTFILE").stream().map(Account::of).toList(),
        run.records("TCATBALF").stream().map(CategoryBalance::of).toList());
  }

  /** The ids of the posted transactions, in the transaction file's order. */
  List<String> postedIds() {
    return postedTransactions.stream().map(PostedTransaction::id).toList();
  }

  /** The ids of the rejected transactions, in the order they were written. */
  List<String> rejectedIds() {
    return rejects.stream().map(Reject::transactionId).toList();
  }

  /** The posted transaction with this id. */
  PostedTransaction postedTransaction(String id) {
    return postedTransactions.stream()
        .filter(posted -> posted.id().equals(id))
        .findFirst()
        .orElseThrow(() -> new IllegalStateException(
            "no transaction " + id + " in TRANFILE after the run; it holds " + postedIds()));
  }

  /** The rejected transaction at this position in the rejects file, counting from 1. */
  Reject reject(int position) {
    if (position < 1 || position > rejects.size()) {
      throw new IllegalStateException(
          "no reject number " + position + " in DALYREJS after the run; it holds " + rejects.size());
    }
    return rejects.get(position - 1);
  }

  /** The account with this number, as the run left it. */
  Account account(long id) {
    return accounts.stream()
        .filter(account -> account.id() == id)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("no account " + id + " in ACCTFILE after the run"));
  }

  /** The category balance of this account, type code and category code, as the run left it. */
  CategoryBalance categoryBalance(long accountId, String typeCode, int categoryCode) {
    return categoryBalances.stream()
        .filter(balance -> balance.accountId() == accountId
            && balance.typeCode().equals(typeCode)
            && balance.categoryCode() == categoryCode)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException(
            "no category balance for account " + accountId + ", type " + typeCode + ", category "
                + categoryCode + " in TCATBALF after the run; it holds " + categoryBalances));
  }

  /** A transaction as posted to the transaction file. Text fields lose their trailing spaces. */
  record PostedTransaction(
      String id,
      String typeCode,
      int categoryCode,
      String source,
      String description,
      BigDecimal amount,
      long merchantId,
      String merchantName,
      String merchantCity,
      String merchantZip,
      String cardNumber,
      String originatedAt,
      String processedAt) {

    static PostedTransaction of(byte[] bytes) {
      TransactionLayout record = new TransactionLayout();
      record.set(bytes);
      return new PostedTransaction(
          text(record.id().get()),
          text(record.typeCode().get()),
          record.categoryCode().get().intValueExact(),
          text(record.source().get()),
          text(record.description().get()),
          record.amount().get(),
          record.merchantId().get().longValueExact(),
          text(record.merchantName().get()),
          text(record.merchantCity().get()),
          text(record.merchantZip().get()),
          text(record.cardNumber().get()),
          text(record.originTimestamp().get()),
          text(record.processingTimestamp().get()));
    }

    /** Every field of the transaction but its processing time. */
    DailyFields dailyFields() {
      return new DailyFields(
          id,
          typeCode,
          categoryCode,
          source,
          description,
          amount,
          merchantId,
          merchantName,
          merchantCity,
          merchantZip,
          cardNumber,
          originatedAt);
    }
  }

  /**
   * The fields a posted transaction shares with a daily record: all but the processing time. Text
   * fields have no trailing spaces.
   */
  record DailyFields(
      String id,
      String typeCode,
      int categoryCode,
      String source,
      String description,
      BigDecimal amount,
      long merchantId,
      String merchantName,
      String merchantCity,
      String merchantZip,
      String cardNumber,
      String originatedAt) {}

  /**
   * A transaction written to the rejects file: the daily record it came from, then the reason.
   *
   * @param transactionId the daily record's transaction id, without trailing spaces
   * @param cardNumber the daily record's card number, without trailing spaces
   * @param reasonCode the four-digit reason code, as a number
   * @param reasonDescription the reason's description, without trailing spaces
   * @param trailer what follows the daily record, the code and the description together, without
   *     trailing spaces
   */
  record Reject(
      String transactionId,
      String cardNumber,
      int reasonCode,
      String reasonDescription,
      String trailer) {

    static Reject of(byte[] bytes) {
      TransactionLayout daily = new TransactionLayout();
      daily.set(Arrays.copyOfRange(bytes, 0, DAILY_RECORD_LENGTH));
      RejectReasonLayout reason = new RejectReasonLayout();
      reason.set(Arrays.copyOfRange(bytes, DAILY_RECORD_LENGTH, bytes.length));
      return new Reject(
          text(daily.id().get()),
          text(daily.cardNumber().get()),
          reason.code().get().intValueExact(),
          text(reason.description().get()),
          text(reason.get()));
    }
  }

  /** An account's balances, as the run left them. */
  record Account(long id, BigDecimal currentBalance, BigDecimal cycleCredit, BigDecimal cycleDebit) {

    static Account of(byte[] bytes) {
      AccountLayout record = new AccountLayout();
      record.set(bytes);
      return new Account(
          record.accountNumber().get().longValueExact(),
          record.currentBalance().get(),
          record.cycleCredit().get(),
          record.cycleDebit().get());
    }
  }

  /** The balance of one account for one transaction type and category. */
  record CategoryBalance(long accountId, String typeCode, int categoryCode, BigDecimal balance) {

    static CategoryBalance of(byte[] bytes) {
      CategoryBalanceLayout record = new CategoryBalanceLayout();
      record.set(bytes);
      return new CategoryBalance(
          record.key().accountNumber().get().longValueExact(),
          text(record.key().typeCode().get()),
          record.key().categoryCode().get().intValueExact(),
          record.amount().get());
    }
  }

  private static String text(String field) {
    return field.stripTrailing();
  }
}
