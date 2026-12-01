package carddemo.batch;

/**
 * The file statuses the batch programs report, named for what they mean, and the one error code of
 * their own that they print where a status belongs.
 */
public enum FileStatus {
  /** A read found the record, and another record has the same alternate key. */
  DUPLICATE_ALTERNATE_KEY("02"),
  /** A read found no more records. */
  END_OF_FILE("10"),
  /** A record with the same key is already in the file. */
  DUPLICATE_KEY("22"),
  /** No record has the key asked for. */
  RECORD_NOT_FOUND("23"),
  /** The file could not be read or written. */
  IO_ERROR("30"),
  /** The file to open does not exist. */
  FILE_NOT_FOUND("35"),
  /**
   * Not a status a file returns: 12, the programs' own code for an error. A program prints it where
   * a file status belongs when the failure it met carries none.
   */
  UNSPECIFIED_ERROR("12");

  private final String code;

  FileStatus(String code) {
    this.code = code;
  }

  /** The status's two digits, as the file system gives them or, for an unspecified error, 12. */
  public String code() {
    return code;
  }

  /**
   * The line that reports this status: the letters NNNN, then the status as four digits, as in
   * {@code FILE STATUS IS: NNNN0035}.
   */
  String reportLine() {
    return "FILE STATUS IS: NNNN00" + code();
  }
}
