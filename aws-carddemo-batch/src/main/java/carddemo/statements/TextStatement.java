package carddemo.statements;

import static carddemo.statements.Statement.DESCRIPTION_WIDTH;
import static carddemo.statements.Statement.ID_WIDTH;
import static carddemo.statements.Statement.inField;

import java.util.ArrayList;
import java.util.List;

/**
 * How a {@link Statement} is laid out as text: 80-column lines framed by rows of stars, with the
 * customer's name and address, the account's basic details and a summary of the card's
 * transactions with their total.
 */
final class TextStatement {

  /**
   * A text statement line is 80 columns wide. Every line is written padded with spaces to this
   * width, so a line need not hold its trailing spaces.
   */
  static final int LINE_WIDTH = 80;

  // "Tran Details" spans the description and the space and "$" either side of it.
  private static final int DETAILS_HEADING_WIDTH = 1 + DESCRIPTION_WIDTH + 1;
  // The total's label fills the columns of a transaction's id and description, and the space
  // between them, so that its "$" falls under theirs.
  private static final int TOTAL_LABEL_WIDTH = ID_WIDTH + 1 + DESCRIPTION_WIDTH;

  private static final String RULE = "-".repeat(LINE_WIDTH);
  private static final String COLUMN_HEADINGS = inField("Tran ID", ID_WIDTH)
      + inField("Tran Details", DETAILS_HEADING_WIDTH) + "  Tran Amount";
  private static final List<String> TRANSACTION_SUMMARY_HEADING =
      List.of(RULE, centered("TRANSACTION SUMMARY", ' '), RULE, COLUMN_HEADINGS, RULE);

  private TextStatement() {}

  /** The row of stars that opens a statement, with "START OF STATEMENT" in its middle. */
  static String opening() {
    return centered("START OF STATEMENT", '*');
  }

  /**
   * The customer's name and address, the account's basic details and the headings of the
   * transaction summary, between rules.
   */
  static List<String> heading(Statement statement) {
    List<String> lines = new ArrayList<>();
    lines.add(statement.name());
    lines.addAll(statement.addressLines());
    lines.addAll(basicDetails(statement));
    lines.addAll(TRANSACTION_SUMMARY_HEADING);
    return List.copyOf(lines);
  }

  /** One transaction: its id, its description cut to 49 characters, "$" and its amount. */
  static String transactionLine(Statement.Entry entry) {
    return entry.id() + " " + entry.description() + "$" + entry.amount();
  }

  /**
   * The closing lines: a rule, the total with its "$" under the amounts' "$", and the row of stars
   * that ends the statement.
   */
  static List<String> footer(Statement statement) {
    return List.of(
        RULE,
        inField("Total EXP:", TOTAL_LABEL_WIDTH) + "$" + statement.total(),
        centered("END OF STATEMENT", '*'));
  }

  private static List<String> basicDetails(Statement statement) {
    return List.of(
        RULE,
        centered("Basic Details", ' '),
        RULE,
        "Account ID         :" + statement.accountNumber(),
        "Current Balance    :" + statement.balance(),
        "FICO Score         :" + statement.ficoScore());
  }

  /**
   * The title in the middle of a line made of the fill character. The left side gets half of what
   * the title leaves, rounded down: "START OF STATEMENT" has 31 stars on each side.
   */
  private static String centered(String title, char fill) {
    int left = (LINE_WIDTH - title.length()) / 2;
    int right = LINE_WIDTH - title.length() - left;
    return String.valueOf(fill).repeat(left) + title + String.valueOf(fill).repeat(right);
  }
}
