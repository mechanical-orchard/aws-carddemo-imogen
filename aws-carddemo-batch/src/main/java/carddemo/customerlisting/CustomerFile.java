package carddemo.customerlisting;

import carddemo.batch.RecordsInKeyOrder;
import carddemo.customerlisting.OperatorConsole.StopReason;
import carddemo.records.Customer;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;

/**
 * The customer file, read once from its first customer to its last, in customer-number order. A
 * failure to open or read it stops the run.
 */
final class CustomerFile {

  static final NameRef<VsamFile> NAME = NameRef.of("CUSTFILE", VsamFile.class);

  private CustomerFile() {}

  /** Opens the file at its first customer. */
  static RecordsInKeyOrder<Customer> open(ProgramContext context) throws AbendException {
    return RecordsInKeyOrder.open(
        context,
        NAME,
        Customer::from,
        StopReason.CUSTOMERS_NOT_OPENED,
        StopReason.CUSTOMER_NOT_READ);
  }
}
