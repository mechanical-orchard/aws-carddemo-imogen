package carddemo.posting;

/**
 * The business rules of the daily posting program CBTRN02C (job POSTTRAN), one sentence each. The
 * comparison tests label every check with the rule it shows.
 */
public final class Cbtrn02cRules {

  static final String A1 =
      "POSTTRAN-A1: a transaction that passes every check is posted; one that fails is only written"
          + " to the rejects file, and the run goes on with the next";

  static final String A2 =
      "POSTTRAN-A2: the processed total counts every record read from the daily file, rejected ones"
          + " included, and the rejected total counts the rejected ones";

  static final String A3 =
      "POSTTRAN-A3: the run ends with return code 4 when at least one transaction was rejected,"
          + " and with 0 when none was";

  static final String B1 =
      "POSTTRAN-B1: a transaction whose card is not in the card cross-reference file is rejected"
          + " with reason 100, INVALID CARD NUMBER FOUND, its account not looked up";

  static final String B2 =
      "POSTTRAN-B2: a transaction whose card is linked to an account that is not in the account"
          + " file is rejected with reason 101, ACCOUNT RECORD NOT FOUND";

  static final String B3 =
      "POSTTRAN-B3: a transaction is rejected with reason 102, OVERLIMIT TRANSACTION, if cycle"
          + " credit minus cycle debit plus its amount is over the limit; equal passes";

  static final String B4 =
      "POSTTRAN-B4: the limit check subtracts the negative cycle debit, so earlier payments count"
          + " toward the limit and the current balance is ignored (kept as the original behaves)";

  static final String B5 =
      "POSTTRAN-B5: a transaction over the limit and dated after the account's expiry is rejected"
          + " for the expiry alone, reason 103 (kept as the original behaves)";

  static final String B6 =
      "POSTTRAN-B6: a transaction is rejected with reason 103 when the date of its origination"
          + " timestamp is after the account's expiration date; that day itself passes";

  static final String B7 =
      "POSTTRAN-B7: a transaction is posted to an account whatever the account's active status; no"
          + " check looks at it (kept as the original behaves)";

  static final String C1 =
      "POSTTRAN-C1: a posted transaction copies the daily record's id, type, category, source,"
          + " description, amount, merchant, card number and origination time unchanged";

  public static final String C2 =
      "POSTTRAN-C2: a posted transaction's processing timestamp is the clock's date and time when"
          + " it is posted, as YYYY-MM-DD-HH.MM.SS, the hundredths and 0000";

  static final String C3 =
      "POSTTRAN-C3: the daily transactions need not be in id order: each posted transaction is"
          + " filed under its id, so the transaction file holds them in id order";

  static final String D1 =
      "POSTTRAN-D1: posting a transaction adds its amount, positive or negative, to the account's"
          + " current balance";

  static final String D2 =
      "POSTTRAN-D2: an amount of zero or more is added to the account's current cycle credit and a"
          + " negative amount to its current cycle debit";

  static final String D3 =
      "POSTTRAN-D3: the category balance posted to is the one for the card's account in the"
          + " cross-reference file, the transaction's type code and its category code";

  static final String D4 =
      "POSTTRAN-D4: when the account has no balance yet for that type and category one is created"
          + " holding the amount; otherwise the amount is added to the balance held";

  static final String E1 =
      "POSTTRAN-E1: a rejected transaction is written to the rejects file as the daily record"
          + " unchanged, then the four-digit reason code and the reason's description";

  static final String E2 =
      "POSTTRAN-E2: rejected transactions are written to the rejects file in the order the daily"
          + " file holds them";

  static final String F1 =
      "POSTTRAN-F1: the run is canceled with return code 231, before any transaction is"
          + " read, if the daily, cross-reference, account or category file cannot open";

  static final String F2 =
      "POSTTRAN-F2: a transaction whose id was already posted earlier in the same run cancels the"
          + " run at that transaction, with return code 231 and no totals printed";

  static final String G1 =
      "POSTTRAN-G1: a run prints START OF EXECUTION OF PROGRAM CBTRN02C first, the processed and"
          + " rejected totals as nine digits, then END OF EXECUTION OF PROGRAM CBTRN02C";

  static final String G2 =
      "POSTTRAN-G2: creating a category balance prints TCATBAL record not found for key : then the"
          + " account number, type code and category code, then .. Creating.";

  static final String G3 =
      "POSTTRAN-G3: a canceled run prints what failed, ERROR OPENING with the file's name or ERROR"
          + " WRITING TO TRANSACTION FILE, then ABENDING PROGRAM";

  private Cbtrn02cRules() {}
}
