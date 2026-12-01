package carddemo.web.data;

/**
 * The answer to a read: how the request ended and, when a record was read, the record.
 *
 * @param result how the request ended
 * @param record the record read, otherwise null
 */
public record ReadResult<R>(FileResult result, R record) {

    /** The file's answer. */
    public FileStatus status() {
        return result.status();
    }

    /** True when a record was read, also when more records share the key it was read by. */
    public boolean found() {
        return record != null;
    }
}
