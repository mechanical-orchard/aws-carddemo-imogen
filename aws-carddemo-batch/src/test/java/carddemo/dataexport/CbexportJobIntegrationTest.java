package carddemo.dataexport;

import static carddemo.dataexport.CbexportRules.A2;
import static carddemo.dataexport.CbexportRules.A3;
import static carddemo.dataexport.CbexportRules.E4;
import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.jobs.FixedClock;
import carddemo.jobs.TestClock;
import carddemo.jobs.WrittenTimestamps;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CardLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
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
        "spring.batch.job.name=CBEXPORT",
        "spring.batch.job.enabled=false"
})
@Import(TestClock.AsApplicationClock.class)
class CbexportJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("cbexport-integration");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // CURRENT_DATE in the format CustomerDataExport reads (YYYYMMDDHHMMSS, 14 chars).
    // Matching the pinned clock 2024-01-15T10:00:00Z for deterministic output timestamps.
    private static final String FIXED_DATE = "20240115100000";

    // EXPORT-TIMESTAMP in every EXPFILE record: "YYYY-MM-DD HH:MM:SS.00".
    private static final String EXPORT_TIMESTAMP =
            "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}(?=\\.00)";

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
    Job cbexport;

    @BeforeEach
    void setJob() throws IOException {
        jobLauncherTestUtils.setJob(cbexport);
        for (String sub : List.of("input", "archive", "snapshot")) {
            Path dir = WORK_DIR.resolve(sub);
            deleteRecursively(dir);
            Files.createDirectories(dir);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) return;
        if (Files.isDirectory(path)) {
            try (Stream<Path> entries = Files.list(path)) {
                for (Path child : entries.toList()) deleteRecursively(child);
            }
        }
        Files.deleteIfExists(path);
    }

    /**
     * One record of each kind. Asserts COMPLETED, 5 records in EXPFILE,
     * and that the bytes match what ProgramTestRunner produces with the same input.
     * CURRENT_DATE is supplied as a job parameter (no EXEC PARM in JCL) so the output is the
     * same on every run.
     */
    @Test
    void happyPath(@TempDir Path ptrWork) throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        // Build one input record per entity type.
        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(100000001));
        cust.firstName().set("JOHN");
        cust.middleName().set("Q");
        cust.lastName().set("DOE");
        cust.addressLine1().set("123 MAIN ST");
        cust.stateCode().set("NY");
        cust.countryCode().set("USA");
        cust.zipCode().set("10001");
        cust.phoneNumber1().set("555-123-4567");
        cust.socialSecurityNumber().set(BigInteger.valueOf(123456789));
        cust.governmentIssuedId().set("DL123456789");
        cust.dateOfBirth().set("1980-06-15");
        cust.eftAccountId().set("EFT0000001");
        cust.primaryCardHolderIndicator().set("Y");
        cust.ficoCreditScore().set(BigInteger.valueOf(750));

        AccountLayout acct = new AccountLayout();
        acct.accountNumber().set(BigInteger.valueOf(12345678901L));
        acct.activeStatus().set("Y");
        acct.currentBalance().set(new BigDecimal("-12345.67"));
        acct.creditLimit().set(new BigDecimal("50000.00"));
        acct.cashCreditLimit().set(new BigDecimal("10000.00"));
        acct.openDate().set("2020-01-01");
        acct.expirationDate().set("2027-01-01");
        acct.reissueDate().set("2024-01-01");
        acct.cycleCredit().set(new BigDecimal("500.00"));
        acct.cycleDebit().set(new BigDecimal("-250.00"));
        acct.zipCode().set("10001");
        acct.disclosureGroup().set("GOLD");

        CardCrossReferenceLayout xref = new CardCrossReferenceLayout();
        xref.cardNumber().set("4111111111111111");
        xref.customerNumber().set(BigInteger.valueOf(100000001));
        xref.accountNumber().set(BigInteger.valueOf(12345678901L));

        TransactionLayout tran = new TransactionLayout();
        tran.id().set("TXN0000000000001");
        tran.typeCode().set("DR");
        tran.categoryCode().set(BigInteger.valueOf(1234));
        tran.source().set("ONLINE");
        tran.description().set("Purchase at merchant");
        tran.amount().set(new BigDecimal("-500.00"));
        tran.merchantId().set(BigInteger.valueOf(999000001));
        tran.merchantName().set("ACME CORP");
        tran.merchantCity().set("NEW YORK");
        tran.merchantZip().set("10001");
        tran.cardNumber().set("4111111111111111");
        tran.originTimestamp().set("2024-01-15T09:00:00.000000");
        tran.processingTimestamp().set("2024-01-15T09:00:01.000000");

        CardLayout card = new CardLayout();
        card.cardNumber().set("4111111111111111");
        card.accountNumber().set(BigInteger.valueOf(12345678901L));
        card.verificationCode().set(BigInteger.valueOf(123));
        card.embossedName().set("JOHN Q DOE");
        card.expirationDate().set("2027-01-01");
        card.activeStatus().set("Y");

        // Compute expected bytes by driving ProgramTestRunner with the same input.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataExportJob.CUSTOMERS_DATASET, List.of(cust.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataExportJob.ACCOUNTS_DATASET, List.of(acct.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataExportJob.CARD_CROSS_REFERENCE_DATASET, List.of(xref.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataExportJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(DataExportJob.CARDS_DATASET, List.of(card.getBytes()));

        ProgramTestRunner.builder()
                .program(new CustomerDataExport())
                .bindings(DataExportJob.CUSTOMER_DATA_EXPORT_BINDINGS)
                .build()
                .run(ptrWork, Map.of("CURRENT_DATE", FIXED_DATE));

        byte[] expectedExpfile = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.EXPORT.DATA"));

        // Seed the production job's input with the same records.
        Path inputDir = WORK_DIR.resolve("input");
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataExportJob.CUSTOMERS_DATASET, List.of(cust.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataExportJob.ACCOUNTS_DATASET, List.of(acct.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataExportJob.CARD_CROSS_REFERENCE_DATASET, List.of(xref.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataExportJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(DataExportJob.CARDS_DATASET, List.of(card.getBytes()));

        // Launch without passing any EXEC PARM (STEP02 has none in the JCL).
        // CURRENT_DATE pins the export date and time; there is no JCL-default value.
        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addString("CURRENT_DATE", FIXED_DATE)
                        .addLong("run", 1L)
                        .toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        Path archiveDir = WORK_DIR.resolve("archive");
        byte[] actualExpfile = Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.EXPORT.DATA"));

        // VSAM cluster binary format stores records with index overhead; byte-for-byte
        // equality against ProgramTestRunner output proves both content and structure.
        assertThat(actualExpfile).as("EXPFILE bytes").isEqualTo(expectedExpfile);
        assertThat(WrittenTimestamps.in(archiveDir.resolve("AWS.M2.CARDDEMO.EXPORT.DATA"),
                EXPORT_TIMESTAMP, "yyyy-MM-dd HH:mm:ss"))
                .as("export timestamp is the supplied CURRENT_DATE")
                .containsOnly(LocalDateTime.of(2024, 1, 15, 10, 0, 0));
        assertThat(WrittenTimestamps.text(archiveDir.resolve("AWS.M2.CARDDEMO.EXPORT.DATA"),
                EXPORT_TIMESTAMP))
                .as(A3)
                .isNotEmpty()
                .containsOnly("2024-01-15 10:00:00");

        // Explicit record count: 1 customer + 1 account + 1 xref + 1 transaction + 1 card = 5.
        // VSAM KSDS data is stored in SQLite; count rows in EXPFILEIDX (the table name matches
        // VsamClusterDefinition.builder("EXPFILEIDX") in exportDataset()).
        try (java.sql.Connection conn = java.sql.DriverManager.getConnection(
                     "jdbc:sqlite:" + archiveDir.resolve("AWS.M2.CARDDEMO.EXPORT.DATA").toAbsolutePath());
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM EXPFILEIDX")) {
            assertThat(rs.getInt(1)).as("EXPFILE record count").isEqualTo(5);
        }
    }

    /**
     * CUSTFILE is missing: opening it stops the program with code 1, and the job reports FAILED.
     * CURRENT_DATE is supplied so the program reaches the file-open call.
     */
    @Test
    void abendStep02OnMissingCustfile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");

        // Mark CUSTFILE absent; this is the first file the program opens.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(DataExportJob.CUSTOMERS_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addString("CURRENT_DATE", FIXED_DATE)
                        .addLong("run", 2L)
                        .toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step02Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step02"))
                .findFirst()
                .orElseThrow();
        assertThat(step02Exec.getExitStatus().getExitCode())
                .as("step02 abend exit code")
                .isEqualTo("1");
        assertThat(step02Exec.getExitStatus().getExitCode()).as(E4).isEqualTo("1");
        assertThat(exec.getStatus()).as(E4).isEqualTo(BatchStatus.FAILED);
    }

    /**
     * Unexpected error: CBEXPORT throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("CBEXPORT: Starting Customer Data Export", savedOut));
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
                .filter(s -> s.getStepName().equals("step02"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step02 exit code after an unexpected error")
                .isEqualTo("FAILED");
    }

    /**
     * No CURRENT_DATE from the launcher: the program takes the date and time from the system
     * clock, as the COBOL does. The job completes and the timestamp in the exported record is
     * the clock's local time.
     */
    @Test
    void usesSystemClockWithoutCurrentDate() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(100000001));
        cust.firstName().set("JOHN");
        cust.lastName().set("DOE");

        // One customer; the other four inputs are present and empty.
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(DataExportJob.CUSTOMERS_DATASET, List.of(cust.getBytes()));
        seeder.prepareRecords(DataExportJob.ACCOUNTS_DATASET, List.of());
        seeder.prepareRecords(DataExportJob.CARD_CROSS_REFERENCE_DATASET, List.of());
        seeder.prepareRecords(DataExportJob.TRANSACTIONS_DATASET, List.of());
        seeder.prepareRecords(DataExportJob.CARDS_DATASET, List.of());

        JobExecution exec;
        try (FixedClock fixed = FixedClock.inPlace()) {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addLong("run", 40L)
                            .toJobParameters());
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        // The COBOL appends the literal ".00"; the hundredths are not taken from the clock.
        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.EXPORT.DATA"),
                        "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{2}"))
                .as("export timestamp is the clock's local time")
                .isNotEmpty()
                .containsOnly("2031-03-09 09:25:36.00");
        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.EXPORT.DATA"),
                        "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{2}"))
                .as(A3 + "; " + A2)
                .isNotEmpty()
                .containsOnly("2031-03-09 09:25:36.00");
    }
}
