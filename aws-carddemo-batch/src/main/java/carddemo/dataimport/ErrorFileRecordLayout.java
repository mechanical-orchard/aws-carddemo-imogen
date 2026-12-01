package carddemo.dataimport;

import com.mechanicalorchard.codegen.workingstorage.AlphaNumeric;
import com.mechanicalorchard.codegen.workingstorage.CobolWorkingStorage.EncodingMode;
import com.mechanicalorchard.codegen.workingstorage.DataGroup;

/**
 * The fixed-width layout of a whole record of the error file: one field of 132 characters. An
 * unknown record's entry fills its first 130 and spaces fill the rest.
 */
class ErrorFileRecordLayout extends DataGroup {

  ErrorFileRecordLayout() {
    super(null, false, EncodingMode.EBCDIC);
    addChild(new AlphaNumeric(ImportedFiles.ERROR_RECORD_LENGTH, ""));
  }

  /** The whole record; bytes set into it are copied as they are and padded with spaces. */
  AlphaNumeric text() {
    return (AlphaNumeric) getChildAt(0);
  }
}
