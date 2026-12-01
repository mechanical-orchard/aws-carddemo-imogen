/**
 * Job CREASTMT, the statement run: it prints a statement for every card, as text and as HTML.
 * {@link carddemo.statements.StatementsJob} defines the job, its five steps and its datasets.
 * {@link carddemo.statements.TransactionSort} and {@link carddemo.statements.KeyedCopy} build the
 * work file of the day's transactions keyed by card number, then transaction id, and
 * {@link carddemo.statements.StatementPrinting}, the statement step, reads as the outline of the
 * run.
 *
 * <p>{@code Statement} is what a statement contains, {@code TextStatement} and
 * {@code HtmlStatement} are how the two files lay it out, and {@code AmountFormat} is how an
 * amount is shown. {@code TransactionsByCard} finds a card's transactions. The original's
 * oddities are kept where each rule lives: names and address parts shown up to their first space
 * ({@code Statement}), the HTML's two cuts ({@code HtmlStatement}), amounts that lose their high
 * digits ({@code AmountFormat}) and the search that gives up early ({@code TransactionsByCard}).
 *
 * <p>The sort and the copy stand for utility steps and use the file library directly, as the
 * other jobs' utility steps do. In the statement step only the {@code *File} and {@code *Files}
 * classes read or write the datasets; its four input files share {@code IndexedFile}, which
 * reports a missing file and nothing else.
 */
package carddemo.statements;
