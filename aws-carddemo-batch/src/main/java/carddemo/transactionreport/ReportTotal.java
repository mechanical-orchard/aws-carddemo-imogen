package carddemo.transactionreport;

import com.mechanicalorchard.codegen.workingstorage.NumericDecimal;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;

/**
 * A running total on the daily transaction report: a page total, an account total or the grand
 * total. It holds nine digits before the decimal point and two after, as the original's total
 * fields do. A sum past 999,999,999.99 keeps its sign and only its last nine digits before the
 * point: 999,999,999.99 plus 1.00 makes a total of 0.99, and -999,999,999.99 plus -1.00 makes
 * -0.99. Nothing is rounded, because every amount has two decimals.
 *
 * <p>It keeps the sum it was last given, before the cut, because the operator is shown the page
 * total as a number field stores it, and that field keeps the sign of a sum it cuts to zero:
 * -500,000,000.00 plus -500,000,000.00 makes a total of 0 that is stored as minus zero.
 */
record ReportTotal(BigDecimal uncutSum) {

  private static final int INTEGER_DIGITS = 9;
  private static final int DECIMAL_DIGITS = 2;
  private static final BigDecimal LIMIT = BigDecimal.TEN.pow(INTEGER_DIGITS);

  /** A total that nothing has been added to. */
  static final ReportTotal ZERO = new ReportTotal(BigDecimal.ZERO);

  /**
   * This total with the addition made. The addition is made to what the total holds, not to the
   * sum it was given.
   */
  ReportTotal plus(BigDecimal addition) {
    return new ReportTotal(amount().add(addition));
  }

  /** What the total holds: the sum cut to nine digits before the point. */
  BigDecimal amount() {
    return uncutSum.remainder(LIMIT);
  }

  /**
   * The total as a number field of its size stores it: its digits, with the sign carried in the
   * last one, including the sign of a sum it cuts to zero.
   */
  String amountAsStored() {
    var field = new NumericDecimal(INTEGER_DIGITS, DECIMAL_DIGITS, true);
    field.set(uncutSum);
    return Ebcdic.decode(field.getBytes());
  }
}
