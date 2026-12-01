package carddemo.accountlisting;

import carddemo.records.Account;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

/**
 * An account's balance table: its number and five entries, each a balance and a cycle debit, in a
 * fixed-width record of 110 bytes. The first two entries carry the account's current balance; the
 * debits and the third entry's balance are sample figures that show how the table is laid out,
 * and the last two entries are empty.
 */
record BalanceTable(BigInteger accountNumber, List<Entry> entries) {

  private static final int ENTRY_COUNT = 5;

  // An empty entry holds a zero balance and a zero debit.
  private static final Entry EMPTY_ENTRY = new Entry(BigDecimal.ZERO, BigDecimal.ZERO);

  /** One entry of the table: a balance and a cycle debit. */
  record Entry(BigDecimal balance, BigDecimal cycleDebit) {}

  /** A table has exactly five entries; they are kept as an unmodifiable copy. */
  BalanceTable {
    if (entries.size() != ENTRY_COUNT) {
      throw new IllegalArgumentException(
          "A balance table has " + ENTRY_COUNT + " entries, not " + entries.size());
    }
    entries = List.copyOf(entries);
  }

  /**
   * The account's balance table: its current balance with the sample debits 1005.00 and 1525.00,
   * then the sample balance -1025.00 with the debit -2500.00, then two empty entries.
   */
  static BalanceTable of(Account account) {
    BigInteger accountNumber = account.number().numericValue();
    BigDecimal balance = account.currentBalance();
    return new BalanceTable(accountNumber, List.of(
        new Entry(balance, new BigDecimal("1005.00")),
        new Entry(balance, new BigDecimal("1525.00")),
        new Entry(new BigDecimal("-1025.00"), new BigDecimal("-2500.00")),
        EMPTY_ENTRY,
        EMPTY_ENTRY));
  }

  /** The table as its file holds it. */
  byte[] toBytes() {
    var layout = new BalanceTableLayout();
    layout.accountNumber().set(accountNumber);
    for (int i = 0; i < ENTRY_COUNT; i++) {
      Entry entry = entries.get(i);
      BalanceTableLayout.Entry entryLayout = layout.entries().get(i);
      entryLayout.balance().set(entry.balance());
      entryLayout.cycleDebit().set(entry.cycleDebit());
    }
    return layout.getBytes();
  }
}
