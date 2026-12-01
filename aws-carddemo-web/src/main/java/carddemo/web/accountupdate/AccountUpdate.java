package carddemo.web.accountupdate;

import static carddemo.web.navigation.Programs.MAIN_MENU;
import carddemo.web.accountupdate.AccountUpdateState.Stage;
import carddemo.web.data.AccountRepository;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.data.FetchedRecord;
import carddemo.web.fieldrules.AbendReport;
import carddemo.web.fieldrules.NonDigitPolicy;
import carddemo.web.navigation.Programs;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Lets a user change an account and its customer. The user types an account number; the screen
 * reads the account and the customer its card cross-reference names and shows forty of their
 * fields to type over. Enter checks every field, and once all are valid F5 saves both records.
 * F12 reads the account again and drops what was typed; F3 leaves. Replaces program COACTUPC
 * (transaction CAUP).
 *
 * <p>Between two key presses the page carries the stage the conversation is at ({@link
 * AccountUpdateState}); everything else is worked out again with every key press.
 */
@Component
class AccountUpdate {

    /** The program name the page header shows and the hand-over carries. */
    static final String PROGRAM = Programs.ACCOUNT_UPDATE;

    private static final Message NO_INPUT_RECEIVED = Message.error("No input received");
    static final Message NOTHING_CHANGED = Message.error("No change detected with respect to values fetched.");
    private static final Message ACCOUNT_NOT_LOCKED = Message.error("Could not lock account record for update");
    private static final Message CUSTOMER_NOT_LOCKED = Message.error("Could not lock customer record for update");
    private static final Message CHANGED_BY_SOMEONE_ELSE =
            Message.error("Record changed by some one else. Please review");
    private static final Message UPDATE_FAILED = Message.error("Update of record failed");

    private final CardCrossReferenceRepository crossReferences;
    private final AccountRepository accounts;
    private final CustomerRepository customers;
    private final DataFiles files;
    private final Clock clock;
    private final NonDigitPolicy nonDigitPolicy;

    AccountUpdate(CardCrossReferenceRepository crossReferences, AccountRepository accounts,
            CustomerRepository customers, DataFiles files, Clock clock, NonDigitPolicy nonDigitPolicy) {
        this.crossReferences = crossReferences;
        this.accounts = accounts;
        this.customers = customers;
        this.files = files;
        this.clock = clock;
        this.nonDigitPolicy = nonDigitPolicy;
    }

    /**
     * Responds to one key press: fills the form and the page, or hands over to another screen,
     * or ends abnormally.
     *
     * @param key the key pressed on this screen's page, or the key that brought the user here from another screen
     * @param state what the page carried, or the state a new conversation starts with
     */
    AccountUpdateResponse respond(FunctionKey key, AccountUpdateState state, AccountUpdateForm form, ScreenPage page) {
        return new KeyPress(key, state, form, page).respond();
    }

    /** One key press: what the page carried, and what this request has found so far. */
    private final class KeyPress {

        private final AccountUpdateForm form;
        private final ScreenPage page;
        private final FunctionKey key;

        /** What the page carried; see {@link AccountUpdateState}. */
        private boolean shownBefore;
        private final String caller;
        private String carriedAccountNumber;
        private String carriedCustomerNumber;
        private String carriedCardNumber;
        private Stage stage;
        private FetchedRecord fetchedAccount;
        private FetchedRecord fetchedCustomer;

        /** The stage the page was shown in, which decided the fields that were open, and what its other fields held. */
        private final Stage stageShown;
        private final Map<String, String> heldInProtectedFields;

        /** What this key press has found so far. */
        private PageInput input;
        private final CheckResults results = new CheckResults();
        private final UncheckedNumbers numbers = new UncheckedNumbers(nonDigitPolicy);
        private boolean customerCountsAsFound;
        private boolean anAmountOnFileIsNotANumber;

        KeyPress(FunctionKey pressed, AccountUpdateState state, AccountUpdateForm form, ScreenPage page) {
            this.form = form;
            this.page = page;
            this.shownBefore = state.shownBefore();
            this.caller = state.caller();
            this.carriedAccountNumber = state.carriedAccountNumber();
            this.carriedCustomerNumber = state.carriedCustomerNumber();
            this.carriedCardNumber = state.carriedCardNumber();
            this.stage = state.stage();
            this.fetchedAccount = state.fetchedAccount();
            this.fetchedCustomer = state.fetchedCustomer();
            this.stageShown = this.stage;
            this.heldInProtectedFields = state.heldInProtectedFields();
            this.input = PageInput.none(form);
            this.key = keyThatCounts(pressed);
        }

