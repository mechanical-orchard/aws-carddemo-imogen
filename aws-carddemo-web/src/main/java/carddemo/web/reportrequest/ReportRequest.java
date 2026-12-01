package carddemo.web.reportrequest;

import carddemo.web.fieldrules.DateCheck;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Submits the job that prints a transaction report, for the current month, the current year or a
 * range of dates the user types. Replaces program CORPT00C (transaction CR00) together with
 * {@link ReportRequestController}. The screen prints no report itself: it writes the lines of
 * the job to the queue of submitted jobs. It reads and writes no record file.
 *
 * <p>Nothing is remembered between two key presses. Every Enter is handled from the ten fields
 * that come back with the page: the screen does not know that it asked for a confirmation, which
 * report was chosen or that a job was submitted. A field the screen does not change is shown
 * again as the user typed it.
 *
 * <p>A page shows at most one message: the first check that fails ends the request, and no
 * later check runs.
 */
@Component
class ReportRequest {

    private static final Logger log = LoggerFactory.getLogger(ReportRequest.class);

    /** The line that ends the job; nothing is written after it. */
    private static final String END_OF_JOB = "/*EOF";

    /** The word the names of the job's steps begin with. */
    private static final String STEP = "STEP";

    /** Every line of the job is written as a record of this many characters. */
    private static final int JOB_LINE_LENGTH = 80;

    private final SubmittedJobs jobs;
    private final Clock clock;

    ReportRequest(SubmittedJobs jobs, Clock clock) {
        this.jobs = jobs;
        this.clock = clock;
    }

    /** Shows the empty form to a user arriving from another screen, with the cursor in the monthly report. */
    void showOnArrival(ReportRequestForm form, ScreenPage page) {
        page.cursor(form.monthly);
    }

    /**
     * Handles any key but Enter and F3: the form is shown as it came in, with the invalid-key
     * message and the cursor in the monthly report. Nothing is checked and nothing is written.
     * Clear, PA1 and PA2 bring no fields with them, so the form is shown empty.
     */
    void rejectKey(ReportRequestForm form, ScreenPage page) {
        page.cursor(form.monthly).message(Message.INVALID_KEY);
        showAsTyped(form);
    }

    /**
     * Handles Enter: works out which report is asked for and its dates, then submits its job
     * once the user has confirmed. The first of the three choice fields that is not blank
     * chooses the report, in the order monthly, yearly, custom; what it holds does not matter and
     * the others are not looked at. With all three blank a report type is asked for, and neither
     * the dates nor the confirmation are read. Each Enter leaves one line in the log.
     *
     * <ul>
     *   <li>Monthly: from the first to the last day of the current month.
     *   <li>Yearly: from January 1 to December 31 of the current year.
     *   <li>Custom: the two dates typed, once they pass every check.
     * </ul>
     *
     * The six date fields are not read for a monthly or a yearly report.
     */
    void requestReport(ReportRequestForm form, ScreenPage page) {
        log.info("PROCESS ENTER KEY");

        if (!Field.isBlank(form.monthly.typed())) {
            LocalDate today = LocalDate.now(clock);
            LocalDate firstOfMonth = today.withDayOfMonth(1);
            LocalDate lastOfMonth = firstOfMonth.plusMonths(1).minusDays(1);
            showAsTyped(form);
            submitIfConfirmed("Monthly", StoredDate.of(firstOfMonth), StoredDate.of(lastOfMonth), form, page);
        } else if (!Field.isBlank(form.yearly.typed())) {
            LocalDate today = LocalDate.now(clock);
            showAsTyped(form);
            submitIfConfirmed("Yearly", StoredDate.of(today.withDayOfYear(1)),
                    StoredDate.of(LocalDate.of(today.getYear(), 12, 31)), form, page);
        } else if (!Field.isBlank(form.custom.typed())) {
            requestCustomReport(form, page);
        } else {
            page.cursor(form.monthly).message(Message.error("Select a report type to print report..."));
            showAsTyped(form);
        }
    }

