package carddemo.transactionreport;

/**
 * The business rules of the daily transaction report (CBTRN03C, job TRANREPT), one sentence each,
 * as the checks of {@link CBTRN03CVerifyTest} label them.
 */
final class Cbtrn03cRules {

  private Cbtrn03cRules() {}

  static final String A1 =
      "TRANREPT-A1: the start and end dates are the first 10 and the 12th to 21st characters "
          + "of the date parameter record, printed as 'Reporting from <start> to <end>'";

  static final String A2 =
      "TRANREPT-A2: an empty date parameter file ends the run normally, with no 'Reporting "
          + "from' line and an empty report (kept as the original behaves)";

  static final String B1 =
      "TRANREPT-B1: a transaction is reported when the date part of its processing timestamp "
          + "is on or after the start date and on or before the end date, both dates included";

  static final String B2 =
      "TRANREPT-B2: the first transaction outside the date range ends the report: it and all "
          + "later ones are left out and no total line is written (kept as the original behaves)";

  static final String B3 =
      "TRANREPT-B3: with real dates as the date range, a transaction file with no records "
          + "gives an empty report, with no headers and no total lines (kept as the original "
          + "behaves)";

  static final String C1 =
      "TRANREPT-C1: a page total adds the signed amounts of the transaction lines since "
          + "the last page total; it is written at each page break and at the end, then reset to "
          + "zero";

  static final String C2 =
      "TRANREPT-C2: the grand total is the sum of all the page totals written, printed "
          + "once on the Grand Total line at the end of the report";

  static final String C3 =
      "TRANREPT-C3: when the card number changes, an Account Total line gives the sum of the "
          + "previous card's amounts, which then starts again at zero; page breaks do not reset it";

  static final String C4 =
      "TRANREPT-C4: at the end of the file the last transaction's amount is added again to "
          + "the final page total, and so to the grand total (kept as the original behaves)";

  static final String C5 =
      "TRANREPT-C5: the last card of the report never gets its Account Total line (kept as "
          + "the original behaves)";

  static final String C6 =
      "TRANREPT-C6: account totals follow the card number, so two cards of one account get two "
          + "Account Total lines (kept as the original behaves)";

  static final String D1 =
      "TRANREPT-D1: each page starts with four lines: one with 'DALYREPT', 'Daily "
          + "Transaction Report' and 'Date Range: <start> to <end>', a blank line, the column "
          + "headings, dashes";

  static final String D2 =
      "TRANREPT-D2: each reported transaction gets a line with its id, the card's account "
          + "number, type code and description, category code and description, source and amount";

  static final String D3 =
      "TRANREPT-D3: amounts print with thousands commas and two decimals; a transaction line "
          + "shows a minus sign only, a total line shows a plus or a minus sign";

  static final String D4 =
      "TRANREPT-D4: an amount or total of exactly zero prints as blanks, with no '.00' and no "
          + "sign (kept as the original behaves)";

  static final String D5 =
      "TRANREPT-D5: before a transaction line, if the count of report lines written so far "
          + "is a multiple of 20, a Page Total line, a dashes line and the page headers come "
          + "first";

  static final String D6 =
      "TRANREPT-D6: when an Account Total line and its dashes carry the line count past a "
          + "multiple of 20, the page runs on to the next multiple of 20 (kept as the original "
          + "behaves)";

  static final String D7 =
      "TRANREPT-D7: lines follow the transaction file's order; Account Total and dashes "
          + "lines come before the next card's line; the report ends Page Total, dashes, Grand "
          + "Total";

  static final String E1 =
      "TRANREPT-E1: a transaction whose card number is not in the card cross-reference "
          + "file cancels the run, printing 'INVALID CARD NUMBER : <card number>'";

  static final String E2 =
      "TRANREPT-E2: a transaction whose type code is not in the transaction type file cancels "
          + "the run, printing 'INVALID TRANSACTION TYPE : <type code>'";

  static final String E3 =
      "TRANREPT-E3: a transaction whose type and category are not in the transaction category "
          + "file cancels the run, printing 'INVALID TRAN CATG KEY : <type><category>'";

  static final String E4 =
      "TRANREPT-E4: an input file that cannot be opened cancels the run before any transaction "
          + "is read, printing a line 'ERROR OPENING ...' that names the file";

  static final String E5 =
      "TRANREPT-E5: a canceled run prints 'ABENDING PROGRAM', ends with return code 231 "
          + "and never prints its end line";

  static final String F1 =
      "TRANREPT-F1: the run prints 'START OF EXECUTION OF PROGRAM CBTRN03C' first and, when it "
          + "ends normally, 'END OF EXECUTION OF PROGRAM CBTRN03C' last, with return code 0";

  static final String F2 =
      "TRANREPT-F2: each reported transaction's record is printed in full as it is "
          + "reported, and before the closing totals the last amount and the page total so far "
          + "are printed";
}
