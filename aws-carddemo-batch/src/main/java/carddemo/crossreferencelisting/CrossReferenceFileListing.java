package carddemo.crossreferencelisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.records.CardCrossReference;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * Lists the card cross-reference file for the operator: every link from a card to the customer
 * who holds it and the account it draws on, in card-number order, each printed whole and twice
 * between a start line and an end line. It writes no file. Replaces program CBACT03C, the one
 * program step of job READXREF.
 */
final class CrossReferenceFileListing implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    RecordsInKeyOrder<CardCrossReference> crossReferences =
        CardCrossReferenceFile.open(context);
    for (Optional<CardCrossReference> next = crossReferences.next();
        next.isPresent();
        next = crossReferences.next()) {
      OperatorConsole.printCrossReferenceTwice(next.orElseThrow());
    }
    OperatorConsole.printEnd();
  }
}
