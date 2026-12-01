package carddemo.statements;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The whole CREASTMT job, launched as it is for real, compared with the original COBOL statement
 * program (CBSTM03A): exit code, printed output and both statement files.
 *
 * <p>In the original job the statement program is the last step. The steps before it are
 * mainframe utilities, not COBOL programs: they sort the transaction file by card number and
 * transaction id, move the card number to the front of each record, and load the result into a
 * keyed file. So the job is given the transaction file as it is stored, and the COBOL program
 * is given the same transactions laid out here by hand the way those steps must leave them.
 *
 * <p>The COBOL program prints the name of the job and step it runs in and the files it was
 * given. Off the mainframe it has no job to ask, so the test tells it: job CREASTMT, step
 * STEP040, and the file list of that step in CREASTMT.JCL.
 */
@Tag("mobuild")
class CreastmtJobEquivalenceTest {

    private static final NameRef<VsamFile> TRANSACT = NameRef.of("TRANSACT", VsamFile.class);
    private static final NameRef<VsamFile> TRNXFILE = NameRef.of("TRNXFILE", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<VsamFile> CUSTFILE = NameRef.of("CUSTFILE", VsamFile.class);
    private static final NameRef<FlatFile> STMTFILE = NameRef.of("STMTFILE", FlatFile.class);
    private static final NameRef<FlatFile> HTMLFILE = NameRef.of("HTMLFILE", FlatFile.class);

    private static final String CARD_A = "4000001234560001";
    private static final String CARD_B = "4000001234560002";

    /**
     * The datasets as CREASTMT.JCL names them, written out here and not taken from the job's own
     * definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings.Builder lookupsAndStatements() {
        return DataResourceBindings.builder()
                .bind(XREFFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", "CARDXREFIDX", 16))
                .bind(ACCTFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", "ACCTDATAIDX", 11))
                .bind(CUSTFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS", "CUSTDATAIDX", 9))
                .bind(STMTFILE, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.STATEMNT.PS", Codecs.fixed(80)))
                .bind(HTMLFILE, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.STATEMNT.HTML", Codecs.fixed(100)));
    }

    private static DataResourceBindings cobolBindings() {
        return lookupsAndStatements()
                .bind(TRNXFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.TRXFL.VSAM.KSDS", "TRXFLIDX", 32))
                .build();
    }

    private static DataResourceBindings jobBindings() {
        return lookupsAndStatements()
                .bind(TRANSACT, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", "TRANSACTIDX", 16))
                .build();
    }

    private static VsamResourceDefinition keyedFile(String dataset, String index, int keyLength) {
        return new VsamResourceDefinition(dataset,
                VsamClusterDefinition.builder(index).primaryKey("pk", 0, keyLength).build());
    }

    /** One transaction as the test states it: the same values feed the job's input and the COBOL's. */
    private record Txn(String id, String cardNum, String desc, String amount) {}

    /** Two cards with three transactions each, stored so that the cards alternate. */
    @Test
    void statementsForTwoCards(@TempDir Path tmp) throws Exception {
        Txn t1 = new Txn("0000000000000001", CARD_B, "GROCERY STORE", "45.10");
        Txn t2 = new Txn("0000000000000002", CARD_A, "COFFEE SHOP", "3.75");
        Txn t3 = new Txn("0000000000000003", CARD_B, "FUEL STATION", "60.00");
        Txn t4 = new Txn("0000000000000004", CARD_A, "BOOK SHOP", "19.99");
        Txn t5 = new Txn("0000000000000005", CARD_B, "RETURN CREDIT", "-12.25");
        Txn t6 = new Txn("0000000000000006", CARD_A, "PHARMACY", "8.40");
        List<Txn> stored = List.of(t1, t2, t3, t4, t5, t6);
        List<Txn> cardThenId = List.of(t2, t4, t6, t1, t3, t5);

        Evidence cobol = runCobol(tmp, cardThenId);
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();
        assertThat(lines(cobol, STMTFILE)).as("the COBOL wrote statements").isNotEmpty();

        Evidence job = runJob(tmp, stored);

        assertThat(job.get(Exited.class).code())
                .as("job exit code; stdout: %s; stderr: %s",
                        job.get(Console.class).stdoutText(), job.get(Console.class).stderrText())
                .isZero();
        assertThat(job.get(Console.class).stdoutText())
                .as("printed output")
                .isEqualTo(cobol.get(Console.class).stdoutText());
        assertThat(lines(job, STMTFILE)).as("text statements").containsExactlyElementsOf(lines(cobol, STMTFILE));
        assertThat(lines(job, HTMLFILE)).as("HTML statements").containsExactlyElementsOf(lines(cobol, HTMLFILE));
    }

    /**
     * No transactions at all. The original statement program reports that it could not read the
     * transaction file and ends abnormally; the job must print the same and must not end as a
     * success.
     */
    @Test
    void noTransactions(@TempDir Path tmp) throws Exception {
        Evidence cobol = runCobol(tmp, List.of());
        assertThat(cobol.get(Exited.class).code()).as("COBOL exit code").isNotZero();
        assertThat(cobol.get(Console.class).stdoutText())
                .as("the COBOL reports the failed read")
                .contains("ERROR READING TRNXFILE");

        Evidence job = runJob(tmp, List.of());

        assertThat(job.get(Exited.class).code())
                .as("job exit code; stdout: %s; stderr: %s",
                        job.get(Console.class).stdoutText(), job.get(Console.class).stderrText())
                .isNotZero();
        assertThat(job.get(Console.class).stdoutText())
                .as("printed output")
                .isEqualTo(cobol.get(Console.class).stdoutText());
    }

    private static Evidence runCobol(Path tmp, List<Txn> cardThenId) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(cobolBindings())
                .initialState(State.of(
                        RecordsContent.of(TRNXFILE,
                                cardThenId.stream().map(t -> keyed(statementInputRecord(t), 32)).toList()),
                        RecordsContent.of(XREFFILE, xrefs()),
                        RecordsContent.of(ACCTFILE, accounts()),
                        RecordsContent.of(CUSTFILE, customers()),
                        Absent.of(STMTFILE),
                        Absent.of(HTMLFILE)))
                .observe(ObservationRequest.records(STMTFILE))
                .observe(ObservationRequest.records(HTMLFILE))
                .parameter("MOCOBC_JOB_NAME", "CREASTMT")
                .parameter("MOCOBC_STEP_NAME", "STEP040")
                .parameter("MOCOBC_TIOT_ENTRIES",
                        "STEPLIB,SYSPRINT/N,SYSOUT/N,TRNXFILE,XREFFILE,ACCTFILE,CUSTFILE,STMTFILE,HTMLFILE")
                .build();
        return new MocobcBatchExecutor(
                        MobuildBundle.load(Path.of("src/test/cobol/mobuild/cbstm03a/build")).executable("cbstm03a"),
                        tmp.resolve("cobol"))
                .running(plan)
                .execute();
    }

