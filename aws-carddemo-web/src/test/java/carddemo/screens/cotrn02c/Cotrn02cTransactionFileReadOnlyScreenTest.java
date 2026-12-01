package carddemo.screens.cotrn02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * An add whose record cannot be written (COTRN02C WRITE-TRANSACT-FILE, WHEN OTHER): the
 * transaction file can be browsed and cannot be written.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cTransactionFileReadOnlyScreenTest extends Cotrn02cConversation {

    /**
     * With a complete form and Y the highest id is read and the write is refused: 'Unable to
     * Add Transaction...' with the fields as they were judged and the Y kept. No record
     * changes, the message carries no response number, and Enter again gives the same answer.
     * F5 still copies the last transaction, and F4 blanks the form.
     */
    @TestTemplate
    void anAddThatCannotBeWrittenIsAnsweredWithItsMessage(ScreenTestContext screen) throws Exception {
        makeReadOnly(ScreenData.File.TRANSACT);
        try {
            Map<String, Map<String, String>> before = allRecords();
            openForm(screen);

            typeCompleteFormWithY(screen);
            screen.pressEnter();
            refused(UNABLE_TO_ADD).on(screen);
            assertNothingWritten(before);

            screen.pressEnter();
            refused(UNABLE_TO_ADD).on(screen);
            assertNothingWritten(before);

            screen.pressFunctionKey("F5");
            lastSampleTransaction().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).with("CONFIRM", "Y")
                    .message(PROC_DATE_EMPTY).on(screen);

            screen.pressFunctionKey("F4");
            emptyForm().on(screen);
            assertNothingWritten(before);
        } finally {
            makeWritable(ScreenData.File.TRANSACT);
        }
    }
}
