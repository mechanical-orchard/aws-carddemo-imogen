package carddemo.posting;

import carddemo.CarddemoApplication;
import carddemo.jobs.RecordedRuns;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.storage.gcs.GcsStorage;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.MaskRange;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.Packet;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JvmSubprocessExecutor;
import com.mechanicalorchard.imogen.verify.sdk.junit.Backtest;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import com.mechanicalorchard.imogen.verify.sdk.runtime.RuntimeRecordAttribution;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

/**
 * Replays runs of the POSTTRAN job that were recorded on the mainframe.
 *
 * <p>A recorded run holds the job's input files as they were before the run and its output files
 * as the mainframe wrote them. The test gives the Java job the recorded inputs, launches the whole
 * job in a process of its own, as it would be launched in production, and compares the files it
 * writes with the recorded ones.
 *
 * <p>The job reads the day's transactions and the card cross-reference. It writes the posted
 * transactions, updates the accounts and the category balances, and writes the transactions it
 * cannot post to the rejects file. The posted transactions, the accounts and the category balances
 * are compared record by record, and the rejects file byte for byte.
 *
 * <p>Two parts of a record are left out of the comparison, each for the reason given where it is
 * named below: the processing timestamp of a posted transaction, and the unused bytes at the end
 * of a new category-balance record. Every other byte is compared.
 *
 * <p>The recorded files are kept in cloud storage and are read with the credentials of the machine
 * that runs the test. The test runs when the command line names a recorded run to replay, and is
 * skipped otherwise.
 */
public class PosttranBacktestTest {

    private static final NameRef<FlatFile> DALYTRAN = NameRef.of("DALYTRAN", FlatFile.class);
    private static final NameRef<VsamFile> TRANFILE = NameRef.of("TRANFILE", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<FlatFile> DALYREJS = NameRef.of("DALYREJS", FlatFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);

    /**
     * The recorded files and the datasets of the job they stand for: one entry for each file of a
     * recorded run, with the dataset as the job defines it.
     */
    private static DataResourceBindings externalBindings() {
        return DataResourceBindings.builder()
                .bind(DALYTRAN, Disposition.INPUT, PostingJob.DAILY_TRANSACTIONS_DATASET)
                .bind(TRANFILE, Disposition.IO, PostingJob.POSTED_TRANSACTIONS_DATASET)
                .bind(XREFFILE, Disposition.INPUT, PostingJob.CARD_CROSS_REFERENCE_DATASET)
                .bind(DALYREJS, Disposition.OUTPUT, PostingJob.REJECTS_DATASET)
                .bind(ACCTFILE, Disposition.IO, PostingJob.ACCOUNTS_DATASET)
                .bind(TCATBALF, Disposition.IO, PostingJob.CATEGORY_BALANCES_DATASET)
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
                .observe(ObservationRequest.recordEnds(TRANFILE))
                .observe(ObservationRequest.bytes(DALYREJS))
                .observe(ObservationRequest.recordEnds(ACCTFILE))
                .observe(ObservationRequest.recordEnds(TCATBALF));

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
                        "SPRING_BATCH_JOB_NAME", "POSTTRAN",
                        "MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", workDirUri,
                        "MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", workDirUri,
                        "MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", workDirUri))
                .running(plan)
                .execute();

        // The processing timestamp of a posted transaction: offset 304, length 26. The program
        // takes it from the clock as it writes each record, to the hundredth of a second, so the
        // recorded value is the moment the mainframe wrote that record.
        MaskRange tranProcTsMask = MaskRange.of(304, 26);
        // The unused bytes at the end of a category-balance record: offset 28, length 22. The
        // program never sets them, so a new record carries whatever its record area held before.
        MaskRange tcatbalFillerMask = MaskRange.of(28, 22);

        var attributor = RuntimeRecordAttribution.forPlan(plan, tmp);

        Equivalence.initialState(base)
                .of(reference, candidate)
                .records(ACCTFILE, attributor, ComparisonPolicy.recordsChanged())
                .records(TRANFILE, attributor, ComparisonPolicy.recordsChanged(tranProcTsMask))
                .records(TCATBALF, attributor, ComparisonPolicy.recordsChanged(tcatbalFillerMask))
                // The rejects file, byte for byte.
                .bytes(DALYREJS, ComparisonPolicy.byteStrict())
                .evaluate()
                .assertPasses();
    }
}
