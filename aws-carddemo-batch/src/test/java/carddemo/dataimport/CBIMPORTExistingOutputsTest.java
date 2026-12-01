package carddemo.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.records.ExportRecordLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JavaBlackBoxExecutor;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.ExecutableManifest;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.math.BigInteger;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * CBIMPORT run when its six output files already exist and hold records from an earlier run. The
 * Java is run beside the original COBOL program on the same input and everything they write and
 * print is compared.
 *
 * <p>This is the program on its own. On the mainframe the job definition asks for each output
 * file to be created new, so a second run of the whole job would be refused before the program
 * started; that rule belongs to the job, not to the program, and is not what this test covers.
 */
@Tag("mobuild")
class CBIMPORTExistingOutputsTest {

  private static final Path MOBUILD_OUT = Path.of("src/test/cobol/mobuild/build");

  private static final Instant FIXED_CLOCK = Instant.parse("2024-01-15T10:00:00Z");

  static final NameRef<VsamFile> EXPFILE = NameRef.of("EXPFILE", VsamFile.class);
  static final NameRef<FlatFile> CUSTOUT = NameRef.of("CUSTOUT", FlatFile.class);
  static final NameRef<FlatFile> ACCTOUT = NameRef.of("ACCTOUT", FlatFile.class);
  static final NameRef<FlatFile> XREFOUT = NameRef.of("XREFOUT", FlatFile.class);
  static final NameRef<FlatFile> TRNXOUT = NameRef.of("TRNXOUT", FlatFile.class);
  static final NameRef<FlatFile> CARDOUT = NameRef.of("CARDOUT", FlatFile.class);
  static final NameRef<FlatFile> ERROUT = NameRef.of("ERROUT", FlatFile.class);

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(EXPFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.EXPORT.DATA",
                VsamClusterDefinition.builder("AWS.M2.CARDDEMO.EXPORT.DATA").primaryKey("pk", 27, 4).build()))
        .bind(CUSTOUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CUSTDATA.IMPORT", Codecs.fixed(500)))
        .bind(ACCTOUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.IMPORT", Codecs.fixed(300)))
        .bind(XREFOUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CARDXREF.IMPORT", Codecs.fixed(50)))
        .bind(TRNXOUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.IMPORT", Codecs.fixed(350)))
        .bind(CARDOUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CARDDATA.IMPORT", Codecs.fixed(150)))
        .bind(ERROUT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.IMPORT.ERRORS", Codecs.fixed(132)))
        .build();
  }

  /**
   * Every output file starts with two records left by an earlier run. The export file holds one
   * customer and one record of an unknown type, so this run writes one customer record and one
   * error record and nothing to the other four files.
   */
  @Test
  void outputFilesAlreadyHoldRecordsFromAnEarlierRun(@TempDir Path tmp) throws Exception {
    ExportRecordLayout customer = new ExportRecordLayout();
    customer.initializeWithFiller();
    customer.kindCode().set("C");
    customer.sequenceNumber().set(BigInteger.valueOf(1));
    customer.customerData().customerNumber().set(BigInteger.valueOf(100000001));
    customer.customerData().firstName().set("JOHN");
    customer.customerData().lastName().set("DOE");
    customer.customerData().stateCode().set("NY");
    customer.customerData().countryCode().set("USA");
    customer.customerData().zipCode().set("10001");
    customer.customerData().socialSecurityNumber().set(BigInteger.valueOf(123456789));
    customer.customerData().dateOfBirth().set("1980-06-15");
    customer.customerData().eftAccountId().set("EFT0000001");
    customer.customerData().primaryCardHolderIndicator().set("Y");
    customer.customerData().ficoCreditScore().set(BigInteger.valueOf(750));

    ExportRecordLayout unknownType = new ExportRecordLayout();
    unknownType.initializeWithFiller();
    unknownType.kindCode().set("Z");
    unknownType.sequenceNumber().set(BigInteger.valueOf(2));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(EXPFILE, List.of(keyed(customer), keyed(unknownType))),
                    RecordsContent.inOrder(CUSTOUT, leftOver(500)),
                    RecordsContent.inOrder(ACCTOUT, leftOver(300)),
                    RecordsContent.inOrder(XREFOUT, leftOver(50)),
                    RecordsContent.inOrder(TRNXOUT, leftOver(350)),
                    RecordsContent.inOrder(CARDOUT, leftOver(150)),
                    RecordsContent.inOrder(ERROUT, leftOver(132))))
            .observe(ObservationRequest.records(CUSTOUT))
            .observe(ObservationRequest.records(ACCTOUT))
            .observe(ObservationRequest.records(XREFOUT))
            .observe(ObservationRequest.records(TRNXOUT))
            .observe(ObservationRequest.records(CARDOUT))
            .observe(ObservationRequest.records(ERROUT))
            .build();

    ExecutableManifest oracle = MobuildBundle.load(MOBUILD_OUT).executable("CBIMPORT");
    Evidence reference = new MocobcBatchExecutor(oracle, tmp.resolve("oracle")).running(plan).execute();
    assertThat(reference.get(Exited.class).code())
        .as("oracle exit code; stdout: %s; stderr: %s",
            reference.get(Console.class).stdoutText(),
            reference.get(Console.class).stderrText())
        .isZero();
    // The original replaces what was there: only this run's records remain.
    assertThat(reference.get(RecordsContent.class, CUSTOUT).records()).hasSize(1);
    assertThat(reference.get(RecordsContent.class, ERROUT).records()).hasSize(1);
    assertThat(reference.get(RecordsContent.class, ACCTOUT).records()).isEmpty();

    ProgramTestRunner java = ProgramTestRunner.builder().program(new CustomerDataImport()).bindings(bindings()).build();
    Evidence candidate = new JavaBlackBoxExecutor(tmp.resolve("java"), java::run).running(plan).execute();

    Equivalence.initialState(plan.initialState())
        .of(reference, candidate)
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console()
        .evaluate()
        .assertPasses();
  }

  private static RecordsChanged.Record keyed(ExportRecordLayout record) {
    byte[] image = record.getBytes();
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 27, 31), image);
  }

  /** Two records of the given length filled with the letter X, standing for an earlier run's output. */
  private static List<byte[]> leftOver(int recordLength) {
    byte[] record = new byte[recordLength];
    Arrays.fill(record, (byte) 0xE7);
    return List.of(record, record.clone());
  }
}
