package carddemo.dataexport;

import carddemo.records.RecordKind;
import java.util.EnumMap;
import java.util.Map;

/**
 * How many records of each kind the export has written, and how many in all: the five counts
 * added together.
 */
final class ExportCounts {

  private final Map<RecordKind, Long> written = new EnumMap<>(RecordKind.class);

  /** Counts one more record of the kind as written. */
  void countWritten(RecordKind kind) {
    written.merge(kind, 1L, Long::sum);
  }

  long written(RecordKind kind) {
    return written.getOrDefault(kind, 0L);
  }

  long total() {
    return written.values().stream().mapToLong(Long::longValue).sum();
  }
}
