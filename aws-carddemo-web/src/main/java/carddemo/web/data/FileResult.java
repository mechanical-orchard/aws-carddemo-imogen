package carddemo.web.data;

import com.mechanicalorchard.data.representations.common.TableNotFoundException;
import java.sql.SQLException;
import java.util.Locale;

/**
 * How one file request ended: the request, the file, and the file's answer with its reason code.
 * The two numbers are the ones the original's file system gives, because the screens show them in
 * their file-error messages and write them to the log. Every file request returns one of
 * these and never throws.
 *
 * @param request the original's name for the request, as error messages show it: {@code READ},
 *     {@code REWRITE}, {@code STARTBR} (start reading in key order), ...
 * @param file the file the request was made on
 * @param status what the answer means, {@link FileStatus#OTHER} for one the screens do not name
 * @param answerCode the file's answer, as a number
 * @param reasonCode the reason code that tells the cause
 */
public record FileResult(String request, Dataset file, FileStatus status, int answerCode, int reasonCode) {

    // Reason codes: no record has the key; reading went past the end of the file; more records share the key;
    // the key already exists; a rewrite, or a delete that names no key, of a record that was not
    // read for update.
    static final int NOT_FOUND = 80;
    static final int END_OF_FILE = 90;
    static final int DUPLICATE_KEY = 140;
    static final int DUPLICATE_RECORD = 150;
    static final int NOT_READ_FOR_UPDATE = 30;
    static final int DELETE_NOT_READ_FOR_UPDATE = 31;

    // Reason codes of a read forward and of a read backward when no browse was started.
    static final int READ_FORWARD_WITHOUT_BROWSE = 34;
    static final int READ_BACKWARD_WITHOUT_BROWSE = 41;

    /** A result with the given answer and reason code; the status follows from the answer. */
    static FileResult of(String request, Dataset file, int answer, int reasonCode) {
        return new FileResult(request, file, FileStatus.of(answer), answer, reasonCode);
    }

    /** The result of a request that did what it was asked. */
    static FileResult normal(String request, Dataset file) {
        return of(request, file, 0, 0);
    }

    /**
     * The result of a request the record store could not carry out, with the answer and reason
     * code the original's file system gives for what went wrong:
     *
     * <ul>
     *   <li>the file or its table is not there, or cannot be opened: 19 and 60 (not open);
     *   <li>the file is in use elsewhere and stayed so: 101 (record busy);
     *   <li>the file may not be written: 16 and 20 (request not allowed);
     *   <li>there is no room to write: 18 and 100 (no space);
     *   <li>anything else, such as a damaged file: 17 and 120 (input or output error).
     * </ul>
     */
    static FileResult failed(String request, Dataset file, Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof TableNotFoundException) {
                return of(request, file, 19, 60);
            }
            if (cause instanceof SQLException sql) {
                switch (sql.getErrorCode() & 0xFF) {
                    case 5, 6:
                        return of(request, file, 101, 0);
                    case 3, 8, 23:
                        return of(request, file, 16, 20);
                    case 13:
                        return of(request, file, 18, 100);
                    case 14:
                        return of(request, file, 19, 60);
                    default:
                        return of(request, file, 17, 120);
                }
            }
        }
        return of(request, file, 17, 120);
    }

    /** True when the request did what it was asked. */
    public boolean isNormal() {
        return status == FileStatus.NORMAL;
    }

    /**
     * The answer and the reason code as the screens that have no message for them write them to
     * the log: each in nine digits, with nothing between the parts. No page shows them.
     */
    public String logLine() {
        return String.format(Locale.ROOT, "RESP:%09dREAS:%09d", answerCode, reasonCode);
    }
}
