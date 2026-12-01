package carddemo.transactionreport;

import carddemo.records.CardCrossReference;
import carddemo.records.CardNumber;

/**
 * The card whose transactions the report is printing one after another, and the cross-reference
 * record found for it, which gives the account their lines show. The group ends when a transaction
 * on another card comes.
 */
record CardGroup(CardNumber cardNumber, CardCrossReference crossReference) {

  // The original starts from a blank card number and an empty cross-reference record. So
  // transactions at the start of the file whose card number is blank are printed without a
  // lookup, under account 00000000000.
  private static final CardNumber BLANK_CARD_NUMBER = new CardNumber(" ".repeat(CardNumber.LENGTH));

  /** Before the report reaches its first card. */
  static CardGroup beforeFirstCard() {
    return new CardGroup(BLANK_CARD_NUMBER, CardCrossReference.empty());
  }

  /** Whether a transaction with this card number belongs to the group. */
  boolean isFor(CardNumber transactionCardNumber) {
    return cardNumber.equals(transactionCardNumber);
  }
}
