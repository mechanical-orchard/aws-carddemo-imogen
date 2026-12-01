package carddemo.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.ExportRecordLayout;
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
 * The whole CBIMPORT job, launched as it is for real, compared with the original COBOL program
 * (CBIMPORT) on the same export file: exit code, printed output and the six files the job
 * writes. The job has one step, so what the job leaves behind must be what the program writes.
 */
@Tag("mobuild")
class CbimportJobEquivalenceTest {

    private static final NameRef<VsamFile> EXPFILE = NameRef.of("EXPFILE", VsamFile.class);
    private static final NameRef<FlatFile> CUSTOUT = NameRef.of("CUSTOUT", FlatFile.class);
    private static final NameRef<FlatFile> ACCTOUT = NameRef.of("ACCTOUT", FlatFile.class);
    private static final NameRef<FlatFile> XREFOUT = NameRef.of("XREFOUT", FlatFile.class);
    private static final NameRef<FlatFile> TRNXOUT = NameRef.of("TRNXOUT", FlatFile.class);
    private static final NameRef<FlatFile> CARDOUT = NameRef.of("CARDOUT", FlatFile.class);
    private static final NameRef<FlatFile> ERROUT = NameRef.of("ERROUT", FlatFile.class);

    private static final Instant RUN_TIME = Instant.parse("2024-01-15T10:00:00Z");

