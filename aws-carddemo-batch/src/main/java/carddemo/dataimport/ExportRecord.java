package carddemo.dataimport;

import carddemo.dataimport.RecordToImport.AccountToImport;
import carddemo.dataimport.RecordToImport.CardCrossReferenceToImport;
import carddemo.dataimport.RecordToImport.CardToImport;
import carddemo.dataimport.RecordToImport.CustomerToImport;
import carddemo.dataimport.RecordToImport.TransactionToImport;
import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.CardNumber;
import carddemo.records.Customer;
import carddemo.records.ExportRecordLayout;
import carddemo.records.ExportRecordLayout.AccountData;
import carddemo.records.ExportRecordLayout.CardData;
import carddemo.records.ExportRecordLayout.CardCrossReferenceData;
import carddemo.records.ExportRecordLayout.CustomerData;
import carddemo.records.ExportRecordLayout.TransactionData;
import carddemo.records.RecordKind;
import carddemo.records.Transaction;
import carddemo.records.TransactionCategory;

/**
 * One record of the export file, as the import reads it. A one-letter code says what it holds: a
 * customer, account, card cross-reference, transaction or card, or something the import does not
 * know. It keeps the record's bytes and reads its fields only when asked for its contents.
 */
final class ExportRecord {

  private final byte[] record;

  /** An export record with no field set, as a newly made record holds it. */
  ExportRecord() {
    this(new ExportRecordLayout().getBytes());
  }

  private ExportRecord(byte[] record) {
    this.record = record;
  }

  /** The export record the bytes hold, kept as a copy of the bytes as read. */
  static ExportRecord from(byte[] record) {
    return new ExportRecord(record.clone());
  }

  /**
   * What the record holds, read as the kind its code names. Text is copied byte for byte. A number
   * is read as a figure, by the rule the {@code carddemo.records} package description gives, and
   * written as the target field's digits, keeping only the low-order digits that fit: a
   * verification code of 65535 is written 535, and a binary number holding spaces reads as a large
   * figure whose low digits are written. A number that cannot be read or written fails the run
   * before the record is written: a digit byte whose low half is above 9, a packed field with no
   * valid sign (a blank one has none), or a negative figure where the target holds no sign.
   */
  ExportContents contents() {
    ExportRecordLayout layout = layout();
    String kindCode = layout.kindCode().get();
    return RecordKind.withCode(kindCode)
        .<ExportContents>map(kind -> recordToImport(kind, layout))
        .orElseGet(() -> new UnknownRecord(kindCode, layout.sequenceNumber().get()));
  }

  /** Its fields, laid over a copy of its bytes; changing them does not change this record. */
  ExportRecordLayout layout() {
    var layout = new ExportRecordLayout();
    layout.set(record);
    return layout;
  }

  private static RecordToImport recordToImport(RecordKind kind, ExportRecordLayout layout) {
    return switch (kind) {
      case CUSTOMER -> new CustomerToImport(customer(layout.customerData()));
      case ACCOUNT -> new AccountToImport(account(layout.accountData()));
      case CARD_CROSS_REFERENCE ->
          new CardCrossReferenceToImport(cardCrossReference(layout.cardCrossReferenceData()));
      case TRANSACTION -> new TransactionToImport(transaction(layout.transactionData()));
      case CARD -> new CardToImport(card(layout.cardData()));
    };
  }

  private static Customer customer(CustomerData exported) {
    return Customer.builder()
        .number(exported.customerNumber().get())
        .firstName(exported.firstName().get())
        .middleName(exported.middleName().get())
        .lastName(exported.lastName().get())
        .addressLine1(exported.addressLines().get(0).addressLine().get())
        .addressLine2(exported.addressLines().get(1).addressLine().get())
        .addressLine3(exported.addressLines().get(2).addressLine().get())
        .stateCode(exported.stateCode().get())
        .countryCode(exported.countryCode().get())
        .zipCode(exported.zipCode().get())
        .phoneNumber1(exported.phoneNumbers().get(0).phoneNumber().get())
        .phoneNumber2(exported.phoneNumbers().get(1).phoneNumber().get())
        .socialSecurityNumber(exported.socialSecurityNumber().get())
        .governmentIssuedId(exported.governmentIssuedId().get())
        .dateOfBirth(exported.dateOfBirth().get())
        .eftAccountId(exported.eftAccountId().get())
        .primaryCardHolderIndicator(exported.primaryCardHolderIndicator().get())
        .ficoCreditScore(exported.ficoCreditScore().get())
        .build();
  }

  private static Account account(AccountData exported) {
    return Account.builder()
        .number(exported.accountNumber().get())
        .activeStatus(exported.activeStatus().get())
        .currentBalance(exported.currentBalance().get())
        .creditLimit(exported.creditLimit().get())
        .cashCreditLimit(exported.cashCreditLimit().get())
        .openDate(exported.openDate().get())
        .expirationDate(exported.expirationDate().get())
        .reissueDate(exported.reissueDate().get())
        .cycleCredit(exported.cycleCredit().get())
        .cycleDebit(exported.cycleDebit().get())
        .zipCode(exported.zipCode().get())
        .disclosureGroup(exported.disclosureGroup().get())
        .build();
  }

  private static CardCrossReference cardCrossReference(CardCrossReferenceData exported) {
    return CardCrossReference.builder()
        .cardNumber(new CardNumber(exported.cardNumber().get()))
        .customerNumber(exported.customerNumber().get())
        .accountNumber(exported.accountNumber().get())
        .build();
  }

  private static Transaction transaction(TransactionData exported) {
    return Transaction.builder()
        .id(exported.id().get())
        .category(category(exported))
        .source(exported.source().get())
        .description(exported.description().get())
        .amount(exported.amount().get())
        .merchantId(exported.merchantId().get())
        .merchantName(exported.merchantName().get())
        .merchantCity(exported.merchantCity().get())
        .merchantZip(exported.merchantZip().get())
        .cardNumber(new CardNumber(exported.cardNumber().get()))
        .originTimestamp(exported.originTimestamp().get())
        .processingTimestamp(exported.processingTimestamp().get())
        .build();
  }

  // A category code is four digits, so it fits the figure a category holds.
  private static TransactionCategory category(TransactionData exported) {
    return new TransactionCategory(
        exported.typeCode().get(), exported.categoryCode().get().intValueExact());
  }

  private static Card card(CardData exported) {
    return Card.builder()
        .number(new CardNumber(exported.cardNumber().get()))
        .accountNumber(exported.accountNumber().get())
        .verificationCode(exported.verificationCode().get())
        .embossedName(exported.embossedName().get())
        .expirationDate(exported.expirationDate().get())
        .activeStatus(exported.activeStatus().get())
        .build();
  }
}
