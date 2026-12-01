package carddemo.posting;

/**
 * How many daily transactions a run has processed, and how many of them it rejected. Every
 * transaction counts as processed, a rejected one too.
 */
final class PostingTotals {

  // The step's return code tells whoever runs the job whether any transaction was rejected.
  private static final int ALL_POSTED = 0;
  private static final int SOME_REJECTED = 4;

  private long processed;
  private long rejected;

  /** Counts a transaction the run has dealt with: as processed, and as rejected if it was. */
  void count(Verdict verdict) {
    processed++;
    if (verdict instanceof Rejection) {
      rejected++;
    }
  }

  long processed() {
    return processed;
  }

  long rejected() {
    return rejected;
  }

  /** 4 when the run rejected any transaction, 0 when it posted every one. */
  int returnCode() {
    return rejected == 0 ? ALL_POSTED : SOME_REJECTED;
  }
}
