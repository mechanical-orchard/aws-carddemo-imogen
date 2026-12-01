package carddemo.interest;

import static carddemo.batch.Abend.callOrAbend;
import static carddemo.batch.Abend.runOrAbend;

import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigInteger;

/**
 * The new generation of the system transaction file, which holds the run's interest
 * transactions. An interest transaction has no merchant, so it is written with merchant number
 * zero and a blank merchant name, city and zip. The original writes only the description's text,
 * so the rest of the description is zero bytes, not spaces.
 */
final class InterestTransactionFile {

  static final NameRef<FlatFile> NAME = NameRef.of("TRANSACT", FlatFile.class);

  private final FlatFile file;

  private InterestTransactionFile(FlatFile file) {
    this.file = file;
  }

  static InterestTransactionFile open(ProgramContext context) throws AbendException {
    return new InterestTransactionFile(
        callOrAbend(StopReason.INTEREST_TRANSACTIONS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  void write(InterestTransaction transaction) throws AbendException {
    byte[] record = recordOf(transaction).toBytes();
    runOrAbend(StopReason.INTEREST_TRANSACTION_NOT_WRITTEN, () -> file.writeRecord(record));
  }

  private static Transaction recordOf(InterestTransaction transaction) {
    return Transaction.builder()
        .id(transaction.id())
        .category(transaction.category())
        .source(transaction.source())
        .descriptionEndedByZeroBytes(transaction.description())
        .amount(transaction.amount())
        .merchantId(BigInteger.ZERO)
        .merchantName("")
        .merchantCity("")
        .merchantZip("")
        .cardNumber(transaction.cardNumber())
        .originTimestamp(transaction.timestamp().text())
        .processingTimestamp(transaction.timestamp().text())
        .build();
  }
}
