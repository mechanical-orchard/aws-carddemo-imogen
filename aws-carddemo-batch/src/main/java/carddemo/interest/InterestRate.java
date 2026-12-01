package carddemo.interest;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * An annual interest rate, in percent, that a disclosure group sets for one category of
 * transactions.
 */
record InterestRate(BigDecimal annualPercent) {

  // Twelve months, and percent to a fraction.
  private static final BigDecimal TWELVE_MONTHS_OF_PERCENT = BigDecimal.valueOf(1200);
  // Interest is kept to the cent; the original's amount field drops the rest, it does not round.
  private static final int CENTS = 2;
  private static final RoundingMode DROP_FRACTIONS_OF_A_CENT = RoundingMode.DOWN;

  /**
   * Whether balances at this rate are charged interest. Only a rate of exactly zero charges
   * nothing: a negative rate is charged too, and its interest is negative.
   */
  boolean chargesInterest() {
    return annualPercent.signum() != 0;
  }

  /**
   * One month's interest on a balance: the balance times the annual percentage, divided by 1200,
   * kept to the cent with the rest dropped, never rounded. For example, $100.00 at 12.35% gives
   * 1235.0000 / 1200 = 1.0291..., so $1.02; a balance of -$100.00 at the same rate gives -$1.02.
   */
  BigDecimal monthlyInterestOn(BigDecimal balance) {
    return balance.multiply(annualPercent)
        .divide(TWELVE_MONTHS_OF_PERCENT, CENTS, DROP_FRACTIONS_OF_A_CENT);
  }
}
