package carddemo.interest;

import static carddemo.interest.Cbact04cRules.A3;
import static carddemo.interest.Cbact04cRules.A4;
import static carddemo.interest.Cbact04cRules.D1;
import static carddemo.interest.Cbact04cRules.D2;
import static carddemo.interest.Cbact04cRules.D4;
import static carddemo.interest.Cbact04cRules.D7;
import static carddemo.interest.Cbact04cRules.F5;
import static carddemo.interest.Cbact04cRules.F6;
import static carddemo.interest.Cbact04cRules.H1;
import static carddemo.interest.Cbact04cRules.H2;
import static carddemo.interest.Cbact04cRules.H3;
import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.jobs.FixedClock;
import carddemo.jobs.TestClock;
import carddemo.jobs.WrittenTimestamps;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import com.mechanicalorchard.imogen.data.gdg.DirectoryCurrentGeneration;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.ManagedResource;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.runtime.test.RecordContent;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * End-to-end integration test for the INTCALC job.
 *
 * <p>The job has one step (STEP15 / CBACT04C). TRANSACT is a GDG output: the job resolves
 * AWS.M2.CARDDEMO.SYSTRAN(+1) to an absolute generation and publishes it to the archive.
 * Each test discovers the expected generation name by reading the catalog (archive dir) before
 * the run, so tests are order-independent.
 *
 * <p>PARM default: STEP15 supplies the JCL's '2022071800' when the launcher omits it.
 * The runWithTheDefaultRunDateCompletes and abend tests do not pass PARM — they rely on that default.
 */