    /**
     * Checks the two dates of a custom report and, when they pass, submits its job once the user
     * has confirmed.
     *
     * <ol>
     *   <li>The six date fields are tested for being blank, in the order of the page. The first
     *       blank one gets the error, and the form is shown as it came in.
     *   <li>All six are then read as numbers and shown as two or four digits, before any is
     *       checked: every later error is shown with the digits.
     *   <li>The checks follow in this order: start month above 12, start day above 31, start
     *       year, end month, end day, end year, then the start date and the end date each as a
     *       whole. A date rejected as a whole puts the cursor in its month. The two dates are not
     *       compared with each other or with today.
     * </ol>
     *
     * The tests for a field that is not numeric, and the two messages about a year, can never
     * be reached: reading a field as a number always leaves digits in it. They are kept as in the
     * original.
     */
    private void requestCustomReport(ReportRequestForm form, ScreenPage page) {
        showAsTyped(form);
        Field blank = form.dateFields().stream().filter(f -> Field.isBlank(f.typed())).findFirst().orElse(null);
        if (blank != null) {
            page.cursor(blank).message(Message.error(dateFieldName(form, blank) + " can NOT be empty..."));
            return;
        }

        String startMonth = showAsDigits(form.startMonth);
        String startDay = showAsDigits(form.startDay);
        String startYear = showAsDigits(form.startYear);
        String endMonth = showAsDigits(form.endMonth);
        String endDay = showAsDigits(form.endDay);
        String endYear = showAsDigits(form.endYear);

        StoredDate startDate = StoredDate.ofParts(startYear, startMonth, startDay);
        StoredDate endDate = StoredDate.ofParts(endYear, endMonth, endDay);

        if (!Field.isNumeric(startMonth) || startMonth.compareTo("12") > 0) {
            page.cursor(form.startMonth).message(Message.error("Start Date - Not a valid Month..."));
        } else if (!Field.isNumeric(startDay) || startDay.compareTo("31") > 0) {
            page.cursor(form.startDay).message(Message.error("Start Date - Not a valid Day..."));
        } else if (!Field.isNumeric(startYear)) {
            page.cursor(form.startYear).message(Message.error("Start Date - Not a valid Year..."));
        } else if (!Field.isNumeric(endMonth) || endMonth.compareTo("12") > 0) {
            page.cursor(form.endMonth).message(Message.error("End Date - Not a valid Month..."));
        } else if (!Field.isNumeric(endDay) || endDay.compareTo("31") > 0) {
            page.cursor(form.endDay).message(Message.error("End Date - Not a valid Day..."));
        } else if (!Field.isNumeric(endYear)) {
            page.cursor(form.endYear).message(Message.error("End Date - Not a valid Year..."));
        } else if (!DateCheck.accepts(startDate)) {
            page.cursor(form.startMonth).message(Message.error("Start Date - Not a valid date..."));
        } else if (!DateCheck.accepts(endDate)) {
            page.cursor(form.endMonth).message(Message.error("End Date - Not a valid date..."));
        } else {
            submitIfConfirmed("Custom", startDate, endDate, form, page);
        }
    }

    /** How the messages name a date field: the date, then the part of it. */
    private static String dateFieldName(ReportRequestForm form, Field field) {
        int at = form.dateFields().indexOf(field);
        return (at < 3 ? "Start Date - " : "End Date - ") + List.of("Month", "Day", "Year").get(at % 3);
    }

    /**
     * Reads a typed date part as a number and shows it in its field as digits, as many as the
     * field has characters. The sign and any decimals are dropped.
     *
     * @return the digits now shown
     */
    private static String showAsDigits(Field field) {
        String digits = RecordCodec.digits(TypedNumber.wholePartOf(field.typed()).toString(), field.getLength());
        field.show(digits);
        return digits;
    }

