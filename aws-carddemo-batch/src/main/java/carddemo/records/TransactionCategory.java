package carddemo.records;

/**
 * A category of transactions: a transaction type code, such as 01 for purchases, and a category
 * code within that type, such as 0005 for interest amount.
 */
public record TransactionCategory(String typeCode, int categoryCode) {}
