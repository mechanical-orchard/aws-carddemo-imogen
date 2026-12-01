package carddemo.statements;

import carddemo.records.CardNumber;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;

/**
 * A transaction made with a card, as the work file of transactions by card holds it. A field is
 * read only when asked: an amount that cannot be read as a figure fails the run only when its
 * statement is printed, and a transaction whose card has no statement is never checked.
 */
final class CardTransaction {

  /** The work file is keyed by card number, then transaction id: the order it is sorted in. */
  static final int KEY_LENGTH = CardNumber.LENGTH + Transaction.ID_LENGTH;
  /**
   * A work file record is as long as the transaction record it rearranges: the same fields, with
   * the card number moved to the front, ahead of the id.
   */
  static final int LENGTH = Transaction.LENGTH;

  private final byte[] record;

  private CardTransaction(byte[] record) {
    this.record = record;
  }

  /** The transaction a work file record holds; a short record reads as padded with spaces. */
  static CardTransaction from(byte[] record) {
    return new CardTransaction(record.clone());
  }

  CardNumber cardNumber() {
    return CardNumber.fromField(layout().key().cardNumber().getBytes());
  }

  String id() {
    return Ebcdic.decode(layout().key().id().getBytes());
  }

  String description() {
    return Ebcdic.decode(layout().details().description().getBytes());
  }

  BigDecimal amount() {
    return layout().details().amount().get();
  }

  private CardTransactionLayout layout() {
    var layout = new CardTransactionLayout();
    layout.set(record);
    return layout;
  }
}
