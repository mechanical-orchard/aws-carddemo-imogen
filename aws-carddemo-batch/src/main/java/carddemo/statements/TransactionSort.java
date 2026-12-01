package carddemo.statements;

import static carddemo.batch.Abend.FAILED_UTILITY_RETURN_CODE;

import carddemo.batch.Abend;
import carddemo.records.CardNumber;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Sorts the day's transactions by card number, then by transaction id, and writes each one to the
 * work file re-keyed by card: its card number moved to the front, ahead of its id. Numbers are
 * compared byte by byte, which is EBCDIC order: letters before digits. A failed read or write, or
 * a record too short to re-key, ends the step with return code 12; a transaction file that is
 * not there, or a record too short to compare by card, fails the step. Replaces the SORT utility
 * step, step010 of job CREASTMT.
 *
 * <p>The transaction report's sort, {@code carddemo.transactionreport.DailyTransactionSort}, hands
 * its files to the sort library, which takes flat files. This step's input is an indexed file and
 * each record is re-keyed on its way out, so it reads, sorts and writes the records itself.
 */
final class TransactionSort implements Program {

  static final NameRef<VsamFile> INPUT = NameRef.of("SORTIN", VsamFile.class);
  static final NameRef<FlatFile> OUTPUT = NameRef.of("SORTOUT", FlatFile.class);

  // Where a day's transaction record, which carddemo.records.TransactionLayout lays out, holds
  // what the sort uses: the id first, the card number after the 262 bytes that run from the id to
  // the merchant's zip, and the two timestamps right after the card number. The step works on
  // these positions and not through carddemo.records.Transaction, which reads a short record as
  // padded with spaces: here a record too short to compare or re-key fails the step.
  private static final int ID_START = 0;
  private static final int CARD_NUMBER_START = 262;
  private static final int TIMESTAMPS_START = CARD_NUMBER_START + CardNumber.LENGTH;
  // The sort keeps 50 of the timestamps' 52 characters, so the processing timestamp's last two
  // are blanks in the work file, as are the 20 unused bytes that end a transaction record.
  private static final int KEPT_TIMESTAMPS_LENGTH = 50;

  private static final Comparator<byte[]> BY_CARD_THEN_TRANSACTION_ID =
      comparingBytes(CARD_NUMBER_START, CardNumber.LENGTH)
          .thenComparing(comparingBytes(ID_START, Transaction.ID_LENGTH));

  @Override
  public void run(ProgramContext context) throws AbendException {
    VsamFile input = context.resolve(INPUT);
    FlatFile output = context.resolve(OUTPUT);
    List<byte[]> transactions = readAll(input);
    transactions.sort(BY_CARD_THEN_TRANSACTION_ID);
    writeKeyedByCard(transactions, output);
  }

  private static List<byte[]> readAll(VsamFile input) throws AbendException {
    List<byte[]> transactions = new ArrayList<>();
    try {
      input.startBegin();
      for (byte[] record = input.read(ReadDirection.NEXT); record != null;
          record = input.read(ReadDirection.NEXT)) {
        transactions.add(record.clone());
      }
    } catch (DataRepresentationException failure) {
      throw Abend.withReturnCode(
          FAILED_UTILITY_RETURN_CODE, "STEP010 SORTIN read failed: " + failure.getMessage());
    }
    return transactions;
  }

  /** Orders records by the bytes of one field, compared as unsigned values. */
  private static Comparator<byte[]> comparingBytes(int start, int length) {
    return (left, right) ->
        Arrays.compareUnsigned(left, start, start + length, right, start, start + length);
  }

  private static void writeKeyedByCard(List<byte[]> transactions, FlatFile output)
      throws AbendException {
    try {
      for (byte[] transaction : transactions) {
        output.writeRecord(keyedByCard(transaction));
      }
    } catch (Exception failure) {
      // Broad on purpose: a record too short to re-key throws ArrayIndexOutOfBoundsException,
      // and the flat file library may throw exceptions it does not declare. Both end the step
      // with return code 12, as a failed write does.
      throw Abend.withReturnCode(
          FAILED_UTILITY_RETURN_CODE, "STEP010 SORTOUT write failed: " + failure.getMessage());
    }
  }

  /**
   * The work file record of a transaction, which {@link CardTransactionLayout} lays out: the card
   * number, then everything the transaction record holds ahead of its card number, then the
   * timestamps where they were, and blanks to the end.
   */
  private static byte[] keyedByCard(byte[] transaction) {
    byte[] record = new byte[CardTransaction.LENGTH];
    Arrays.fill(record, Ebcdic.SPACE);
    System.arraycopy(transaction, CARD_NUMBER_START, record, 0, CardNumber.LENGTH);
    System.arraycopy(transaction, ID_START, record, CardNumber.LENGTH, CARD_NUMBER_START);
    System.arraycopy(transaction, TIMESTAMPS_START, record, TIMESTAMPS_START,
        KEPT_TIMESTAMPS_LENGTH);
    return record;
  }
}
