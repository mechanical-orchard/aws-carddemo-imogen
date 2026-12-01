package carddemo.statements;

import carddemo.CarddemoApplication;
import carddemo.jobs.RecordedRuns;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import com.mechanicalorchard.imogen.storage.gcs.GcsStorage;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.Packet;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JvmSubprocessExecutor;
import com.mechanicalorchard.imogen.verify.sdk.junit.Backtest;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

/**
 * Replays runs of the CREASTMT job that were recorded on the mainframe.
 *
 * <p>A recorded run holds the job's input files as they were before the run and its output files
 * as the mainframe wrote them. The test gives the Java job the recorded inputs, launches the whole
 * job in a process of its own, as it would be launched in production, and compares the files it
 * writes with the recorded ones.
 *
 * <p>The job reads the transactions, the card cross-reference, the accounts and the customers, and
 * writes the statements twice: as text and as HTML. Both statement files are compared byte for
 * byte. Nothing is left out of the comparison, because the statement program takes no value from
 * the clock.
 *
 * <p>The recorded files are kept in cloud storage and are read with the credentials of the machine
 * that runs the test. The test runs when the command line names a recorded run to replay, and is
 * skipped otherwise.
 */
public class CreastmtBacktestTest {

    // The names by which the job's steps know each recorded file.
    private static final NameRef<VsamFile> SORTIN   = NameRef.of("SORTIN",   VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<VsamFile> CUSTFILE  = NameRef.of("CUSTFILE",  VsamFile.class);
    private static final NameRef<FlatFile> STMTFILE = NameRef.of("STMTFILE", FlatFile.class);
    private static final NameRef<FlatFile> HTMLFILE = NameRef.of("HTMLFILE", FlatFile.class);

    /**
     * The recorded files and the datasets of the job they stand for: one entry for each file of a
     * recorded run, with the dataset as the job defines it.
     */
    private static DataResourceBindings externalBindings() {
        return DataResourceBindings.builder()
                .bind(SORTIN,   Disposition.INPUT,  StatementsJob.TRANSACTIONS_DATASET)
                .bind(XREFFILE, Disposition.INPUT,  StatementsJob.CARD_CROSS_REFERENCE_DATASET)
                .bind(ACCTFILE, Disposition.INPUT,  StatementsJob.ACCOUNTS_DATASET)
                .bind(CUSTFILE,  Disposition.INPUT,  StatementsJob.CUSTOMERS_DATASET)
                .bind(STMTFILE, Disposition.OUTPUT, StatementsJob.TEXT_STATEMENTS_DATASET)
                .bind(HTMLFILE, Disposition.OUTPUT, StatementsJob.HTML_STATEMENTS_DATASET)
                .build();
    }

    @Backtest
    void reproducesTheCapturedRun(Packet recorded, @TempDir Path tmp) throws Exception {
        // The run was recorded on a mainframe where the datasets carry the prefix MO. The job
        // uses AWS's names (prefix AWS.M2), so the recorded names are mapped to the job's here.
        Packet packet = RecordedRuns.withJobDatasetNames(recorded);
        var packetStorage = Transfer.over(new GcsStorage());

        var authored = ExecutionPlan.builder()
                .bindings(externalBindings())
                .observe(ObservationRequest.bytes(STMTFILE))
                .observe(ObservationRequest.bytes(HTMLFILE));

        State base = packet.base(authored, packetStorage);
        Evidence reference = packet.reference(authored, packetStorage);

        Path workDir = tmp.resolve("candidate");
        // The job keeps its files, its archive and its copies of the input under one working
        // folder.
        String workDirUri = workDir.toUri().toString();

        ExecutionPlan plan = authored
                .initialState(base)
                .parameters(packet.parameters())
                .clock(packet.startedAt())
                .build();

        Evidence candidate = new JvmSubprocessExecutor(
                workDir,
                CarddemoApplication.class.getName(),
                Map.of(
                        "SPRING_BATCH_JOB_NAME", "CREASTMT",
                        "MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", workDirUri,
                        "MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", workDirUri,
                        "MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", workDirUri))
                .running(plan)
                .execute();

        Equivalence.initialState(base)
                .of(reference, candidate)
                // The statements as text.
                .bytes(STMTFILE, ComparisonPolicy.byteStrict())
                // The statements as HTML.
                .bytes(HTMLFILE, ComparisonPolicy.byteStrict())
                .evaluate()
                .assertPasses();
    }
}
