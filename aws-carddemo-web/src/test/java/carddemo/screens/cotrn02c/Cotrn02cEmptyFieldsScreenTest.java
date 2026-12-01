package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The eleven fields of the transaction that may not be empty (COTRN02C
 * VALIDATE-INPUT-DATA-FIELDS, the first EVALUATE): each has its own message, the first empty one
 * in the order of the program is the one reported, and all eleven are asked for before the
 * content of any is judged. A field is empty when it was never typed into, when it holds
 * spaces, and when what was typed was blanked or erased again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cEmptyFieldsScreenTest extends Cotrn02cConversation {

    /**
     * One field of the transaction in each of its empty forms, on a form that is otherwise
     * complete and carries a Y, so that an accepted page would add: never typed into; a space
     * typed; a value typed and blanked with spaces; and, on a form opened anew, a value typed
     * and erased. Each time the field's message, the card looked up, the other ten values and
     * the Y kept, and nothing written. With the field filled the same Enter adds.
     */
    private void everyEmptyFormIsRefused(ScreenTestContext screen, String field, String message) {
        Map<String, Map<String, String>> before = allRecords();
        Shown refusal = refused(message).with(field, "");
        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1, "CONFIRM", "Y");
        typeTransactionWithout(screen, field);
        screen.pressEnter();
        refusal.on(screen);

        enterWithoutTheCard(screen, field, " ");
        refusal.on(screen);

        type(screen, field, TRANSACTION.get(field));
        screen.clearField(field);
        enterWithoutTheCard(screen);
        refusal.on(screen);
        assertNothingWritten(before);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "08");
        emptyForm().on(screen);
        typeCompleteFormWithY(screen);
        Keys.eraseEof(screen, field);
        screen.pressEnter();
        refusal.on(screen);
        assertNothingWritten(before);

        enter(screen, field, TRANSACTION.get(field));
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);
    }

    /** The type code empty in each form: 'Type CD can NOT be empty...'. */
    @TestTemplate
    void anEmptyTypeCodeIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TTYPCD", TYPE_EMPTY);
    }

    /** The category code empty in each form: 'Category CD can NOT be empty...'. */
    @TestTemplate
    void anEmptyCategoryCodeIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TCATCD", CATEGORY_EMPTY);
    }

    /** The source empty in each form: 'Source can NOT be empty...'. */
    @TestTemplate
    void anEmptySourceIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TRNSRC", SOURCE_EMPTY);
    }

    /** The description empty in each form: 'Description can NOT be empty...'. */
    @TestTemplate
    void anEmptyDescriptionIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TDESC", DESCRIPTION_EMPTY);
    }

    /** The amount empty in each form: 'Amount can NOT be empty...'. */
    @TestTemplate
    void anEmptyAmountIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TRNAMT", AMOUNT_EMPTY);
    }

    /** The origination date empty in each form: 'Orig Date can NOT be empty...'. */
    @TestTemplate
    void anEmptyOriginationDateIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TORIGDT", ORIG_DATE_EMPTY);
    }

    /** The processing date empty in each form: 'Proc Date can NOT be empty...'. */
    @TestTemplate
    void anEmptyProcessingDateIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "TPROCDT", PROC_DATE_EMPTY);
    }

    /** The merchant id empty in each form: 'Merchant ID can NOT be empty...'. */
    @TestTemplate
    void anEmptyMerchantIdIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "MID", MERCHANT_ID_EMPTY);
    }

    /** The merchant name empty in each form: 'Merchant Name can NOT be empty...'. */
    @TestTemplate
    void anEmptyMerchantNameIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "MNAME", MERCHANT_NAME_EMPTY);
    }

    /** The merchant city empty in each form: 'Merchant City can NOT be empty...'. */
    @TestTemplate
    void anEmptyMerchantCityIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "MCITY", MERCHANT_CITY_EMPTY);
    }

    /** The merchant ZIP empty in each form: 'Merchant Zip can NOT be empty...'. */
    @TestTemplate
    void anEmptyMerchantZipIsRefused(ScreenTestContext screen) {
        everyEmptyFormIsRefused(screen, "MZIP", MERCHANT_ZIP_EMPTY);
    }

    /**
     * With several fields empty only the first in the order type, category, source,
     * description, amount, origination date, processing date, merchant id, name, city, ZIP is
     * reported, and nothing that was typed is blanked. Filling the fields one after the other
     * from an account number alone walks through all eleven messages to the request for the
     * confirmation. Fields empty in the middle of a form that is otherwise filled: without
     * source and ZIP the source is asked for; without description, amount and merchant id the
     * description; without the two dates the origination date; without merchant name and city
     * the name.
     */
    @TestTemplate
    void theFirstEmptyFieldInTheProgramsOrderIsTheOneReported(ScreenTestContext screen) {
        openForm(screen);
        String[] messages = {TYPE_EMPTY, CATEGORY_EMPTY, SOURCE_EMPTY, DESCRIPTION_EMPTY, AMOUNT_EMPTY,
            ORIG_DATE_EMPTY, PROC_DATE_EMPTY, MERCHANT_ID_EMPTY, MERCHANT_NAME_EMPTY, MERCHANT_CITY_EMPTY,
            MERCHANT_ZIP_EMPTY};
        Shown page = emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1);

        type(screen, "ACTIDIN", ACCOUNT_1);
        for (int i = 0; i < DATA_FIELDS.size(); i++) {
            screen.pressEnter();
            page.message(messages[i]).on(screen);
            String field = DATA_FIELDS.get(i);
            type(screen, field, TRANSACTION.get(field));
            page.with(field, TRANSACTION.get(field));
        }
        screen.pressEnter();
        checkPage().on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "TRNSRC", "MZIP");
        screen.pressEnter();
        lookedUp().with("TRNSRC", "").with("MZIP", "").message(SOURCE_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "TDESC", "TRNAMT", "MID");
        screen.pressEnter();
        lookedUp().with("TDESC", "").with("TRNAMT", "").with("MID", "").message(DESCRIPTION_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "TORIGDT", "TPROCDT");
        screen.pressEnter();
        lookedUp().with("TORIGDT", "").with("TPROCDT", "").message(ORIG_DATE_EMPTY).on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "MNAME", "MCITY");
        screen.pressEnter();
        lookedUp().with("MNAME", "").with("MCITY", "").message(MERCHANT_NAME_EMPTY).on(screen);
        assertNothingAdded();
    }

    /**
     * All eleven fields are asked for before the content of any is judged: a type that is no
     * number beside an empty ZIP gives 'Merchant Zip can NOT be empty...'; an amount in the
     * wrong form and a date that is no date beside an empty city give 'Merchant City can NOT be
     * empty...'; only with nothing empty is the type refused. The wrong values stay as typed.
     */
    @TestTemplate
    void everyFieldIsAskedForBeforeAnyContentIsJudged(ScreenTestContext screen) {
        openForm(screen);
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "MZIP");
        enter(screen, "TTYPCD", "AB");
        lookedUp().with("TTYPCD", "AB").with("MZIP", "").message(MERCHANT_ZIP_EMPTY).on(screen);

        enter(screen, "MZIP", "98101");
        lookedUp().with("TTYPCD", "AB").message(TYPE_NOT_NUMERIC).on(screen);

        screen.pressFunctionKey("F4");
        type(screen, "ACTIDIN", ACCOUNT_1);
        typeTransactionWithout(screen, "MCITY");
        enter(screen, "TRNAMT", "600", "TORIGDT", "yesterday");
        lookedUp().with("TRNAMT", "600").with("TORIGDT", "yesterday").with("MCITY", "")
                .message(MERCHANT_CITY_EMPTY).on(screen);
        assertNothingAdded();
    }
}
