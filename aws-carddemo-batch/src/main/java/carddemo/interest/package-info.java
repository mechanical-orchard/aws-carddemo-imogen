/**
 * Job INTCALC, the monthly interest run: it charges a month's interest on every card account's
 * category balances. {@link carddemo.interest.InterestJob} defines the job and its datasets, and
 * {@link carddemo.interest.InterestPosting}, its one step, reads as the outline of the run. The
 * rules are the small types {@code InterestRate}, {@code RateKey}, {@code AccountBeingCharged},
 * {@code TransactionIds} and {@code InterestTransaction}; the {@code *File} classes are the only
 * code that reads or writes the datasets.
 */
package carddemo.interest;
