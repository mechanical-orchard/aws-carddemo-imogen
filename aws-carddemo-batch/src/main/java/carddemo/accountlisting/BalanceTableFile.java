package carddemo.accountlisting;

import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The balance table file, written in the order the accounts are read: one balance table per
 * account.
 */
final class BalanceTableFile {

  static final NameRef<FlatFile> NAME = NameRef.of("ARRYFILE", FlatFile.class);

  private final FlatFile file;

  private BalanceTableFile(FlatFile file) {
    this.file = file;
  }

  static BalanceTableFile open(ProgramContext context) {
    return new BalanceTableFile(context.resolve(NAME));
  }

  void write(BalanceTable balanceTable) {
    file.writeRecord(balanceTable.toBytes());
  }
}
