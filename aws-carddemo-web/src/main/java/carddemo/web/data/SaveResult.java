package carddemo.web.data;

/**
 * How the save of an edited record ended ({@link RecordFile#save}).
 *
 * @param outcome what happened
 * @param file the file request that decided it: the read for {@code COULD_NOT_READ}, the write that
 *     followed it for {@code DONE} and {@code WRITE_FAILED}; null when no request was made
 * @param record the record as it is in the file now when it was read (for {@code CHANGED}: what
 *     someone else made of it), otherwise null
 */
public record SaveResult<R>(Outcome outcome, FileResult file, R record) {

    /** What a save can end in. */
    public enum Outcome {
        /** The record was rewritten. */
        DONE,
        /** The page carried no fetched record, or what it carried was not ours. Nothing was read. */
        NOTHING_FETCHED,
        /** The key on the page is not the key that was fetched. Nothing was read. */
        KEY_DIFFERS,
        /** The record could not be read for update; {@code file} tells why (gone, file error). */
        COULD_NOT_READ,
        /** The record is no longer what the page showed: changed by someone else. Nothing was written. */
        CHANGED,
        /** The record was read and unchanged, but the rewrite failed; {@code file} tells why. */
        WRITE_FAILED
    }
}
