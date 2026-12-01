package carddemo.web.fieldrules;

import carddemo.web.records.StoredDate;

/**
 * The date check of the transaction add form and the report form. Replaces the date routine
 * CSUTLDTC of the original, as far as those two screens read its answer.
 *
 * <p>A date is let through when it is a day of the calendar, with leap years by today's rule in
 * every year, or when its year is 0000, whatever its month and day. The original's
 * routine converts only days from 15 October 1582 on, but the two screens also accept its
 * answer "before that range", which it gives for every earlier day of the calendar and for the
 * year 0000 as a whole. The screens are compared with the original.
 */
public final class DateCheck {

    private DateCheck() {}

    /** Whether a date of digits written {@code YYYY-MM-DD} is one the two screens accept. */
    public static boolean accepts(StoredDate date) {
        return date.year().equals("0000") || date.date().isPresent();
    }
}
