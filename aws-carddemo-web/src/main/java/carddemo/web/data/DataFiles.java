package carddemo.web.data;

import com.mechanicalorchard.data.representations.common.DataRepresentationException;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Where the record files are: the directory named by {@code carddemo.data.dir} ({@code target/data}
 * when nothing is given). A file is opened for one request at a time and closed again, so the
 * files can be replaced while the application runs. Only one request at a time changes the files.
 */
@Component
public class DataFiles {

    private final Path directory;
    private final ReentrantLock exclusion = new ReentrantLock(true);
    private final ThreadLocal<UnitOfWork> current = new ThreadLocal<>();

    public DataFiles(@Value("${carddemo.data.dir:target/data}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath();
    }

    /** The directory holding the record files. */
    public Path directory() {
        return directory;
    }

    /**
     * Runs file requests as one unit of work: from its start to its end no other request reads or
     * changes any record file; a request that comes meanwhile waits. This makes "read for update,
     * compare, rewrite" safe, for one record or across files, and keeps other requests from seeing
     * half of the work, or work that is rolled back. The repositories are used inside as anywhere
     * else. A unit of work started inside another one is part of it.
     *
     * <p>When the work ends with an exception, its changes are rolled back first.
     */
    public <T> T unitOfWork(Function<UnitOfWork, T> work) {
        UnitOfWork outer = current.get();
        if (outer != null) {
            return work.apply(outer);
        }
        exclusion.lock();
        UnitOfWork unit = new UnitOfWork(this);
        current.set(unit);
        try {
            return work.apply(unit);
        } catch (RuntimeException e) {
            unit.rollback();
            throw e;
        } finally {
            current.remove();
            exclusion.unlock();
        }
    }

    /**
     * Runs one read. It waits for a unit of work that another request is running, so it never
     * sees half of that work, nor a change that is rolled back afterwards. Inside the thread's own
     * unit of work it runs at once.
     */
    <T> T reading(Supplier<T> read) {
        exclusion.lock();
        try {
            return read.get();
        } finally {
            exclusion.unlock();
        }
    }

    /** The unit of work of this thread, or null when none is running. */
    UnitOfWork current() {
        return current.get();
    }

    Path path(Dataset dataset) {
        return directory.resolve(dataset.fileName());
    }

    /** Opens a record file for reading, or for reading and writing; null when the file is not there. */
    VsamSqliteFile open(Dataset dataset, boolean forUpdate) throws DataRepresentationException {
        Path path = path(dataset);
        if (!Files.isRegularFile(path)) {
            return null;
        }
        VsamSqliteFile file = new VsamSqliteFile(path.toString());
        try {
            if (forUpdate) {
                file.openIO(dataset.name());
            } else {
                file.open(dataset.name());
            }
            return file;
        } catch (DataRepresentationException | RuntimeException e) {
            file.close();
            throw e;
        }
    }
}
