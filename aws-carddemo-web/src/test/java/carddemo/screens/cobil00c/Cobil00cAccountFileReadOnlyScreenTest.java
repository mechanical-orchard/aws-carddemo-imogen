package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * A payment whose account cannot be rewritten (COBIL00C UPDATE-ACCTDAT-FILE, WHEN OTHER): the
 * account file can be read and cannot be written. The transaction is written before the
 * rewrite is tried and is not taken back, so the account keeps its balance and can be paid
 * again.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cAccountFileReadOnlyScreenTest extends Cobil00cConversation {

    /**
     * The lookup works. With Y the transaction is written, the rewrite fails and the answer is
     * 'Unable to Update Account...' over the fields the write had blanked. Transaction
     * 0000000996722788 is on file with 194.00 and the account still has its balance of 194.00;
     * a second payment of it writes a second transaction. An invalid key then replaces the
     * message.
     */
    @TestTemplate
    void aPaymentWhoseAccountCannotBeRewrittenKeepsItsTransaction(ScreenTestContext screen) throws Exception {
        makeReadOnly(ScreenData.File.ACCTDAT);
        try {
            openBillPayment(screen);
            lookUp(screen, ACCOUNT_1);
            lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

            answer(screen, "Y");
            new Shown().message("Unable to Update Account...").on(screen);
            assertPayment("0000000996722788", "194.00", CARD_1);
            assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);

            send(screen, ACCOUNT_1, "Y");
            new Shown().message("Unable to Update Account...").on(screen);
            assertPayment("0000000996722789", "194.00", CARD_1);
            assertEquals(302, count(ScreenData.File.TRANSACT), "records on TRANSACT");
            assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);

            screen.pressFunctionKey("F5");
            new Shown().message(INVALID_KEY).on(screen);
        } finally {
            makeWritable(ScreenData.File.ACCTDAT);
        }
    }

    /**
     * The same for a number and Y typed together: 'Unable to Update Account...' over blank
     * fields, the transaction of 158.00 on file, the account unchanged.
     */
    @TestTemplate
    void aNumberAndYTypedTogetherWriteTheTransactionAndLeaveTheAccount(ScreenTestContext screen) throws Exception {
        makeReadOnly(ScreenData.File.ACCTDAT);
        try {
            openBillPayment(screen);

            send(screen, ACCOUNT_2, "Y");

            new Shown().message("Unable to Update Account...").on(screen);
            assertPayment("0000000996722788", "158.00", CARD_2);
            assertAccount(ACCOUNT_2, "Y", "158.00", REST_OF_ACCOUNT_2);
        } finally {
            makeWritable(ScreenData.File.ACCTDAT);
        }
    }
}
