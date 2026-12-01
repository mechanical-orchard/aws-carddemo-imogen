package carddemo.web.cardupdate;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.cardupdate.CardChecks.Finding;
import carddemo.web.cardupdate.CardUpdateState.Held;
import carddemo.web.cardupdate.CardUpdateState.Stage;
import carddemo.web.data.CardRepository;
import carddemo.web.data.ReadResult;
import carddemo.web.fieldrules.AbendReport;
import carddemo.web.fieldrules.NonDigitPolicy;
import carddemo.web.navigation.Programs;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.util.Optional;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;

/**
 * Changes a credit card: reads one card by its card number, lets its name, status, expiry month
 * and expiry year be changed, checks what was typed, and rewrites the record when the change is
 * confirmed with F5. Replaces program COCRDUPC (transaction CCUP).
 *
 * <p>Between two key presses the screen knows only what its page carries ({@link
 * CardUpdateState}). The message, the marks and what the checks found are made anew for every
 * key press ({@link KeyPress}).
 */
@Component
class CardUpdate {

    static final String PROGRAM = Programs.CARD_UPDATE;

    /** The card file as the file-error message names it. */
    private static final String CARD_FILE = "CARDDAT";

    private static final int ACCOUNT_NUMBER_LENGTH = 11;
    private static final int CARD_NUMBER_LENGTH = 16;

    static final Message NOTHING_CHANGED = Message.error("No change detected with respect to values fetched.");
    private static final Message NO_INPUT_RECEIVED = Message.error("No input received");
    private static final Message CARD_NOT_FOUND = Message.error("Did not find cards for this search condition");
    private static final Message CARD_NOT_LOCKED = Message.error("Could not lock record for update");
    private static final Message CHANGED_BY_SOMEONE_ELSE =
            Message.error("Record changed by some one else. Please review");
    private static final Message UPDATE_FAILED = Message.error("Update of record failed");

    private final CardRepository cards;
    private final NonDigitPolicy nonDigitPolicy;

    CardUpdate(CardRepository cards, NonDigitPolicy nonDigitPolicy) {
        this.cards = cards;
        this.nonDigitPolicy = nonDigitPolicy;
    }

    /**
     * Responds to one key press.
     *
     * @param key the key the page was sent back with, or the key pressed on the screen that
     *     handed over, or Enter when the screen was opened by its address
     * @param state what the page carried, or what the screen starts with on arrival
     * @param wasSent tells whether the request carries a field at all; a field the page
     *     protected and the request leaves out did not come back
     */
    CardUpdateResponse respond(FunctionKey key, CardUpdateState state, Predicate<Field> wasSent, CardUpdateForm form,
            ScreenPage page) {
        return new KeyPress(key, state, wasSent, form, page).respond();
    }

    /**
     * A number as the conversation carries it from one key press to the next: its characters
     * with the last completed to a digit, and empty when that is zero or there are none.
     */
    private static String asCarried(String characters) {
        boolean none = characters.chars().allMatch(c -> c == '0' || c == ' ' || c == 0);
        return none ? "" : RecordCodec.readAsDigits(characters);
    }

    /** One key press: what the page carried, what came back with it, and what the screen makes of it. */
    private final class KeyPress {

        private final CardUpdateForm form;
        private final ScreenPage page;
        private final Predicate<Field> wasSent;
        private final FunctionKey key;

        /** What the page carried, as this key press changes it. */
        private boolean shownBefore;
        private final String caller;
        private final boolean calledFromCardList;
        private final boolean calledFromMainMenu;
        private final boolean cardListLeftLast;
        private String carriedAccountNumber;
        private String carriedCardNumber;
        private Stage stage;
        private final FetchedCard card;

        /** The stage of the page that came back and what it showed in the fields it protected. */
        private final Stage stageShown;
        private final Held heldInProtectedFields;

        /** What came back from the page; null until it is read. */
        private PageInput input;

        /** The two lookup numbers and the details this key press works with: spaces until some are received. */
        private String accountNumber = RecordCodec.text("", ACCOUNT_NUMBER_LENGTH);
        private String cardNumber = RecordCodec.text("", CARD_NUMBER_LENGTH);
        private CardDetails typed = CardDetails.of(new CardRecord());

        private final CardChecks checks = new CardChecks(nonDigitPolicy);
        private final CheckResults results = new CheckResults();
        private Message message;

        /** What the page shown in response has in the fields it protects. */
        private Held held;

