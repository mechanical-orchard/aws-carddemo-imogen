package carddemo.dataimport;

/**
 * What one export record holds, read as the kind its code names: a record to copy to the file for
 * its kind, or, when the code names no kind the import knows, a record it cannot place.
 */
sealed interface ExportContents permits RecordToImport, UnknownRecord {}
