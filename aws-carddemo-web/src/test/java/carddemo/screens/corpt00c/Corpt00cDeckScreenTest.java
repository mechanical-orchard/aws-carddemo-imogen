package carddemo.screens.corpt00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the report form writes (CORPT00C SUBMIT-JOB-TO-INTRDR and WIRTE-JOBSUB-TDQ): for every
 * confirmed request the seventeen records of the job deck go to the queue JOBS, one behind the
 * other, with the two dates of the report in records 11, 12 and 15; every other answer writes
 * nothing; a queue that cannot be written is answered on the form, and one that fills up in the
 * middle of a deck keeps the records it took; and no record file is read or changed.
 */
@ScreenTest(config = HarnessConfig.class)
class Corpt00cDeckScreenTest extends Corpt00cConversation {

    /**
     * The monthly deck at 15 January 2024: seventeen records in the order of JOB-DATA-1, the
     * first the JOB card, the last '/*EOF' with nothing behind it; record 11
     * PARM-START-DATE,C'2024-01-01', record 12 PARM-END-DATE,C'2024-01-31', record 15 the two
     * dates with one space between them.
     */
    @TestTemplate
    void aMonthlyReportWritesTheSeventeenRecordsOfTheDeck(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
        List<String> records = queue().lines().toList();
        assertEquals(17, records.size(), "records in the queue");
        assertEquals("//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,", records.get(0), "record 1");
        assertEquals("// NOTIFY=&SYSUID", records.get(1), "record 2");
        assertEquals("//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')", records.get(3), "record 4");
        assertEquals("TRAN-CARD-NUM,263,16,ZD", records.get(8), "record 9");
        assertEquals("TRAN-PROC-DT,305,10,CH", records.get(9), "record 10");
        assertEquals("PARM-START-DATE,C'2024-01-01'", records.get(10), "record 11");
        assertEquals("PARM-END-DATE,C'2024-01-31'", records.get(11), "record 12");
        assertEquals("/*", records.get(12), "record 13");
        assertEquals("2024-01-01 2024-01-31", records.get(14), "record 15");
        assertEquals("/*", records.get(15), "record 16");
        assertEquals("/*EOF", records.get(16), "record 17");
        assertEquals(341, queue().length(), "bytes in the queue file");
    }

