package carddemo.web.reportrequest;

import carddemo.web.SystemSettings;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * The queue of submitted jobs, to which the report form writes the lines of the job it submits.
 * In the original this is a queue named {@code JOBS}; here it is a file. Each line is appended
 * without the spaces that pad it to its length and with a line feed after it. The first line
 * written creates the file. Nothing here reads the file or changes a line it holds.
 */
@Component
class SubmittedJobs {

    /** The original's response code for a queue that has no room for the line. */
    private static final int NO_SPACE = 18;

    /** The original's response code for a queue that is not there to be written to. */
    private static final int NOT_OPEN = 19;

    private final Path file;
    private final ReentrantLock oneWriterAtATime = new ReentrantLock(true);

    SubmittedJobs(SystemSettings settings) {
        this.file = settings.submittedJobsFile();
    }

    /**
     * How one write to the queue ended, in the original's codes.
     *
     * @param responseCode zero when the line was written
     * @param reasonCode a second code that narrows the response; a write to this queue sets none
     */
    record WriteResult(int responseCode, int reasonCode) {

        boolean isWritten() {
            return responseCode == 0;
        }
    }

    /**
     * Runs the writes of one request with the queue to itself: a request that writes at the same
     * time waits, so the lines of two jobs submitted at the same moment do not mix.
     */
    <T> T withoutOtherWriters(Supplier<T> writes) {
        oneWriterAtATime.lock();
        try {
            return writes.get();
        } finally {
            oneWriterAtATime.unlock();
        }
    }

    /**
     * Appends one line to the queue and never throws. A line is in the queue whole or not at
     * all: nothing stays of a line the file had no room for. The lines written before it stay
     * as they are.
     *
     * <ul>
     *   <li>The file cannot be created or opened: the response is "not open".
     *   <li>The file is open but the line cannot be written: the response is "no space".
     * </ul>
     */
    WriteResult append(String line) {
        ByteBuffer bytes = ByteBuffer.wrap((line.stripTrailing() + "\n").getBytes(StandardCharsets.ISO_8859_1));
        try (FileChannel queue = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.APPEND)) {
            long end = queue.size();
            try {
                while (bytes.hasRemaining()) {
                    queue.write(bytes);
                }
            } catch (IOException noRoom) {
                removePartialLine(queue, end);
                return new WriteResult(NO_SPACE, 0);
            }
            return new WriteResult(0, 0);
        } catch (IOException notOpen) {
            return new WriteResult(NOT_OPEN, 0);
        }
    }

    /** Removes the part of a line that was written before the write of the rest failed. */
    private static void removePartialLine(FileChannel queue, long end) {
        try {
            queue.truncate(end);
        } catch (IOException e) {
            // The file cannot be changed at all, so it stays as it is.
        }
    }
}
