package carddemo.web.cardview;

import carddemo.web.data.CardRepository;
import carddemo.web.data.ReadResult;
import carddemo.web.fieldrules.AbendReport;
import carddemo.web.fieldrules.NonDigitPolicy;
import carddemo.web.fieldrules.Text;
import carddemo.web.navigation.Programs;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import org.springframework.stereotype.Component;

/**
 * Shows one credit card, found by its card number. Replaces program COCRDSLC (transaction CCDL).
 * The screen reads the card file and writes nothing. It remembers no record between two key
 * presses: every response is built from the two numbers that come back with the page and from the
 * file as it is then.
 *
 * <p>In four places a number is compared with zero while it may hold characters that are not
 * digits. What the original does with such a character depends on how it was built, and a
 * setting chosen when the application starts selects one behavior or the other ({@link #isZero}). See
 * docs/programs/COCRDSLC/README.md.
 */
@Component
class CardView {

    static final String PROGRAM = Programs.CARD_VIEW;

    /** The card file as the file-error message names it. */
    private static final String CARD_FILE = "CARDDAT";

    /** The two texts of the information line. */
    private static final String PROMPT = "Please enter Account and Card Number";
    private static final String SHOWING_CARD = "   Displaying requested details";

    private static final Message NO_INPUT_RECEIVED = Message.error("No input received");
    private static final Message ACCOUNT_NUMBER_MISSING = Message.error("Account number not provided");
    private static final Message CARD_NUMBER_MISSING = Message.error("Card number not provided");

    private static final Message NOT_AN_ACCOUNT_NUMBER =
            Message.error("ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER");
    private static final Message NOT_A_CARD_NUMBER =
            Message.error("CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER");

    private static final Message CARD_NOT_FOUND =
            Message.error("Did not find cards for this search condition");

    /** The outcome of checking one of the two numbers and reading the card. */
    private enum Verdict {
        /** None was typed; also the state before any check. */
        MISSING,
        VALID,
        /** Not a number of the right length, or the card could not be read. */
        INVALID
    }

    /** The working values of one key press: nothing in it survives the request. */
    private static final class KeyPress {
        private Verdict accountCheck = Verdict.MISSING;
        private Verdict cardCheck = Verdict.MISSING;
        /** Spaces until it is set from the card list's hand-over or from what was typed. */
        private String accountNumber = RecordCodec.text("", 11);
        /** The key the card is read by. */
        private String cardNumber = RecordCodec.text("", 16);
        /** The message to show, or null for none. */
        private Message message;
        /** The card read, or null. */
        private CardRecord card;
        /** True when the request ended abnormally where a number was compared with zero. */
        private boolean endedAbnormally;
    }

    private final CardRepository cards;
    private final NonDigitPolicy nonDigitPolicy;

    CardView(CardRepository cards, NonDigitPolicy nonDigitPolicy) {
        this.cards = cards;
        this.nonDigitPolicy = nonDigitPolicy;
    }

    /**
     * Shows the page on arrival from another screen. No input is read or checked.
     *
     * <p>From the card list, the account and card number of the selected row are taken as they
     * were handed over and the card is read by its number. The list hands the row over as it
     * showed it, so the card may be gone by now.
     *
     * <p>From anywhere else no file is read: the form asks for both numbers, even when the
     * hand-over carried some.
     *
     * @return {@code ABNORMAL_END} when nothing was shown and the request ends with {@link #abendReport()}
     */
    CardViewResponse showOnArrival(CardViewForm form, ScreenPage page, CardViewState state) {
        KeyPress keyPress = new KeyPress();
        if (state.fromTheCardList()) {
            keyPress.accountNumber = RecordCodec.digits(state.carriedAccountNumber(), form.accountNumber.getLength());
            keyPress.cardNumber = RecordCodec.digits(state.carriedCardNumber(), form.cardNumber.getLength());
            readCard(keyPress);
        }
        return showPage(form, page, state, keyPress);
    }

    /**
     * Handles a key pressed on the screen: checks both numbers and reads the card only when both
     * pass. Either way the page is shown again, with the card or with an error message.
     *
     * @return {@code ABNORMAL_END} when nothing was shown and the request ends with {@link #abendReport()}
     */
    CardViewResponse lookUpCard(CardViewForm form, ScreenPage page, CardViewState state) {
        KeyPress keyPress = new KeyPress();
        CardViewState checked = checkNumbers(typedOrShown(form.accountNumber, state.heldAccountNumber(), page),
                typedOrShown(form.cardNumber, state.heldCardNumber(), page), keyPress, state);
        if (keyPress.endedAbnormally) {
            return CardViewResponse.ABNORMAL_END;
        }
        if (keyPress.accountCheck == Verdict.VALID && keyPress.cardCheck == Verdict.VALID) {
            readCard(keyPress);
        }
        return showPage(form, page, checked, keyPress);
    }

