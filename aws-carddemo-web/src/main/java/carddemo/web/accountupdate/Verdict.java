package carddemo.web.accountupdate;

/** What a check found in one field. */
enum Verdict {
    /** No check has looked at the field with this key press. */
    NOT_CHECKED,
    VALID,
    INVALID,
    /** Nothing was typed where something is required. */
    MISSING;

    /** True when the field has to be corrected: it is invalid or missing. */
    boolean isRejected() {
        return this == INVALID || this == MISSING;
    }
}
