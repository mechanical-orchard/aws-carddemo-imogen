package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * A payment when neither the transaction file nor the account file can be written (COBIL00C
 * WRITE-TRANSACT-FILE and UPDATE-ACCTDAT-FILE, both WHEN OTHER): the write is refused, nothing
 * tests the error flag, and the rewrite is tried and refused as well. The message of the
 * rewrite is the one that shows, over fields the refused write did not clear.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cNoFileCanBeWrittenScreenTest extends Cobil00cConversation {

    /**
     * The lookup works. With Y the answer is 'Unable to Update Account...' with the number, the
     * balance and the Y kept: 'Unable to Add Bill pay Transaction...' was sent first and
     * replaced. No transaction is written and the account keeps its balance of 194.00, so Enter
     * again gives the same answer.
     */
    @TestTemplate
    void aRefusedWriteAndARefusedRewriteLeaveEverythingAndShowTheRewritesMessage(ScreenTestContext screen)
            throws Exception {
        makeReadOnly(ScreenData.File.TRANSACT);
        makeReadOnly(ScreenData.File.ACCTDAT);
        try {
            Map<String, Map<String, String>> before = allRecords();
            openBillPayment(screen);
            lookUp(screen, ACCOUNT_1);
            lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);

            answer(screen, "Y");
            new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                    .message("Unable to Update Account...").on(screen);
            assertEquals(before, allRecords(), "a record changed");

            screen.pressEnter();
            new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                    .message("Unable to Update Account...").on(screen);
            assertEquals(before, allRecords(), "a record changed");

            screen.pressFunctionKey("F4");
            emptyForm().on(screen);
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
            makeWritable(ScreenData.File.ACCTDAT);
        }
    }
}