        KeyPress(FunctionKey pressed, CardUpdateState state, Predicate<Field> wasSent, CardUpdateForm form,
                ScreenPage page) {
            this.form = form;
            this.page = page;
            this.wasSent = wasSent;
            this.shownBefore = state.shownBefore();
            this.caller = state.caller();
            this.calledFromCardList = state.calledFromCardList();
            this.calledFromMainMenu = state.calledFromMainMenu();
            this.cardListLeftLast = state.cardListLeftLast();
            this.carriedAccountNumber = state.carriedAccountNumber();
            this.carriedCardNumber = state.carriedCardNumber();
            this.stage = state.stage();
            this.card = new FetchedCard(cards, state.fetchedAccountNumber(), state.fetchedCard());
            this.stageShown = this.stage;
            this.heldInProtectedFields = state.heldInProtectedFields();
            this.key = keyThatCounts(pressed);
        }

        /**
         * F13 to F24 count as F1 to F12. F5 is a key only while a checked change waits for it,
         * and F12 only once a card was fetched. Every other key but F3 counts as Enter, with no
         * message: Clear and the attention keys too, and a request that names no key at all.
         */
        private FunctionKey keyThatCounts(FunctionKey pressed) {
            FunctionKey stored = pressed.asFirstTwelve();
            boolean counts = stored == FunctionKey.ENTER || stored == FunctionKey.F3
                    || (stored == FunctionKey.F5 && stage == Stage.AWAITING_CONFIRMATION)
                    || (stored == FunctionKey.F12 && stage != Stage.ASKING_FOR_CARD);
            return counts ? stored : FunctionKey.ENTER;
        }

        /**
         * The key press from top to bottom. F3 leaves; so does any key after a save or a failed
         * save when the card list was left last. An arrival from the card list, and F12 in a
         * conversation entered from it, show the selected card. Any other arrival, and any key
         * after a save or a failed save, ask for the two numbers. Everything else is a key
         * pressed on a page that asked for numbers or showed a card: what came back is checked,
         * the next stage decided, and the page shown again.
         */
        CardUpdateResponse respond() {
            boolean saveWasTried = stage == Stage.SAVED || stage.saveFailed();
            if (key == FunctionKey.F3 || (saveWasTried && cardListLeftLast)) {
                return returnToCaller();
            }
            if (calledFromCardList && (!shownBefore || key == FunctionKey.F12)) {
                return showSelectedCard();
            }
            if (!shownBefore && (stage == Stage.ASKING_FOR_CARD || calledFromMainMenu)) {
                forgetTheCard();
                return askForNumbers();
            }
            if (saveWasTried) {
                forgetTheCard();
                carriedAccountNumber = "";
                carriedCardNumber = "";
                shownBefore = false;
                return askForNumbers();
            }
            receive();
            checkWhatCameBack();
            if (checks.endedTheRequest()) {
                return abnormalEnd();
            }
            Optional<CardUpdateResponse> impossibleStage = decideNextStage();
            if (impossibleStage.isPresent()) {
                return impossibleStage.get();
            }
            return showPage();
        }

        /**
         * Hands over to the screen that called this one, or to the main menu when none did. The
         * account and card number go as the conversation left them, and as none when the card
         * list was left last.
         */
        private CardUpdateResponse returnToCaller() {
            if (cardListLeftLast) {
                carriedAccountNumber = "";
                carriedCardNumber = "";
            }
            return new CardUpdateResponse.HandOver(caller.isBlank() ? MAIN_MENU : caller, carriedAccountNumber,
                    carriedCardNumber);
        }

        /** Reads the card the card list handed over and shows it for changing, whatever the read returned. */
        private CardUpdateResponse showSelectedCard() {
            shownBefore = true;
            results.acceptLookupNumbers();
            accountNumber = RecordCodec.digits(carriedAccountNumber, ACCOUNT_NUMBER_LENGTH);
            cardNumber = RecordCodec.digits(carriedCardNumber, CARD_NUMBER_LENGTH);
            lookUpCard();
            stage = Stage.SHOWING_DETAILS;
            return showPage();
        }

        private void forgetTheCard() {
            stage = Stage.ASKING_FOR_CARD;
            card.forget();
        }

        /**
         * Shows the empty form. The page is filled in while the conversation still counts as
         * newly arrived, so no field shows anything; only then does it count as come back.
         */
        private CardUpdateResponse askForNumbers() {
            fillInPage();
            shownBefore = true;
            stage = Stage.ASKING_FOR_CARD;
            return pageShown();
        }

