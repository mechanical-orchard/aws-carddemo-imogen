/**
 * Job READCUST, the customer listing: it prints every customer in the customer file for the
 * operator, each whole as the file holds it and twice, in customer-number order, and changes
 * nothing. {@link carddemo.customerlisting.CustomerListingJob} defines the job, and
 * {@link carddemo.customerlisting.CustomerFileListing}, its program step, reads as the outline of
 * the run. {@code CustomerFile} is the only code that opens the customer file, and
 * {@code OperatorConsole} holds the job's own wording: its start and end lines, how a customer
 * prints, and why it stops.
 */
package carddemo.customerlisting;
