package carddemo.dataimport;

import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.records.RecordKind;
import carddemo.records.Transaction;

/**
 * A customer, account, card cross-reference, transaction or card from the export, as the file for
 * its kind holds it, to be copied there. Each kind has its own record, so a customer can only be
 * written to the customer file.
 */
sealed interface RecordToImport extends ExportContents {

  /** The kind of record it is, under which the run's totals count it. */
  default RecordKind kind() {
    return switch (this) {
      case CustomerToImport customer -> RecordKind.CUSTOMER;
      case AccountToImport account -> RecordKind.ACCOUNT;
      case CardCrossReferenceToImport crossReference -> RecordKind.CARD_CROSS_REFERENCE;
      case TransactionToImport transaction -> RecordKind.TRANSACTION;
      case CardToImport card -> RecordKind.CARD;
    };
  }

  /** A customer, as the customer file holds it. */
  record CustomerToImport(Customer customer) implements RecordToImport {}

  /** An account, as the account file holds it. */
  record AccountToImport(Account account) implements RecordToImport {}

  /** A card cross-reference, as the cross-reference file holds it. */
  record CardCrossReferenceToImport(CardCrossReference crossReference) implements RecordToImport {}

  /** A transaction, as the transaction file holds it. */
  record TransactionToImport(Transaction transaction) implements RecordToImport {}

  /** A card, as the card file holds it. */
  record CardToImport(Card card) implements RecordToImport {}
}
