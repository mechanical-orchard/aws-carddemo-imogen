package carddemo.jobs;

import com.mechanicalorchard.imogen.verify.sdk.api.Packet;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lets the replay tests use runs recorded on the mainframe.
 *
 * <p>The recordings were made on a mainframe where CardDemo's datasets carry the prefix
 * {@code MO}. The Java jobs use the names in AWS's job definitions, which carry the prefix
 * {@code AWS.M2}: the daily transaction file is {@code AWS.M2.CARDDEMO.DALYTRAN.PS} in the job and
 * the same name starting with {@code MO} in a recording. A recorded file is matched to a job's
 * dataset by name, so this is where one prefix is mapped to the other. Only the names change: each
 * name still points to the same recorded file.
 */
public final class RecordedRuns {

    /** The dataset prefix on the mainframe the runs were recorded on. */
    static final String RECORDED_PREFIX = "MO.";

    /** The dataset prefix in AWS's job definitions, which the Java jobs use. */
    static final String JOB_PREFIX = "AWS.M2.";

    private RecordedRuns() {}

    /** The same recorded run, with every dataset named as the Java jobs name it. */
    public static Packet withJobDatasetNames(Packet recorded) {
        return new Packet(
                recorded.runId(),
                recorded.startedAt(),
                recorded.parameters(),
                renamed(recorded.inputFiles()),
                renamed(recorded.outputFiles()),
                recorded.tableDumps(),
                recorded.databaseSnapshots(),
                recorded.returnCode(),
                renamed(recorded.expectedFiles()),
                renamed(recorded.failedFiles()),
                recorded.parameterObservation());
    }

    private static Map<String, URI> renamed(Map<String, URI> files) {
        Map<String, URI> result = new LinkedHashMap<>();
        files.forEach((name, location) -> result.put(jobName(name), location));
        return result;
    }

    private static List<Packet.DeclaredFile> renamed(List<Packet.DeclaredFile> files) {
        return files.stream()
                .map(file -> new Packet.DeclaredFile(jobName(file.name()), file.fileType()))
                .toList();
    }

    static String jobName(String recordedName) {
        return recordedName.startsWith(RECORDED_PREFIX)
                ? JOB_PREFIX + recordedName.substring(RECORDED_PREFIX.length())
                : recordedName;
    }
}
