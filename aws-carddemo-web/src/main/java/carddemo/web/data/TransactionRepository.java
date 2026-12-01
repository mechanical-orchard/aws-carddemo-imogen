package carddemo.web.data;

import carddemo.web.records.RecordCodec;
import carddemo.web.records.TransactionRecord;
import java.math.BigInteger;
import java.util.function.Function;
import org.springframework.stereotype.Repository;

/** The transactions, by transaction id. */
@Repository
public class TransactionRepository extends RecordFile<TransactionRecord> {

    private static final BigInteger SIXTEEN_DIGITS = BigInteger.TEN.pow(Dataset.TRANSACT.keyLength());

    /** The id that counts as the highest when the file is empty, so the first transaction gets id one. */
    private static final String ID_BEFORE_THE_FIRST = RecordCodec.digits("", Dataset.TRANSACT.keyLength());

    private final DataFiles files;

    public TransactionRepository(DataFiles files) {
        super(files, Dataset.TRANSACT, TransactionRecord::decode, TransactionRecord::encode);
        this.files = files;
    }

    /**
     * Adds a transaction under the next free id, as the bill payment and transaction add screens
     * need it: read the highest transaction, add one to its id, write the new record. The steps
     * run as one unit of work (or as part of the one that is running), so two requests never work
     * out the same id.
     *
     * <p>The id is a sixteen-digit number. On an empty file the next id is {@code
     * 0000000000000001}; after {@code 9999999999999999} the seventeenth digit is dropped and the
     * next id is {@code 0000000000000000}.
     *
     * <p>The highest id is read as sixteen characters, and its last character is read as the digit
     * it would stand for in a number ({@link RecordCodec#readAsDigits}): after {@code 999999999999999A}
     * the next id is {@code 9999999999999992}. When the id is still not sixteen digits, no id is
     * worked out, the record is not asked for and nothing is written.
     *
     * <p>The record written carries the unused bytes at the end of the highest transaction's
     * record ({@link TransactionRecord#keepUnusedEndOf}); on an empty file it is written as it was
     * made. The original does all of this, and the screens are compared with it.
     *
     * @param record makes the transaction to write for the id it is given
     */
    public AddNextResult addNext(Function<String, TransactionRecord> record) {
        return files.unitOfWork(unit -> {
            FileResult start;
            ReadResult<TransactionRecord> highest;
            try (Browse<TransactionRecord> browse = browse(RecordCodec.highestKey(Dataset.TRANSACT.keyLength()))) {
                start = browse.start();
                if (!start.isNormal()) {
                    return new AddNextResult(start, null, null, null);
                }
                highest = browse.previous();
            }
            if (!highest.found() && highest.status() != FileStatus.END_OF_FILE) {
                return new AddNextResult(start, highest.result(), null, null);
            }
            String id = next(highest.found() ? highest.record().getId() : ID_BEFORE_THE_FIRST);
            if (id == null) {
                return new AddNextResult(start, highest.result(), null, null);
            }
            TransactionRecord added = record.apply(id);
            if (highest.found()) {
                added.keepUnusedEndOf(highest.record());
            }
            return new AddNextResult(start, highest.result(), id, write(added));
        });
    }

    /** The id after this one, in sixteen digits; null when this one cannot be read as a number. */
    private static String next(String id) {
        String asNumber = RecordCodec.readAsDigits(id);
        if (!asNumber.chars().allMatch(c -> c >= '0' && c <= '9')) {
            return null;
        }
        BigInteger next = new BigInteger(asNumber).add(BigInteger.ONE).mod(SIXTEEN_DIGITS);
        return RecordCodec.digits(next.toString(), Dataset.TRANSACT.keyLength());
    }
}
