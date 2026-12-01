package carddemo.interest;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.CategoryBalance;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The category balance file, read once from its first balance to its last, in key order: by
 * account, then by category. A failure to open or read it stops the run.
 */
final class CategoryBalanceFile {

  static final NameRef<VsamFile> NAME = NameRef.of("TCATBALF", VsamFile.class);

  private CategoryBalanceFile() {}

  /** Opens the file at its first balance. */
  static RecordsInKeyOrder<CategoryBalance> open(ProgramContext context) throws AbendException {
    return RecordsInKeyOrder.open(
        context,
        NAME,
        CategoryBalance::from,
        StopReason.CATEGORY_BALANCES_NOT_OPENED,
        StopReason.CATEGORY_BALANCE_NOT_READ);
  }
}
