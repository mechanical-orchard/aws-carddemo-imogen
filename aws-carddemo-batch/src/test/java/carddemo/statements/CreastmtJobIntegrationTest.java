package carddemo.statements;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.FailingStdout;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.ExecutableManifest;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * End-to-end integration test for the CREASTMT job.
 *
 * <p>Steps: deldef01 (no-op), step010 (sort TRANSACT → TRXFL.SEQ), step020 (REPRO → TRXFL.VSAM),
 * step030 (delete STATEMNT outputs), step040 (CBSTM03A produces STATEMNT.PS + STATEMNT.HTML).
 */
@SpringBatchTest
@SpringBootTest(properties = {
        "spring.batch.job.name=CREASTMT",
        "spring.batch.job.enabled=false"
})
class CreastmtJobIntegrationTest {

    static final Path WORK_DIR;

    static {
        try {
            WORK_DIR = Files.createTempDirectory("creastmt-integration");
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
    Job creastmt;

    @BeforeEach
    void setJob() throws IOException {
        jobLauncherTestUtils.setJob(creastmt);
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
     * One transaction goes through all five steps.
     * Job reports COMPLETED; STATEMNT.PS and STATEMNT.HTML appear in the archive.
     */
    @Test
    void happyPath() throws Exception {
        final String tranId  = "0001001234567890";
        final String cardNum = "4000001234560001";
        final long   custId  = 1L;
        final long   acctId  = 1L;

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);

        // Seed TRANSACT.VSAM.KSDS — STEP010 reads this sequentially
        TransactionLayout tran = new TransactionLayout();
        tran.id().set(tranId);
        tran.typeCode().set("PS");
        tran.categoryCode().set(BigInteger.ONE);
        tran.source().set("ONLINE    ");
        tran.description().set("TEST TRANSACTION");
        tran.amount().set(new BigDecimal("100.00"));
        tran.merchantId().set(BigInteger.valueOf(100000001L));
        tran.merchantName().set("TEST MERCHANT");
        tran.merchantCity().set("NEW YORK");
        tran.merchantZip().set("10001     ");
        tran.cardNumber().set(cardNum);
        tran.originTimestamp().set("2022-03-15 10:00:00");
        tran.processingTimestamp().set("2022-03-15 10:00:00");
        seeder.prepareRecords(StatementsJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));

        // Seed CARDXREF.VSAM.KSDS — STEP040/CBSTM03A reads this
        CardCrossReferenceLayout xref = new CardCrossReferenceLayout();
        xref.cardNumber().set(cardNum);
        xref.customerNumber().set(BigInteger.valueOf(custId));
        xref.accountNumber().set(BigInteger.valueOf(acctId));
        seeder.prepareRecords(StatementsJob.CARD_CROSS_REFERENCE_DATASET, List.of(xref.getBytes()));

        // Seed ACCTDATA.VSAM.KSDS
        AccountLayout acct = new AccountLayout();
        acct.accountNumber().set(BigInteger.valueOf(acctId));
        acct.activeStatus().set("Y");
        acct.currentBalance().set(new BigDecimal("5000.00"));
        acct.creditLimit().set(new BigDecimal("10000.00"));
        acct.cashCreditLimit().set(new BigDecimal("2000.00"));
        acct.openDate().set("2020-01-01");
        acct.expirationDate().set("2025-01-01");
        acct.reissueDate().set("2023-01-01");
        acct.cycleCredit().set(new BigDecimal("0.00"));
        acct.cycleDebit().set(new BigDecimal("100.00"));
        acct.zipCode().set("10001     ");
        acct.disclosureGroup().set("GROUP1    ");
        seeder.prepareRecords(StatementsJob.ACCOUNTS_DATASET, List.of(acct.getBytes()));

        // Seed CUSTDATA.VSAM.KSDS
        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(custId));
        cust.firstName().set("JOHN");
        cust.middleName().set("Q");
        cust.lastName().set("PUBLIC");
        cust.addressLine1().set("123 MAIN ST");
        cust.addressLine2().set("");
        cust.addressLine3().set("");
        cust.stateCode().set("NY");
        cust.countryCode().set("USA");
        cust.zipCode().set("10001     ");
        cust.phoneNumber1().set("555-123-4567   ");
        cust.phoneNumber2().set("               ");
        cust.socialSecurityNumber().set(BigInteger.valueOf(123456789L));
        cust.governmentIssuedId().set("DL12345678901234567");
        cust.dateOfBirth().set("1980-01-01");
        cust.eftAccountId().set("ACH12345  ");
        cust.primaryCardHolderIndicator().set("Y");
        cust.ficoCreditScore().set(BigInteger.valueOf(750L));
        seeder.prepareRecords(StatementsJob.CUSTOMERS_DATASET, List.of(cust.getBytes()));

        var params = new JobParametersBuilder().addLong("run", 1L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(exec.getStepExecutions()).hasSize(5);
        var stepNames = exec.getStepExecutions().stream()
                .map(StepExecution::getStepName).toList();
        assertThat(stepNames).containsExactlyInAnyOrder(
                "deldef01", "step010", "step020", "step030", "step040");

        Path archiveDir = WORK_DIR.resolve("archive");
        Path stmtFile = archiveDir.resolve("AWS.M2.CARDDEMO.STATEMNT.PS");
        Path htmlFile = archiveDir.resolve("AWS.M2.CARDDEMO.STATEMNT.HTML");

        assertThat(stmtFile).exists();
        long stmtLen = Files.size(stmtFile);
        assertThat(stmtLen).as("STATEMNT.PS must be non-empty").isGreaterThan(0);
        assertThat(stmtLen % 80).as("STATEMNT.PS length must be multiple of LRECL=80").isEqualTo(0);

        assertThat(htmlFile).exists();
        long htmlLen = Files.size(htmlFile);
        assertThat(htmlLen).as("STATEMNT.HTML must be non-empty").isGreaterThan(0);
        assertThat(htmlLen % 100).as("STATEMNT.HTML length must be multiple of LRECL=100").isEqualTo(0);
    }

    /**
     * CARDXREF is missing: CBSTM03A stops with return code 1 and the job reports FAILED.
     * STATEMNT.PS must not be published to the archive.
     */
    @Test
    void abendStep040OnMissingCardxref() throws Exception {
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);

        // Seed only TRANSACT.VSAM.KSDS so steps 010 and 020 succeed
        TransactionLayout tran = new TransactionLayout();
        tran.id().set("0001001234567890");
        tran.typeCode().set("PS");
        tran.categoryCode().set(BigInteger.ONE);
        tran.source().set("ONLINE    ");
        tran.description().set("TEST TRANSACTION");
        tran.amount().set(new BigDecimal("100.00"));
        tran.merchantId().set(BigInteger.valueOf(100000001L));
        tran.merchantName().set("TEST MERCHANT");
        tran.merchantCity().set("NEW YORK");
        tran.merchantZip().set("10001     ");
        tran.cardNumber().set("4000001234560001");
        tran.originTimestamp().set("2022-03-15 10:00:00");
        tran.processingTimestamp().set("2022-03-15 10:00:00");
        seeder.prepareRecords(StatementsJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));
        // CARDXREF is missing, so CBSTM03A stops with return code 1.