        /**
         * F13 to F24 count as F1 to F12. F5 is only a key while a valid change awaits
         * confirmation, and F12 only once an account was fetched. Every other key but Enter and
         * F3 counts as Enter, with no message.
         */
        private FunctionKey keyThatCounts(FunctionKey pressed) {
            FunctionKey firstTwelve = pressed.asFirstTwelve();
            boolean counts = firstTwelve == FunctionKey.ENTER || firstTwelve == FunctionKey.F3
                    || (firstTwelve == FunctionKey.F5 && stage == Stage.AWAITING_CONFIRMATION)
                    || (firstTwelve == FunctionKey.F12 && stage != Stage.ASKING_FOR_ACCOUNT);
            return counts ? firstTwelve : FunctionKey.ENTER;
        }

        /**
         * The cases, in the order in which they win. F3 leaves for the calling screen before
         * anything is read. A new conversation asks for an account number. Any key after a save,
         * or after a save that failed, asks for the next account. Everything else reads what
         * came back from the page, checks it, looks the account up or saves it, and shows the
         * page again.
         */
        AccountUpdateResponse respond() {
            if (key == FunctionKey.F3) {
                return returnToCaller();
            }
            boolean newConversation = !shownBefore;
            if ((stage == Stage.ASKING_FOR_ACCOUNT && newConversation)
                    || (MAIN_MENU.equals(caller) && newConversation)) {
                forgetTheAccount();
                return askForAnAccount();
            }
            if (stage == Stage.SAVED || stage.saveFailed()) {
                forgetTheAccount();
                carriedAccountNumber = "";
                shownBefore = false;
                return askForAnAccount();
            }
            input = PageInput.from(form, stageShown, heldInProtectedFields, page.key());
            checkWhatCameBack();
            if (numbers.endedTheRequest()) {
                return abnormalEnd();
            }
            Optional<AccountUpdateResponse> impossibleStage = decideNextStage();
            if (impossibleStage.isPresent()) {
                return impossibleStage.get();
            }
            return showPage();
        }

        /** Hands over to the screen that called this one, or to the main menu when none did. */
        private AccountUpdateResponse returnToCaller() {
            return new AccountUpdateResponse.HandOver(caller.isBlank() ? MAIN_MENU : caller,
                    asCarried(carriedAccountNumber), asCarried(carriedCustomerNumber), asCarried(carriedCardNumber));
        }

        /** A number as it is handed over: empty when it is zero, blank or empty (never filled in). */
        private String asCarried(String number) {
            return number.chars().allMatch(c -> c == '0' || c == ' ' || c == 0) ? "" : number;
        }

        private void forgetTheAccount() {
            stage = Stage.ASKING_FOR_ACCOUNT;
            fetchedAccount = null;
            fetchedCustomer = null;
        }

        /**
         * Shows the empty form. The page is filled while the conversation still counts as new,
         * so nothing is put into its fields and no asterisk marks the empty account number; only
         * then does the conversation count as started.
         */
        private AccountUpdateResponse askForAnAccount() {
            fillInPage();
            shownBefore = true;
            stage = Stage.ASKING_FOR_ACCOUNT;
            return pageShown();
        }

        private AccountUpdateResponse showPage() {
            fillInPage();
            return numbers.endedTheRequest() ? abnormalEnd() : pageShown();
        }

        /** Hands the page what it has to carry until it comes back. */
        private AccountUpdateResponse pageShown() {
            Map<String, String> held = new AccountUpdatePage(form, page, results, input, numbers)
                    .heldInProtectedFields();
            page.keep(new AccountUpdateState(shownBefore, caller, carriedAccountNumber, carriedCustomerNumber,
                    carriedCardNumber, stage, fetchedAccount, fetchedCustomer, held));
            return new AccountUpdateResponse.PageShown();
        }

        /** The abend report of a request that a character that is not a digit ended: it names only this program. */
        private AccountUpdateResponse abnormalEnd() {
            return new AccountUpdateResponse.AbnormalEnd(AbendReport.of(PROGRAM));
        }

        private void checkWhatCameBack() {
            if (stage == Stage.ASKING_FOR_ACCOUNT) {
                checkLookupNumber();
            } else {
                checkChanges();
            }
        }

        /**
         * While the screen is asking for an account, only the account number is checked. Only a
         * valid number is carried on. With none typed the message says so, in place of any
         * message the check set.
         */
        private void checkLookupNumber() {
            FieldChecks.Finding finding = FieldChecks.accountNumber(input.accountNumber());
            results.accountNumber(finding.verdict());
            if (finding.message() != null) {
                results.reject(finding.message());
            } else if (!finding.isValid()) {
                results.rejectWithoutMessage();
            }
            carriedAccountNumber = finding.isValid() ? input.accountNumber() : "";
            fetchedAccount = null;
            if (results.accountNumber() == Verdict.MISSING) {
                results.replaceMessage(NO_INPUT_RECEIVED);
            }
        }

