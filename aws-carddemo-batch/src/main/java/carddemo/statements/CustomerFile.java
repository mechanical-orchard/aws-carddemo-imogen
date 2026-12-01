package carddemo.statements;

import carddemo.records.Customer;
import carddemo.records.CustomerNumber;
import carddemo.statements.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/** The customer file: customers found by number. */
final class CustomerFile {

  static final NameRef<VsamFile> NAME = NameRef.of("CUSTFILE", VsamFile.class);

  private final IndexedFile file;

  private CustomerFile(IndexedFile file) {
    this.file = file;
  }

  static CustomerFile open(ProgramContext context) throws AbendException {
    return new CustomerFile(IndexedFile.open(context, NAME, StopReason.CUSTOMERS_NOT_OPENED));
  }

  /** The customer with the number, or empty when the file holds none. */
  Optional<Customer> find(CustomerNumber number) {
    return file.find(number.toKey()).map(Customer::from);
  }
}
