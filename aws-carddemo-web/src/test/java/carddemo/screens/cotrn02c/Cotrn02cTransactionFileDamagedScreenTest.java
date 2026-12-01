package carddemo.screens.cotrn02c;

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
 * An add and a copy whose backward read for the highest transaction id fails (COTRN02C
 * READPREV-TRANSACT-FILE, WHEN OTHER, in a browse that started): the block of the transaction
 * file that holds the record of its last transaction cannot be read, as a block of a data set
 * that has become unreadable; the keys of the file and its other records can, so the browse
 * starts behind the last key and the read of the record there fails.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cTransactionFileDamagedScreenTest extends Cotrn02cConversation {

    /**
     * With a complete form and Y the answer is 'Unable to lookup Transaction...' with the
     * fields as they were judged and the Y; F5 with an account number answers the same and
     * copies nothing. Not a byte of the transaction file changes, the message carries no
     * response number, and the conversation goes on: F4 blanks the form.
     */
    @TestTemplate
    void aBackwardReadThatFailsLeavesItsMessageAndWritesNothing(ScreenTestContext screen) throws Exception {
        openForm(screen);
        Path file = ScreenData.File.TRANSACT.in(dataDir());
        byte[] intact = Files.readAllBytes(file);
        byte[] damaged = intact.clone();
        byte[] record = (HIGHEST_SAMPLE_ID + "01" + "0001" + "POS TERM").getBytes(StandardCharsets.ISO_8859_1);
        int blockSize = ((intact[16] & 0xFF) << 8) | (intact[17] & 0xFF);
        int at = -1;
        for (int i = blockSize; i <= intact.length - record.length && at < 0; i++) {
            if (Arrays.equals(intact, i, i + record.length, record, 0, record.length)) {
                at = i;
            }
        }
        assertTrue(at >= 0, "the record of the highest transaction is stored behind the first block");
        int block = at / blockSize;
        Arrays.fill(damaged, block * blockSize, (block + 1) * blockSize, (byte) 0);
        Files.write(file, damaged);
        try {
            typeCompleteFormWithY(screen);
            screen.pressEnter();
            refused(TRANSACTION_LOOKUP_FAILED).on(screen);
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");

            screen.pressFunctionKey("F4");
            emptyForm().on(screen);

            type(screen, "ACTIDIN", ACCOUNT_2, "TDESC", "kept");
            screen.pressFunctionKey("F5");
            emptyForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).with("TDESC", "kept")
                    .message(TRANSACTION_LOOKUP_FAILED).on(screen);
            assertTrue(Arrays.equals(damaged, Files.readAllBytes(file)), "the transaction file changed");

            screen.pressFunctionKey("F4");
            emptyForm().on(screen);
        } finally {
            Files.write(file, intact);
        }
        assertEquals(300, transactions(), "records on TRANSACT");
    }
}
