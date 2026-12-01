package carddemo.customerlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.CustomerLayout;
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
        "spring.batch.job.name=READCUST",
        "spring.batch.job.enabled=false"
})
class ReadcustJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("readcust-integration");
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
    Job readcust;

    @BeforeEach
    void setJob() {
        jobLauncherTestUtils.setJob(readcust);
    }

    @Test
    void happyPath() throws Exception {
        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(100000001L));
        cust.firstName().set("JOHN");
        cust.middleName().set("Q");
        cust.lastName().set("PUBLIC");
        cust.addressLine1().set("123 MAIN ST");
        cust.addressLine2().set("");
        cust.addressLine3().set("");
        cust.stateCode().set("NY");
        cust.countryCode().set("USA");
        cust.zipCode().set("10001");
        cust.phoneNumber1().set("212-555-1234");
        cust.phoneNumber2().set("");
        cust.socialSecurityNumber().set(BigInteger.valueOf(123456789L));
        cust.governmentIssuedId().set("DL123456");
        cust.dateOfBirth().set("1980-01-15");
        cust.eftAccountId().set("ACC001");
        cust.primaryCardHolderIndicator().set("Y");
        cust.ficoCreditScore().set(BigInteger.valueOf(750L));
        byte[] image = cust.getBytes();

        var transfer = new Transfer(new StorageRegistry());

        // Drive ProgramTestRunner to get expected stdout bytes.
        Path ptrWork = Files.createTempDirectory("readcust-ptr");
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(ptrWork), transfer, ptrWork)
                .prepareRecords(CustomerListingJob.CUSTOMERS_DATASET, List.of(image));
        PrintStream savedOut = System.out;
        ByteArrayOutputStream expectedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(expectedOut, true, StandardCharsets.UTF_8));
        ProgramTestRunner.builder()
                .program(new CustomerFileListing())
                .bindings(CustomerListingJob.CUSTOMER_LISTING_BINDINGS)
                .build()
                .run(ptrWork, Map.of());
        System.setOut(savedOut);
        byte[] expectedBytes = expectedOut.toByteArray();

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareRecords(CustomerListingJob.CUSTOMERS_DATASET, List.of(image));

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

        // The job's stdout contains the program's SYSOUT bytes; assert containment
        // since Spring Batch log lines may surround program output.
        String expectedText = new String(expectedBytes, StandardCharsets.UTF_8);
        String actualText = new String(actualBytes, StandardCharsets.UTF_8);
        assertThat(actualText).as("stdout output bytes").contains(expectedText);

        // Record count: CBCUS01C displays each record twice — once in 1000-CUSTFILE-GET-NEXT and
        // once in the outer loop. For 1 record, 2 non-header non-empty lines are expected.
        long displayedLines = expectedText.lines()
                .filter(l -> !l.startsWith("START OF") && !l.startsWith("END OF") && !l.isBlank())
                .count();
        assertThat(displayedLines / 2).as("CUSTFILE record count").isEqualTo(1L);
    }

    @Test
    void abendStep05OnMissingCustfile() throws Exception {
        var transfer = new Transfer(new StorageRegistry());

        Path inputDir = WORK_DIR.resolve("input");
        Files.createDirectories(inputDir);
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir)
                .prepareAbsence(CustomerListingJob.CUSTOMERS_DATASET);

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 2L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step05Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step05"))
                .findFirst()
                .orElseThrow();
        assertThat(step05Exec.getExitStatus().getExitCode()).isEqualTo("231");
    }

    /**
     * Unexpected error: CBCUS01C throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("START OF EXECUTION OF PROGRAM CBCUS01C", savedOut));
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
