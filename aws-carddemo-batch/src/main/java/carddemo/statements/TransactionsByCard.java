package carddemo.statements;

import carddemo.records.CardNumber;
import java.util.ArrayList;
import java.util.List;

/**
 * The run's transactions, grouped by card in the order the work file holds them: by card number,
 * then by transaction id. A card's run of transactions ends wherever the next transaction's card
 * differs. There is no limit to the cards or to a card's transactions.
 */
final class TransactionsByCard {

  /** Consecutive transactions made with one card, in file order. */
  private record CardRun(CardNumber cardNumber, List<CardTransaction> transactions) {

    boolean sortsAfter(CardNumber other) {
      return cardNumber.compareTo(other) > 0;
    }
  }

  private final List<CardRun> runs;

  private TransactionsByCard(List<CardRun> runs) {
    this.runs = runs;
  }

  /**
   * Groups the transactions, given in file order: a new run starts wherever a transaction's card
   * differs from the one before it.
   */
  static TransactionsByCard inFileOrder(List<CardTransaction> transactions) {
    List<CardRun> runs = new ArrayList<>();
    for (CardTransaction transaction : transactions) {
      CardNumber cardNumber = transaction.cardNumber();
      if (runs.isEmpty() || !runs.getLast().cardNumber().equals(cardNumber)) {
        runs.add(new CardRun(cardNumber, new ArrayList<>()));
      }
      runs.getLast().transactions().add(transaction);
    }
    return new TransactionsByCard(List.copyOf(runs));
  }

  /** Whether there are no transactions at all. */
  boolean isEmpty() {
    return runs.isEmpty();
  }

  /**
   * The transactions made with the card, in file order; none when the card made none. The search
   * goes through the cards from the first and gives up at the first one that sorts after this
   * card, as the original's does. The file is in card number order, so nothing is missed: among
   * cards ending 1, 3 and 5, the search for card 2 stops at card 3 and finds none.
   */
  List<CardTransaction> madeWith(CardNumber cardNumber) {
    List<CardTransaction> found = new ArrayList<>();
    for (CardRun run : runs) {
      if (run.sortsAfter(cardNumber)) {
        break;
      }
      if (run.cardNumber().equals(cardNumber)) {
        found.addAll(run.transactions());
      }
    }
    return found;
  }
}