    /**
     * What the user is shown when a request ends abnormally (an abend). Only the name of this
     * program is in it, with neither a code nor a message.
     */
    static String abendReport() {
        return AbendReport.of(PROGRAM);
    }

    /**
     * What came back from the page for one of the two numbers. For a field the user could type
     * into, that is what was typed. For a protected field it is what the field showed, padded to
     * the length of the field, or nothing when it showed nothing. Clear, PA1 and PA2 bring back
     * no fields at all.
     *
     * @param shown what the field showed on a page that protected it, null when it could be typed into
     */
    private static String typedOrShown(Field field, String shown, ScreenPage page) {
        if (shown == null) {
            return field.typed();
        }
        if (shown.isEmpty() || page.key().bringsBackNoFields()) {
            return RecordCodec.neverFilled(field.getLength());
        }
        return RecordCodec.text(shown, field.getLength());
    }

    /**
     * Checks the account number, then the card number; each is checked even when the other
     * failed. A lone asterisk or spaces counts as no number typed: the screen itself puts the
     * asterisk in an empty field, and it comes back with the next key. When neither number was
     * typed, the message is "No input received" and replaces the account check's message.
     *
     * @return what the page carries, with each number when it is valid and none otherwise
     */
    private CardViewState checkNumbers(String account, String card, KeyPress keyPress, CardViewState state) {
        keyPress.accountNumber = Text.isNotSupplied(account) ? RecordCodec.neverFilled(account.length()) : account;
        keyPress.cardNumber = Text.isNotSupplied(card) ? RecordCodec.neverFilled(card.length()) : card;

        String accountNumber = checkAccountNumber(keyPress);
        String cardNumber = checkCardNumber(keyPress);

        if (keyPress.accountCheck == Verdict.MISSING && keyPress.cardCheck == Verdict.MISSING) {
            keyPress.message = NO_INPUT_RECEIVED;
        }
        return state.withNumbers(accountNumber, cardNumber);
    }

    /**
     * Nothing, spaces or zero counts as no account number typed; anything else must be eleven
     * digits. A number typed short arrives with spaces after it and is not numeric: it is not
     * padded or right-aligned. The account number is checked first, so its message is the one
     * shown when both checks fail.
     *
     * @return the account number when it is valid, else empty
     */
    private String checkAccountNumber(KeyPress keyPress) {
        if (Field.isBlank(keyPress.accountNumber) || isZero(keyPress.accountNumber, keyPress)) {
            keyPress.accountCheck = Verdict.MISSING;
            keyPress.message = ACCOUNT_NUMBER_MISSING;
            return "";
        }
        if (!Field.isNumeric(keyPress.accountNumber)) {
            keyPress.accountCheck = Verdict.INVALID;
            keyPress.message = NOT_AN_ACCOUNT_NUMBER;
            return "";
        }
        keyPress.accountCheck = Verdict.VALID;
        return keyPress.accountNumber;
    }

    /**
     * The same check for sixteen digits. A message set by the account check is kept in place of
     * this check's message; the card number is marked as an error anyway.
     *
     * @return the card number when it is valid, else empty
     */
    private String checkCardNumber(KeyPress keyPress) {
        if (Field.isBlank(keyPress.cardNumber) || isZero(keyPress.cardNumber, keyPress)) {
            keyPress.cardCheck = Verdict.MISSING;
            if (keyPress.message == null) {
                keyPress.message = CARD_NUMBER_MISSING;
            }
            return "";
        }
        if (!Field.isNumeric(keyPress.cardNumber)) {
            keyPress.cardCheck = Verdict.INVALID;
            if (keyPress.message == null) {
                keyPress.message = NOT_A_CARD_NUMBER;
            }
            return "";
        }
        keyPress.cardCheck = Verdict.VALID;
        return keyPress.cardNumber;
    }