    /**
     * The yearly deck at 15 January 2024 runs from the first to the last day of the year: record
     * 11 PARM-START-DATE,C'2024-01-01', record 12 PARM-END-DATE,C'2024-12-31', record 15
     * '2024-01-01 2024-12-31'.
     */
    @TestTemplate
    void aYearlyReportWritesTheDeckForTheWholeYear(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.yearly("X").confirm("Y"));

        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(YEARLY_DECK);
        List<String> records = queue().lines().toList();
        assertEquals("PARM-START-DATE,C'2024-01-01'", records.get(10), "record 11");
        assertEquals("PARM-END-DATE,C'2024-12-31'", records.get(11), "record 12");
        assertEquals("2024-01-01 2024-12-31", records.get(14), "record 15");
    }

    /**
     * The custom deck carries the two typed dates as year, month and day with leading zeros: a
     * start of 3/7/2022 and an end of 11/30/2023 give PARM-START-DATE,C'2022-03-07',
     * PARM-END-DATE,C'2023-11-30' and '2022-03-07 2023-11-30'; the fourteen other records are
     * those of every deck.
     */
    @TestTemplate
    void aCustomReportWritesTheDeckWithTheTypedDates(ScreenTestContext screen) {
        openForm(screen);

        enter(screen, BLANK.custom("X").start("3", "7", "2022").end("11", "30", "2023").confirm("Y"));

        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(deck("2022-03-07", "2023-11-30"));
        List<String> records = queue().lines().toList();
        assertEquals(17, records.size(), "records in the queue");
        assertEquals("PARM-START-DATE,C'2022-03-07'", records.get(10), "record 11");
        assertEquals("PARM-END-DATE,C'2023-11-30'", records.get(11), "record 12");
        assertEquals("2022-03-07 2023-11-30", records.get(14), "record 15");
    }

    /**
     * Nothing is written until the Enter that carries Y, and each deck has its own dates: the
     * prompt writes nothing; then a monthly, a custom and a yearly report, each confirmed, leave
     * three decks in the order submitted, the third with nothing of the second.
     */
    @TestTemplate
    void nothingIsWrittenBeforeTheConfirmationAndEachDeckCarriesItsOwnDates(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X"));
        assertForm(screen, BLANK.monthly("X"), CONFIRM_MONTHLY);
        assertQueueHoldsNothing();

        enter(screen, BLANK.confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);

        enter(screen, BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK, deck("2022-03-07", "2023-11-30"));

        enter(screen, BLANK.yearly("X").confirm("Y"));
        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK, deck("2022-03-07", "2023-11-30"), YEARLY_DECK);
    }

    /**
     * Every confirmed Enter is a submission of its own: the same monthly request confirmed
     * twice writes two identical decks, thirty-four records, one behind the other.
     */
    @TestTemplate
    void theSameRequestConfirmedTwiceWritesTwoDecks(ScreenTestContext screen) {
        openForm(screen);
        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK, MONTHLY_DECK);
        assertEquals(34, queue().lines().count(), "records in the queue");
    }

    /**
     * The queue is never read or rewritten: a deck another submission left in it stays as it is,
     * first, and the new deck is written behind it.
     */
    @TestTemplate
    void aDeckIsWrittenBehindWhatTheQueueAlreadyHolds(ScreenTestContext screen) {
        openForm(screen);
        queueAlreadyHolds(deck("2019-06-01", "2019-06-30"));

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(deck("2019-06-01", "2019-06-30"), MONTHLY_DECK);
    }

    /**
     * Records a broken submission left in the queue are not taken back and get no end mark: with
     * the first five records of a deck in the queue, a confirmed request writes a whole deck
     * behind them.
     */
    @TestTemplate
    void aWholeDeckIsWrittenBehindTheRecordsOfABrokenSubmission(ScreenTestContext screen) {
        openForm(screen);
        String firstFiveRecords = String.join("\n", MONTHLY_DECK.lines().limit(5).toList()) + "\n";
        queueAlreadyHolds(firstFiveRecords);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(firstFiveRecords, MONTHLY_DECK);
        assertEquals(22, queue().lines().count(), "records in the queue");
    }

    /**
     * A queue that takes five records and then is full: the sixth record of the deck is refused
     * with 'Unable to Write TDQ (JOBS)...', the X and the Y still in their fields. The five
     * records written before it stay in the queue, in order, with no end mark behind them, and
     * no record after the sixth is tried. Enter again, the queue still full, is refused again
     * and writes nothing. Once the queue has room, Enter with nothing touched writes the whole
     * deck from its first record behind the five.
     */
    @TestTemplate
    void aQueueThatFillsUpAfterFiveRecordsKeepsThemAndRefusesTheRequest(ScreenTestContext screen) {
        String firstFive = "//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,\n"
                + "// NOTIFY=&SYSUID\n"
                + "//*\n"
                + "//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')\n"
                + "//*\n";
        openForm(screen);
        try {
            leaveRoomFor(queueFile(), firstFive);

            enter(screen, BLANK.monthly("X").confirm("Y"));
            assertForm(screen, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
            assertFilledWith(queueFile(), firstFive);

            screen.pressEnter();
            assertForm(screen, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
            assertFilledWith(queueFile(), firstFive);

            makeQueueWritable();
            queueAlreadyHolds(firstFive);
            screen.pressEnter();
            assertForm(screen, BLANK, MONTHLY_SUBMITTED);
            assertQueueHolds(firstFive, MONTHLY_DECK);
            assertEquals(22, queue().lines().count(), "records in the queue");
        } finally {
            removeIfFull(queueFile());
        }
    }

    /**
     * A queue with room for every record but the last: the sixteen records before the end mark
     * are written, '/*EOF' is refused, and the answer is 'Unable to Write TDQ (JOBS)...' and
     * not the submitted message. The dates of the custom report, which the deck already
     * carries in records 11, 12 and 15, come back as two and four digits with the X and the Y.
     */
    @TestTemplate
    void aQueueThatIsFullBeforeTheEndMarkRefusesTheRequest(ScreenTestContext screen) {
        String allButTheEndMark = firstRecords(deck("2022-03-07", "2023-11-30"), 16);
        assertEquals(deck("2022-03-07", "2023-11-30"), allButTheEndMark + "/*EOF\n", "the deck ends with its end mark");
        openForm(screen);
        try {
            leaveRoomFor(queueFile(), allButTheEndMark);

            enter(screen, BLANK.custom("X").start("3", "7", "2022").end("11", "30", "2023").confirm("y"));

            assertForm(screen, BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("y"),
                    UNABLE_TO_WRITE);
            assertFilledWith(queueFile(), allButTheEndMark);
            assertEquals("2022-03-07 2023-11-30\n/*\n", endOf(queueFile(), 25), "the last records the queue took");
        } finally {
            removeIfFull(queueFile());
        }
        assertQueueHoldsNothing();
    }

    /**
     * A queue that is full before the first record: the JOB card is refused, nothing of the
     * deck is written, and the yearly request stays on the screen with 'Unable to Write TDQ
     * (JOBS)...'.
     */
    @TestTemplate
    void aQueueThatIsFullTakesNoRecordOfTheDeck(ScreenTestContext screen) {
        openForm(screen);
        try {
            leaveRoomFor(queueFile(), "");

            enter(screen, BLANK.yearly("X").confirm("Y"));

            assertForm(screen, BLANK.yearly("X").confirm("Y"), UNABLE_TO_WRITE);
            assertFilledWith(queueFile(), "");
            assertEquals("\0\0\0\0\0\0\0\0", endOf(queueFile(), 8), "nothing was written into the full queue");
        } finally {
            removeIfFull(queueFile());
        }
        assertQueueHoldsNothing();
    }

    /**
     * The answers that write nothing, one conversation through all of them: the arrival, no
     * type, an invalid key, Clear, an empty date, a wrong month, a date no calendar has, the
     * prompt, a refused confirmation, N, and F3. The queue holds nothing at the end.
     */
    @TestTemplate
    void noAnswerButAConfirmedRequestWritesToTheQueue(ScreenTestContext screen) {
        openForm(screen);

        screen.pressEnter();
        assertForm(screen, BLANK, SELECT_A_TYPE);
        screen.pressFunctionKey("F7");
        assertForm(screen, BLANK, INVALID_KEY);
        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        enter(screen, BLANK.custom("X"));
        assertForm(screen, BLANK.custom("X"), START_MONTH_EMPTY);
        enter(screen, BLANK.start("13", "01", "2024").end("01", "31", "2024"));
        assertForm(screen, CUSTOM_JANUARY.start("13", "01", "2024"), START_MONTH_INVALID);
        enter(screen, BLANK.start("02", "30", ""));
        assertForm(screen, CUSTOM_JANUARY.start("02", "30", "2024"), START_DATE_INVALID);
        enter(screen, BLANK.start("01", "01", ""));
        assertForm(screen, CUSTOM_JANUARY, CONFIRM_CUSTOM);
        enter(screen, BLANK.confirm("Q"));
        assertForm(screen, CUSTOM_JANUARY.confirm("Q"), notAValidConfirmation("Q"));
        enter(screen, BLANK.confirm("N"));
        assertForm(screen, BLANK, NO_MESSAGE);
        assertQueueHoldsNothing();

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);
        assertQueueHoldsNothing();
    }

    /**
     * No record file plays a part: with the transaction file empty the monthly report is
     * submitted with the same deck, and no record of any file has changed.
     */
    @TestTemplate
    void anEmptyTransactionFileChangesNothing(ScreenTestContext screen) {
        reseed(Corpt00cConversation::usersAndAccount);
        Map<String, Map<String, String>> before = recordFiles();
        assertEquals(Map.of(), before.get("TRANSACT"), "the transaction file is empty");
        openForm(screen);

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
        assertRecordFilesAre(before);
    }

    /**
     * With transactions on file, one of them a credit of 99,999,999.99, a submission reads and
     * changes none of them: the six record files are byte for byte what they were.
     */
    @TestTemplate
    void aSubmissionLeavesEveryRecordFileAsItWas(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = recordFiles();
        assertEquals(2, before.get("TRANSACT").size(), "transactions on file");
        openForm(screen);

        enter(screen, BLANK.yearly("X").confirm("Y"));
        assertForm(screen, BLANK, YEARLY_SUBMITTED);
        enter(screen, CUSTOM_JANUARY.confirm("Y"));
        assertForm(screen, BLANK, CUSTOM_SUBMITTED);

        assertQueueHolds(YEARLY_DECK, deck("2024-01-01", "2024-01-31"));
        assertRecordFilesAre(before);
    }

    /**
     * A queue that cannot be written: 'Unable to Write TDQ (JOBS)...' on the form, the X and
     * the Y still in their fields, nothing in the queue.
     */
    @TestTemplate
    void aQueueThatCannotBeWrittenIsAnsweredOnTheFormWithTheFieldsKept(ScreenTestContext screen) {
        openForm(screen);
        makeQueueUnwritable();

        enter(screen, BLANK.monthly("X").confirm("Y"));

        assertForm(screen, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
        makeQueueWritable();
        assertQueueHoldsNothing();
    }

    /**
     * The same for a yearly and for a custom report; the dates of the custom report, which had
     * passed every check by then, come back as two and four digits.
     */
    @TestTemplate
    void aQueueThatCannotBeWrittenKeepsTheConvertedDatesOfACustomReport(ScreenTestContext screen) {
        openForm(screen);
        makeQueueUnwritable();

        enter(screen, BLANK.yearly("X").confirm("y"));
        assertForm(screen, BLANK.yearly("X").confirm("y"), UNABLE_TO_WRITE);

        enterAnew(screen, BLANK.custom("X").start("3", "7", "2022").end("11", "30", "2023").confirm("Y"));
        assertForm(screen, BLANK.custom("X").start("03", "07", "2022").end("11", "30", "2023").confirm("Y"),
                UNABLE_TO_WRITE);
        makeQueueWritable();
        assertQueueHoldsNothing();
    }

    /**
     * After the refusal the request still stands on the screen: once the queue can be written,
     * Enter with nothing touched writes the whole deck from its first record and answers with
     * the submitted message.
     */
    @TestTemplate
    void enterAgainSubmitsOnceTheQueueCanBeWritten(ScreenTestContext screen) {
        openForm(screen);
        makeQueueUnwritable();
        enter(screen, BLANK.monthly("X").confirm("Y"));
        assertForm(screen, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
        screen.pressEnter();
        assertForm(screen, BLANK.monthly("X").confirm("Y"), UNABLE_TO_WRITE);
        makeQueueWritable();

        screen.pressEnter();

        assertForm(screen, BLANK, MONTHLY_SUBMITTED);
        assertQueueHolds(MONTHLY_DECK);
    }
}
