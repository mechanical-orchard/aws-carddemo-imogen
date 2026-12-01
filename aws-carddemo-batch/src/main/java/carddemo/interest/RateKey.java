package carddemo.interest;

import carddemo.records.TransactionCategory;

/**
 * Where a rate is filed in the disclosure group file: a disclosure group and a category of
 * transactions.
 */
record RateKey(String disclosureGroup, TransactionCategory category) {

  private static final String DEFAULT_GROUP = "DEFAULT";

  /** The category in the DEFAULT group, whose rates apply where an account's group sets none. */
  static RateKey inDefaultGroup(TransactionCategory category) {
    return new RateKey(DEFAULT_GROUP, category);
  }
}
