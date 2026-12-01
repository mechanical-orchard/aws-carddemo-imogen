package carddemo.batch;

import static carddemo.batch.Abend.callOrAbend;

import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;
import java.util.function.Function;

/**
 * An indexed file read once from its first record to its last, in key order, each record handed on
 * as its record type. Any failure to open the file or to read from it stops the run with the
 * reason its job gives for that.
 */
public final class RecordsInKeyOrder<T> {

  private final VsamFile file;
  private final Function<byte[], T> recordOf;
  private final Stop notRead;

  private RecordsInKeyOrder(VsamFile file, Function<byte[], T> recordOf, Stop notRead) {
    this.file = file;
    this.recordOf = recordOf;
    this.notRead = notRead;
  }

  /**
   * Opens the file the step knows by the name, at its first record. A file that cannot be opened
   * or positioned there stops the run as {@code notOpened} says; a later read that fails stops it
   * as {@code notRead} says.
   */
  public static <T> RecordsInKeyOrder<T> open(
      ProgramContext context,
      NameRef<VsamFile> name,
      Function<byte[], T> recordOf,
      Stop notOpened,
      Stop notRead)
      throws AbendException {
    VsamFile file = callOrAbend(notOpened, () -> {
      VsamFile resolved = context.resolve(name);
      resolved.startBegin();
      return resolved;
    });
    return new RecordsInKeyOrder<>(file, recordOf, notRead);
  }

  /** The record after the last one read, or empty once every record has been read. */
  public Optional<T> next() throws AbendException {
    byte[] record = callOrAbend(notRead, () -> file.read(ReadDirection.NEXT));
    return Optional.ofNullable(record).map(recordOf);
  }
}
