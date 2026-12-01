package carddemo.posting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamOutputMode;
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
import com.mechanicalorchard.imogen.verify.sdk.api.MaskRange;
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
 * The whole POSTTRAN job, launched as it is for real, compared with the original COBOL program
 * (CBTRN02C) on the same day of transactions: exit code, printed output, the posted
 * transactions, the rejects, and the updated account and category-balance files. The job has
 * one step, so what the job leaves behind must be what the program writes.
 */
@Tag("mobuild")
class PosttranJobEquivalenceTest {

    private static final NameRef<FlatFile> DALYTRAN = NameRef.of("DALYTRAN", FlatFile.class);
    private static final NameRef<VsamFile> TRANFILE = NameRef.of("TRANFILE", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<FlatFile> DALYREJS = NameRef.of("DALYREJS", FlatFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);

    // The 22 unused bytes at the end of a category-balance record. The program never sets them,
    // so a newly written record carries whatever the record area held before.
    private static final MaskRange TCATBAL_UNUSED = MaskRange.of(28, 22);

    private static final Instant RUN_TIME = Instant.parse("2024-01-15T00:00:00Z");

    /**
     * The datasets as POSTTRAN.jcl names them. The names are written out here, not taken from
     * the job's own definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(DALYTRAN, Disposition.INPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.DALYTRAN.PS", Codecs.fixed(350)))
                .bind(TRANFILE, Disposition.OUTPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS",
                                VsamClusterDefinition.builder("TRANFILEIDX").primaryKey("pk", 0, 16).build())
                                .withOutputMode(VsamOutputMode.KEYED))
                .bind(XREFFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS",
                                VsamClusterDefinition.builder("XREFIDX").primaryKey("pk", 0, 16).build()))
                .bind(DALYREJS, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.DALYREJS(+1)", Codecs.fixed(430)))
                .bind(ACCTFILE, Disposition.IO,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS",
                                VsamClusterDefinition.builder("ACCTIDX").primaryKey("pk", 0, 11).build()))
                .bind(TCATBALF, Disposition.IO,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.TCATBALF.VSAM.KSDS",
                                VsamClusterDefinition.builder("TCATBALIDX").primaryKey("pk", 0, 17).build()))
                .build();
    }

    private static final String CARD_1 = "4000000000000001";
    private static final String CARD_2 = "4000000000000002";
    private static final String CARD_3 = "4000000000000003";
    private static final String CARD_4 = "4000000000000004";
    private static final String CARD_NO_ACCOUNT = "4000000000000008";
    private static final String CARD_UNKNOWN = "4000000000000009";

    /**
     * A day with every outcome: transactions that post (to a category that already has a balance,
     * to a new category, a negative amount, one that lands exactly on the credit limit, one dated
     * on the account's expiry date) and transactions that are rejected for each of the four
     * reasons. One rejection depends on an earlier transaction of the same day having been
     * posted, and one on the sign of the account's cycle debit.
     */
    @Test
    void aDayWithPostedAndRejectedTransactions(@TempDir Path tmp) throws Exception {
        List<byte[]> day = List.of(
                // Account 1: posts; adds to the existing balance of category CR/1.
                transaction("0000000000000001", CARD_1, "CR", 1, "100.00", "2024-01-10"),
                // Account 1: posts; negative amount, creates the balance of category DB/2.
                transaction("0000000000000002", CARD_1, "DB", 2, "-40.00", "2024-01-10"),
                // Account 2: 300.00 already used of a 500.00 limit; 200.00 lands exactly on it and posts.
                transaction("0000000000000003", CARD_2, "CR", 1, "200.00", "2024-01-10"),
                // Account 2: now at its limit, so one more cent is rejected (over limit).
                transaction("0000000000000004", CARD_2, "CR", 1, "0.01", "2024-01-10"),
                // Account 3 expires 2024-01-10: a transaction of that day posts.
                transaction("0000000000000005", CARD_3, "CR", 1, "10.00", "2024-01-10"),
                // Account 3: a transaction of the next day is rejected (after expiry).
                transaction("0000000000000006", CARD_3, "CR", 1, "10.00", "2024-01-11"),
                // A card that is not in the cross-reference file is rejected.
                transaction("0000000000000007", CARD_UNKNOWN, "CR", 1, "5.00", "2024-01-10"),
                // A card whose account is not in the account file is rejected.
                transaction("0000000000000008", CARD_NO_ACCOUNT, "CR", 1, "5.00", "2024-01-10"),
                // Account 4: cycle credit 100.00 and cycle debit -150.00 against a 300.00 limit.
                // The check is credit minus debit plus amount: 350.00, over the limit, rejected.
                transaction("0000000000000009", CARD_4, "CR", 1, "100.00", "2024-01-10"));

        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .clock(RUN_TIME)
                .initialState(State.of(
                        RecordsContent.inOrder(DALYTRAN, day),
                        Absent.of(TRANFILE),
                        RecordsContent.of(XREFFILE, List.of(
                                xref(CARD_1, 1L), xref(CARD_2, 2L), xref(CARD_3, 3L), xref(CARD_4, 4L),
                                xref(CARD_NO_ACCOUNT, 99L))),
                        Absent.of(DALYREJS),
                        RecordsContent.of(ACCTFILE, List.of(
                                account(1L, "5000.00", "100.00", "0.00", "2025-12-31"),
                                account(2L, "500.00", "300.00", "0.00", "2025-12-31"),
                                account(3L, "5000.00", "0.00", "0.00", "2024-01-10"),
                                account(4L, "300.00", "100.00", "-150.00", "2025-12-31"))),
                        RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "CR", 1, "50.00")))))
                .observe(ObservationRequest.records(TRANFILE))
                .observe(ObservationRequest.records(DALYREJS))
                .observe(ObservationRequest.records(ACCTFILE))
                .observe(ObservationRequest.records(TCATBALF))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBTRN02C", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code (4: some transactions were rejected); stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isEqualTo(4);
        assertThat(cobol.get(RecordsContent.class, TRANFILE).records()).as("posted by the COBOL").hasSize(4);
        assertThat(cobol.get(RecordsContent.class, DALYREJS).records()).as("rejected by the COBOL").hasSize(5);

        Evidence job = JobProcess.of("POSTTRAN", tmp.resolve("job")).running(plan).execute();

        // The original ends with return code 4 when it rejects transactions. The job treats 4
        // as a normal end, and the launched process must still exit with 4, since that is the
        // code a scheduler reads.
        assertThat(job.get(Exited.class).code())
                .as("job process exit code; stdout: %s; stderr: %s",
                        job.get(Console.class).stdoutText(), job.get(Console.class).stderrText())
                .isEqualTo(4);

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .records(TRANFILE, ComparisonPolicy.recordsChanged())
                .records(DALYREJS, ComparisonPolicy.recordsChanged())
                .records(ACCTFILE, ComparisonPolicy.recordsChanged())
                .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_UNUSED))
                .evaluate()
                .assertPasses();
    }

    private static byte[] transaction(String id, String cardNum, String typeCd, int catCd,
            String amount, String date) {
        TransactionLayout t = new TransactionLayout();
        t.id().set(id);
        t.typeCode().set(typeCd);
        t.categoryCode().set(BigInteger.valueOf(catCd));
        t.source().set("ONLINE");
        t.description().set("TEST TRANSACTION");
        t.amount().set(new BigDecimal(amount));
        t.merchantId().set(BigInteger.valueOf(100000001L));
        t.merchantName().set("TEST MERCHANT");
        t.merchantCity().set("NEW YORK");
        t.merchantZip().set("10001");
        t.cardNumber().set(cardNum);
        t.originTimestamp().set(date + "-00.00.00.000000");
        t.processingTimestamp().set(date + "-00.00.00.000000");
        return t.getBytes();
    }

    private static RecordsChanged.Record xref(String cardNum, long acctId) {
        CardCrossReferenceLayout x = new CardCrossReferenceLayout();
        x.cardNumber().set(cardNum);
        x.customerNumber().set(BigInteger.valueOf(100L + acctId));
        x.accountNumber().set(BigInteger.valueOf(acctId));
        return keyed(x.getBytes(), 16);
    }

    private static RecordsChanged.Record account(long acctId, String creditLimit, String cycleCredit,
            String cycleDebit, String expiryDate) {
        AccountLayout a = new AccountLayout();
        a.accountNumber().set(BigInteger.valueOf(acctId));
        a.activeStatus().set("Y");
        a.currentBalance().set(new BigDecimal("1000.00"));
        a.creditLimit().set(new BigDecimal(creditLimit));
        a.cashCreditLimit().set(new BigDecimal("2000.00"));
        a.openDate().set("2020-01-01");
        a.expirationDate().set(expiryDate);
        a.reissueDate().set("2023-06-15");
        a.cycleCredit().set(new BigDecimal(cycleCredit));
        a.cycleDebit().set(new BigDecimal(cycleDebit));
        a.zipCode().set("10001");
        a.disclosureGroup().set("GRP001");
        return keyed(a.getBytes(), 11);
    }

    private static RecordsChanged.Record categoryBalance(long acctId, String typeCd, int catCd,
            String balance) {
        CategoryBalanceLayout b = new CategoryBalanceLayout();
        b.key().accountNumber().set(BigInteger.valueOf(acctId));
        b.key().typeCode().set(typeCd);
        b.key().categoryCode().set(BigInteger.valueOf(catCd));
        b.amount().set(new BigDecimal(balance));
        return keyed(b.getBytes(), 17);
    }

    private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
    }
}
