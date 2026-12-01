package carddemo.transactionreport;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.gdg.DirectoryCurrentGeneration;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * End-to-end integration test for the TRANREPT job.
 *
 * <p>The job has three steps: step05r-reproc (REPRO from TRANSACT.VSAM.KSDS to BKUP),
 * step05r-sort (SORT of BKUP to DALY), and step10r (CBTRN03C producing TRANREPT).
 */
@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=TRANREPT",
        "spring.batch.job.enabled=false"
})
class TranreptJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("tranrept-integration");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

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
    Job tranrept;

    @BeforeEach
    void setJob() throws IOException {
        jobLauncherTestUtils.setJob(tranrept);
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

    /**
     * One transaction in the date range goes through all three steps.
     * Job reports COMPLETED; TRANREPT generation is created in the archive.
     */
    @Test
    void happyPath() throws Exception {
        final String tranId  = "0001001234567890";
        final String cardNum = "4000001234560001";
        final String typeCd  = "PS";
        final int    catCd   = 1;

        TransactionLayout tran = buildTran(tranId, cardNum, typeCd, catCd,
                new BigDecimal("100.00"), "2022-03-15 10:00:00.000000");
        CardCrossReferenceLayout xref = buildXref(cardNum, 1L, 1L);
        TransactionTypeLayout ttype = buildTranType(typeCd, "PURCHASE SALE");
        TransactionCategoryLayout tcat = buildTranCat(typeCd, catCd, "GROCERIES");
        byte[] dateparmImg = buildDateparm("2022-01-01", "2022-07-06");

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(TransactionReportJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));
        seeder.prepareRecords(TransactionReportJob.CARD_CROSS_REFERENCE_DATASET, List.of(xref.getBytes()));
        seeder.prepareRecords(TransactionReportJob.TRANSACTION_TYPES_DATASET, List.of(ttype.getBytes()));
        seeder.prepareRecords(TransactionReportJob.TRANSACTION_CATEGORIES_DATASET, List.of(tcat.getBytes()));
        Files.write(inputDir.resolve("AWS.M2.CARDDEMO.DATEPARM"), dateparmImg);

        var params = new JobParametersBuilder().addLong("run", 1L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(exec.getStepExecutions()).hasSize(3);
        var stepNames = exec.getStepExecutions().stream()
                .map(StepExecution::getStepName).toList();
        assertThat(stepNames).containsExactlyInAnyOrder("step05r-reproc", "step05r-sort", "step10r");

        Path archiveDir = WORK_DIR.resolve("archive");
        DirectoryCurrentGeneration catalog = new DirectoryCurrentGeneration(archiveDir);
        OptionalInt gen = catalog.lookup("AWS.M2.CARDDEMO.TRANREPT");
        assertThat(gen).as("TRANREPT generation must exist in archive").isPresent();
        byte[] tranreptBytes = Files.readAllBytes(
                archiveDir.resolve(String.format("AWS.M2.CARDDEMO.TRANREPT.G%04dV00", gen.getAsInt())));
        assertThat(tranreptBytes.length).as("TRANREPT output must be non-empty").isGreaterThan(0);
    }

    /**
     * CARDXREF is missing: CBTRN03C stops with return code 231 and the job reports FAILED.
     * TRANREPT generation is not published to the archive.
     */
    @Test
    void abendStep10rOnMissingCardxref() throws Exception {
        // Seed only an empty TRANSACT.VSAM.KSDS so REPROC and SORT succeed.
        // CARDXREF is missing, so CBTRN03C stops when it opens it, with return code 231.
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(TransactionReportJob.TRANSACTIONS_DATASET, List.of());

        var params = new JobParametersBuilder().addLong("run", 10L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);
        StepExecution step10rExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step10r"))
                .findFirst()
                .orElseThrow();
        assertThat(step10rExec.getExitStatus().getExitCode())
                .as("step10r abend exit code")
                .isEqualTo("231");

        Path archiveDir = WORK_DIR.resolve("archive");
        DirectoryCurrentGeneration catalog = new DirectoryCurrentGeneration(archiveDir);
        assertThat(catalog.lookup("AWS.M2.CARDDEMO.TRANREPT"))
                .as("TRANREPT generation must not exist after abend")
                .isEmpty();
    }

    // --- record helpers ---

    private static TransactionLayout buildTran(String tranId, String cardNum, String typeCd,
            int catCd, BigDecimal amt, String procTs) {
        TransactionLayout t = new TransactionLayout();
        t.id().set(tranId);
        t.typeCode().set(typeCd);
        t.categoryCode().set(BigInteger.valueOf(catCd));
        t.source().set("ONLINE    ");
        t.description().set("TEST TRANSACTION");
        t.amount().set(amt);
        t.merchantId().set(BigInteger.valueOf(100000001L));
        t.merchantName().set("TEST MERCHANT");
        t.merchantCity().set("NEW YORK");
        t.merchantZip().set("10001     ");
        t.cardNumber().set(cardNum);
        t.originTimestamp().set(procTs);
        t.processingTimestamp().set(procTs);
        return t;
    }

    private static CardCrossReferenceLayout buildXref(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout x = new CardCrossReferenceLayout();
        x.cardNumber().set(cardNum);
        x.customerNumber().set(BigInteger.valueOf(custId));
        x.accountNumber().set(BigInteger.valueOf(acctId));
        return x;
    }

    private static TransactionTypeLayout buildTranType(String typeCode, String desc) {
        TransactionTypeLayout t = new TransactionTypeLayout();
        t.typeCode().set(typeCode);
        t.description().set(desc);
        return t;
    }

    private static TransactionCategoryLayout buildTranCat(String typeCode, int catCd, String desc) {
        TransactionCategoryLayout t = new TransactionCategoryLayout();
        t.key().typeCode().set(typeCode);
        t.key().categoryCode().set(BigInteger.valueOf(catCd));
        t.description().set(desc);
        return t;
    }

    private static byte[] buildDateparm(String startDate, String endDate) {
        DateParameterLayout dp = new DateParameterLayout();
        dp.startDate().set(startDate);
        dp.endDate().set(endDate);
        return Arrays.copyOf(dp.getBytes(), 80);
    }

    /**
     * Unexpected error: CBTRN03C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        // Seed only an empty TRANSACT.VSAM.KSDS so the copy and sort steps succeed.
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(TransactionReportJob.TRANSACTIONS_DATASET, List.of());

        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBTRN03C", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder().addLong("run", 30L).toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step10r"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step10r exit code after an unexpected error")
                .isEqualTo("FAILED");
    }

    /**
     * Unexpected error in the first step: TRANSACT.VSAM.KSDS is absent, which the copy step
     * does not handle. The job must report FAILED and the later steps must not run.
     */
    @Test
    void unexpectedErrorInCopyStepFailsJob() throws Exception {
        var params = new JobParametersBuilder().addLong("run", 31L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);
        var stepNames = exec.getStepExecutions().stream()
                .map(StepExecution::getStepName).toList();
        assertThat(stepNames).containsExactly("step05r-reproc");
        assertThat(exec.getStepExecutions().iterator().next().getExitStatus().getExitCode())
                .as("step05r-reproc exit code after an unexpected error")
                .isEqualTo("FAILED");
    }
}
