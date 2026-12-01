package carddemo.dataexport;

import carddemo.batch.CurrentDate;
import carddemo.batch.RunDateAndTime;
import carddemo.records.RecordKind;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;
import java.util.Optional;

/**
 * Copies a branch's customer data into one export file: every customer, account, card
 * cross-reference, transaction and card, in that order, each file in key order. Each record is
 * stamped with its kind, the run's date and time, its sequence number in the file and the branch
 * and region it comes from. The run then reports how many records of each kind it copied.
 * Replaces program CBEXPORT, the second step of job CBEXPORT.
 */
final class CustomerDataExport implements Program {

  private final Clock clock;

  /** A step that reads the date and time from the machine's clock, in its own time zone. */
  CustomerDataExport() {
    this(Clock.systemDefaultZone());
  }

  /** A step that reads the date and time from the given clock. */
  CustomerDataExport(Clock clock) {
    this.clock = clock;
  }

  @Override
  public void run(ProgramContext context) throws AbendException {
    // Read before anything is printed: a malformed CURRENT_DATE stops the step with no output.
    var dateAndTime = RunDateAndTime.from(CurrentDate.of(context, clock));
    OperatorConsole.printStart();
    var customers = SourceFile.openCustomers(context);
    var accounts = SourceFile.openAccounts(context);
    var crossReferences = SourceFile.openCardCrossReferences(context);
    var transactions = SourceFile.openTransactions(context);
    var cards = SourceFile.openCards(context);
    var exportFile = ExportFile.open(context);
    OperatorConsole.printExportDateAndTime(dateAndTime);

    var stamps = new ExportStamps(dateAndTime);
    var counts = new ExportCounts();
    exportAll(customers, exportFile::write, stamps, counts);
    exportAll(accounts, exportFile::write, stamps, counts);
    exportAll(crossReferences, exportFile::write, stamps, counts);
    exportAll(transactions, exportFile::write, stamps, counts);
    exportAll(cards, exportFile::write, stamps, counts);
    OperatorConsole.printCompleted(counts);
  }

  /**
   * Copies every record of the file to the export, in key order, stamping each as the next
   * record and counting it once it is written, and reports how many it copied.
   */
  private static <T> void exportAll(
      SourceFile<T> input, ExportWriter<T> export, ExportStamps stamps, ExportCounts counts)
      throws AbendException {
    RecordKind kind = input.kind();
    OperatorConsole.printProcessing(kind);
    for (Optional<T> next = input.first(); next.isPresent(); next = input.next()) {
      export.write(stamps.next(kind), next.orElseThrow());
      counts.countWritten(kind);
    }
    OperatorConsole.printExported(kind, counts.written(kind));
  }

  /**
   * Writes one record to the export with its stamp; ExportFile has one such method for each kind
   * of record.
   */
  @FunctionalInterface
  private interface ExportWriter<T> {
    void write(ExportStamps.Stamp stamp, T record) throws AbendException;
  }
}
