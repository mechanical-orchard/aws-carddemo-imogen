package carddemo.dataexport;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CardLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The whole CBEXPORT job, launched as it is for real, compared with the original COBOL program
 * (CBEXPORT) on the same five input files: exit code, printed output and the export file. The
 * job's first step only prepares an empty export file, so what the job leaves behind must be
 * what the program writes.
 */
@Tag("mobuild")
class CbexportJobEquivalenceTest {

    private static final NameRef<VsamFile> CUSTFILE = NameRef.of("CUSTFILE", VsamFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<VsamFile> TRANSACT = NameRef.of("TRANSACT", VsamFile.class);
    private static final NameRef<VsamFile> CARDFILE = NameRef.of("CARDFILE", VsamFile.class);
    private static final NameRef<VsamFile> EXPFILE = NameRef.of("EXPFILE", VsamFile.class);

    private static final Instant RUN_TIME = Instant.parse("2024-01-15T10:00:00Z");

    /**
     * The datasets as CBEXPORT.jcl names them. The names are written out here, not taken from
     * the job's own definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(CUSTFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS", "CUSTIDX", 0, 9))
                .bind(ACCTFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", "ACCTIDX", 0, 11))
                .bind(XREFFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", "CARDXREFIDX", 0, 16))
                .bind(TRANSACT, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", "TRANSACTIDX", 0, 16))
                .bind(CARDFILE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS", "CARDIDX", 0, 16))
                .bind(EXPFILE, Disposition.OUTPUT, keyedFile("AWS.M2.CARDDEMO.EXPORT.DATA", "EXPFILEIDX", 27, 4))
                .build();
    }

    private static VsamResourceDefinition keyedFile(String dataset, String index, int keyOffset, int keyLength) {
        return new VsamResourceDefinition(dataset,
                VsamClusterDefinition.builder(index).primaryKey("pk", keyOffset, keyLength).build());
    }

    /**
     * A different number of records in each file (2 customers, 1 account, 3 cross-references,
     * 2 transactions, 2 cards), so each printed count and the grand total can only be right if
     * each is counted on its own. The account's cycle credit and cycle debit differ.
     */
    @Test
    void severalRecordsOfEachKind(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .clock(RUN_TIME)
                .initialState(State.of(
                        RecordsContent.of(CUSTFILE, List.of(
                                customer(100000001L, "ALICE", "SMITH", "CA", 720L),
                                customer(100000002L, "ROBERT", "JONES", "NY", 655L))),
                        RecordsContent.of(ACCTFILE, List.of(
                                account(10000000001L, "1000.00", "200.00", "-75.50"))),
                        RecordsContent.of(XREFFILE, List.of(
                                xref("5111111111111111", 100000001L, 10000000001L),
                                xref("5111111111111112", 100000002L, 10000000001L),
                                xref("5111111111111113", 100000002L, 10000000002L))),
                        RecordsContent.of(TRANSACT, List.of(
                                transaction("TXN0000000000001", "5111111111111111", "ATM deposit", "200.00"),
                                transaction("TXN0000000000002", "5111111111111112", "Grocery store", "-45.10"))),
                        RecordsContent.of(CARDFILE, List.of(
                                card("5111111111111111", 10000000001L, 456L, "ALICE SMITH"),
                                card("5111111111111112", 10000000001L, 7L, "ROBERT JONES"))),
                        Absent.of(EXPFILE)))
                .observe(ObservationRequest.records(EXPFILE))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBEXPORT", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();
        assertThat(cobol.get(RecordsContent.class, EXPFILE).records())
                .as("export records written by the COBOL").hasSize(10);

        Evidence job = JobProcess.of("CBEXPORT", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .records(EXPFILE, ComparisonPolicy.recordsChanged())
                .evaluate()
                .assertPasses();
    }

    private static RecordsChanged.Record customer(long custId, String firstName, String lastName,
            String state, long fico) {
        CustomerLayout c = new CustomerLayout();
        c.customerNumber().set(BigInteger.valueOf(custId));
        c.firstName().set(firstName);
        c.middleName().set("Q");
        c.lastName().set(lastName);
        c.addressLine1().set("1 FIRST STREET");
        c.addressLine2().set("SUITE 2");
        c.addressLine3().set("THIRD LINE");
        c.stateCode().set(state);
        c.countryCode().set("USA");
        c.zipCode().set("90210");
        c.phoneNumber1().set("555-300-0001");
        c.phoneNumber2().set("555-300-0002");
        c.socialSecurityNumber().set(BigInteger.valueOf(custId));
        c.governmentIssuedId().set("DL" + custId);
        c.dateOfBirth().set("1975-03-20");
        c.eftAccountId().set("EFT1000001");
        c.primaryCardHolderIndicator().set("Y");
        c.ficoCreditScore().set(BigInteger.valueOf(fico));
        return keyed(c.getBytes(), 9);
    }

    private static RecordsChanged.Record account(long acctId, String balance, String cycleCredit,
            String cycleDebit) {
        AccountLayout a = new AccountLayout();
        a.accountNumber().set(BigInteger.valueOf(acctId));
        a.activeStatus().set("Y");
        a.currentBalance().set(new BigDecimal(balance));
        a.creditLimit().set(new BigDecimal("5000.00"));
        a.cashCreditLimit().set(new BigDecimal("1000.00"));
        a.openDate().set("2021-06-01");
        a.expirationDate().set("2026-06-01");
        a.reissueDate().set("2023-06-01");
        a.cycleCredit().set(new BigDecimal(cycleCredit));
        a.cycleDebit().set(new BigDecimal(cycleDebit));
        a.zipCode().set("90210");
        a.disclosureGroup().set("GOLD");
        return keyed(a.getBytes(), 11);
    }

    private static RecordsChanged.Record xref(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout x = new CardCrossReferenceLayout();
        x.cardNumber().set(cardNum);
        x.customerNumber().set(BigInteger.valueOf(custId));
        x.accountNumber().set(BigInteger.valueOf(acctId));
        return keyed(x.getBytes(), 16);
    }

    private static RecordsChanged.Record transaction(String id, String cardNum, String description,
            String amount) {
        TransactionLayout t = new TransactionLayout();
        t.id().set(id);
        t.typeCode().set("CR");
        t.categoryCode().set(BigInteger.valueOf(5000));
        t.source().set("ATM");
        t.description().set(description);
        t.amount().set(new BigDecimal(amount));
        t.merchantId().set(BigInteger.valueOf(100000001));
        t.merchantName().set("FIRST BANK");
        t.merchantCity().set("LOS ANGELES");
        t.merchantZip().set("90001");
        t.cardNumber().set(cardNum);
        t.originTimestamp().set("2024-01-15T08:00:00.000000");
        t.processingTimestamp().set("2024-01-15T08:00:01.000000");
        return keyed(t.getBytes(), 16);
    }

    private static RecordsChanged.Record card(String cardNum, long acctId, long cvv, String name) {
        CardLayout card = new CardLayout();
        card.cardNumber().set(cardNum);
        card.accountNumber().set(BigInteger.valueOf(acctId));
        card.verificationCode().set(BigInteger.valueOf(cvv));
        card.embossedName().set(name);
        card.expirationDate().set("2026-06-01");
        card.activeStatus().set("Y");
        return keyed(card.getBytes(), 16);
    }

    private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
    }
}
