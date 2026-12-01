/**
 * Job READACCT, the account listing: it prints every account for the operator and writes each one
 * out three ways, as an extract, as a balance table, and as a status entry and a summary. The
 * extract's cycle debit and the balance table's debits and third balance are fixed samples, not the
 * account's own. {@link carddemo.accountlisting.AccountListingJob} defines the job, and
 * {@link carddemo.accountlisting.AccountFileListing}, its program step, reads as the outline of the
 * run. {@code ExtractCycleDebit} holds the one rule carried from account to account, each written
 * record's {@code of} says how its fields come from the account, and each record turns itself into
 * bytes through the layout beside it. The {@code *File} classes are the only code that opens a
 * dataset.
 */
package carddemo.accountlisting;
