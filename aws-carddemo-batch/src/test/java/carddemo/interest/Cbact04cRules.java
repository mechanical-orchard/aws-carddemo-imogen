package carddemo.interest;

import java.util.Map;

/**
 * The requirements of the monthly interest calculation (program CBACT04C, job INTCALC), written in
 * EARS, the Easy Approach to Requirements Syntax: each sentence names the job and what it shall do,
 * and starts with when, while or if where the behavior depends on an event, a state or something
 * going wrong. Each check of a test is labeled with the requirement it shows, so a failure names
 * it. The page {@code docs/requirements/interest.md} is written from these constants and explains
 * the words they use.
 *
 * <p>A requirement that ends "(kept as the original behaves)" describes something the original
 * program does that looks unintended and that the Java does too, on purpose. One that ends
 * "(differs from the original)" describes something the Java does differently, on purpose. One
 * that ends "(changed from the original)" was changed after the Java replaced the original: the
 * requirement, and no longer the original, says what is right there.
 */
public final class Cbact04cRules {

  private Cbact04cRules() {}

  /** The heading of each group of requirements, by the letter in its id. */
  public static final Map<String, String> SECTIONS =
      Map.of(
          "A", "Starting a run",
          "B", "Choosing the rate",
          "C", "Calculating the interest",
          "D", "The interest transaction",
          "E", "Updating the account",
          "F", "Canceling a run",
          "G", "What a run prints",
          "H", "What the job reports");

  public static final String A1 =
      "INTCALC-A1: If the category-balance, card cross-reference, rate or account file"
          + " cannot be opened, then the interest job shall print a line starting `ERROR OPENING`"
          + " and cancel the run before the interest job reads any category balance.";

  public static final String A2 =
      "INTCALC-A2: If the rate file cannot be opened, then the interest job shall print"
          + " `ERROR OPENING DALY REJECTS FILE`, the name of a file the job does not use, spelled as"
          + " the original spells it. (kept as the original behaves)";

  public static final String A3 =
      "INTCALC-A3: When the interest job is launched without a run date, the interest job"
          + " shall use `2022071800` as the run date.";

  public static final String A4 =
      "INTCALC-A4: When the interest job is launched with a run date, the interest job"
          + " shall use that run date.";

  public static final String A5 =
      "INTCALC-A5: When the category-balance file holds no category balances, the interest"
          + " job shall write no interest transaction and change no account.";

  public static final String B1 =
      "INTCALC-B1: The interest job shall take each category balance's rate from the rate"
          + " file entry that matches the account's rate group, the balance's transaction type and"
          + " the balance's category, all three together.";

  public static final String B2 =
      "INTCALC-B2: When the account's rate group has no rate for a category balance's"
          + " transaction type and category, the interest job shall use the `DEFAULT` rate group's"
          + " rate for that transaction type and category.";

  public static final String B3 =
      "INTCALC-B3: When a category balance's rate is zero, the interest job shall write no"
          + " interest transaction for that category balance.";

  public static final String C1 =
      "INTCALC-C1: The interest job shall calculate a category balance's monthly interest"
          + " as the balance times its rate, divided by 1200 (the rate is a yearly percentage: 100"
          + " for the percentage, 12 for the month).";

  public static final String C2 =
      "INTCALC-C2: The interest job shall drop any part of a cent from the monthly"
          + " interest, cutting toward zero for a negative amount as for a positive one.";

  public static final String C3 =
      "INTCALC-C3: While a category balance or its rate is negative, the interest job shall"
          + " calculate the monthly interest in the same way, so the interest is negative when"
          + " exactly one of the two is negative. (kept as the original behaves)";

  public static final String C4 =
      "INTCALC-C4: The interest job shall total an account's interest as the sum of the"
          + " monthly interest of that account's category balances only, each already cut to the"
          + " cent.";

  public static final String C5 =
      "INTCALC-C5: While an account is not active, the interest job shall charge interest"
          + " on it and update it exactly as for an active account. (kept as the original behaves)";

  public static final String D1 =
      "INTCALC-D1: The interest job shall write one interest transaction, for the category"
          + " balance's monthly interest, for each category balance whose rate is not zero.";

  public static final String D2 =
      "INTCALC-D2: The interest job shall give each interest transaction an id made of the"
          + " first ten characters of the run date and a six-digit number that counts the run's"
          + " interest transactions from `000001`, in the order they are written.";

  public static final String D3 =
      "INTCALC-D3: The interest job shall write every interest transaction with type `01`,"
          + " category `5`, source `System`, description `Int. for a/c ` followed by the eleven-"
          + "digit account number, merchant id `0`, and blank merchant name, city and zip code.";

