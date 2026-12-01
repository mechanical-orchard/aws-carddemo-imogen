package carddemo.web.cardupdate;

import carddemo.web.cardupdate.CardUpdateState.Held;
import carddemo.web.cardupdate.CardUpdateState.Stage;
import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The page shown in response to a key press: what the six typed fields show, which of them are marked
 * and which can be typed into, the information line, the message and the cursor. The stage of
 * the conversation decides most of it.
 */
final class CardUpdatePage {

    /** The texts of the information line, one for each stage of the conversation. */
    private enum InformationLine {
        ASK_FOR_NUMBERS("Please enter Account and Card Number"),
        CARD_SHOWN("Details of selected card shown above"),
        ASK_FOR_CHANGES("Update card details presented above."),
        ASK_TO_CONFIRM("Changes validated.Press F5 to save"),
        SAVED("Changes committed to database"),
        NOT_SAVED("Changes unsuccessful. Please try again");

        private final String text;

        InformationLine(String text) {
            this.text = text;
        }
    }

    /**
     * The message line after a save. The screen confirms a save on the information line and
     * leaves the message line empty; the empty line is marked as a success, which is how every
     * page of the application tells that a record was written.
     */
    private static final Message SAVED_WITH_NO_MESSAGE = Message.success("");

    private final CardUpdateForm form;
    private final ScreenPage page;
    private final boolean shownBefore;
    private final Stage stage;
    private final CheckResults results;

    /**
     * @param shownBefore false for the page shown on arrival and after a save: no missing number
     *     is marked on it, and its information line asks for the two numbers
     * @param results what the checks of this key press found in each field
     */
    CardUpdatePage(CardUpdateForm form, ScreenPage page, boolean shownBefore, Stage stage, CheckResults results) {
        this.form = form;
        this.page = page;
        this.shownBefore = shownBefore;
        this.stage = stage;
        this.results = results;
    }

    /**
     * Fills in the page.
     *
     * @param accountNumber the account number to show, null for none; likewise the card number
     * @param details the details of the card to show, null for none; the day is never seen
     * @param message the message of this key press, null for none
     * @return what the fields the page protects show, which comes back with the next key press
     */
    Held show(String accountNumber, String cardNumber, CardDetails details, Message message) {
        Map<CardField, String> shown = new EnumMap<>(CardField.class);
        shown.put(CardField.ACCOUNT_NUMBER, accountNumber);
        shown.put(CardField.CARD_NUMBER, cardNumber);
        shown.put(CardField.NAME, details == null ? null : details.name());
        shown.put(CardField.STATUS, details == null ? null : details.status());
        shown.put(CardField.EXPIRY_MONTH, details == null ? null : details.expiryMonth());
        shown.put(CardField.EXPIRY_YEAR, details == null ? null : details.expiryYear());
        for (CardField field : CardField.values()) {
            shown.put(field, showMarked(field, shown.get(field)));
            if (stage.opens(field)) {
                form.of(field).unprotect();
            } else {
                form.of(field).protect();
            }
        }
        InformationLine information = informationLine();
        form.informationLine.show(information.text).unprotect();
        if (information == InformationLine.ASK_TO_CONFIRM) {
            form.saveKeyLine.unprotect().hidden(false);
        }
        boolean saved = stage == Stage.SAVED && message == null;
        page.message(saved ? SAVED_WITH_NO_MESSAGE : message).cursor(firstFieldToCorrect(information, message));
        String expiryDay = details == null ? null : details.expiryDay();
        return Held.of(field -> stage.opens(field) ? Optional.empty() : Optional.of(content(shown.get(field))),
                content(expiryDay));
    }

    /**
     * Shows one of the six typed fields: its content, marked when a check rejected it, or an
     * asterisk in its place, marked as well, when nothing was supplied. A lookup number that
     * was rejected is always marked, and a missing one on every page but the first; the four
     * details are marked only on the page that rejects a change.
     *
     * @return what the field shows, null for nothing
     */
    private String showMarked(CardField which, String content) {
        Field field = form.of(which);
        boolean changeWasRejected = stage == Stage.CHANGES_REJECTED;
        boolean marksInvalid = which.isLookupNumber() || changeWasRejected;
        boolean marksMissing = which.isLookupNumber() ? shownBefore : changeWasRejected;
        String shown = content;
        if (results.of(which) == Verdict.INVALID && marksInvalid) {
            field.inError();
        }
        if (results.of(which) == Verdict.MISSING && marksMissing) {
            shown = RecordCodec.text("*", field.getLength());
            field.inError();
        }
        field.show(shown);
        return shown;
    }

    private InformationLine informationLine() {
        if (!shownBefore) {
            return InformationLine.ASK_FOR_NUMBERS;
        }
        return switch (stage) {
            case ASKING_FOR_CARD -> InformationLine.ASK_FOR_NUMBERS;
            case SHOWING_DETAILS -> InformationLine.CARD_SHOWN;
            case CHANGES_REJECTED -> InformationLine.ASK_FOR_CHANGES;
            case AWAITING_CONFIRMATION -> InformationLine.ASK_TO_CONFIRM;
            case SAVED -> InformationLine.SAVED;
            case NOT_LOCKED, NOT_SAVED -> InformationLine.NOT_SAVED;
        };
    }

    /**
     * The cursor goes to the name while a card is shown and after the message that nothing was
     * changed, else to the first field that was not accepted, else to the account number.
     */
    private Field firstFieldToCorrect(InformationLine information, Message message) {
        if (information == InformationLine.CARD_SHOWN || CardUpdate.NOTHING_CHANGED.equals(message)) {
            return form.embossedName;
        }
        return results.firstNotValid().map(form::of).orElse(form.accountNumber);
    }

    /** What a field shows, or empty when the screen put nothing there. */
    private static String content(String shown) {
        return shown == null || shown.chars().allMatch(c -> c == 0) ? "" : shown;
    }
}
