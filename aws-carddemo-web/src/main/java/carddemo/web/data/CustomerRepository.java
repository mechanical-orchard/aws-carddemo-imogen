package carddemo.web.data;

import carddemo.web.records.CustomerRecord;
import org.springframework.stereotype.Repository;

/** The customers, by customer number. */
@Repository
public class CustomerRepository extends RecordFile<CustomerRecord> {

    public CustomerRepository(DataFiles files) {
        super(files, Dataset.CUSTDAT, CustomerRecord::decode, CustomerRecord::encode);
    }
}