  public static final String D4 =
      "INTCALC-D4: The interest job shall set both timestamps of an interest transaction to"
          + " the current date and time, written as `YYYY-MM-DD-HH.MM.SS.hh0000`, where `hh` is"
          + " hundredths of a second.";

  public static final String D5 =
      "INTCALC-D5: When a category balance's rate is not zero and its monthly interest"
          + " comes to $0.00, the interest job shall write an interest transaction for $0.00."
          + " (kept as the original behaves)";

  public static final String D6 =
      "INTCALC-D6: The interest job shall put on each interest transaction the card number"
          + " the card cross-reference holds for the account.";

  public static final String D7 =
      "INTCALC-D7: When a date and time is supplied at launch, the interest job shall set"
          + " both timestamps of every interest transaction to that date and time, with hundredths"
          + " `00`, in place of the current date and time.";

  public static final String E1 =
      "INTCALC-E1: When the interest job reads a category balance for a different account"
          + " than the one before, the interest job shall add the earlier account's interest total"
          + " to that account's current balance.";

  public static final String E2 =
      "INTCALC-E2: When the interest job has read the last category balance, the interest"
          + " job shall update the account that balance belongs to: the interest total of that"
          + " account is added to its current balance, and its cycle credit and cycle debit are"
          + " set to zero. (changed from the original)";

  public static final String E3 =
      "INTCALC-E3: When the interest job adds an account's interest total to its current"
          + " balance, the interest job shall set that account's cycle credit and cycle debit to"
          + " zero, even when the interest total is zero.";

  public static final String E4 =
      "INTCALC-E4: The interest job shall not change an account that has no category"
          + " balance.";

  public static final String F1 =
      "INTCALC-F1: If a category balance names an account the account file does not hold,"
          + " then the interest job shall print `ACCOUNT NOT FOUND: ` followed by the account"
          + " number, then `ERROR READING ACCOUNT FILE`, and cancel the run.";

  public static final String F2 =
      "INTCALC-F2: If the card cross-reference holds no card for an account that has"
          + " category balances, then the interest job shall print `ACCOUNT NOT FOUND: ` followed"
          + " by the account number, then `ERROR READING XREF FILE`, and cancel the run.";

  public static final String F3 =
      "INTCALC-F3: If the card cross-reference holds more than one card for an account that"
          + " has category balances, then the interest job shall print `ERROR READING XREF FILE`,"
          + " without an `ACCOUNT NOT FOUND` line, and cancel the run. (kept as the original"
          + " behaves)";

  public static final String F4 =
      "INTCALC-F4: If neither the account's rate group nor the `DEFAULT` rate group has a"
          + " rate for a category balance's transaction type and category, then the interest job"
          + " shall print `ERROR READING DEFAULT DISCLOSURE GROUP` and cancel the run.";

  public static final String F5 =
      "INTCALC-F5: When the interest job cancels a run, the interest job shall print"
          + " `ABENDING PROGRAM` as its last line, without printing the `END OF EXECUTION` line,"
          + " and end with return code 231.";

  public static final String F6 =
      "INTCALC-F6: When the interest job cancels a run, the interest job shall leave every"
          + " account as it was before the run and produce no interest transaction file. (differs"
          + " from the original)";

  public static final String G1 =
      "INTCALC-G1: When a run starts, the interest job shall print `START OF EXECUTION OF"
          + " PROGRAM CBACT04C`.";

  public static final String G2 =
      "INTCALC-G2: When the interest job reads a category balance, the interest job shall"
          + " print that category balance's record on a line of its own.";

  public static final String G3 =
      "INTCALC-G3: When the interest job has processed every category balance without"
          + " canceling the run, the interest job shall print `END OF EXECUTION OF PROGRAM"
          + " CBACT04C` and end with return code 0.";

  public static final String G4 =
      "INTCALC-G4: When the account's rate group has no rate for a category balance's"
          + " transaction type and category, the interest job shall print `DISCLOSURE GROUP RECORD"
          + " MISSING`, then `TRY WITH DEFAULT GROUP CODE`.";

  public static final String H1 =
      "INTCALC-H1: When the interest program ends with return code 0, the interest job"
          + " shall report the run as completed.";

  public static final String H2 =
      "INTCALC-H2: If the interest program ends with a return code other than 0, then the"
          + " interest job shall report the run as failed.";

  public static final String H3 =
      "INTCALC-H3: If the interest program stops with an error it does not handle, then the"
          + " interest job shall report the run as failed.";
}
