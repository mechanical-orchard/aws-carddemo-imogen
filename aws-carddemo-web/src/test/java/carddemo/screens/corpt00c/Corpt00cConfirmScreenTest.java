package carddemo.screens.corpt00c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The confirmation of a report (CORPT00C SUBMIT-JOB-TO-INTRDR): blank asks, Y or y writes the
 * deck, N or n drops the request without a word, and any other character is refused with the
 * character in the message.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cConfirmScreenTest extends Corpt00cConversation {

    /**
     * A monthly report with the confirmation blank: 'Please confirm to print the Monthly
     * report...', the X kept, nothing written.
     */
    @TestTemplate
    void aBlankConfirmationAsksAboutTheMonthlyReport(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X"));

        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertQueueHoldsNothing();
    }

    /** A yearly report with the confirmation blank: 'Please confirm to print the Yearly report...'. */
    @TestTemplate
    void aBlankConfirmationAsksAboutTheYearlyReport(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.yearly("X"));

        assertForm(screen, BLANK.yearly("X"), CONFIRM_YEARLY);
        assertQueueHoldsNothing();
    }

    /**
     * A custom report with a valid range and the confirmation blank: 'Please confirm to print
     * the Custom report...', the type and the six date fields kept.
     */
    @TestTemplate
    void aBlankConfirmationAsksAboutTheCustomReport(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY);

        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);
        assertQueueHoldsNothing();
    }

    /**
     * The confirmation blank in any form asks again: a typed space, a Y overtyped with a space
     * and a Y typed and erased each get the prompt with the field blank, and nothing is
     * written.
     */
    @TestTemplate
    void theConfirmationBlankInAnyFormAsksAgain(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm(" "));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        screen.fillIn("CONFIRM", "Y");
        screen.clearField("CONFIRM");
        screen.pressEnter();
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        screen.fillIn("CONFIRM", "Y");
        Keys.eraseEof(screen, "CONFIRM");
        screen.pressEnter();
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertQueueHoldsNothing();
    }

    /**
     * A choice and its confirmation may come with the same Enter: X and Y typed on the blank
     * form submit the monthly report at once, with no prompt before.
     */
    @TestTemplate
    void aMonthlyReportConfirmedInTheSameEnterIsSubmittedAtOnce(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /** A yearly report confirmed with a small y in the same Enter is submitted at once. */
    @TestTemplate
    void aYearlyReportConfirmedWithASmallYInTheSameEnterIsSubmittedAtOnce(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.yearly("X").confirm("y"));

        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(YEARLY_DECK);
    }

    /** A custom report with a valid range confirmed in the same Enter is submitted at once. */
    @TestTemplate
    void aCustomReportConfirmedInTheSameEnterIsSubmittedAtOnce(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2024-01-01", "2024-01-31"));
    }

    /**
     * Y after the prompt submits: 'Monthly report submitted for printing ...', all ten fields
     * blank, the confirmation too, and the queue holds the monthly deck.
     */
    @TestTemplate
    void yAfterThePromptSubmitsTheMonthlyReport(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        enter(screen, BLANK.confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /** A small y after the prompt submits as Y does. */
    @TestTemplate
    void aSmallYAfterThePromptSubmitsTheMonthlyReport(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        enter(screen, BLANK.confirm("y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }

    /**
     * N drops a monthly request: all ten fields blank, no message at all, nothing written; the
     * next Enter finds no type.
     */
    @TestTemplate
    void nDropsAMonthlyRequestWithoutAMessage(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm("N"));
        assertForm(screen, BLANK, NO_MESSAGE);
        assertQueueHoldsNothing();

        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
    }

    /** A small n drops a yearly request, and the start month typed beside it goes too. */
    @TestTemplate
    void aSmallNDropsAYearlyRequestAndTheDateTypedBesideIt(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.yearly("X").start("07", "", "").confirm("n"));

        assertForm(screen, BLANK, NO_MESSAGE);
        assertQueueHoldsNothing();
    }

    /** N drops a custom request with a valid range: type, dates and confirmation are gone, no message. */
    @TestTemplate
    void nDropsACustomRequestAndItsDates(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, CUSTOM_JANUARY.confirm("N"));

        assertForm(screen, BLANK, NO_MESSAGE);
        assertQueueHoldsNothing();
    }

    /** N after the prompt drops the request the prompt was about. */
    @TestTemplate
    void nAfterThePromptDropsTheRequest(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);

        enter(screen, BLANK.confirm("N"));

        assertForm(screen, BLANK, NO_MESSAGE);
        assertQueueHoldsNothing();
    }

    /**
     * Any other character in the confirmation is refused with the character between double
     * quotes: Q, 1, 0, ?, a double quote, a less-than sign and J each get their own message, the
     * character and the type kept, nothing written.
     */
    @TestTemplate
    void anyOtherCharacterIsRefusedWithTheCharacterInTheMessage(ScreenTestContext screen) {
        openForm(screen);

        for (String character : List.of("Q", "1", "0", "?", "\"", "<", "J")) {
            enter(screen, BLANK.monthly("X").confirm(character));
            assertForm(screen, BLANK.monthly("X").confirm(character), notAValidConfirmation(character));
        }
        assertQueueHoldsNothing();
    }

    /** The whole text of the refusal, written out for a Q: '"Q" is not a valid value to confirm...'. */
    @TestTemplate
    void aQIsNotAValidValueToConfirm(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm("Q"));

        assertForm(screen, BLANK.monthly("X").confirm("Q"), "\"Q\" is not a valid value to confirm...");
        assertQueueHoldsNothing();
    }

    /** The same refusal for a yearly report. */
    @TestTemplate
    void aRefusedConfirmationOfAYearlyReport(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.yearly("X").confirm("Z"));

        assertForm(screen, BLANK.yearly("X").confirm("Z"), "\"Z\" is not a valid value to confirm...");
        assertQueueHoldsNothing();
    }

    /**
     * The same refusal for a custom report, whose dates had passed every check by then: they
     * come back as two and four digits with leading zeros.
     */
    @TestTemplate
    void aRefusedConfirmationOfACustomReportShowsTheDatesConverted(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("3", "7", "2022").end("11", "30", "2023").confirm("k"));

        assertForm(screen, BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("k"),
                "\"k\" is not a valid value to confirm...");
        assertQueueHoldsNothing();
    }

    /**
     * The confirmation is compared as typed and nothing else stands for yes: S, J, O, T and 1
     * are refused and write nothing.
     */
    @TestTemplate
    void nothingButYAndNInEitherCaseIsAnAnswer(ScreenTestContext screen) {
        openForm(screen);

        for (String character : List.of("S", "J", "O", "T", "1")) {
            enter(screen, BLANK.monthly("X").confirm(character));
            assertForm(screen, BLANK.monthly("X").confirm(character), notAValidConfirmation(character));
        }
        assertQueueHoldsNothing();
    }

    /**
     * A refused confirmation overtyped with Y submits: after '"Q" is not a valid value to
     * confirm...' the Y in the same field writes the deck.
     */
    @TestTemplate
    void aRefusedConfirmationOvertypedWithYSubmits(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").confirm("Q"));
        assertForm(screen, BLANK.monthly("X").confirm("Q"), notAValidConfirmation("Q"));

        enter(screen, BLANK.confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }
}
