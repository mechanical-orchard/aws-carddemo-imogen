package carddemo.dataimport;

import carddemo.dataimport.RecordToImport.AccountToImport;
import carddemo.dataimport.RecordToImport.CardCrossReferenceToImport;
import carddemo.dataimport.RecordToImport.CardToImport;
import carddemo.dataimport.RecordToImport.CustomerToImport;
import carddemo.dataimport.RecordToImport.TransactionToImport;
import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The six files the import writes: customers, accounts, card cross-references, transactions and
 * cards, each record as its file holds it, and the error file, which logs the unknown records. A
 * failed open or write is not reported: it ends the step as an unexpected error. The files a
 * run leaves replace any earlier output of the same name.
 */
final class ImportedFiles {

  static final NameRef<FlatFile> CUSTOMERS = NameRef.of("CUSTOUT", FlatFile.class);
  static final NameRef<FlatFile> ACCOUNTS = NameRef.of("ACCTOUT", FlatFile.class);
  static final NameRef<FlatFile> CARD_CROSS_REFERENCES = NameRef.of("XREFOUT", FlatFile.class);
  static final NameRef<FlatFile> TRANSACTIONS = NameRef.of("TRNXOUT", FlatFile.class);
  static final NameRef<FlatFile> CARDS = NameRef.of("CARDOUT", FlatFile.class);
  static final NameRef<FlatFile> ERRORS = NameRef.of("ERROUT", FlatFile.class);

  /** The error file's records are this many bytes long. */
  static final int ERROR_RECORD_LENGTH = 132;

  private final FlatFile customers;
  private final FlatFile accounts;
  private final FlatFile crossReferences;
  private final FlatFile transactions;
  private final FlatFile cards;
  private final FlatFile errors;

  // Opens the six files one by one, in this order; the order is part of the run's behavior.
  private ImportedFiles(ProgramContext context) {
    customers = context.resolve(CUSTOMERS);
    accounts = context.resolve(ACCOUNTS);
    crossReferences = context.resolve(CARD_CROSS_REFERENCES);
    transactions = context.resolve(TRANSACTIONS);
    cards = context.resolve(CARDS);
    errors = context.resolve(ERRORS);
  }

  static ImportedFiles open(ProgramContext context) {
    return new ImportedFiles(context);
  }

  /** Writes the record to the file for its kind. */
  void write(RecordToImport record) {
    switch (record) {
      case CustomerToImport(Customer customer) -> customers.writeRecord(customer.toBytes());
      case AccountToImport(Account account) -> accounts.writeRecord(account.toBytes());
      case CardCrossReferenceToImport(CardCrossReference crossReference) ->
          crossReferences.writeRecord(crossReference.toBytes());
      case TransactionToImport(Transaction transaction) ->
          transactions.writeRecord(transaction.toBytes());
      case CardToImport(Card card) -> cards.writeRecord(card.toBytes());
    }
  }

  /** Logs the unknown record in the error file. */
  void write(UnknownRecordEntry entry) {
    errors.writeRecord(recordOf(entry));
  }

  /**
   * The entry as the error file holds it. In order: the date and time, padded with spaces or cut
   * to 26 characters; a bar; the kind code; a bar; the sequence number's last seven digits; a bar;
   * the message, padded to 50; and spaces to the end. Sequence number 12345678 is written 2345678.
   */
  private static byte[] recordOf(UnknownRecordEntry entry) {
    var fields = new UnknownRecordEntryLayout();
    fields.timestamp().set(entry.loggedAt());
    fields.kindCode().set(entry.record().kindCode());
    fields.sequenceNumber().set(entry.record().sequenceNumber());
    fields.message().set(entry.message());
    var record = new ErrorFileRecordLayout();
    record.text().set(fields.getBytes());
    return record.getBytes();
  }
}
