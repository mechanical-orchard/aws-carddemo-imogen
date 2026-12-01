package carddemo.web.data;

import carddemo.web.records.CardCrossReferenceRecord;
import org.springframework.stereotype.Repository;

/**
 * The card cross-references, which tie each card to its account and customer: by card number, and
 * by account number as well.
 */
@Repository
public class CardCrossReferenceRepository extends RecordFile<CardCrossReferenceRecord> {

    public CardCrossReferenceRepository(DataFiles files) {
        super(files, Dataset.CCXREF, CardCrossReferenceRecord::decode, CardCrossReferenceRecord::encode);
    }

    /**
     * Reads the cross-reference of an account. An account may have several cards: then the
     * cross-reference with the lowest card number is read, and the result says that more share the key.
     */
    public ReadResult<CardCrossReferenceRecord> readByAccount(String accountId) {
        return readByAlternateKey(25, 11, accountId);
    }
}
