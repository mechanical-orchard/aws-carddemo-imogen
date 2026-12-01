package carddemo.customerlisting;

/**
 * The business rules of CBCUS01C, which prints every customer of the customer file, one sentence
 * each. The tests label each expected result with the rule it shows.
 */
final class Cbcus01cRules {

  static final String A1 =
      "READCUST-A1: a run prints START OF EXECUTION OF PROGRAM CBCUS01C first and END OF EXECUTION"
          + " OF PROGRAM CBCUS01C last, and returns 0 once the file is read";

  static final String B1 =
      "READCUST-B1: each customer is printed as one line holding its whole 500-character record as"
          + " stored, the customer number as nine digits with leading zeros";

  static final String B2 =
      "READCUST-B2: every customer is printed twice, on two lines one after the other (kept as the"
          + " original behaves)";

  static final String C1 =
      "READCUST-C1: customers are printed in ascending order of customer number, the key of the"
          + " customer file";

  static final String D1 =
      "READCUST-D1: when the customer file cannot be opened the run prints ERROR OPENING CUSTFILE"
          + " and ABENDING PROGRAM, prints no customer and no end line, and fails";

  private Cbcus01cRules() {}
}