    /**
     * The datasets as CBIMPORT.jcl names them, written out here and not taken from the job's
     * own definitions, so the job reading or writing any other dataset fails this test. The JCL
     * has no entry for the card output although the program writes one; it is named here the
     * way the JCL names the other outputs.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(EXPFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.EXPORT.DATA",
                                VsamClusterDefinition.builder("AWS.M2.CARDDEMO.EXPORT.DATA")
                                        .primaryKey("pk", 27, 4).build()))
                .bind(CUSTOUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.CUSTDATA.IMPORT", Codecs.fixed(500)))
                .bind(ACCTOUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.IMPORT", Codecs.fixed(300)))
                .bind(XREFOUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.CARDXREF.IMPORT", Codecs.fixed(50)))
                .bind(TRNXOUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.IMPORT", Codecs.fixed(350)))
                .bind(CARDOUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.CARDDATA.IMPORT", Codecs.fixed(150)))
                .bind(ERROUT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.IMPORT.ERRORS", Codecs.fixed(132)))
                .build();
    }

    /**
     * A different number of records of each kind (2 customers, 1 account, 3 cross-references,
     * 2 transactions, 1 card, 2 of a kind the program does not know), so each printed count can
     * only be right if each is counted on its own. The customers have three different address
     * lines and two different phone numbers.
     */
    @Test
    void severalRecordsOfEachKind(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .clock(RUN_TIME)
                .initialState(State.of(
                        RecordsContent.of(EXPFILE, List.of(
                                customer(1, 100000001L, "ALICE", "SMITH"),
                                unknown(2, "Z"),
                                customer(3, 100000002L, "ROBERT", "JONES"),
                                account(4, 99999999901L),
                                xref(5, "4111222233334444", 100000001L, 99999999901L),
                                xref(6, "4111222233334445", 100000002L, 99999999901L),
                                xref(7, "4111222233334446", 100000002L, 99999999902L),
                                transaction(8, "TXN0000000000001", "250.00"),
                                transaction(9, "TXN0000000000002", "-19.99"),
                                card(10, "4111222233334444", 99999999901L),
                                unknown(11, "Q"))),
                        Absent.of(CUSTOUT),
                        Absent.of(ACCTOUT),
                        Absent.of(XREFOUT),
                        Absent.of(TRNXOUT),
                        Absent.of(CARDOUT),
                        Absent.of(ERROUT)))
                .observe(ObservationRequest.records(CUSTOUT))
                .observe(ObservationRequest.records(ACCTOUT))
                .observe(ObservationRequest.records(XREFOUT))
                .observe(ObservationRequest.records(TRNXOUT))
                .observe(ObservationRequest.records(CARDOUT))
                .observe(ObservationRequest.records(ERROUT))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBIMPORT", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();
        assertThat(cobol.get(RecordsContent.class, XREFOUT).records())
                .as("cross-references written by the COBOL").hasSize(3);
        assertThat(cobol.get(RecordsContent.class, ERROUT).records())
                .as("error records written by the COBOL").hasSize(2);

        Evidence job = JobProcess.of("CBIMPORT", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .records(CUSTOUT, ComparisonPolicy.recordsChanged())
                .records(ACCTOUT, ComparisonPolicy.recordsChanged())
                .records(XREFOUT, ComparisonPolicy.recordsChanged())
                .records(TRNXOUT, ComparisonPolicy.recordsChanged())
                .records(CARDOUT, ComparisonPolicy.recordsChanged())
                .records(ERROUT, ComparisonPolicy.recordsChanged())
                .evaluate()
                .assertPasses();
    }

    private static ExportRecordLayout exportRecord(int sequence, String type) {
        ExportRecordLayout rec = new ExportRecordLayout();
        rec.initializeWithFiller();
        rec.kindCode().set(type);
        rec.sequenceNumber().set(BigInteger.valueOf(sequence));
        return rec;
    }

    private static RecordsChanged.Record unknown(int sequence, String type) {
        return keyed(exportRecord(sequence, type));
    }

    private static RecordsChanged.Record customer(int sequence, long custId, String firstName,
            String lastName) {
        ExportRecordLayout rec = exportRecord(sequence, "C");
        var c = rec.customerData();
        c.customerNumber().set(BigInteger.valueOf(custId));
        c.firstName().set(firstName);
        c.middleName().set("Q");
        c.lastName().set(lastName);
        c.addressLines().get(0).addressLine().set("1 FIRST STREET");
        c.addressLines().get(1).addressLine().set("SUITE 2");
        c.addressLines().get(2).addressLine().set("THIRD LINE");
        c.stateCode().set("CA");
        c.countryCode().set("USA");
        c.zipCode().set("90001");
        c.phoneNumbers().get(0).phoneNumber().set("555-300-0001");
        c.phoneNumbers().get(1).phoneNumber().set("555-300-0002");
        c.socialSecurityNumber().set(BigInteger.valueOf(987654321));
        c.governmentIssuedId().set("DL" + custId);
        c.dateOfBirth().set("1990-03-20");
        c.eftAccountId().set("EFT0000002");
        c.primaryCardHolderIndicator().set("Y");
        c.ficoCreditScore().set(BigInteger.valueOf(680));
        return keyed(rec);
    }

    private static RecordsChanged.Record account(int sequence, long acctId) {
        ExportRecordLayout rec = exportRecord(sequence, "A");
        var a = rec.accountData();
        a.accountNumber().set(BigInteger.valueOf(acctId));
        a.activeStatus().set("Y");
        a.currentBalance().set(new BigDecimal("1000.00"));
        a.creditLimit().set(new BigDecimal("5000.00"));
        a.cashCreditLimit().set(new BigDecimal("1000.00"));
        a.openDate().set("2021-06-01");
        a.expirationDate().set("2026-06-01");
        a.reissueDate().set("2023-06-01");
        a.cycleCredit().set(new BigDecimal("200.00"));
        a.cycleDebit().set(new BigDecimal("-75.50"));
        a.zipCode().set("90001");
        a.disclosureGroup().set("STD");
        return keyed(rec);
    }

    private static RecordsChanged.Record xref(int sequence, String cardNum, long custId, long acctId) {
        ExportRecordLayout rec = exportRecord(sequence, "X");
        rec.cardCrossReferenceData().cardNumber().set(cardNum);
        rec.cardCrossReferenceData().customerNumber().set(BigInteger.valueOf(custId));
        rec.cardCrossReferenceData().accountNumber().set(BigInteger.valueOf(acctId));
        return keyed(rec);
    }

    private static RecordsChanged.Record transaction(int sequence, String id, String amount) {
        ExportRecordLayout rec = exportRecord(sequence, "T");
        var t = rec.transactionData();
        t.id().set(id);
        t.typeCode().set("CR");
        t.categoryCode().set(BigInteger.valueOf(5000));
        t.source().set("BRANCH");
        t.description().set("Payment received");
        t.amount().set(new BigDecimal(amount));
        t.merchantId().set(BigInteger.valueOf(100000001));
        t.merchantName().set("BRANCH PAYMENT");
        t.merchantCity().set("LOS ANGELES");
        t.merchantZip().set("90001");
        t.cardNumber().set("4111222233334444");
        t.originTimestamp().set("2024-01-15T08:30:00.000000");
        t.processingTimestamp().set("2024-01-15T08:30:01.000000");
        return keyed(rec);
    }

    private static RecordsChanged.Record card(int sequence, String cardNum, long acctId) {
        ExportRecordLayout rec = exportRecord(sequence, "D");
        var d = rec.cardData();
        d.cardNumber().set(cardNum);
        d.accountNumber().set(BigInteger.valueOf(acctId));
        d.verificationCode().set(BigInteger.valueOf(456));
        d.embossedName().set("ALICE SMITH");
        d.expirationDate().set("2026-06-01");
        d.activeStatus().set("Y");
        return keyed(rec);
    }

    /** The export file is keyed by the 4 bytes at offset 27 of each record. */
    private static RecordsChanged.Record keyed(ExportRecordLayout rec) {
        byte[] image = rec.getBytes();
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 27, 31), image);
    }
}