@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=INTCALC",
        "spring.batch.job.enabled=false"
})
@Import(TestClock.AsApplicationClock.class)
class IntcalcJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("intcalc-integration");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // TRAN-ORIG-TS and TRAN-PROC-TS in TRANSACT: "YYYY-MM-DD-HH.MM.SS.000000".
    private static final String DB2_TIMESTAMP =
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
    Job intcalc;

    @Autowired
    JobRepository jobRepository;

    @Autowired
    @Qualifier("programTransactionManager")
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void setJob() throws IOException {
        jobLauncherTestUtils.setJob(intcalc);
        Files.createDirectories(WORK_DIR.resolve("input"));
        Files.createDirectories(WORK_DIR.resolve("archive"));
        Files.createDirectories(WORK_DIR.resolve("snapshot"));
    }

    // --- record helpers ---

    private static byte[] tcatRecord(long acctId, String typeCd, long catCd, BigDecimal bal) {
        CategoryBalanceLayout r = new CategoryBalanceLayout();
        r.key().accountNumber().set(BigInteger.valueOf(acctId));
        r.key().typeCode().set(typeCd);
        r.key().categoryCode().set(BigInteger.valueOf(catCd));
        r.amount().set(bal);
        return r.getBytes();
    }

    private static byte[] acctRecord(long acctId, String groupId, BigDecimal currBal,
            BigDecimal creditLimit, BigDecimal currCycCredit, BigDecimal currCycDebit) {
        AccountLayout r = new AccountLayout();
        r.accountNumber().set(BigInteger.valueOf(acctId));
        r.activeStatus().set("Y");
        r.currentBalance().set(currBal);
        r.creditLimit().set(creditLimit);
        r.cashCreditLimit().set(new BigDecimal("1000.00"));
        r.openDate().set("2020-01-01");
        r.expirationDate().set("2025-01-01");
        r.reissueDate().set("2023-01-01");
        r.cycleCredit().set(currCycCredit);
        r.cycleDebit().set(currCycDebit);
        r.zipCode().set("12345");
        r.disclosureGroup().set(groupId);
        return r.getBytes();
    }

    private static byte[] xrefRecord(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout r = new CardCrossReferenceLayout();
        r.cardNumber().set(cardNum);
        r.customerNumber().set(BigInteger.valueOf(custId));
        r.accountNumber().set(BigInteger.valueOf(acctId));
        return r.getBytes();
    }

    private static byte[] discgrpRecord(String groupId, String typeCd, long catCd, BigDecimal rate) {
        DisclosureGroupLayout r = new DisclosureGroupLayout();
        r.key().disclosureGroup().set(groupId);
        r.key().typeCode().set(typeCd);
        r.key().categoryCode().set(BigInteger.valueOf(catCd));
        r.interestRate().set(rate);
        return r.getBytes();
    }

    // Returns the absolute GDG name the next run will resolve AWS.M2.CARDDEMO.SYSTRAN(+1) to.
    private String nextTransactGeneration() {
        DirectoryCurrentGeneration catalog =
                new DirectoryCurrentGeneration(WORK_DIR.resolve("archive"));
        OptionalInt current = catalog.lookup("AWS.M2.CARDDEMO.SYSTRAN");
        int next = current.orElse(0) + 1;
        return String.format("AWS.M2.CARDDEMO.SYSTRAN.G%04dV00", next);
    }

    // The flat-file test opener resolves GDG: AWS.M2.CARDDEMO.SYSTRAN(+1) → G0001V00 (first).
    // Use DirectoryCurrentGeneration to find whatever generation ProgramTestRunner wrote.
    private static Path transactInDir(Path dir) {
        DirectoryCurrentGeneration catalog = new DirectoryCurrentGeneration(dir);
        OptionalInt gen = catalog.lookup("AWS.M2.CARDDEMO.SYSTRAN");
        int g = gen.orElseThrow(() ->
                new AssertionError("ProgramTestRunner wrote no TRANSACT generation in " + dir));
        return dir.resolve(String.format("AWS.M2.CARDDEMO.SYSTRAN.G%04dV00", g));
    }

    // TRAN-ID of every 350-byte TRANSACT record: 16 EBCDIC characters at offset 0.
    private static List<String> transactionIds(byte[] transact) {
        List<String> ids = new ArrayList<>();
        for (int at = 0; at + 350 <= transact.length; at += 350) {
            ids.add(new String(transact, at, 16, Charset.forName("IBM037")));
        }
        return ids;
    }

    // Starts CarddemoApplication in its own JVM, as a real launch does: the job is selected by
    // SPRING_BATCH_JOB_NAME and its parameters arrive as name=value program arguments.
    private static int launchApplication(Path dir, String... arguments) throws Exception {
        List<String> command = new ArrayList<>(List.of(
                ProcessHandle.current().info().command().orElse("java"),
                "-cp", System.getProperty("java.class.path"),
                "carddemo.CarddemoApplication"));
        command.addAll(List.of(arguments));
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(dir.toFile())
                .redirectErrorStream(true)
                .redirectOutput(dir.resolve("launch.log").toFile());
        String location = dir.toUri().toString();
        builder.environment().put("SPRING_BATCH_JOB_NAME", "INTCALC");
        builder.environment().put("MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", location);
        builder.environment().put("MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", location);
        builder.environment().put("MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", location);
        Process process = builder.start();
        if (!process.waitFor(3, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new AssertionError("the launched job did not finish; see " + dir.resolve("launch.log"));
        }
        return process.exitValue();
    }

    private void seedInputVsam(Transfer transfer, Path inputDir,
            List<byte[]> tcats, List<byte[]> xrefs, List<byte[]> discgrps, List<byte[]> accts)
            throws Exception {
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(InterestJob.CATEGORY_BALANCES_DATASET, tcats);
        seeder.prepareRecords(InterestJob.CARD_CROSS_REFERENCE_DATASET, xrefs);
        seeder.prepareRecords(InterestJob.DISCLOSURE_GROUPS_DATASET, discgrps);
        seeder.prepareRecords(InterestJob.ACCOUNTS_DATASET, accts);
    }

    /**
     * One account, one category balance and an interest rate of 18%.
     * Verifies COMPLETED, one TRANSACT record, correct output bytes.
     * PARM is NOT passed by the caller — the job supplies the JCL default '2022071800', so every
     * transaction id starts with it.
     */
    @Test
    void runWithTheDefaultRunDateCompletes(@TempDir Path ptrWork) throws Exception {
        byte[] tcatImg = tcatRecord(1L, "PU", 1L, new BigDecimal("1000.00"));
        byte[] acctImg = acctRecord(1L, "DEFAULT", new BigDecimal("0.00"),
                new BigDecimal("5000.00"), new BigDecimal("100.00"), new BigDecimal("50.00"));
        byte[] xrefImg = xrefRecord("0000000000000001", 1L, 1L);
        byte[] discImg = discgrpRecord("DEFAULT", "PU", 1L, new BigDecimal("18.00"));

        // Compute expected bytes via ProgramTestRunner.
        var transfer = new Transfer(new StorageRegistry());
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.CATEGORY_BALANCES_DATASET, List.of(tcatImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.CARD_CROSS_REFERENCE_DATASET, List.of(xrefImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.DISCLOSURE_GROUPS_DATASET, List.of(discImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.ACCOUNTS_DATASET, List.of(acctImg));
        ProgramTestRunner.builder()
                .program(new InterestPosting())
                .bindings(InterestJob.INTEREST_POSTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of("PARM", "2022071800", "CURRENT_DATE", "20220718000000"));
        byte[] expectedTransact = Files.readAllBytes(transactInDir(ptrWork));

        // Seed the production job's input.
        Path inputDir = WORK_DIR.resolve("input");
        seedInputVsam(transfer, inputDir, List.of(tcatImg), List.of(xrefImg), List.of(discImg),
                List.of(acctImg));

        // Determine which GDG generation this run will create (+1 from catalog state).
        String expectedGenName = nextTransactGeneration();

        // Launch without passing PARM; the job supplies the JCL default.
        var params = new JobParametersBuilder()
                .addLong("run", 1L)
                .addString("CURRENT_DATE", "20220718000000")
                .toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).as(H1).isEqualTo(BatchStatus.COMPLETED);

        byte[] actualTransact =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve(expectedGenName));
        assertThat(actualTransact).as("TRANSACT bytes").isEqualTo(expectedTransact);
        assertThat(actualTransact.length / 350).as(D1).isEqualTo(1);
        assertThat(transactionIds(actualTransact))
                .as(A3 + "; " + D2)
                .containsExactly("2022071800000001");
        assertThat(WrittenTimestamps.in(WORK_DIR.resolve("archive").resolve(expectedGenName),
                DB2_TIMESTAMP, "yyyy-MM-dd-HH.mm.ss"))
                .as(D7)
                .containsOnly(LocalDateTime.of(2022, 7, 18, 0, 0, 0));
        assertThat(transactionIds(actualTransact))
                .as(A3)
                .extracting(id -> id.substring(0, 10))
                .containsOnly("2022071800");
    }

    /**
     * TCATBALF is missing: CBACT04C stops with return code 231 and the job reports FAILED.
     * PARM is not needed (the program abends before any parameter use).
     * TRANSACT generation is not created (the step rolls back on abend).
     */
    @Test
    void missingCategoryBalanceFileFailsTheJob() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");

        // Mark TCATBALF absent; seed others with minimal data so they open.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(InterestJob.CATEGORY_BALANCES_DATASET);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(InterestJob.CARD_CROSS_REFERENCE_DATASET, List.of());
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(InterestJob.DISCLOSURE_GROUPS_DATASET, List.of());
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(InterestJob.ACCOUNTS_DATASET, List.of());

        // Record catalog state before the run; on abend TRANSACT is not published.
        String noNewGen = nextTransactGeneration();

        var params = new JobParametersBuilder().addLong("run", 10L).toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).as(H2).isEqualTo(BatchStatus.FAILED);

        StepExecution step15Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step15"))
                .findFirst()
                .orElseThrow();
        assertThat(step15Exec.getExitStatus().getExitCode())
                .as(F5)
                .isEqualTo("231");

        // Abend rolls back: the generation is not published to the archive.
        assertThat(WORK_DIR.resolve("archive").resolve(noNewGen))
                .as(F6)
                .doesNotExist();
    }

    /**
     * EXEC PARM override: a launcher that passes PARM='9999991200' overrides the JCL default.
     * Verifies the program used the overridden value (TRAN-ID starts with '9999991200').
     */
    @Test
    void runDateGivenAtLaunchStartsTheIds(@TempDir Path ptrWork) throws Exception {
        final String overrideParm = "9999991200";
        final String currentDate = "20220718000000";

        byte[] tcatImg = tcatRecord(2L, "PU", 1L, new BigDecimal("2000.00"));
        byte[] acctImg = acctRecord(2L, "DEFAULT", new BigDecimal("0.00"),
                new BigDecimal("10000.00"), new BigDecimal("0.00"), new BigDecimal("0.00"));
        byte[] xrefImg = xrefRecord("0000000000000002", 2L, 2L);
        byte[] discImg = discgrpRecord("DEFAULT", "PU", 1L, new BigDecimal("12.00"));

        // Expected bytes with the overridden PARM.
        var transfer = new Transfer(new StorageRegistry());
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.CATEGORY_BALANCES_DATASET, List.of(tcatImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.CARD_CROSS_REFERENCE_DATASET, List.of(xrefImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.DISCLOSURE_GROUPS_DATASET, List.of(discImg));
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(InterestJob.ACCOUNTS_DATASET, List.of(acctImg));
        ProgramTestRunner.builder()
                .program(new InterestPosting())
                .bindings(InterestJob.INTEREST_POSTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of("PARM", overrideParm, "CURRENT_DATE", currentDate));
        byte[] expectedTransact = Files.readAllBytes(transactInDir(ptrWork));

        // Seed the production job's input.
        Path inputDir = WORK_DIR.resolve("input");
        seedInputVsam(transfer, inputDir, List.of(tcatImg), List.of(xrefImg), List.of(discImg),
                List.of(acctImg));

        String expectedGenName = nextTransactGeneration();

        // Pass PARM explicitly to override the job's default.
        var params = new JobParametersBuilder()
                .addLong("run", 20L)
                .addString("PARM", overrideParm)
                .addString("CURRENT_DATE", currentDate)
                .toJobParameters();

        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).as(H1).isEqualTo(BatchStatus.COMPLETED);

        byte[] actualTransact =
                Files.readAllBytes(WORK_DIR.resolve("archive").resolve(expectedGenName));
        assertThat(actualTransact).as("TRANSACT bytes with overridden PARM").isEqualTo(expectedTransact);
        assertThat(actualTransact.length / 350).as(D1).isEqualTo(1);
        assertThat(transactionIds(actualTransact))
                .as(A4 + "; " + D2)
                .containsExactly("9999991200000001");
        assertThat(transactionIds(actualTransact))
                .as(A4)
                .extracting(id -> id.substring(0, 10))
                .containsOnly("9999991200");
    }

    /**
     * Unexpected error: CBACT04C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBACT04C", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(new JobParametersBuilder()
                    .addLong("run", 30L)
                    .addString("CURRENT_DATE", "20220718000000")
                    .toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).as(H3).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step15"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as(H3)
                .isEqualTo("FAILED");
    }

    /**
     * No CURRENT_DATE from the launcher: the program takes the date and time from the system
     * clock, as the COBOL does. The job completes and the interest transaction carries the
     * clock's local time with its hundredths of a second.
     */
    @Test
    void timestampsComeFromTheClockWhenNoDateAndTimeIsGiven() throws Exception {
        byte[] tcatImg = tcatRecord(1L, "PU", 1L, new BigDecimal("1000.00"));
        byte[] acctImg = acctRecord(1L, "DEFAULT", new BigDecimal("0.00"),
                new BigDecimal("5000.00"), new BigDecimal("100.00"), new BigDecimal("50.00"));
        byte[] xrefImg = xrefRecord("0000000000000001", 1L, 1L);
        byte[] discImg = discgrpRecord("DEFAULT", "PU", 1L, new BigDecimal("18.00"));

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        seedInputVsam(transfer, inputDir, List.of(tcatImg), List.of(xrefImg), List.of(discImg),
                List.of(acctImg));

        String expectedGenName = nextTransactGeneration();

        // No CURRENT_DATE; the job still supplies the JCL EXEC PARM.
        var params = new JobParametersBuilder().addLong("run", 40L).toJobParameters();

        JobExecution exec;
        try (FixedClock fixed = FixedClock.inPlace()) {
            exec = jobLauncherTestUtils.launchJob(params);
        }

        assertThat(exec.getStatus()).as(H1).isEqualTo(BatchStatus.COMPLETED);

        assertThat(WrittenTimestamps.text(WORK_DIR.resolve("archive").resolve(expectedGenName),
                        "\\d{4}-\\d{2}-\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}\\.\\d{6}"))
                .as(D4)
                .isNotEmpty()
                .containsOnly("2031-03-09-09.25.36.470000");
    }

    /**
     * A real launch: the application runs in its own JVM and the launcher's parameters arrive
     * as name=value arguments. A supplied CURRENT_DATE must reach the program with or without a
     * PARM override, and a supplied PARM must replace the JCL default.
     */
    @Test
    void launchArgumentsReachTheProgram(@TempDir Path defaultDir, @TempDir Path overrideDir)
            throws Exception {
        byte[] tcatImg = tcatRecord(1L, "PU", 1L, new BigDecimal("1000.00"));
        byte[] acctImg = acctRecord(1L, "DEFAULT", new BigDecimal("0.00"),
                new BigDecimal("5000.00"), new BigDecimal("100.00"), new BigDecimal("50.00"));
        byte[] xrefImg = xrefRecord("0000000000000001", 1L, 1L);
        byte[] discImg = discgrpRecord("DEFAULT", "PU", 1L, new BigDecimal("18.00"));
        var transfer = new Transfer(new StorageRegistry());

        // CURRENT_DATE only: the JCL PARM applies and the date is the one passed.
        seedInputVsam(transfer, defaultDir, List.of(tcatImg), List.of(xrefImg), List.of(discImg),
                List.of(acctImg));
        assertThat(launchApplication(defaultDir, "CURRENT_DATE=20220718093000"))
                .as("exit code; see " + defaultDir.resolve("launch.log"))
                .isZero();
        Path defaultTransact = transactInDir(defaultDir);
        assertThat(transactionIds(Files.readAllBytes(defaultTransact)))
                .as(A3 + "; " + D2)
                .containsExactly("2022071800000001");
        assertThat(WrittenTimestamps.in(defaultTransact, DB2_TIMESTAMP, "yyyy-MM-dd-HH.mm.ss"))
                .as(D7)
                .isNotEmpty()
                .containsOnly(LocalDateTime.of(2022, 7, 18, 9, 30, 0));

        // CURRENT_DATE and PARM: both arrive.
        seedInputVsam(transfer, overrideDir, List.of(tcatImg), List.of(xrefImg), List.of(discImg),
                List.of(acctImg));
        assertThat(launchApplication(overrideDir, "CURRENT_DATE=20220718093000", "PARM=9999991200"))
                .as("exit code; see " + overrideDir.resolve("launch.log"))
                .isZero();
        Path overrideTransact = transactInDir(overrideDir);
        assertThat(transactionIds(Files.readAllBytes(overrideTransact)))
                .as(A4 + "; " + D2)
                .containsExactly("9999991200000001");
        assertThat(WrittenTimestamps.in(overrideTransact, DB2_TIMESTAMP, "yyyy-MM-dd-HH.mm.ss"))
                .as(D7)
                .isNotEmpty()
                .containsOnly(LocalDateTime.of(2022, 7, 18, 9, 30, 0));
    }

    /**
     * An account with two cards. The cross-reference file's index by account allows several
     * cards per account, so the data can be stored. The program then stops at that account, as
     * the original does (file status 02 on the cross-reference read), and the job reports FAILED.
     *
     * <p>Account 1 comes first and earns $5.00, which the program adds to its balance when it
     * moves on to account 2. The run is then canceled, so afterwards both accounts must be as
     * they were before the run and no new generation of the transaction file may exist.
     */
    @Test
    void accountWithTwoCardsFailsTheJob() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        seedInputVsam(transfer, inputDir,
                List.of(tcatRecord(1L, "PU", 1L, new BigDecimal("500.00")),
                        tcatRecord(2L, "PU", 1L, new BigDecimal("500.00"))),
                List.of(xrefRecord("0000000000000001", 1L, 1L),
                        xrefRecord("0000000000000002", 2L, 2L),
                        xrefRecord("0000000000000003", 2L, 2L)),
                List.of(discgrpRecord("DEFAULT", "PU", 1L, new BigDecimal("12.00"))),
                List.of(acctRecord(1L, "DEFAULT", BigDecimal.ZERO, new BigDecimal("5000.00"),
                                BigDecimal.ZERO, BigDecimal.ZERO),
                        acctRecord(2L, "DEFAULT", BigDecimal.ZERO, new BigDecimal("5000.00"),
                                BigDecimal.ZERO, BigDecimal.ZERO)));
        List<byte[]> accountsBefore = accountsOnFile(inputDir);
        String noNewGen = nextTransactGeneration();

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder()
                        .addLong("run", 60L)
                        .addString("CURRENT_DATE", "20220718000000")
                        .toJobParameters());

        assertThat(exec.getStatus()).as(H2).isEqualTo(BatchStatus.FAILED);
        assertThat(exec.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as(F5)
                .isEqualTo("231");
        assertThat(accountsBefore).as("both accounts were on file before the run").hasSize(2);
        assertThat(accountsOnFile(inputDir)).as(F6).containsExactlyElementsOf(accountsBefore);
        assertThat(WORK_DIR.resolve("archive").resolve(noNewGen)).as(F6).doesNotExist();
    }

    /**
     * The job's own rule for which return codes fail it, tried with a step that stands in for
     * the interest program: it opens no file and only ends with the return code it is given.
     * Return code 4 is neither 0 nor the 231 of a canceled run, and the job must still report
     * FAILED; the same stand-in ending with 0 leaves the job COMPLETED, which shows the stand-in
     * is judged by its return code alone.
     */
    @Test
    void returnCodeOtherThanZeroFailsTheJobWhateverItIs() throws Exception {
        jobLauncherTestUtils.setJob(new InterestJob().intcalc(jobRepository, stepEndingWith("4")));
        JobExecution endedWith4 = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 70L).toJobParameters());
        assertThat(endedWith4.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as("the stand-in step's return code")
                .isEqualTo("4");
        assertThat(endedWith4.getStatus()).as(H2).isEqualTo(BatchStatus.FAILED);

        jobLauncherTestUtils.setJob(new InterestJob().intcalc(jobRepository, stepEndingWith("0")));
        JobExecution endedWith0 = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 71L).toJobParameters());
        assertThat(endedWith0.getStatus()).as(H1).isEqualTo(BatchStatus.COMPLETED);
    }

    // A step for the INTCALC job definition to be built around: it does nothing but end with
    // the given return code.
    private Step stepEndingWith(String returnCode) {
        return new StepBuilder("step15", jobRepository)
                .tasklet((contribution, chunk) -> {
                    contribution.setExitStatus(new ExitStatus(returnCode));
                    return null; // nothing left to repeat
                }, transactionManager)
                .build();
    }

    // Every record of the account file in the given folder, in account number order.
    private static List<byte[]> accountsOnFile(Path dir) {
        var files = new VsamTestOpener(
                WorkingDirectoryLocations.rootedAt(dir), new Transfer(new StorageRegistry()), dir);
        List<byte[]> accounts = new ArrayList<>();
        try (ManagedResource<VsamFile> file =
                files.open(InterestJob.ACCOUNTS_DATASET, Disposition.INPUT)) {
            for (RecordContent record : files.readRecords(file.handle())) {
                accounts.add(record.bytes());
            }
        }
        return accounts;
    }
}
