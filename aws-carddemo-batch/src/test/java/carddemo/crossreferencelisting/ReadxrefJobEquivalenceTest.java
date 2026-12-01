package carddemo.crossreferencelisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.CardCrossReferenceLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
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
 * The whole READXREF job, launched as it is for real, compared with the original COBOL program
 * (CBACT03C) on the same cross-reference file. The job has one step, so its exit code and
 * printed output must be the program's.
 */
@Tag("mobuild")
class ReadxrefJobEquivalenceTest {

    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);

    /**
     * The cross-reference file as READXREF.jcl names it. The name is written out here, not taken
     * from the job's own definition, so the job reading any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(XREFFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS",
                                VsamClusterDefinition.builder("XREFIDX").primaryKey("pk", 0, 16).build()))
                .build();
    }

    @Test
    void severalCrossReferences(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .initialState(State.of(RecordsContent.of(XREFFILE, List.of(
                        xref("4000001234560001", 101L, 11L),
                        xref("4000001234560002", 102L, 22L),
                        xref("4000001234560003", 103L, 33L)))))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBACT03C", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();

        Evidence job = JobProcess.of("READXREF", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .evaluate()
                .assertPasses();
    }

    private static RecordsChanged.Record xref(String cardNum, long custId, long acctId) {
        CardCrossReferenceLayout xref = new CardCrossReferenceLayout();
        xref.cardNumber().set(cardNum);
        xref.customerNumber().set(BigInteger.valueOf(custId));
        xref.accountNumber().set(BigInteger.valueOf(acctId));
        byte[] image = xref.getBytes();
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image);
    }
}
