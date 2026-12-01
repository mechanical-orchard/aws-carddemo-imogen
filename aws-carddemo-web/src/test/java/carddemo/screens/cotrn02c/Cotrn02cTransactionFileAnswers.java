package carddemo.screens.cotrn02c;

import carddemo.web.data.AddNextResult;
import carddemo.web.data.Browse;
import carddemo.web.data.DataFiles;
import carddemo.web.data.Dataset;
import carddemo.web.data.FileResult;
import carddemo.web.data.FileStatus;
import carddemo.web.data.TransactionRepository;
import carddemo.web.records.TransactionRecord;
import java.util.function.Function;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * A transaction file that can be told how its next request for a new transaction ends, for the
 * two responses of Transaction Add that no state of a real file produces. COTRN02C
 * STARTBR-TRANSACT-FILE names NOTFND, but its browse always starts at HIGH-VALUES, which is
 * behind the last record whatever the file holds; WRITE-TRANSACT-FILE names DUPKEY, but a write
 * whose key is on file is answered with DUPREC. Both arms are in the program, and what the
 * application does with each response is tested by having the file give it.
 *
 * <p>Told nothing, this is the transaction file itself. Told an answer, it gives that answer
 * once and writes nothing: "not found" to the next start of a browse, whichever key asks for the
 * highest transaction, Enter with Y for the next id or F5 for the copy; the duplicate key to the
 * next write of a new transaction.
 */
@Configuration
public class Cotrn02cTransactionFileAnswers {

    /** How the next request for a new transaction ends. */
    public enum Answer {
        /** As the file on disk answers it. */
        AS_THE_FILE,
        /**
         * The next browse is started from sixteen nines, a key behind the last record of the
         * sample file that is not HIGH-VALUES, so that the start itself answers "not found"
         * (STARTBR, RESP 13 and RESP2 80) and no browse is open for a read.
         */
        START_NOT_FOUND,
        /**
         * The browse and the backward read are normal and give the id behind the sample file's
         * last, 0000000996722788; the write of the new record answers DUPKEY (15 and 140).
         */
        WRITE_DUPLICATE_KEY
    }

    private static volatile Answer next = Answer.AS_THE_FILE;

    /** Tells the file how to answer the next request for a new transaction. */
    public static void answerNext(Answer answer) {
        next = answer;
    }

    @Bean
    @Primary
    TransactionRepository transactionFileAnsweringAsTold(DataFiles files) {
        return new TransactionRepository(files) {
            @Override
            public Browse<TransactionRecord> browse(String key) {
                if (next == Answer.START_NOT_FOUND) {
                    next = Answer.AS_THE_FILE;
                    return super.browse("9".repeat(16));
                }
                return super.browse(key);
            }

            @Override
            public AddNextResult addNext(Function<String, TransactionRecord> record) {
                if (next == Answer.WRITE_DUPLICATE_KEY) {
                    next = Answer.AS_THE_FILE;
                    record.apply("0000000996722788");
                    return new AddNextResult(
                            new FileResult("STARTBR", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0),
                            new FileResult("READPREV", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), "0000000996722788",
                            new FileResult("WRITE", Dataset.TRANSACT, FileStatus.DUPLICATE_KEY, 15, 140));
                }
                return super.addNext(record);
            }
        };
    }
}