    private static Evidence runJob(Path tmp, List<Txn> stored) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(jobBindings())
                .initialState(State.of(
                        RecordsContent.of(TRANSACT,
                                stored.stream().map(t -> keyed(transactRecord(t), 16)).toList()),
                        RecordsContent.of(XREFFILE, xrefs()),
                        RecordsContent.of(ACCTFILE, accounts()),
                        RecordsContent.of(CUSTFILE, customers()),
                        Absent.of(STMTFILE),
                        Absent.of(HTMLFILE)))
                .observe(ObservationRequest.records(STMTFILE))
                .observe(ObservationRequest.records(HTMLFILE))
                .build();
        return JobProcess.of("CREASTMT", tmp.resolve("job")).running(plan).execute();
    }

    /** A statement file as text, one string per line. */
    private static List<String> lines(Evidence run, NameRef<FlatFile> file) {
        return run.get(RecordsContent.class, file).records().stream()
                .map(line -> new String(line.bytes(), Charset.forName("IBM037")))
                .toList();
    }

    private static List<RecordsChanged.Record> xrefs() {
        return List.of(keyed(xref(CARD_A, 1L, 1L), 16), keyed(xref(CARD_B, 2L, 2L), 16));
    }

    private static List<RecordsChanged.Record> accounts() {
        return List.of(keyed(account(1L, "5000.00"), 11), keyed(account(2L, "750.50"), 11));
    }

    private static List<RecordsChanged.Record> customers() {
        return List.of(keyed(customer(1L, "JOHN", "PUBLIC"), 9), keyed(customer(2L, "MARY", "MAJOR"), 9));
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
}
