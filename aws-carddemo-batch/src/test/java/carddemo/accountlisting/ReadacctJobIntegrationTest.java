package carddemo.accountlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.AccountLayout;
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
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=READACCT",
        "spring.batch.job.enabled=false"
})
class ReadacctJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("readacct-integration");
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
    Job readacct;

    @BeforeEach
    void setJob() {
        jobLauncherTestUtils.setJob(readacct);
    }

    @Test
    void happyPath(@TempDir Path ptrWork) throws Exception {
        AccountLayout acct = new AccountLayout();
        acct.accountNumber().set(BigInteger.valueOf(1L));
        acct.activeStatus().set("Y");
        acct.currentBalance().set(new BigDecimal("1000.00"));
        acct.creditLimit().set(new BigDecimal("5000.00"));
        acct.cashCreditLimit().set(new BigDecimal("2000.00"));
        acct.openDate().set("2020-01-01");
        acct.expirationDate().set("2025-12-31");
        acct.reissueDate().set("2023-06-15");
        acct.cycleCredit().set(new BigDecimal("150.00"));
        acct.cycleDebit().set(new BigDecimal("100.00"));
        acct.zipCode().set("12345     ");
        acct.disclosureGroup().set("GROUP1    ");
        byte[] image = acct.getBytes();

        var transfer = new Transfer(new StorageRegistry());

        // Seed ptrWork with VSAM and run ProgramTestRunner to get expected output bytes.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(AccountListingJob.ACCOUNTS_DATASET, List.of(image));
        ProgramTestRunner.builder()
                .program(new AccountFileListing())
                .bindings(AccountListingJob.ACCOUNT_LISTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of());

        byte[] expectedOut = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.ACCTDATA.PSCOMP"));
        byte[] expectedArr = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.ACCTDATA.ARRYPS"));
        byte[] expectedVb = Files.readAllBytes(ptrWork.resolve("AWS.M2.CARDDEMO.ACCTDATA.VBPS"));

        // Seed the production job's read location with the same VSAM image.
        // WorkingDirectoryLocations maps all roles (read, snapshot, write) to the same dir so
        // VsamTestOpener.prepareRecords (which resolves via the snapshot role) writes to inputDir.
        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(AccountListingJob.ACCOUNTS_DATASET, List.of(image));

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 1L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        byte[] actualOut = Files.readAllBytes(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.ACCTDATA.PSCOMP"));
        byte[] actualArr = Files.readAllBytes(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.ACCTDATA.ARRYPS"));
        byte[] actualVb = Files.readAllBytes(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.ACCTDATA.VBPS"));

        assertThat(actualOut).as("OUTFILE bytes").isEqualTo(expectedOut);
        assertThat(actualArr).as("ARRYFILE bytes").isEqualTo(expectedArr);
        assertThat(actualVb).as("VBRCFILE bytes").isEqualTo(expectedVb);

        assertThat(actualOut.length / 107).as("OUTFILE record count").isEqualTo(1);
        assertThat(actualArr.length / 110).as("ARRYFILE record count").isEqualTo(1);
        assertThat(countVbRecords(actualVb)).as("VBRCFILE record count").isEqualTo(2);
    }

    @Test
    void abendStep05OnMissingAcctfile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        // Ensure ACCTFILE is absent regardless of test ordering.
        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(AccountListingJob.ACCOUNTS_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 2L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("231");
    }

    @Test
    void abendStep05OnReadError() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);

        // Write one record first, so that the file is set up and can be opened and positioned.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(AccountListingJob.ACCOUNTS_DATASET, List.of(new byte[300]));

        // Drop the VSAM records table (named ACCTIDX per VsamClusterDefinition) so that
        // read() fails, and the step stops with return code 231, as the original does.
        // The rest of the file is kept, so opening and positioning it still succeed.
        Path sqliteFile = inputDir.resolve("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS");
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + sqliteFile);
             var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE ACCTIDX");
        }

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 3L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("231");
    }

    private static int countVbRecords(byte[] data) {
        int pos = 0;
        int count = 0;
        while (pos < data.length) {
            int len = ((data[pos] & 0xFF) << 8) | (data[pos + 1] & 0xFF);
            pos += len;
            count++;
        }
        return count;
    }

    /**
     * Unexpected error: CBACT01C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBACT01C", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder().addLong("run", 30L).toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step05 exit code after an unexpected error")
                .isEqualTo("FAILED");
    }
}
