package carddemo.web.records;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Optional;

/**
 * A date as the record files hold it: ten characters, {@code YYYY-MM-DD} when all is well. The
 * files and the screens can hold text there that is not a date (a month 13, blanks, a day that the
 * month does not have), and a record must be written back exactly as it was read, so the ten
 * characters are kept and the date is offered as a {@link LocalDate} only when they are one.
 *
 * @param text the ten characters as stored
 */
public record StoredDate(String text) {

    public StoredDate {
        text = RecordCodec.text(text, 10);
    }

    /** The stored form of a date. */
    public static StoredDate of(LocalDate date) {
        return ofParts(RecordCodec.digits(Integer.toString(date.getYear()), 4),
                RecordCodec.digits(Integer.toString(date.getMonthValue()), 2),
                RecordCodec.digits(Integer.toString(date.getDayOfMonth()), 2));
    }

    /** A year, a month and a day as a screen holds them, joined with hyphens, whatever they contain. */
    public static StoredDate ofParts(String year, String month, String day) {
        return new StoredDate(RecordCodec.text(year, 4) + "-" + RecordCodec.text(month, 2) + "-" + RecordCodec.text(day, 2));
    }

    /** The date, or empty when the ten characters are not a calendar day written {@code YYYY-MM-DD}. */
    public Optional<LocalDate> date() {
        if (text.charAt(4) != '-' || text.charAt(7) != '-'
                || !isDigits(year()) || !isDigits(month()) || !isDigits(day())) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.of(Integer.parseInt(year()), Integer.parseInt(month()), Integer.parseInt(day())));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    /** The four characters where the year is. */
    public String year() {
        return text.substring(0, 4);
    }

    /** The two characters where the month is. */
    public String month() {
        return text.substring(5, 7);
    }

    /** The two characters where the day is. */
    public String day() {
        return text.substring(8, 10);
    }

    private static boolean isDigits(String part) {
        return part.chars().allMatch(c -> c >= '0' && c <= '9');
    }
}
