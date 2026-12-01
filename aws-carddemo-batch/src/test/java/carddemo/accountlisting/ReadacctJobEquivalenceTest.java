package carddemo.accountlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.AccountLayout;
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
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import java.math.BigDecimal;
import java.math.BigInteger;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The whole READACCT job, launched as it is for real, compared with the original COBOL program
 * (CBACT01C) on the same account file: exit code, printed output and the three files the job
 * writes. The job's first step only deletes old outputs, so what the job leaves behind must be
 * what the program writes.
 */
@Tag("mobuild")
class ReadacctJobEquivalenceTest {

    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<FlatFile> OUTFILE = NameRef.of("OUTFILE", FlatFile.class);
    private static final NameRef<FlatFile> ARRYFILE = NameRef.of("ARRYFILE", FlatFile.class);
    private static final NameRef<FlatFile> VBRCFILE = NameRef.of("VBRCFILE", FlatFile.class);

    /**
     * The datasets as READACCT.jcl names them. The names are written out here, not taken from
     * the job's own definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(ACCTFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS",
                                VsamClusterDefinition.builder("ACCTIDX").primaryKey("pk", 0, 11).build()))
                .bind(OUTFILE, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.PSCOMP", Codecs.fixed(107)))
                .bind(ARRYFILE, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.ARRYPS", Codecs.fixed(110)))
                .bind(VBRCFILE, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.VBPS", Codecs.variable(80)))
                .build();
    }

    /**
     * Three accounts. The second has a cycle debit that is not zero: for it the program leaves
     * the output debit field as the previous account left it, so the order of records matters.
     */
    @Test
    void severalAccounts(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .initialState(State.of(
                        RecordsContent.of(ACCTFILE, List.of(
                                account(1L, "1000.00", "5000.00", "150.00", "0.00", "2023-06-15", "GROUP1"),
                                account(2L, "-250.75", "7500.00", "0.00", "75.25", "2024-11-30", "GROUP2"),
                                account(3L, "0.00", "100.00", "20.00", "0.00", "2022-01-01", "DEFAULT"))),
                        Absent.of(OUTFILE),
                        Absent.of(ARRYFILE),
                        Absent.of(VBRCFILE)))
                .observe(ObservationRequest.records(OUTFILE))
                .observe(ObservationRequest.records(ARRYFILE))
                .observe(ObservationRequest.records(VBRCFILE))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBACT01C", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();

        Evidence job = JobProcess.of("READACCT", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .records(OUTFILE, ComparisonPolicy.recordsChanged())
                .records(ARRYFILE, ComparisonPolicy.recordsChanged())
                .records(VBRCFILE, ComparisonPolicy.recordsChanged())
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .evaluate()
                .assertPasses();
    }

    private static RecordsChanged.Record account(long acctId, String balance, String creditLimit,
            String cycleCredit, String cycleDebit, String reissueDate, String groupId) {
        AccountLayout acct = new AccountLayout();
        acct.accountNumber().set(BigInteger.valueOf(acctId));
        acct.activeStatus().set("Y");
        acct.currentBalance().set(new BigDecimal(balance));
        acct.creditLimit().set(new BigDecimal(creditLimit));
        acct.cashCreditLimit().set(new BigDecimal("2000.00"));
        acct.openDate().set("2020-01-01");
        acct.expirationDate().set("2025-12-31");
        acct.reissueDate().set(reissueDate);
        acct.cycleCredit().set(new BigDecimal(cycleCredit));
        acct.cycleDebit().set(new BigDecimal(cycleDebit));
        acct.zipCode().set("12345");
        acct.disclosureGroup().set(groupId);
        byte[] image = acct.getBytes();
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 11), image);
    }
}
