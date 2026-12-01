package carddemo.transactionreport;

import carddemo.records.Transaction;

/**
 * The days the report covers, from its start date to its end date, both included, each written as
 * ten characters such as 2022-01-01. They are compared as text with the date a transaction was
 * processed, so the time of day plays no part: with the period 2022-01-01 to 2022-07-06, a
 * transaction processed at 2022-07-06-23.59.59.000000 is within it, and one processed at
 * 2022-07-07-00.00.00.000000 is not.
 */
record ReportingPeriod(String startDate, String endDate) {

  /**
   * Whether the transaction was processed within the period. The dates are compared as the text
   * they are, in Unicode order, so dates that are not dates compare too: a blank date comes before
   * every real one.
   */
  boolean includes(Transaction transaction) {
    String processed = transaction.processingDate();
    return processed.compareTo(startDate) >= 0 && processed.compareTo(endDate) <= 0;
  }
}
