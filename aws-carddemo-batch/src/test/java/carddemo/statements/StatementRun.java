package carddemo.statements;

import carddemo.programs.RunResult;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/**
 * One run of the statement program, in its own terms: its return code, what it printed, and the
 * statements it wrote, one text statement and one HTML page per card.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines printed to standard output, in order
 * @param textStatements the text statements in the STMTFILE file, in the order written
 * @param htmlStatements the HTML pages in the HTMLFILE file, in the order written
 */
record StatementRun(
    int returnCode,
    List<String> printedLines,
    List<TextStatement> textStatements,
    List<HtmlStatement> htmlStatements) {

  /** The text statement file. */
  static final String STMTFILE = "STMTFILE";

  /** The HTML statement file. */
  static final String HTMLFILE = "HTMLFILE";

  /** The first line of a text statement. */
  static final String START_OF_STATEMENT =
      "*******************************START OF STATEMENT*******************************";

  /** The last line of a text statement. */
  static final String END_OF_STATEMENT =
      "********************************END OF STATEMENT********************************";

  /** The first line of an HTML page. */
  static final String HTML_START = "<!DOCTYPE html>";

  /** The last line of an HTML page. */
  static final String HTML_END = "</html>";

  /** Both statement files are written in the mainframe's character set. */
  private static final Charset EBCDIC = Charset.forName("IBM037");

  static StatementRun of(RunResult run) {
    return new StatementRun(
        run.returnCode(),
        run.printedLines(),
        textStatements(lines(run.records(STMTFILE))),
        htmlStatements(lines(run.records(HTMLFILE))));
  }

  /** The text statement written in the given place, counting from 1. */
  TextStatement textStatement(int number) {
    if (number < 1 || number > textStatements.size()) {
      throw new IllegalArgumentException(
          "the run wrote " + textStatements.size() + " text statements, so there is no statement "
              + number);
    }
    return textStatements.get(number - 1);
  }

  /** The HTML page written in the given place, counting from 1. */
  HtmlStatement htmlStatement(int number) {
    if (number < 1 || number > htmlStatements.size()) {
      throw new IllegalArgumentException(
          "the run wrote " + htmlStatements.size() + " HTML pages, so there is no page " + number);
    }
    return htmlStatements.get(number - 1);
  }

  /**
   * One text statement, from its START OF STATEMENT line to its END OF STATEMENT line, each line
   * without the spaces that pad it to 80 characters.
   */
  record TextStatement(List<String> lines) {

    /** Lines before the first transaction line: banner, name and address, details, headings. */
    private static final int TRANSACTIONS_START = 16;

    /** Lines after the last transaction line: a rule, the Total EXP: line, the end banner. */
    private static final int AFTER_TRANSACTIONS = 3;

    String nameLine() {
      return lines.get(1);
    }

    String addressLine1() {
      return lines.get(2);
    }

    String addressLine2() {
      return lines.get(3);
    }

    String cityLine() {
      return lines.get(4);
    }

    String accountIdLine() {
      return lines.get(8);
    }

    String balanceLine() {
      return lines.get(9);
    }

    String ficoScoreLine() {
      return lines.get(10);
    }

    /** The transaction lines, in the order printed. */
    List<TransactionLine> transactions() {
      return lines.subList(TRANSACTIONS_START, lines.size() - AFTER_TRANSACTIONS).stream()
          .map(TransactionLine::new)
          .toList();
    }

    /** The transaction line printed in the given place, counting from 1. */
    TransactionLine transaction(int number) {
      List<TransactionLine> all = transactions();
      if (number < 1 || number > all.size()) {
        throw new IllegalArgumentException(
            "the statement has " + all.size() + " transaction lines, so there is no line "
                + number);
      }
      return all.get(number - 1);
    }

    /** The ids on the transaction lines, in the order printed. */
    List<String> transactionIds() {
      return transactions().stream().map(TransactionLine::id).toList();
    }

    /** The Total EXP: line. */
    String totalLine() {
      return lines.get(lines.size() - 2);
    }

    /** The figure on the Total EXP: line, as printed after the dollar sign, without spaces. */
    String total() {
      String line = totalLine();
      return line.substring(line.indexOf('$') + 1).strip();
    }
  }

  /** One transaction line of a text statement: id, description, and the amount after a "$". */
  record TransactionLine(String line) {

    String id() {
      return line.substring(0, 16);
    }

    /** The description as printed, without the spaces that pad it. */
    String description() {
      return line.substring(17, Math.min(line.length(), 66)).stripTrailing();
    }

    /** The amount as printed after the dollar sign, without spaces. */
    String amount() {
      return line.length() > 67 ? line.substring(67).strip() : "";
    }
  }

  /**
   * One HTML page, from its {@code <!DOCTYPE html>} line to its {@code </html>} line, each line
   * without the spaces that pad it to 100 characters.
   */
  record HtmlStatement(List<String> lines) {

    /** The whole page as one text, its lines joined by line breaks. */
    String text() {
      return String.join("\n", lines);
    }
  }

  private static List<String> lines(List<byte[]> records) {
    return records.stream().map(record -> new String(record, EBCDIC).stripTrailing()).toList();
  }

  private static List<TextStatement> textStatements(List<String> lines) {
    List<TextStatement> statements = new ArrayList<>();
    int start = -1;
    for (int i = 0; i < lines.size(); i++) {
      if (lines.get(i).equals(START_OF_STATEMENT)) {
        start = i;
      } else if (lines.get(i).equals(END_OF_STATEMENT) && start >= 0) {
        statements.add(new TextStatement(List.copyOf(lines.subList(start, i + 1))));
        start = -1;
      }
    }
    return List.copyOf(statements);
  }

  private static List<HtmlStatement> htmlStatements(List<String> lines) {
    List<HtmlStatement> pages = new ArrayList<>();
    int start = -1;
    for (int i = 0; i < lines.size(); i++) {
      if (lines.get(i).equals(HTML_START)) {
        start = i;
      } else if (lines.get(i).equals(HTML_END) && start >= 0) {
        pages.add(new HtmlStatement(List.copyOf(lines.subList(start, i + 1))));
        start = -1;
      }
    }
    return List.copyOf(pages);
  }
}
