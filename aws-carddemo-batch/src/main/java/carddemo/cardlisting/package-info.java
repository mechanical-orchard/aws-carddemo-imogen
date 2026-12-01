/**
 * Job READCARD, the card listing: it prints every card in the card file for the operator, each
 * whole as the file holds it, in card-number order, and changes nothing.
 * {@link carddemo.cardlisting.CardListingJob} defines the job, and
 * {@link carddemo.cardlisting.CardFileListing}, its program step, reads as the outline of the run.
 * {@code CardFile} is the only code that opens the card file, and {@code OperatorConsole} holds
 * the job's own wording: its start and end lines, how a card prints, and why it stops.
 */
package carddemo.cardlisting;
