package carddemo.statements;

import java.util.ArrayList;
import java.util.List;

/**
 * How a {@link Statement} is laid out as HTML: a complete document for each statement, one line
 * to a record, in the bank's fixed markup. It shows the statement's fields at their fixed widths,
 * so the account number in the heading is followed by nine spaces. Two cuts shorten what is
 * shown: a name or address line ends at its first double space ({@link #upToFirstDoubleSpace}),
 * and a stored value ends at its first "*" ({@link #upToFirstStar}).
 */
final class HtmlStatement {

  private static final List<String> DOCUMENT_START = """
      <!DOCTYPE html>
      <html lang="en">
      <head>
      <meta charset="utf-8">
      <title>HTML Table Layout</title>
      </head>
      <body style="margin:0px;">
      <table  align="center" frame="box" style="width:70%; font:12px Segoe UI,sans-serif;">
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#1d1d96b3;">
      """.lines().toList();

  private static final List<String> BANK_CELL = """
      </td>
      </tr>
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#FFAF33;">
      <p style="font-size:16px">Bank of XYZ</p>
      <p>410 Terry Ave N</p>
      <p>Seattle WA 99999</p>
      </td>
      </tr>
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#f2f2f2;">
      """.lines().toList();

  private static final List<String> BASIC_DETAILS_HEADING = """
      </td>
      </tr>
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#33FFD1; text-align:center;">
      <p style="font-size:16px">Basic Details</p>
      </td>
      </tr>
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#f2f2f2;">
      """.lines().toList();

  private static final List<String> TRANSACTION_TABLE_HEADING = """
      </td>
      </tr>
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#33FFD1; text-align:center;">
      <p style="font-size:16px">Transaction Summary</p>
      </td>
      </tr>
      <tr>
      <td style="width:25%; padding:0px 5px; background-color:#33FF5E; text-align:left;">
      <p style="font-size:16px">Tran ID</p>
      </td>
      <td style="width:55%; padding:0px 5px; background-color:#33FF5E; text-align:left;">
      <p style="font-size:16px">Tran Details</p>
      </td>
      <td style="width:20%; padding:0px 5px; background-color:#33FF5E; text-align:right;">
      <p style="font-size:16px">Amount</p>
      </td>
      </tr>
      """.lines().toList();

  private static final String ID_CELL =
      "<td style=\"width:25%; padding:0px 5px; background-color:#f2f2f2; text-align:left;\">";
  private static final String DESCRIPTION_CELL =
      "<td style=\"width:55%; padding:0px 5px; background-color:#f2f2f2; text-align:left;\">";
  private static final String AMOUNT_CELL =
      "<td style=\"width:20%; padding:0px 5px; background-color:#f2f2f2; text-align:right;\">";

  private static final List<String> DOCUMENT_END = """
      <tr>
      <td colspan="3" style="padding:0px 5px;background-color:#1d1d96b3;">
      <h3>End of Statement</h3>
      </td>
      </tr>
      </table>
      </body>
      </html>
      """.lines().toList();

  // The original shows the first 50 of the name's 75 columns.
  private static final int SHOWN_NAME_WIDTH = 50;
  // Name and address lines end in two spaces before the closing tag.
  private static final String ADDRESS_LINE_END = "  </p>";

  private HtmlStatement() {}

  /**
   * The start of the document, up to the customer's address: the heading with the account number
   * in its whole field, so nine spaces follow it, the bank's name and address, and the opening of
   * the customer's cell.
   */
  static List<String> opening(Statement statement) {
    List<String> lines = new ArrayList<>(DOCUMENT_START);
    lines.add("<h3>Statement for Account Number: " + statement.accountNumber() + "</h3>");
    lines.addAll(BANK_CELL);
    return List.copyOf(lines);
  }

  /**
   * The customer's name and address, the account's basic details and the headings of the
   * transaction table.
   */
  static List<String> heading(Statement statement) {
    List<String> lines = new ArrayList<>(nameAndAddress(statement));
    lines.addAll(BASIC_DETAILS_HEADING);
    lines.addAll(basicDetails(statement));
    lines.addAll(TRANSACTION_TABLE_HEADING);
    return List.copyOf(lines);
  }

  /** One transaction's table row: id, description and amount, each in its own cell. */
  static List<String> transactionRow(Statement.Entry entry) {
    return List.of(
        "<tr>",
        ID_CELL,
        paragraph(upToFirstStar(entry.id())),
        "</td>",
        DESCRIPTION_CELL,
        paragraph(upToFirstStar(entry.description())),
        "</td>",
        AMOUNT_CELL,
        paragraph(entry.amount()),
        "</td>",
        "</tr>");
  }

  /** The closing row, "End of Statement", and the end of the document. */
  static List<String> footer() {
    return DOCUMENT_END;
  }

  /**
   * A name or address line cut at its first double space, as the original cuts it. A full name
   * ends where its padding starts, but "Mary  Smith ", a name with no middle name, shows as "Mary",
   * and an address line with two spaces inside it loses what follows them.
   */
  private static String upToFirstDoubleSpace(String line) {
    return upTo(line, "  ");
  }

  /**
   * A stored value (the account number, the FICO score, a transaction's id or its description)
   * cut at its first "*", as the original cuts it: "REFUND *PROMO" shows as "REFUND ". A value
   * with no "*" keeps the trailing spaces of its field.
   */
  private static String upToFirstStar(String storedValue) {
    return upTo(storedValue, "*");
  }

  private static List<String> nameAndAddress(Statement statement) {
    String shownName = statement.name().substring(0, SHOWN_NAME_WIDTH);
    List<String> lines = new ArrayList<>();
    lines.add("<p style=\"font-size:16px\">" + upToFirstDoubleSpace(shownName) + ADDRESS_LINE_END);
    for (String addressLine : statement.addressLines()) {
      lines.add("<p>" + upToFirstDoubleSpace(addressLine) + ADDRESS_LINE_END);
    }
    return lines;
  }

  private static List<String> basicDetails(Statement statement) {
    return List.of(
        paragraph("Account ID         : " + upToFirstStar(statement.accountNumber())),
        paragraph("Current Balance    : " + statement.balance()),
        paragraph("FICO Score         : " + upToFirstStar(statement.ficoScore())));
  }

  // Stored values go into the page as they are, without HTML escaping, as the original writes
  // them.
  private static String paragraph(String text) {
    return "<p>" + text + "</p>";
  }

  private static String upTo(String text, String end) {
    int found = text.indexOf(end);
    return found < 0 ? text : text.substring(0, found);
  }
}
