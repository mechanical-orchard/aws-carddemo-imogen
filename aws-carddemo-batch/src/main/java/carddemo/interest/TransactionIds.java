package carddemo.interest;

import java.util.Locale;

/**
 * Numbers the interest transactions of one run. Each id is the run date followed by a six-digit
 * sequence number, counting the run's interest transactions from 000001 across all accounts: with
 * run date 2022071800, the third interest transaction of the run is 2022071800000003.
 */
final class TransactionIds {

  // The original reads a run date of ten characters, so of a longer one it uses the first ten.
  private static final int RUN_DATE_LENGTH = 10;

  private final String runDate;
  private int issued;

  /**
   * Numbers after the first ten characters of the run date: given 20220718001, the ids are
   * 2022071800000001, 2022071800000002. A shorter run date is used as given.
   */
  TransactionIds(String runDate) {
    this.runDate = firstTenCharactersOf(runDate);
  }

  /**
   * The next id. After 999,999 the sequence number takes a seventh digit; the transaction record
   * keeps the id's first 16 characters.
   */
  String next() {
    issued++;
    return runDate + String.format(Locale.ROOT, "%06d", issued);
  }

  private static String firstTenCharactersOf(String runDate) {
    if (runDate != null && runDate.length() > RUN_DATE_LENGTH) {
      return runDate.substring(0, RUN_DATE_LENGTH);
    }
    return runDate;
  }
}
