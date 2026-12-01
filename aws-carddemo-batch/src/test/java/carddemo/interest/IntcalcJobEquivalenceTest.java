package carddemo.interest;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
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
 * The whole INTCALC job, launched as it is for real, compared with the original COBOL program
 * (CBACT04C) on the same files: exit code, printed output, the interest transactions written
 * and the updated account file. The job has one step, so what the job leaves behind must be
 * what the program writes.
 *
 * <p>The COBOL is given the run date that INTCALC.jcl passes to the program
 * ({@code PARM='2022071800'}). The job is launched without one and must supply the same date
 * itself.
 */
@Tag("mobuild")
class IntcalcJobEquivalenceTest {

    private static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<VsamFile> DISCGRP = NameRef.of("DISCGRP", VsamFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<FlatFile> TRANSACT = NameRef.of("TRANSACT", FlatFile.class);

    private static final String JCL_PARM = "2022071800";
    private static final Instant RUN_TIME = Instant.parse("2022-07-18T00:00:00Z");

    /**
     * The datasets as INTCALC.jcl names them. The names are written out here, not taken from the
     * job's own definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(TCATBALF, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.TCATBALF.VSAM.KSDS",
                                VsamClusterDefinition.builder("TCATBALIDX").primaryKey("pk", 0, 17).build()))
                .bind(XREFFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS",
                                VsamClusterDefinition.builder("XREFIDX")
                                        .primaryKey("pk", 0, 16)
                                        .alternateKey("AWS.M2.CARDDEMO.CARDXREF.VSAM.AIX.PATH", 25, 11, true)
                                        .build()))
                .bind(DISCGRP, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.DISCGRP.VSAM.KSDS",
                                VsamClusterDefinition.builder("DISCGRPIDX").primaryKey("pk", 0, 16).build()))
                .bind(ACCTFILE, Disposition.IO,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS",
                                VsamClusterDefinition.builder("ACCTIDX").primaryKey("pk", 0, 11).build()))
                .bind(TRANSACT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.SYSTRAN(+1)", Codecs.fixed(350)))
                .build();
    }

    /**
     * Three accounts with five category balances between them:
     *
     * <ul>
     *   <li>account 1 (group GOLD): 100.00 at 12.35% gives 1.0291..., which is cut to 1.02, not
     *       rounded to 1.03; and a category whose rate is zero, which writes no transaction;
     *   <li>account 2 (group SILVER, which has no rates of its own): falls back to the DEFAULT
     *       group's rates for both of its categories;
     *   <li>account 3 (group GOLD): the last account in the file.
     * </ul>
     *
     * Each account starts with a cycle credit and a cycle debit that are not zero. The original
     * adds an account's interest to its balance, and clears both cycle amounts, only when the
     * next account begins, so it updates accounts 1 and 2 and leaves account 3 as it was. The Java
     * updates account 3 as well, since requirement INTCALC-E2 was changed: account 3 is left out of
     * the comparison and checked against the figures written here.
     */
    @Test
    void severalAccountsAndCategories(@TempDir Path tmp) throws Exception {
        State files = State.of(
                RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "01", 1, "100.00"),
                        categoryBalance(1L, "02", 2, "500.00"),
                        categoryBalance(2L, "01", 1, "1000.00"),
                        categoryBalance(2L, "02", 2, "250.55"),
                        categoryBalance(3L, "01", 1, "77.77"))),
                RecordsContent.of(XREFFILE, List.of(
                        xref("4000000000000001", 1L), xref("4000000000000002", 2L),
                        xref("4000000000000003", 3L))),
                RecordsContent.of(DISCGRP, List.of(
                        rate("GOLD", "01", 1, "12.35"),
                        rate("GOLD", "02", 2, "0.00"),
                        rate("DEFAULT", "01", 1, "18.00"),
                        rate("DEFAULT", "02", 2, "24.00"))),
                RecordsContent.of(ACCTFILE, List.of(
                        account(1L, "GOLD", "1000.00"),
                        account(2L, "SILVER", "2500.50"),
                        account(3L, "GOLD", "-75.25"))),
                Absent.of(TRANSACT));

        ExecutionPlan cobolPlan = ExecutionPlan.builder()
                .bindings(bindings())
                .jclExecParm(JCL_PARM)
                .clock(RUN_TIME)
                .initialState(files)
                .observe(ObservationRequest.records(ACCTFILE))
                .observe(ObservationRequest.records(TRANSACT))
                .build();
        Evidence cobol = JobProcess.cobolProgram("CBACT04C", tmp.resolve("cobol")).running(cobolPlan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();
        assertThat(cobol.get(RecordsContent.class, TRANSACT).records())
                .as("interest transactions written by the COBOL").hasSize(4);

        ExecutionPlan jobPlan = ExecutionPlan.builder()
                .bindings(bindings())
                .clock(RUN_TIME)
                .initialState(files)
                .observe(ObservationRequest.records(ACCTFILE))
                .observe(ObservationRequest.records(TRANSACT))
                .build();
        Evidence job = JobProcess.of("INTCALC", tmp.resolve("job")).running(jobPlan).execute();

        Equivalence.initialState(files)
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .records(TRANSACT, ComparisonPolicy.recordsChanged())
                .evaluate()
                .assertPasses();
        AccountFileComparison.sameExceptAccount(
                3L,
                bytesOf(cobol.get(RecordsContent.class, ACCTFILE)),
                bytesOf(job.get(RecordsContent.class, ACCTFILE)));

        // 77.77 at 12.35% is 0.80, added to -75.25; both cycle amounts are cleared.
        assertThat(job.get(RecordsContent.class, ACCTFILE).records())
                .as(Cbact04cRules.E2)
                .extracting(record -> InterestRun.Account.of(record.bytes()))
                .contains(InterestRun.Account.active(3, "-74.45", "0.00", "0.00"));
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

    private static RecordsChanged.Record xref(String cardNum, long acctId) {
        CardCrossReferenceLayout x = new CardCrossReferenceLayout();
        x.cardNumber().set(cardNum);
        x.customerNumber().set(BigInteger.valueOf(100L + acctId));
        x.accountNumber().set(BigInteger.valueOf(acctId));
        return keyed(x.getBytes(), 16);
    }

    private static RecordsChanged.Record rate(String groupId, String typeCd, int catCd, String percent) {
        DisclosureGroupLayout d = new DisclosureGroupLayout();
        d.key().disclosureGroup().set(groupId);
        d.key().typeCode().set(typeCd);
        d.key().categoryCode().set(BigInteger.valueOf(catCd));
        d.interestRate().set(new BigDecimal(percent));
        return keyed(d.getBytes(), 16);
    }

    private static RecordsChanged.Record account(long acctId, String groupId, String balance) {
        AccountLayout a = new AccountLayout();
        a.accountNumber().set(BigInteger.valueOf(acctId));
        a.activeStatus().set("Y");
        a.currentBalance().set(new BigDecimal(balance));
        a.creditLimit().set(new BigDecimal("5000.00"));
        a.cashCreditLimit().set(new BigDecimal("1000.00"));
        a.openDate().set("2020-01-01");
        a.expirationDate().set("2025-01-01");
        a.reissueDate().set("2023-01-01");
        a.cycleCredit().set(new BigDecimal("10.00"));
        a.cycleDebit().set(new BigDecimal("-5.00"));
        a.zipCode().set("12345");
        a.disclosureGroup().set(groupId);
        return keyed(a.getBytes(), 11);
    }

    private static List<byte[]> bytesOf(RecordsContent file) {
        return file.records().stream().map(RecordsChanged.Record::bytes).toList();
    }

    private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
    }
}
