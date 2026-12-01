package carddemo.accountlisting;

import carddemo.programs.RunResult;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * One run of CBACT01C in the program's own terms. The program reads the account file and writes
 * each account three times: a copy of the account to OUTFILE, five balance slots to ARRYFILE, and
 * a short and a long record to VBRCFILE.
 *
 * @param returnCode the program's return code
 * @param printedLines the lines printed to standard output, in order
 * @param accountCopies the OUTFILE records, in order
 * @param balanceSlots the ARRYFILE records, in order
 * @param vbrcLengths the length in bytes of each VBRCFILE record, in order
 * @param shortRecords the 12-byte VBRCFILE records, in order
 * @param longRecords the 39-byte VBRCFILE records, in order
 */
record AccountCopyRun(
    int returnCode,
    List<String> printedLines,
    List<AccountCopy> accountCopies,
    List<BalanceSlots> balanceSlots,
    List<Integer> vbrcLengths,
    List<ShortRecord> shortRecords,
    List<LongRecord> longRecords) {

  static final String START = "START OF EXECUTION OF PROGRAM CBACT01C";
  static final String END = "END OF EXECUTION OF PROGRAM CBACT01C";

  private static final int SHORT_LENGTH = 12;
  private static final int LONG_LENGTH = 39;

  static AccountCopyRun of(RunResult run) {
    List<Integer> lengths = new ArrayList<>();
    List<ShortRecord> shorts = new ArrayList<>();
    List<LongRecord> longs = new ArrayList<>();
    for (byte[] bytes : run.records("VBRCFILE")) {
      lengths.add(bytes.length);
      if (bytes.length == SHORT_LENGTH) {
        shorts.add(ShortRecord.of(bytes));
      } else if (bytes.length == LONG_LENGTH) {
        longs.add(LongRecord.of(bytes));
      }
    }
    return new AccountCopyRun(
        run.returnCode(),
        run.printedLines(),
        run.records("OUTFILE").stream().map(AccountCopy::of).toList(),
        run.records("ARRYFILE").stream().map(BalanceSlots::of).toList(),
        List.copyOf(lengths),
        List.copyOf(shorts),
        List.copyOf(longs));
  }

  /** The OUTFILE record at this position, counting from 1. */
  AccountCopy accountCopy(int position) {
    return at(accountCopies, position, "OUTFILE record");
  }

  /** The ARRYFILE record at this position, counting from 1. */
  BalanceSlots balanceSlots(int position) {
    return at(balanceSlots, position, "ARRYFILE record");
  }

  /** The short VBRCFILE record of the account at this position, counting from 1. */
  ShortRecord shortRecord(int position) {
    return at(shortRecords, position, "short VBRCFILE record");
  }

  /** The long VBRCFILE record of the account at this position, counting from 1. */
  LongRecord longRecord(int position) {
    return at(longRecords, position, "long VBRCFILE record");
  }

  private static <T> T at(List<T> records, int position, String what) {
    if (position < 1 || position > records.size()) {
      throw new IllegalArgumentException(
          "there is no " + what + " " + position + ": the run wrote " + records.size());
    }
    return records.get(position - 1);
  }

  private static BigDecimal amount(BigDecimal value) {
    return value.setScale(2, RoundingMode.UNNECESSARY);
  }

  /**
   * One OUTFILE record: the account as copied.
   *
   * @param reissueDate the first eight characters of the reissue date field; the program does not
   *     set the two after them
   * @param cycleDebit the cycle debit, or null when the field does not hold a number, as on the
   *     first account of a run, whose field keeps what the empty record held
   */
  record AccountCopy(
      long accountId,
      String status,
      BigDecimal balance,
      BigDecimal creditLimit,
      BigDecimal cashCreditLimit,
      String openDate,
      String expiryDate,
      String reissueDate,
      BigDecimal cycleCredit,
      BigDecimal cycleDebit,
      String groupId) {

    static AccountCopy of(byte[] bytes) {
      AccountExtractLayout record = new AccountExtractLayout();
      record.set(bytes);
      BigDecimal debit;
      try {
        debit = amount(record.cycleDebit().get());
      } catch (IllegalArgumentException notANumber) {
        debit = null;
      }
      return new AccountCopy(
          record.accountNumber().get().longValueExact(),
          record.activeStatus().get(),
          amount(record.currentBalance().get()),
          amount(record.creditLimit().get()),
          amount(record.cashCreditLimit().get()),
          record.openDate().get(),
          record.expirationDate().get(),
          record.reissueDate().get().substring(0, 8),
          amount(record.cycleCredit().get()),
          debit,
          record.disclosureGroup().get());
    }
  }

  /** One ARRYFILE record: the account number and five slots of a balance and a debit. */
  record BalanceSlots(long accountId, List<Slot> slots) {

    static BalanceSlots of(byte[] bytes) {
      BalanceTableLayout record = new BalanceTableLayout();
      record.set(bytes);
      List<Slot> slots = new ArrayList<>();
      for (int i = 0; i < 5; i++) {
        BalanceTableLayout.Entry slot = record.entries().get(i);
        slots.add(
            new Slot(amount(slot.balance().get()), amount(slot.cycleDebit().get())));
      }
      return new BalanceSlots(record.accountNumber().get().longValueExact(), List.copyOf(slots));
    }

    /** The slot at this position, counting from 1. */
    Slot slot(int position) {
      return at(slots, position, "slot");
    }
  }

  /** One slot of an ARRYFILE record. */
  record Slot(BigDecimal balance, BigDecimal debit) {}

  /** The short VBRCFILE record: account number and status. */
  record ShortRecord(long accountId, String status) {

    static ShortRecord of(byte[] bytes) {
      AccountStatusEntryLayout record = new AccountStatusEntryLayout();
      record.set(bytes);
      return new ShortRecord(
          record.accountNumber().get().longValueExact(), record.activeStatus().get());
    }
  }

  /** The long VBRCFILE record: account number, balance, credit limit and reissue year. */
  record LongRecord(long accountId, BigDecimal balance, BigDecimal creditLimit, String reissueYear) {

    static LongRecord of(byte[] bytes) {
      AccountSummaryLayout record = new AccountSummaryLayout();
      record.set(bytes);
      return new LongRecord(
          record.accountNumber().get().longValueExact(),
          amount(record.currentBalance().get()),
          amount(record.creditLimit().get()),
          record.reissueYear().get());
    }
  }
}
