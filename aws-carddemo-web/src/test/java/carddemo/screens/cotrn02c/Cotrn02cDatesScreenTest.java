package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The two dates of the transaction (COTRN02C VALIDATE-INPUT-DATA-FIELDS and the date routine
 * CSUTLDTC): each must have the form YYYY-MM-DD, judged character by character as typed, and
 * each is then given to the date routine, whose refusals are answered with 'Not a valid
 * date...' except the one for a day before 15 October 1582. Nothing else is asked of a date.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cDatesScreenTest extends Cotrn02cConversation {

    /**
     * A date that has not the form YYYY-MM-DD is refused with 'Orig Date should be in format
     * YYYY-MM-DD' as the origination date and 'Proc Date should be in format YYYY-MM-DD' as the
     * processing date, each beside a good other date on a form that is otherwise complete and
     * carries a Y; the value is shown as typed and nothing is added. No four digits of a year
     * in front: letters, a year of two digits, the month first with slashes or hyphens, a space
     * in front. No hyphen behind the year: slashes, points, no separators, spaces, the year
     * alone. No two digits of a month: a month of one digit, letters, a space in front of the
     * digit, nothing behind the first hyphen. No hyphen behind the month: a slash, no
     * separator, a space, nothing behind the month. No two digits of a day: a day of one digit,
     * a letter, a space in front of the digit, nothing behind the second hyphen.
     */
    @TestTemplate
    void aDateInAnyOtherFormIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);
        String[] withoutFourDigitsOfAYear = {"ABCD-01-15", "24-01-15", "01/15/2024", "01-15-2024", " 2024-01-1"};
        String[] withoutAHyphenBehindTheYear = {"2024/01/15", "2024.01.15", "20240115", "2024 01 15", "2024"};
        String[] withoutTwoDigitsOfAMonth = {"2024-1-15", "2024-JA-15", "2024- 1-15", "2024-"};
        String[] withoutAHyphenBehindTheMonth = {"2024-01/15", "2024-0115", "2024-01 15", "2024-01"};
        String[] withoutTwoDigitsOfADay = {"2024-01-5", "2024-01-1A", "2024-01- 5", "2024-01-"};
        for (String[] arm : new String[][] {withoutFourDigitsOfAYear, withoutAHyphenBehindTheYear,
            withoutTwoDigitsOfAMonth, withoutAHyphenBehindTheMonth, withoutTwoDigitsOfADay}) {
            for (String value : arm) {
                enter(screen, "TORIGDT", value, "TPROCDT", "2024-01-16");
                refused(ORIG_DATE_FORMAT).with("TORIGDT", value).on(screen);

                enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", value);
                refused(PROC_DATE_FORMAT).with("TPROCDT", value).on(screen);
            }
        }
        assertNothingWritten(before);
    }

    /**
     * A date of the right form that is no day of the calendar is refused by the date routine,
     * with 'Orig Date - Not a valid date...' as the origination date and 'Proc Date - Not a
     * valid date...' as the processing date: month 13, month 00, day 00, day 32, the 30th of
     * February, the 29th of February of a year that is no leap year, the 31st of April, month
     * and day 99.
     */
    @TestTemplate
    void aDateThatIsNoDayOfTheCalendarIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);
        for (String value : new String[] {"2024-13-01", "2024-00-10", "2024-01-00", "2024-01-32", "2024-02-30",
            "2023-02-29", "2024-04-31", "2024-99-99"}) {
            enter(screen, "TORIGDT", value, "TPROCDT", "2024-01-16");
            refused(ORIG_DATE_INVALID).with("TORIGDT", value).on(screen);

            enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", value);
            refused(PROC_DATE_INVALID).with("TPROCDT", value).on(screen);
        }
        assertNothingWritten(before);
    }

    /**
     * Every day of the calendar is accepted and stored as typed, with nothing compared: a leap
     * day, the last day of a year, the last day there is, the first day the date routine
     * supports, a date after today, a processing date before the origination date, and both
     * dates the same.
     */
    @TestTemplate
    void everyDayOfTheCalendarIsAcceptedAndStoredAsTyped(ScreenTestContext screen) {
        openForm(screen);
        String[][] dates = {
            {"2024-02-29", "2000-02-29"},
            {"2024-12-31", "9999-12-31"},
            {"2030-06-01", "1582-10-15"},
            {"2024-01-16", "2024-01-15"},
            {"2024-01-15", "2024-01-15"},
        };
        long id = 996722788L;
        for (String[] pair : dates) {
            String newId = String.format("%016d", id++);
            typeCompleteFormWithY(screen);
            enter(screen, "TORIGDT", pair[0], "TPROCDT", pair[1]);
            addedPage(newId).on(screen);
            written().with("TORIGDT", pair[0]).with("TPROCDT", pair[1]).under(newId);
        }
    }

    /**
     * A day of the calendar before 15 October 1582 is outside what the date routine supports,
     * and that one refusal is let through: such a date is accepted in either field and stored
     * as typed.
     */
    @TestTemplate
    void aDayBeforeTheFifteenthOfOctober1582IsAccepted(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        enter(screen, "TORIGDT", "1582-10-14");
        checkPage().with("TORIGDT", "1582-10-14").on(screen);

        enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", "1582-10-14");
        checkPage().with("TPROCDT", "1582-10-14").on(screen);

        enter(screen, "TORIGDT", "1500-06-15", "TPROCDT", "0999-01-01", "CONFIRM", "Y");
        addedPage(FIRST_NEW_ID).on(screen);
        written().with("TORIGDT", "1500-06-15").with("TPROCDT", "0999-01-01").under(FIRST_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "TORIGDT", "0001-01-01", "TPROCDT", "1500-06-15");
        addedPage(SECOND_NEW_ID).on(screen);
        written().with("TORIGDT", "0001-01-01").with("TPROCDT", "1500-06-15").under(SECOND_NEW_ID);
    }

    /**
     * A date of the year 0000 lies before the range the date routine supports, and it is
     * reported as such for the year alone: it is let through in either field whatever its month
     * and day, the first and the last day of that year, the 30th of February, month and day 00,
     * and months and days there are none of. The page asks for the confirmation with the date
     * as typed and nothing is written; with Y the dates are stored as typed.
     */
    @TestTemplate
    void aDateOfTheYearZeroIsLetThroughWhateverItsMonthAndDay(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteForm(screen);
        for (String value : new String[] {"0000-01-01", "0000-12-31", "0000-02-30", "0000-00-00", "0000-13-01",
            "0000-01-32", "0000-99-99"}) {
            enterWithoutTheCard(screen, "TORIGDT", value, "TPROCDT", "2024-01-16");
            checkPage().with("TORIGDT", value).on(screen);

            enterWithoutTheCard(screen, "TORIGDT", "2024-01-15", "TPROCDT", value);
            checkPage().with("TPROCDT", value).on(screen);
        }
        assertNothingWritten(before);

        enter(screen, "TORIGDT", "0000-00-00", "TPROCDT", "0000-02-30", "CONFIRM", "Y");
        addedPage(FIRST_NEW_ID).on(screen);
        written().with("TORIGDT", "0000-00-00").with("TPROCDT", "0000-02-30").under(FIRST_NEW_ID);
        assertOnlyAdded(before, FIRST_NEW_ID);
    }

    /**
     * From the year 0001 on a date that is no day of the calendar is refused before 15 October
     * 1582 as after it, with 'Orig Date - Not a valid date...' or 'Proc Date - Not a valid
     * date...': month and day 00 of the year 0001, the 30th of February of the years 0001, 0024
     * and 1582, the 29th of February of 0023 and of 1500, which is no leap year, month 13 of
     * 1500 and month 00 of 1582. Only a day of the calendar before the range is let through:
     * the first day of the year 0001 and the 29th of February of 0024 are accepted. Nothing is
     * written.
     */
    @TestTemplate
    void aDateThatIsNoDayIsRefusedBeforeTheFifteenthOfOctober1582Too(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);
        for (String value : new String[] {"0001-00-00", "0001-02-30", "0024-02-30", "0023-02-29", "1500-13-01",
            "1500-02-29", "1582-02-30", "1582-00-14"}) {
            enter(screen, "TORIGDT", value, "TPROCDT", "2024-01-16");
            refused(ORIG_DATE_INVALID).with("TORIGDT", value).on(screen);

            enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", value);
            refused(PROC_DATE_INVALID).with("TPROCDT", value).on(screen);
        }

        enter(screen, "TORIGDT", "0001-01-01", "TPROCDT", "0024-02-29", "CONFIRM", " ");
        checkPage().with("TORIGDT", "0001-01-01").with("TPROCDT", "0024-02-29").on(screen);

        enterWithoutTheCard(screen, "TORIGDT", "0024-02-29", "TPROCDT", "0001-01-01");
        checkPage().with("TORIGDT", "0024-02-29").with("TPROCDT", "0001-01-01").on(screen);
        assertNothingWritten(before);
    }

    /**
     * One refusal per answer, in the program's order: category before amount, amount before
     * the form of a date, the form of the origination date before that of the processing date,
     * both forms before either date is given to the date routine, the origination date before
     * the processing date there, and the merchant id last.
     */
    @TestTemplate
    void theContentOfTheFieldsIsJudgedInTheProgramsOrder(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);

        enter(screen, "TCATCD", "ABCD", "TRNAMT", "600");
        refused(CATEGORY_NOT_NUMERIC).with("TCATCD", "ABCD").with("TRNAMT", "600").on(screen);

        enter(screen, "TCATCD", "0001", "TORIGDT", "2024/01/15");
        refused(AMOUNT_FORMAT).with("TRNAMT", "600").with("TORIGDT", "2024/01/15").on(screen);

        enter(screen, "TRNAMT", "+00000123.45", "TPROCDT", "2024/01/16");
        refused(ORIG_DATE_FORMAT).with("TORIGDT", "2024/01/15").with("TPROCDT", "2024/01/16").on(screen);

        enter(screen, "TORIGDT", "2024-02-30");
        refused(PROC_DATE_FORMAT).with("TORIGDT", "2024-02-30").with("TPROCDT", "2024/01/16").on(screen);

        enter(screen, "TPROCDT", "2024-02-31");
        refused(ORIG_DATE_INVALID).with("TORIGDT", "2024-02-30").with("TPROCDT", "2024-02-31").on(screen);

        enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", "2024-02-30", "MID", "ABC");
        refused(PROC_DATE_INVALID).with("TPROCDT", "2024-02-30").with("MID", "ABC").on(screen);

        enter(screen, "TORIGDT", "2024/01/15", "TPROCDT", "2024-01-16");
        refused(ORIG_DATE_FORMAT).with("TORIGDT", "2024/01/15").with("MID", "ABC").on(screen);

        enter(screen, "TORIGDT", "2024-01-15");
        refused(MERCHANT_ID_NOT_NUMERIC).with("MID", "ABC").on(screen);
        assertNothingWritten(before);
    }
}
