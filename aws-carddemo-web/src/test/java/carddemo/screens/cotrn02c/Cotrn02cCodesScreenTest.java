package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The three codes of the transaction (COTRN02C VALIDATE-INPUT-DATA-FIELDS): the type must be
 * two digits, the category four, the merchant id nine. A short value is not filled with zeros,
 * and any digits are accepted: the program reads no table of types, categories or merchants.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cCodesScreenTest extends Cotrn02cConversation {

    /**
     * A type code that is not two digits, on a form that is otherwise complete and carries a
     * Y: 'Type CD must be Numeric...', the code shown as typed, nothing added. Letters, a
     * letter beside a digit, one digit, a space, a sign or a point beside a digit.
     */
    @TestTemplate
    void aTypeCodeThatIsNotTwoDigitsIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);

        for (String value : new String[] {"AB", "A1", "1A", "1", " 1", "+1", "-1", "1."}) {
            enterWithoutTheCard(screen, "TTYPCD", value);
            refused(TYPE_NOT_NUMERIC).with("TTYPCD", value).on(screen);
        }
        assertNothingWritten(before);
    }

    /**
     * A category code that is not four digits: 'Category CD must be Numeric...', the code
     * shown as typed, nothing added. Letters, one digit, three digits, three digits behind a
     * space, a letter inside, a sign, a point. With a type code that is no number as well, the
     * type is the one reported.
     */
    @TestTemplate
    void aCategoryCodeThatIsNotFourDigitsIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);

        for (String value : new String[] {"ABCD", "1", "001", " 001", "12A4", "+001", "1.50"}) {
            enterWithoutTheCard(screen, "TCATCD", value);
            refused(CATEGORY_NOT_NUMERIC).with("TCATCD", value).on(screen);
        }

        enter(screen, "TTYPCD", "AB");
        refused(TYPE_NOT_NUMERIC).with("TTYPCD", "AB").with("TCATCD", "1.50").on(screen);
        assertNothingWritten(before);
    }

    /**
     * A merchant id that is not nine digits: 'Merchant ID must be Numeric...', the id shown as
     * typed, nothing added. Letters, a letter last, one digit, eight digits, eight digits
     * behind a space, a sign, a point.
     */
    @TestTemplate
    void aMerchantIdThatIsNotNineDigitsIsRefused(ScreenTestContext screen) {
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        typeCompleteFormWithY(screen);

        for (String value : new String[] {"ABC", "12345678A", "1", "12345678", " 12345678", "+12345678",
            "1234.5678"}) {
            enterWithoutTheCard(screen, "MID", value);
            refused(MERCHANT_ID_NOT_NUMERIC).with("MID", value).on(screen);
        }
        assertNothingWritten(before);
    }

    /**
     * Any digits are a code: type 99 with category 9999 and merchant 000000000, and type 00
     * with category 0000 and merchant 999999999, are each added and stored as typed.
     */
    @TestTemplate
    void anyDigitsAreATypeACategoryAndAMerchant(ScreenTestContext screen) {
        openForm(screen);

        typeCompleteFormWithY(screen);
        enter(screen, "TTYPCD", "99", "TCATCD", "9999", "MID", "000000000");
        addedPage(FIRST_NEW_ID).on(screen);
        written().with("TTYPCD", "99").with("TCATCD", "9999").with("MID", "000000000").under(FIRST_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "TTYPCD", "00", "TCATCD", "0000", "MID", "999999999");
        addedPage(SECOND_NEW_ID).on(screen);
        written().with("TTYPCD", "00").with("TCATCD", "0000").with("MID", "999999999").under(SECOND_NEW_ID);

        typeCompleteFormWithY(screen);
        enter(screen, "TTYPCD", "07", "TCATCD", "0005", "MID", "800000000");
        addedPage("0000000996722790").on(screen);
        written().with("TTYPCD", "07").with("TCATCD", "0005").with("MID", "800000000").under("0000000996722790");
    }
}
