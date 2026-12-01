/**
 * Job TRANREPT, the daily transaction report. It backs up the transaction file, sorts the
 * transactions of a fixed period by card, and prints a line for each transaction within the
 * reporting period, with account, page and grand totals. {@link
 * carddemo.transactionreport.TransactionReportJob} defines the job and its datasets, and {@link
 * carddemo.transactionreport.TransactionReporting} is the report step: it reads the transactions
 * in order and hands each to the rules. The rules are the small types {@code ReportingPeriod},
 * {@code CardGroup}, {@code ReportTotal}, {@code DailyTransactionReport} and {@code ReportLine};
 * in the report step, the {@code *File} classes are the only code that reads or writes a dataset.
 */
package carddemo.transactionreport;
