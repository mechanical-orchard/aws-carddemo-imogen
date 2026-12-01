package carddemo.transactionreport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.transactionreport.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Arrays;
import java.util.Optional;

/** The date parameters, whose first record gives the reporting period. */
final class DateParameterFile {

  static final NameRef<FlatFile> NAME = NameRef.of("DATEPARM", FlatFile.class);

  /** The date parameters are read as fixed-width records of this many bytes. */
  static final int RECORD_LENGTH = 80;

  private final FlatFile file;

  private DateParameterFile(FlatFile file) {
    this.file = file;
  }

  static DateParameterFile open(ProgramContext context) throws AbendException {
    return new DateParameterFile(
        callOrAbend(StopReason.DATE_PARAMETERS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /**
   * The reporting period the first record gives, or empty when the file holds no record. Later
   * records are not read. A read that fails ends the step as an unexpected error, with no stop
   * line.
   */
  Optional<ReportingPeriod> reportingPeriod() {
    return Optional.ofNullable(file.readRecord()).map(DateParameterFile::periodIn);
  }

  // Only the two dates at the front of the record are read. A record too short to hold them is
  // padded with zero bytes.
  private static ReportingPeriod periodIn(byte[] record) {
    var layout = new DateParameterLayout();
    layout.set(Arrays.copyOf(record, layout.getBytes().length));
    return new ReportingPeriod(layout.startDate().get(), layout.endDate().get());
  }
}
