package carddemo.dataexport;

import carddemo.programs.RunResult;
import carddemo.records.ExportRecordLayout;
import java.math.BigDecimal;
import java.util.List;

/**
 * One run of the export program, read in its own terms: its return code, what it printed, and the
 * records it wrote to the export file, in the order the file holds them.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines printed to standard output, in order
 * @param records the export file's records, in file order; none when the run did not look at it
 */
record ExportRun(int returnCode, List<String> printedLines, List<Exported> records) {

  /** The export file, by its name in the program. */
  static final String EXPFILE = "EXPFILE";

  private static final String CANNOT_OPEN = "ERROR: Cannot open ";

  static ExportRun of(RunResult result) {
    return new ExportRun(
        result.returnCode(),
        result.printedLines(),
        result.records(EXPFILE).stream().map(Exported::of).toList());
  }

  /** The record type of each export record, in file order. */
  List<String> types() {
    return records.stream().map(Exported::type).toList();
  }

  /** The sequence number of each export record, in file order. */
  List<Long> numbers() {
    return records.stream().map(Exported::number).toList();
  }

  /** The export record at a position of the file, counting from 1. */
  Exported record(int position) {
    if (position < 1 || position > records.size()) {
      throw new AssertionError(
          "the export file holds " + records.size() + " records, so none at position " + position);
    }
    return records.get(position - 1);
  }

  /** The customer in the export record at a position of the file, counting from 1. */
  Customer customer(int position) {
    return record(position).customer();
  }

  /** The account in the export record at a position of the file, counting from 1. */
  Account account(int position) {
    return record(position).account();
  }

  /** The card cross-reference in the export record at a position of the file, counting from 1. */
  Xref xref(int position) {
    return record(position).xref();
  }

  /** The transaction in the export record at a position of the file, counting from 1. */
  Transaction transaction(int position) {
    return record(position).transaction();
  }

  /** The card in the export record at a position of the file, counting from 1. */
  Card card(int position) {
    return record(position).card();
  }

  /**
   * The input files the run reported it could not open, by the names it printed
   * ({@code CUSTOMER-INPUT}), in the order printed; the file status after each name is left out.
   */
  List<String> filesNotOpened() {
    return printedLines.stream()
        .filter(line -> line.startsWith(CANNOT_OPEN))
        .map(line -> line.substring(CANNOT_OPEN.length()).split(",", 2)[0])
        .toList();
  }

