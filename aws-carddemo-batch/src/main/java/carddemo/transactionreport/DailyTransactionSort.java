package carddemo.transactionreport;

import carddemo.batch.Abend;
import carddemo.records.CardNumber;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import com.mechanicalorchard.mosort.Sorter;
import com.mechanicalorchard.mosort.Sorter.RecordFormat;
import com.mechanicalorchard.mosort.SorterConfiguration;
import java.nio.file.Path;

/**
 * Picks the transactions processed from 2022-01-01 to 2022-07-06 out of the backup and writes
 * them, sorted by card number, to the daily transaction file. These dates are fixed in the job and
 * are not the report's period, which the report step reads from its date parameters. Any failure
 * while sorting ends the step with return code 16. Replaces the SORT utility step, the second step
 * of job TRANREPT.
 *
 * <p>Both files are flat and the records pass through unchanged, so the sort library does the
 * work from the SORT step's own control statements. The statements job's sort,
 * {@code carddemo.statements.TransactionSort}, reads an indexed file and reshapes each record,
 * and so sorts in memory.
 */
final class DailyTransactionSort implements Program {

  static final NameRef<FlatFile> INPUT = NameRef.of("SORTIN", FlatFile.class);
  static final NameRef<FlatFile> OUTPUT = NameRef.of("SORTOUT", FlatFile.class);

  // Columns count from 1. The card number is ordered as a number read from the digit half of each
  // byte (ZD), with the sign in the last byte, ascending (A). The processing date, the first ten
  // characters of the processing timestamp, is compared as characters (CH).
  private static final int CARD_NUMBER_COLUMN = 263;
  private static final int PROCESSING_DATE_COLUMN = 305;
  private static final int DATE_LENGTH = 10;
  private static final String FIRST_DATE = "2022-01-01";
  private static final String LAST_DATE = "2022-07-06";
  private static final String PROCESSING_DATE = PROCESSING_DATE_COLUMN + "," + DATE_LENGTH + ",CH";
  private static final String WITHIN_PERIOD_BY_CARD =
      " SORT FIELDS=(" + CARD_NUMBER_COLUMN + "," + CardNumber.LENGTH + ",ZD,A)\n"
          + " INCLUDE COND=(" + PROCESSING_DATE + ",GE,C'" + FIRST_DATE + "',AND,\n"
          + "         " + PROCESSING_DATE + ",LE,C'" + LAST_DATE + "')\n";
  private static final int FAILED_RETURN_CODE = 16;

  @Override
  public void run(ProgramContext context) throws AbendException {
    FlatFile backup = context.resolve(INPUT);
    FlatFile dailyTransactions = context.resolve(OUTPUT);
    Path sorted = dailyTransactions.ensureLocal();
    // Sorted by the sort library, which reads the SORT step's own control statements: the
    // selection by date and the comparison of card numbers as signed numbers are its work. The
    // job defines both files with fixed records of a transaction's length.
    try {
      new Sorter().sort(SorterConfiguration.builder()
          .inputDatasets(backup.ensureLocalParts().stream()
              .map(part -> new Sorter.Dataset(part, new RecordFormat.Fixed(Transaction.LENGTH)))
              .toList())
          .outputDataset(new Sorter.Dataset(sorted, new RecordFormat.Fixed(Transaction.LENGTH)))
          .controlStatements(WITHIN_PERIOD_BY_CARD)
          .build());
    } catch (Exception failure) {
      // The sort library fails with exceptions it does not declare, and the step reports any of
      // them with its own message.
      throw Abend.withReturnCode(FAILED_RETURN_CODE, "SORT failed: " + failure.getMessage());
    }
  }
}
