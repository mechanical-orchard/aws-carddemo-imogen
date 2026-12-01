package carddemo.web.accountupdate;

import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * What the checks of one key press have found so far: a verdict per field, whether anything was
 * rejected, and the one message the page will show.
 *
 * <p>The message follows three rules, each with a method of its own. Most checks only set the
 * message when none is set yet, so the first error found is the one shown ({@link #reject}). A
 * few results replace whatever message there is, a file error for example ({@link
 * #replaceMessage}). And a lookup starts by clearing it ({@link #clearMessage}).
 */
final class CheckResults {

    private final Map<Field, Verdict> verdicts = new IdentityHashMap<>();
    /** An account number counts as missing until a check has seen one. */
    private Verdict accountNumber = Verdict.MISSING;
    private boolean anyRejected;
    private Message message;

    Verdict of(Field field) {
        return verdicts.getOrDefault(field, Verdict.NOT_CHECKED);
    }

    void set(Field field, Verdict verdict) {
        verdicts.put(field, verdict);
    }

    /**
     * Marks every detail valid, except the three parts of the social security number, whose
     * verdicts stay as they are.
     */
    void acceptDetails(AccountUpdateForm form) {
        for (Field field : form.details()) {
            if (field != form.ssnPart1 && field != form.ssnPart2 && field != form.ssnPart3) {
                verdicts.put(field, Verdict.VALID);
            }
        }
    }

    Verdict accountNumber() {
        return accountNumber;
    }

    void accountNumber(Verdict verdict) {
        accountNumber = verdict;
    }

    /** True once any check has rejected something with this key press. */
    boolean anyRejected() {
        return anyRejected;
    }

    /** Notes a rejection that has no message of its own. */
    void rejectWithoutMessage() {
        anyRejected = true;
    }

    /** Notes a rejection; its message, put together from the parts, is shown unless an earlier one is set. */
    void reject(String... parts) {
        reject(MessageText.of(parts));
    }

    /** Notes a rejection; its message is shown unless an earlier one is set. */
    void reject(Message unlessOneIsSet) {
        anyRejected = true;
        if (message == null) {
            message = unlessOneIsSet;
        }
    }

    /** Notes a rejection whose message takes the place of any message set before. */
    void rejectReplacingMessage(Message replacement) {
        anyRejected = true;
        message = replacement;
    }

    /** Sets the message in place of any message set before, without noting a rejection. */
    void replaceMessage(Message replacement) {
        message = replacement;
    }

    void clearMessage() {
        message = null;
    }

    /** The message to show, or null when there is none. */
    Message message() {
        return message;
    }

    boolean messageIs(Message expected) {
        return expected.equals(message);
    }
}
