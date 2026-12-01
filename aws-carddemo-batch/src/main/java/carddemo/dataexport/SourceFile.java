package carddemo.dataexport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.dataexport.OperatorConsole.StopReason;
import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.records.RecordKind;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;
import java.util.function.Function;

/**
 * One of the five files the export copies, read once from its first record to its last, in key
 * order. Each record is handed on as its record type, its fields unread until it is exported.
 * Unlike {@link carddemo.batch.RecordsInKeyOrder}, it reports only the file library's own
 * exception as a failed read; anything else ends the step as an unexpected error.
 */
final class SourceFile<T> {

  static final NameRef<VsamFile> CUSTOMERS = NameRef.of("CUSTFILE", VsamFile.class);
  static final NameRef<VsamFile> ACCOUNTS = NameRef.of("ACCTFILE", VsamFile.class);
  static final NameRef<VsamFile> CARD_CROSS_REFERENCES = NameRef.of("XREFFILE", VsamFile.class);
  static final NameRef<VsamFile> TRANSACTIONS = NameRef.of("TRANSACT", VsamFile.class);
  static final NameRef<VsamFile> CARDS = NameRef.of("CARDFILE", VsamFile.class);

  private final RecordKind kind;
  private final VsamFile file;
  private final Function<byte[], T> recordOf;

  private SourceFile(RecordKind kind, VsamFile file, Function<byte[], T> recordOf) {
    this.kind = kind;
    this.file = file;
    this.recordOf = recordOf;
  }

  static SourceFile<Customer> openCustomers(ProgramContext context) throws AbendException {
    return open(context, CUSTOMERS, RecordKind.CUSTOMER, Customer::from);
  }

  static SourceFile<Account> openAccounts(ProgramContext context) throws AbendException {
    return open(context, ACCOUNTS, RecordKind.ACCOUNT, Account::from);
  }

  static SourceFile<CardCrossReference> openCardCrossReferences(ProgramContext context)
      throws AbendException {
    return open(
        context, CARD_CROSS_REFERENCES, RecordKind.CARD_CROSS_REFERENCE, CardCrossReference::from);
  }

  static SourceFile<Transaction> openTransactions(ProgramContext context) throws AbendException {
    return open(context, TRANSACTIONS, RecordKind.TRANSACTION, Transaction::from);
  }

  static SourceFile<Card> openCards(ProgramContext context) throws AbendException {
    return open(context, CARDS, RecordKind.CARD, Card::from);
  }

  RecordKind kind() {
    return kind;
  }

  /**
   * The file's first record in key order, or empty when the file holds none. The file is
   * positioned here, not as it is opened: all five files are opened before any is positioned, and
   * a failure to position one is reported as a failed read once its kind is being processed.
   */
  Optional<T> first() throws AbendException {
    try {
      file.startBegin();
    } catch (DataRepresentationException failure) {
      throw StopReason.notRead(kind).reportAndAbend();
    }
    return next();
  }

  /** The record after the last one read, or empty once every record has been read. */
  Optional<T> next() throws AbendException {
    byte[] record;
    try {
      record = file.read(ReadDirection.NEXT);
    } catch (DataRepresentationException failure) {
      throw StopReason.notRead(kind).reportAndAbend();
    }
    return Optional.ofNullable(record).map(recordOf);
  }

  private static <T> SourceFile<T> open(
      ProgramContext context,
      NameRef<VsamFile> name,
      RecordKind kind,
      Function<byte[], T> recordOf)
      throws AbendException {
    VsamFile file = callOrAbend(StopReason.notOpened(kind), () -> context.resolve(name));
    return new SourceFile<>(kind, file, recordOf);
  }
}
