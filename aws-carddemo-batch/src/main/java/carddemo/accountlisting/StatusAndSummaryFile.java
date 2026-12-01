package carddemo.accountlisting;

import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The status and summary file, written in the order the accounts are read: for each account, its
 * status entry and then its summary. Its records vary in length.
 */
final class StatusAndSummaryFile {

  static final NameRef<FlatFile> NAME = NameRef.of("VBRCFILE", FlatFile.class);

  private final FlatFile file;

  private StatusAndSummaryFile(FlatFile file) {
    this.file = file;
  }

  static StatusAndSummaryFile open(ProgramContext context) {
    return new StatusAndSummaryFile(context.resolve(NAME));
  }

  /** Writes the account's status entry, then its summary, each as a record of its own length. */
  void write(AccountStatusEntry statusEntry, AccountSummary summary) {
    file.writeRecord(statusEntry.toBytes());
    file.writeRecord(summary.toBytes());
  }
}
