package carddemo.screens.cobil00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.TestTemplate;

/**
 * A payment whose backward read for the highest transaction id fails (COBIL00C
 * READPREV-TRANSACT-FILE, WHEN OTHER, in a browse that started): one block of the transaction
 * file, the one that holds its last transactions, cannot be read, as a block of a data set that
 * has become unreadable; the others can.
 */
@ScreenTest(config = HarnessConfig.class)
class Cobil00cTransactionFileDamagedScreenTest extends Cobil00cConversation {

    /**
     * The lookup works. With Y the page that answers shows 'Unable to lookup Transaction...'
     * with the number, the balance and the Y. Nothing is written: not a byte of the transaction
     * file changes, and the account keeps its balance of 194.00.
     */
    @TestTemplate
    void aBackwardReadThatFailsLeavesItsMessageAndWritesNothing(ScreenTestContext screen) throws Exception {
        openBillPayment(screen);
        lookUp(screen, ACCOUNT_1);
        lookupPage(ACCOUNT_1, "+0000000194.00").on(screen);
        Path file = ScreenData.File.TRANSACT.in(dataDir());
        byte[] intact = Files.readAllBytes(file);
        byte[] damaged = intact.clone();
        byte[] highest = "0000000996722787".getBytes(StandardCharsets.ISO_8859_1);
        int blockSize = ((intact[16] & 0xFF) << 8) | (intact[17] & 0xFF);
        int at = -1;
        for (int i = blockSize; i <= intact.length - highest.length && at < 0; i++) {
            if (Arrays.equals(intact, i, i + highest.length, highest, 0, highest.length)) {
                at = i;
            }
        }
        assertTrue(at >= 0, "the highest transaction is stored behind the first block");
        int block = at / blockSize;
        Arrays.fill(damaged, block * blockSize, (block + 1) * blockSize, (byte) 0);
        Files.write(file, damaged);
        try {
            answer(screen, "Y");

            new Shown().number("00000000001").balance("+0000000194.00").confirmation("Y")
                    .message("Unable to lookup Transaction...").on(screen);
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");
            assertAccount(ACCOUNT_1, "Y", "194.00", REST_OF_ACCOUNT_1);
        } finally {
            Files.write(file, intact);
        }
        assertEquals(300, count(ScreenData.File.TRANSACT), "records on TRANSACT");
    }
}
