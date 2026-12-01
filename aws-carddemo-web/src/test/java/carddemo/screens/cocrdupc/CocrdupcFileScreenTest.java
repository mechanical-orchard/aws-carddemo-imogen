package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Every outcome of the three commands the program gives the card file (COCRDUPC
 * 9100-GETCARD-BYACCTCARD, 9200-WRITE-PROCESSING, 9300-CHECK-CHANGE-IN-REC): the read from the
 * prompt, on arrival from the card list and on F12, found, not found and failing; the read for
 * update before a save; the check that nobody else changed the record; and the rewrite.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcFileScreenTest extends CocrdupcConversation {

    /**
     * Both numbers valid and the card on file: it is read by its card number and shown for
     * editing: numbers protected, name in upper case, status, month and year open, 'Details of
     * selected card shown above', no message. Nothing is written by the read.
     */
    @TestTemplate
    void aCardOnFileIsShownForEditing(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "00000000001", "9680294154603697");
        showing(CARD_A).on(screen);
        screen.assertField("CRDNAME", "IMMANUEL KESSLER");
        assertOnFile(CARD_A);
    }

    /**
     * The account number takes no part in the read: card A is found with an account number no
     * account has, and with the account number of another card, and ACCTSID shows the number
     * typed.
     */
    @TestTemplate
    void theAccountNumberTakesNoPartInTheRead(ScreenTestContext screen) {
        openCardUpdate(screen);

        lookUp(screen, "00000000099", "9680294154603697");
        showing(CARD_A).account("00000000099").on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        lookUp(screen, "00000000002", "9680294154603697");
        showing(CARD_A).account("00000000002").on(screen);
        assertOnFile(CARD_A);
        assertOnFile(CARD_B);
    }

    /**
     * No card has the card number: 'Did not find cards for this search condition', both numbers
     * shown as typed and still open, the four fields of the card empty and protected, still
     * asking. A number one off is not found either.
     */
    @TestTemplate
    void aCardNumberNoCardHasIsNotFound(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        lookUp(screen, "00000000001", "1111111111111111");
        asking("00000000001", "1111111111111111").message(NOT_FOUND).on(screen);
        screen.assertMessage("Did not find cards for this search condition");

        lookUp(screen, "00000000001", "9680294154603698");
        asking("00000000001", "9680294154603698").message(NOT_FOUND).on(screen);
    }

    /**
     * With no card on file every valid pair of numbers is not found; a card added between two
     * keys is found by the next Enter, the numbers coming back as shown.
     */
    @TestTemplate
    void withAnEmptyCardFileNothingIsFoundUntilACardIsAdded(ScreenTestContext screen) throws Exception {
        reseed(data -> {
            users(data);
            accountOne(data);
        });
        openCardUpdate(screen);

        lookUp(screen, CARD_A);
        asking(CARD_A.account(), CARD_A.number()).message(NOT_FOUND).on(screen);
        lookUp(screen, CARD_B);
        asking(CARD_B.account(), CARD_B.number()).message(NOT_FOUND).on(screen);

        addCard(CARD_B);
        screen.pressEnter();
        showing(CARD_B).on(screen);
    }

    /**
     * The card file cannot be read: the message names the command, the file and both response
     * numbers, 'File Error: READ     on CARDDAT   returned RESP ... ,RESP2 ...'; both numbers are
     * shown as typed and stay open, the four fields empty, still asking. Once the file is back
     * the same numbers show the card.
     */
    @TestTemplate
    void aCardFileThatCannotBeOpenedIsAFileError(ScreenTestContext screen) throws Exception {
        openCardUpdate(screen);
        prompt().on(screen);
        takeAwayTheCardFile();

        lookUp(screen, CARD_A);
        asking(CARD_A.account(), CARD_A.number()).fileNotOpen().on(screen);
        screen.pressEnter();
        asking(CARD_A.account(), CARD_A.number()).fileNotOpen().on(screen);

        putBackTheCardFile(CARDS);
        screen.pressEnter();
        showing(CARD_A).on(screen);
    }

    /**
     * What is taken from the record: the name with a to z in upper case and everything else as
     * stored, the year from characters 1 to 4 of the date and the month from characters 6 and
     * 7 whatever separates them, the status as stored. A card stored as 'mary o'neil jr 2',
     * '2031/12/05', 'N' is shown as 'MARY O'NEIL JR 2', 'N', '12', '2031', and compares equal
     * to itself.
     */
    @TestTemplate
    void theNameIsShownInUpperCaseAndTheDateByItsPositions(ScreenTestContext screen) {
        openCard(screen, CARD_ODD);
        screen.assertField("CRDNAME", "MARY O'NEIL JR 2");
        screen.assertField("CRDSTCD", "N");
        screen.assertField("EXPMON", "12");
        screen.assertField("EXPYEAR", "2031");

        screen.pressEnter();
        showing(CARD_ODD).message(NO_CHANGE).on(screen);
    }

    /**
     * A card whose expiry date on file is ten spaces is shown with month and year empty; they
     * never compare equal to what an empty field sends back, so Enter with nothing touched is
     * refused with the month message and '*' in both.
     */
    @TestTemplate
    void aCardWithNoDateOnFileIsShownWithMonthAndYearEmpty(ScreenTestContext screen) {
        openCard(screen, CARD_NO_DATE);
        screen.assertField("EXPMON", "");
        screen.assertField("EXPYEAR", "");

        screen.pressEnter();
        refused(CARD_NO_DATE).month(STAR).year(STAR).message(MONTH_REFUSED).on(screen);
        assertOnFile(CARD_NO_DATE);
    }

    /**
     * The card of the selected row was deleted after the list showed it: the screen is entered
     * all the same, in the state of a shown card: the row's numbers protected, the four fields
     * empty and open, 'Details of selected card shown above' with 'Did not find cards for this
     * search condition'.
     */
    @TestTemplate
    void aCardDeletedBeforeTheListHandsItOverIsNotFoundOnArrival(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        deleteCard(ROW_2.number());

        selectForUpdate(screen, 2);
        showing(ROW_2).noDetails().message(NOT_FOUND).on(screen);
    }

    /**
     * From the page of a card that was not found on arrival: Enter with nothing touched is taken
     * as a change and refused, 'Card name not provided', all four '*'; values typed validate; F5
     * then cannot lock the record, and the next key returns to the card list, on which the card
     * is no longer. Nothing is written.
     */
    @TestTemplate
    void aCardNotFoundOnArrivalCanBeFilledInButNotSaved(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        deleteCard(ROW_2.number());
        selectForUpdate(screen, 2);
        showing(ROW_2).noDetails().message(NOT_FOUND).on(screen);

        screen.pressEnter();
        refused(ROW_2).name(STAR).status(STAR).month(STAR).year(STAR).message(NO_NAME).on(screen);

        screen.fillIn("CRDNAME", "NEW NAME");
        screen.fillIn("CRDSTCD", "Y");
        screen.fillIn("EXPMON", "05");
        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(ROW_2).name("NEW NAME").month("05").year("2026").on(screen);

        screen.pressFunctionKey("F5");
        failed(ROW_2).name("NEW NAME").month("05").year("2026").message(NOT_LOCKED).on(screen);
        assertNotOnFile(ROW_2.number());

        screen.pressEnter();
        List<Card> rows = List.of(CARDS.get(0), CARDS.get(2), CARDS.get(3), CARDS.get(4), CARDS.get(5), CARDS.get(6),
                CARDS.get(7));
        assertFirstPageOfTheCardList(screen, rows, NO_MESSAGE);
    }

    /**
     * F12 in a conversation entered from the list, the card deleted meanwhile: the same answer
     * as on arrival: numbers protected, the four fields empty and open, the not-found message.
     * F3 returns to the list.
     */
    @TestTemplate
    void f12EnteredFromTheListOnACardDeletedMeanwhileIsNotFound(ScreenTestContext screen) throws Exception {
        openFromTheList(screen, 1);
        showing(ROW_1).on(screen);
        deleteCard(ROW_1.number());

        screen.pressFunctionKey("F12");
        showing(ROW_1).noDetails().message(NOT_FOUND).on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen, CARDS.subList(1, 8), NO_MESSAGE);
    }

    /**
     * The card file cannot be read when the list hands a row over: the screen is entered in the
     * state of a shown card with the file error message, the row's numbers protected and the
     * four fields empty and open. F12 with the file still away gives the same again; with the
     * file back it shows the card.
     */
    @TestTemplate
    void aCardFileThatCannotBeOpenedOnArrivalFromTheListIsAFileError(ScreenTestContext screen) throws Exception {
        openCardList(screen);
        takeAwayTheCardFile();

        selectForUpdate(screen, 2);
        showing(ROW_2).noDetails().fileNotOpen().on(screen);
        screen.pressFunctionKey("F12");
        showing(ROW_2).noDetails().fileNotOpen().on(screen);

        putBackTheCardFile(CARDS);
        screen.pressFunctionKey("F12");
        showing(ROW_2).on(screen);
    }

    /**
     * F12 entered from the menu reads the card again: a record changed by someone else since it
     * was shown appears with its new values, the name in upper case, beside the no-change
     * message of the comparison that ran first. A change made after that is checked against the
     * new values and saved.
     */
    @TestTemplate
    void f12ShowsWhatSomeoneElseWroteSinceTheCardWasShown(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        Card changed = CARD_A.withName("Other Name").withExpiry("2027-01-20");
        rewriteCard(changed);

        screen.pressFunctionKey("F12");
        showing(changed).message(NO_CHANGE).on(screen);
        screen.assertField("CRDNAME", "OTHER NAME");
        screen.assertField("EXPMON", "01");
        screen.assertField("EXPYEAR", "2027");

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(changed).status("N").on(screen);
        screen.pressFunctionKey("F5");
        saved(changed).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "OTHER NAME", "2027-01-20", "N");
    }

    /**
     * F12 on a validated change entered from the menu, the card deleted meanwhile: the page is
     * that of a shown card all the same, with 'Did not find cards for this search condition':
     * numbers protected, the name and the status of the card as it was fetched, the four fields
     * open. The date shown comes from storage the failed read did not fill. A change validated
     * after that cannot lock the record.
     */
    @TestTemplate
    void f12OnAValidatedChangeOfACardDeletedMeanwhileIsNotFoundButShown(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        deleteCard(CARD_A.number());

        screen.pressFunctionKey("F12");
        showing(CARD_A).expiryNotDefined().message(NOT_FOUND).on(screen);

        screen.fillIn("CRDNAME", "NEW NAME");
        screen.fillIn("CRDSTCD", "N");
        screen.fillIn("EXPMON", "05");
        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        validated(CARD_A).name("NEW NAME").status("N").year("2026").on(screen);
        screen.pressFunctionKey("F5");
        failed(CARD_A).name("NEW NAME").status("N").year("2026").message(NOT_LOCKED).on(screen);
        assertNotOnFile(CARD_A.number());
    }

    /**
     * F12 with nothing touched, and F12 with month 13 typed, on a card deleted meanwhile: the
     * same page with the message the comparison or the edit set before the read: 'No change
     * detected with respect to values fetched.', then the month message.
     */
    @TestTemplate
    void f12OnACardDeletedMeanwhileKeepsTheMessageSetBeforeTheRead(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        deleteCard(CARD_A.number());

        screen.pressFunctionKey("F12");
        showing(CARD_A).expiryNotDefined().message(NO_CHANGE).on(screen);
    }

    /**
     * The same with a refused value typed: month 13 and F12 on a card deleted meanwhile shows
     * the page of a shown card with the month message.
     */
    @TestTemplate
    void f12WithARefusedValueOnACardDeletedMeanwhileKeepsTheMessageOfTheEdit(ScreenTestContext screen)
            throws Exception {
        openCard(screen, CARD_A);
        deleteCard(CARD_A.number());

        screen.fillIn("EXPMON", "13");
        screen.pressFunctionKey("F12");
        showing(CARD_A).expiryNotDefined().message(MONTH_REFUSED).on(screen);
    }

    /**
     * F12 entered from the menu with the card file away: the page of a shown card with the file
     * error message, which replaces the message of the comparison; the name and the status of
     * the card as fetched, the four fields open.
     */
    @TestTemplate
    void f12WithTheCardFileAwayIsAFileErrorOnThePageOfTheCard(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        takeAwayTheCardFile();

        screen.pressFunctionKey("F12");
        showing(CARD_A).expiryNotDefined().fileNotOpen().on(screen);

        screen.fillIn("EXPMON", "13");
        screen.pressFunctionKey("F12");
        showing(CARD_A).expiryNotDefined().fileNotOpen().on(screen);
        putBackTheCardFile(CARDS);
    }

    /**
     * A save: the record is read for update, found unchanged and rewritten: 'Changes committed
     * to database', no message, the six fields as validated and all protected, the second key
     * line dark again.
     */
    @TestTemplate
    void aSaveCommitsTheChangeAndLocksThePage(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);

        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        screen.assertField("INFOMSG", "Changes committed to database");
        screen.assertNoMessage();
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
        assertOtherCardsUnchanged(CARD_A);
    }

    /**
     * The card deleted between the validation and F5: 'Could not lock record for update',
     * 'Changes unsuccessful. Please try again'; the two numbers open again, the four fields as
     * validated and protected; nothing written.
     */
    @TestTemplate
    void aCardDeletedBeforeF5CannotBeLocked(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        deleteCard(CARD_A.number());

        screen.pressFunctionKey("F5");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);
        screen.assertMessage("Could not lock record for update");
        screen.assertField("INFOMSG", "Changes unsuccessful. Please try again");
        assertOnlyThisCardIsGone(CARD_A);
    }

    /**
     * The card file away at F5: the read for update fails the same way: 'Could not lock record
     * for update', the page of a failed save, nothing written.
     */
    @TestTemplate
    void aCardFileThatCannotBeOpenedAtF5CannotBeLocked(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        takeAwayTheCardFile();

        screen.pressFunctionKey("F5");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);
        putBackTheCardFile(CARDS);
        assertOnFile(CARD_A);
    }

    /**
     * The record was changed by someone else between the fetch and F5: nothing is written,
     * 'Record changed by some one else. Please review', and the card is shown again as it is on
     * file now, its four fields open; the validated 'N' is gone.
     */
    @TestTemplate
    void aRecordChangedBySomeoneElseIsNotOverwritten(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        Card theirs = CARD_A.withName("Other Name");
        rewriteCard(theirs);

        screen.pressFunctionKey("F5");
        showing(theirs).message(CHANGED_BY_SOMEONE).on(screen);
        screen.assertMessage("Record changed by some one else. Please review");
        screen.assertField("CRDNAME", "OTHER NAME");
        screen.assertField("CRDSTCD", "Y");
        assertOnFile(theirs);
    }

    /**
     * The change check compares the CVV: a record rewritten with CVV 046 for 045 counts as
     * changed by someone else, although the screen never shows a CVV.
     */
    @TestTemplate
    void aChangedCvvCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withCvv("046"));
    }

    /** The change check compares the name: one more word in it counts as changed by someone else. */
    @TestTemplate
    void aChangedNameCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withName("Immanuel Kessler Jr"));
    }

    /** The change check compares the year of the expiry date. */
    @TestTemplate
    void aChangedYearCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withExpiry("2026-05-20"));
    }

    /**
     * The change check compares the month of the expiry date, even when someone else stored the
     * very month this user validated.
     */
    @TestTemplate
    void aChangedMonthCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withExpiry("2025-06-20"));
    }

    /** The change check compares the day of the expiry date, which the screen never shows. */
    @TestTemplate
    void aChangedDayCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withExpiry("2025-05-21"));
    }

    /** The change check compares the status. */
    @TestTemplate
    void aChangedStatusCountsAsChangedBySomeoneElse(ScreenTestContext screen) throws Exception {
        assertChangeIsNoticed(screen, CARD_A.withStatus("N"));
    }

    /**
     * Card A shown, month 06 validated, the record rewritten by someone else as given, F5:
     * 'Record changed by some one else. Please review', the card shown as it is on file now, and
     * the record exactly as the other user wrote it.
     */
    private static void assertChangeIsNoticed(ScreenTestContext screen, Card theirs) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);
        rewriteCard(theirs);

        screen.pressFunctionKey("F5");
        showing(theirs).message(CHANGED_BY_SOMEONE).on(screen);
        assertOnFile(theirs);
    }

    /**
     * The change check does not compare the account number of the record: card A moved to
     * account 00000000077 by someone else is saved all the same, and the rewrite puts the
     * account number of the page back.
     */
    @TestTemplate
    void anAccountNumberChangedBySomeoneElseIsOverwritten(ScreenTestContext screen) throws Exception {
        assertSavedOver(screen, CARD_A.withAccount("00000000077").record());
    }

    /** The change check ignores the letter case of the name on file: rewritten in upper case, the save goes through. */
    @TestTemplate
    void aNameRewrittenInUpperCaseBySomeoneElseIsNoChange(ScreenTestContext screen) throws Exception {
        assertSavedOver(screen, CARD_A.withName("IMMANUEL KESSLER").record());
    }

    /** Rewritten in lower case, the save goes through as well. */
    @TestTemplate
    void aNameRewrittenInLowerCaseBySomeoneElseIsNoChange(ScreenTestContext screen) throws Exception {
        assertSavedOver(screen, CARD_A.withName("immanuel kessler").record());
    }

    /**
     * The change check does not compare the separators of the date: '2025/05/20' for
     * '2025-05-20' is no change, and the rewrite stores hyphens again.
     */
    @TestTemplate
    void dateSeparatorsRewrittenBySomeoneElseAreNoChange(ScreenTestContext screen) throws Exception {
        assertSavedOver(screen, CARD_A.withExpiry("2025/05/20").record());
    }

    /** The change check does not compare the 59 bytes behind the status: a text put there by someone else is no change. */
    @TestTemplate
    void unusedBytesRewrittenBySomeoneElseAreNoChange(ScreenTestContext screen) throws Exception {
        assertSavedOver(screen, CARD_A.recordWithUnusedBytes("LEFT BEHIND BY ANOTHER PROGRAM"));
    }

    /**
     * Card A shown, month 06 validated, the record rewritten by someone else with these bytes,
     * F5: saved, and the 91 bytes the program writes are its own: card A of account 1 with month
     * 06 and the name as the screen held it.
     */
    private static void assertSavedOver(ScreenTestContext screen, byte[] theirs) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);
        rewriteRecord(CARD_A.number(), theirs);

        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
    }

    /**
     * The rewrite itself is refused although the read for update succeeded and the record was
     * unchanged: with the card file open for reading only, F5 answers 'Update of record failed'
     * and 'Changes unsuccessful. Please try again'; the two numbers are open again, the four
     * fields as validated and protected; the record is as it was. The next key asks for the
     * next card.
     */
    @TestTemplate
    void aRewriteTheFileRefusesIsUpdateOfRecordFailed(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).month("06").on(screen);

        letNobodyWriteTheCardFile();
        try {
            screen.pressFunctionKey("F5");
            failed(CARD_A).month("06").message(UPDATE_FAILED).on(screen);
            screen.assertMessage("Update of record failed");
            screen.pressEnter();
            prompt().on(screen);
        } finally {
            letTheCardFileBeWrittenAgain();
        }
        assertOnFile(CARD_A);

        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
    }

    /**
     * After 'Record changed by some one else. Please review' the conversation goes on from the
     * record as it is now: Enter with nothing touched is no change; the change typed again
     * validates and F5 saves it over the other user's version.
     */
    @TestTemplate
    void afterAChangeBySomeoneElseTheChangeCanBeMadeAgainAndSaved(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        Card theirs = CARD_A.withName("Other Name");
        rewriteCard(theirs);
        screen.pressFunctionKey("F5");
        showing(theirs).message(CHANGED_BY_SOMEONE).on(screen);

        screen.pressEnter();
        showing(theirs).message(NO_CHANGE).on(screen);

        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(theirs).status("N").on(screen);
        screen.pressFunctionKey("F5");
        saved(theirs).status("N").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "OTHER NAME", "2025-05-20", "N");
    }
}