    /**
     * Tells whether a number is zero. This is called before the characters are tested for digits.
     * All zeros is zero. So is a run of zeros followed only by spaces, which is how a number
     * typed short arrives. An empty carried number is zero. Anything else is not zero, for
     * example a space followed by zeros, and is tested for digits next.
     *
     * <p>For a character that is not a digit, the original's outcome depends on how it was built.
     * Compared as characters the number is simply not zero, and that is the rule above. Compared
     * as a decimal number, some characters (a point, a comma, a dollar sign, a plus sign, an
     * asterisk) end the request abnormally. The application does that when it is started with
     * {@code carddemo.numeric.invalid-digit=program-check}. Letters, a hyphen and a space never
     * end the request.
     *
     * @return true when the number is zero; false when it is not, and also when the request
     *     ended abnormally, which is then recorded in the key press
     */
    private boolean isZero(String number, KeyPress keyPress) {
        if (nonDigitPolicy.endsTheRequest(number)) {
            keyPress.endedAbnormally = true;
            return false;
        }
        int end = number.length();
        while (end > 0 && number.charAt(end - 1) == ' ') {
            end--;
        }
        return number.chars().limit(end).allMatch(c -> c == '0');
    }

    /**
     * Reads the card by its card number, the only file read of the screen. The account number is
     * not used for the read and is not compared with the account of the card that is read.
     *
     * <p>When the card is not found, both numbers are marked as errors. Any other failure is
     * shown as a file error and only the account number is marked.
     */
    private void readCard(KeyPress keyPress) {
        ReadResult<CardRecord> read = cards.read(keyPress.cardNumber);
        switch (read.status()) {
            case NORMAL -> keyPress.card = read.record();
            case NOT_FOUND -> {
                keyPress.accountCheck = Verdict.INVALID;
                keyPress.cardCheck = Verdict.INVALID;
                keyPress.message = CARD_NOT_FOUND;
            }
            default -> {
                keyPress.accountCheck = Verdict.INVALID;
                keyPress.message = Message.fileError("READ", CARD_FILE, read.result());
            }
        }
    }

    /**
     * Fills the page from what was typed and read with this key press, and records in the page
     * that it has now been shown.
     *
     * <p>Each number is shown only when the page carries one, and the number shown is this
     * request's: the one typed, or the one the card list handed over. On arrival from the menu
     * no number is shown, even when the hand-over carried one. A number that failed its check
     * is no longer carried and is not shown again. The four fields of the card are filled only
     * when this request read the card: name and status as stored, month and year cut out of the
     * stored date. The information line says that a card is shown, or asks for the two numbers.
     *
     * <p>The cursor goes to the card number when the account number is valid and the card number
     * is not, else to the account number. A rejected number is marked as an error. A number not
     * typed on this screen shows an asterisk, also marked as an error; on arrival from another
     * screen it stays empty and unmarked. For a user who came from the card list both numbers
     * are protected.
     *
     * @return {@code ABNORMAL_END} when one of the two carried numbers ended the request
     *     abnormally before anything was shown
     */
    private CardViewResponse showPage(CardViewForm form, ScreenPage page, CardViewState state, KeyPress keyPress) {
        String account = isZero(state.carriedAccountNumber(), keyPress) ? "" : keyPress.accountNumber;
        String card = isZero(state.carriedCardNumber(), keyPress) ? "" : keyPress.cardNumber;
        if (keyPress.endedAbnormally) {
            return CardViewResponse.ABNORMAL_END;
        }
        if (keyPress.card != null) {
            form.embossedName.show(keyPress.card.getEmbossedName());
            form.expiryMonth.show(keyPress.card.getExpirationDate().month());
            form.expiryYear.show(keyPress.card.getExpirationDate().year());
            form.activeStatus.show(keyPress.card.getActiveStatus());
        }
        form.infoMessage.show(keyPress.card != null ? SHOWING_CARD : PROMPT);
        page.message(keyPress.message);

        page.cursor(keyPress.accountCheck == Verdict.VALID && keyPress.cardCheck != Verdict.VALID
                ? form.cardNumber : form.accountNumber);
        if (keyPress.accountCheck == Verdict.INVALID) {
            form.accountNumber.inError();
        }
        if (keyPress.cardCheck == Verdict.INVALID) {
            form.cardNumber.inError();
        }
        if (keyPress.accountCheck == Verdict.MISSING && state.shownBefore()) {
            account = "*";
            form.accountNumber.inError();
        }
        if (keyPress.cardCheck == Verdict.MISSING && state.shownBefore()) {
            card = "*";
            form.cardNumber.inError();
        }
        form.accountNumber.show(account);
        form.cardNumber.show(card);
        if (state.fromTheCardList()) {
            form.accountNumber.protect();
            form.cardNumber.protect();
        }

        page.keep(state.afterShowing(account.stripTrailing(), card.stripTrailing()));
        return CardViewResponse.PAGE_SHOWN;
    }
}
