package carddemo.web.cardupdate;

import carddemo.web.cardupdate.CardUpdateState.Held;
import carddemo.web.cardupdate.CardUpdateState.Stage;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.Field;
import carddemo.web.screen.ScreenPage;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What came back from the page with a key press: the two lookup numbers and the details of the
 * card, each at the length of its field. A field that holds a lone asterisk or only spaces was
 * not supplied and is empty (never filled in): the asterisk is what the screen itself shows in
 * a field in which it found nothing, and it comes back with the next key.
 */
record PageInput(String accountNumber, String cardNumber, CardDetails details) {

    /**
     * Reads the page that came back.
     *
     * <p>A field that could be typed into delivers what was typed. A field the page protected
     * delivers what the page showed in it, and nothing when it showed nothing or when the
     * request leaves the field out; with Clear, PA1 and PA2 no field comes back at all. The day
     * of the expiry date is always protected and is taken as the page held it.
     *
     * @param wasSent tells whether the request carries a field at all
     * @param stageShown the stage of the page that came back, which decided what it protected
     * @param heldInProtectedFields what that page showed in the fields it protected
     */
    static PageInput from(CardUpdateForm form, ScreenPage page, Predicate<Field> wasSent, Stage stageShown,
            Held heldInProtectedFields) {
        Map<CardField, String> values = new EnumMap<>(CardField.class);
        for (CardField which : CardField.values()) {
            Field field = form.of(which);
            String held = heldInProtectedFields.in(which).orElse("");
            String value;
            if (stageShown.opens(which)) {
                value = field.typed();
            } else if (held.isEmpty() || page.key().bringsBackNoFields() || !wasSent.test(field)) {
                value = RecordCodec.neverFilled(field.getLength());
            } else {
                value = RecordCodec.text(held, field.getLength());
            }
            values.put(which, Text.isNotSupplied(value) ? RecordCodec.neverFilled(value.length()) : value);
        }
        String day = heldInProtectedFields.expiryDay();
        if (day.isEmpty() || page.key().bringsBackNoFields()) {
            day = RecordCodec.neverFilled(form.expiryDay.getLength());
        }
        return new PageInput(values.get(CardField.ACCOUNT_NUMBER), values.get(CardField.CARD_NUMBER),
                new CardDetails(values.get(CardField.NAME), values.get(CardField.EXPIRY_YEAR),
                        values.get(CardField.EXPIRY_MONTH), day, values.get(CardField.STATUS)));
    }

    /**
     * The record a save writes over the card on file: the card number and the account number
     * that came back, the name and the status, and the year, month and day joined with hyphens.
     * The CVV is not kept: it is written as two spaces and a zero, as in the original. The
     * unused end of the record stays as it is on file.
     */
    CardRecord writtenOver(CardRecord onFile) {
        onFile.setNumber(cardNumber);
        onFile.setAccountId(accountNumber);
        onFile.setCvvCode(RecordCodec.readAsDigits(RecordCodec.text("", 3)));
        onFile.setEmbossedName(details.name());
        onFile.setExpirationDate(
                StoredDate.ofParts(details.expiryYear(), details.expiryMonth(), details.expiryDay()));
        onFile.setActiveStatus(details.status());
        return onFile;
    }
}
