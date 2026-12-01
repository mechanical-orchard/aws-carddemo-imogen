package carddemo.screens.coactupc;

import static carddemo.screens.coactupc.CoactupcDateScreenTest.DATES;

import carddemo.harness.HarnessConfig;
import carddemo.screens.coactupc.CoactupcDateScreenTest.DateOnScreen;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * Two refusals that stand behind another test of the same field or of an earlier one: the first
 * part of the SSN refused for its value while an earlier field already has the message (COACTUPC
 * 1265-EDIT-US-SSN), and a month whose two characters read as a month and are no number
 * (EDIT-MONTH of CSUTLDPY).
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcSecondRefusalScreenTest extends CoactupcConversation {

    /**
     * A status that is neither Y nor N and a first part of the SSN of 666, 900 or 999 in one
     * Enter: the message is that of the status, the first refusal in the order of the edits,
     * 'Account Status must be Y or N.'; both fields show what was typed.
     */
    @TestTemplate
    void anSsnRefusedForItsValueBehindAnEarlierRefusalLeavesTheFirstMessage(ScreenTestContext screen) {
        openAccount1(screen);

        for (String firstPart : List.of("666", "900", "999")) {
            refused(screen, "Account Status must be Y or N.", "ACSTTUS", "X", "ACTSSN1", firstPart);
        }
    }

    /**
     * A month of a zero and a letter from A to I is refused with '<date>: Month must be a number
     * between 1 and 12.' and shown as typed, for each of the four dates.
     */
    @TestTemplate
    void aMonthOfAZeroAndALetterIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (DateOnScreen date : DATES) {
            for (String month : List.of("0A", "0E", "0I")) {
                refused(screen, date.name() + ": Month must be a number between 1 and 12.", date.month(), month);
            }
        }
    }
}
