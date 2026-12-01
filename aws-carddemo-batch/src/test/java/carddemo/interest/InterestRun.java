package carddemo.interest;

import carddemo.programs.RunResult;
import carddemo.records.AccountLayout;
import carddemo.records.TransactionLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;

/**
 * One run of the monthly interest calculation, in its own terms: the return code, the lines it
 * printed, the interest transactions it wrote to TRANSACT and the accounts in ACCTFILE afterwards.
 * A file the test did not ask to see reads as empty.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines printed to standard output, in order
 * @param interestTransactions the interest transactions written, in order
 * @param accounts the account records after the run, in key order
 */
record InterestRun(
    int returnCode,
    List<String> printedLines,
    List<InterestTransaction> interestTransactions,
    List<Account> accounts) {

  /** The first line of every run. */
  static final String START = "START OF EXECUTION OF PROGRAM CBACT04C";

  /** The last line of a run that finishes normally. */
  static final String END = "END OF EXECUTION OF PROGRAM CBACT04C";

  /** The last line of a run that is canceled. */
  static final String ABENDING = "ABENDING PROGRAM";

  /** A printed category balance begins with its account number, type and category. */
  private static final Pattern BALANCE_LINE = Pattern.compile("\\d{11}[A-Z0-9 ]{2}\\d{4}.*", Pattern.DOTALL);

  static InterestRun of(RunResult run) {
    return new InterestRun(
        run.returnCode(),
        run.printedLines(),
        run.records("TRANSACT").stream().map(InterestTransaction::of).toList(),
        run.records("ACCTFILE").stream().map(Account::of).toList());
  }

  /** The interest transaction written in the given position, counting from 1. */
  InterestTransaction interestTransaction(int position) {
    if (position < 1 || position > interestTransactions.size()) {
      throw new AssertionError(
          "the run wrote " + interestTransactions.size() + " interest transactions, so none is number "
              + position);
    }
    return interestTransactions.get(position - 1);
  }

  /**
   * The amounts of the interest transactions written for the given account, the one their
   * description names, in order; empty when the run wrote none for it.
   */
  List<BigDecimal> interestAmountsOf(long accountNumber) {
    String description = String.format("Int. for a/c %011d", accountNumber);
    return interestTransactions.stream()
        .filter(interest -> interest.description().equals(description))
        .map(InterestTransaction::amount)
        .toList();
  }

  /** The account with the given number as the account file holds it after the run. */
  Account account(long number) {
    return accounts.stream()
        .filter(account -> account.number() == number)
        .findFirst()
        .orElseThrow(() -> new AssertionError("the account file holds no account " + number));
  }

  /**
   * The account number, transaction type and category (the first 17 characters) of each category
   * balance the run printed as it read it, in order.
   */
  List<String> balancesPrinted() {
    return printedLines.stream()
        .filter(line -> BALANCE_LINE.matcher(line).matches())
        .map(line -> line.substring(0, 17))
        .toList();
  }

  /** How many printed lines are exactly the given text. */
  long timesPrinted(String line) {
    return printedLines.stream().filter(line::equals).count();
  }

  /** One interest transaction as written to TRANSACT. */
  record InterestTransaction(
      String id,
      String type,
      int category,
      String source,
      String description,
      BigDecimal amount,
      long merchantId,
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
          record.categoryCode().get().intValueExact(),
          record.source().get().stripTrailing(),
          withoutUnusedBytes(record.description().get()),
          cents(record.amount().get()),
          record.merchantId().get().longValueExact(),
          record.merchantName().get().stripTrailing(),
          record.merchantCity().get().stripTrailing(),
          record.merchantZip().get().stripTrailing(),
          record.cardNumber().get(),
          record.originTimestamp().get(),
          record.processingTimestamp().get());
    }
  }

  /**
   * An account's status and figures as the account file holds them after the run.
   *
   * @param status Y for an active account, N for one that is not
   */
  record Account(
      long number, String status, BigDecimal currentBalance, BigDecimal cycleCredit, BigDecimal cycleDebit) {

    /** An active account with the given current balance, cycle credit and cycle debit. */
    static Account active(long number, String currentBalance, String cycleCredit, String cycleDebit) {
      return new Account(
          number, "Y", new BigDecimal(currentBalance), new BigDecimal(cycleCredit), new BigDecimal(cycleDebit));
    }

    /** An account that is not active, with the given current balance, cycle credit and cycle debit. */
    static Account inactive(long number, String currentBalance, String cycleCredit, String cycleDebit) {
      return new Account(
          number, "N", new BigDecimal(currentBalance), new BigDecimal(cycleCredit), new BigDecimal(cycleDebit));
    }

    static Account of(byte[] bytes) {
      AccountLayout record = new AccountLayout();
      record.set(bytes);
      return new Account(
          record.accountNumber().get().longValueExact(),
          record.activeStatus().get(),
          cents(record.currentBalance().get()),
          cents(record.cycleCredit().get()),
          cents(record.cycleDebit().get()));
    }
  }

  /** An amount of money as dollars and cents, so $0 reads as 0.00. */
  private static BigDecimal cents(BigDecimal amount) {
    return amount.setScale(2);
  }

  /** The text of a field the run fills only in part: what follows it is zero bytes or spaces. */
  private static String withoutUnusedBytes(String text) {
    int end = text.length();
    while (end > 0 && (text.charAt(end - 1) == '\u0000' || text.charAt(end - 1) == ' ')) {
      end--;
    }
    return text.substring(0, end);
  }
}
