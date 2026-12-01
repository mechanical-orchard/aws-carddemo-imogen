package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The five amounts of the account: credit limit, cash credit limit, current balance, current
 * cycle credit and current cycle debit (COACTUPC 1100-RECEIVE-MAP, 1250-EDIT-SIGNED-9V2 and
 * 3203-SHOW-UPDATED-VALUES). An amount must be supplied and must be what FUNCTION TEST-NUMVAL-C
 * takes for a number; nothing else is checked. An accepted amount is shown as a sign, nine
 * digits with commas and two decimals.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcAmountScreenTest extends CoactupcConversation {

    /** One amount of the screen: the name its messages begin with and its field. */
    record Amount(String name, String field) {}

    /**
     * The name of the current cycle credit is 26 characters in the program and the field that
     * holds it for the message 25 (WS-EDIT-VARIABLE-NAME), so its messages say 'Limi'.
     */
    static final List<Amount> AMOUNTS = List.of(
            new Amount("Credit Limit", "ACRDLIM"),
            new Amount("Cash Credit Limit", "ACSHLIM"),
            new Amount("Current Balance", "ACURBAL"),
            new Amount("Current Cycle Credit Limi", "ACRCYCR"),
            new Amount("Current Cycle Debit Limit", "ACRCYDB"));

    /** Each form of an amount the edit accepts, with what the screen shows of it. */
    private static final String[][] ACCEPTED_FORMS = {
        {"600", "+        600.00"},
        {"600.5", "+        600.50"},
        {".50", "+           .50"},
        {"0", "+           .00"},
        {"-1", "-          1.00"},
        {"1-", "-          1.00"},
        {"+1", "+          1.00"},
        {"$600", "+        600.00"},
        {"$ 600", "+        600.00"},
        {"1,000", "+      1,000.00"},
        {"1,000.00", "+      1,000.00"},
        {" 12 ", "+         12.00"},
        {"5CR", "-          5.00"},
        {"5DB", "-          5.00"},
        {"999999999.99", "+999,999,999.99"},
    };

    /**
     * An amount left empty is refused with '<amount> must be supplied.' and shows '*'. Overtyped
     * with spaces, and with '*' typed.
     */
    @TestTemplate
    void anAmountLeftEmptyIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (Amount amount : AMOUNTS) {
            refused(screen, amount.name() + " must be supplied.", amount.field(), "");
            refused(screen, amount.name() + " must be supplied.", amount.field(), "*");
        }
    }

    /**
     * An amount that is no number is refused with '<amount> is not valid' (no period) and shown
     * exactly as typed, left-justified: letters, letters behind digits, two points, two signs, a
     * space among digits, a point alone, a currency sign alone.
     */
    @TestTemplate
    void anAmountThatIsNoNumberIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (Amount amount : AMOUNTS) {
            for (String typed : List.of("ABC", "12AB", "1.2.3", "--5", "1 2", ".", "$")) {
                refused(screen, amount.name() + " is not valid", amount.field(), typed);
            }
        }
    }

    /**
     * Each form of a number is accepted in each of the five amounts and shown in the format of the
     * screen: whole numbers, one decimal, a point in front, zero, a minus in front or behind, a
     * plus, a currency sign with or without a space, commas, spaces around, CR and DB behind, and
     * the largest amount the screen shows in full.
     */
    @TestTemplate
    void eachFormOfANumberIsAcceptedInEachAmount(ScreenTestContext screen) {
        openAccount1(screen);
        for (int turn = 0; turn < ACCEPTED_FORMS.length; turn++) {
            String[] typed = new String[10];
            Shown expected = ACCOUNT_1_SHOWN;
            for (int i = 0; i < AMOUNTS.size(); i++) {
                String[] form = ACCEPTED_FORMS[(turn + i) % ACCEPTED_FORMS.length];
                typed[2 * i] = AMOUNTS.get(i).field();
                typed[2 * i + 1] = form[0];
                expected = expected.with(AMOUNTS.get(i).field(), form[1]);
            }
            acceptedShowing(screen, expected, typed);
        }
    }

    /**
     * Decimals beyond the second are cut, not rounded: 1.999 is 1.99 and 0.005 is nothing.
     */
    @TestTemplate
    void decimalsBeyondTheSecondAreCut(ScreenTestContext screen) {
        openAccount1(screen);

        acceptedShowing(screen,
                ACCOUNT_1_SHOWN.with("ACSHLIM", "+          1.99", "ACURBAL", "+           .00", "ACRCYCR",
                        "-          2.34"),
                "ACSHLIM", "1.999", "ACURBAL", "0.005", "ACRCYCR", "-2.349");
    }

    /**
     * No range and no relation is checked for the amounts: a negative credit limit, a cash credit
     * limit above the credit limit and a negative balance pass together.
     */
    @TestTemplate
    void noRangeAndNoRelationIsCheckedForTheAmounts(ScreenTestContext screen) {
        openAccount1(screen);

        acceptedShowing(screen,
                ACCOUNT_1_SHOWN.with("ACRDLIM", "-        500.00", "ACSHLIM", "+     99,999.00", "ACURBAL",
                        "-     12,345.67"),
                "ACRDLIM", "-500", "ACSHLIM", "99999", "ACURBAL", "-12345.67");
    }

    /**
     * An amount of a billion or more is accepted, and the screen shows its lower nine
     * digits: 1234567890.12 is shown as '+234,567,890.12'. With more than ten digits before the
     * point the leading ones are cut first: 123456789012 is shown as '+456,789,012.00'.
     */
    @TestTemplate
    void anAmountOfTenDigitsLosesItsFirstDigitOnTheScreen(ScreenTestContext screen) {
        openAccount1(screen);

        acceptedShowing(screen,
                ACCOUNT_1_SHOWN.with("ACRDLIM", "+234,567,890.12", "ACRCYDB", "+456,789,012.00", "ACURBAL",
                        "-999,999,999.99"),
                "ACRDLIM", "1234567890.12", "ACRCYDB", "123456789012", "ACURBAL", "-9999999999.99");
    }

    /**
     * An account whose amounts on file have ten digits before the point is shown with the lower
     * nine of each. Nothing typed, Enter: what comes back differs from what is on file, so the
     * screen counts as changed, the edits run and the page asks for F5.
     */
    @TestTemplate
    void anAmountOfTenDigitsOnFileIsShownWithoutItsFirstDigitAndCountsAsChanged(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_61.id);
        Shown fetched = showing(ACCOUNT_61, CUSTOMER_61);
        assertPage(screen, Page.SHOWN, fetched, NO_MESSAGE);

        screen.pressEnter();

        assertPage(screen, Page.VALIDATED, fetched, NO_MESSAGE);
    }

    /**
     * Amounts on file are shown with their sign: a negative balance and negative cycle totals with
     * a minus, the largest limit the screen shows in full, a fraction of a unit.
     */
    @TestTemplate
    void negativeAndLargeAmountsOnFileAreShownWithTheirSign(ScreenTestContext screen) {
        open(screen);

        fetch(screen, ACCOUNT_60.id);

        assertPage(screen, Page.SHOWN, showing(ACCOUNT_60, CUSTOMER_60), NO_MESSAGE);
        assertPage(screen, Page.SHOWN,
                showing(ACCOUNT_60, CUSTOMER_60).with("ACURBAL", "-        194.00", "ACRDLIM", "+999,999,999.99",
                        "ACSHLIM", "+           .05", "ACRCYCR", "-           .01", "ACRCYDB", "-      1,234.56"),
                NO_MESSAGE);
    }
}
