/**
 * The records that several batch jobs read and write, as immutable types in business terms
 * ({@link carddemo.records.Customer}, {@link carddemo.records.Account},
 * {@link carddemo.records.Card}, {@link carddemo.records.CardCrossReference},
 * {@link carddemo.records.Transaction}, {@link carddemo.records.CategoryBalance}), and the values
 * they share: the numbers that identify them ({@link carddemo.records.AccountNumber},
 * {@link carddemo.records.CardNumber}, {@link carddemo.records.CustomerNumber}), a category of
 * transactions ({@link carddemo.records.TransactionCategory}) and the key a category balance is
 * filed under ({@link carddemo.records.CategoryBalanceKey}).
 *
 * <p>Every record type reads and writes its fixed-width record by the same rules:
 *
 * <ul>
 *   <li>It keeps the record's bytes as read ({@code from}) and reads a field only when asked,
 *       through the layout beside it, such as {@code AccountLayout}. So a job checks
 *       only the fields it uses, and a field no job reads is never checked.
 *   <li>A text field is returned as written, trailing spaces included. Dates are text, such as
 *       2022-07-18, and nothing checks them.
 *   <li>A number field read as a figure takes each digit from the low half of its byte and
 *       ignores the high half, apart from the sign a signed amount carries on its last digit. So
 *       a blank or a zero byte reads as 0 and a letter as a digit (an A as 1); only a byte whose
 *       low half is above 9 fails, with IllegalArgumentException.
 *   <li>An accessor named {@code ...AsStored} gives a number field's characters exactly as the
 *       record holds them, never read as a figure: an amount of -1025.00 is stored as
 *       00000010250}, its sign carried on the last digit.
 *   <li>The numbers that identify records are kept as the characters stored, and read as a figure
 *       only where a job asks for one, with {@code numericValue()}.
 *   <li>A record shorter than its layout reads as if padded with spaces, and a longer one as if
 *       cut.
 *   <li>{@code toBytes()} gives back the record as the file holds it: the bytes as read, whatever
 *       their length. A changed record ({@code with...}) differs only in the changed field, but
 *       comes back at its full length, padded with spaces or cut.
 *   <li>{@code recordText()} gives the whole record as read, one character for each byte, the
 *       unused bytes at its end included. Nothing is parsed or filtered: a number stored as
 *       blanks shows as blanks, never as zeros, and EBCDIC 0x25, 0x0D and 0x15 come out as
 *       U+000A, U+000D and U+0085. The text is as long as the record.
 *   <li>A new record is filled in field by field through the type's {@code builder()}. Text is
 *       padded with spaces or cut to its field, and a number is written as its field's digits,
 *       keeping the low-order digits that fit. The unused bytes after the last field are zero
 *       bytes, not the spaces a layout holds: the original leaves them so.
 *   <li>{@code LENGTH} is the length of the record, or of the field, in bytes.
 * </ul>
 *
 * <p>The export record has a layout and no shared record type: the export job writes it field by
 * field, and the import job reads it through its own record class. The two jobs share the kinds
 * of record an export carries ({@link carddemo.records.RecordKind}) and where its key lies
 * ({@link carddemo.records.ExportRecordKey}). Only these types and the jobs' own record and file
 * classes touch a layout.
 */
package carddemo.records;
