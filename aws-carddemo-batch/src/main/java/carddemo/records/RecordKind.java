package carddemo.records;

import java.util.Arrays;
import java.util.Optional;

/**
 * The five kinds of record an export carries: customers, accounts, card cross-references,
 * transactions and cards. Each record is marked by its kind's one-letter code in its first byte.
 * The constants are declared in the order the export's and the import's totals report them.
 */
public enum RecordKind {
  CUSTOMER("C"),
  ACCOUNT("A"),
  CARD_CROSS_REFERENCE("X"),
  TRANSACTION("T"),
  CARD("D");

  private final String code;

  RecordKind(String code) {
    this.code = code;
  }

  /** The letter that marks this kind of record in the export. */
  public String code() {
    return code;
  }

  /**
   * The kind a code names. Only the five upper-case letters name a kind: "C" is a customer, but
   * "c", "Z", a space and a zero byte name none.
   */
  public static Optional<RecordKind> withCode(String code) {
    return Arrays.stream(values()).filter(kind -> kind.code.equals(code)).findFirst();
  }
}
