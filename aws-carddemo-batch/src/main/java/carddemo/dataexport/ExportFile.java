package carddemo.dataexport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.dataexport.OperatorConsole.StopReason;
import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.records.ExportRecordLayout;
import carddemo.records.ExportRecordLayout.AccountData;
import carddemo.records.ExportRecordLayout.CardData;
import carddemo.records.ExportRecordLayout.CardCrossReferenceData;
import carddemo.records.ExportRecordLayout.CustomerData;
import carddemo.records.ExportRecordLayout.TransactionData;
import carddemo.records.Transaction;
import carddemo.records.TransactionCategory;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigInteger;

/**
 * The export file, written once from its first record to its last. Each record is written with
 * the stamp it is given, then the fields of that customer, account, card cross-reference,
 * transaction or card in the export's encoding; bytes no kind uses are spaces. Only the file
 * library's own exception counts as a failed write; anything else ends the step as an unexpected
 * error.
 */
final class ExportFile {

  static final NameRef<VsamFile> NAME = NameRef.of("EXPFILE", VsamFile.class);

  // The original fills only the first 22 of the timestamp's 26 characters: the last four are
  // zero bytes, not spaces.
  private static final String UNSET_TIMESTAMP_END = "\u0000".repeat(4);

  private final VsamFile file;

  private ExportFile(VsamFile file) {
    this.file = file;
  }

  static ExportFile open(ProgramContext context) throws AbendException {
    VsamFile file = callOrAbend(StopReason.EXPORT_NOT_OPENED, () -> context.resolve(NAME));
    return new ExportFile(file);
  }

  void write(ExportStamps.Stamp stamp, Customer customer) throws AbendException {
    ExportRecordLayout record = stampedRecord(stamp);
    CustomerData data = record.customerData();
    data.customerNumber().set(customer.number().numericValue());
    data.firstName().set(customer.firstName());
    data.middleName().set(customer.middleName());
    data.lastName().set(customer.lastName());
    data.addressLines().get(0).addressLine().set(customer.addressLine1());
    data.addressLines().get(1).addressLine().set(customer.addressLine2());
    data.addressLines().get(2).addressLine().set(customer.addressLine3());
    data.stateCode().set(customer.stateCode());
    data.countryCode().set(customer.countryCode());
    data.zipCode().set(customer.zipCode());
    data.phoneNumbers().get(0).phoneNumber().set(customer.phoneNumber1());
    data.phoneNumbers().get(1).phoneNumber().set(customer.phoneNumber2());
    data.socialSecurityNumber().set(customer.socialSecurityNumber());
    data.governmentIssuedId().set(customer.governmentIssuedId());
    data.dateOfBirth().set(customer.dateOfBirth());
    data.eftAccountId().set(customer.eftAccountId());
    data.primaryCardHolderIndicator().set(customer.primaryCardHolderIndicator());
    data.ficoCreditScore().set(customer.ficoCreditScore());
    writeRecord(record);
  }

  void write(ExportStamps.Stamp stamp, Account account) throws AbendException {
    ExportRecordLayout record = stampedRecord(stamp);
    AccountData data = record.accountData();
    data.accountNumber().set(account.number().numericValue());
    data.activeStatus().set(account.activeStatus());
    data.currentBalance().set(account.currentBalance());
    data.creditLimit().set(account.creditLimit());
    data.cashCreditLimit().set(account.cashCreditLimit());
    data.openDate().set(account.openDate());
    data.expirationDate().set(account.expirationDate());
    data.reissueDate().set(account.reissueDate());
    data.cycleCredit().set(account.cycleCredit());
    data.cycleDebit().set(account.cycleDebit());
    data.zipCode().set(account.zipCode());
    data.disclosureGroup().set(account.disclosureGroup());
    writeRecord(record);
  }

  void write(ExportStamps.Stamp stamp, CardCrossReference crossReference) throws AbendException {
    ExportRecordLayout record = stampedRecord(stamp);
    CardCrossReferenceData data = record.cardCrossReferenceData();
    data.cardNumber().set(crossReference.cardNumber().value());
    data.customerNumber().set(crossReference.customerNumber().numericValue());
    data.accountNumber().set(crossReference.accountNumber().numericValue());
    writeRecord(record);
  }

  void write(ExportStamps.Stamp stamp, Transaction transaction) throws AbendException {
    ExportRecordLayout record = stampedRecord(stamp);
    TransactionData data = record.transactionData();
    data.id().set(transaction.id());
    TransactionCategory category = transaction.category();
    data.typeCode().set(category.typeCode());
    data.categoryCode().set(BigInteger.valueOf(category.categoryCode()));
    data.source().set(transaction.source());
    data.description().set(transaction.description());
    data.amount().set(transaction.amount());
    data.merchantId().set(transaction.merchantId());
    data.merchantName().set(transaction.merchantName());
    data.merchantCity().set(transaction.merchantCity());
    data.merchantZip().set(transaction.merchantZip());
    data.cardNumber().set(transaction.cardNumber().value());
    data.originTimestamp().set(transaction.originTimestamp());
    data.processingTimestamp().set(transaction.processingTimestamp());
    writeRecord(record);
  }

  void write(ExportStamps.Stamp stamp, Card card) throws AbendException {
    ExportRecordLayout record = stampedRecord(stamp);
    CardData data = record.cardData();
    data.cardNumber().set(card.number().value());
    data.accountNumber().set(card.accountNumber().numericValue());
    data.verificationCode().set(card.verificationCode());
    data.embossedName().set(card.embossedName());
    data.expirationDate().set(card.expirationDate());
    data.activeStatus().set(card.activeStatus());
    writeRecord(record);
  }

  /** A new export record holding the stamp, its data still to be filled in. */
  private static ExportRecordLayout stampedRecord(ExportStamps.Stamp stamp) {
    var record = new ExportRecordLayout();
    record.kindCode().set(stamp.kind().code());
    record.timestamp().set(stamp.timestamp() + UNSET_TIMESTAMP_END);
    record.sequenceNumber().set(BigInteger.valueOf(stamp.sequenceNumber()));
    record.branchId().set(stamp.branchId());
    record.regionCode().set(stamp.regionCode());
    return record;
  }

  private void writeRecord(ExportRecordLayout record) throws AbendException {
    byte[] bytes = record.getBytes();
    try {
      file.write(bytes);
    } catch (DataRepresentationException failure) {
      throw StopReason.EXPORT_RECORD_NOT_WRITTEN.reportAndAbend();
    }
  }
}
