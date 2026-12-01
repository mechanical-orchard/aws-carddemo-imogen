package carddemo.web.data;

/**
 * What the file's answer to a request means. The answers the screens tell apart are here, under
 * the names the original's file system gives them; any other answer is {@link #OTHER}, and
 * {@link FileResult} holds its numbers.
 */
public enum FileStatus {
    /** The request did what it was asked. */
    NORMAL(0),
    /** No record has the key. */
    NOT_FOUND(13),
    /** A record with the key already exists. */
    DUPLICATE_RECORD(14),
    /** The record was read by a key that is not the file's own, and more records share that key. */
    DUPLICATE_KEY(15),
    /**
     * The request is not allowed now, for example a rewrite of a record that was not read for
     * update, or a read on a browse that did not start.
     */
    INVALID_REQUEST(16),
    /** The file could not be read or written. */
    IO_ERROR(17),
    /** The file is not there to be opened. */
    NOT_OPEN(19),
    /** A browse ran past the last record, or before the first. */
    END_OF_FILE(20),
    /** An answer none of the above names; the result's two numbers tell which. */
    OTHER(-1);

    private final int answer;

    FileStatus(int answer) {
        this.answer = answer;
    }

    /** What the file's answer, as a number, means. */
    static FileStatus of(int answer) {
        for (FileStatus status : values()) {
            if (status.answer == answer) {
                return status;
            }
        }
        return OTHER;
    }
}
