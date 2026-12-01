package carddemo.dataimport;

/**
 * The business rules of the customer data import (job CBIMPORT) that its tests check, one
 * sentence each. A check names the rule it shows with one of these constants.
 */
public final class CbimportRules {

  static final String A1 =
      "CBIMPORT-A1: a run first prints CBIMPORT: Starting Customer Data Import, then, once its"
          + " files are open, the import date as YYYY-MM-DD and time as HH:MM:SS";

  public static final String A2 =
      "CBIMPORT-A2: the run's date and time come from the CURRENT_DATE job parameter when it is"
          + " given, otherwise from the machine's clock";

  static final String B1 =
      "CBIMPORT-B1: a record goes by its type letter alone, matched exactly: C to CUSTOUT, A to"
          + " ACCTOUT, X to XREFOUT, T to TRNXOUT, D to CARDOUT";

  static final String B2 =
      "CBIMPORT-B2: a record whose type is any other character is not imported: it is written"
          + " to ERROUT as an error record and the run goes on";

  static final String B3 =
      "CBIMPORT-B3: records are read in ascending order of their sequence number, and each import"
          + " file and ERROUT holds its records in that order";

  static final String C1 =
      "CBIMPORT-C1: a customer record carries every customer field of its export record"
          + " unchanged, each of three address lines and two phone numbers in its place";

  static final String C2 =
      "CBIMPORT-C2: an account record carries every account field of its export record"
          + " unchanged, each amount with its sign and its cents";

  static final String C3 =
      "CBIMPORT-C3: a card cross-reference record carries the card number, customer id and"
          + " account id of its export record unchanged";

  static final String C4 =
      "CBIMPORT-C4: a transaction record carries every transaction field of its export record"
          + " unchanged, the amount with its sign and its cents";

  static final String C5 =
      "CBIMPORT-C5: a card record carries the card number, account id, security code, embossed"
          + " name, expiry date and active status of its export record unchanged";

  static final String D1 =
      "CBIMPORT-D1: an error record is 132 characters: time stamp, |, the record's type, |, its"
          + " sequence number, |, Unknown record type encountered, then blanks";

  public static final String D2 =
      "CBIMPORT-D2: an error record's time stamp is the clock when the record is rejected: date,"
          + " time to the hundredth of a second, offset from UTC, then 5 blanks";

  static final String D3 =
      "CBIMPORT-D3: an error record keeps only the last seven digits of the record's nine-digit"
          + " sequence number (kept as the original behaves)";

  static final String E1 =
      "CBIMPORT-E1: a missing export file cancels the run before any record is read: it prints"
          + " its open error and CBIMPORT: ABENDING PROGRAM, return code 1";

  public static final String E3 =
      "CBIMPORT-E3: a run that does not end with return code 0 makes the CBIMPORT job fail";

  static final String F1 =
      "CBIMPORT-F1: a completed run prints two validation lines, CBIMPORT: Import completed,"
          + " then eight counts in nine digits with leading zeros, records read first, and ends"
          + " with return code 0";

  static final String F2 =
      "CBIMPORT-F2: a completed run always prints No validation errors detected, even after"
          + " writing to ERROUT; only the type is checked (kept as the original behaves)";

  static final String F3 =
      "CBIMPORT-F3: Total Records Read counts every record read, each Imported count those"
          + " written to its file, Errors Written and Unknown Record Types those rejected";

  private CbimportRules() {}
}
