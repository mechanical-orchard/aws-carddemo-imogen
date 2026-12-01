package carddemo.web.fieldrules;

import carddemo.web.records.RecordCodec;

/**
 * The 134 characters the account and card screens show, as plain text in place of the page, when
 * a request ends abnormally (an "abend"). The original shows them and then ends with abend code
 * 9999, and the screens are compared with it.
 */
public final class AbendReport {

    private AbendReport() {}

    /**
     * The report: the abend code in four characters, the program name in eight, fifty blanks for
     * a reason that no screen fills in, and the message in seventy-two. A screen that sets no
     * message shows a blank one.
     *
     * @param code the abend code, empty for none
     * @param programName the program name of the screen that reports
     * @param message the message, empty for none
     */
    public static String of(String code, String programName, String message) {
        return RecordCodec.text(code, 4) + RecordCodec.text(programName, 8) + RecordCodec.text("", 50)
                + RecordCodec.text(message, 72);
    }

    /** The report of a request that failed on data that is not a number: only the program name is in it. */
    public static String of(String programName) {
        return of("", programName, "");
    }
}
