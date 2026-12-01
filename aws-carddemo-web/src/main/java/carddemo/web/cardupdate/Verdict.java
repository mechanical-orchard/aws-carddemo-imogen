package carddemo.web.cardupdate;

/** What was found in one field. */
enum Verdict {
    /** Something was typed and it is not allowed. */
    INVALID,
    VALID,
    /** Nothing was typed; also what a field counts as until it is looked at. */
    MISSING
}
