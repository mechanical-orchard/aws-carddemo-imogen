package carddemo.cardlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.records.Card;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * Lists the card file for the operator: every card, in card-number order, printed whole between a
 * start line and an end line. It writes no file. Replaces program CBACT02C, the one program step
 * of job READCARD.
 */
final class CardFileListing implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    RecordsInKeyOrder<Card> cards = CardFile.open(context);
    for (Optional<Card> next = cards.next(); next.isPresent(); next = cards.next()) {
      OperatorConsole.printCard(next.orElseThrow());
    }
    OperatorConsole.printEnd();
  }
}
