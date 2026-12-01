package carddemo.web.data;

import com.mechanicalorchard.data.representations.common.DataRepresentationException;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.SequencedSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The file requests of one key press that belong together. While a unit of work runs, no other
 * request changes any file, so what is read for update is still what is in the file when it is
 * rewritten. Started with {@link DataFiles#unitOfWork}.
 *
 * <p>The changes made in the unit stay unless {@link #rollback()} is called or the work ends
 * with an exception.
 */
public final class UnitOfWork {

    private static final Logger log = LoggerFactory.getLogger(UnitOfWork.class);

    private record Undo(Dataset file, byte[] key, byte[] before) {}

    private final DataFiles files;
    private final Deque<Undo> journal = new ArrayDeque<>();
    /** The keys read for update and not released, per file, in the order they were read. */
    private final Map<Dataset, SequencedSet<String>> readForUpdate = new EnumMap<>(Dataset.class);

    UnitOfWork(DataFiles files) {
        this.files = files;
    }

    /**
     * Undoes every write, rewrite and delete made in this unit of work so far, most recent first,
     * and releases what was read for update.
     */
    public void rollback() {
        while (!journal.isEmpty()) {
            Undo undo = journal.pop();
            try (VsamSqliteFile file = files.open(undo.file(), true)) {
                if (file == null) {
                    continue;
                }
                boolean exists = file.readAt(undo.key()) != null;
                if (undo.before() == null) {
                    if (exists) {
                        file.delete(undo.key());
                    }
                } else if (exists) {
                    file.rewrite(undo.before());
                } else {
                    file.write(undo.before());
                }
            } catch (DataRepresentationException | RuntimeException e) {
                log.error("A change to {} could not be rolled back", undo.file(), e);
            }
        }
        readForUpdate.clear();
    }

    /** Notes that a record was read for update, so that it may be rewritten or deleted. */
    void holds(Dataset file, byte[] key) {
        SequencedSet<String> held = readForUpdate.computeIfAbsent(file, f -> new LinkedHashSet<>());
        String name = HexFormat.of().formatHex(key);
        held.remove(name);
        held.add(name);
    }

    /** True when the record was read for update in this unit and not rewritten or deleted since; releases it. */
    boolean releases(Dataset file, byte[] key) {
        SequencedSet<String> held = readForUpdate.get(file);
        return held != null && held.remove(HexFormat.of().formatHex(key));
    }

    /**
     * The key of the record of the file that was read for update last in this unit and not
     * rewritten or deleted since, and releases it; null when the unit holds no record of the file.
     */
    byte[] releasesLast(Dataset file) {
        SequencedSet<String> held = readForUpdate.get(file);
        return held == null || held.isEmpty() ? null : HexFormat.of().parseHex(held.removeLast());
    }

    /** Notes a change for {@link #rollback()}: the record before the change, or null when it did not exist. */
    void changed(Dataset file, byte[] key, byte[] before) {
        journal.push(new Undo(file, key, before));
    }
}
