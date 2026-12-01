package carddemo.web.data;

import carddemo.web.records.AccountRecord;
import org.springframework.stereotype.Repository;

/** The accounts, by account number. */
@Repository
public class AccountRepository extends RecordFile<AccountRecord> {

    public AccountRepository(DataFiles files) {
        super(files, Dataset.ACCTDAT, AccountRecord::decode, AccountRecord::encode);
    }
}