    /**
     * Reads the confirmation and acts on it. This happens only once a report is chosen and its
     * dates are accepted:
     *
     * <ul>
     *   <li>blank: the user is asked to confirm, with the report named and the cursor in the
     *       confirmation;
     *   <li>{@code Y} or {@code y}: the lines of the job are written to the queue. When all are
     *       written, the ten fields are blanked and the screen's one green message says the
     *       report was submitted;
     *   <li>{@code N} or {@code n}: the ten fields are blanked and the form is shown with no
     *       message; nothing is written;
     *   <li>any other character: rejected, with the character in the message and the cursor in
     *       the confirmation.
     * </ul>
     *
     * Otherwise the form is shown unchanged: as it came in, the dates of a custom report as
     * digits.
     *
     * @param reportName Monthly, Yearly or Custom
     */
    private void submitIfConfirmed(String reportName, StoredDate startDate, StoredDate endDate,
            ReportRequestForm form, ScreenPage page) {
        String confirmation = form.confirmation.typed();
        if (Field.isBlank(confirmation)) {
            page.cursor(form.confirmation)
                    .message(Message.error("Please confirm to print the " + reportName + " report..."));
        } else if (confirmation.equals("Y") || confirmation.equals("y")) {
            SubmittedJobs.WriteResult written = writeJob(startDate, endDate);
            if (written.isWritten()) {
                blankAllFields(form, page);
                page.message(Message.success(reportName + " report submitted for printing ..."));
            } else {
                page.cursor(form.monthly).message(Message.error("Unable to Write TDQ (JOBS)..."));
            }
        } else if (confirmation.equals("N") || confirmation.equals("n")) {
            blankAllFields(form, page);
        } else {
            page.cursor(form.confirmation)
                    .message(Message.error("\"" + confirmation + "\" is not a valid value to confirm..."));
        }
    }

    /**
     * Writes the lines of the job to the queue one by one, in order, up to and including the
     * line that ends the job. The first line that cannot be written stops the writing: the
     * queue's response and reason codes go to the log, and the lines written before stay in the
     * queue. Nothing is taken back and no end is written.
     *
     * @return the result of the last write: written when the whole job is in the queue
     */
    private SubmittedJobs.WriteResult writeJob(StoredDate startDate, StoredDate endDate) {
        return jobs.withoutOtherWriters(() -> {
            SubmittedJobs.WriteResult written = new SubmittedJobs.WriteResult(0, 0);
            for (String jobLine : jobLines(startDate, endDate)) {
                String paddedLine = RecordCodec.text(jobLine, JOB_LINE_LENGTH);
                written = jobs.append(paddedLine);
                if (!written.isWritten()) {
                    log.info(String.format(Locale.ROOT, "RESP:%09dREAS:%09d", written.responseCode(),
                            written.reasonCode()));
                    break;
                }
                if (jobLine.equals(END_OF_JOB) || paddedLine.isBlank()) {
                    break;
                }
            }
            return written;
        });
    }

    /**
     * The job that runs the batch procedure TRANREPT, with the two dates of the report as
     * parameters of its sort and of its report step. Everything but the dates is fixed text;
     * nothing of the user or of the form is in it.
     */
    private static List<String> jobLines(StoredDate startDate, StoredDate endDate) {
        return List.of(
                "//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,",
                "// NOTIFY=&SYSUID",
                "//*",
                "//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')",
                "//*",
                "//" + STEP + "10 EXEC PROC=TRANREPT",
                "//*",
                "//" + STEP + "05R.SYMNAMES DD *",
                "TRAN-CARD-NUM,263,16,ZD",
                "TRAN-PROC-DT,305,10,CH",
                "PARM-START-DATE,C'" + startDate.text() + "'",
                "PARM-END-DATE,C'" + endDate.text() + "'",
                "/*",
                "//" + STEP + "10R.DATEPARM DD *",
                startDate.text() + " " + endDate.text(),
                "/*",
                END_OF_JOB);
    }

    /** Blanks the ten fields and puts the cursor in the monthly report. */
    private static void blankAllFields(ReportRequestForm form, ScreenPage page) {
        page.cursor(form.monthly);
        form.fields().forEach(field -> field.show(" ".repeat(field.getLength())));
    }

    /** Shows every field as it came in, character for character. */
    private static void showAsTyped(ReportRequestForm form) {
        form.fields().forEach(field -> field.show(field.typed()));
    }
}
