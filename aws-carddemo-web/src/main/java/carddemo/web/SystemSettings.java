package carddemo.web;

import carddemo.web.data.DataFiles;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Settings that stand for the mainframe system the original runs in: the two system names the
 * sign-on screen shows, and the file that takes the place of its job queue.
 */
@Component
public class SystemSettings {

    private final String applicationId;
    private final String systemId;
    private final Path submittedJobsFile;

    public SystemSettings(@Value("${carddemo.system.applid:CARDDEMO}") String applicationId,
            @Value("${carddemo.system.sysid:CICS}") String systemId,
            @Value("${carddemo.jobs.queue-file:}") String submittedJobsFile, DataFiles files) {
        this.applicationId = applicationId;
        this.systemId = systemId;
        this.submittedJobsFile = submittedJobsFile.isBlank()
                ? files.directory().resolve("JOBS.queue") : Path.of(submittedJobsFile).toAbsolutePath();
    }

    /** The application name the sign-on screen shows as AppID ({@code carddemo.system.applid}). */
    public String applicationId() {
        return applicationId;
    }

    /** The system name the sign-on screen shows as SysID ({@code carddemo.system.sysid}). */
    public String systemId() {
        return systemId;
    }

    /**
     * The file the Transaction Reports screen appends each job line it submits to ({@code
     * carddemo.jobs.queue-file}). It takes the place of the original's job queue.
     */
    public Path submittedJobsFile() {
        return submittedJobsFile;
    }
}
