/**
 * Job POSTTRAN, the daily posting of card transactions. {@link carddemo.posting.PostingJob}
 * defines the job and its datasets, and {@link carddemo.posting.TransactionPosting}, its one step,
 * reads as the outline of the run. The rules are the small types {@code Verdict} (an
 * {@code AcceptedTransaction} or a {@code Rejection}), {@code RejectReason} and
 * {@code PostingTotals}; the
 * {@code *File} classes are the only code that reads or writes the datasets.
 */
package carddemo.posting;
