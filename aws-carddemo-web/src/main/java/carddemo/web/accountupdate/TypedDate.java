package carddemo.web.accountupdate;

import carddemo.web.screen.Field;
import carddemo.web.screen.Message;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * A date typed as a year, a month and a day, checked. Year, month and day are checked one after
 * the other, none stopping the next; then the day is held against the month. The result is a
 * verdict for each of the three fields, the first error message found, and the date itself when
 * it is a day of the calendar.
 *
 * <p>The order of the checks, which message wins and which of the three fields each one marks
 * are the original's.
 */
final class TypedDate {

    private static final List<Long> MONTHS_WITH_31_DAYS = List.of(1L, 3L, 5L, 7L, 8L, 10L, 12L);

    private final String name;
    private final UncheckedNumbers numbers;
    private final String year;
    private String month;
    private String day;
    private Verdict yearVerdict = Verdict.VALID;
    private Verdict monthVerdict = Verdict.VALID;
    private Verdict dayVerdict = Verdict.VALID;
    private Message message;
    private Optional<LocalDate> date = Optional.empty();

    private TypedDate(String name, String year, String month, String day, UncheckedNumbers numbers) {
        this.name = name;
        this.year = year;
        this.month = month;
        this.day = day;
        this.numbers = numbers;
    }

    /**
     * Checks a date.
     *
     * @param name the name the messages give the date
     * @param numbers reads a month, a day or a year that is compared before it is known to be digits
     */
    static TypedDate check(String name, String year, String month, String day, UncheckedNumbers numbers) {
        TypedDate typed = new TypedDate(name, year, month, day, numbers);
        typed.checkYear();
        typed.checkMonth();
        typed.checkDay();
        typed.checkDayAgainstMonth();
        return typed;
    }

    Verdict yearVerdict() {
        return yearVerdict;
    }

    Verdict monthVerdict() {
        return monthVerdict;
    }

    Verdict dayVerdict() {
        return dayVerdict;
    }

    /** The first error found, or null when there is none. */
    Message message() {
        return message;
    }

    /** The date, when all three parts are valid and it is a day of the calendar. */
    Optional<LocalDate> date() {
        return date;
    }

    private void reject(String... messageParts) {
        if (message == null) {
            message = MessageText.of(messageParts);
        }
    }

    /** Four digits that begin with 19 or 20. */
    private void checkYear() {
        if (Field.isBlank(year)) {
            yearVerdict = Verdict.MISSING;
            reject(name, " : Year must be supplied.");
        } else if (!Field.isNumeric(year)) {
            yearVerdict = Verdict.INVALID;
            reject(name, " must be 4 digit number.");
        } else if (!year.startsWith("19") && !year.startsWith("20")) {
            yearVerdict = Verdict.INVALID;
            reject(name, " : Century is not valid.");
        }
    }

    /** A number from 1 to 12. A month that reads as a number is that number from here on, whatever was typed. */
    private void checkMonth() {
        if (Field.isBlank(month)) {
            monthVerdict = Verdict.MISSING;
            reject(name, " : Month must be supplied.");
            return;
        }
        OptionalLong asTyped = numbers.read(month);
        Optional<BigDecimal> value = NumericText.number(month);
        if (!isBetween(asTyped, 1, 12) || value.isEmpty()) {
            monthVerdict = Verdict.INVALID;
            reject(name, ": Month must be a number between 1 and 12.");
        } else {
            month = twoDigits(value.get());
        }
    }

    /** A number from 1 to 31. A day that reads as a number is that number from here on, whatever was typed. */
    private void checkDay() {
        if (Field.isBlank(day)) {
            dayVerdict = Verdict.MISSING;
            reject(name, " : Day must be supplied.");
            return;
        }
        Optional<BigDecimal> value = NumericText.number(day);
        day = value.map(TypedDate::twoDigits).orElse(day);
        if (value.isEmpty() || !isBetween(numbers.read(day), 1, 31)) {
            dayVerdict = Verdict.INVALID;
            reject(name, ":day must be a number between 1 and 31.");
        }
    }

    /**
     * No 31st outside the seven long months, no 30th of February, and a 29th of February only in
     * a leap year. This looks at whatever month and day hold by now, valid or not. A date that
     * passed everything is then asked of the calendar.
     */
    private void checkDayAgainstMonth() {
        OptionalLong monthNow = numbers.read(month);
        OptionalLong dayNow = numbers.read(day);
        boolean monthHas31Days = monthNow.isPresent() && MONTHS_WITH_31_DAYS.contains(monthNow.getAsLong());
        boolean february = is(monthNow, 2);
        if (!monthHas31Days && is(dayNow, 31)) {
            dayVerdict = Verdict.INVALID;
            monthVerdict = Verdict.INVALID;
            reject(name, ":Cannot have 31 days in this month.");
        } else if (february && is(dayNow, 30)) {
            dayVerdict = Verdict.INVALID;
            monthVerdict = Verdict.INVALID;
            reject(name, ":Cannot have 30 days in this month.");
        } else if (february && is(dayNow, 29) && !isLeapYear()) {
            dayVerdict = Verdict.INVALID;
            monthVerdict = Verdict.INVALID;
            yearVerdict = Verdict.INVALID;
            reject(name, ":Not a leap year.Cannot have 29 days in this month.");
        } else if (yearVerdict == Verdict.VALID && monthVerdict == Verdict.VALID && dayVerdict == Verdict.VALID) {
            date = onTheCalendar();
        }
    }

    /**
     * The date as a day of the calendar. A date the calendar does not have gets a message, and
     * its three parts stay valid anyway. The checks before this one leave only days of the
     * calendar, so that does not happen.
     */
    private Optional<LocalDate> onTheCalendar() {
        try {
            return Optional.of(LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day)));
        } catch (DateTimeException notOnTheCalendar) {
            reject(name, " validation error Sev code: ", "0003", " Message code: ", "2508");
            return Optional.empty();
        }
    }

    /** A year is a leap year when it divides by 4, and by 400 when its last two digits are zero. */
    private boolean isLeapYear() {
        OptionalLong number = numbers.read(year);
        OptionalLong lastTwo = numbers.read(year.substring(2));
        return number.isPresent() && number.getAsLong() % (is(lastTwo, 0) ? 400 : 4) == 0;
    }

    private static boolean is(OptionalLong read, int number) {
        return read.isPresent() && read.getAsLong() == number;
    }

    private static boolean isBetween(OptionalLong read, int lowest, int highest) {
        return read.isPresent() && read.getAsLong() >= lowest && read.getAsLong() <= highest;
    }

    /** A number as a field of two digits keeps it: the whole number, its last two digits, without its sign. */
    private static String twoDigits(BigDecimal value) {
        return String.format(Locale.ROOT, "%02d", value.abs().toBigInteger().mod(BigInteger.valueOf(100)));
    }
}
