package carddemo.transactionreport;

import static carddemo.batch.Abend.FAILED_UTILITY_RETURN_CODE;

import carddemo.batch.Abend;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * Copies every transaction from the keyed transaction file to a new backup generation, in the
 * order of their ids and byte for byte. A failure the file library reports as its own ends the
 * step with return code 12; any other failure fails the step. Replaces the IDCAMS REPRO utility
 * step, the first step of job TRANREPT.
 */
final class TransactionBackup implements Program {

  static final NameRef<VsamFile> INPUT = NameRef.of("FILEIN", VsamFile.class);
  static final NameRef<FlatFile> OUTPUT = NameRef.of("FILEOUT", FlatFile.class);

  @Override
  public void run(ProgramContext context) throws AbendException {
    VsamFile transactions = context.resolve(INPUT);
    FlatFile backup = context.resolve(OUTPUT);
    try {
      transactions.startBegin();
      for (byte[] record = transactions.read(ReadDirection.NEXT); record != null;
          record = transactions.read(ReadDirection.NEXT)) {
        backup.writeRecord(record);
      }
    } catch (DataRepresentationException failure) {
      throw Abend.withReturnCode(
          FAILED_UTILITY_RETURN_CODE, "REPRO failed: " + failure.getMessage());
    }
  }
}
