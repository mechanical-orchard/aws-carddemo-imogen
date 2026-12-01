package carddemo.dataimport;

import carddemo.records.RecordKind;
import java.util.EnumMap;
import java.util.Map;

/**
 * How many records of each kind the import has copied, and how many it could not place because
 * their kind is unknown. Every record read is one or the other, so the total read is the sum: two
 * customers, an account and a record coded Z make four records read, of which one is unknown.
 */
final class ImportCounts {

  private final Map<RecordKind, Long> imported = new EnumMap<>(RecordKind.class);
  private long unknownRecords;

  /** Counts one more record of the kind as copied to its file. */
  void countImported(RecordKind kind) {
    imported.merge(kind, 1L, Long::sum);
  }

  /** Counts one more record whose kind is unknown, which is logged in the error file. */
  void countUnknownRecord() {
    unknownRecords++;
  }

  long imported(RecordKind kind) {
    return imported.getOrDefault(kind, 0L);
  }

  long unknownRecords() {
    return unknownRecords;
  }

  /** Every record read: those copied, of every kind, and those of an unknown kind. */
  long totalRead() {
    return imported.values().stream().mapToLong(Long::longValue).sum() + unknownRecords;
  }
}
