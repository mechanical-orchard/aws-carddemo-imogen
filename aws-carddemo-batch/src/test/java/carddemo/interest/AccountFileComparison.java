package carddemo.interest;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.records.AccountLayout;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * Compares the account file the original leaves with the one the Java leaves, without one account.
 *
 * <p>Requirement INTCALC-E2 was changed after the Java replaced the original: the Java updates the
 * last account that has category balances, and the original does not. The two runs therefore
 * differ in that one account on purpose. Every other account is still compared byte for byte, and
 * each test checks the account left out against the figures written in the test.
 */
final class AccountFileComparison {

  private static final int ACCOUNT_NUMBER_LENGTH = 11;

  private AccountFileComparison() {}

  /**
   * Fails unless the two account files hold the same records, byte for byte, apart from the
   * account with this number.
   */
  static void sameExceptAccount(long number, List<byte[]> original, List<byte[]> java) {
    byte[] key = keyOf(number);
    assertThat(without(key, java))
        .as("the account file the Java leaves, without account %d, is the original's", number)
        .isEqualTo(without(key, original));
  }

  /** The records but the one with this key, each as hexadecimal text so a difference can be read. */
  private static List<String> without(byte[] key, List<byte[]> records) {
    return records.stream()
        .filter(record -> !Arrays.equals(record, 0, ACCOUNT_NUMBER_LENGTH, key, 0, key.length))
        .map(HexFormat.of()::formatHex)
        .toList();
  }

  /** The account number as the account file holds it, which is the record's key. */
  private static byte[] keyOf(long number) {
    AccountLayout account = new AccountLayout();
    account.accountNumber().set(BigInteger.valueOf(number));
    return Arrays.copyOfRange(account.getBytes(), 0, ACCOUNT_NUMBER_LENGTH);
  }
}