        /**
         * Once an account is fetched, what came back is compared with it. When nothing was
         * changed, or a valid change already awaits confirmation, nothing is checked. Any
         * change is checked field by field, and when no check fails the change awaits
         * confirmation.
         */
        private void checkChanges() {
            results.accountNumber(Verdict.VALID);
            customerCountsAsFound = true;

            boolean nothingChanged = fetched().matchesPageInput(input, form);
            if (nothingChanged) {
                results.replaceMessage(NOTHING_CHANGED);
            }
            if (nothingChanged || stage == Stage.AWAITING_CONFIRMATION || stage == Stage.SAVED) {
                results.acceptDetails(form);
                return;
            }
            stage = Stage.CHANGES_REJECTED;
            new DetailChecks(form, input, results, numbers, clock).checkAll();
            if (!results.anyRejected()) {
                stage = Stage.AWAITING_CONFIRMATION;
            }
        }

        /**
         * While the screen is asking for an account, and with F12 at any later stage, a valid
         * account number is looked up, and the details are shown when the customer counts as
         * found. An account once fetched counts as found for the rest of the conversation,
         * whatever the lookup finds now.
         *
         * <p>Otherwise only F5 on a change that awaits confirmation does anything: it saves,
         * and the save decides the next stage.
         *
         * @return the abnormal end of a conversation found at a stage no key press can find it
         *     in; otherwise empty
         */
        private Optional<AccountUpdateResponse> decideNextStage() {
            if (stage == Stage.ASKING_FOR_ACCOUNT || key == FunctionKey.F12) {
                if (results.accountNumber() == Verdict.VALID) {
                    results.clearMessage();
                    lookUpAccount();
                    if (customerCountsAsFound) {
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
                    return Optional.of(new AccountUpdateResponse.AbnormalEnd(
                            AbendReport.of("0001", PROGRAM, "UNEXPECTED DATA SCENARIO")));
                }
            }
            return Optional.empty();
        }

        /** Reads the account of the number on the page and keeps what was read. */
        private void lookUpAccount() {
            AccountLookup.Found found = new AccountLookup(crossReferences, accounts, customers)
                    .find(input.accountNumber(), results);
            fetchedAccount = found.account();
            fetchedCustomer = found.customer();
            found.crossReference().ifPresent(crossReference -> {
                carriedCustomerNumber = crossReference.getCustomerId();
                carriedCardNumber = crossReference.getCardNumber();
            });
            customerCountsAsFound |= found.customerFound();
            anAmountOnFileIsNotANumber = found.anAmountIsNotANumber();
        }

        /**
         * Saves the change, sets the message for how it ended and returns the stage that follows.
         *
         * <p>Two outcomes are not what one would expect; both are as in the original. When the
         * customer record cannot be locked, the page shows that message and still counts the
         * change as saved, although nothing was written. And a message set before the save (the
         * only one possible here says that nothing was changed) is kept when a record cannot be
         * locked; if it was the account that could not be locked, the change then counts as
         * saved as well.
         */
        private Stage save() {
            boolean messageAlreadySet = results.message() != null;
            AccountSave.Outcome outcome = new AccountSave(files, accounts, customers)
                    .save(input.accountNumber(), carriedCustomerNumber, fetched(), input, form);
            return switch (outcome) {
                case SAVED -> Stage.SAVED;
                case ACCOUNT_NOT_LOCKED -> {
                    results.reject(ACCOUNT_NOT_LOCKED);
                    yield messageAlreadySet ? Stage.SAVED : Stage.NOT_LOCKED;
                }
                case CUSTOMER_NOT_LOCKED -> {
                    results.reject(CUSTOMER_NOT_LOCKED);
                    yield Stage.SAVED;
                }
                case CHANGED_BY_SOMEONE_ELSE -> {
                    results.replaceMessage(CHANGED_BY_SOMEONE_ELSE);
                    yield Stage.SHOWING_DETAILS;
                }
                case NOT_WRITTEN -> {
                    results.replaceMessage(UPDATE_FAILED);
                    yield Stage.NOT_SAVED;
                }
            };
        }

        /** The account and customer the page carries at this moment, as records. */
        private FetchedDetails fetched() {
            return new FetchedDetails(fetchedAccount, fetchedCustomer, accounts, customers);
        }

        /** Fills the page from the stage the conversation is at now and from what the checks found. */
        private void fillInPage() {
            new AccountUpdatePage(form, page, results, input, numbers)
                    .show(shownBefore, stage, fetched(), anAmountOnFileIsNotANumber);
        }
    }
}
