package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * A payment whose transaction cannot be written (COBIL00C WRITE-TRANSACT-FILE, WHEN OTHER): the
 * transaction file can be browsed and cannot be written. Nothing tests the error flag after the
 * write, so the amount is still taken off the balance and the account is rewritten: the debt is
 * gone with no transaction for it.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cTransactionFileReadOnlyScreenTest extends Cobil00cConversation {

    /**
     * The lookup works. With Y the write fails: 'Unable to Add Bill pay Transaction...' with
     * the number, the balance and the Y kept. No transaction is written, and the account's
     * balance is 0.00. Enter again with nothing touched: 'You have nothing to pay...'.
     */
    @TestTemplate
    void aPaymentWhoseTransactionCannotBeWrittenStillClearsTheDebt(ScreenTestContext screen) throws Exception {
        makeReadOnly(ScreenData.File.TRANSACT);
        try {
            Map<String, String> transactionsBefore = allRecords().get("TRANSACT");
            openBillPayment(screen);
            lookUp(screen, ACCOUNT_1);
            lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

            answer(screen, "Y");
            new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                    .message("Unable to Add Bill pay Transaction...").on(screen);
            assertEquals(transactionsBefore, allRecords().get("TRANSACT"), "the transaction file changed");
            assertAccount(ACCOUNT_1, "Y", "0.00", REST_OF_ACCOUNT_1);

            screen.pressEnter();
            new Shown().number("00000000001").balance("+0000000000.00").confirmation("Y")
                    .message("You have nothing to pay...").on(screen);
            assertEquals(transactionsBefore, allRecords().get("TRANSACT"), "the transaction file changed");
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
        }
    }

    /**
     * The same for a number and Y typed together: the message with the fields kept, no
     * transaction, the balance of account 00000000002 gone.
     */
    @TestTemplate
    void aNumberAndYTypedTogetherClearTheDebtWithoutATransaction(ScreenTestContext screen) throws Exception {
        makeReadOnly(ScreenData.File.TRANSACT);
        try {
            openBillPayment(screen);

            send(screen, ACCOUNT_2, "Y");

            new Shown().number("00000000002").balance("+0000000158.00").confirmation("Y")
                    .message("Unable to Add Bill pay Transaction...").on(screen);
            assertNoTransactionWritten();
            assertAccount(ACCOUNT_2, "Y", "0.00", REST_OF_ACCOUNT_2);
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
        }
    }
}
