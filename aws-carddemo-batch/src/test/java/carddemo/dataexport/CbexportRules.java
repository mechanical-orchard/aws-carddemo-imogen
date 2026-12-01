package carddemo.dataexport;

/** The business rules the export program follows, one sentence each, as the tests label them. */
public final class CbexportRules {

  private CbexportRules() {}

  // Dating the export

  static final String A1 =
      "CBEXPORT-A1: once all six files are open the run prints CBEXPORT: Export Date: with the"
          + " run's date as YYYY-MM-DD, then CBEXPORT: Export Time: with its time as HH:MM:SS";

  public static final String A2 =
      "CBEXPORT-A2: every export record of a run carries the same timestamp, the run's date and"
          + " time as YYYY-MM-DD HH:MM:SS.00, hundredths always 00 (kept as the original behaves)";

  public static final String A3 =
      "CBEXPORT-A3: launched with a CURRENT_DATE the job dates the export with it; launched without"
          + " one it uses the date and time of the machine's clock, as the original does";

  // What every export record carries

  static final String B1 =
      "CBEXPORT-B1: the record type of an export record is C for a customer, A for an account, X"
          + " for a card cross-reference, T for a transaction and D for a card";

  static final String B2 =
      "CBEXPORT-B2: every export record is marked branch 0001 and region NORTH, whatever the"
          + " customer's or account's address (kept as the original behaves)";

  // Which records are exported, and in what order

  static final String C1 =
      "CBEXPORT-C1: every record of each of the five input files is exported, whatever its values;"
          + " an empty input file exports nothing and the run goes on";

  static final String C2 =
      "CBEXPORT-C2: all customers are exported first, then all accounts, cross-references,"
          + " transactions and cards, each file's records in the order of their keys";

  static final String C3 =
      "CBEXPORT-C3: export records are numbered from 1 in the order written, one count running on"
          + " across all five kinds, and the export file is keyed on that number";

  // What each kind of export record carries

  static final String D1 =
      "CBEXPORT-D1: a customer's export record carries its id, names, address, state, country, zip,"
          + " phones, SSN, government id, birth date, EFT account, holder flag and FICO score";

  static final String D2 =
      "CBEXPORT-D2: an account's export record carries its id, status, balance, both limits, open,"
          + " expiry and reissue dates, cycle credit and debit, zip and group, signs kept";

  static final String D3 =
      "CBEXPORT-D3: a card cross-reference's export record carries its card number, customer id"
          + " and account id";

  static final String D4 =
      "CBEXPORT-D4: a transaction's export record carries its id, type, category, source,"
          + " description, signed amount, merchant id, name, city, zip, card number and both"
          + " timestamps";

  static final String D5 =
      "CBEXPORT-D5: a card's export record carries its card number, account id, security code,"
          + " embossed name, expiry date and active status";

  // Errors that cancel the run

  static final String E1 =
      "CBEXPORT-E1: an input file that cannot be opened cancels the run before any record is read,"
          + " naming the first to fail of customer, account, cross-reference, transaction, card";

  static final String E2 =
      "CBEXPORT-E2: a run canceled opening its files prints CBEXPORT: ABENDING PROGRAM last, ends"
          + " with return code 1 and prints no export date, count or Export completed";

  public static final String E4 =
      "CBEXPORT-E4: the CBEXPORT job is reported as failed when the export program does not end"
          + " with return code 0";

  // What is printed

  static final String F1 =
      "CBEXPORT-F1: a run first prints CBEXPORT: Starting Customer Data Export, before any file is"
          + " opened, so also when it is then canceled";

  static final String F2 =
      "CBEXPORT-F2: each kind in turn prints CBEXPORT: Processing customer (account,"
          + " cross-reference, transaction, card) records, then its exported count in nine digits";

  static final String F3 =
      "CBEXPORT-F3: a completed run ends with CBEXPORT: Export completed, then Customers, Accounts,"
          + " XRefs, Transactions, Cards and Total Records Exported: with nine-digit counts, and"
          + " return code 0";

  static final String F4 =
      "CBEXPORT-F4: each kind's count is the number of its records written to the export file, and"
          + " the total adds the five counts";
}
