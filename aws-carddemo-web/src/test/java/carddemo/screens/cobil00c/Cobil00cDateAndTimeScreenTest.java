package carddemo.screens.cobil00c;

import carddemo.harness.ClockAt;
import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The date and time of Bill Payment at another moment than the usual one, the last half minute
 * of 2024: the header of every send (COBIL00C POPULATE-HEADER-INFO) and the two timestamps of
 * the transaction a payment writes (GET-CURRENT-TIMESTAMP).
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cDateAndTimeScreenTest extends Cobil00cConversation {

    /**
     * The header shows the date as MM/DD/YY with a year of two digits and the time in 24 hours
     * with leading zeros: '12/31/24' and '23:59:30' on the form as it arrives and on the page
     * that asks for the confirmation.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void theHeaderShowsTheDateAndTimeOfTheMoment(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        chooseBillPayment(screen);
        emptyForm().at("12/31/24", "23:59:30").on(screen);

        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").at("12/31/24", "23:59:30").on(screen);
    }

    /**
     * Both timestamps of the transaction are the moment of the payment as YYYY-MM-DD, a blank,
     * HH:MM:SS, a point and six zeros: '2024-12-31 23:59:30.000000'; the paid page shows the
     * same moment in its header.
     */
    @ClockAt("2024-12-31T23:59:30Z")
    @TestTemplate
    void bothTimestampsOfTheTransactionAreTheMomentOfThePayment(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        chooseBillPayment(screen);

        send(screen, ACCOUNT_1, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").at("12/31/24", "23:59:30").on(screen);
        assertPayment("0000000996722788", "194.00", "9680294154603697", "2024-12-31 23:59:30.000000");
    }

    /**
     * A payment in the first second of a day and of a month: the time of the timestamps is
     * '00:00:00', the date '2024-03-01', and the header shows '03/01/24' and '00:00:00'.
     */
    @ClockAt("2024-03-01T00:00:00Z")
    @TestTemplate
    void aPaymentAtMidnightIsStampedWithZeros(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        chooseBillPayment(screen);
        emptyForm().at("03/01/24", "00:00:00").on(screen);

        send(screen, ACCOUNT_2, "Y");

        paidPage("Payment successful.  Your Transaction ID is 0000000996722788.").at("03/01/24", "00:00:00").on(screen);
        assertPayment("0000000996722788", "158.00", "0923877193247330", "2024-03-01 00:00:00.000000");
    }
}
