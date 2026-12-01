package carddemo.records;

/**
 * Where an export record's key lies: the export file is keyed by each record's sequence number,
 * a four-byte binary figure that follows the kind's letter and the 26-character timestamp.
 */
public final class ExportRecordKey {

  /** The key starts this many bytes into the record. */
  public static final int START = 27;

  /** The key is this many bytes. */
  public static final int LENGTH = 4;

  private ExportRecordKey() {}
}
