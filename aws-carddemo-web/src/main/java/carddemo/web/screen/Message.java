package carddemo.web.screen;

import carddemo.web.data.FileResult;
import java.util.Locale;

/**
 * What the message line of a screen says, and of which kind it is. The kind is the color the
 * original gives the line at that moment: red for an error, green for a success, anything else for
 * information. A line without a text has no kind, unless the screen sets a success without one:
 * then the page marks the empty line as a success.
 *
 * @param text the message
 * @param kind its kind
 */
public record Message(String text, Kind kind) {

    /** The kinds of message; pages mark the message line with {@code data-message-kind}. */
    public enum Kind {
        ERROR, SUCCESS, INFO;

        /** The value of the {@code data-message-kind} attribute. */
        public String attribute() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The answer of every screen to a key it does not use. */
    public static final Message INVALID_KEY = error("Invalid key pressed. Please see below...");

    /** The text shown when the user leaves the application. */
    public static final String THANK_YOU = "Thank you for using CardDemo application...";

    public static Message error(String text) {
        return new Message(text, Kind.ERROR);
    }

    public static Message success(String text) {
        return new Message(text, Kind.SUCCESS);
    }

    public static Message info(String text) {
        return new Message(text, Kind.INFO);
    }

    /**
     * The message the account and card screens show for a file request that failed in a way they have
     * no text of their own for, with the file's answer and the reason code: for example {@code File
     * Error: READ     on CARDDAT   returned RESP 000000013 ,RESP2 000000080}.
     *
     * @param operation the request as the message names it: {@code READ}, {@code REWRITE}, ...
     * @param file the file as the message names it
     * @param result how the request ended
     */
    public static Message fileError(String operation, String file, FileResult result) {
        return error(String.format(Locale.ROOT, "File Error: %-8.8s on %-9.9s returned RESP %09d ,RESP2 %09d",
                operation, file, result.answerCode(), result.reasonCode()));
    }
}
