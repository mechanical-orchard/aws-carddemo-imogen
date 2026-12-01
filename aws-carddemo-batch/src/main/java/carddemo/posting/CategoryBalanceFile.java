package carddemo.posting;

import static carddemo.batch.Abend.callOrAbend;
import static carddemo.batch.Abend.runOrAbend;

import carddemo.posting.OperatorConsole.StopReason;
import carddemo.records.CategoryBalance;
import carddemo.records.CategoryBalanceKey;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * The category balance file, opened for update: a balance found by its key, then written new or
 * rewritten in place.
 */
final class CategoryBalanceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TCATBALF", VsamFile.class);

  private final VsamFile file;

  private CategoryBalanceFile(VsamFile file) {
    this.file = file;
  }

  static CategoryBalanceFile open(ProgramContext context) throws AbendException {
    return new CategoryBalanceFile(
        callOrAbend(StopReason.CATEGORY_BALANCES_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /** The balance filed under the key, or empty when the file holds none. */
  Optional<CategoryBalance> find(CategoryBalanceKey key) throws AbendException {
    // Built before the guard: an account number that is not a number must fail the run, not be
    // reported as a read error.
    byte[] keyBytes = key.toBytes();
    byte[] record =
        callOrAbend(StopReason.CATEGORY_BALANCE_NOT_READ, () -> file.readAt(keyBytes));
    return Optional.ofNullable(record).map(CategoryBalance::from);
  }

  /** Files a balance the file does not hold yet. */
  void write(CategoryBalance balance) throws AbendException {
    byte[] record = balance.toBytes();
    runOrAbend(StopReason.CATEGORY_BALANCE_NOT_WRITTEN, () -> file.write(record));
  }

  /** Replaces the balance filed under the same key by this one. */
  void rewrite(CategoryBalance balance) throws AbendException {
    byte[] record = balance.toBytes();
    runOrAbend(StopReason.CATEGORY_BALANCE_NOT_REWRITTEN, () -> file.rewrite(record));
  }
}
