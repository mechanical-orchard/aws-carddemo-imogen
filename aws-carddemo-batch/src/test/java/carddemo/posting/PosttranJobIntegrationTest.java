package carddemo.posting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.jobs.FixedClock;
import carddemo.jobs.TestClock;
import carddemo.jobs.WrittenTimestamps;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.gdg.DirectoryCurrentGeneration;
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
import java.util.OptionalInt;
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

/**
 * End-to-end integration test for the POSTTRAN job.
 *
 * <p>The job has one step (STEP15 / CBTRN02C). DALYREJS is a GDG output: the job resolves
 * AWS.M2.CARDDEMO.DALYREJS(+1) to an absolute generation and publishes it to the archive.
 *
 * <p>CURRENT_DATE is a job parameter (no EXEC PARM in the JCL): the program uses it to build
 * the DB2-format timestamp written to TRANFILE, and uses the system clock when it is absent.
 */
@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=POSTTRAN",
        "spring.batch.job.enabled=false"
})
@Import(TestClock.AsApplicationClock.class)
class PosttranJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("posttran-integration");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // TRAN-PROC-TS in TRANFILE: "YYYY-MM-DD-HH.MM.SS.000000".
    private static final String PROC_TIMESTAMP =
            "\\d{4}-\\d{2}-\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}(?=\\.000000)";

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
    Job posttran;

    @BeforeEach
    void setJob() throws IOException {
        jobLauncherTestUtils.setJob(posttran);
        // Clear and recreate so each test starts with clean state (no leftover input files).
        for (String sub : List.of("input", "archive", "snapshot")) {
            Path dir = WORK_DIR.resolve(sub);
            deleteRecursively(dir);
            Files.createDirectories(dir);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) return;
        if (Files.isDirectory(path)) {
            try (Stream<Path> stream = Files.list(path)) {
                for (Path child : stream.toList()) deleteRecursively(child);
            }
        }
        Files.deleteIfExists(path);
    }

    // --- record helpers ---

    private static byte[] dalytranRecord(String tranId, String cardNum, String typeCd,
            long catCd, BigDecimal amt, String origTs) {
        TransactionLayout r = new TransactionLayout();
        r.id().set(tranId);
        r.typeCode().set(typeCd);
        r.categoryCode().set(BigInteger.valueOf(catCd));
        r.source().set("ONLINE    ");
        r.description().set("TEST TRANSACTION");
        r.amount().set(amt);
        r.merchantId().set(BigInteger.valueOf(1L));
        r.merchantName().set("TEST MERCHANT");
        r.merchantCity().set("NEW YORK");
        r.merchantZip().set("10001     ");
        r.cardNumber().set(cardNum);
        r.originTimestamp().set(origTs);
        r.processingTimestamp().set("                          ");
        return r.getBytes();
    }

    private static byte[] xrefRecord(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout r = new CardCrossReferenceLayout();
        r.cardNumber().set(cardNum);
        r.customerNumber().set(BigInteger.valueOf(custId));
        r.accountNumber().set(BigInteger.valueOf(acctId));
        return r.getBytes();
    }

    private static byte[] acctRecord(long acctId, BigDecimal currBal, BigDecimal creditLimit,
            BigDecimal currCycCredit, BigDecimal currCycDebit, String expiry) {
        AccountLayout r = new AccountLayout();
        r.accountNumber().set(BigInteger.valueOf(acctId));
        r.activeStatus().set("Y");
        r.currentBalance().set(currBal);
        r.creditLimit().set(creditLimit);
        r.cashCreditLimit().set(new BigDecimal("1000.00"));
        r.openDate().set("2020-01-01");
        r.expirationDate().set(expiry);
        r.reissueDate().set("2023-01-01");
        r.cycleCredit().set(currCycCredit);
        r.cycleDebit().set(currCycDebit);
        r.zipCode().set("10001     ");
        r.disclosureGroup().set("DEFAULT   ");
        return r.getBytes();
    }

    // Returns the absolute GDG name the next run will resolve AWS.M2.CARDDEMO.DALYREJS(+1) to.
    private String nextDalyrejsGeneration() {
        DirectoryCurrentGeneration catalog =
                new DirectoryCurrentGeneration(WORK_DIR.resolve("archive"));
        OptionalInt current = catalog.lookup("AWS.M2.CARDDEMO.DALYREJS");
        int next = current.orElse(0) + 1;
        return String.format("AWS.M2.CARDDEMO.DALYREJS.G%04dV00", next);
    }

    // Find the DALYREJS GDG generation ProgramTestRunner wrote in its working dir.
    private static Path dalyrejsInDir(Path dir) {
        DirectoryCurrentGeneration catalog = new DirectoryCurrentGeneration(dir);
        OptionalInt gen = catalog.lookup("AWS.M2.CARDDEMO.DALYREJS");
        int g = gen.orElseThrow(() ->
                new AssertionError("ProgramTestRunner wrote no DALYREJS generation in " + dir));
        return dir.resolve(String.format("AWS.M2.CARDDEMO.DALYREJS.G%04dV00", g));
    }

    private void seedVsam(Transfer transfer, Path dir,
            List<byte[]> xrefs, List<byte[]> accts, List<byte[]> tcats) throws Exception {
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(dir), transfer, dir);
        seeder.prepareRecords(PostingJob.CARD_CROSS_REFERENCE_DATASET, xrefs);
        seeder.prepareRecords(PostingJob.ACCOUNTS_DATASET, accts);
        seeder.prepareRecords(PostingJob.CATEGORY_BALANCES_DATASET, tcats);
    }

    private static void seedTranfileAbsent(Transfer transfer, Path dir) throws Exception {
        // TRANFILE is OUTPUT — no seeding needed; absence is natural for an output VSAM.
        // We only need to ensure the VSAM opener does not look for it on input.
        // No action required: VsamOpener creates a new cluster for OUTPUT disposition.
    }

    /**
     * One valid transaction: it is posted and the job reports COMPLETED.
     * DALYREJS is empty (no rejects); TRANFILE has one record.
     * CURRENT_DATE is not an EXEC PARM — passed explicitly as a job parameter.
     */
    @Test
    void happyPath(@TempDir Path ptrWork) throws Exception {
        final String currentDate = "20240115000000";
        final String cardNum = "0000000000000001";
        final long acctId = 1L;
        final String tranId = "0001001234567890";

        byte[] dalytranImg = dalytranRecord(tranId, cardNum, "PU", 1L,
                new BigDecimal("100.00"), "2024-01-15T00:00:00.000000  ");
        byte[] xrefImg = xrefRecord(cardNum, 1L, acctId);
        byte[] acctImg = acctRecord(acctId, BigDecimal.ZERO, new BigDecimal("5000.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, "2030-01-01");

        // Compute expected outputs via ProgramTestRunner.
        var transfer = new Transfer(new StorageRegistry());
        Files.write(ptrWork.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytranImg);
        seedVsam(transfer, ptrWork, List.of(xrefImg), List.of(acctImg), List.of());
        ProgramTestRunner.builder()
                .program(new TransactionPosting())
                .bindings(PostingJob.TRANSACTION_POSTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of("CURRENT_DATE", currentDate));
        byte[] expectedTransfile = Files.readAllBytes(
                ptrWork.resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"));
        byte[] expectedDalyrejs = Files.readAllBytes(dalyrejsInDir(ptrWork));

        // Seed the production job's input.
        Path inputDir = WORK_DIR.resolve("input");
        Files.write(inputDir.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytranImg);
        seedVsam(transfer, inputDir, List.of(xrefImg), List.of(acctImg), List.of());

        String expectedGenName = nextDalyrejsGeneration();

        var params = new JobParametersBuilder()
                .addLong("run", 1L)
                .addString("CURRENT_DATE", currentDate)
                .toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        assertThat(exec.getStepExecutions()).hasSize(1);
        assertThat(exec.getStepExecutions().iterator().next().getStepName()).isEqualTo("step15");

        byte[] actualTransfile =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"));
        assertThat(actualTransfile).as("TRANFILE bytes match ProgramTestRunner output")
                .isEqualTo(expectedTransfile);
        assertThat(WrittenTimestamps.in(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"),
                        PROC_TIMESTAMP, "yyyy-MM-dd-HH.mm.ss"))
                .as("processing timestamp is the supplied CURRENT_DATE")
                .containsOnly(LocalDateTime.of(2024, 1, 15, 0, 0, 0));

        byte[] actualDalyrejs =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve(expectedGenName));
        assertThat(actualDalyrejs).as("DALYREJS bytes (empty — no rejects)").isEqualTo(expectedDalyrejs);
        assertThat(actualDalyrejs.length).as("DALYREJS length (no rejects)").isEqualTo(0);
    }

    /**
     * DALYTRAN is missing: CBTRN02C stops with return code 231 and the job reports FAILED.
     * DALYREJS generation is not created (the step rolls back on abend).
     */
    @Test
    void abendStep15OnMissingDalytran() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");

        // DALYTRAN is absent — do not write it.
        // Seed other inputs as empty so they can open.
        seedVsam(transfer, inputDir, List.of(), List.of(), List.of());

        String noNewGen = nextDalyrejsGeneration();

        var params = new JobParametersBuilder()
                .addLong("run", 10L)
                .addString("CURRENT_DATE", "20240115000000")
                .toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step15Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step15"))
                .findFirst()
                .orElseThrow();
        assertThat(step15Exec.getExitStatus().getExitCode())
                .as("step15 abend exit code")
                .isEqualTo("231");

        // Abend rolls back: the generation is not published to the archive.
        assertThat(WORK_DIR.resolve("archive").resolve(noNewGen))
                .as("DALYREJS generation must not exist after abend")
                .doesNotExist();
    }

    /**
     * A transaction whose card has no cross-reference entry is rejected to DALYREJS, and the
     * step ends with return code 4. The job still reports COMPLETED; DALYREJS has one reject
     * record.
     */
    @Test
    void rejectPath(@TempDir Path ptrWork) throws Exception {
        final String currentDate = "20240115000000";
        final String cardNum = "9999999999999999";
        final String tranId = "9999001234567890";

        byte[] dalytranImg = dalytranRecord(tranId, cardNum, "PU", 1L,
                new BigDecimal("50.00"), "2024-01-15T00:00:00.000000  ");

        // No XREF entry for this card → rejected.
        var transfer = new Transfer(new StorageRegistry());
        Files.write(ptrWork.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytranImg);
        seedVsam(transfer, ptrWork, List.of(), List.of(), List.of());
        ProgramTestRunner.builder()
                .program(new TransactionPosting())
                .bindings(PostingJob.TRANSACTION_POSTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of("CURRENT_DATE", currentDate));
        byte[] expectedTransfile = Files.readAllBytes(
                ptrWork.resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"));
        byte[] expectedDalyrejs = Files.readAllBytes(dalyrejsInDir(ptrWork));

        // Seed the production job's input.
        Path inputDir = WORK_DIR.resolve("input");
        Files.write(inputDir.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytranImg);
        seedVsam(transfer, inputDir, List.of(), List.of(), List.of());

        String expectedGenName = nextDalyrejsGeneration();

        var params = new JobParametersBuilder()
                .addLong("run", 20L)
                .addString("CURRENT_DATE", currentDate)
                .toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(exec.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as("step15 exit code when a transaction is rejected")
                .isEqualTo("4");

        byte[] actualTransfile =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"));
        assertThat(actualTransfile).as("TRANFILE bytes match ProgramTestRunner output (no posts)")
                .isEqualTo(expectedTransfile);

        byte[] actualDalyrejs =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve(expectedGenName));
        assertThat(actualDalyrejs).as("DALYREJS bytes (one reject)").isEqualTo(expectedDalyrejs);
        assertThat(actualDalyrejs.length).as("DALYREJS length (one 430-byte reject record)").isEqualTo(430);
    }

    /**
     * Unexpected error: CBTRN02C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBTRN02C", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addString("CURRENT_DATE", "20240115000000")
                            .addLong("run", 30L)
                            .toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step15"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step15 exit code after an unexpected error")
                .isEqualTo("FAILED");
    }

    /**
     * No CURRENT_DATE from the launcher: the program takes the date and time from the system
     * clock, as the COBOL does. The job completes, the transaction is posted, and its
     * processing timestamp is the clock's local time with its hundredths of a second.
     */
    @Test
    void usesSystemClockWithoutCurrentDate() throws Exception {
        final String cardNum = "0000000000000001";
        final long acctId = 1L;

        byte[] dalytranImg = dalytranRecord("0001001234567890", cardNum, "PU", 1L,
                new BigDecimal("100.00"), "2024-01-15T00:00:00.000000  ");
        byte[] xrefImg = xrefRecord(cardNum, 1L, acctId);
        byte[] acctImg = acctRecord(acctId, BigDecimal.ZERO, new BigDecimal("5000.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, "2030-01-01");

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        Files.write(inputDir.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytranImg);
        seedVsam(transfer, inputDir, List.of(xrefImg), List.of(acctImg), List.of());

        JobExecution exec;
        try (FixedClock fixed = FixedClock.inPlace()) {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder()
                            .addLong("run", 40L)
                            .toJobParameters());
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(exec.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as("step15 exit code (transaction posted, none rejected)")
                .isEqualTo("0");

        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"),
                        "\\d{4}-\\d{2}-\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}\\.\\d{6}"))
                .as("processing timestamp is the clock's local time, with its hundredths")
                .isNotEmpty()
                .containsOnly("2031-03-09-09.25.36.470000");
        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"),
                        "\\d{4}-\\d{2}-\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}\\.\\d{6}"))
                .as(Cbtrn02cRules.C2)
                .containsExactly("2031-03-09-09.25.36.470000");
    }

    /**
     * The daily file is not in transaction-id order: the second transaction has the lower id.
     * Both are posted and the job reports COMPLETED, as the original posts them whatever their
     * order (its transaction file is written by key).
     */
    @Test
    void outOfOrderTransactionIdsArePosted() throws Exception {
        final String cardNum = "0000000000000001";
        final long acctId = 1L;
        final String higherId = "0001001234567892";
        final String lowerId = "0001001234567891";

        byte[] higher = dalytranRecord(higherId, cardNum, "PU", 1L,
                new BigDecimal("60.00"), "2024-01-15T00:00:00.000000  ");
        byte[] lower = dalytranRecord(lowerId, cardNum, "PU", 1L,
                new BigDecimal("40.00"), "2024-01-15T00:00:00.000000  ");
        byte[] dalytran = new byte[higher.length + lower.length];
        System.arraycopy(higher, 0, dalytran, 0, higher.length);
        System.arraycopy(lower, 0, dalytran, higher.length, lower.length);
        byte[] xrefImg = xrefRecord(cardNum, 1L, acctId);
        byte[] acctImg = acctRecord(acctId, BigDecimal.ZERO, new BigDecimal("5000.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, "2030-01-01");

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        Files.write(inputDir.resolve("AWS.M2.CARDDEMO.DALYTRAN.PS"), dalytran);
        seedVsam(transfer, inputDir, List.of(xrefImg), List.of(acctImg), List.of());

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addLong("run", 50L)
                        .addString("CURRENT_DATE", "20240115000000")
                        .toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(exec.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as("step15 exit code (both transactions posted, none rejected)")
                .isEqualTo("0");

        assertThat(WrittenTimestamps.text(
                        WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS"),
                        "000100123456789\\d"))
                .as("transaction ids in the transaction file")
                .contains(higherId, lowerId);
    }
}
