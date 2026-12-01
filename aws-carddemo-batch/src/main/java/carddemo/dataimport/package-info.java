/**
 * Job CBIMPORT, the customer data import: it splits a branch's export file into one file per kind
 * of record (customers, accounts, card cross-references, transactions and cards), each laid out as
 * the system's own file for that kind, and logs every record of a kind it does not know in an error
 * file. {@link carddemo.dataimport.DataImportJob} defines the job and its datasets, and {@link
 * carddemo.dataimport.CustomerDataImport}, its program step, reads as the outline of the run. The
 * rules and values are the small types {@code ExportContents} with its two cases {@code
 * RecordToImport} and {@code UnknownRecord}, {@code UnknownRecordEntry} and {@code ImportCounts}.
 * {@code ExportRecord} turns each export record into what it holds; {@code ExportFile} and {@code
 * ImportedFiles} are the only code that reads or writes the datasets, and {@code OperatorConsole}
 * holds every line the run prints.
 */
package carddemo.dataimport;
