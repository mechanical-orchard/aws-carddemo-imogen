package carddemo.web.accountupdate;

import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Message;

/**
 * How the screen puts an error message together from its parts. The message line takes 75
 * characters and a field's name at most 25; anything longer is cut, so some messages end in the
 * middle of a number. As in the original.
 */
final class MessageText {

    private static final int MESSAGE_LENGTH = 75;
    private static final int FIELD_NAME_LENGTH = 25;

    private MessageText() {}

    /**
     * The parts one after the other as an error message, cut to the length of the message line.
     * A part that is empty (never filled in), such as an account number that did not come back,
     * shows as blanks.
     */
    static Message of(String... parts) {
        String text = String.join("", parts).replace('\0', ' ');
        return Message.error((text.length() > MESSAGE_LENGTH ? text.substring(0, MESSAGE_LENGTH) : text)
                .stripTrailing());
    }

    /** A field's name as its messages give it: cut to 25 characters, without blanks around it. */
    static String fieldName(String name) {
        return RecordCodec.text(name, FIELD_NAME_LENGTH).strip();
    }
}
