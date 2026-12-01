package carddemo.cardlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.records.CardLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JavaBlackBoxExecutor;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.ExecutableManifest;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * CBACT02C (READCARD job) prints each card record as it is. This test puts control bytes, which
 * are not ordinary text, into the unused tail of a record and compares what the Java prints with
 * what the original COBOL program prints.
 */
@Tag("mobuild")
class CBACT02CControlBytesTest {

  private static final Path MOBUILD_OUT = Path.of("src/test/cobol/mobuild/build");

  static final NameRef<VsamFile> CARDFILE = NameRef.of("CARDFILE", VsamFile.class);

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(CARDFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS",
                VsamClusterDefinition.builder("CARDIDX").primaryKey("pk", 0, 16).build()))
        .build();
  }

  // The card record is 150 bytes; the last 59 (from offset 91) are unused.
  private static final int UNUSED_OFFSET = 91;

  /** Zero bytes and other low control values, none of them a line break. */
  @Test
  void controlBytesArePrintedAsTheOriginalPrintsThem(@TempDir Path tmp) throws Exception {
    compareWithUnusedBytes(tmp, new byte[] {
        (byte) 0x00, (byte) 0x01, (byte) 0x07, (byte) 0x0B, (byte) 0x10, (byte) 0x1F,
        (byte) 0x2F, (byte) 0x3F});
  }

  private void compareWithUnusedBytes(Path tmp, byte[] bytes) throws Exception {
    CardLayout card = new CardLayout();
    card.cardNumber().set("1234567890123456");
    card.accountNumber().set(BigInteger.valueOf(12345678901L));
    card.verificationCode().set(BigInteger.valueOf(123L));
    card.embossedName().set("JOHN DOE                                          ");
    card.expirationDate().set("2027-12-31");
    card.activeStatus().set("Y");
    byte[] image = card.getBytes();
    Arrays.fill(image, UNUSED_OFFSET, image.length, (byte) 0x40);
    System.arraycopy(bytes, 0, image, UNUSED_OFFSET, bytes.length);

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE,
                    List.of(new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image)))))
            .build();

    ExecutableManifest oracle = MobuildBundle.load(MOBUILD_OUT).executable("CBACT02C");
    Evidence reference = new MocobcBatchExecutor(oracle, tmp.resolve("oracle")).running(plan).execute();
    assertThat(reference.get(Exited.class).code())
        .as("oracle exit code; stdout: %s; stderr: %s",
            reference.get(Console.class).stdoutText(),
            reference.get(Console.class).stderrText())
        .isZero();

    ProgramTestRunner java = ProgramTestRunner.builder().program(new CardFileListing()).bindings(bindings()).build();
    Evidence candidate = new JavaBlackBoxExecutor(tmp.resolve("java"), java::run).running(plan).execute();

    Equivalence.initialState(plan.initialState())
        .of(reference, candidate)
        .exitCodes()
        .console()
        .evaluate()
        .assertPasses();
  }
}
