package carddemo.dataimport;

import carddemo.batch.CurrentDate;
import carddemo.batch.RunDateAndTime;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;
import java.util.Optional;

/**
 * Splits a branch's export file into one file per kind of record (customers, accounts, card
 * cross-references, transactions and cards), each laid out as the system's own file for that kind,
 * and logs every record of a kind it does not know in an error file. Records are taken in
 * sequence-number order, and each one of a known kind is copied, field by field, to the file for
 * that kind. The run then reports how many records it read and placed. Replaces program CBIMPORT,
 * the one program step of job CBIMPORT.
 */
final class CustomerDataImport implements Program {

  private final Clock clock;

  /** A step that reads the date and time from the machine's clock, in its own time zone. */
  CustomerDataImport() {
    this(Clock.systemDefaultZone());
  }

  /** A step that reads the date and time from the given clock. */
  CustomerDataImport(Clock clock) {
    this.clock = clock;
  }

  @Override
  public void run(ProgramContext context) throws AbendException {
    String runDateTime = CurrentDate.of(context, clock);
    OperatorConsole.printStart();
    // Taken apart after the start line is printed: a date and time shorter than fourteen
    // characters fails the step here.
    var dateAndTime = RunDateAndTime.from(runDateTime);
    var exportFile = ExportFile.open(context);
    var outputs = ImportedFiles.open(context);
    OperatorConsole.printImportDateAndTime(dateAndTime);

    var counts = new ImportCounts();
    for (Optional<ExportRecord> next = exportFile.next(); next.isPresent();
        next = exportFile.next()) {
      switch (next.orElseThrow().contents()) {
        case RecordToImport record -> {
          outputs.write(record);
          counts.countImported(record.kind());
        }
        case UnknownRecord unknown -> {
          // The clock is read again for each unknown record logged.
          outputs.write(new UnknownRecordEntry(CurrentDate.of(context, clock), unknown));
          counts.countUnknownRecord();
        }
      }
    }
    // Nothing is checked, but the original reports a clean validation all the same.
    OperatorConsole.printValidationPassed();
    OperatorConsole.printCompleted(counts);
  }
}
