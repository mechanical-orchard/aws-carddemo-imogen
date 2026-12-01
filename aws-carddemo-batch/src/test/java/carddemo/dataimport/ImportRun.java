package carddemo.dataimport;

import carddemo.programs.RunResult;
import carddemo.records.AccountLayout;
import carddemo.records.CardLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * One run of the customer data import, in its own terms: the return code, the printed lines, the
 * records written to each import file and the lines written to the error file.
 *
 * <p>Text fields are given without their trailing blanks; amounts are given as plain decimals
 * with their cents ({@code "-12345.67"}).
 */
record ImportRun(
    int returnCode,
    List<String> printedLines,
    List<Customer> customers,
    List<Account> accounts,
    List<CrossReference> crossReferences,
    List<Transaction> transactions,
    List<Card> cards,
    List<ErrorRecord> errorRecords) {

  static final String CUSTOUT = "CUSTOUT";
  static final String ACCTOUT = "ACCTOUT";
  static final String XREFOUT = "XREFOUT";
  static final String TRNXOUT = "TRNXOUT";
  static final String CARDOUT = "CARDOUT";
  static final String ERROUT = "ERROUT";

  static ImportRun of(RunResult run) {
    return new ImportRun(
        run.returnCode(),
        run.printedLines(),
        decode(run.records(CUSTOUT), Customer::of),
        decode(run.records(ACCTOUT), Account::of),
        decode(run.records(XREFOUT), CrossReference::of),
        decode(run.records(TRNXOUT), Transaction::of),
        decode(run.records(CARDOUT), Card::of),
        decode(run.records(ERROUT), ErrorRecord::of));
  }

  /** The customer record at this position in CUSTOUT, counting from 1. */
  Customer customer(int position) {
    return at(customers, position, "customer record", CUSTOUT);
  }

  /** The account record at this position in ACCTOUT, counting from 1. */
  Account account(int position) {
    return at(accounts, position, "account record", ACCTOUT);
  }

  /** The cross-reference record at this position in XREFOUT, counting from 1. */
  CrossReference crossReference(int position) {
    return at(crossReferences, position, "cross-reference record", XREFOUT);
  }

  /** The transaction record at this position in TRNXOUT, counting from 1. */
  Transaction transaction(int position) {
    return at(transactions, position, "transaction record", TRNXOUT);
  }

  /** The card record at this position in CARDOUT, counting from 1. */
  Card card(int position) {
    return at(cards, position, "card record", CARDOUT);
  }

  /** The error record at this position in ERROUT, counting from 1. */
  ErrorRecord errorRecord(int position) {
    return at(errorRecords, position, "error record", ERROUT);
  }

  /** A record of CUSTOUT. */
  record Customer(
      long id,
      String firstName,
      String middleName,
      String lastName,
      List<String> addressLines,
      String state,
      String country,
      String zip,
      List<String> phoneNumbers,
      long ssn,
      String governmentId,
      String birthDate,
      String eftAccountId,
      String primaryCardHolder,
      int creditScore) {

    static Customer of(byte[] bytes) {
      CustomerLayout record = new CustomerLayout();
      record.set(bytes);
      return new Customer(
          record.customerNumber().get().longValueExact(),
          text(record.firstName().get()),
          text(record.middleName().get()),
          text(record.lastName().get()),
          List.of(
              text(record.addressLine1().get()),
              text(record.addressLine2().get()),
              text(record.addressLine3().get())),
          text(record.stateCode().get()),
          text(record.countryCode().get()),
          text(record.zipCode().get()),
          List.of(text(record.phoneNumber1().get()), text(record.phoneNumber2().get())),
          record.socialSecurityNumber().get().longValueExact(),
          text(record.governmentIssuedId().get()),
          text(record.dateOfBirth().get()),
          text(record.eftAccountId().get()),
          text(record.primaryCardHolderIndicator().get()),
          record.ficoCreditScore().get().intValueExact());
    }
  }

  /** A record of ACCTOUT. */
  record Account(
      long id,
      String activeStatus,
      String balance,
      String creditLimit,
      String cashCreditLimit,
      String openDate,
      String expiryDate,
      String reissueDate,
      String cycleCredit,
      String cycleDebit,
      String zip,
      String groupId) {

    static Account of(byte[] bytes) {
      AccountLayout record = new AccountLayout();
      record.set(bytes);
      return new Account(
          record.accountNumber().get().longValueExact(),
          text(record.activeStatus().get()),
          withCents(record.currentBalance().get()),
          withCents(record.creditLimit().get()),
          withCents(record.cashCreditLimit().get()),
          text(record.openDate().get()),
          text(record.expirationDate().get()),
          text(record.reissueDate().get()),
          withCents(record.cycleCredit().get()),
          withCents(record.cycleDebit().get()),
          text(record.zipCode().get()),
          text(record.disclosureGroup().get()));
    }
  }

  /** A record of XREFOUT. */
  record CrossReference(String cardNumber, long customerId, long accountId) {

    static CrossReference of(byte[] bytes) {
      CardCrossReferenceLayout record = new CardCrossReferenceLayout();
      record.set(bytes);
      return new CrossReference(
          text(record.cardNumber().get()),
          record.customerNumber().get().longValueExact(),
          record.accountNumber().get().longValueExact());
    }
  }

  /** A record of TRNXOUT. */
  record Transaction(
      String id,
      String typeCode,
      int categoryCode,
      String source,
      String description,
      String amount,
      long merchantId,
      String merchantName,
      String merchantCity,
      String merchantZip,
      String cardNumber,
      String originalTimestamp,
      String processedTimestamp) {

    static Transaction of(byte[] bytes) {
      TransactionLayout record = new TransactionLayout();
      record.set(bytes);
      return new Transaction(
          text(record.id().get()),
          text(record.typeCode().get()),
          record.categoryCode().get().intValueExact(),
          text(record.source().get()),
          text(record.description().get()),
          withCents(record.amount().get()),
          record.merchantId().get().longValueExact(),
          text(record.merchantName().get()),
          text(record.merchantCity().get()),
          text(record.merchantZip().get()),
          text(record.cardNumber().get()),
          text(record.originTimestamp().get()),
          text(record.processingTimestamp().get()));
    }
  }

  /** A record of CARDOUT. */
  record Card(
      String number,
      long accountId,
      int securityCode,
      String embossedName,
      String expiryDate,
      String activeStatus) {

    static Card of(byte[] bytes) {
      CardLayout record = new CardLayout();
      record.set(bytes);
      return new Card(
          text(record.cardNumber().get()),
          record.accountNumber().get().longValueExact(),
          record.verificationCode().get().intValueExact(),
          text(record.embossedName().get()),
          text(record.expirationDate().get()),
          text(record.activeStatus().get()));
    }
  }

  /**
   * A record of ERROUT: its fields as written (the message without its trailing blanks), and the
   * whole record as one line of text.
   */
  record ErrorRecord(String timeStamp, String type, String sequence, String message, String line) {

    static ErrorRecord of(byte[] bytes) {
      UnknownRecordEntryLayout record = new UnknownRecordEntryLayout();
      record.set(Arrays.copyOf(bytes, record.getBytes().length));
      String layout = record.get();
      var whole = new ErrorFileRecordLayout().text();
      whole.set(bytes);
      return new ErrorRecord(
          record.timestamp().get(),
          record.kindCode().get(),
          layout.substring(29, 36),
          text(record.message().get()),
          whole.get());
    }
  }

  private static <T> List<T> decode(List<byte[]> records, Function<byte[], T> decoder) {
    return records.stream().map(decoder).toList();
  }

  private static <T> T at(List<T> records, int position, String what, String file) {
    if (position < 1 || position > records.size()) {
      throw new IllegalArgumentException(
          "there is no " + what + " " + position + ": " + file + " holds " + records.size());
    }
    return records.get(position - 1);
  }

  private static String withCents(BigDecimal field) {
    return field.setScale(2).toPlainString();
  }

  private static String text(String field) {
    return field.stripTrailing();
  }
}