        var params = new JobParametersBuilder().addLong("run", 10L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution step040Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step040"))
                .findFirst()
                .orElseThrow();
        assertThat(step040Exec.getExitStatus().getExitCode())
                .as("step040 abend exit code")
                .isEqualTo("1");

        Path archiveDir = WORK_DIR.resolve("archive");
        assertThat(archiveDir.resolve("AWS.M2.CARDDEMO.STATEMNT.PS"))
                .as("STATEMNT.PS must not be published after abend")
                .doesNotExist();
    }

    /**
     * Unexpected error: CBSTM03A throws something it does not handle (not one of its own
     * abends). The step ends FAILED and the job must report FAILED.
     */
    @Test
    void unexpectedErrorFailsJob() throws Exception {
        // Seed only TRANSACT.VSAM.KSDS so the sort and copy steps succeed.
        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        TransactionLayout tran = new TransactionLayout();
        tran.id().set("0001001234567890");
        tran.typeCode().set("PS");
        tran.categoryCode().set(BigInteger.ONE);
        tran.source().set("ONLINE    ");
        tran.description().set("TEST TRANSACTION");
        tran.amount().set(new BigDecimal("100.00"));
        tran.merchantId().set(BigInteger.valueOf(100000001L));
        tran.merchantName().set("TEST MERCHANT");
        tran.merchantCity().set("NEW YORK");
        tran.merchantZip().set("10001     ");
        tran.cardNumber().set("4000001234560001");
        tran.originTimestamp().set("2022-03-15 10:00:00");
        tran.processingTimestamp().set("2022-03-15 10:00:00");
        seeder.prepareRecords(StatementsJob.TRANSACTIONS_DATASET, List.of(tran.getBytes()));

        PrintStream savedOut = System.out;
        System.setOut(FailingStdout.throwingOn("Running JCL : CREASTMT Step STEP040", savedOut));
        JobExecution exec;
        try {
            exec = jobLauncherTestUtils.launchJob(
                    new JobParametersBuilder().addLong("run", 30L).toJobParameters());
        } finally {
            System.setOut(savedOut);
        }

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);

