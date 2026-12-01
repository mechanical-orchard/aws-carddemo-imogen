package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.TestTemplate;

/**
 * Each kind of report requested on Transaction Reports (CORPT00C, option 9 of COMEN01C): the
 * monthly, the yearly and one for a range of dates. Each request is confirmed with Y, answered
 * with its own message, and written to the queue JOBS as the seventeen records of JOB-DATA-1
 * with its two dates. At 15 January 2024 the monthly report runs from 2024-01-01 to 2024-01-31
 * and the yearly from 2024-01-01 to 2024-12-31.
 */
@ScreenTest(config = HarnessConfig.class)
class ReportsJourneyTest extends Journey {

    /** The word with which three records of the deck name the parts of the job. */
    private static final String JOB_PART = "STEP";

    /** The records of one report as the queue holds them, each without the spaces that fill it and ended by a line feed. */
    private static String deck(String start, String end) {
        return "//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,\n"
                + "// NOTIFY=&SYSUID\n"
                + "//*\n"
                + "//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')\n"
                + "//*\n"
                + "//" + JOB_PART + "10 EXEC PROC=TRANREPT\n"
                + "//*\n"
                + "//" + JOB_PART + "05R.SYMNAMES DD *\n"
                + "TRAN-CARD-NUM,263,16,ZD\n"
                + "TRAN-PROC-DT,305,10,CH\n"
                + "PARM-START-DATE,C'" + start + "'\n"
                + "PARM-END-DATE,C'" + end + "'\n"
                + "/*\n"
                + "//" + JOB_PART + "10R.DATEPARM DD *\n"
                + start + " " + end + "\n"
                + "/*\n"
                + "/*EOF\n";
    }

    /** What the queue JOBS holds now. */
    private static String queue() {
        Path file = dataDir().resolve("JOBS.queue");
        try {
            return Files.isRegularFile(file) ? new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Sends the request typed, which is answered with the question, and confirms it with Y. */
    private static void confirm(ScreenTestContext screen, String kindField, String question, String submitted) {
        screen.pressEnter();
        screen.assertScreenId("CORPT00C");
        show(screen, kindField, "X");
        message(screen, question);

        screen.fillIn("CONFIRM", "Y");
        screen.pressEnter();
        screen.assertScreenId("CORPT00C");
        show(screen, "MONTHLY", "");
        show(screen, "YEARLY", "");
        show(screen, "CUSTOM", "");
        show(screen, "SDTMM", "");
        show(screen, "EDTYYYY", "");
        show(screen, "CONFIRM", "");
        message(screen, submitted);
    }

    /**
     * The three reports are requested one after the other; nothing is written before the first
     * confirmation, and afterwards the queue holds the three decks in the order submitted, the
     * third with the dates typed, 2022-03-07 to 2023-11-30. F3 returns to the main menu.
     */
    @TestTemplate
    void eachKindOfReportIsConfirmedAndSubmitted(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "09", "CORPT00C", "CR00");
        message(screen, "");
        assertEquals("", queue(), "the queue JOBS before any request");

        screen.fillIn("MONTHLY", "X");
        confirm(screen, "MONTHLY", "Please confirm to print the Monthly report...",
                "Monthly report submitted for printing ...");
        assertEquals(deck("2024-01-01", "2024-01-31"), queue(), "the queue JOBS");

        screen.fillIn("YEARLY", "X");
        confirm(screen, "YEARLY", "Please confirm to print the Yearly report...",
                "Yearly report submitted for printing ...");

        screen.fillIn("CUSTOM", "X");
        screen.fillIn("SDTMM", "03");
        screen.fillIn("SDTDD", "07");
        screen.fillIn("SDTYYYY", "2022");
        screen.fillIn("EDTMM", "11");
        screen.fillIn("EDTDD", "30");
        screen.fillIn("EDTYYYY", "2023");
        confirm(screen, "CUSTOM", "Please confirm to print the Custom report...",
                "Custom report submitted for printing ...");
        assertEquals(
                deck("2024-01-01", "2024-01-31") + deck("2024-01-01", "2024-12-31") + deck("2022-03-07", "2023-11-30"),
                queue(), "the queue JOBS");

        press(screen, "F3", "COMEN01C", "CM00");
        message(screen, "");
    }
}
