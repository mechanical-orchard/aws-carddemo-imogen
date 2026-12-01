package carddemo.web.data;

import com.mechanicalorchard.data.representations.common.DataRepresentationException;
import com.mechanicalorchard.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads one of the record files record by record in key order, forward or backward, from a start
 * key. Obtained from {@link RecordFile#browse(String)} and closed when the request is done with it:
 *
 * <pre>
 * try (Browse&lt;UserRecord&gt; browse = users.browse(startKey)) {
 *     if (browse.start().isNormal()) {
 *         Page&lt;UserRecord&gt; page = browse.pageForward(10, user -&gt; true);
 *     }
 * }
 * </pre>
 *
 * <p>The order is that of the original's files ({@link KeySequence}): a space, then lower-case
 * letters, then upper-case letters, then digits. So a file holding the keys {@code 12345678},
 * {@code ADMIN001} and {@code user0001} is read forward as {@code user0001}, {@code ADMIN001},
 * {@code 12345678}, and "equal to or greater" and "the record before" below are meant in that
 * order.
 *
 * <p>The rules are those of the original's file system, because the screens' lists and messages
 * depend on them and are compared with the original:
 *
 * <ul>
 *   <li>The browse starts at the first record whose key is equal to or greater than the start key.
 *       When there is none the start returns "not found", unless the start key is the highest
 *       possible key, which places the browse after the last record.
 *   <li>Reading in the other direction than the previous read returns the same record once more.
 *   <li>Reading backward directly after a start on a key that no record has returns "not found".
 *   <li>Reading forward directly after a start from the highest possible key returns "not found",
 *       not "end of file", on an empty file too, every time; the browse stays
 *       where the start put it.
 *   <li>A start that returned "not found" started no browse, and a read on it returns "request
 *       not allowed". When the start failed because the file could not be read, each read
 *       repeats the start's answer.
 * </ul>
 *
 * <p>A file of which only a part cannot be read fails where the browse reaches that part: the
 * reads return the records up to it, and the read that reaches it returns how reading it failed,
 * every time. A start whose first record would lie in the unreadable part fails in
 * that way itself, and so does every start when no record can be read.
 *
 * <p>The start notes the keys the file holds at that moment, and every read fetches its record
 * by key: a record changed since the start is read as it is now, one deleted since is passed
 * over, and one added since is not read by this browse. Each read waits for a unit of work
 * another request is running; a page ({@link #pageForward}, {@link #pageBackward}) is read as a
 * whole, with no unit of work in between.
 */
public final class Browse<R> implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(Browse.class);

    private final DataFiles files;
    private final Dataset dataset;
    private final VsamSqliteFile file;
    private final Function<byte[], R> decode;
    private final byte[] startKey;
    private final boolean startAtEnd;
    private FileResult start;
    /**
     * The keys of the file in key order, as they were when the browse started. A null marks
     * a part of the file that could not be read then, whose keys are not known.
     */
    private List<byte[]> keys = List.of();
    /** How reading the keys failed, when a part of the file could not be read. */
    private FileResult unreadable;
    /** Where in {@code keys} the next read forward reads, and where the next read backward does. */
    private int ahead;
    private int behind;
    /**
     * True until a read has moved the browse from where the start put it. Until then a read
     * backward asks for the start key itself, and a read forward after a start from the highest
     * possible key finds nothing.
     */
    private boolean atStart = true;

    Browse(DataFiles files, Dataset dataset, VsamSqliteFile file, Function<byte[], R> decode, byte[] startKey) {
        this.files = files;
        this.dataset = dataset;
        this.file = file;
        this.decode = decode;
        this.startKey = startKey;
        this.startAtEnd = isHighestPossibleKey(startKey);
        this.start = FileResult.normal("STARTBR", dataset);
        this.keys = keysInSequence();
        this.ahead = startAtEnd ? keys.size() : firstAtOrAfter(startKey);
        this.behind = ahead - 1;
        if (keys.isEmpty() && unreadable != null) {
            this.start = unreadable;
        } else if (!startAtEnd && ahead == keys.size()) {
            this.start = FileResult.of("STARTBR", dataset, 13, FileResult.NOT_FOUND);
        } else if (!startAtEnd && keys.get(ahead) == null) {
            this.start = unreadable;
        }
    }

    /** A browse that could not be started, with the answer the start gave. */
    Browse(DataFiles files, Dataset dataset, FileResult start) {
        this.files = files;
        this.dataset = dataset;
        this.file = null;
        this.decode = null;
        this.startKey = new byte[0];
        this.startAtEnd = false;
        this.start = start;
    }

    private static boolean isHighestPossibleKey(byte[] key) {
        for (byte b : key) {
            if (b != (byte) 0xFF) {
                return false;
            }
        }
        return true;
    }

    /**
     * How the start of the browse ended: normally; "not found" when no record has a key equal to
     * or greater than the start key; "not open" or an input error when the file, or the part of it
     * where the browse would begin, cannot be read.
     */
    public FileResult start() {
        return start;
    }

    /** The file's answer to the start of the browse. */
    public FileStatus status() {
        return start.status();
    }

    /**
     * The next record in ascending key order, or "end of file" after the last one. Directly after
     * a start from the highest possible key the answer is "not found".
     */
    public ReadResult<R> next() {
        if (!start.isNormal()) {
            return new ReadResult<>(withoutBrowse("READNEXT", FileResult.READ_FORWARD_WITHOUT_BROWSE), null);
        }
        return files.reading(this::readNext);
    }

    private ReadResult<R> readNext() {
        try {
            if (atStart && startAtEnd) {
                return new ReadResult<>(FileResult.of("READNEXT", dataset, 13, FileResult.NOT_FOUND), null);
            }
            atStart = false;
            for (int at = ahead; at < keys.size(); at++) {
                if (keys.get(at) == null) {
                    return new ReadResult<>(unreadable("READNEXT"), null);
                }
                byte[] record = file.readAt(keys.get(at));
                if (record != null) {
                    return read("READNEXT", record, at + 1, at);
                }
            }
            return endOfFile("READNEXT", keys.size(), keys.size() - 1);
        } catch (DataRepresentationException | RuntimeException e) {
            return new ReadResult<>(failed("READNEXT", e), null);
        }
    }

    /**
     * The next record in descending key order, or "end of file" before the first one. Directly
     * after a start on a key that no record has, the answer is "not found".
     */
    public ReadResult<R> previous() {
        if (!start.isNormal()) {
            return new ReadResult<>(withoutBrowse("READPREV", FileResult.READ_BACKWARD_WITHOUT_BROWSE), null);
        }
        return files.reading(this::readPrevious);
    }

    /**
     * The answer to a read on a browse that did not start: "request not allowed" with the read's
     * own reason code after a start that found no record, the answer of the start otherwise.
     */
    private FileResult withoutBrowse(String request, int reasonCode) {
        if (start.status() == FileStatus.NOT_FOUND) {
            return FileResult.of(request, dataset, 16, reasonCode);
        }
        return FileResult.of(request, dataset, start.answerCode(), start.reasonCode());
    }

    private ReadResult<R> readPrevious() {
        try {
            if (atStart && !startAtEnd) {
                byte[] exact = file.readAt(startKey);
                if (exact == null) {
                    return new ReadResult<>(FileResult.of("READPREV", dataset, 13, FileResult.NOT_FOUND), null);
                }
                atStart = false;
                return read("READPREV", exact, ahead, ahead - 1);
            }
            atStart = false;
            for (int at = behind; at >= 0; at--) {
                if (keys.get(at) == null) {
                    return new ReadResult<>(unreadable("READPREV"), null);
                }
                byte[] record = file.readAt(keys.get(at));
                if (record != null) {
                    return read("READPREV", record, at, at - 1);
                }
            }
            return endOfFile("READPREV", 0, -1);
        } catch (DataRepresentationException | RuntimeException e) {
            return new ReadResult<>(failed("READPREV", e), null);
        }
    }

    /**
     * Reads one page forward: records are read until {@code size} of them pass {@code keep} or the
     * file ends; after a full page one more record is read to learn whether anything follows
     * ({@link Page#beyond()}, not filtered).
     */
    public Page<R> pageForward(int size, Predicate<R> keep) {
        return page(size, keep, true);
    }

    /**
     * Reads one page backward, in the same way as {@link #pageForward}; the rows of the page are
     * returned in ascending key order.
     */
    public Page<R> pageBackward(int size, Predicate<R> keep) {
        return page(size, keep, false);
    }

    private Page<R> page(int size, Predicate<R> keep, boolean forward) {
        return files.reading(() -> readPage(size, keep, forward));
    }

    private Page<R> readPage(int size, Predicate<R> keep, boolean forward) {
        List<R> rows = new ArrayList<>();
        FileResult end = FileResult.normal(forward ? "READNEXT" : "READPREV", dataset);
        R beyond = null;
        while (rows.size() < size) {
            ReadResult<R> read = forward ? next() : previous();
            if (!read.found()) {
                end = read.result();
                break;
            }
            if (keep.test(read.record())) {
                rows.add(read.record());
            }
        }
        if (end.isNormal()) {
            ReadResult<R> ahead = forward ? next() : previous();
            beyond = ahead.record();
            if (!ahead.found() && ahead.status() != FileStatus.END_OF_FILE) {
                end = ahead.result();
            }
        }
        if (!forward) {
            Collections.reverse(rows);
        }
        return new Page<>(List.copyOf(rows), end, beyond);
    }

    /** A record was read: the next read forward and the next read backward read at the given places. */
    private ReadResult<R> read(String request, byte[] record, int nextAhead, int nextBehind) {
        ahead = nextAhead;
        behind = nextBehind;
        return new ReadResult<>(FileResult.normal(request, dataset), decode.apply(record));
    }

    /** The read went past an end of the file; reading the other way returns the record at that end. */
    private ReadResult<R> endOfFile(String request, int nextAhead, int nextBehind) {
        ahead = nextAhead;
        behind = nextBehind;
        return new ReadResult<>(FileResult.of(request, dataset, 20, FileResult.END_OF_FILE), null);
    }

    /**
     * The keys of the file in key order. When the file cannot be read to its end, the keys
     * before the unreadable part are read from the beginning and those after it from the end,
     * and the part is marked where it lies in the file: after the last key read from the
     * beginning and before the first key read from the end.
     */
    private List<byte[]> keysInSequence() {
        List<byte[]> fromBeginning = new ArrayList<>();
        Exception failure = readKeys(ReadDirection.NEXT, fromBeginning, null);
        if (failure == null) {
            fromBeginning.sort(KeySequence::compare);
            return fromBeginning;
        }
        unreadable = FileResult.failed("STARTBR", dataset, failure);
        log.warn("{} cannot be read to its end: RESP {} RESP2 {}", dataset, unreadable.answerCode(), unreadable.reasonCode(), failure);
        byte[] lastBefore = fromBeginning.isEmpty() ? null : fromBeginning.getLast();
        List<byte[]> fromEnd = new ArrayList<>();
        readKeys(ReadDirection.PREVIOUS, fromEnd, lastBefore);
        byte[] firstBehind = fromEnd.isEmpty() ? null : fromEnd.getLast();
        List<byte[]> all = new ArrayList<>(fromBeginning);
        all.addAll(fromEnd);
        all.sort(KeySequence::compare);
        if (lastBefore != null) {
            markUnreadable(all, all.indexOf(lastBefore) + 1);
        }
        if (firstBehind != null) {
            markUnreadable(all, all.indexOf(firstBehind));
        }
        return all;
    }

    /**
     * Reads the keys from one end of the file in the order the record store keeps them, up to
     * {@code bound} when one is given, and returns what made the reading fail, or null when
     * nothing did.
     */
    private Exception readKeys(ReadDirection direction, List<byte[]> into, byte[] bound) {
        try {
            if (direction == ReadDirection.NEXT) {
                file.startBegin();
            } else {
                file.startEnd();
            }
            for (byte[] record = file.read(direction); record != null; record = file.read(direction)) {
                byte[] key = Arrays.copyOf(record, dataset.keyLength());
                if (bound != null && Arrays.compareUnsigned(key, bound) <= 0) {
                    return null;
                }
                into.add(key);
            }
            return null;
        } catch (DataRepresentationException | RuntimeException e) {
            return e;
        }
    }

    /** Marks the place {@code at} of the keys as unreadable, once. */
    private static void markUnreadable(List<byte[]> keys, int at) {
        boolean marked = at > 0 && keys.get(at - 1) == null || at < keys.size() && keys.get(at) == null;
        if (!marked) {
            keys.add(at, null);
        }
    }

    /**
     * The place of the first key equal to or greater than {@code key}, or of the unreadable part
     * that may hold it; the number of places when there is none.
     */
    private int firstAtOrAfter(byte[] key) {
        for (int at = 0; at < keys.size(); at++) {
            int order = keys.get(at) == null ? -1 : KeySequence.compare(keys.get(at), key);
            if (order == 0) {
                return at;
            }
            if (order > 0) {
                return at > 0 && keys.get(at - 1) == null ? at - 1 : at;
            }
        }
        return !keys.isEmpty() && keys.getLast() == null ? keys.size() - 1 : keys.size();
    }

    /** The answer of a read that reaches a part of the file that cannot be read. */
    private FileResult unreadable(String request) {
        return FileResult.of(request, dataset, unreadable.answerCode(), unreadable.reasonCode());
    }

    private FileResult failed(String request, Exception e) {
        FileResult result = FileResult.failed(request, dataset, e);
        log.warn("{} on {} failed: RESP {} RESP2 {}", request, dataset, result.answerCode(), result.reasonCode(), e);
        return result;
    }

    /** Ends the browse and releases the file. */
    @Override
    public void close() {
        if (file != null) {
            file.close();
        }
    }
}
