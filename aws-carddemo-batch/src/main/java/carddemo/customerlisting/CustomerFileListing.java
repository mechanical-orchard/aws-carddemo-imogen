package carddemo.customerlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.records.Customer;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * Lists the customer file for the operator: every customer, in customer-number order, each printed
 * whole and twice between a start line and an end line. It writes no file. Replaces program
 * CBCUS01C, the one program step of job READCUST.
 */
final class CustomerFileListing implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    RecordsInKeyOrder<Customer> customers = CustomerFile.open(context);
    for (Optional<Customer> next = customers.next(); next.isPresent(); next = customers.next()) {
      OperatorConsole.printCustomerTwice(next.orElseThrow());
    }
    OperatorConsole.printEnd();
  }
}
