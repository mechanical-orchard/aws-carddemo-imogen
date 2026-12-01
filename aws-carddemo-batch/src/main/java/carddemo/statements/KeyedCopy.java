package carddemo.statements;

import static carddemo.batch.Abend.FAILED_UTILITY_RETURN_CODE;

import carddemo.batch.Abend;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.core.DataRepresentationException;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * Copies the sorted work file, in order, into the work file keyed by card number and transaction
 * id. A record the keyed file refuses, such as one whose key is already there, ends the step with
 * return code 12; any other failure, such as a sorted file that cannot be read, fails the step.
 * Replaces the IDCAMS REPRO utility step, step020 of job CREASTMT.
 */
final class KeyedCopy implements Program {

  static final NameRef<FlatFile> INPUT = NameRef.of("INFILE", FlatFile.class);
  static final NameRef<VsamFile> OUTPUT = NameRef.of("OUTFILE", VsamFile.class);

  @Override
  public void run(ProgramContext context) throws AbendException {
    FlatFile input = context.resolve(INPUT);
    VsamFile output = context.resolve(OUTPUT);
    try {
      for (byte[] record = input.readRecord(); record != null; record = input.readRecord()) {
        output.write(record);
      }
    } catch (DataRepresentationException failure) {
      throw Abend.withReturnCode(
          FAILED_UTILITY_RETURN_CODE, "STEP020 REPRO failed: " + failure.getMessage());
    }
  }
}
