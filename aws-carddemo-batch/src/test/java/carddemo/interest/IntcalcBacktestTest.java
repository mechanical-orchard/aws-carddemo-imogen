package carddemo.interest;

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
import com.mechanicalorchard.imogen.verify.sdk.api.MaskRange;
import com.mechanicalorchard.imogen.verify.sdk.api.Packet;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JvmSubprocessExecutor;
import com.mechanicalorchard.imogen.verify.sdk.junit.Backtest;
import com.mechanicalorchard.imogen.verify.sdk.runtime.RuntimeRecordAttribution;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

/**
 * Replays a run of the INTCALC job that was recorded on the mainframe.
 *
 * <p>A recorded run holds the job's input files as they were before the run and its output files
 * as the mainframe wrote them. The test gives the Java job the recorded inputs, launches the whole
 * job in a process of its own, as it would be launched in production, and compares the files it
 * writes with the recorded ones.
 *
 * <p>The job reads the category balances, the card cross-reference and the interest rates, updates
 * the accounts and writes the interest transactions. The accounts and the interest transactions
 * are compared record by record.
 *
 * <p>Three parts of an interest transaction are left out of the comparison, each for the reason
 * given where it is named below: its two timestamps, and the run date at the start of its id.
 * Every other byte is compared.
 *
 * <p>The recorded files are kept in cloud storage and are read with the credentials of the machine
 * that runs the test. The test runs when the command line names a recorded run to replay, and is
 * skipped otherwise.
 */
public class IntcalcBacktestTest {

    private static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);
    private static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
    private static final NameRef<VsamFile> DISCGRP = NameRef.of("DISCGRP", VsamFile.class);
    private static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
    private static final NameRef<FlatFile> TRANSACT = NameRef.of("TRANSACT", FlatFile.class);

    /**
     * The recorded files and the datasets of the job they stand for: one entry for each file of a
     * recorded run, with the dataset as the job defines it. The job definition also names a path
     * to the card cross-reference by account. The program never opens it, so a recorded run does
     * not hold it and it has no entry here.
     */
    private static DataResourceBindings externalBindings() {
        return DataResourceBindings.builder()
                .bind(TCATBALF, Disposition.INPUT, InterestJob.CATEGORY_BALANCES_DATASET)
                .bind(XREFFILE, Disposition.INPUT, InterestJob.CARD_CROSS_REFERENCE_DATASET)
                .bind(DISCGRP, Disposition.INPUT, InterestJob.DISCLOSURE_GROUPS_DATASET)
                .bind(ACCTFILE, Disposition.IO, InterestJob.ACCOUNTS_DATASET)
                .bind(TRANSACT, Disposition.OUTPUT, InterestJob.INTEREST_TRANSACTIONS_DATASET)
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
                .observe(ObservationRequest.recordEnds(ACCTFILE))
                .observe(ObservationRequest.recordEnds(TRANSACT));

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
                        "SPRING_BATCH_JOB_NAME", "INTCALC",
                        "MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", workDirUri,
                        "MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", workDirUri,
                        "MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", workDirUri))
                .running(plan)
                .execute();

        // The two timestamps of an interest transaction: offsets 278 and 304, 26 characters each.
        // The program takes them from the clock as it writes each record, to the hundredth of a
        // second, so the recorded values are the moments the mainframe wrote each record.
        MaskRange tranOrigTsMask = MaskRange.of(278, 26);
        MaskRange tranProcTsMask = MaskRange.of(304, 26);

        // The first ten characters of a transaction id are the run date the job is launched with.
        // The recorded run was launched with 2022063000, and the test launches the job with the
        // date in its definition, 2022071800. The six-digit sequence that follows the date is
        // compared.
        MaskRange tranIdParmDateMask = MaskRange.of(0, 10);

        var attributor = RuntimeRecordAttribution.forPlan(plan, tmp);

        Equivalence.initialState(base)
                .of(reference, candidate)
                .records(ACCTFILE, attributor, ComparisonPolicy.recordsChanged())
                // The interest transactions.
                .records(TRANSACT, attributor,
                        ComparisonPolicy.recordsChanged(
                                tranIdParmDateMask, tranOrigTsMask, tranProcTsMask))
                .evaluate()
                .assertPasses();
    }
}
