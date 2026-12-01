package carddemo.web.cardupdate;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * What one key press found in each of the six typed fields. Every field starts as not supplied;
 * nothing of this lasts until the next key press.
 */
final class CheckResults {

    private final Map<CardField, Verdict> verdicts = new EnumMap<>(CardField.class);

    Verdict of(CardField field) {
        return verdicts.getOrDefault(field, Verdict.MISSING);
    }

    void set(CardField field, Verdict verdict) {
        verdicts.put(field, verdict);
    }

    boolean isValid(CardField field) {
        return of(field) == Verdict.VALID;
    }

    void acceptLookupNumbers() {
        set(CardField.ACCOUNT_NUMBER, Verdict.VALID);
        set(CardField.CARD_NUMBER, Verdict.VALID);
    }

    void acceptDetails() {
        for (CardField field : CardField.values()) {
            if (!field.isLookupNumber()) {
                set(field, Verdict.VALID);
            }
        }
    }

    boolean detailsAreValid() {
        for (CardField field : CardField.values()) {
            if (!field.isLookupNumber() && !isValid(field)) {
                return false;
            }
        }
        return true;
    }

    /** The first field, in the order of the screen, that is not accepted. */
    Optional<CardField> firstNotValid() {
        for (CardField field : CardField.values()) {
            if (!isValid(field)) {
                return Optional.of(field);
            }
        }
        return Optional.empty();
    }
}
