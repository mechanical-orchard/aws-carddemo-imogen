package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The amount of the transaction (COTRN02C VALIDATE-INPUT-DATA-FIELDS, the EVALUATE on TRNAMTI):
 * one form is accepted, a sign, eight digits, a point and two digits; everything else is
 * refused with 'Amount should be in format -99999999.99'. The value itself is not judged, and
 * the amount is shown again as its number.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cAmountScreenTest extends Cotrn02cConversation {

    /**
     * An amount in any other form is refused with 'Amount should be in format -99999999.99' and
     * shown as typed; nothing is aligned on the point, no sign is supplied and nothing is added.
     * First character neither a minus nor a plus sign: digits alone, digits with a point, eleven
     * and twelve characters without a sign, a currency sign, a space in front of the sign, a
     * point first, one digit. Not eight digits behind the sign: a sign and fewer digits, spaces
     * where leading zeros belong, a letter, commas, a space inside. No point in the tenth place:
     * a comma, nothing behind the digits, the point one place off to either side, a space. Not
     * two digits behind the point: one decimal, none, a letter, a sign, a space in front of the
     * last digit.
     */
    @TestTemplate
    void anAmountInAnyOtherFormIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);
        String[] withoutASignInFront = {"600", "600.00", "00000600.00", "000000600.00", "$00000600.00",
            " +0000600.00", ".50", "1"};
        String[] withoutEightDigitsBehindTheSign = {"-1", "+1", "+600", "+600.00", "-50.00", "+.50", "+     600.00",
            "-0000060A.00", "+1,000,000.0", "+0000 600.00"};
        String[] withoutAPointInTheTenthPlace = {"+00000600,00", "+00000600", "+0000060000", "+000006000.0",
            "-00000600 00"};
        String[] withoutTwoDigitsBehindThePoint = {"+00000600.5", "+00000600.", "+00000600.5A", "+00000600.-5",
            "-00000600. 5"};
        for (String[] arm : new String[][] {withoutASignInFront, withoutEightDigitsBehindTheSign,
            withoutAPointInTheTenthPlace, withoutTwoDigitsBehindThePoint}) {
            for (String amount : arm) {
                enterWithoutTheCard(screen, "TRNAMT", amount);
                refused(AMOUNT_FORMAT).with("TRNAMT", amount).on(screen);
            }
        }
        assertNothingWritten(before);
    }

    /**
     * A sign, eight digits, a point and two digits are an amount, whatever its value. With no
     * confirmation it comes back exactly as typed on the page that asks for it. With Y each is
     * added, its digits are in the record, and F5 on the blank form that follows reads the
     * record back with the amount to the cent and its sign, positive and negative, the
     * smallest, the largest and zero.
     */
    @TestTemplate
    void everyAmountInTheOneFormIsAddedToTheCentWithItsSign(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);
        enter(screen, "TRNAMT", "-99999999.99");
        checkPage().with("TRNAMT", "-99999999.99").on(screen);
        enterWithoutTheCard(screen, "TRNAMT", "+00000000.01");
        checkPage().with("TRNAMT", "+00000000.01").on(screen);
        assertNothingAdded();
        String[][] amounts = {
            {"+00000123.45", "0000001234"},
            {"-00000123.45", "0000001234"},
            {"+00000600.00", "0000006000"},
            {"-00000050.00", "0000000500"},
            {"+99999999.99", "0999999999"},
            {"-99999999.99", "0999999999"},
            {"+00000000.01", "0000000000"},
            {"-00000000.01", "0000000000"},
            {"+00000000.00", "0000000000"},
        };
        long id = 996722788L;
        for (String[] amount : amounts) {
            String newId = String.format("%016d", id++);
            typeCompleteFormWithY(screen);
            enter(screen, "TRNAMT", amount[0]);
            addedPage(newId).on(screen);
            written().amountDigits(amount[1]).under(newId);

            type(screen, "ACTIDIN", ACCOUNT_1);
            screen.pressFunctionKey("F5");
            checkPage().with("TRNAMT", amount[0]).on(screen);
        }
    }

    /**
     * The amount shown again is the number, not the text: -00000000.00 passes the form and
     * comes back as +00000000.00. It is written back only once both dates passed their tests
     * of form: refused for the form of a date the page still shows -00000000.00; refused for a
     * date that is no date, for the merchant id or for the confirmation it shows +00000000.00.
     * Added, the record holds a zero.
     */
    @TestTemplate
    void aNegativeZeroComesBackAsAPositiveZero(ScreenTestContext screen) {
        openForm(screen);
        typeCompleteForm(screen);

        enter(screen, "TRNAMT", "-00000000.00", "TORIGDT", "2024/01/15");
        lookedUp().with("TRNAMT", "-00000000.00").with("TORIGDT", "2024/01/15").message(ORIG_DATE_FORMAT).on(screen);

        enter(screen, "TORIGDT", "2024-01-15", "TPROCDT", "2024/01/16");
        lookedUp().with("TRNAMT", "-00000000.00").with("TPROCDT", "2024/01/16").message(PROC_DATE_FORMAT).on(screen);

        enter(screen, "TPROCDT", "2024-02-30");
        lookedUp().with("TRNAMT", "+00000000.00").with("TPROCDT", "2024-02-30").message(PROC_DATE_INVALID).on(screen);

        enter(screen, "TRNAMT", "-00000000.00", "TPROCDT", "2024-01-16", "MID", "ABC");
        lookedUp().with("TRNAMT", "+00000000.00").with("MID", "ABC").message(MERCHANT_ID_NOT_NUMERIC).on(screen);

        enter(screen, "TRNAMT", "-00000000.00", "MID", "123456789");
        checkPage().with("TRNAMT", "+00000000.00").on(screen);

        enter(screen, "TRNAMT", "-00000000.00", "CONFIRM", "Y");
        addedPage(FIRST_NEW_ID).on(screen);
        written().amountDigits("0000000000").under(FIRST_NEW_ID);

        type(screen, "ACTIDIN", ACCOUNT_1);
        screen.pressFunctionKey("F5");
        checkPage().with("TRNAMT", "+00000000.00").on(screen);
    }
}
