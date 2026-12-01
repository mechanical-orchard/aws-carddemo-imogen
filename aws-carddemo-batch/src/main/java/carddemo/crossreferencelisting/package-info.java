/**
 * Job READXREF, the card cross-reference listing: it prints every link in the card cross-reference
 * file, from a card to the customer who holds it and the account it draws on, each whole and
 * twice, in card-number order, and changes nothing.
 * {@link carddemo.crossreferencelisting.CrossReferenceListingJob} defines the job, and
 * {@link carddemo.crossreferencelisting.CrossReferenceFileListing}, its program step, reads as the
 * outline of the run. {@code CardCrossReferenceFile} is the only code that opens the file, and
 * {@code OperatorConsole} holds the job's own wording: its start and end lines, how a
 * cross-reference prints, and why it stops.
 */
package carddemo.crossreferencelisting;