        StepExecution stepExec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step040"))
                .findFirst()
                .orElseThrow();
        assertThat(stepExec.getExitStatus().getExitCode())
                .as("step040 exit code after an unexpected error")
                .isEqualTo("FAILED");

        assertThat(WORK_DIR.resolve("archive").resolve("AWS.M2.CARDDEMO.STATEMNT.PS"))
                .as("STATEMNT.PS must not be published after an unexpected error")
                .doesNotExist();
    }

    /**
     * Unexpected error in the sort step: TRANSACT.VSAM.KSDS is absent, which the sort step
     * does not handle. The job must report FAILED and the later steps must not run.
     */
    @Test
    void unexpectedErrorInSortStepFailsJob() throws Exception {
        var params = new JobParametersBuilder().addLong("run", 31L).toJobParameters();
        JobExecution exec = jobLauncherTestUtils.launchJob(params);

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.FAILED);
        var stepNames = exec.getStepExecutions().stream()
                .map(StepExecution::getStepName).toList();
        assertThat(stepNames).containsExactlyInAnyOrder("deldef01", "step010");
        StepExecution step010Exec = exec.getStepExecutions().stream()
                .filter(s -> s.getStepName().equals("step010"))
                .findFirst()
                .orElseThrow();
        assertThat(step010Exec.getExitStatus().getExitCode())
                .as("step010 exit code after an unexpected error")
                .isEqualTo("FAILED");
    }

    /** One transaction as the test states it: the same values feed the job's input and the COBOL's. */
    private record Txn(String id, String cardNum, String desc, String amount) {}

    private static final String CARD_A = "4000001234560001";
    private static final String CARD_B = "4000001234560002";

    /**
     * Out-of-order input: the transaction file is keyed by transaction id, and the ids are chosen
     * so that key order alternates between two cards. The sort step must bring each card's
     * transactions together, in id order, before statements are produced.
     *
     * <p>The expected statements come from the COBOL: CBSTM03A is run on the same transactions,
     * laid out here by hand in card-then-id order, and the job's STATEMNT.PS and STATEMNT.HTML
     * must be byte-identical to what it writes. Old intermediate and statement files from a
     * previous run are left in place and must not show up in the result.
     */
    @Test
    void statementsFromOutOfOrderTransactionsMatchCobol(@TempDir Path tmp) throws Exception {
        Txn t1 = new Txn("0000000000000001", CARD_B, "GROCERY STORE", "45.10");
        Txn t2 = new Txn("0000000000000002", CARD_A, "COFFEE SHOP", "3.75");
        Txn t3 = new Txn("0000000000000003", CARD_B, "FUEL STATION", "60.00");
        Txn t4 = new Txn("0000000000000004", CARD_A, "BOOK SHOP", "19.99");
        Txn t5 = new Txn("0000000000000005", CARD_B, "RETURN CREDIT", "-12.25");
        Txn t6 = new Txn("0000000000000006", CARD_A, "PHARMACY", "8.40");

        // As stored: transaction-id order, which alternates B, A, B, A, B, A.
        List<Txn> stored = List.of(t1, t2, t3, t4, t5, t6);
        // As the statement program must see them: card A's three, then card B's three.
        List<Txn> cardThenId = List.of(t2, t4, t6, t1, t3, t5);

        List<byte[]> xrefs = List.of(xref(CARD_A, 1L, 1L), xref(CARD_B, 2L, 2L));
        List<byte[]> accts = List.of(account(1L, "5000.00"), account(2L, "750.50"));
        List<byte[]> custs = List.of(customer(1L, "JOHN", "PUBLIC"), customer(2L, "MARY", "MAJOR"));

        var transfer = new Transfer(new StorageRegistry());
        Path inputDir = WORK_DIR.resolve("input");
        Path archiveDir = WORK_DIR.resolve("archive");
        var seeder = new VsamTestOpener(WorkingDirectoryLocations.rootedAt(inputDir), transfer, inputDir);
        seeder.prepareRecords(StatementsJob.TRANSACTIONS_DATASET,
                stored.stream().map(CreastmtJobIntegrationTest::transactRecord).toList());
        seeder.prepareRecords(StatementsJob.CARD_CROSS_REFERENCE_DATASET, xrefs);
        seeder.prepareRecords(StatementsJob.ACCOUNTS_DATASET, accts);
        seeder.prepareRecords(StatementsJob.CUSTOMERS_DATASET, custs);

        // Leftovers from a previous run: an old sorted file and old statements.
        byte[] oldSorted = new byte[350 * 2];
        Arrays.fill(oldSorted, (byte) 0xC1);
        byte[] oldText = new byte[80 * 3];
        Arrays.fill(oldText, (byte) 0xC2);
        byte[] oldHtml = new byte[100 * 3];
        Arrays.fill(oldHtml, (byte) 0xC3);
        for (Path dir : List.of(inputDir, archiveDir)) {
            Files.write(dir.resolve("AWS.M2.CARDDEMO.TRXFL.SEQ"), oldSorted);
            Files.write(dir.resolve("AWS.M2.CARDDEMO.STATEMNT.PS"), oldText);
            Files.write(dir.resolve("AWS.M2.CARDDEMO.STATEMNT.HTML"), oldHtml);
        }

        JobExecution exec = jobLauncherTestUtils.launchJob(
                new JobParametersBuilder().addLong("run", 40L).toJobParameters());

        assertThat(exec.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        // The sorted file itself: card-then-id order, card number moved to the front.
        byte[] sorted = Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.TRXFL.SEQ"));
        assertThat(sorted.length).as("TRXFL.SEQ holds six 350-byte records").isEqualTo(6 * 350);
        for (int i = 0; i < cardThenId.size(); i++) {
            byte[] expected = statementInputRecord(cardThenId.get(i));
            assertThat(Arrays.copyOfRange(sorted, i * 350, i * 350 + 328))
                    .as("TRXFL.SEQ record %d (card number, transaction id, data)", i + 1)
                    .isEqualTo(Arrays.copyOfRange(expected, 0, 328));
        }

        // The COBOL statement program on the same data, in the order laid out above.
        NameRef<VsamFile> trnxfile = NameRef.of("TRNXFILE", VsamFile.class);
        NameRef<VsamFile> xreffile = NameRef.of("XREFFILE", VsamFile.class);
        NameRef<VsamFile> acctfile = NameRef.of("ACCTFILE", VsamFile.class);
        NameRef<VsamFile> custfile = NameRef.of("CUSTFILE", VsamFile.class);
        NameRef<FlatFile> stmtfile = NameRef.of("STMTFILE", FlatFile.class);
        NameRef<FlatFile> htmlfile = NameRef.of("HTMLFILE", FlatFile.class);

        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(StatementsJob.STATEMENT_PRINTING_BINDINGS)
                .initialState(State.of(
                        RecordsContent.of(trnxfile, cardThenId.stream()
                                .map(t -> keyed(statementInputRecord(t), 32)).toList()),
                        RecordsContent.of(xreffile, xrefs.stream().map(r -> keyed(r, 16)).toList()),
                        RecordsContent.of(acctfile, accts.stream().map(r -> keyed(r, 11)).toList()),
                        RecordsContent.of(custfile, custs.stream().map(r -> keyed(r, 9)).toList()),
                        Absent.of(stmtfile),
                        Absent.of(htmlfile)))
                .observe(ObservationRequest.records(stmtfile))
                .observe(ObservationRequest.records(htmlfile))
                .parameter("MOCOBC_JOB_NAME", "CREASTMT")
                .parameter("MOCOBC_STEP_NAME", "STEP040")
                .parameter("MOCOBC_TIOT_ENTRIES",
                        "STEPLIB,SYSPRINT/N,SYSOUT/N,TRNXFILE,XREFFILE,ACCTFILE,CUSTFILE,STMTFILE,HTMLFILE")
                .build();

        ExecutableManifest cobol = MobuildBundle
                .load(Path.of("src/test/cobol/mobuild/cbstm03a/build"))
                .executable("cbstm03a");
        Evidence reference = new MocobcBatchExecutor(cobol, tmp.resolve("cobol")).running(plan).execute();

        assertThat(reference.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        reference.get(Console.class).stdoutText(),
                        reference.get(Console.class).stderrText())
                .isZero();

        byte[] cobolText = concatenated(reference.get(RecordsContent.class, stmtfile).records());
        byte[] cobolHtml = concatenated(reference.get(RecordsContent.class, htmlfile).records());
        assertThat(cobolText.length).as("the COBOL wrote statements").isGreaterThan(0);

        assertThat(Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.STATEMNT.PS")))
                .as("STATEMNT.PS is byte-identical to the COBOL's")
                .isEqualTo(cobolText);
        assertThat(Files.readAllBytes(archiveDir.resolve("AWS.M2.CARDDEMO.STATEMNT.HTML")))
                .as("STATEMNT.HTML is byte-identical to the COBOL's")
                .isEqualTo(cobolHtml);
    }

    /** A record of the transaction file (TRAN-RECORD), as the job reads it. */
    private static byte[] transactRecord(Txn t) {
        TransactionLayout tran = new TransactionLayout();
        tran.id().set(t.id());
        tran.typeCode().set("PS");
        tran.categoryCode().set(BigInteger.ONE);
        tran.source().set("ONLINE    ");
        tran.description().set(t.desc());
        tran.amount().set(new BigDecimal(t.amount()));
        tran.merchantId().set(BigInteger.valueOf(100000001L));
        tran.merchantName().set("TEST MERCHANT");
        tran.merchantCity().set("NEW YORK");
        tran.merchantZip().set("10001     ");
        tran.cardNumber().set(t.cardNum());
        tran.originTimestamp().set("2022-03-15 10:00:00");
        tran.processingTimestamp().set("2022-03-15 10:00:00");
        return tran.getBytes();
    }

    /** The same transaction as the statement program reads it (TRNX-RECORD): card number first. */
    private static byte[] statementInputRecord(Txn t) {
        CardTransactionLayout trnx = new CardTransactionLayout();
        trnx.key().cardNumber().set(t.cardNum());
        trnx.key().id().set(t.id());
        trnx.details().typeCode().set("PS");
        trnx.details().categoryCode().set(BigInteger.ONE);
        trnx.details().source().set("ONLINE    ");
        trnx.details().description().set(t.desc());
        trnx.details().amount().set(new BigDecimal(t.amount()));
        trnx.details().merchantId().set(BigInteger.valueOf(100000001L));
        trnx.details().merchantName().set("TEST MERCHANT");
        trnx.details().merchantCity().set("NEW YORK");
        trnx.details().merchantZip().set("10001     ");
        trnx.details().originTimestamp().set("2022-03-15 10:00:00");
        trnx.details().processingTimestamp().set("2022-03-15 10:00:00");
        return trnx.getBytes();
    }

    private static byte[] xref(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout xref = new CardCrossReferenceLayout();
        xref.cardNumber().set(cardNum);
        xref.customerNumber().set(BigInteger.valueOf(custId));
        xref.accountNumber().set(BigInteger.valueOf(acctId));
        return xref.getBytes();
    }

    private static byte[] account(long acctId, String balance) {
        AccountLayout acct = new AccountLayout();
        acct.accountNumber().set(BigInteger.valueOf(acctId));
        acct.activeStatus().set("Y");
        acct.currentBalance().set(new BigDecimal(balance));
        acct.creditLimit().set(new BigDecimal("10000.00"));
        acct.cashCreditLimit().set(new BigDecimal("2000.00"));
        acct.openDate().set("2020-01-01");
        acct.expirationDate().set("2025-01-01");
        acct.reissueDate().set("2023-01-01");
        acct.cycleCredit().set(new BigDecimal("0.00"));
        acct.cycleDebit().set(new BigDecimal("100.00"));
        acct.zipCode().set("10001     ");
        acct.disclosureGroup().set("GROUP1    ");
        return acct.getBytes();
    }

    private static byte[] customer(long custId, String firstName, String lastName) {
        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(custId));
        cust.firstName().set(firstName);
        cust.middleName().set("Q");
        cust.lastName().set(lastName);
        cust.addressLine1().set("123 MAIN ST");
        cust.addressLine2().set("");
        cust.addressLine3().set("");
        cust.stateCode().set("NY");
        cust.countryCode().set("USA");
        cust.zipCode().set("10001     ");
        cust.phoneNumber1().set("555-123-4567   ");
        cust.phoneNumber2().set("               ");
        cust.socialSecurityNumber().set(BigInteger.valueOf(123456789L));
        cust.governmentIssuedId().set("DL12345678901234567");
        cust.dateOfBirth().set("1980-01-01");
        cust.eftAccountId().set("ACH12345  ");
        cust.primaryCardHolderIndicator().set("Y");
        cust.ficoCreditScore().set(BigInteger.valueOf(750L));
        return cust.getBytes();
    }

    private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
    }

    private static byte[] concatenated(List<RecordsChanged.Record> records) {
        var out = new ByteArrayOutputStream();
        for (RecordsChanged.Record record : records) {
            out.writeBytes(record.bytes());
        }
        return out.toByteArray();
    }
}
