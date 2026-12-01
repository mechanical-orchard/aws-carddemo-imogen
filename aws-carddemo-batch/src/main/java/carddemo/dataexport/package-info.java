/**
 * Job CBEXPORT, the customer data export: it copies a branch's customers, accounts, card
 * cross-references, transactions and cards into one export file. {@link
 * carddemo.dataexport.DataExportJob} defines the job and its datasets, and {@link
 * carddemo.dataexport.CustomerDataExport}, its program step, reads as the outline of the run. The
 * rules are the small types {@code ExportStamps} and {@code ExportCounts}, over the kinds of
 * record the import also knows ({@link carddemo.records.RecordKind}); {@code SourceFile} and
 * {@code ExportFile} are the only code that reads or writes the datasets, and
 * {@code OperatorConsole} holds every line the run prints.
 */
package carddemo.dataexport;
