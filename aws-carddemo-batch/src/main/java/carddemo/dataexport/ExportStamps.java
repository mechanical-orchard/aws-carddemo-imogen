package carddemo.dataexport;

import carddemo.batch.RunDateAndTime;
import carddemo.records.RecordKind;

/**
 * What every record of one export carries before its data: the kind of record it holds, the
 * run's date and time, its sequence number, and the branch and region the export comes from.
 * Records are numbered from 1 in the order they are written, across all kinds: two customers and
 * then an account are numbered 1, 2 and 3. A run at 2024-01-15 10:00:00 stamps every record
 * 2024-01-15 10:00:00.00.
 */
final class ExportStamps {

  // Every record says it comes from branch 0001 in region NORTH.
  private static final String BRANCH_ID = "0001";
  private static final String REGION_CODE = "NORTH";

  private final String timestamp;
  private int lastSequenceNumber;

  ExportStamps(RunDateAndTime dateAndTime) {
    // The original stamps hundredths of 00, whatever the clock says.
    this.timestamp = dateAndTime.date() + " " + dateAndTime.time() + ".00";
  }

  /**
   * The stamp for the next record written, which holds a record of the kind given. The export file
   * keeps a number's last nine digits, so record 1,000,000,001 repeats record 1's key: that write
   * fails and stops the run, which is why an {@code int} is enough.
   */
  Stamp next(RecordKind kind) {
    lastSequenceNumber++;
    return new Stamp(kind, timestamp, lastSequenceNumber, BRANCH_ID, REGION_CODE);
  }

  /** What one export record is stamped with, before its data. */
  record Stamp(
      RecordKind kind, String timestamp, int sequenceNumber, String branchId, String regionCode) {}
}