        private CardUpdateResponse showPage() {
            fillInPage();
            return checks.endedTheRequest() ? abnormalEnd() : pageShown();
        }

        /** Ends the key press with the page, which carries the state of the conversation until it comes back. */
        private CardUpdateResponse pageShown() {
            page.keep(new CardUpdateState(shownBefore, caller, cardListLeftLast, carriedAccountNumber,
                    carriedCardNumber, stage, card.accountNumber(), card.kept(), held));
            return new CardUpdateResponse.PageShown();
        }

        /**
         * The response to a request that a character that is not a digit ended ({@link CardChecks}).
         * The report names only this program; its code, reason and message are blank.
         */
        private CardUpdateResponse abnormalEnd() {
            return new CardUpdateResponse.AbnormalEnd(AbendReport.of(PROGRAM));
        }

        private void receive() {
            input = PageInput.from(form, page, wasSent, stageShown, heldInProtectedFields);
            accountNumber = input.accountNumber();
            cardNumber = input.cardNumber();
            typed = input.details();
        }

        private void checkWhatCameBack() {
            if (stage == Stage.ASKING_FOR_CARD) {
                checkLookupNumbers();
            } else {
                checkChanges();
            }
        }

        /**
         * While no card is fetched only the two numbers are checked, the account number first.
         * A number that is accepted is carried on; one that is not is carried as none. With
         * neither supplied the message says that nothing was typed.
         */
        private void checkLookupNumbers() {
            Finding inAccountNumber = checks.accountNumber(accountNumber);
            note(CardField.ACCOUNT_NUMBER, inAccountNumber);
            carriedAccountNumber = inAccountNumber.isValid() ? accountNumber : "";
            Finding inCardNumber = checks.cardNumber(cardNumber);
            note(CardField.CARD_NUMBER, inCardNumber);
            carriedCardNumber = inCardNumber.isValid() ? cardNumber : "";
            typed = CardDetails.neverFilledIn();
            if (results.of(CardField.ACCOUNT_NUMBER) == Verdict.MISSING
                    && results.of(CardField.CARD_NUMBER) == Verdict.MISSING) {
                message = NO_INPUT_RECEIVED;
            }
        }

        /**
         * Once a card is fetched the numbers are not checked again. The details that came back
         * are compared with the card as it was read, the case of a letter aside: when they are
         * the same nothing was changed, and nothing is checked. Nothing is checked either while
         * a checked change waits for F5. Any difference runs all four checks; the first that
         * rejects gives the message, and when none does the change waits for F5.
         */
        private void checkChanges() {
            card.countAsFetchedEarlier();
            results.acceptLookupNumbers();
            CardRecord kept = card.record();
            carriedAccountNumber = asCarried(card.accountNumber());
            carriedCardNumber = asCarried(kept.getNumber());

            boolean nothingChanged = typed.sameIgnoringCase(CardDetails.of(kept));
            if (nothingChanged) {
                message = NOTHING_CHANGED;
            }
            if (nothingChanged || stage == Stage.AWAITING_CONFIRMATION || stage == Stage.SAVED) {
                results.acceptDetails();
                return;
            }
            note(CardField.NAME, checks.name(typed.name()));
            note(CardField.STATUS, checks.status(typed.status()));
            note(CardField.EXPIRY_MONTH, checks.expiryMonth(typed.expiryMonth()));
            note(CardField.EXPIRY_YEAR, checks.expiryYear(typed.expiryYear()));
            stage = results.detailsAreValid() ? Stage.AWAITING_CONFIRMATION : Stage.CHANGES_REJECTED;
        }

        /** Records what a check found. Of the messages of one key press's checks the first one stays. */
        private void note(CardField field, Finding found) {
            results.set(field, found.verdict());
            if (!found.isValid()) {
                keepFirstMessage(found.message());
            }
        }

        private void keepFirstMessage(Message text) {
            if (message == null) {
                message = text;
            }
        }

