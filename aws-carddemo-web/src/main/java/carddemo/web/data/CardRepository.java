package carddemo.web.data;

import carddemo.web.records.CardRecord;
import org.springframework.stereotype.Repository;

/** The cards, by card number, and by account number as well. */
@Repository
public class CardRepository extends RecordFile<CardRecord> {

    public CardRepository(DataFiles files) {
        super(files, Dataset.CARDDAT, CardRecord::decode, CardRecord::encode);
    }

    /**
     * Reads a card of an account. An account may have several: then the card with the lowest number
     * is read, and the result says that more share the key.
     */
    public ReadResult<CardRecord> readByAccount(String accountId) {
        return readByAlternateKey(16, 11, accountId);
    }
}