  /**
   * What every export record carries, whatever its kind.
   *
   * @param type the record type: C, A, X, T or D
   * @param timestamp the first 22 characters of the record's timestamp, YYYY-MM-DD HH:MM:SS.hh;
   *     the program leaves the last four characters of the field as its storage held them
   * @param number the record's sequence number, which is also its key
   * @param branch the branch the record is marked with
   * @param region the region the record is marked with
   * @param image the whole record, from which the fields of its kind are read
   */
  record Exported(
      String type, String timestamp, long number, String branch, String region, ExportRecordLayout image) {

    static Exported of(byte[] bytes) {
      ExportRecordLayout image = new ExportRecordLayout();
      image.set(bytes);
      return new Exported(
          image.kindCode().get(),
          image.timestamp().get().substring(0, 22),
          image.sequenceNumber().get().longValueExact(),
          text(image.branchId().get()),
          text(image.regionCode().get()),
          image);
    }

    /** The customer this record carries; fails when it is not a customer record. */
    Customer customer() {
      kind("C", "customer");
      var data = image.customerData();
      return new Customer(
          data.customerNumber().get().longValueExact(),
          text(data.firstName().get()),
          text(data.middleName().get()),
          text(data.lastName().get()),
          List.of(
              text(data.addressLines().get(0).addressLine().get()),
              text(data.addressLines().get(1).addressLine().get()),
              text(data.addressLines().get(2).addressLine().get())),
          text(data.stateCode().get()),
          text(data.countryCode().get()),
          text(data.zipCode().get()),
          List.of(
              text(data.phoneNumbers().get(0).phoneNumber().get()),
              text(data.phoneNumbers().get(1).phoneNumber().get())),
          data.socialSecurityNumber().get().longValueExact(),
          text(data.governmentIssuedId().get()),
          text(data.dateOfBirth().get()),
          text(data.eftAccountId().get()),
          text(data.primaryCardHolderIndicator().get()),
          data.ficoCreditScore().get().intValueExact());
    }

    /** The account this record carries; fails when it is not an account record. */
    Account account() {
      kind("A", "account");
      var data = image.accountData();
      return new Account(
          data.accountNumber().get().longValueExact(),
          text(data.activeStatus().get()),
          cents(data.currentBalance().get()),
          cents(data.creditLimit().get()),
          cents(data.cashCreditLimit().get()),
          text(data.openDate().get()),
          text(data.expirationDate().get()),
          text(data.reissueDate().get()),
          cents(data.cycleCredit().get()),
          cents(data.cycleDebit().get()),
          text(data.zipCode().get()),
          text(data.disclosureGroup().get()));
    }

    /** The card cross-reference this record carries; fails when it is not one (X). */
    Xref xref() {
      kind("X", "card cross-reference");
      var data = image.cardCrossReferenceData();
      return new Xref(
          text(data.cardNumber().get()),
          data.customerNumber().get().longValueExact(),
          data.accountNumber().get().longValueExact());
    }

    /** The transaction this record carries; fails when it is not a transaction record. */
    Transaction transaction() {
      kind("T", "transaction");
      var data = image.transactionData();
      return new Transaction(
          text(data.id().get()),
          text(data.typeCode().get()),
          data.categoryCode().get().intValueExact(),
          text(data.source().get()),
          text(data.description().get()),
          cents(data.amount().get()),
          data.merchantId().get().longValueExact(),
          text(data.merchantName().get()),
          text(data.merchantCity().get()),
          text(data.merchantZip().get()),
          text(data.cardNumber().get()),
          text(data.originTimestamp().get()),
          text(data.processingTimestamp().get()));
    }

    /** The card this record carries; fails when it is not a card record (D). */
    Card card() {
      kind("D", "card");
      var data = image.cardData();
      return new Card(
          text(data.cardNumber().get()),
          data.accountNumber().get().longValueExact(),
          data.verificationCode().get().intValueExact(),
          text(data.embossedName().get()),
          text(data.expirationDate().get()),
          text(data.activeStatus().get()));
    }

    private void kind(String wanted, String what) {
      if (!type.equals(wanted)) {
        throw new AssertionError(
            "export record " + number + " is of type " + type + ", not a " + what + " (" + wanted
                + ")");
      }
    }

    private static String text(String field) {
      return field.stripTrailing();
    }

    /** An amount of a field with two decimal places, written with both ({@code 0.00}). */
    private static String cents(BigDecimal amount) {
      return amount.setScale(2).toPlainString();
    }
  }

  /** A customer as its export record carries it, each text without its trailing spaces. */
  record Customer(
      long id,
      String firstName,
      String middleName,
      String lastName,
      List<String> addressLines,
      String state,
      String country,
      String zip,
      List<String> phones,
      long ssn,
      String governmentId,
      String birthDate,
      String eftAccount,
      String primaryHolder,
      int fico) {}

  /** An account as its export record carries it, each amount as a plain decimal. */
  record Account(
      long id,
      String status,
      String balance,
      String creditLimit,
      String cashCreditLimit,
      String openDate,
      String expiryDate,
      String reissueDate,
      String cycleCredit,
      String cycleDebit,
      String zip,
      String group) {}

  /** A card cross-reference as its export record carries it: the card and the two ids it links. */
  record Xref(String cardNumber, long customerId, long accountId) {}

  /**
   * A transaction as its export record carries it, the amount as a plain decimal and both of its
   * own timestamps as written.
   */
  record Transaction(
      String id,
      String type,
      int category,
      String source,
      String description,
      String amount,
      long merchantId,
      String merchantName,
      String merchantCity,
      String merchantZip,
      String cardNumber,
      String originalTimestamp,
      String processedTimestamp) {}

  /**
   * A card as its export record carries it: the card number, the account it belongs to, its
   * security code, the name embossed on it, its expiry date and its active status.
   */
  record Card(
      String cardNumber,
      long accountId,
      int securityCode,
      String embossedName,
      String expiryDate,
      String activeStatus) {}
}
