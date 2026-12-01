package carddemo.dataimport;

/**
 * The error file's entry for an unknown record: the record's kind code and sequence number, the
 * date and time it was logged, and a fixed message. The clock is read again for each entry, so the
 * entries of a long run carry advancing times. The date and time is normally the 21 characters
 * YYYYMMDDHHMMSSCC±HHMM.
 */
record UnknownRecordEntry(String loggedAt, UnknownRecord record) {

  private static final String MESSAGE = "Unknown record type encountered";

  /** What every entry says about its record. */
  String message() {
    return MESSAGE;
  }
}
