package carddemo.dataimport;

import java.math.BigInteger;

/**
 * An export record whose kind code names no kind the import knows. It is not copied but logged in
 * the error file, with its code exactly as read and its sequence number in the export.
 */
record UnknownRecord(String kindCode, BigInteger sequenceNumber) implements ExportContents {}
