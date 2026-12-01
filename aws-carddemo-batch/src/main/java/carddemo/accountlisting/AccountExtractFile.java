package carddemo.accountlisting;

import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/** The extract file, written in the order the accounts are read: one extract per account. */
final class AccountExtractFile {

  static final NameRef<FlatFile> NAME = NameRef.of("OUTFILE", FlatFile.class);

  private final FlatFile file;

  private AccountExtractFile(FlatFile file) {
    this.file = file;
  }

  static AccountExtractFile open(ProgramContext context) {
    return new AccountExtractFile(context.resolve(NAME));
  }

  void write(AccountExtract extract) {
    file.writeRecord(extract.toBytes());
  }
}
