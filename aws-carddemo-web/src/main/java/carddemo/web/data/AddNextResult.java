package carddemo.web.data;

/**
 * How adding a transaction under the next free id went ({@link TransactionRepository#addNext}),
 * request by request, so that a screen can answer each outcome with its own message.
 *
 * @param start how starting to read from the end of the file ended
 * @param read how reading the highest transaction ended: normally, or with the end of the file
 *     when the file is empty; null when the browse did not start
 * @param id the id worked out for the new transaction: the highest id plus one, or one on an
 *     empty file; null when the highest id could not be read, or was read and is not a number
 * @param write how writing the new transaction ended; null when no id was worked out and
 *     nothing was written
 */
public record AddNextResult(FileResult start, FileResult read, String id, FileResult write) {

    /** True when the transaction was written. */
    public boolean isAdded() {
        return write != null && write.isNormal();
    }
}
