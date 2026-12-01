package carddemo.web.accountupdate;

import carddemo.web.accountupdate.AccountUpdateForm.DateParts;
import carddemo.web.accountupdate.AccountUpdateForm.PhoneParts;
import carddemo.web.accountupdate.AccountUpdateState.Stage;
import carddemo.web.fieldrules.Text;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * What came back from the page with one key press: each field as the user left it, and the
 * number each of the five amounts represents. A field that came back blank, or holding only the
 * asterisk the screen itself shows in a missing field, is empty (never filled in).
 *
 * <p>A field the user could type into delivers what was typed. A field the page protected
 * delivers what the page showed in it, taken from the state the page carries and never from the
 * request, so a request cannot change a protected field. On a terminal a protected field comes
 * back the same way.
 */
final class PageInput {

    private final Map<Field, String> values = new IdentityHashMap<>();
    private final Map<Field, BigDecimal> amounts = new IdentityHashMap<>();
    private final AccountUpdateForm form;
    private String accountNumber = RecordCodec.text("", 11);

    private PageInput(AccountUpdateForm form) {
        this.form = form;
    }

    /** Nothing came back yet: every field is empty and the account number is blank. */
    static PageInput none(AccountUpdateForm form) {
        return new PageInput(form);
    }

    /**
     * Reads the fields that came back. While the page was only asking for an account, the
     * account number is all that is read.
     *
     * @param stageShown where the conversation stood when the page was shown, which decides the fields that were open
     * @param heldInProtectedFields what the page showed in each field it protected, by field name
     * @param key the key the page came back with; Clear and the two attention keys bring no field back
     */
    static PageInput from(AccountUpdateForm form, Stage stageShown, Map<String, String> heldInProtectedFields,
            FunctionKey key) {
        PageInput input = new PageInput(form);
        input.accountNumber =
                emptyIfNotFilledIn(returned(form, form.accountNumber, stageShown, heldInProtectedFields, key));
        input.values.put(form.accountNumber, input.accountNumber);
        if (stageShown == Stage.ASKING_FOR_ACCOUNT) {
            return input;
        }
        for (Field field : form.details()) {
            input.values.put(field, emptyIfNotFilledIn(returned(form, field, stageShown, heldInProtectedFields, key)));
        }
        for (Field amount : form.amounts()) {
            NumericText.amount(input.values.get(amount))
                    .ifPresent(number -> input.amounts.put(amount, asStored(number)));
        }
        return input;
    }

    private static String returned(AccountUpdateForm form, Field field, Stage stageShown,
            Map<String, String> heldInProtectedFields, FunctionKey key) {
        boolean wasOpen = field == form.accountNumber ? stageShown.opensLookupNumber()
                : stageShown.opensDetails() && field != form.customerNumber && field != form.country;
        if (wasOpen) {
            return field.typed();
        }
        String held = heldInProtectedFields.get(field.getName());
        if (held == null || held.isEmpty() || key.bringsBackNoFields()) {
            return RecordCodec.neverFilled(field.getLength());
        }
        return RecordCodec.text(held, field.getLength());
    }

    private static String emptyIfNotFilledIn(String text) {
        return Text.isNotSupplied(text) ? RecordCodec.neverFilled(text.length()) : text;
    }

    /**
     * A number as an amount of twelve digits, two of them decimals, keeps it: decimals after the
     * second and digits before the tenth are dropped, and zero has no sign.
     */
    private static BigDecimal asStored(BigDecimal value) {
        BigInteger hundredths = value.abs().setScale(2, RoundingMode.DOWN).unscaledValue().mod(BigInteger.TEN.pow(12));
        return new BigDecimal(value.signum() < 0 ? hundredths.negate() : hundredths, 2);
    }

    /** The account number that came back; blank until one is read. */
    String accountNumber() {
        return accountNumber;
    }

    /** A field as it came back, at the field's length; empty (never filled in) when it did not. */
    String of(Field field) {
        String text = values.get(field);
        return text == null ? RecordCodec.neverFilled(field.getLength()) : text;
    }

    /** The number an amount field holds, when what came back reads as a number. */
    Optional<BigDecimal> amount(Field field) {
        return Optional.ofNullable(amounts.get(field));
    }

    /** Year, month and day of a date, one after the other. */
    String parts(DateParts date) {
        return of(date.year()) + of(date.month()) + of(date.day());
    }

    /** Area code, prefix and line number of a phone number, one after the other. */
    String parts(PhoneParts phone) {
        return of(phone.areaCode()) + of(phone.prefix()) + of(phone.lineNumber());
    }

    /** A date as the files store it: year, month and day with hyphens between. */
    StoredDate stored(DateParts date) {
        return StoredDate.ofParts(of(date.year()), of(date.month()), of(date.day()));
    }

    /** A phone number as the files store it: {@code (aaa)bbb-cccc}. */
    String stored(PhoneParts phone) {
        return "(" + of(phone.areaCode()) + ")" + of(phone.prefix()) + "-" + of(phone.lineNumber());
    }

    /** The zip code as the customer record stores it, ten characters: the five typed and five spaces, or empty. */
    String zip() {
        String zip = of(form.zip);
        return Field.isBlank(zip) ? RecordCodec.neverFilled(10) : RecordCodec.text(zip, 10);
    }

    /** The three parts of the social security number, one after the other. */
    String socialSecurityNumber() {
        return of(form.ssnPart1) + of(form.ssnPart2) + of(form.ssnPart3);
    }
}
