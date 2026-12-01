package carddemo.dataimport;

import static carddemo.dataimport.CbimportRules.A2;
import static carddemo.dataimport.CbimportRules.D2;
import static carddemo.dataimport.CbimportRules.E3;
import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.jobs.FixedClock;
import carddemo.jobs.TestClock;
import carddemo.jobs.WrittenTimestamps;
import carddemo.records.ExportRecordLayout;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=CBIMPORT",
        "spring.batch.job.enabled=false"
})
@Import(TestClock.AsApplicationClock.class)
class CbimportJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("cbimport-integration");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // CURRENT_DATE in the format CustomerDataImport reads (YYYYMMDDHHMMSS, 14 chars).
    // Matching the pinned clock 2024-01-15T10:00:00Z for deterministic ERROUT timestamps.
    private static final String FIXED_DATE = "20240115100000";

    // ERR-TIMESTAMP in ERROUT: YYYYMMDDHHMMSS followed by hundredths and the UTC offset.
    private static final String ERROUT_TIMESTAMP = "\\d{14}(?=00\\+0000)";

    @DynamicPropertySource
    static void locations(DynamicPropertyRegistry registry) {
        registry.add("mo.batch.runtime.file-location-prefix",
                () -> WORK_DIR.resolve("input").toUri().toString());
        registry.add("mo.batch.runtime.mo-archive-location",
                () -> WORK_DIR.resolve("archive").toUri().toString());
        registry.add("mo.batch.runtime.mo-input-snapshot-location",
                () -> WORK_DIR.resolve("snapshot").toUri().toString());
    }

    @Autowired
    JobLauncherTestUtils jobLauncherTestUtils;

    @Autowired
    Job cbimport;

    @BeforeEach
    void setJob() {
        jobLauncherTestUtils.setJob(cbimport);
    }

    @Test
    void happyPath(@TempDir Path ptrWork) throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        // One C record (customer → CUSTOUT) and one Z record (unknown type → ERROUT).
        ExportRecordLayout recC = new ExportRecordLayout();
        recC.initializeWithFiller();
        recC.kindCode().set("C");
        recC.sequenceNumber().set(BigInteger.valueOf(1));
        recC.customerData().customerNumber().set(BigInteger.valueOf(100000001));
        recC.customerData().firstName().set("JOHN");
        recC.customerData().lastName().set("DOE");
        recC.customerData().stateCode().set("NY");
        recC.customerData().countryCode().set("USA");
        recC.customerData().zipCode().set("10001");
        recC.customerData().socialSecurityNumber().set(BigInteger.valueOf(123456789));
        recC.customerData().dateOfBirth().set("1980-06-15");
        recC.customerData().eftAccountId().set("EFT0000001");
        recC.customerData().primaryCardHolderIndicator().set("Y");
        recC.customerData().ficoCreditScore().set(BigInteger.valueOf(750));

        ExportRecordLayout recZ = new ExportRecordLayout();
        recZ.initializeWithFiller();
        recZ.kindCode().set("Z");
        recZ.sequenceNumber().set(BigInteger.valueOf(2));

        List<byte[]> records = List.of(recC.getBytes(), recZ.getBytes());

        // Drive ProgramTestRunner to get expected bytes from both C and Z records.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataImportJob.EXPORT_DATASET, records);
        ProgramTestRunner.builder()
                .program(new CustomerDataImport())
                .bindings(DataImportJob.CUSTOMER_DATA_IMPORT_BINDINGS)
                .build()
                .run(ptrWork, Map.of("CURRENT_DATE", FIXED_DATE));

        byte[] expectedCustout = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.CUSTDATA.IMPORT"));
        byte[] expectedErrout  = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"));

        // Seed the production job's input with the same records.
        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataImportJob.EXPORT_DATASET, records);

        // Launch without passing any EXEC PARM (CBIMPORT has none); CURRENT_DATE pins the
        // date and time so the output is the same on every run.
        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addString("CURRENT_DATE", FIXED_DATE)
                        .addLong("run", 1L)
                        .toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        Path archiveDir = WORK_DIR.resolve("archive");
        byte[] actualCustout = Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.CUSTDATA.IMPORT"));
        byte[] actualErrout  = Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"));

        assertThat(actualCustout).as("CUSTOUT bytes").isEqualTo(expectedCustout);
        assertThat(actualErrout).as("ERROUT bytes").isEqualTo(expectedErrout);
        assertThat(actualCustout.length / 500).as("CUSTOUT record count").isEqualTo(1);
        assertThat(actualErrout.length / 132).as("ERROUT record count").isEqualTo(1);
        assertThat(WrittenTimestamps.in(archiveDir.resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"),
                ERROUT_TIMESTAMP, "yyyyMMddHHmmss"))
                .as("ERROUT timestamp is the supplied CURRENT_DATE")
                .containsOnly(LocalDateTime.of(2024, 1, 15, 10, 0, 0));
        assertThat(WrittenTimestamps.in(archiveDir.resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"),
                ERROUT_TIMESTAMP, "yyyyMMddHHmmss"))
                .as(A2)
                .containsOnly(LocalDateTime.of(2024, 1, 15, 10, 0, 0));
    }

    @Test
    void abendStep01OnMissingExpfile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(DataImportJob.EXPORT_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addString("CURRENT_DATE", FIXED_DATE)
                        .addLong("run", 2L)
                        .toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step01Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step01"))
                .findFirst()
                .orElseThrow();
        assertThat(step01Exec.getExitStatus().getExitCode()).isEqualTo("1");
        assertThat(exec.getStatus()).as(E3).isEqualTo(BatchStatus.FAILED);
    }

    /**
     * Unexpected error: CBIMPORT throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("CBIMPORT: Starting Customer Data Import", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addString("CURRENT_DATE", FIXED_DATE)
                            .addLong("run", 30L)
                            .toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step01"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step01 exit code after an unexpected error")
                .isEqualTo("FAILED");
    }

    /**
     * No CURRENT_DATE from the launcher: the program takes the date and time from the system
     * clock, as the COBOL does. The job completes and the timestamp written to ERROUT is the
     * clock's local time, its hundredths of a second and its offset from UTC.
     */
    @Test
    void usesSystemClockWithoutCurrentDate() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        // One Z record (unknown type): the only record type that writes a timestamp, to ERROUT.
        ExportRecordLayout recZ = new ExportRecordLayout();
        recZ.initializeWithFiller();
        recZ.kindCode().set("Z");
        recZ.sequenceNumber().set(BigInteger.valueOf(1));

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataImportJob.EXPORT_DATASET, List.of(recZ.getBytes()));

        JobExecution exec;
        try (FixedClock fixed = FixedClock.inPlace()) {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addLong("run", 40L)
                            .toJobParameters());
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"),
                        "\\d{16}[+-]\\d{4}"))
                .as("ERROUT timestamp is the clock's local time, hundredths and offset from UTC")
                .containsExactly("2031030909253647-0500");
        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"),
                        "\\d{16}[+-]\\d{4}"))
                .as(A2 + "; " + D2)
                .containsExactly("2031030909253647-0500");
    }

    /**
     * Two records of unknown type, launched without CURRENT_DATE under a clock that moves one
     * second forward each time it is read. It shows that each error record is stamped with the
     * clock when that record is rejected, which a comparison of the program alone cannot show:
     * there the clock is the fixed CURRENT_DATE and does not move.
     */
    @Test
    void stampsEachRejectedRecordWithTheClockWhenItIsRejected() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        ExportRecordLayout recP = new ExportRecordLayout();
        recP.initializeWithFiller();
        recP.kindCode().set("P");
        recP.sequenceNumber().set(BigInteger.valueOf(1));

        ExportRecordLayout recQ = new ExportRecordLayout();
        recQ.initializeWithFiller();
        recQ.kindCode().set("Q");
        recQ.sequenceNumber().set(BigInteger.valueOf(2));

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataImportJob.EXPORT_DATASET,
                        List.of(recP.getBytes(), recQ.getBytes()));

        // Read once for the import date and time at the start, then once per rejected record.
        JobExecution exec;
        TestClock.use(new SteppingClock(FixedClock.CLOCK));
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addLong("run", 50L)
                            .toJobParameters());
        } finally {
            TestClock.use(null);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.IMPORT.ERRORS"),
                        "\\d{16}[+-]\\d{4}"))
                .as(D2)
                .containsExactly("2031030909253747-0500", "2031030909253847-0500");
    }

    /** A clock that starts where another stands and moves one second forward at each reading. */
    private static final class SteppingClock extends Clock {

        private final Clock start;
        private final AtomicInteger readings = new AtomicInteger();

        SteppingClock(Clock start) {
            this.start = start;
        }

        @Override
        public ZoneId getZone() {
            return start.getZone();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new SteppingClock(start.withZone(zone));
        }

        @Override
        public Instant instant() {
            return start.instant().plus(Duration.ofSeconds(readings.getAndIncrement()));
        }
    }
}
