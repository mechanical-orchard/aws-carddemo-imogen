package carddemo.transactionreport;

import static carddemo.batch.Abend.runOrAbend;

import carddemo.records.Transaction;
import carddemo.transactionreport.OperatorConsole.StopReason;
import carddemo.transactionreport.ReportLine.AccountTotal;
import carddemo.transactionreport.ReportLine.FixedLine;
import carddemo.transactionreport.ReportLine.GrandTotal;
import carddemo.transactionreport.ReportLine.PageTitle;
import carddemo.transactionreport.ReportLine.PageTotal;
import carddemo.transactionreport.ReportLine.TransactionLine;
import com.mechanicalorchard.codegen.workingstorage.NumericEdited;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The daily transaction report (TRANREPT), printed as lines of 133 characters. It is the one place
 * that knows how each line reads: the headings and totals are text, and a transaction's line is
 * set field by field into its layout.
 */
final class ReportFile {

  static final NameRef<FlatFile> NAME = NameRef.of("TRANREPT", FlatFile.class);
  static final int LINE_LENGTH = 133;

  private static final String TITLE_FORMAT = "%-38s%-41sDate Range: %-10.10s to %-10.10s";
  private static final String COLUMN_HEADINGS = String.format(
      "%-17s%-12s%-19s%-35s%-14s %-16s", "Transaction ID", "Account ID", "Transaction Type",
      "Tran Category", "Tran Source", "        Amount");
  private static final String RULE = "-".repeat(LINE_LENGTH);

  // A total's amount starts where a transaction's amount does, under the Amount column.
  private static final int TOTAL_LEADER_WIDTH = 97;
  // The original pads Page Total with a space before its dots, and the other labels run straight
  // into theirs.
  private static final String PAGE_TOTAL_LEADER = leader("Page Total ");
  private static final String ACCOUNT_TOTAL_LEADER = leader("Account Total");
  private static final String GRAND_TOTAL_LEADER = leader("Grand Total");
  // A sign, then the amount with thousands separators and its leading zeros as spaces.
  private static final String TOTAL_AMOUNT_PATTERN = "+ZZZ,ZZZ,ZZZ.ZZ";

  private final FlatFile file;

  private ReportFile(FlatFile file) {
    this.file = file;
  }

  /**
   * Opens the report. A report that cannot be opened ends the step as an unexpected error, with no
   * stop line.
   */
  static ReportFile open(ProgramContext context) {
    return new ReportFile(context.resolve(NAME));
  }

  /** Prints the lines in turn. A line that cannot be written stops the run. */
  void write(List<ReportLine> lines) throws AbendException {
    for (ReportLine line : lines) {
      writeLine(line);
    }
  }

  private void writeLine(ReportLine line) throws AbendException {
    byte[] record = padded(recordOf(line));
    runOrAbend(StopReason.REPORT_NOT_WRITTEN, () -> file.writeRecord(record));
  }

  private static byte[] recordOf(ReportLine line) {
    return switch (line) {
      case PageTitle title -> Ebcdic.of(titleText(title.period()));
      case FixedLine fixed -> Ebcdic.of(fixedText(fixed));
      case TransactionLine transactionLine -> transactionRecord(transactionLine);
      case PageTotal total -> Ebcdic.of(totalText(PAGE_TOTAL_LEADER, total.amount()));
      case AccountTotal total -> Ebcdic.of(totalText(ACCOUNT_TOTAL_LEADER, total.amount()));
      case GrandTotal total -> Ebcdic.of(totalText(GRAND_TOTAL_LEADER, total.amount()));
    };
  }

  private static String titleText(ReportingPeriod period) {
    return String.format(TITLE_FORMAT, "DALYREPT", "Daily Transaction Report", period.startDate(),
        period.endDate());
  }

  private static String fixedText(FixedLine line) {
    return switch (line) {
      case BLANK_LINE -> "";
      case COLUMN_HEADINGS -> COLUMN_HEADINGS;
      case RULE -> RULE;
    };
  }

  private static byte[] transactionRecord(TransactionLine line) {
    Transaction transaction = line.transaction();
    var layout = new TransactionLineLayout();
    layout.id().set(transaction.id());
    // The account column prints the number read as a figure, so a blank one prints as
    // 00000000000.
    layout.accountNumber().set(String.format(
        Locale.ROOT, "%011d", line.crossReference().accountNumber().numericValue()));
    layout.typeCode().set(transaction.typeCode());
    layout.typeDescription().set(line.typeDescription());
    // The category column prints the code re-encoded from its figure, as the lookup key is.
    layout.categoryCode().set(BigInteger.valueOf(transaction.category().categoryCode()));
    layout.categoryDescription().set(line.categoryDescription());
    layout.source().set(transaction.source());
    setUnlessZero(layout.amount(), transaction.amount());
    return layout.getBytes();
  }

  private static String totalText(String leader, BigDecimal amount) {
    var field = new NumericEdited(TOTAL_AMOUNT_PATTERN);
    setUnlessZero(field, amount);
    return leader + Ebcdic.decode(field.getBytes());
  }

  // An amount of zero prints as blanks, as the original prints it. The library's field would show
  // .00, so it is set only for an amount that is not zero; a field never set holds blanks.
  private static void setUnlessZero(NumericEdited field, BigDecimal amount) {
    if (amount.signum() != 0) {
      field.set(amount);
    }
  }

  /** A label followed by dots to the width of a total's leader. */
  private static String leader(String label) {
    return label + ".".repeat(TOTAL_LEADER_WIDTH - label.length());
  }

  /** The line followed by spaces to the full width of the report. */
  private static byte[] padded(byte[] line) {
    byte[] record = Arrays.copyOf(line, LINE_LENGTH);
    Arrays.fill(record, Math.min(line.length, LINE_LENGTH), LINE_LENGTH, Ebcdic.SPACE);
    return record;
  }
}
