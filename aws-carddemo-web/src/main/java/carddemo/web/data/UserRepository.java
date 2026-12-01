package carddemo.web.data;

import carddemo.web.records.UserRecord;
import org.springframework.stereotype.Repository;

/** The users of the application, by user id. */
@Repository
public class UserRepository extends RecordFile<UserRecord> {

    public UserRepository(DataFiles files) {
        super(files, Dataset.USRSEC, UserRecord::decode, UserRecord::encode);
    }
}
