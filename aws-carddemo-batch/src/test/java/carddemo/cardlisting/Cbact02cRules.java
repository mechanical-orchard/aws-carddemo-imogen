package carddemo.cardlisting;

/**
 * The business rules of CBACT02C, which prints every card of the card file. Each constant labels
 * the checks that show its rule, in the comparison tests and in the job's integration test.
 */
public final class Cbact02cRules {

  private Cbact02cRules() {}

  public static final String A1 =
      "READCARD-A1: a run prints START OF EXECUTION OF PROGRAM CBACT02C first and, once every card"
          + " is printed, END OF EXECUTION OF PROGRAM CBACT02C last, returning 0";

  public static final String B1 =
      "READCARD-B1: each card is printed as one line holding its whole 150-character record as"
          + " stored, blank number fields left blank, nothing reformatted or dropped";

  public static final String B2 =
      "READCARD-B2: cards are printed in ascending card-number order, the order the card file is"
          + " keyed in, whatever order they were added in";

  public static final String B3 =
      "READCARD-B3: each card's three-digit security code is printed in clear on the run's output,"
          + " along with the rest of its record (kept as the original behaves)";

  public static final String C1 =
      "READCARD-C1: a card file that cannot be opened cancels the run: ERROR OPENING CARDFILE then"
          + " ABENDING PROGRAM are printed, no end line, return code 231";
}
