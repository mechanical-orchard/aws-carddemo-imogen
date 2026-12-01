package carddemo.dataimport;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.dataimport.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * The export file the import reads, once from its first record to its last, in sequence-number
 * order. A failed read is not reported: it ends the step as an unexpected error.
 */
final class ExportFile {

  static final NameRef<VsamFile> NAME = NameRef.of("EXPFILE", VsamFile.class);

  private final VsamFile file;

  private ExportFile(VsamFile file) {
    this.file = file;
  }

  /**
   * Opens the export file at its first record. If it cannot be opened or positioned there, for any
   * reason, reports that and stops the run.
   */
  static ExportFile open(ProgramContext context) throws AbendException {
    VsamFile file = callOrAbend(StopReason.EXPORT_NOT_OPENED, () -> openAtFirstRecord(context));
    return new ExportFile(file);
  }

  /** The record after the last one read, or empty once every record has been read. */
  Optional<ExportRecord> next() {
    byte[] record;
    try {
      record = file.read(ReadDirection.NEXT);
    } catch (DataRepresentationException failure) {
      // Not a stop the operator is told of: the step fails with the library's exception as cause.
      throw new RuntimeException(failure);
    }
    return Optional.ofNullable(record).map(ExportRecord::from);
  }

  private static VsamFile openAtFirstRecord(ProgramContext context)
      throws DataRepresentationException {
    VsamFile file = context.resolve(NAME);
    file.startBegin();
    return file;
  }
}
