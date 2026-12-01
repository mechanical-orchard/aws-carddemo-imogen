package carddemo.statements;

import static carddemo.statements.AmountFormat.LEADING_SPACES;
import static carddemo.statements.AmountFormat.LEADING_ZEROS;

import carddemo.records.Account;
import carddemo.records.Customer;
import carddemo.records.Transaction;
import java.math.BigDecimal;
import java.util.List;

/**
 * One card's statement, and what it contains: the customer's name and address, the account's
 * number and balance, the customer's FICO score, and the card's transactions with their total.
 * Each value is given as the statement shows it, in a field of fixed width: cut to the width, or
 * padded with spaces to fill it. {@link TextStatement} and {@link HtmlStatement} lay out these
 * same fields, each in its own way.
 */
record Statement(Customer customer, Account account, List<CardTransaction> transactions) {

  private static final int NAME_WIDTH = 75;
  private static final int ADDRESS_LINE_WIDTH = 50;
  // The city line fills a whole text statement line.
  private static final int CITY_LINE_WIDTH = TextStatement.LINE_WIDTH;
  // The account number and the FICO score each sit in 20 columns.
  private static final int DETAIL_WIDTH = 20;
  /** The id column is as wide as a transaction id. */
  static final int ID_WIDTH = Transaction.ID_LENGTH;
  /** The description is cut to fit beside the id in a text statement line. */
  static final int DESCRIPTION_WIDTH = 49;

  Statement {
    transactions = List.copyOf(transactions);
  }

  /**
   * One transaction as a statement lists it: its id, the first 49 characters of its description,
   * and its amount with leading spaces.
   */
  record Entry(String id, String description, String amount) {

    static Entry of(CardTransaction transaction) {
      return new Entry(
          inField(transaction.id(), ID_WIDTH),
          inField(transaction.description(), DESCRIPTION_WIDTH),
          LEADING_SPACES.format(transaction.amount()));
    }
  }

  /**
   * The customer's name in 75 columns: first, middle and last name, each up to its first space
   * and each followed by one space, as the original joins them. A blank middle name leaves two
   * spaces, and a name with a space in it keeps only its first word: Mary Ann, blank, Smith gives
   * "Mary  Smith " and its padding.
   */
  String name() {
    return inField(
        firstWord(customer.firstName()) + " " + firstWord(customer.middleName()) + " "
            + firstWord(customer.lastName()) + " ",
        NAME_WIDTH);
  }

  /** The three address lines: lines 1 and 2 in 50 columns each, then the city line in 80. */
  List<String> addressLines() {
    return List.of(
        inField(customer.addressLine1(), ADDRESS_LINE_WIDTH),
        inField(customer.addressLine2(), ADDRESS_LINE_WIDTH),
        inField(cityLine(), CITY_LINE_WIDTH));
  }

  /** The account number's stored characters in 20 columns, so nine spaces follow them. */
  String accountNumber() {
    return inField(account.number().value(), DETAIL_WIDTH);
  }

  /** The account's current balance with leading zeros, read from the account on each call. */
  String balance() {
    return LEADING_ZEROS.format(account.currentBalance());
  }

  /** The FICO score's three stored characters in 20 columns. */
  String ficoScore() {
    return inField(customer.ficoCreditScoreAsStored(), DETAIL_WIDTH);
  }

  /**
   * The sum of the transactions' amounts, with leading spaces. The sum is exact however large it
   * grows: $12.25 and -$50.00 make -$37.75. The field shows only nine whole digits of it.
   */
  String total() {
    BigDecimal sum = transactions.stream()
        .map(CardTransaction::amount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    return LEADING_SPACES.format(sum);
  }

  /** The value in a field of the width: cut to it, or padded with spaces to fill it. */
  static String inField(String value, int width) {
    return value.length() >= width
        ? value.substring(0, width)
        : value + " ".repeat(width - value.length());
  }

  /**
   * The last line of the address: the city, which the customer record holds as its third address
   * line, then state, country and zip, each up to its first space and each followed by one space.
   * A blank city leaves a leading space: blank, CA, USA, 90210 gives " CA USA 90210 ".
   */
  private String cityLine() {
    return firstWord(customer.addressLine3()) + " " + firstWord(customer.stateCode()) + " "
        + firstWord(customer.countryCode()) + " " + firstWord(customer.zipCode()) + " ";
  }

  private static String firstWord(String text) {
    int space = text.indexOf(' ');
    return space < 0 ? text : text.substring(0, space);
  }
}
