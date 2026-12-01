package carddemo.accountlisting;

import carddemo.records.Account;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * The cycle debit an account extract carries. It is a sample figure, never the account's own
 * debit: an account with no debits this cycle is given 2525.00, and an account with debits carries
 * whatever the extract before it carried. So the extracts carry no figure at all until the first
 * account with no debits, and 2525.00 from then on. For example, accounts with debits of 150.00,
 * 0.00 and 1.00, read in that order, give extracts with no figure, 2525.00 and 2525.00. The
 * original never clears the extract's debit between accounts.
 */
enum ExtractCycleDebit {
  /** No figure: what every extract carries until the first account with no debits. */
  NONE,
  /** The sample debit, 2525.00. */
  SAMPLE;

  private static final BigDecimal SAMPLE_AMOUNT = new BigDecimal("2525.00");

  /**
   * The debit this account's extract carries, given that the extract before it carried this one:
   * {@code SAMPLE} when the account has no debits this cycle, otherwise this one unchanged.
   */
  ExtractCycleDebit carriedIntoExtractOf(Account account) {
    return hasNoCycleDebit(account) ? SAMPLE : this;
  }

  /** The figure the extract shows, or empty when it shows none. */
  Optional<BigDecimal> amount() {
    return this == SAMPLE ? Optional.of(SAMPLE_AMOUNT) : Optional.empty();
  }

  /**
   * Whether the account's debits this cycle read as zero, as a zero of either sign or a blank field
   * does. A debit that cannot be read as a figure, with a byte whose low half is above 9, counts
   * as none too.
   */
  private static boolean hasNoCycleDebit(Account account) {
    try {
      return account.cycleDebit().signum() == 0;
    } catch (IllegalArgumentException unreadable) {
      return true;
    }
  }
}