        /**
         * While no card is fetched, and on F12, the card is read when both numbers are
         * accepted, and shown when it counts as found. On F12 it always does: a card was
         * fetched before, whatever this read returns. F5 on a checked change saves it. Every
         * other stage stays as the checks left it.
         *
         * @return the abnormal end of a conversation found at a stage no key press can find it
         *     in; otherwise empty
         */
        private Optional<CardUpdateResponse> decideNextStage() {
            if (stage == Stage.ASKING_FOR_CARD || key == FunctionKey.F12) {
                if (results.isValid(CardField.ACCOUNT_NUMBER) && results.isValid(CardField.CARD_NUMBER)) {
                    lookUpCard();
                    if (card.countsAsFound()) {
                        stage = Stage.SHOWING_DETAILS;
                    }
                }
                return Optional.empty();
            }
            switch (stage) {
                case SHOWING_DETAILS, CHANGES_REJECTED -> { }
                case AWAITING_CONFIRMATION -> {
                    if (key == FunctionKey.F5) {
                        stage = save();
                    }
                }
                case SAVED -> {
                    stage = Stage.SHOWING_DETAILS;
                    if (caller.isBlank()) {
                        carriedAccountNumber = "";
                        carriedCardNumber = "";
                    }
                }
                default -> {
                    return Optional.of(new CardUpdateResponse.AbnormalEnd(
                            AbendReport.of("0001", PROGRAM, "UNEXPECTED DATA SCENARIO")));
                }
            }
            return Optional.empty();
        }

        /**
         * Reads the card. A card that is not there marks both numbers and says so unless the
         * key press has a message already. Any other failure gives the file-error message in
         * place of any other, and marks the account number when there was no message.
         */
        private void lookUpCard() {
            ReadResult<CardRecord> read = card.read(accountNumber, cardNumber);
            switch (read.status()) {
                case NORMAL -> { }
                case NOT_FOUND -> {
                    results.set(CardField.ACCOUNT_NUMBER, Verdict.INVALID);
                    results.set(CardField.CARD_NUMBER, Verdict.INVALID);
                    keepFirstMessage(CARD_NOT_FOUND);
                }
                default -> {
                    if (message == null) {
                        results.set(CardField.ACCOUNT_NUMBER, Verdict.INVALID);
                    }
                    message = Message.fileError("READ", CARD_FILE, read.result());
                }
            }
        }

        /**
         * Saves the change, sets the message for how it ended and returns the stage that follows.
         * A card someone else changed is shown again as it is now. A card that cannot be read
         * for update (also when the card number is not the one it was fetched by) could not be
         * locked.
         *
         * <p>One outcome is not what one would expect. A message set before the save (the only
         * one possible here says that nothing was changed) is kept when the card cannot be
         * locked, and the change then counts as saved. As in the original.
         *
         * @return the stage the save leaves the conversation in
         */
        private Stage save() {
            boolean messageAlreadySet = message != null;
            return switch (card.save(input)) {
                case DONE -> Stage.SAVED;
                case CHANGED -> {
                    message = CHANGED_BY_SOMEONE_ELSE;
                    yield Stage.SHOWING_DETAILS;
                }
                case WRITE_FAILED -> {
                    message = UPDATE_FAILED;
                    yield Stage.NOT_SAVED;
                }
                case NOTHING_FETCHED, KEY_DIFFERS, COULD_NOT_READ -> {
                    keepFirstMessage(CARD_NOT_LOCKED);
                    yield messageAlreadySet ? Stage.SAVED : Stage.NOT_LOCKED;
                }
            };
        }

        /**
         * Fills in the page from the state of the key press. On arrival nothing is shown in any
         * field. Otherwise each number is shown unless it is zero, and the details are those of
         * the card as it was read while it is shown, and what was typed once a change was rejected; the
         * day is always the one that was read. Comparing a number with zero can end the
         * request; then nothing is filled in.
         */
        private void fillInPage() {
            String shownAccountNumber = null;
            String shownCardNumber = null;
            CardDetails shownDetails = null;
            if (shownBefore) {
                shownAccountNumber = shownUnlessZero(accountNumber);
                shownCardNumber = shownUnlessZero(cardNumber);
                if (checks.endedTheRequest()) {
                    return;
                }
                if (stage != Stage.ASKING_FOR_CARD) {
                    CardDetails read = CardDetails.of(card.record());
                    shownDetails = stage.hasChanges() ? typed.withExpiryDay(read.expiryDay()) : read;
                }
            }
            held = new CardUpdatePage(form, page, shownBefore, stage, results)
                    .show(shownAccountNumber, shownCardNumber, shownDetails, message);
        }

        private String shownUnlessZero(String number) {
            return Field.isBlank(number) || checks.isZero(number) ? null : number;
        }
    }
}
