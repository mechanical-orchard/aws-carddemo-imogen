package carddemo.crossreferencelisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.CardCrossReferenceLayout;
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
        "spring.batch.job.name=READXREF",
        "spring.batch.job.enabled=false"
})
class ReadxrefJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("readxref-integration");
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
    Job readxref;

    @BeforeEach
    void setJob() {
        jobLauncherTestUtils.setJob(readxref);
    }

    @Test
    void happyPath() throws Exception {
        CardCrossReferenceLayout rec = new CardCrossReferenceLayout();
        rec.cardNumber().set("1234567890123456");
        rec.customerNumber().set(BigInteger.valueOf(123456789L));
        rec.accountNumber().set(BigInteger.valueOf(12345678901L));
        byte[] image = rec.getBytes();

        var transfer = new Transfer(new StorageRegistry());

        // Drive ProgramTestRunner to get expected stdout bytes.
        Path ptrWork = Files.createTempDirectory("readxref-ptr");
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(CrossReferenceListingJob.CARD_CROSS_REFERENCE_DATASET, List.of(image));
        PrintStream savedOut = System.out;
        ByteArrayOutputStream expectedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(expectedOut, true, StandardCharsets.UTF_8));
        ProgramTestRunner.builder()
                .program(new CrossReferenceFileListing())
                .bindings(CrossReferenceListingJob.CROSS_REFERENCE_LISTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of());
        System.setOut(savedOut);
        byte[] expectedBytes = expectedOut.toByteArray();

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(CrossReferenceListingJob.CARD_CROSS_REFERENCE_DATASET, List.of(image));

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

        // CBACT03C writes only to stdout (no output datasets).
        String expectedText = new String(expectedBytes, StandardCharsets.UTF_8);
        String actualText = new String(actualBytes, StandardCharsets.UTF_8);
        assertThat(actualText).as("stdout output bytes").contains(expectedText);

        // Each record is displayed twice by the original program; 1 input record → 2 display lines.
        long displayLineCount = expectedText.lines()
                .filter(l -> !l.startsWith("START OF") && !l.startsWith("END OF") && !l.isBlank())
                .count();
        assertThat(displayLineCount).as("XREFFILE display-line count (2 per record read)").isEqualTo(2L);

        // The job reports step05's return code of a run that completes as its exit code.
        assertThat(step05Exec.getExitStatus().getExitCode()).as(Cbact03cRules.A1).isEqualTo("0");
    }

    @Test
    void abendStep05OnMissingXreffile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(CrossReferenceListingJob.CARD_CROSS_REFERENCE_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 2L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("231");

        // The job reports the run the missing file cancels as failed.
        assertThat(exec.getStatus()).as(Cbact03cRules.C1).isEqualTo(BatchStatus.FAILED);
    }

    /**
     * Unexpected error: CBACT03C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBACT03C", savedOut));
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
