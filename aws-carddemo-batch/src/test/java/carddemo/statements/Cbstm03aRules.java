package carddemo.statements;

/** The business rules of the statement program that its tests check, one sentence each. */
final class Cbstm03aRules {

  static final String A1 =
      "CREASTMT-A1: a statement is written for every card in the cross-reference file, even one"
          + " with no transactions, and for no card missing from that file";

  static final String A2 =
      "CREASTMT-A2: statements are written in card-number order, the order of the cross-reference"
          + " file's key";

  static final String A3 =
      "CREASTMT-A3: statements are per card, not per account: an account with two cards gets two"
          + " statements, each with one card's transactions (kept as the original behaves)";

  static final String A4 =
      "CREASTMT-A4: a statement's name and address come from the customer, and its account number"
          + " and balance from the account, that the card's cross-reference record names";

  static final String A5 =
      "CREASTMT-A5: a run that is not canceled ends with return code 0";

  static final String B1 =
      "CREASTMT-B1: a statement lists the transactions whose card number is the statement's card"
          + " and no others";

  static final String B2 =
      "CREASTMT-B2: a statement lists its card's transactions in transaction-id order";

  static final String C1 =
      "CREASTMT-C1: a statement's total is the sum of the amounts of the transactions it lists,"
          + " a negative amount reducing it";

  static final String C2 =
      "CREASTMT-C2: the total starts from zero for each statement and never carries amounts from an"
          + " earlier card";

  static final String D1 =
      "CREASTMT-D1: a text statement goes from a START OF STATEMENT banner, through Basic Details,"
          + " TRANSACTION SUMMARY and a Total EXP: line, to an END OF STATEMENT banner";

  static final String D2 =
      "CREASTMT-D2: the name line is first, middle and last name, each cut at its first space plus"
          + " a space, so a blank middle name leaves two spaces (kept as the original behaves)";

  static final String D3 =
      "CREASTMT-D3: the next two lines of a text statement are the customer's first and second"
          + " address lines as the customer record holds them";

  static final String D4 =
      "CREASTMT-D4: the city line is city, state, country and zip, each cut at its first space plus"
          + " a space, so a blank city gives a leading space (kept as the original behaves)";

  static final String D5 =
      "CREASTMT-D5: the Basic Details lines show the account number as 11 digits with leading zeros"
          + " and the customer's FICO score";

  static final String D6 =
      "CREASTMT-D6: the balance prints as nine digits with leading zeros, two decimals and a"
          + " trailing minus if negative, a tenth digit dropped (kept as the original behaves)";

  static final String D7 =
      "CREASTMT-D7: each transaction line shows the transaction id, the description and, after a"
          + " dollar sign, the amount";

  static final String D8 =
      "CREASTMT-D8: a transaction line shows only the first 49 characters of the transaction's"
          + " description";

  static final String D9 =
      "CREASTMT-D9: transaction amounts and the total print without leading zeros and with a"
          + " trailing minus if negative, so zero prints as .00 (kept as the original behaves)";

  static final String E1 =
      "CREASTMT-E1: each statement in the HTML file is a whole page from <!DOCTYPE html> to"
          + " </html>, so several cards make several pages in one file (kept as the original"
          + " behaves)";

  static final String E2 =
      "CREASTMT-E2: an HTML statement is headed Statement for Account Number: with the 11-digit"
          + " account number, then Bank of XYZ, 410 Terry Ave N, Seattle WA 99999";

  static final String E3 =
      "CREASTMT-E3: in an HTML statement the name and address lines stop at the first double space,"
          + " so with no middle name only the first name shows (kept as the original behaves)";

  static final String E4 =
      "CREASTMT-E4: an HTML statement repeats the account number, balance and FICO score and each"
          + " transaction's id, description and amount as the text statement prints them";

  static final String E5 =
      "CREASTMT-E5: an HTML statement shows no total; only the text statement has the Total EXP:"
          + " line (kept as the original behaves)";

  static final String E6 =
      "CREASTMT-E6: in an HTML statement a transaction's description stops before its first"
          + " asterisk, so SQ *COFFEE shows as SQ (kept as the original behaves)";

  static final String F1 =
      "CREASTMT-F1: a missing transaction, cross-reference, customer or account file cancels the"
          + " run, printing ERROR OPENING and that file's name";

  static final String F2 =
      "CREASTMT-F2: an empty transaction file cancels the run with ERROR READING TRNXFILE instead"
          + " of writing statements with no transactions (kept as the original behaves)";

  static final String F3 =
      "CREASTMT-F3: a card whose customer is not in the customer file cancels the run, printing"
          + " ERROR READING CUSTFILE";

  static final String F4 =
      "CREASTMT-F4: a card whose account is not in the account file cancels the run, printing"
          + " ERROR READING ACCTFILE";

  static final String F5 =
      "CREASTMT-F5: a canceled run prints ABENDING PROGRAM after the line that says what went"
          + " wrong";

  private Cbstm03aRules() {}
}
