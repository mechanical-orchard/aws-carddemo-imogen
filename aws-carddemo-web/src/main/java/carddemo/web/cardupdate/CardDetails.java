package carddemo.web.cardupdate;

import carddemo.web.fieldrules.Text;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;

/**
 * The details of a card that the screen lets a user change, as characters at the length of
 * their fields: the name in fifty, the expiry year in four, month and day in two each, and the
 * status in one. The screen compares what came back from the page with what it read in this
 * form, to tell whether anything was changed.
 */
record CardDetails(String name, String expiryYear, String expiryMonth, String expiryDay, String status) {

    /** The details of a card on file: the expiry date by the positions of its year, month and day. */
    static CardDetails of(CardRecord card) {
        StoredDate expiry = card.getExpirationDate();
        return new CardDetails(card.getEmbossedName(), expiry.year(), expiry.month(), expiry.day(),
                card.getActiveStatus());
    }

    /** Details of which every one is empty (never filled in). */
    static CardDetails neverFilledIn() {
        return new CardDetails(RecordCodec.neverFilled(50), RecordCodec.neverFilled(4), RecordCodec.neverFilled(2),
                RecordCodec.neverFilled(2), RecordCodec.neverFilled(1));
    }

    CardDetails withExpiryDay(String day) {
        return new CardDetails(name, expiryYear, expiryMonth, day, status);
    }

    /** True when both hold the same characters, the case of the letters a to z aside. */
    boolean sameIgnoringCase(CardDetails other) {
        return Text.upperCase(joined()).equals(Text.upperCase(other.joined()));
    }

    private String joined() {
        return name + expiryYear + expiryMonth + expiryDay + status;
    }
}
