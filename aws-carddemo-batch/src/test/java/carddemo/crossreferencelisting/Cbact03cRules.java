package carddemo.crossreferencelisting;

/**
 * The business rules of CBACT03C, which lists the card cross-reference file, one sentence each.
 * The checks of the comparison tests are labeled with them.
 */
public final class Cbact03cRules {

  public static final String A1 =
      "READXREF-A1: a run that completes prints START OF EXECUTION OF PROGRAM CBACT03C first and"
          + " END OF EXECUTION OF PROGRAM CBACT03C last, and ends with return code 0";

  public static final String B1 =
      "READXREF-B1: each cross-reference record is printed as its 50 characters as stored: card"
          + " number, 9-digit customer id, 11-digit account id, 14 unused characters";

  public static final String B2 =
      "READXREF-B2: each cross-reference record is printed twice, on two lines in a row"
          + " (kept as the original behaves)";

  public static final String B3 =
      "READXREF-B3: every record of the cross-reference file is printed, in ascending card-number"
          + " order, from the first record to the last";

  public static final String C1 =
      "READXREF-C1: a missing cross-reference file cancels the run: ERROR OPENING XREFFILE then"
          + " ABENDING PROGRAM are printed, no end line, and the return code is 231";
}
