package carddemo.web.data;

import carddemo.web.records.RecordCodec;
import com.mechanicalorchard.data.representations.common.DataRepresentationException;
import com.mechanicalorchard.data.representations.common.DuplicateKeyException;
import com.mechanicalorchard.data.representations.common.RecordNotFoundException;
import com.mechanicalorchard.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One file of fixed-length records kept in key order, with the requests the screens make on it.
 * Each request returns how it ended ({@link FileResult}); none throws, also when the file is
 * missing or damaged, so a screen can give every outcome its own message.
 *
 * <p>A key is given as text: shorter text is padded with spaces to the key length, and {@link
 * RecordCodec#neverFilled} and {@link RecordCodec#highestKey} are the keys before the first and
 * after the last record.
 *
 * <p>Changing a record that was read is done inside {@link DataFiles#unitOfWork}: {@link
 * #readForUpdate}, compare, {@link #rewrite} or {@link #delete()}, with nothing able to come in
 * between. {@link #save} does exactly that for the record a page edits.
 *
 * @param <R> the record class of the file
 */
public abstract class RecordFile<R> {

    private static final Logger log = LoggerFactory.getLogger(RecordFile.class);

    private interface Request<T> {
        T on(VsamSqliteFile file) throws DataRepresentationException;
    }

    private final DataFiles files;
    private final Dataset dataset;
    private final Function<byte[], R> decode;
    private final Function<R, byte[]> encode;

    protected RecordFile(DataFiles files, Dataset dataset, Function<byte[], R> decode, Function<R, byte[]> encode) {
        this.files = files;
        this.dataset = dataset;
        this.decode = decode;
        this.encode = encode;
    }

    /** Reads the record with the key, or returns "not found". */
    public ReadResult<R> read(String key) {
        return readAt("READ", key(key), false);
    }

    /**
     * Reads the record with the key in order to change it, or returns "not found". Inside a unit
     * of work the record is then held for one {@link #rewrite} or one {@link #delete()}; outside
     * one nothing can be held, and a rewrite or such a delete that follows returns "request not
     * allowed". A read that does not find the record, or fails, holds no record.
     */
    public ReadResult<R> readForUpdate(String key) {
        return readAt("READ", key(key), true);
    }

    /** Adds a new record, or returns "duplicate record" when the key exists. */
    public FileResult write(R record) {
        byte[] bytes = encode.apply(record);
        return change("WRITE", (unit, file) -> {
            file.write(bytes);
            unit.changed(dataset, keyOf(bytes), null);
            return FileResult.normal("WRITE", dataset);
        });
    }

    /**
     * Replaces a record that was read for update in the running unit of work. Answers "request
     * not allowed" when it was not read for update (or its key was changed since), and "not
     * found" when it is gone.
     */
    public FileResult rewrite(R record) {
        byte[] bytes = encode.apply(record);
        byte[] key = keyOf(bytes);
        return change("REWRITE", (unit, file) -> {
            if (!unit.releases(dataset, key)) {
                return FileResult.of("REWRITE", dataset, 16, FileResult.NOT_READ_FOR_UPDATE);
            }
            byte[] before = file.readAt(key);
            file.rewrite(bytes);
            unit.changed(dataset, key, before);
            return FileResult.normal("REWRITE", dataset);
        });
    }

    /** Deletes the record with the key, or returns "not found". */
    public FileResult delete(String key) {
        return deleteAt(key(key));
    }

    /**
     * Deletes the record the running unit of work read for update on this file, the last one when
     * it read several, and holds it no longer. Answers "request not allowed" with reason code 31
     * when the unit holds no record of this file (none was read for update, the read did not find
     * it, or it was rewritten or deleted since), and always outside a unit of work. That is
     * decided before the file is looked at, so it is the answer also when the file is not there.
     * "Not found" is left for a record that was held and is gone.
     */
    public FileResult delete() {
        return files.unitOfWork(unit -> {
            byte[] held = unit.releasesLast(dataset);
            return held == null ? FileResult.of("DELETE", dataset, 16, FileResult.DELETE_NOT_READ_FOR_UPDATE)
                    : deleteAt(held);
        });
    }

    private FileResult deleteAt(byte[] key) {
        return change("DELETE", (unit, file) -> {
            unit.releases(dataset, key);
            byte[] before = file.readAt(key);
            file.delete(key);
            unit.changed(dataset, key, before);
            return FileResult.normal("DELETE", dataset);
        });
    }

    /**
     * Starts reading in key order at the first record whose key is equal to or greater than
     * {@code key}, in the order of the original's file (lower-case letters, upper-case letters,
     * digits). The browse must be closed; {@link Browse#start()} tells how the start ended.
     */
    public Browse<R> browse(String key) {
        return files.reading(() -> {
            try {
                VsamSqliteFile file = files.open(dataset, false);
                return file == null ? new Browse<>(files, dataset, notOpen("STARTBR"))
                        : new Browse<>(files, dataset, file, decode, key(key));
            } catch (DataRepresentationException | RuntimeException e) {
                return new Browse<>(files, dataset, failed("STARTBR", e));
            }
        });
    }

    /** What a page keeps of a record it shows for editing: the key and the record as it is now. */
    public FetchedRecord fetched(R record) {
        byte[] bytes = encode.apply(record);
        return new FetchedRecord(new String(keyOf(bytes), StandardCharsets.ISO_8859_1), new String(bytes, StandardCharsets.ISO_8859_1));
    }

    /** The record as the page showed it. */
    public R decoded(FetchedRecord fetched) {
        return decode.apply(fetched.image().getBytes(StandardCharsets.ISO_8859_1));
    }

    /**
     * Saves the record a page edits, as one unit of work: the record is read for update, compared
     * with what the page showed, changed and rewritten. Nothing is written when the page carried
     * no fetched record, when the key on the page is not the key that was fetched, when the record
     * cannot be read, or when it is no longer what the page showed.
     *
     * @param fetched what the page kept when it showed the record; null when the page carried nothing
     * @param keyOnPage the key the page came back with (the key field as the user left it, or the
     *     fetched key itself where the page protects that field)
     * @param unchanged whether the record as shown (first argument) and the record as it is now
     *     (second) are the same in the fields the screen compares
     * @param change makes the record to rewrite from the record as it is now
     */
    public SaveResult<R> save(FetchedRecord fetched, String keyOnPage, BiPredicate<R, R> unchanged, UnaryOperator<R> change) {
        if (fetched == null) {
            return new SaveResult<>(SaveResult.Outcome.NOTHING_FETCHED, null, null);
        }
        if (!Arrays.equals(key(keyOnPage), key(fetched.key()))) {
            return new SaveResult<>(SaveResult.Outcome.KEY_DIFFERS, null, null);
        }
        return files.unitOfWork(unit -> {
            ReadResult<R> now = readForUpdate(fetched.key());
            if (!now.found()) {
                return new SaveResult<>(SaveResult.Outcome.COULD_NOT_READ, now.result(), null);
            }
            if (!unchanged.test(decoded(fetched), now.record())) {
                return new SaveResult<>(SaveResult.Outcome.CHANGED, now.result(), now.record());
            }
            FileResult written = rewrite(change.apply(now.record()));
            return new SaveResult<>(written.isNormal() ? SaveResult.Outcome.DONE : SaveResult.Outcome.WRITE_FAILED,
                    written, now.record());
        });
    }

    /**
     * Reads a record by a second key: the {@code length} characters at {@code offset} of the
     * record. Several records may share such a key: the first of them in the order of the file's
     * own key (the one a {@link Browse} reads in) is read, with "duplicate key" when there are
     * more; "not found" when there is none.
     */
    protected ReadResult<R> readByAlternateKey(int offset, int length, String alternateKey) {
        byte[] wanted = RecordCodec.text(alternateKey, length).getBytes(StandardCharsets.ISO_8859_1);
        return read("READ", file -> {
            byte[] first = null;
            boolean more = false;
            file.startBegin();
            for (byte[] r = file.read(ReadDirection.NEXT); r != null; r = file.read(ReadDirection.NEXT)) {
                if (Arrays.equals(r, offset, offset + length, wanted, 0, length)) {
                    more = first != null;
                    first = first == null || KeySequence.compare(keyOf(r), keyOf(first)) < 0 ? r : first;
                }
            }
            if (first == null) {
                return new ReadResult<>(FileResult.of("READ", dataset, 13, FileResult.NOT_FOUND), null);
            }
            return new ReadResult<>(more ? FileResult.of("READ", dataset, 15, FileResult.DUPLICATE_KEY)
                    : FileResult.normal("READ", dataset), decode.apply(first));
        });
    }

    private ReadResult<R> readAt(String request, byte[] key, boolean forUpdate) {
        return read(request, file -> {
            byte[] record = file.readAt(key);
            if (record == null) {
                return new ReadResult<>(FileResult.of(request, dataset, 13, FileResult.NOT_FOUND), null);
            }
            UnitOfWork unit = files.current();
            if (forUpdate && unit != null) {
                unit.holds(dataset, key);
            }
            return new ReadResult<>(FileResult.normal(request, dataset), decode.apply(record));
        });
    }

    private byte[] key(String key) {
        return RecordCodec.text(key, dataset.keyLength()).getBytes(StandardCharsets.ISO_8859_1);
    }

    private byte[] keyOf(byte[] record) {
        return Arrays.copyOf(record, dataset.keyLength());
    }

    private FileResult notOpen(String request) {
        return FileResult.of(request, dataset, 19, 60);
    }

    /** Every read waits for a unit of work another request is running. */
    private ReadResult<R> read(String request, Request<ReadResult<R>> read) {
        return files.reading(() -> {
            try (VsamSqliteFile file = files.open(dataset, false)) {
                return file == null ? new ReadResult<>(notOpen(request), null) : read.on(file);
            } catch (DataRepresentationException | RuntimeException e) {
                return new ReadResult<>(failed(request, e), null);
            }
        });
    }

    private interface Change {
        FileResult on(UnitOfWork unit, VsamSqliteFile file) throws DataRepresentationException;
    }

    /** Every change is part of a unit of work: the one that is running, or one of its own. */
    private FileResult change(String request, Change change) {
        return files.unitOfWork(unit -> {
            try (VsamSqliteFile file = files.open(dataset, true)) {
                return file == null ? notOpen(request) : change.on(unit, file);
            } catch (DuplicateKeyException e) {
                return FileResult.of(request, dataset, 14, FileResult.DUPLICATE_RECORD);
            } catch (RecordNotFoundException e) {
                return FileResult.of(request, dataset, 13, FileResult.NOT_FOUND);
            } catch (DataRepresentationException | RuntimeException e) {
                return failed(request, e);
            }
        });
    }

    private FileResult failed(String request, Exception e) {
        FileResult result = FileResult.failed(request, dataset, e);
        log.warn("{} on {} failed: RESP {} RESP2 {}", request, dataset, result.answerCode(), result.reasonCode(), e);
        return result;
    }
}
