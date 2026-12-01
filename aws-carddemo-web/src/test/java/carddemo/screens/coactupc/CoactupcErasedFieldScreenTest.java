package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * A field that must be supplied, typed into and then erased with the Erase EOF key (COACTUPC
 * 1100-RECEIVE-MAP and the edit of each field): the field arrives with nothing in it and is
 * refused on its own, with the whole message of its edit and '*' in it, beside a screen that is
 * otherwise complete. Each field is erased in two places: on a page that was sent with the field
 * empty, for an account and a customer that hold nothing in it on file, and on the page of a
 * refusal that left '*' in it.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcErasedFieldScreenTest extends CoactupcConversation {

    /**
     * An account and a customer that hold nothing in the status, in the four dates, in the first
     * and the last name, in address line 1, the state, the zip and the city, in the first phone,
     * in the EFT account id and in the primary card holder flag. The five amounts, the SSN and the
     * FICO score are numbers in the record and hold one.
     */
    static final Account ACCOUNT_90 = new Account("00000000090").with(a -> {
        a.status = "";
        a.opened = "";
        a.expiry = "";
        a.reissue = "";
        a.group = "GRP0000090";
    });

    static final Customer CUSTOMER_90 = new Customer("000000090").with(c -> {
        c.firstName = "";
        c.lastName = "";
        c.line1 = "";
        c.line3 = "";
        c.state = "";
        c.zip = "";
        c.phone1 = "";
        c.born = "";
        c.eftAccount = "";
        c.primaryHolder = "";
    });

    static final String CARD_90 = "4000000000000090";

    private static final Shown ACCOUNT_90_SHOWN = showing(ACCOUNT_90, CUSTOMER_90);

    /** What completes the screen of account 90: a value that passes its edit for each field that is empty on file. */
    private static final Map<String, String> COMPLETE = complete();

    private static Map<String, String> complete() {
        Map<String, String> values = new LinkedHashMap<>();
        for (String field : MUST_BE_SUPPLIED.keySet()) {
            if (ACCOUNT_90_SHOWN.of(field).isEmpty()) {
                values.put(field, ACCOUNT_1_SHOWN.of(field));
            }
        }
        return values;
    }

    @Override
    protected void seed(ScreenData data) {
        super.seed(data);
        data.add(ScreenData.File.ACCTDAT, ACCOUNT_90.record());
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_90.record());
        data.add(ScreenData.File.CCXREF, crossReference(CARD_90, CUSTOMER_90.id, ACCOUNT_90.id));
    }

    /**
     * On the first page: fetches account 90, whose page is sent with the field empty, types a
     * value that passes its edit into every empty field, erases the one field again with Erase
     * EOF and presses Enter. Asserts the refusal of that field alone: its whole message, '*' in
     * it, every other field as typed or fetched. F3 and option 02 of the menu lead to the first
     * page again.
     */
    private static void assertRefusedWhenErasedOnAFreshPage(ScreenTestContext screen, String erased) {
        fetch(screen, ACCOUNT_90.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_90_SHOWN, NO_MESSAGE);
        Shown typed = ACCOUNT_90_SHOWN;
        for (Map.Entry<String, String> each : COMPLETE.entrySet()) {
            screen.fillIn(each.getKey(), each.getValue());
            typed = typed.with(each.getKey(), each.getValue());
        }
        Keys.eraseEof(screen, erased);

        screen.pressEnter();

        assertPage(screen, Page.REFUSED, typed.with(erased, "*"), MUST_BE_SUPPLIED.get(erased));
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        chooseAccountUpdate(screen);
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /**
     * On account 1 as fetched or after an earlier refusal: overtypes the field with spaces and
     * presses Enter, which leaves '*' in it under the message of its edit; then types the fetched
     * value over the '*', erases it with Erase EOF and presses Enter again. The field is still not
     * supplied: the same message, '*' in it, every other field as fetched. The fetched value is
     * typed back afterward.
     */
    private static void assertRefusedWhenErasedAfterARefusal(ScreenTestContext screen, String erased) {
        Shown refused = ACCOUNT_1_SHOWN.with(erased, "*");
        screen.clearField(erased);
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, refused, MUST_BE_SUPPLIED.get(erased));

        screen.fillIn(erased, ACCOUNT_1_SHOWN.of(erased));
        Keys.eraseEof(screen, erased);
        screen.pressEnter();

        assertPage(screen, Page.REFUSED, refused, MUST_BE_SUPPLIED.get(erased));
        screen.fillIn(erased, ACCOUNT_1_SHOWN.of(erased));
    }

    /**
     * The account status and each part of the open, the expiry and the reissue date, typed and
     * erased on a page that was sent with it empty, is refused on its own: 'Account Status must be
     * supplied.', '<date> : Year must be supplied.', '<date> : Month must be supplied.', '<date> :
     * Day must be supplied.', with '*' in the field. Nothing is written.
     */
    @TestTemplate
    void theStatusOrAPartOfAnAccountDateErasedOnAFreshPageIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        open(screen);
        for (String field : List.of("ACSTTUS", "OPNYEAR", "OPNMON", "OPNDAY", "EXPYEAR", "EXPMON", "EXPDAY", "RISYEAR",
                "RISMON", "RISDAY")) {
            assertRefusedWhenErasedOnAFreshPage(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * Each part of the date of birth, the first and the last name, address line 1, the state, the
     * zip and the city, typed and erased on a page that was sent with it empty, is refused on its
     * own with '<field> must be supplied.' and '*' in the field. Nothing is written.
     */
    @TestTemplate
    void aPartOfTheDateOfBirthOrARequiredTextErasedOnAFreshPageIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        open(screen);
        for (String field : List.of("DOBYEAR", "DOBMON", "DOBDAY", "ACSFNAM", "ACSLNAM", "ACSADL1", "ACSSTTE",
                "ACSZIPC", "ACSCITY")) {
            assertRefusedWhenErasedOnAFreshPage(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * Each part of the first phone beside the two others, the EFT account id and the primary card
     * holder flag, typed and erased on a page that was sent with it empty, is refused on its own:
     * 'Phone Number 1: Area code must be supplied.', 'Phone Number 1: Prefix code must be
     * supplied.', 'Phone Number 1: Line number code must be supplied.', 'EFT Account Id must be
     * supplied.', 'Primary Card Holder must be supplied.'. Nothing is written.
     */
    @TestTemplate
    void aPartOfAPhoneTheEftAccountIdOrTheFlagErasedOnAFreshPageIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        open(screen);
        for (String field : List.of("ACSPH1A", "ACSPH1B", "ACSPH1C", "ACSEFTC", "ACSPFLG")) {
            assertRefusedWhenErasedOnAFreshPage(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * The account status, each of the five amounts and each part of the three dates of the account,
     * erased after a refusal left '*' in it and a value was typed over that: the field is still
     * not supplied, each on its own, with the message of its edit; 'Credit Limit must be
     * supplied.' and its four siblings for the amounts. Nothing is written.
     */
    @TestTemplate
    void aFieldOfTheAccountErasedAfterARefusalIsStillNotSupplied(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        for (String field : List.of("ACSTTUS", "OPNYEAR", "OPNMON", "OPNDAY", "ACRDLIM", "EXPYEAR", "EXPMON", "EXPDAY",
                "ACSHLIM", "RISYEAR", "RISMON", "RISDAY", "ACURBAL", "ACRCYCR", "ACRCYDB")) {
            assertRefusedWhenErasedAfterARefusal(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * Each part of the SSN and of the date of birth, the FICO score, the first and the last name,
     * address line 1, the state, the zip, the city, the EFT account id and the primary card holder
     * flag, erased after a refusal left '*' in it and a value was typed over that: the field is
     * still not supplied, each on its own, with the message of its edit. Nothing is written.
     */
    @TestTemplate
    void aFieldOfTheCustomerErasedAfterARefusalIsStillNotSupplied(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        for (String field : List.of("ACTSSN1", "ACTSSN2", "ACTSSN3", "DOBYEAR", "DOBMON", "DOBDAY", "ACSTFCO",
                "ACSFNAM", "ACSLNAM", "ACSADL1", "ACSSTTE", "ACSZIPC", "ACSCITY", "ACSEFTC", "ACSPFLG")) {
            assertRefusedWhenErasedAfterARefusal(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }

    /**
     * Each part of each phone number beside the two others, erased after a refusal left '*' in it
     * and a value was typed over that: the part is still not supplied, with the message of that
     * part of that number. Nothing is written.
     */
    @TestTemplate
    void aPartOfAPhoneNumberErasedAfterARefusalIsStillNotSupplied(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = everyRecord();
        openAccount1(screen);
        for (String field : List.of("ACSPH1A", "ACSPH1B", "ACSPH1C", "ACSPH2A", "ACSPH2B", "ACSPH2C")) {
            assertRefusedWhenErasedAfterARefusal(screen, field);
        }
        assertEquals(before, everyRecord(), "every record of every file");
    }
}
