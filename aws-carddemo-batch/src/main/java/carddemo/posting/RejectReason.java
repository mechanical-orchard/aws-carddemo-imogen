package carddemo.posting;

/**
 * Why a daily transaction is rejected, with the code and description the rejects file carries for
 * it.
 */
enum RejectReason {
  CARD_NOT_FOUND(100, "INVALID CARD NUMBER FOUND"),
  ACCOUNT_NOT_FOUND(101, "ACCOUNT RECORD NOT FOUND"),
  OVER_CREDIT_LIMIT(102, "OVERLIMIT TRANSACTION"),
  // Named for the date the check compares, the day the transaction arose; "RECEIVED" is the
  // original's word.
  AROSE_AFTER_EXPIRY(103, "TRANSACTION RECEIVED AFTER ACCT EXPIRATION");

  private final int code;
  private final String description;

  RejectReason(int code, String description) {
    this.code = code;
    this.description = description;
  }

  int code() {
    return code;
  }

  String description() {
    return description;
  }
}
