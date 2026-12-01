package carddemo.jobs;

import carddemo.CarddemoApplication;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleMask;
import com.mechanicalorchard.imogen.verify.sdk.java.JvmSubprocessExecutor;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Runs a whole job the way it is launched for real: the application in its own process, with
 * the job selected by name. Used by the tests that compare a whole job with the original COBOL.
 */
public final class JobProcess {

    /** A notice the Java process itself may print on start-up; not part of the job's output. */
    public static final ConsoleMask JAVA_STARTUP_NOTICE = ConsoleMask.of("Picked up [^\n]*\n?");

    private JobProcess() {}

    /** The original COBOL program {@code programName}, compiled for the tests, run in {@code workDir}. */
    public static MocobcBatchExecutor cobolProgram(String programName, Path workDir) throws IOException {
        return new MocobcBatchExecutor(
                MobuildBundle.load(Path.of("src/test/cobol/mobuild/build")).executable(programName),
                workDir);
    }

    /**
     * The job {@code jobName}, reading and writing its datasets in {@code workDir}. Framework
     * log lines and the start-up banner are switched off so that the console holds only what
     * the job's programs print.
     */
    public static JvmSubprocessExecutor of(String jobName, Path workDir) {
        String location = workDir.toUri().toString();
        return new JvmSubprocessExecutor(
                workDir,
                CarddemoApplication.class.getName(),
                Map.of(
                        "SPRING_BATCH_JOB_NAME", jobName,
                        "MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", location,
                        "MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", location,
                        "MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", location,
                        "LOGGING_LEVEL_ROOT", "OFF",
                        "SPRING_MAIN_BANNER_MODE", "off"));
    }
}
