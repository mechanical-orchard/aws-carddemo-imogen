package carddemo.web.cardupdate;

import carddemo.web.data.CardRepository;
import carddemo.web.data.FetchedRecord;
import carddemo.web.data.FileStatus;
import carddemo.web.data.ReadResult;
import carddemo.web.data.SaveResult;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;

/**
 * The card a conversation is about: the read and the save that go to the card file, and what
 * the screen keeps of the card between two key presses. Kept are the card number the card was
 * read by, the CVV, the name with a to z in upper case, the expiry date and the status; the
 * account number on the record and its unused end are not.
 */
final class FetchedCard {

    private final CardRepository cards;
    private String accountNumber;
    private FetchedRecord kept;

    /** The card as this key press last read it; until then, every field is empty (never filled in). */
    private CardRecord inHand = neverFilledIn();
    private boolean countsAsFound;

    /**
     * @param accountNumber the account number the card was fetched with
     * @param kept what the page carried of the card; null when no read was made yet
     */
    FetchedCard(CardRepository cards, String accountNumber, FetchedRecord kept) {
        this.cards = cards;
        this.accountNumber = accountNumber;
        this.kept = kept;
    }

    String accountNumber() {
        return accountNumber;
    }

    /** What the next page is to carry of the card. */
    FetchedRecord kept() {
        return kept;
    }

    /** What was kept of the card, or spaces while nothing is kept. */
    CardRecord record() {
        return kept == null ? none("") : cards.decoded(kept);
    }

    void forget() {
        accountNumber = "";
        kept = null;
    }

    /** True once a card was read by this key press, and also while one fetched earlier is on the page. */
    boolean countsAsFound() {
        return countsAsFound;
    }

    /**
     * Called when the page that came back showed a card fetched by an earlier key press. The
     * card then counts as found whatever a read by this key press returns, and such a read
     * keeps the name and the status that were kept before.
     */
    void countAsFetchedEarlier() {
        countsAsFound = true;
        CardRecord before = record();
        inHand.setEmbossedName(before.getEmbossedName());
        inHand.setActiveStatus(before.getActiveStatus());
    }

    /**
     * Reads the card by its whole card number and keeps it for the page. The account number
     * takes no part in the read and is not compared with the account of the card.
     *
     * <p>When the card counts as found, its CVV, name, expiry date and status are kept. That
     * can be after a read that gave no card: then they are whatever this key press holds in
     * their place. As in the original.
     */
    ReadResult<CardRecord> read(String byAccountNumber, String cardNumber) {
        accountNumber = byAccountNumber;
        ReadResult<CardRecord> read = cards.read(cardNumber);
        if (read.status() == FileStatus.NORMAL) {
            inHand = read.record();
            countsAsFound = true;
        }
        kept = cards.fetched(countsAsFound ? keptOf(cardNumber, inHand) : none(cardNumber));
        return read;
    }

    /**
     * Saves a change as one unit of work: the card is read for update by the card number that
     * came back with the page, compared with what was kept of it, and rewritten. A card that
     * someone else changed in the meantime is not written; it is kept as it is now instead.
     */
    SaveResult.Outcome save(PageInput change) {
        SaveResult<CardRecord> saved =
                cards.save(kept, change.cardNumber(), FetchedCard::isStillOnFile, change::writtenOver);
        if (saved.outcome() == SaveResult.Outcome.CHANGED) {
            kept = cards.fetched(keptOf(record().getNumber(), saved.record()));
        }
        return saved.outcome();
    }

    private static CardRecord keptOf(String cardNumber, CardRecord read) {
        CardRecord kept = none(cardNumber);
        kept.setCvvCode(read.getCvvCode());
        kept.setEmbossedName(Text.upperCase(read.getEmbossedName()));
        kept.setExpirationDate(read.getExpirationDate());
        kept.setActiveStatus(read.getActiveStatus());
        return kept;
    }

    /** What is kept when a read by this card number gave no card: the number, and spaces everywhere else. */
    private static CardRecord none(String cardNumber) {
        CardRecord blank = new CardRecord();
        blank.setNumber(cardNumber);
        blank.setCvvCode(RecordCodec.text("", 3));
        return blank;
    }

    private static CardRecord neverFilledIn() {
        CardRecord empty = new CardRecord();
        empty.setNumber(RecordCodec.neverFilled(16));
        empty.setAccountId(RecordCodec.neverFilled(11));
        empty.setCvvCode(RecordCodec.neverFilled(3));
        empty.setEmbossedName(RecordCodec.neverFilled(50));
        empty.setExpirationDate(new StoredDate(RecordCodec.neverFilled(10)));
        empty.setActiveStatus(RecordCodec.neverFilled(1));
        return empty;
    }

    /**
     * True when the card on file is still what was kept of it. The CVV, the name with a to z
     * in upper case, the year, the month and the day by their positions in the expiry date,
     * and the status are compared; the account number, the characters between the parts of
     * the date and the unused end of the record are not.
     */
    private static boolean isStillOnFile(CardRecord kept, CardRecord onFile) {
        return onFile.getCvvCode().equals(kept.getCvvCode())
                && Text.upperCase(onFile.getEmbossedName()).equals(kept.getEmbossedName())
                && onFile.getExpirationDate().year().equals(kept.getExpirationDate().year())
                && onFile.getExpirationDate().month().equals(kept.getExpirationDate().month())
                && onFile.getExpirationDate().day().equals(kept.getExpirationDate().day())
                && onFile.getActiveStatus().equals(kept.getActiveStatus());
    }
}
