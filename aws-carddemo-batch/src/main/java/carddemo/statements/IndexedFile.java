package carddemo.statements;

import carddemo.batch.Stop;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.InputResourceNotFoundException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * An indexed input file of the statement step. The step reports one failure only, a file that is
 * not there; any other, such as a read that fails, ends the run as an unexpected error with
 * nothing printed. So this class catches that one exception itself, where the other jobs use
 * {@link carddemo.batch.Abend#callOrAbend}, which reports every failure.
 */
final class IndexedFile {

  private final NameRef<VsamFile> name;
  private final VsamFile file;

  private IndexedFile(NameRef<VsamFile> name, VsamFile file) {
    this.name = name;
    this.file = file;
  }

  /** Opens the file bound to the name, or reports the reason and stops when it is not there. */
  static IndexedFile open(ProgramContext context, NameRef<VsamFile> name, Stop ifAbsent)
      throws AbendException {
    try {
      return new IndexedFile(name, context.resolve(name));
    } catch (InputResourceNotFoundException absent) {
      throw ifAbsent.reportAndAbend();
    }
  }

  /**
   * Positions the file at its first record and reads it; empty when the file has none. The file
   * is positioned here and not as it is opened, so the cross-reference is positioned only once
   * the customer and account files are open.
   */
  Optional<byte[]> first() {
    try {
      file.startBegin();
    } catch (DataRepresentationException failure) {
      throw unreadable(failure);
    }
    return next();
  }

  /** The record after the one last read, in key order; empty at the end of the file. */
  Optional<byte[]> next() {
    return read(() -> file.read(ReadDirection.NEXT));
  }

  /** The record with the key, or empty when the file holds none. */
  Optional<byte[]> find(byte[] key) {
    return read(() -> file.readAt(key));
  }

  private Optional<byte[]> read(RecordRead read) {
    try {
      return Optional.ofNullable(read.record());
    } catch (DataRepresentationException failure) {
      throw unreadable(failure);
    }
  }

  // The library declares this one checked exception for every call on the file. It is passed on
  // unchecked and unreported, to end the run as an unexpected error.
  private IllegalStateException unreadable(DataRepresentationException failure) {
    return new IllegalStateException(name.name() + " could not be read", failure);
  }

  /** One read from the file: a record, or null where the library finds none. */
  @FunctionalInterface
  private interface RecordRead {
    byte[] record() throws DataRepresentationException;
  }
}
