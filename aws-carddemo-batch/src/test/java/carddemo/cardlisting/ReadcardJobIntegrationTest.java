package carddemo.cardlisting;

import static carddemo.cardlisting.Cbact02cRules.A1;
import static carddemo.cardlisting.Cbact02cRules.C1;
import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.CardLayout;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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

@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=READCARD",
        "spring.batch.job.enabled=false"
})
class ReadcardJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("readcard-integration");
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
    Job readcard;

    @BeforeEach
    void setJob() {
        jobLauncherTestUtils.setJob(readcard);
    }

    @Test
    void happyPath() throws Exception {
        CardLayout card = new CardLayout();
        card.cardNumber().set("1234567890123456");
        card.accountNumber().set(BigInteger.valueOf(12345678901L));
        card.verificationCode().set(BigInteger.valueOf(123L));
        card.embossedName().set("JOHN DOE                                          ");
        card.expirationDate().set("2027-12-31");
        card.activeStatus().set("Y");
        byte[] image = card.getBytes();

        var transfer = new Transfer(new StorageRegistry());

        // Drive ProgramTestRunner to get expected stdout bytes.
        Path ptrWork = Files.createTempDirectory("readcard-ptr");
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(CardListingJob.CARDS_DATASET, List.of(image));
        PrintStream savedOut = System.out;
        ByteArrayOutputStream expectedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(expectedOut, true, StandardCharsets.UTF_8));
        ProgramTestRunner.builder()
                .program(new CardFileListing())
                .bindings(CardListingJob.CARD_LISTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of());
        System.setOut(savedOut);
        byte[] expectedBytes = expectedOut.toByteArray();

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(CardListingJob.CARDS_DATASET, List.of(image));

        // Run the job and capture stdout for output-bytes assertion.
        ByteArrayOutputStream actualOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(actualOut, true, StandardCharsets.UTF_8));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder().addLong("run", 1L).toJobParameters());
        } finally {
            System.setOut(savedOut);
        }
        byte[] actualBytes = actualOut.toByteArray();

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("0");
        // The job takes the program's return code 0 as the step ending normally.
        assertThat(step05Exec.getExitStatus().getExitCode()).as(A1).isEqualTo("0");

        // Output bytes: the job's stdout contains the full output produced by ProgramTestRunner.
        // (Logback log lines surround the program output in the Spring Batch test context;
        // asserting containment verifies the program's SYSOUT bytes are present.)
        String expectedText = new String(expectedBytes, StandardCharsets.UTF_8);
        String actualText = new String(actualBytes, StandardCharsets.UTF_8);
        assertThat(actualText).as("stdout output bytes").contains(expectedText);

        // Record count: 1 card record was read and displayed (1 non-header, non-empty stdout line).
        long recordCount = expectedText.lines()
                .filter(l -> !l.startsWith("START OF") && !l.startsWith("END OF") && !l.isBlank())
                .count();
        assertThat(recordCount).as("CARDFILE record count").isEqualTo(1L);
    }

    @Test
    void abendStep05OnMissingCardfile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(CardListingJob.CARDS_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 2L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("231");

        // The canceled run fails the whole job.
        assertThat(exec.getStatus()).as(C1).isEqualTo(BatchStatus.FAILED);
    }

    /**
     * Unexpected error: CBACT02C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBACT02C", savedOut));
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
