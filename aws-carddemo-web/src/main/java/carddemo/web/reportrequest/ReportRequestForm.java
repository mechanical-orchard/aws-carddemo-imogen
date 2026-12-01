package carddemo.web.reportrequest;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The ten fields of the report form: three that choose a report, the month, day and year of a
 * start date and of an end date, and the confirmation. All can be typed into at any time.
 *
 * <p>The three choice fields and the six date fields start out as spaces. What is typed arrives
 * from the first position of the field, with spaces after it; a field nothing was typed into
 * arrives empty (never filled in). The screen treats spaces and an empty field alike.
 *
 * <p>The six date fields take digits only. A digit typed over the blanks of such a field arrives
 * with the blank after it: {@code 1} as a one and a space. Only a field sent short arrives moved
 * to the right with zeros in front.
 */
public final class ReportRequestForm {

    public final Field monthly = Field.input("MONTHLY", 1).initialCursor().initial(" ");
    public final Field yearly = Field.input("YEARLY", 1).initial(" ");
    public final Field custom = Field.input("CUSTOM", 1).initial(" ");
    public final Field startMonth = Field.input("SDTMM", 2).numeric().initial("  ");
    public final Field startDay = Field.input("SDTDD", 2).numeric().initial("  ");
    public final Field startYear = Field.input("SDTYYYY", 4).numeric().initial("    ");
    public final Field endMonth = Field.input("EDTMM", 2).numeric().initial("  ");
    public final Field endDay = Field.input("EDTDD", 2).numeric().initial("  ");
    public final Field endYear = Field.input("EDTYYYY", 4).numeric().initial("    ");
    public final Field confirmation = Field.input("CONFIRM", 1);

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        return List.of(monthly, yearly, custom, startMonth, startDay, startYear, endMonth, endDay, endYear,
                confirmation);
    }

    /** The six date fields, in the order of the page: month, day and year of the start date, then of the end date. */
    List<Field> dateFields() {
        return List.of(startMonth, startDay, startYear, endMonth, endDay, endYear);
    }
}
