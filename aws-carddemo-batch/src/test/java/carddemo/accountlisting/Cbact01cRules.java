package carddemo.accountlisting;

/**
 * The business rules of CBACT01C (job READACCT), which reads the account file and writes each
 * account to three files, one sentence each. The tests label every check with the rule it shows.
 */
final class Cbact01cRules {

  private Cbact01cRules() {}

  static final String A1 =
      "READACCT-A1: the run prints START OF EXECUTION OF PROGRAM CBACT01C first and END OF EXECUTION"
          + " OF PROGRAM CBACT01C last, and ends with return code 0";

  static final String B1 =
      "READACCT-B1: every account in the account file is written to all three output files, whatever"
          + " its status, balance or dates; an empty account file writes nothing";

  static final String B2 =
      "READACCT-B2: accounts are written in ascending account-number order, the order of the account"
          + " file's key";

  static final String C1 =
      "READACCT-C1: each OUTFILE record copies the account's number, status, balance, credit limit,"
          + " cash credit limit, open and expiry dates, cycle credit and group id, signs kept";

  static final String C2 =
      "READACCT-C2: OUTFILE carries the reissue date's characters 1-4, 6-7 and 9-10 as they stand,"
          + " so YYYY-MM-DD becomes YYYYMMDD; the date is not checked";

  static final String C3 =
      "READACCT-C3: an account whose cycle debit is zero is written to OUTFILE with a cycle debit of"
          + " 2525.00 (kept as the original behaves)";

  static final String C4 =
      "READACCT-C4: an account's own non-zero cycle debit is never written to OUTFILE; the field keeps"
          + " what the previous record left there (kept as the original behaves)";

  static final String D1 =
      "READACCT-D1: each ARRYFILE record holds the account number, and the account's balance in both"
          + " its first and its second slot";

  static final String D2 =
      "READACCT-D2: ARRYFILE slots one and two always carry debits 1005.00 and 1525.00, and slot three"
          + " a balance of -1025.00 and a debit of -2500.00 (kept as the original behaves)";

  static final String D3 =
      "READACCT-D3: ARRYFILE slots four and five always hold a zero balance and a zero debit";

  static final String E1 =
      "READACCT-E1: each account writes two VBRCFILE records, the 12-byte short record first and the"
          + " 39-byte long record second";

  static final String E2 =
      "READACCT-E2: the short VBRCFILE record holds the account number and status; the long one holds"
          + " the number, balance, credit limit and the reissue date's first four characters";

  static final String F1 =
      "READACCT-F1: for each account the run prints its eleven fields one per labeled line, a dashed"
          + " line, the two VBRCFILE records, then the account record as read";

  static final String G1 =
      "READACCT-G1: an account file that cannot be opened cancels the run: it prints ERROR OPENING"
          + " ACCTFILE then ABENDING PROGRAM and ends with return code 231";
}
