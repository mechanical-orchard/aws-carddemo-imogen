package carddemo.cardlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.CardLayout;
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
 * The whole READCARD job, launched as it is for real, compared with the original COBOL program
 * (CBACT02C) on the same card file. The job has one step, so its exit code and printed output
 * must be the program's.
 */
@Tag("mobuild")
class ReadcardJobEquivalenceTest {

    private static final NameRef<VsamFile> CARDFILE = NameRef.of("CARDFILE", VsamFile.class);

    /**
     * The card file as READCARD.jcl names it. The name is written out here, not taken from the
     * job's own definition, so the job reading any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(CARDFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS",
                                VsamClusterDefinition.builder("CARDIDX").primaryKey("pk", 0, 16).build()))
                .build();
    }

    @Test
    void severalCards(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .initialState(State.of(RecordsContent.of(CARDFILE, List.of(
                        card("4000001234560001", 11L, 123L, "JOHN Q PUBLIC", "2027-12-31", "Y"),
                        card("4000001234560002", 22L, 7L, "MARY MAJOR", "2025-01-31", "N"),
                        card("4000001234560003", 33L, 999L, "ALEX DOE", "2030-06-30", "Y")))))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBACT02C", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();

        Evidence job = JobProcess.of("READCARD", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .evaluate()
                .assertPasses();
    }

    private static RecordsChanged.Record card(String cardNum, long acctId, long cvv, String name,
            String expiry, String active) {
        CardLayout card = new CardLayout();
        card.cardNumber().set(cardNum);
        card.accountNumber().set(BigInteger.valueOf(acctId));
        card.verificationCode().set(BigInteger.valueOf(cvv));
        card.embossedName().set(name);
        card.expirationDate().set(expiry);
        card.activeStatus().set(active);
        byte[] image = card.getBytes();
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image);
    }
}
